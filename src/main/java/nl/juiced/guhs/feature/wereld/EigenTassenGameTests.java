package nl.juiced.guhs.feature.wereld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhpixel.Kluis;
import nl.juiced.guhs.feature.guhscape.kern.GsInventarisWissel;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhwinter.lootjes.Bouwkist;
import nl.juiced.guhs.feature.snuffel.Eiland;
import nl.juiced.guhs.feature.snuffel.SnuffelKluis;
import nl.juiced.guhs.feature.vadsrijk.kern.Inventaris;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.scheiding.Lichaam;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** 1.14.1: straight from one inventory of its own into another ({@link EigenTassen}): home things never end up on the wrong side. */
public class EigenTassenGameTests {
    private static final String BATCH = "eigen_tassen";

    private static ServerPlayer speler(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        return p;
    }

    private static void weg(ServerPlayer p) {
        if (!p.isRemoved()) {
            p.level().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        }
    }

    private static int tel(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            n += p.getInventory().getItem(i).is(item) ? p.getInventory().getItem(i).getCount() : 0;
        }
        return n;
    }

    private static List<ItemStack> foto(ServerPlayer p) {
        List<ItemStack> uit = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            uit.add(p.getInventory().getItem(i).copy());
        }
        return uit;
    }

    private static String verschil(List<ItemStack> a, List<ItemStack> b) {
        for (int i = 0; i < a.size(); i++) {
            if (!ItemStack.matches(a.get(i), b.get(i))) {
                return "vak " + i + ": " + a.get(i) + " werd " + b.get(i);
            }
        }
        return "";
    }

    private static void vul(ServerPlayer p) {
        ItemStack zwaard = new ItemStack(Items.DIAMOND_SWORD);
        zwaard.set(DataComponents.CUSTOM_NAME, Component.literal("Knuffelkling"));
        zwaard.setDamageValue(17);
        ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.EMERALD, 7))));
        p.getInventory().setItem(0, zwaard);
        p.getInventory().setItem(7, shulker);
        p.getInventory().setItem(20, new ItemStack(Items.ENDER_PEARL, 16));
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        p.setExperienceLevels(12);
    }

    private static int vanThuis(ServerPlayer p) {
        return tel(p, Items.DIAMOND_SWORD) + tel(p, Items.SHULKER_BOX) + tel(p, Items.ELYTRA) + tel(p, Items.ENDER_PEARL);
    }

    /** How each place packs when somebody arrives there (the game does it by dimension). */
    private static final Map<String, Consumer<ServerPlayer>> IN = Map.of(
            EigenTassen.VADSRIJK, p -> {
                Inventaris.naarRijk(p);
                Lichaam.verzoen(p);
            },
            EigenTassen.GUHSCAPE, GsInventarisWissel::naarBinnen, EigenTassen.SNUFFEL, SnuffelKluis::bewaar, EigenTassen.GUHPIXEL, Kluis::bewaar,
            EigenTassen.BOUWVELD, p -> Bouwkist.begin(p, 0));

    private static void erin(GameTestHelper h, ServerPlayer p, String id, String pad) {
        h.assertTrue(EigenTassen.pakUit(p, id) && !EigenTassen.andere(p, id), pad + ": the old place gave everything back first");
        IN.get(id).accept(p);
        h.assertTrue(EigenTassen.andere(p, null) && !EigenTassen.andere(p, id), pad + ": only " + id + " is active");
        h.assertTrue(vanThuis(p) == 0, pad + ": nothing from home in " + id);
    }

    /** Every pair of places with an inventory of their own, both ways, there and back and home: item by item. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 1200)
    public static void alleParen(GameTestHelper h) {
        List<String> alle = EigenTassen.alle().stream().map(EigenTassen.Tas::id).toList();
        h.assertTrue(IN.keySet().equals(Set.copyOf(alle)), "every place that signed up is in this test: " + alle);
        for (String a : alle) {
            for (String b : alle) {
                if (a.equals(b)) {
                    continue;
                }
                String pad = a + " > " + b;
                ServerPlayer p = speler(h);
                vul(p);
                List<ItemStack> foto = foto(p);
                for (String plek : List.of(a, b, a, b)) {
                    erin(h, p, plek, pad);
                    if (plek.equals(EigenTassen.VADSRIJK) && p.getInventory().isEmpty()) {
                        p.getInventory().setItem(5, new ItemStack(Items.STICK, 3));
                    }
                }
                h.assertTrue(EigenTassen.pakUit(p, null) && !EigenTassen.andere(p, null), pad + ": home");
                h.assertTrue(verschil(foto, foto(p)).isEmpty(), pad + ": " + verschil(foto, foto(p)));
                h.assertTrue(p.experienceLevel == 12 && p.gameMode() == GameType.SURVIVAL, pad + ": the same levels, the same game mode");
                h.assertTrue(!SnuffelKluis.heeftPost(p) && !Kluis.heeftRest(p), pad + ": nothing waits anywhere");
                weg(p);
            }
        }
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(12)).isEmpty(), "nothing on the ground");
        h.succeed();
    }

    /** The bug itself, with the real journeys and the real events: Guhscape or the Snuffeleiland straight into Het Vadsrijk, and home. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 1200)
    public static void echteReis(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ServerLevel vr = Vadsrijk.level(server), gs = GsKern.level(server), se = server.getLevel(Eiland.DIM);
        h.assertTrue(vr != null && gs != null && se != null, "the three worlds exist on the test server: " + vr + ", " + gs + ", " + se);
        for (ServerLevel van : List.of(gs, se)) {
            String pad = van.dimension().identifier() + " > vadsrijk";
            ServerPlayer p = speler(h);
            vul(p);
            List<ItemStack> foto = foto(p);
            naar(p, van, new Vec3(0.5, 120, 0.5));
            h.assertTrue(p.level() == van && vanThuis(p) == 0, pad + ": arrived, the home things are away");
            h.assertTrue(van == gs ? GsSpelerData.van(p).binnen : SnuffelKluis.heeft(p), pad + ": that place holds them");
            VadsrijkCommando.naarBinnen(p, false);
            h.assertTrue(Vadsrijk.in(p) && Spelers.data(p).binnen, pad + ": inside Het Vadsrijk");
            h.assertTrue(vanThuis(p) == 0, pad + ": no home things in the Vadsrijk bag");
            h.assertTrue(!EigenTassen.andere(p, EigenTassen.VADSRIJK), pad + ": the place they came from holds nothing any more");
            naar(p, h.getLevel(), Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
            h.assertTrue(!EigenTassen.andere(p, null), pad + ": home, nothing packed");
            h.assertTrue(verschil(foto, foto(p)).isEmpty(), pad + ": " + verschil(foto, foto(p)));
            h.assertTrue(p.experienceLevel == 12, pad + ": the same levels, not " + p.experienceLevel);
            weg(p);
        }
        h.succeed();
    }

    private static void naar(ServerPlayer p, ServerLevel level, Vec3 plek) {
        level.getChunk(BlockPos.containing(plek));
        p.teleport(new TeleportTransition(level, plek, Vec3.ZERO, 0f, 0f, Set.<Relative>of(), TeleportTransition.DO_NOTHING));
    }
}
