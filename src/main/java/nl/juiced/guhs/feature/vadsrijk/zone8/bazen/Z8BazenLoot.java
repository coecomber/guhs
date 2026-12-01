package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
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
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;

/**
 * The boss loot of zone 8 (this slice; the raid has its own). Everything from a chest is gebonden except trophies and the oil can.
 * <ul>
 *   <li><b>Field bosses</b> (lv 77-78): the economie table when there is one, one sure Episch+ piece of the field-boss set (the wezens
 *       slice's table, else the zone pool), the named rolls, Gouden Veren; the first kill: a named Legendary + the trophy (the Reus
 *       also his Oliekannetje, a decoration).</li>
 *   <li><b>De Kroonruine</b>: the minibosses one zone-8 piece for your class; Het Lege Harnas two + one of the dungeon set
 *       ({@code z8wezens:kroonwacht}) + the named rolls (first kill: a named Legendary + the trophy).</li>
 * </ul>
 * The effects of the named items: {@link Z8BazenEffecten}.
 */
public final class Z8BazenLoot {
    public static final double EPISCH_KANS = 0.15;

    private Z8BazenLoot() {
    }

    public record Benoemd(String type, DeferredItem<Item> item, Zeldzaamheid zeldzaamheid, String baas, double kans) {
    }

    private static DeferredItem<Item> wapen(String id, String type) {
        return Z8BazenRegistry.ITEMS.registerItem(id, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    private static DeferredItem<Item> harnas(String id, String type, Slot slot) {
        return Z8BazenRegistry.ITEMS.registerItem(id, p -> new BazenLoot.BaasItem(p, type), () -> KernRegistry.harnasEigenschappen(slot, null));
    }

    private static DeferredItem<Item> sieraad(String id, String type) {
        return Z8BazenRegistry.ITEMS.registerItem(id, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1));
    }

    public static final DeferredItem<Item> STILSTAANDER = wapen("vr_z8_baas_stilstaander", "z8baas_stilstaander");
    public static final DeferredItem<Item> KETELHOED = harnas("vr_z8_baas_ketelhoed", "z8baas_ketelhoed", Slot.HOOFD);
    public static final DeferredItem<Item> BEURTNUMMER = sieraad("vr_z8_baas_beurtnummer", "z8baas_beurtnummer");
    public static final DeferredItem<Item> HEIMWEEBOOG = wapen("vr_z8_baas_heimweeboog", "z8baas_heimweeboog");
    public static final DeferredItem<Item> HERDERSSTAF = wapen("vr_z8_baas_herdersstaf", "z8baas_herdersstaf");
    public static final DeferredItem<Item> TROOSTDEKENTJE = sieraad("vr_z8_baas_troostdekentje", "z8baas_troostdekentje");
    public static final DeferredItem<Item> SCHEVE_KROON = harnas("vr_z8kerker_scheve_kroon", "z8kerker_scheve_kroon", Slot.HOOFD);
    public static final DeferredItem<Item> BROODZAAG = wapen("vr_z8kerker_broodzaag", "z8kerker_broodzaag");
    public static final DeferredItem<Item> TAFELBOOG = wapen("vr_z8kerker_tafelboog", "z8kerker_tafelboog");
    public static final DeferredItem<Item> KANDELAAR = wapen("vr_z8kerker_kandelaar", "z8kerker_kandelaar");
    public static final DeferredItem<Item> KNABBELRING = sieraad("vr_z8kerker_knabbelring", "z8kerker_knabbelring");

    /** Who has a trophy. */
    public static final List<String> BAZEN = List.of("reus", "draak", "harnas");
    public static final List<DeferredItem<Item>> TROFEEEN = BAZEN.stream()
            .map(b -> Z8BazenRegistry.ITEMS.<Item>registerItem("vr_z8_baas_trofee_" + b, BazenLoot.Trofee::new, () -> new Item.Properties().stacksTo(16))).toList();

    public static final List<Benoemd> BENOEMD = List.of(
            new Benoemd("z8baas_stilstaander", STILSTAANDER, Zeldzaamheid.LEGENDARISCH, "reus", 0.12),
            new Benoemd("z8baas_ketelhoed", KETELHOED, Zeldzaamheid.LEGENDARISCH, "reus", 0.10),
            new Benoemd("z8baas_beurtnummer", BEURTNUMMER, Zeldzaamheid.GUHDDELIJK, "reus", 0.02),
            new Benoemd("z8baas_heimweeboog", HEIMWEEBOOG, Zeldzaamheid.LEGENDARISCH, "draak", 0.12),
            new Benoemd("z8baas_herdersstaf", HERDERSSTAF, Zeldzaamheid.LEGENDARISCH, "draak", 0.12),
            new Benoemd("z8baas_troostdekentje", TROOSTDEKENTJE, Zeldzaamheid.GUHDDELIJK, "draak", 0.02),
            new Benoemd("z8kerker_scheve_kroon", SCHEVE_KROON, Zeldzaamheid.LEGENDARISCH, "harnas", 0.10),
            new Benoemd("z8kerker_broodzaag", BROODZAAG, Zeldzaamheid.LEGENDARISCH, "harnas", 0.08),
            new Benoemd("z8kerker_tafelboog", TAFELBOOG, Zeldzaamheid.LEGENDARISCH, "harnas", 0.08),
            new Benoemd("z8kerker_kandelaar", KANDELAAR, Zeldzaamheid.LEGENDARISCH, "harnas", 0.08),
            new Benoemd("z8kerker_knabbelring", KNABBELRING, Zeldzaamheid.GUHDDELIJK, "harnas", 0.02));

    /** The base types of the named items: a step above zone 7's. */
    public static void typen() {
        BasisTypes.registreer(BasisType.wapen("z8baas_stilstaander", "guhs:vr_z8_baas_stilstaander", "zwaard", Klassen.RIDDER, Element.GEEN,
                11.2, 2.22, Stats.van(Stat.KRACHT, 17, Stat.VERDEDIGING, 15), Stats.van(Stat.KRACHT, 1.18), 1));
        BasisTypes.registreer(new BasisType("z8baas_ketelhoed", "guhs:vr_z8_baas_ketelhoed", Slot.HOOFD, "harnas", null, Element.GEEN, 0, 0,
                Stats.van(Stat.VERDEDIGING, 26, Stat.VADS, 105, Stat.KRACHT, 8), Stats.van(Stat.VERDEDIGING, 3.0, Stat.VADS, 10.4), 1));
        BasisTypes.registreer(BasisType.sieraad("z8baas_beurtnummer", "guhs:vr_z8_baas_beurtnummer", Slot.KETTING,
                Stats.van(Stat.KRITIEK, 7, Stat.KRITIEKSCHADE, 15, Stat.VADS, 90), Stats.van(Stat.VADS, 6.5), 1));
        BasisTypes.registreer(BasisType.wapen("z8baas_heimweeboog", "guhs:vr_z8_baas_heimweeboog", "boog", Klassen.JAGER, Element.VUUR,
                10.9, 2.19, Stats.van(Stat.BEHENDIGHEID, 16, Stat.KRITIEK, 5), Stats.van(Stat.BEHENDIGHEID, 1.18), 1));
        BasisTypes.registreer(BasisType.wapen("z8baas_herdersstaf", "guhs:vr_z8_baas_herdersstaf", "staf", Klassen.MAGIER, Element.NATUUR,
                10.9, 2.19, Stats.van(Stat.WIJSHEID, 17, Stat.HEALKRACHT, 13), Stats.van(Stat.WIJSHEID, 1.18), 1));
        BasisTypes.registreer(BasisType.sieraad("z8baas_troostdekentje", "guhs:vr_z8_baas_troostdekentje", Slot.CAPE,
                Stats.van(Stat.VADS, 142, Stat.ELEMENTWEERSTAND, 12, Stat.HEALKRACHT, 10), Stats.van(Stat.VADS, 7.0), 1));
        BasisTypes.registreer(new BasisType("z8kerker_scheve_kroon", "guhs:vr_z8kerker_scheve_kroon", Slot.HOOFD, "harnas", null, Element.GEEN, 0, 0,
                Stats.van(Stat.VERDEDIGING, 24, Stat.WIJSHEID, 12, Stat.KRACHT, 12, Stat.BEHENDIGHEID, 12), Stats.van(Stat.VERDEDIGING, 2.8, Stat.VADS, 6), 1));
        BasisTypes.registreer(BasisType.wapen("z8kerker_broodzaag", "guhs:vr_z8kerker_broodzaag", "zwaard", Klassen.RIDDER, Element.GEEN,
                11.5, 2.26, Stats.van(Stat.KRACHT, 18, Stat.KRITIEKSCHADE, 14), Stats.van(Stat.KRACHT, 1.2), 1));
        BasisTypes.registreer(BasisType.wapen("z8kerker_tafelboog", "guhs:vr_z8kerker_tafelboog", "boog", Klassen.JAGER, Element.NATUUR,
                11.2, 2.23, Stats.van(Stat.BEHENDIGHEID, 17, Stat.KRITIEKSCHADE, 14), Stats.van(Stat.BEHENDIGHEID, 1.2), 1));
        BasisTypes.registreer(BasisType.wapen("z8kerker_kandelaar", "guhs:vr_z8kerker_kandelaar", "staf", Klassen.MAGIER, Element.VUUR,
                11.2, 2.23, Stats.van(Stat.WIJSHEID, 18, Stat.ELEMENTSCHADE, 12), Stats.van(Stat.WIJSHEID, 1.2), 1));
        BasisTypes.registreer(BasisType.sieraad("z8kerker_knabbelring", "guhs:vr_z8kerker_knabbelring", Slot.RING,
                Stats.van(Stat.VADS, 120, Stat.LEVENSROOF, 2, Stat.BAZENSCHADE, 3), Stats.van(Stat.VADS, 6.6), 1));
    }

    public static ItemStack maak(Benoemd b, int level, RandomSource r) {
        BasisType t = BasisTypes.van(b.type());
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, level, b.zeldzaamheid(), r).metGebonden(true));
    }

    public static ItemStack trofee(String baas) {
        int i = BAZEN.indexOf(baas);
        return i < 0 ? ItemStack.EMPTY : new ItemStack(TROFEEEN.get(i).get());
    }

    /** The wezens slice's field-boss set, by the names it may have; null in a build without it. */
    @Nullable
    private static LootTabel veldset() {
        for (String id : List.of("z8sets:toernooi", "z8wezens:veldbazen")) {
            LootTabel t = LootTabellen.van(id);
            if (t != null) {
                return t;
            }
        }
        return null;
    }

    /** A piece of the zone pool for this player's class (an older pool while zone 8 has none). */
    private static ItemStack poolStuk(ServerPlayer p, int level, Zeldzaamheid z, RandomSource r) {
        for (int zone = 8; zone >= 6; zone--) {
            BasisType t = ZonePools.stuk(zone, Spelers.data(p).klasse, r);
            if (t != null) {
                return Rollen.stack(Rollen.rol(t, level, z, r));
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack zekerStuk(ServerPlayer p, int level, RandomSource r) {
        Zeldzaamheid z = Zeldzaamheid.rol(r, 4.0);
        if (z.ordinal() < Zeldzaamheid.EPISCH.ordinal()) {
            z = Zeldzaamheid.EPISCH;
        }
        LootTabel set = veldset();
        if (set != null && !set.regels().isEmpty()) {
            BasisType t = BasisTypes.van(set.regels().get(r.nextInt(set.regels().size())).basisType());
            if (t != null) {
                return Rollen.stack(Rollen.rol(t, level, z, r));
            }
        }
        return poolStuk(p, level, z, r);
    }

    /** One player's chest of this boss. */
    public static LootTabel.Resultaat kist(String baas, ServerPlayer p, int level, boolean eersteKill, RandomSource r) {
        return switch (baas) {
            case "deurwachters", "kruimels" -> mini(p, level, r);
            case "harnas" -> harnasKist(p, level, eersteKill, r);
            default -> veld(baas, p, level, eersteKill, r);
        };
    }

    private static LootTabel.Resultaat mini(ServerPlayer p, int level, RandomSource r) {
        List<ItemStack> l = new ArrayList<>();
        l.add(poolStuk(p, level, r.nextDouble() < EPISCH_KANS ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM, r));
        return klaar(l, 10000 + 65L * level);
    }

    private static LootTabel.Resultaat harnasKist(ServerPlayer p, int level, boolean eerste, RandomSource r) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            l.add(poolStuk(p, level, eerste && i == 0 || r.nextDouble() < EPISCH_KANS ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM, r));
        }
        LootTabel set = LootTabellen.van("z8wezens:kroonwacht");
        if (set != null) {
            l.addAll(set.rol(level, r).items());
        }
        benoemd("harnas", p, level, eerste, l, r);
        return klaar(l, 18000 + 100L * level);
    }

    private static LootTabel.Resultaat veld(String baas, ServerPlayer p, int level, boolean eerste, RandomSource r) {
        List<ItemStack> l = new ArrayList<>();
        long munten = 1150 + r.nextInt(750);
        for (String id : List.of("economie:z8_baas_" + baas, "economie:zone8", "economie:zone7", "economie:zone6")) {
            LootTabel t = LootTabellen.van(id);
            if (t != null) {
                LootTabel.Resultaat basis = t.rol(level, r);
                l.addAll(basis.items());
                munten += basis.munten();
                break;
            }
        }
        l.add(zekerStuk(p, level, r));
        benoemd(baas, p, level, eerste, l, r);
        if (baas.equals("reus") && (eerste || r.nextDouble() < 0.2)) {
            l.add(new ItemStack(Z8BazenRegistry.OLIEKANNETJE_ITEM.get()));
        }
        GoudenVeren.geef(p, eerste ? 2 : r.nextDouble() < 0.25 ? 1 : 0);
        return klaar(l, munten);
    }

    /** The named rolls + the first kill's sure Legendary and trophy. */
    private static void benoemd(String baas, ServerPlayer p, int level, boolean eerste, List<ItemStack> l, RandomSource r) {
        List<Benoemd> legendarisch = new ArrayList<>();
        boolean een = false;
        for (Benoemd b : BENOEMD) {
            if (!b.baas().equals(baas)) {
                continue;
            }
            if (b.zeldzaamheid() == Zeldzaamheid.LEGENDARISCH) {
                legendarisch.add(b);
            }
            if (r.nextDouble() < b.kans()) {
                l.add(maak(b, level, r));
                een |= b.zeldzaamheid() == Zeldzaamheid.LEGENDARISCH;
                if (b.zeldzaamheid() == Zeldzaamheid.GUHDDELIJK && p.level() instanceof ServerLevel sl) {
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.z8bazen.loot.guhddelijk", p.getDisplayName(),
                            Component.translatable("item.guhs." + b.item().getId().getPath())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
        }
        if (eerste) {
            if (!een && !legendarisch.isEmpty()) {
                // (a weapon for your own class when there is one)
                List<Benoemd> eigen = legendarisch.stream().filter(b -> {
                    BasisType t = BasisTypes.van(b.type());
                    return t != null && (t.klasse() == null || t.klasse().equals(Spelers.data(p).klasse));
                }).toList();
                List<Benoemd> uit = eigen.isEmpty() ? legendarisch : eigen;
                l.add(maak(uit.get(r.nextInt(uit.size())), level, r));
            }
            p.sendSystemMessage(Component.translatable("vadsrijk.bazen.kist.eerste").withStyle(ChatFormatting.GOLD));
        }
        if (eerste || r.nextDouble() < 0.25) {
            l.add(trofee(baas));
        }
    }

    private static LootTabel.Resultaat klaar(List<ItemStack> l, long munten) {
        List<ItemStack> uit = new ArrayList<>();
        for (ItemStack s : l) {
            Uitrusting u = Rollen.van(s);
            if (u != null && !u.gebonden()) {
                s.set(KernRegistry.UITRUSTING.get(), u.metGebonden(true));
            }
            if (!s.isEmpty()) {
                uit.add(s);
            }
        }
        return new LootTabel.Resultaat(uit, munten);
    }
}
