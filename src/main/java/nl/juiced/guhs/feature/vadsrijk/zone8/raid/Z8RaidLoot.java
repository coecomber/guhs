package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.registries.DeferredItem;
import nl.juiced.guhs.feature.vadsrijk.bazen.BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;

/**
 * Z8-RAID: raid-tier loot (lv 80), like zones 6 and 7: EVERY clear gives a chest per player, own loot, no rolling.
 * <ul>
 *   <li><b>Pronkblik-set</b> (Legendarisch, 4 pieces, "Blik, maar met trots gedragen."): 2 pieces "+21 Verdediging en +210 Vads", 4 pieces
 *       "Schade tegen bazen +10%".</li>
 *   <li><b>Named</b>: Kaasmes van Brie (Ridder), Plopkanon (Jager), Vaandelstaf (Magier), Medaille Nummer 413 (ketting, Guhddelijk).</li>
 *   <li><b>De Keizersring van de Lange Vinger</b> ({@link #KEIZERSRING}): the first clear, always (and again on a clear when it is no
 *       longer in your bag); {@code nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen.geef(p, "langevinger")}.</li>
 *   <li>Rare: the Stempelreplica (guild trophy) 12 % (first clear sure).</li>
 *   <li>Titles: "Blufdoorziener" (first clear), "Ongedeukt" (a clear without fainting once).</li>
 * </ul>
 */
public final class Z8RaidLoot {
    public static final int LEVEL = 80;
    public static final List<String> STUKKEN = List.of("pronkblik_helm", "pronkblik_borstplaat", "pronkblik_beenplaten", "pronkblik_laarzen");
    public static final List<Slot> SLOTS = List.of(Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN);
    public static final String UITERLIJK = "vr_z8raid_pronkblik";
    public static final double KANS_REPLICA = 0.12, KANS_MEDAILLE = 0.015, KANS_WAPEN = 0.30;
    public static final double BAAS_FACTOR = 1.10;

    private Z8RaidLoot() {
    }

    /** The Keizersring item: a keepsake with its story; the ring itself is a flag on the character. */
    public static class Ring extends Item {
        public Ring(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> t, TooltipFlag flag) {
            t.accept(Component.translatable("item.guhs.vr_z8raid_keizersring.uitleg.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            t.accept(Component.translatable("item.guhs.vr_z8raid_keizersring.uitleg.2").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static DeferredItem<Item> wapen(String id) {
        return Z8RaidRegistry.ITEMS.registerItem("vr_z8raid_" + id, p -> new BazenLoot.BaasItem(p, "z8raid_" + id), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    public static final List<DeferredItem<Item>> SET_ITEMS = new ArrayList<>();

    static {
        for (int i = 0; i < STUKKEN.size(); i++) {
            Slot s = SLOTS.get(i);
            String id = STUKKEN.get(i);
            SET_ITEMS.add(Z8RaidRegistry.ITEMS.registerItem("vr_z8raid_" + id, p -> new BazenLoot.BaasItem(p, "z8raid_" + id),
                    () -> KernRegistry.harnasEigenschappen(s, UITERLIJK)));
        }
    }

    public static final DeferredItem<Item> KAASMES = wapen("kaasmes");
    public static final DeferredItem<Item> PLOPKANON = wapen("plopkanon");
    public static final DeferredItem<Item> VAANDELSTAF = wapen("vaandelstaf");
    public static final DeferredItem<Item> MEDAILLE = Z8RaidRegistry.ITEMS.registerItem("vr_z8raid_medaille", p -> new BazenLoot.BaasItem(p, "z8raid_medaille"),
            () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> REPLICA = Z8RaidRegistry.ITEMS.registerItem("vr_z8raid_stempelreplica", BazenLoot.Trofee::new,
            () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> KEIZERSRING = Z8RaidRegistry.ITEMS.registerItem("vr_z8raid_keizersring", Ring::new,
            () -> new Item.Properties().stacksTo(1));

    static void typen() {
        Object[][] set = {
                {Stat.VERDEDIGING, 31, Stat.VADS, 196, Stat.WIJSHEID, 13, Stat.KRACHT, 13},
                {Stat.VERDEDIGING, 47, Stat.VADS, 298, Stat.ELEMENTWEERSTAND, 13},
                {Stat.VERDEDIGING, 38, Stat.VADS, 246, Stat.BEHENDIGHEID, 13},
                {Stat.VERDEDIGING, 26, Stat.VADS, 168, Stat.LOOPSNELHEID, 6}};
        for (int i = 0; i < STUKKEN.size(); i++) {
            Object[] s = set[i];
            Stats basis = Stats.van(s), groei = Stats.van((Stat) s[0], ((Number) s[1]).doubleValue() * 0.1, (Stat) s[2], ((Number) s[3]).doubleValue() * 0.08);
            BasisTypes.registreer(new BasisType("z8raid_" + STUKKEN.get(i), "guhs:vr_z8raid_" + STUKKEN.get(i), SLOTS.get(i), "harnas", null, Element.GEEN, 0, 0, basis,
                    groei, 1));
        }
        BasisTypes.registreer(BasisType.wapen("z8raid_kaasmes", "guhs:vr_z8raid_kaasmes", "zwaard", Klassen.RIDDER, Element.GEEN, 11.6, 2.05,
                Stats.van(Stat.KRACHT, 19, Stat.VERDEDIGING, 15, Stat.KRITIEK, 4), Stats.van(Stat.KRACHT, 1.1), 1));
        BasisTypes.registreer(BasisType.wapen("z8raid_plopkanon", "guhs:vr_z8raid_plopkanon", "boog", Klassen.JAGER, Element.GEEN, 11.4, 2.05,
                Stats.van(Stat.BEHENDIGHEID, 19, Stat.KRITIEK, 8), Stats.van(Stat.BEHENDIGHEID, 1.1), 1));
        BasisTypes.registreer(BasisType.wapen("z8raid_vaandelstaf", "guhs:vr_z8raid_vaandelstaf", "staf", Klassen.MAGIER, Element.GEEN, 11.4, 2.05,
                Stats.van(Stat.WIJSHEID, 20, Stat.HEALKRACHT, 15, Stat.ELEMENTSCHADE, 6), Stats.van(Stat.WIJSHEID, 1.1), 1));
        BasisTypes.registreer(BasisType.sieraad("z8raid_medaille", "guhs:vr_z8raid_medaille", Slot.KETTING,
                Stats.van(Stat.KRITIEK, 9, Stat.WIJSHEID, 14, Stat.ELEMENTWEERSTAND, 8), Stats.van(Stat.KRITIEK, 0.13), 1));
    }

    // ---- the set ---------------------------------------------------------------------------------------------------------

    public static int stukken(LivingEntity e) {
        if (!(e instanceof Player p)) {
            return 0;
        }
        int n = 0;
        for (EquipmentSlot es : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Uitrusting u = Rollen.van(p.getItemBySlot(es));
            if (u != null && !u.verpluisd() && u.type().startsWith("z8raid_pronkblik")) {
                n++;
            }
        }
        return Math.min(4, n);
    }

    public static Stats stats(Player p) {
        Stats s = new Stats();
        if (stukken(p) >= 2) {
            s.plus(Stat.VERDEDIGING, 21);
            s.plus(Stat.VADS, 210);
        }
        return s;
    }

    // ---- chests -----------------------------------------------------------------------------------------------------------

    public static ItemStack setStuk(int i, RandomSource r) {
        BasisType t = BasisTypes.van("z8raid_" + STUKKEN.get(i));
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.LEGENDARISCH, r).metGebonden(true));
    }

    public static ItemStack wapenVoor(ServerPlayer p, RandomSource r) {
        String k = Spelers.data(p).klasse;
        String id = Klassen.JAGER.equals(k) ? "z8raid_plopkanon" : Klassen.MAGIER.equals(k) ? "z8raid_vaandelstaf" : "z8raid_kaasmes";
        BasisType t = BasisTypes.van(id);
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.LEGENDARISCH, r).metGebonden(true));
    }

    public static ItemStack medaille(RandomSource r) {
        BasisType t = BasisTypes.van("z8raid_medaille");
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.GUHDDELIJK, r).metGebonden(true));
    }

    static int ontbrekend(ServerPlayer p, RandomSource r) {
        List<Integer> mist = new ArrayList<>();
        for (int i = 0; i < STUKKEN.size(); i++) {
            String type = "z8raid_" + STUKKEN.get(i);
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

    /** Bosses 1-2: coins + 30 % a set piece. */
    public static LootTabel.Resultaat baasKist(String baas, ServerPlayer p, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        if (r.nextDouble() < 0.3) {
            items.add(setStuk(ontbrekend(p, r), r));
        }
        return new LootTabel.Resultaat(items, 950 + r.nextInt(450));
    }

    /** The clear chest (every clear) + the Keizersring. */
    public static LootTabel.Resultaat clearKist(ServerPlayer p, @Nullable Z8Raid.Groep g, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        CompoundTag extra = Spelers.data(p).extra("z8raid");
        boolean eerste = !extra.getBooleanOr("clear", false);
        items.add(setStuk(ontbrekend(p, r), r));
        if (eerste || r.nextDouble() < KANS_WAPEN) {
            items.add(wapenVoor(p, r));
        }
        if (eerste || r.nextDouble() < KANS_REPLICA) {
            items.add(new ItemStack(REPLICA.get()));
        }
        if (!nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen.heeft(p, "langevinger") || !heeftRingItem(p)) {
            boolean nieuw = !nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen.heeft(p, "langevinger");
            nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen.geef(p, "langevinger");
            items.add(new ItemStack(KEIZERSRING.get()));
            if (nieuw) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.loot.keizersring", nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen.aantal(p)).withStyle(ChatFormatting.LIGHT_PURPLE,
                        ChatFormatting.BOLD));
            }
        }
        if (r.nextDouble() < KANS_MEDAILLE) {
            items.add(medaille(r));
            if (p.level() instanceof ServerLevel sl) {
                sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.z8raid.loot.medaille", p.getDisplayName())
                        .withStyle(ChatFormatting.LIGHT_PURPLE), false);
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
        return new LootTabel.Resultaat(uit, 3400 + r.nextInt(1200));
    }

    static void titels(ServerPlayer p, Z8Raid.Groep g) {
        Spelers.data(p).gezien.add("z8raid:blufdoorziener");
        if (!g.flauw.contains(p.getUUID())) {
            Spelers.data(p).gezien.add("z8raid:ongedeukt");
        }
    }

    public static boolean heeftTitel(Player p, String t) {
        return p instanceof ServerPlayer sp && Spelers.data(sp).gezien.contains("z8raid:" + t);
    }
}
