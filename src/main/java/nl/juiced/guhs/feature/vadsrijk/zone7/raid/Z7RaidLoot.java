package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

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
 * Z7-RAID: raid-tier loot (lv 70), like zone 6: EVERY clear gives a chest per player, own loot, no rolling.
 * <ul>
 *   <li><b>Galmkoper-set</b> (Legendarisch, 4 pieces: a posh copper top hat with gauges, a brass-buttoned waistcoat, striped
 *       trousers with valves, steam boots): 2 pieces "+17 Verdediging en +170 Vads", 4 pieces "Schade tegen bazen +10%".</li>
 *   <li><b>Named</b>: Galmzwaard (Ridder), Omroepboog (Jager), Stemvorkstaf (Magier), Wijsneus' Monocle (ketting, Guhddelijk).</li>
 *   <li><b>De Keizersring van de Wijsvinger</b> ({@link #KEIZERSRING}): the first clear, always (and again on a clear when it is
 *       no longer in your bag). One of the four rings for the Keizerzone ({@link Keizersringen}).</li>
 *   <li>Rare: the Toeterreplica (guild trophy) 12 % (first clear sure); the Tandwielspin mount = the rijdieren slice's roll
 *       (Z7RaidHaken, 10 % + pity).</li>
 *   <li>Titles: "Stiltebreker" (first clear), "Luidspreker" (a clear without fainting once).</li>
 * </ul>
 */
public final class Z7RaidLoot {
    public static final int LEVEL = 70;
    public static final List<String> STUKKEN = List.of("galmkoper_hoed", "galmkoper_vest", "galmkoper_broek", "galmkoper_laarzen");
    public static final List<Slot> SLOTS = List.of(Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN);
    public static final String UITERLIJK = "vr_z7raid_galmkoper";
    public static final double KANS_REPLICA = 0.12, KANS_MONOCLE = 0.015, KANS_WAPEN = 0.30;
    public static final double BAAS_FACTOR = 1.10;

    private Z7RaidLoot() {
    }

    /** The Keizersring item: a keepsake with its story; the ring itself is a flag on the character. */
    public static class Ring extends Item {
        public Ring(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> t, TooltipFlag flag) {
            t.accept(Component.translatable("item.guhs.vr_z7raid_keizersring.uitleg.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            t.accept(Component.translatable("item.guhs.vr_z7raid_keizersring.uitleg.2").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static DeferredItem<Item> wapen(String id) {
        return Z7RaidRegistry.ITEMS.registerItem("vr_z7raid_" + id, p -> new BazenLoot.BaasItem(p, "z7raid_" + id), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    public static final List<DeferredItem<Item>> SET_ITEMS = new ArrayList<>();

    static {
        for (int i = 0; i < STUKKEN.size(); i++) {
            Slot s = SLOTS.get(i);
            String id = STUKKEN.get(i);
            SET_ITEMS.add(Z7RaidRegistry.ITEMS.registerItem("vr_z7raid_" + id, p -> new BazenLoot.BaasItem(p, "z7raid_" + id),
                    () -> KernRegistry.harnasEigenschappen(s, UITERLIJK)));
        }
    }

    public static final DeferredItem<Item> GALMZWAARD = wapen("galmzwaard");
    public static final DeferredItem<Item> OMROEPBOOG = wapen("omroepboog");
    public static final DeferredItem<Item> STEMVORKSTAF = wapen("stemvorkstaf");
    public static final DeferredItem<Item> MONOCLE = Z7RaidRegistry.ITEMS.registerItem("vr_z7raid_monocle", p -> new BazenLoot.BaasItem(p, "z7raid_monocle"),
            () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> REPLICA = Z7RaidRegistry.ITEMS.registerItem("vr_z7raid_toeterreplica", BazenLoot.Trofee::new,
            () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> KEIZERSRING = Z7RaidRegistry.ITEMS.registerItem("vr_z7raid_keizersring", Ring::new,
            () -> new Item.Properties().stacksTo(1));

    static void typen() {
        Object[][] set = {
                {Stat.VERDEDIGING, 26, Stat.VADS, 162, Stat.WIJSHEID, 11, Stat.KRACHT, 11},
                {Stat.VERDEDIGING, 39, Stat.VADS, 248, Stat.ELEMENTWEERSTAND, 11},
                {Stat.VERDEDIGING, 32, Stat.VADS, 205, Stat.BEHENDIGHEID, 11},
                {Stat.VERDEDIGING, 22, Stat.VADS, 140, Stat.LOOPSNELHEID, 6}};
        for (int i = 0; i < STUKKEN.size(); i++) {
            Object[] s = set[i];
            Stats basis = Stats.van(s), groei = Stats.van((Stat) s[0], ((Number) s[1]).doubleValue() * 0.1, (Stat) s[2], ((Number) s[3]).doubleValue() * 0.08);
            BasisTypes.registreer(new BasisType("z7raid_" + STUKKEN.get(i), "guhs:vr_z7raid_" + STUKKEN.get(i), SLOTS.get(i), "harnas", null, Element.ROZE, 0, 0, basis,
                    groei, 1));
        }
        BasisTypes.registreer(BasisType.wapen("z7raid_galmzwaard", "guhs:vr_z7raid_galmzwaard", "zwaard", Klassen.RIDDER, Element.ROZE, 11.4, 2.0,
                Stats.van(Stat.KRACHT, 16, Stat.VERDEDIGING, 13, Stat.KRITIEK, 4), Stats.van(Stat.KRACHT, 1.1), 1));
        BasisTypes.registreer(BasisType.wapen("z7raid_omroepboog", "guhs:vr_z7raid_omroepboog", "boog", Klassen.JAGER, Element.ROZE, 11.2, 2.0,
                Stats.van(Stat.BEHENDIGHEID, 16, Stat.KRITIEK, 8), Stats.van(Stat.BEHENDIGHEID, 1.1), 1));
        BasisTypes.registreer(BasisType.wapen("z7raid_stemvorkstaf", "guhs:vr_z7raid_stemvorkstaf", "staf", Klassen.MAGIER, Element.ROZE, 11.2, 2.0,
                Stats.van(Stat.WIJSHEID, 17, Stat.HEALKRACHT, 13, Stat.ELEMENTSCHADE, 6), Stats.van(Stat.WIJSHEID, 1.1), 1));
        BasisTypes.registreer(BasisType.sieraad("z7raid_monocle", "guhs:vr_z7raid_monocle", Slot.KETTING,
                Stats.van(Stat.KRITIEK, 9, Stat.WIJSHEID, 12, Stat.ELEMENTWEERSTAND, 8), Stats.van(Stat.KRITIEK, 0.13), 1));
    }

    // ---- the set ---------------------------------------------------------------------------------------------------------

    public static int stukken(LivingEntity e) {
        if (!(e instanceof Player p)) {
            return 0;
        }
        int n = 0;
        for (EquipmentSlot es : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Uitrusting u = Rollen.van(p.getItemBySlot(es));
            if (u != null && !u.verpluisd() && u.type().startsWith("z7raid_galmkoper")) {
                n++;
            }
        }
        return Math.min(4, n);
    }

    public static Stats stats(Player p) {
        Stats s = new Stats();
        if (stukken(p) >= 2) {
            s.plus(Stat.VERDEDIGING, 17);
            s.plus(Stat.VADS, 170);
        }
        return s;
    }

    // ---- chests -----------------------------------------------------------------------------------------------------------

    public static ItemStack setStuk(int i, RandomSource r) {
        BasisType t = BasisTypes.van("z7raid_" + STUKKEN.get(i));
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.LEGENDARISCH, r).metGebonden(true));
    }

    public static ItemStack wapenVoor(ServerPlayer p, RandomSource r) {
        String k = Spelers.data(p).klasse;
        String id = Klassen.JAGER.equals(k) ? "z7raid_omroepboog" : Klassen.MAGIER.equals(k) ? "z7raid_stemvorkstaf" : "z7raid_galmzwaard";
        BasisType t = BasisTypes.van(id);
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.LEGENDARISCH, r).metGebonden(true));
    }

    public static ItemStack monocle(RandomSource r) {
        BasisType t = BasisTypes.van("z7raid_monocle");
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.GUHDDELIJK, r).metGebonden(true));
    }

    static int ontbrekend(ServerPlayer p, RandomSource r) {
        List<Integer> mist = new ArrayList<>();
        for (int i = 0; i < STUKKEN.size(); i++) {
            String type = "z7raid_" + STUKKEN.get(i);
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
        return new LootTabel.Resultaat(items, 800 + r.nextInt(400));
    }

    /** The clear chest (every clear) + the Keizersring. */
    public static LootTabel.Resultaat clearKist(ServerPlayer p, @Nullable Z7Raid.Groep g, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        CompoundTag extra = Spelers.data(p).extra("z7raid");
        boolean eerste = !extra.getBooleanOr("clear", false);
        items.add(setStuk(ontbrekend(p, r), r));
        if (eerste || r.nextDouble() < KANS_WAPEN) {
            items.add(wapenVoor(p, r));
        }
        if (eerste || r.nextDouble() < KANS_REPLICA) {
            items.add(new ItemStack(REPLICA.get()));
        }
        if (!Keizersringen.heeft(p, "wijsvinger") || !heeftRingItem(p)) {
            boolean nieuw = !Keizersringen.heeft(p, "wijsvinger");
            Keizersringen.geef(p, "wijsvinger");
            items.add(new ItemStack(KEIZERSRING.get()));
            if (nieuw) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.loot.keizersring", Keizersringen.aantal(p)).withStyle(ChatFormatting.LIGHT_PURPLE,
                        ChatFormatting.BOLD));
            }
        }
        if (r.nextDouble() < KANS_MONOCLE) {
            items.add(monocle(r));
            if (p.level() instanceof ServerLevel sl) {
                sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.z7raid.loot.monocle", p.getDisplayName())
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
        return new LootTabel.Resultaat(uit, 2800 + r.nextInt(1000));
    }

    static void titels(ServerPlayer p, Z7Raid.Groep g) {
        Spelers.data(p).gezien.add("z7raid:stiltebreker");
        if (!g.flauw.contains(p.getUUID())) {
            Spelers.data(p).gezien.add("z7raid:luidspreker");
        }
    }

    public static boolean heeftTitel(Player p, String t) {
        return p instanceof ServerPlayer sp && Spelers.data(sp).gezien.contains("z7raid:" + t);
    }
}
