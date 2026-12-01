package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.economie.Post;
import nl.juiced.guhs.feature.vadsrijk.huizen.Rechten;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.kleding.KledingData;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 9, slice spullen: every piece exists with its texts, models and textures; hats and clothes can be worn (and only when earned); deco can
 * be placed, joins up and drops itself; the closing lines give what VERHAAL9 5 says, once per account; loans end; the five titles.
 * Run: {@code runGameTestServer -Pgt=Z9Spullen}.
 */
public class Z9SpullenGameTests {
    private static final String B = "z9spullen";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        KledingData.wis(p);
        Questlog.wisAlles(p);
        Spelers.data(p).extra("economie").remove("post");
        return p;
    }

    private static boolean bestaat(String pad) {
        return Z9SpullenGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    private static JsonObject json(String pad) {
        try (InputStream in = Z9SpullenGameTests.class.getResourceAsStream("/assets/guhs/" + pad)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            return null;
        }
    }

    /** A model (guhs:...) with its parents: every texture is there, every element inside the format's box. */
    private static void model(List<String> fout, String ref) {
        JsonObject m = json("models/" + ref.substring(ref.indexOf(':') + 1) + ".json");
        if (m == null) {
            fout.add("model " + ref);
            return;
        }
        if (m.has("parent") && m.get("parent").getAsString().startsWith("guhs:")) {
            model(fout, m.get("parent").getAsString());
        }
        JsonObject t = m.has("textures") ? m.getAsJsonObject("textures") : new JsonObject();
        for (Map.Entry<String, JsonElement> e : t.entrySet()) {
            eis(fout, ref + ": texture " + e.getValue(), bestaat("textures/" + e.getValue().getAsString().substring(5) + ".png"));
        }
        if (m.has("elements")) {
            for (JsonElement el : m.getAsJsonArray("elements")) {
                for (String k : List.of("from", "to")) {
                    for (JsonElement v : el.getAsJsonObject().getAsJsonArray(k)) {
                        eis(fout, ref + ": element outside -16..32", v.getAsDouble() >= -16 && v.getAsDouble() <= 32);
                    }
                }
                for (Map.Entry<String, JsonElement> f : el.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    eis(fout, ref + ": face texture", t.has(f.getValue().getAsJsonObject().get("texture").getAsString().substring(1)));
                    for (JsonElement v : f.getValue().getAsJsonObject().getAsJsonArray("uv")) {
                        eis(fout, ref + ": uv outside 0..16", v.getAsDouble() >= 0 && v.getAsDouble() <= 16);
                    }
                }
            }
        }
    }

    private static void item(List<String> fout, String id) {
        JsonObject i = json("items/" + id + ".json");
        if (i == null) {
            fout.add("item " + id);
        } else {
            model(fout, i.getAsJsonObject("model").get("model").getAsString());
        }
    }

    /** Names, models, textures of everything. */
    @GuhTest(template = "empty", batch = B)
    public static void alles(GameTestHelper helper) {
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        eis(fout, "six hats, five other pieces, 21 deco blocks", Z9Kleren.HOOFD.size() == 6 && Z9Kleren.STUKKEN.size() == 5 && Z9Sier.ids().size() == 21);
        for (Map.Entry<String, String> h : Z9Kleren.HOOFD.entrySet()) {
            Cosmetica.Ding d = Cosmetica.van(Z9Kleren.hoofdId(h.getKey()));
            eis(fout, h + ": in the wardrobe", d != null && d.soort() == Cosmetica.Soort.ACCESSOIRE && Garderobe.zone(d) == 9 && Z9Ids.SPROOKJES.contains(h.getValue()));
            if (d != null) {
                eis(fout, h + ": texts", taal.has(d.naamKey()) && taal.has(d.bronKey()));
                eis(fout, h + ": unseen while zone 9 is shut", !Garderobe.zichtbaar(d, false, 8) && Garderobe.zichtbaar(d, false, 9) && Garderobe.zichtbaar(d, true, 1));
                eis(fout, h + ": the hidden tale stays secret", d.geheim() == h.getValue().equals("doorn"));
            }
            item(fout, "vr_t_kleding_accessoire_z9_" + h.getKey());
        }
        for (Z9Kleren.Stuk s : Z9Kleren.STUKKEN.values()) {
            eis(fout, s.id() + ": texts", taal.has(s.naamKey()) && taal.has(s.naamKey() + ".bron") && taal.has(s.naamKey() + ".grap"));
            eis(fout, s.id() + ": tale", s.plek() == Z9Kleren.Plek.RUG ? s.sprookje().isEmpty() : Z9Ids.SPROOKJES.contains(s.sprookje()));
        }
        for (String m : List.of("onderbroek_band", "onderbroek_l", "onderbroek_r", "linkerlaars_l", "linkerlaars_r", "muiltje", "naamkaartje", "zwanenvleugels_dicht",
                "zwanenvleugels_open")) {
            item(fout, "vr_z9_kleren_" + m);
        }
        for (String id : Z9Sier.ids()) {
            Block b = Z9Sier.blok(id);
            String pad = BuiltInRegistries.BLOCK.getKey(b).getPath();
            eis(fout, id + ": id", pad.equals("vr_z9_sier_" + id));
            eis(fout, id + ": name + line", taal.has("block.guhs." + pad) && taal.has(Z9Kleren.P + "sier." + id)
                    && b.asItem().getDescriptionId().equals("block.guhs." + pad) && Z9Sier.stapel(id, 1).has(DataComponents.LORE));
            item(fout, pad);
            JsonObject bs = json("blockstates/" + pad + ".json");
            eis(fout, id + ": block states", bs != null);
            if (bs != null) {
                modellen(bs, r -> model(fout, r));
            }
            eis(fout, id + ": loot", helper.getLevel().getServer().reloadableRegistries().getLootTable(b.getLootTable().orElseThrow()) != LootTable.EMPTY);
            eis(fout, id + ": may go home, may be placed in a house", ThuisWaren.mag(Z9Sier.stapel(id, 1)) && Rechten.decoBlok(b.defaultBlockState())
                    && Rechten.decoItem(Z9Sier.stapel(id, 1)));
        }
        for (String t : List.of(Z9Beloningen.VERTELLER, Z9Beloningen.LEZER, Z9Beloningen.UITSLAPER, Z9Beloningen.BIGGUH, Z9Beloningen.BENDE)) {
            Titels.Titel ti = Titels.van(t);
            eis(fout, t + ": title", ti != null && taal.has(ti.naamSleutel()) && taal.has("gui.guhs.titels.hint." + t)
                    && BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(ti.icoon())));
        }
        taal.getLanguageData().forEach((k, v) -> {
            if (k.startsWith(Z9Kleren.P) || k.contains("vr_z9_sier") || k.contains(".z9_")) {
                eis(fout, k + ": a long dash", v.indexOf('—') < 0 && v.indexOf('–') < 0);
            }
        });
        for (String k : List.of("kleding.tab.kleren", "z9spullen.kleren.nieuw", "z9spullen.kleren.leeg", "z9spullen.kleren.uit", "z9spullen.sier.thuis", "z9spullen.sier.aantal")) {
            eis(fout, k, taal.has("vadsrijk." + k));
        }
        af(helper, fout);
    }

    /** Every "model" string of a block state file. */
    private static void modellen(JsonElement e, java.util.function.Consumer<String> c) {
        if (e.isJsonObject()) {
            e.getAsJsonObject().entrySet().forEach(x -> {
                if (x.getKey().equals("model")) {
                    c.accept(x.getValue().getAsString());
                } else {
                    modellen(x.getValue(), c);
                }
            });
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> modellen(x, c));
        }
    }

    /** Unlocking, wearing, the three places, loans. */
    @GuhTest(template = "empty", batch = B)
    public static void dragen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        eis(fout, "not yours: not on", !Z9Kleren.kies(p, "voeten", "muiltje") && Z9Kleren.uiterlijk(p).isEmpty());
        eis(fout, "unlock once", Z9Kleren.ontgrendel(p, "muiltje", true) && !Z9Kleren.ontgrendel(p, "muiltje", true) && !Z9Kleren.ontgrendel(p, "bestaatniet", true));
        eis(fout, "the wings are never yours", !Z9Kleren.ontgrendel(p, Z9Kleren.VLEUGELS, true));
        for (String s : List.of("linkerlaarzen", "onderbroek", "naamkaartje")) {
            eis(fout, s, Z9Kleren.ontgrendel(p, s, false));
        }
        eis(fout, "its own place only", !Z9Kleren.kies(p, "benen", "muiltje") && !Z9Kleren.kies(p, "rug", Z9Kleren.VLEUGELS) && !Z9Kleren.kies(p, "onzin", "muiltje"));
        eis(fout, "all three at once", Z9Kleren.kies(p, "voeten", "muiltje") && Z9Kleren.kies(p, "benen", "onderbroek") && Z9Kleren.kies(p, "borst", "naamkaartje"));
        CompoundTag u = Z9Kleren.uiterlijk(p);
        eis(fout, "others see it: " + u, u.getStringOr("voeten", "").equals("muiltje") && u.getStringOr("benen", "").equals("onderbroek") && u.getStringOr("borst", "").equals("naamkaartje"));
        eis(fout, "boots replace the slipper", Z9Kleren.kies(p, "voeten", "linkerlaarzen") && Z9Kleren.keuze(p, Z9Kleren.Plek.VOETEN).equals("linkerlaarzen"));
        eis(fout, "off", Z9Kleren.kies(p, "voeten", "") && !Z9Kleren.uiterlijk(p).contains("voeten"));
        eis(fout, "no stats, nothing in the bag", p.getInventory().isEmpty() && p.getArmorValue() == 0);
        // hats through the wardrobe itself
        for (String h : Z9Kleren.HOOFD.keySet()) {
            String id = Z9Kleren.hoofdId(h);
            eis(fout, h + ": not yet", !Kledingkast.kies(p, Cosmetica.Soort.ACCESSOIRE, id));
            eis(fout, h + ": on", Kledingkast.ontgrendel(p, id, false) && Kledingkast.kies(p, Cosmetica.Soort.ACCESSOIRE, id)
                    && Kledingkast.uiterlijk(p).getStringOr("hoofd", "").equals(id));
        }
        // loans
        QuestMotor.ACTIES.get("z9_leen").accept(p, Z9Kleren.VLEUGELS + ":60");
        eis(fout, "wings for a minute", Z9Kleren.leent(p, Z9Kleren.VLEUGELS) && Z9Kleren.uiterlijk(p).getStringOr("leen", "").equals(Z9Kleren.VLEUGELS));
        Z9Kleren.verloop(p, Z9Kleren.tik(p) + 59 * 20);
        eis(fout, "not over yet", Z9Kleren.leent(p, Z9Kleren.VLEUGELS));
        Z9Kleren.verloop(p, Z9Kleren.tik(p) + 60 * 20);
        eis(fout, "over", !Z9Kleren.leent(p, Z9Kleren.VLEUGELS) && !Z9Kleren.uiterlijk(p).contains("leen"));
        eis(fout, "a hat and pants on loan", Z9Kleren.leen(p, "papierenkroon", 300) && Z9Kleren.leen(p, "onderbroek", 300) && Z9Kleren.uiterlijk(p).getStringOr("leen", "").contains(","));
        QuestMotor.ACTIES.get("z9_leen").accept(p, "weg");
        eis(fout, "given back, own pants still on", Z9Kleren.uiterlijk(p).getStringOr("benen", "").equals("onderbroek") && !Z9Kleren.leent(p, "onderbroek"));
        for (String onzin : List.of("", "bestaatniet:60", "muiltje:niks", "muiltje:-3")) {
            QuestMotor.ACTIES.get("z9_leen").accept(p, onzin);
        }
        QuestMotor.ACTIES.get("z9_leen").accept(p, null);
        eis(fout, "nonsense is ignored", !Z9Kleren.leent(p, "bestaatniet"));
        Z9Kleren.uitgelogd(p.getUUID());
        eis(fout, "logged out: nothing on loan", !Z9Kleren.leent(p, "muiltje"));
        KledingData.wis(p);
        eis(fout, "wiped", Z9Kleren.uiterlijk(p).isEmpty() && !Z9Kleren.heeft(p, "onderbroek"));
        af(helper, fout);
    }

    /** Every closing line gives its things, once. */
    @GuhTest(template = "empty", batch = B)
    public static void beloningen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        Z9Beloningen.check(p);
        eis(fout, "nothing for nothing", Post.aantal(p) == 0 && Z9Kleren.HOOFD.keySet().stream().noneMatch(h -> Kledingkast.heeft(p, Z9Kleren.hoofdId(h))));
        Map<String, String> titel = Map.of("doorn", Z9Beloningen.UITSLAPER, "bigguhs", Z9Beloningen.BIGGUH, "guhbin", Z9Beloningen.BENDE);
        Map<String, Integer> verwacht = new HashMap<>();
        for (String tale : Z9Ids.SPROOKJES) {
            int voor = Post.aantal(p);
            if (titel.containsKey(tale)) {
                eis(fout, tale + ": no title yet", !Titels.heeft(p, Titels.van(titel.get(tale))));
            }
            Z9Stand.zetSlot(p, tale, true);
            verwacht.put(tale, Z9Beloningen.SIER.getOrDefault(tale, Map.of()).size());
            eis(fout, tale + ": deco by post " + (Post.aantal(p) - voor), Post.aantal(p) - voor == verwacht.get(tale));
            Z9Kleren.HOOFD.forEach((h, t) -> eis(fout, tale + "/" + h, Kledingkast.heeft(p, Z9Kleren.hoofdId(h)) == Z9Stand.slot(p, t)));
            Z9Kleren.STUKKEN.values().forEach(s -> eis(fout, tale + "/" + s.id(), Z9Kleren.heeft(p, s.id()) == (!s.sprookje().isEmpty() && Z9Stand.slot(p, s.sprookje()))));
            if (titel.containsKey(tale)) {
                eis(fout, tale + ": title", Titels.heeft(p, Titels.van(titel.get(tale))));
            }
            eis(fout, tale + ": Verteller only at the end", Titels.heeft(p, Titels.van(Z9Beloningen.VERTELLER)) == Z9Stand.alle(p));
        }
        eis(fout, "ten tales give something to see", Stream.of("alice", "balzaal", "laars").allMatch(t -> verwacht.get(t) == 0) && verwacht.get("blubs") == 8 && verwacht.get("bigguhs") == 3);
        int alles = Post.aantal(p);
        Z9Stand.zetSlot(p, "toren", false);
        Z9Stand.zetSlot(p, "toren", true);
        Z9Beloningen.check(p);
        eis(fout, "never twice", Post.aantal(p) == alles);
        eis(fout, "strips: not all", !Titels.heeft(p, Titels.van(Z9Beloningen.LEZER)));
        for (int k = 1; k <= Z9Ids.STROOKJES; k++) {
            Z9Stand.zetStrook(p, k, true);
        }
        eis(fout, "all strips", Titels.heeft(p, Titels.van(Z9Beloningen.LEZER)));
        Z9Beloningen.check(p);
        Questlog.wisAlles(p);   // (another character of the same account)
        eis(fout, "the account keeps its titles", Titels.heeft(p, Titels.van(Z9Beloningen.LEZER)) && Titels.heeft(p, Titels.van(Z9Beloningen.VERTELLER)));
        QuestMotor.ACTIES.get("z9_sier").accept(p, "zakdoek");
        QuestMotor.ACTIES.get("z9_sier").accept(p, "zakdoek");
        QuestMotor.ACTIES.get("z9_sier").accept(p, "bestaatniet:3");
        QuestMotor.ACTIES.get("z9_sier").accept(p, null);
        eis(fout, "the handkerchief once", Post.aantal(p) == alles + 1);
        af(helper, fout);
    }

    /** Placing: facing, hanging, the ends of ribbon, curtain and thread; every block drops itself. */
    @GuhTest(template = "empty", batch = B)
    public static void plaatsen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        BlockPos a = helper.absolutePos(new BlockPos(1, 2, 1));
        for (BlockPos q : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(1, 1, 1))) {
            sl.setBlockAndUpdate(q, Blocks.AIR.defaultBlockState());
        }
        for (String id : Z9Sier.ids()) {
            BlockState s = zet(p, sl, id, a.below(), Direction.UP);
            eis(fout, id + ": on the floor", s.is(Z9Sier.blok(id)));
            List<ItemStack> d = Block.getDrops(s, sl, a, null);
            eis(fout, id + ": drops itself " + d, d.size() == 1 && d.get(0).is(Z9Sier.blok(id).asItem()) && d.get(0).getCount() == 1);
            for (Rotation r : Rotation.values()) {
                eis(fout, id + ": turns", s.rotate(r).is(Z9Sier.blok(id)) && !s.rotate(r).getShape(sl, a).isEmpty());
            }
            sl.setBlockAndUpdate(a, Blocks.AIR.defaultBlockState());
        }
        sl.setBlockAndUpdate(a.south(), Blocks.STONE.defaultBlockState());
        for (String id : Stream.concat(Stream.of("groepsfoto", "eerste_sok", "kaftgordijn"), Z9Sier.HANDDOEKJES.stream()).toList()) {
            BlockState s = zet(p, sl, id, a.south(), Direction.NORTH);
            eis(fout, id + ": hangs on the wall: " + s, s.is(Z9Sier.blok(id)) && s.getValue(Z9SierBlokken.FACING) == Direction.NORTH
                    && s.getShape(sl, a).max(Direction.Axis.Z) == 1 && s.getCollisionShape(sl, a).isEmpty());
            sl.setBlockAndUpdate(a, Blocks.AIR.defaultBlockState());
        }
        // the curtain
        BlockState g = Z9Sier.blok("kaftgordijn").defaultBlockState();
        sl.setBlockAndUpdate(a, g);
        BlockState boven = zet(p, sl, "kaftgordijn", a, Direction.UP, a.above());
        eis(fout, "curtain: the top has the rail, the bottom the hem", boven.getValue(Z9SierBlokken.BOVEN) && !boven.getValue(Z9SierBlokken.ONDER)
                && !sl.getBlockState(a).getValue(Z9SierBlokken.BOVEN) && sl.getBlockState(a).getValue(Z9SierBlokken.ONDER) && boven.getValue(Z9SierBlokken.FACING) == Direction.NORTH);
        sl.setBlockAndUpdate(a.above(), Blocks.AIR.defaultBlockState());
        eis(fout, "curtain alone again", sl.getBlockState(a).getValue(Z9SierBlokken.BOVEN));
        sl.setBlockAndUpdate(a, Blocks.AIR.defaultBlockState());
        sl.setBlockAndUpdate(a.south(), Blocks.AIR.defaultBlockState());
        // the ribbon
        BlockState l = Z9Sier.blok("leeslint").defaultBlockState();
        sl.setBlockAndUpdate(a, l);
        sl.setBlockAndUpdate(a.south(), l);
        eis(fout, "ribbon: a tail at each end only", sl.getBlockState(a).getValue(Z9SierBlokken.EIND_A) && !sl.getBlockState(a).getValue(Z9SierBlokken.EIND_B));
        BlockState gedraaid = sl.getBlockState(a).rotate(Rotation.CLOCKWISE_180);
        eis(fout, "ribbon turned round", !gedraaid.getValue(Z9SierBlokken.EIND_A) && gedraaid.getValue(Z9SierBlokken.EIND_B));
        sl.setBlockAndUpdate(a.south(), Blocks.AIR.defaultBlockState());
        eis(fout, "ribbon alone again", sl.getBlockState(a).getValue(Z9SierBlokken.EIND_B));
        sl.setBlockAndUpdate(a, Blocks.AIR.defaultBlockState());
        // the thread
        sl.setBlockAndUpdate(a.below(), Blocks.STONE.defaultBlockState());
        BlockState dr = zet(p, sl, "gouden_draad", a.below(), Direction.UP);
        eis(fout, "thread: tied to what it was put on", dr.getValue(Z9SierBlokken.Draad.kant(Direction.DOWN)) && !dr.getValue(Z9SierBlokken.Draad.kant(Direction.NORTH)));
        sl.setBlockAndUpdate(a.north(), Z9Sier.blok("gouden_draad").defaultBlockState());
        eis(fout, "thread: joins the next", sl.getBlockState(a).getValue(Z9SierBlokken.Draad.kant(Direction.NORTH)));
        sl.setBlockAndUpdate(a.north(), Blocks.AIR.defaultBlockState());
        sl.setBlockAndUpdate(a.below(), Blocks.AIR.defaultBlockState());
        eis(fout, "thread: loose again, it stays", sl.getBlockState(a) == Z9Sier.blok("gouden_draad").defaultBlockState());
        sl.setBlockAndUpdate(a, Blocks.AIR.defaultBlockState());
        af(helper, fout);
    }

    private static BlockState zet(ServerPlayer p, ServerLevel sl, String id, BlockPos tegen, Direction kant) {
        return zet(p, sl, id, tegen, kant, tegen.relative(kant));
    }

    /** Places a deco block by hand (the clicked block may be air: then it goes there as if against its face). */
    private static BlockState zet(ServerPlayer p, ServerLevel sl, String id, BlockPos tegen, Direction kant, BlockPos doel) {
        boolean leeg = sl.getBlockState(tegen).isAir();
        if (leeg) {
            sl.setBlockAndUpdate(tegen, Blocks.STONE.defaultBlockState());
        }
        ItemStack s = Z9Sier.stapel(id, 2);
        ((BlockItem) s.getItem()).place(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, s, new BlockHitResult(Vec3.atCenterOf(tegen).relative(kant, 0.5), kant, tegen, false)));
        BlockState uit = sl.getBlockState(doel);
        if (leeg) {
            sl.setBlockAndUpdate(tegen, Blocks.AIR.defaultBlockState());
        }
        return uit;
    }
}
