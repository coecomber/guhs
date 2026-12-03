package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.registries.DeferredItem;
import nl.juiced.guhs.feature.vadsrijk.bazen.BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;

/**
 * Zone 10 raid: raid-tier loot (lv 90; SPELEN10 5.5), like zones 6-8: EVERY clear gives a chest per player, own loot, no rolling.
 * <ul>
 *   <li><b>Raidset Persvilt</b> (Legendarisch, 4 pieces, felt and iron with a thumbprint as emblem): 2 pieces "+24 Verdediging en +240 Vads",
 *       4 pieces "Schade tegen bazen +10%". A piece in every clear chest (the ones you miss first), and 30 % in Knarsbeen's and Kwark's.</li>
 *   <li><b>De Keizersring van de Duim</b> ({@link #KEIZERSRING}): the first clear, always (and again on a clear when it is no longer in your
 *       bag); {@code Keizersringen.geef(p, "duim")}.</li>
 *   <li>Title <b>Duimbreed</b> ({@code vr_duimbreed}, first clear).</li>
 *   <li>Rare cosmetics (5 % per clear, never the first): the hat <b>Vingerhoedje</b> and the trail <b>Duimafdrukjes</b>, kept as flags
 *       {@code zone10raid:vingerhoedje} / {@code zone10raid:duimafdrukjes} (the Kledingkast lists them: a request in NOTITIES_Z10_RAID).</li>
 * </ul>
 */
public final class Z10RaidLoot {
    public static final int LEVEL = 90;
    public static final List<String> STUKKEN = List.of("persvilt_helm", "persvilt_jas", "persvilt_broek", "persvilt_klompen");
    public static final List<Slot> SLOTS = List.of(Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN);
    public static final String UITERLIJK = "vr_zone10_raid_persvilt";
    public static final String TITEL = "vr_duimbreed";
    public static final double KANS_SIER = 0.05, BAAS_FACTOR = 1.10;

    private Z10RaidLoot() {
    }

    /** The Keizersring item: a keepsake with its story; the ring itself is a flag on the character. */
    public static class Ring extends Item {
        public Ring(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> t, TooltipFlag flag) {
            t.accept(Component.translatable("item.guhs.vr_zone10_raid_keizersring.uitleg.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            t.accept(Component.translatable("item.guhs.vr_zone10_raid_keizersring.uitleg.2").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    public static final List<DeferredItem<Item>> SET_ITEMS = new ArrayList<>();

    static {
        for (int i = 0; i < STUKKEN.size(); i++) {
            Slot s = SLOTS.get(i);
            String id = STUKKEN.get(i);
            SET_ITEMS.add(Z10RaidRegistry.ITEMS.registerItem("vr_zone10_raid_" + id, p -> new BazenLoot.BaasItem(p, "zone10_raid_" + id),
                    () -> KernRegistry.harnasEigenschappen(s, UITERLIJK)));
        }
    }

    public static final DeferredItem<Item> KEIZERSRING = Z10RaidRegistry.ITEMS.registerItem("vr_zone10_raid_keizersring", Ring::new,
            () -> new Item.Properties().stacksTo(1));

    static void typen() {
        Object[][] set = {
                {Stat.VERDEDIGING, 35, Stat.VADS, 222, Stat.WIJSHEID, 15, Stat.KRACHT, 15},
                {Stat.VERDEDIGING, 53, Stat.VADS, 336, Stat.ELEMENTWEERSTAND, 15},
                {Stat.VERDEDIGING, 43, Stat.VADS, 278, Stat.BEHENDIGHEID, 15},
                {Stat.VERDEDIGING, 29, Stat.VADS, 190, Stat.LOOPSNELHEID, 6}};
        for (int i = 0; i < STUKKEN.size(); i++) {
            Object[] s = set[i];
            Stats basis = Stats.van(s), groei = Stats.van((Stat) s[0], ((Number) s[1]).doubleValue() * 0.1, (Stat) s[2], ((Number) s[3]).doubleValue() * 0.08);
            BasisTypes.registreer(new BasisType("zone10_raid_" + STUKKEN.get(i), "guhs:vr_zone10_raid_" + STUKKEN.get(i), SLOTS.get(i), "harnas", null,
                    Element.GEEN, 0, 0, basis, groei, 1));
        }
    }

    // ---- the set ---------------------------------------------------------------------------------------------------------

    public static int stukken(LivingEntity e) {
        if (!(e instanceof Player p)) {
            return 0;
        }
        int n = 0;
        for (EquipmentSlot es : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Uitrusting u = Rollen.van(p.getItemBySlot(es));
            if (u != null && !u.verpluisd() && u.type().startsWith("zone10_raid_persvilt")) {
                n++;
            }
        }
        return Math.min(4, n);
    }

    public static Stats stats(Player p) {
        Stats s = new Stats();
        if (stukken(p) >= 2) {
            s.plus(Stat.VERDEDIGING, 24);
            s.plus(Stat.VADS, 240);
        }
        return s;
    }

    // ---- chests -----------------------------------------------------------------------------------------------------------

    public static ItemStack setStuk(int i, RandomSource r) {
        BasisType t = BasisTypes.van("zone10_raid_" + STUKKEN.get(i));
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.LEGENDARISCH, r).metGebonden(true));
    }

    static int ontbrekend(ServerPlayer p, RandomSource r) {
        List<Integer> mist = new ArrayList<>();
        for (int i = 0; i < STUKKEN.size(); i++) {
            String type = "zone10_raid_" + STUKKEN.get(i);
            boolean heeft = false;
            for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
                Uitrusting u = Rollen.van(s);
                heeft |= u != null && u.type().equals(type);
            }
            for (EquipmentSlot es : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                Uitrusting u = Rollen.van(p.getItemBySlot(es));
                heeft |= u != null && u.type().equals(type);
            }
            if (!heeft) {
                mist.add(i);
            }
        }
        return mist.isEmpty() ? r.nextInt(STUKKEN.size()) : mist.get(r.nextInt(mist.size()));
    }

    static boolean heeftRingItem(ServerPlayer p) {
        for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
            if (s.is(KEIZERSRING.get())) {
                return true;
            }
        }
        return false;
    }

    /** Knarsbeen and Kwark: coins + 30 % a set piece. */
    public static LootTabel.Resultaat baasKist(String baas, ServerPlayer p, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        if (r.nextDouble() < 0.3) {
            items.add(setStuk(ontbrekend(p, r), r));
        }
        return new LootTabel.Resultaat(items, 1150 + r.nextInt(550));
    }

    /** The clear chest (every clear) + the Keizersring van de Duim. */
    public static LootTabel.Resultaat clearKist(ServerPlayer p, @Nullable Z10Raid.Groep g, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        CompoundTag extra = Spelers.data(p).extra(Z10Ids.RAID_DATA);
        boolean eerste = !extra.getBooleanOr("clear", false);
        items.add(setStuk(ontbrekend(p, r), r));
        if (!Keizersringen.heeft(p, Z10Ids.RING) || !heeftRingItem(p)) {
            boolean nieuw = !Keizersringen.heeft(p, Z10Ids.RING);
            Keizersringen.geef(p, Z10Ids.RING);
            items.add(new ItemStack(KEIZERSRING.get()));
            if (nieuw) {
                p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.loot.keizersring", Keizersringen.aantal(p)).withStyle(ChatFormatting.LIGHT_PURPLE,
                        ChatFormatting.BOLD));
            }
        }
        if (!eerste) {
            for (String sier : new String[] {"vingerhoedje", "duimafdrukjes"}) {
                if (r.nextDouble() < KANS_SIER && Spelers.data(p).gezien.add("zone10raid:" + sier) && p.level() instanceof ServerLevel sl) {
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.zone10raid.loot." + sier, p.getDisplayName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
        }
        extra.putBoolean("clear", true);
        extra.putInt("clears", extra.getIntOr("clears", 0) + 1);
        List<ItemStack> uit = new ArrayList<>();
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                uit.add(s);
            }
        }
        return new LootTabel.Resultaat(uit, 4200 + r.nextInt(1400));
    }

    static void titels(ServerPlayer p, Z10Raid.Groep g) {
        try {
            Cosmetica.geefTitel(p, TITEL);
        } catch (RuntimeException e) {
            // (the titles feature failed: the chest stands)
        }
    }

    public static boolean heeftTitel(ServerPlayer p) {
        return Cosmetica.heeftTitel(p, TITEL);
    }
}
