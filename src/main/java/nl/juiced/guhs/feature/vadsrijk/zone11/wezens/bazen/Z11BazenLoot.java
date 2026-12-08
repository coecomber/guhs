package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.ArrayList;
import java.util.List;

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
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Loot;

/**
 * The loot of the zone-11 field bosses (everything from a chest is bound except the keepsakes): the economie table when there is one, one
 * sure Episch+ piece of the Veldbazenset ({@code z11sets:veldbazenset}), the named rolls, Gouden Veren; the first kill a named Legendary +
 * the boss's keepsake (SPELEN11 2: Kuddekleedje, Knikpompje, Hartjesstempel, Vijf Vingers). The named items are pure stats (a step above
 * zone 10's): Plukje Wol (cape) and Herdersstaf (Kudde), Jaknikker (club) and Knikmoer (ring, Guhddelijk) (Grote Pomp), Stempelkussen
 * (necklace) and Goed-Zo-kruisboog (Stempelkolos), Wijsvingerzwaard and Vingersteentje (earring, Guhddelijk) (Vingerwacht).
 */
public final class Z11BazenLoot {
    private Z11BazenLoot() {
    }

    public record Benoemd(String type, DeferredItem<Item> item, Zeldzaamheid zeldzaamheid, String baas, double kans) {
    }

    private static DeferredItem<Item> wapen(String type) {
        return Z11BazenRegistry.ITEMS.registerItem("vr_" + type, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    private static DeferredItem<Item> sieraad(String type) {
        return Z11BazenRegistry.ITEMS.registerItem("vr_" + type, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1));
    }

    public static final DeferredItem<Item> WOLPLUKJE = sieraad("zone11_baas_wolplukje");
    public static final DeferredItem<Item> HERDERSSTAF = wapen("zone11_baas_herdersstaf");
    public static final DeferredItem<Item> JAKNIKKER = wapen("zone11_baas_jaknikker");
    public static final DeferredItem<Item> KNIKMOER = sieraad("zone11_baas_knikmoer");
    public static final DeferredItem<Item> STEMPELKUSSEN = sieraad("zone11_baas_stempelkussen");
    public static final DeferredItem<Item> GOEDZOKRUISBOOG = wapen("zone11_baas_goedzokruisboog");
    public static final DeferredItem<Item> WIJSVINGERZWAARD = wapen("zone11_baas_wijsvingerzwaard");
    public static final DeferredItem<Item> VINGERSTEENTJE = sieraad("zone11_baas_vingersteentje");

    /** Who has a keepsake (and the keepsake's id: {@code vr_zone11_baas_trofee_<baas>}). */
    public static final List<String> BAZEN = List.of("kudde", "grote_pomp", "stempelkolos", "vingerwacht");
    public static final List<DeferredItem<Item>> TROFEEEN = BAZEN.stream()
            .map(b -> Z11BazenRegistry.ITEMS.<Item>registerItem("vr_zone11_baas_trofee_" + b, BazenLoot.Trofee::new, () -> new Item.Properties().stacksTo(16))).toList();

    public static final List<Benoemd> BENOEMD = List.of(
            new Benoemd("zone11_baas_wolplukje", WOLPLUKJE, Zeldzaamheid.LEGENDARISCH, "kudde", 0.12),
            new Benoemd("zone11_baas_herdersstaf", HERDERSSTAF, Zeldzaamheid.LEGENDARISCH, "kudde", 0.12),
            new Benoemd("zone11_baas_jaknikker", JAKNIKKER, Zeldzaamheid.LEGENDARISCH, "grote_pomp", 0.12),
            new Benoemd("zone11_baas_knikmoer", KNIKMOER, Zeldzaamheid.GUHDDELIJK, "grote_pomp", 0.02),
            new Benoemd("zone11_baas_stempelkussen", STEMPELKUSSEN, Zeldzaamheid.LEGENDARISCH, "stempelkolos", 0.12),
            new Benoemd("zone11_baas_goedzokruisboog", GOEDZOKRUISBOOG, Zeldzaamheid.LEGENDARISCH, "stempelkolos", 0.12),
            new Benoemd("zone11_baas_wijsvingerzwaard", WIJSVINGERZWAARD, Zeldzaamheid.LEGENDARISCH, "vingerwacht", 0.12),
            new Benoemd("zone11_baas_vingersteentje", VINGERSTEENTJE, Zeldzaamheid.GUHDDELIJK, "vingerwacht", 0.02));

    /** The base types of the named items: a step above zone 10's. */
    public static void typen() {
        BasisTypes.registreer(BasisType.sieraad("zone11_baas_wolplukje", "guhs:vr_zone11_baas_wolplukje", Slot.CAPE,
                Stats.van(Stat.VADS, 172, Stat.ELEMENTWEERSTAND, 14, Stat.VERDEDIGING, 13), Stats.van(Stat.VADS, 8.2), 1));
        BasisTypes.registreer(BasisType.wapen("zone11_baas_herdersstaf", "guhs:vr_zone11_baas_herdersstaf", "staf", Klassen.MAGIER, Element.NATUUR,
                12.6, 2.52, Stats.van(Stat.WIJSHEID, 21, Stat.HEALKRACHT, 15), Stats.van(Stat.WIJSHEID, 1.35), 1));
        BasisTypes.registreer(BasisType.wapen("zone11_baas_jaknikker", "guhs:vr_zone11_baas_jaknikker", "knots", Klassen.RIDDER, Element.WATER,
                12.9, 2.55, Stats.van(Stat.KRACHT, 21, Stat.KRITIEKSCHADE, 16), Stats.van(Stat.KRACHT, 1.35), 1));
        BasisTypes.registreer(BasisType.sieraad("zone11_baas_knikmoer", "guhs:vr_zone11_baas_knikmoer", Slot.RING,
                Stats.van(Stat.VADS, 144, Stat.LEVENSROOF, 2, Stat.BAZENSCHADE, 3), Stats.van(Stat.VADS, 7.8), 1));
        BasisTypes.registreer(BasisType.sieraad("zone11_baas_stempelkussen", "guhs:vr_zone11_baas_stempelkussen", Slot.KETTING,
                Stats.van(Stat.KRITIEK, 7, Stat.KRITIEKSCHADE, 17, Stat.VADS, 106), Stats.van(Stat.VADS, 7.6), 1));
        BasisTypes.registreer(BasisType.wapen("zone11_baas_goedzokruisboog", "guhs:vr_zone11_baas_goedzokruisboog", "kruisboog", Klassen.JAGER, Element.ROZE,
                12.5, 2.5, Stats.van(Stat.BEHENDIGHEID, 20, Stat.KRITIEK, 5), Stats.van(Stat.BEHENDIGHEID, 1.35), 1));
        BasisTypes.registreer(BasisType.wapen("zone11_baas_wijsvingerzwaard", "guhs:vr_zone11_baas_wijsvingerzwaard", "zwaard", Klassen.RIDDER, Element.NATUUR,
                12.6, 2.52, Stats.van(Stat.VERDEDIGING, 20, Stat.VADS, 190), Stats.van(Stat.KRACHT, 1.3, Stat.VERDEDIGING, 0.3), 1));
        BasisTypes.registreer(BasisType.sieraad("zone11_baas_vingersteentje", "guhs:vr_zone11_baas_vingersteentje", Slot.OORBEL,
                Stats.van(Stat.ELEMENTSCHADE, 18, Stat.COOLDOWNREDUCTIE, 4, Stat.VADS, 96), Stats.van(Stat.VADS, 7.2), 1));
    }

    public static ItemStack maak(Benoemd b, int level, RandomSource r) {
        BasisType t = BasisTypes.van(b.type());
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, level, b.zeldzaamheid(), r).metGebonden(true));
    }

    public static ItemStack trofee(String baas) {
        int i = BAZEN.indexOf(baas);
        return i < 0 ? ItemStack.EMPTY : new ItemStack(TROFEEEN.get(i).get());
    }

    private static ItemStack poolStuk(ServerPlayer p, int level, Zeldzaamheid z, RandomSource r) {
        for (int zone = 11; zone >= 9; zone--) {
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
        LootTabel set = LootTabellen.van(Z11Loot.TABEL_VELDBAZEN);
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
        if (!BAZEN.contains(baas)) {
            return new LootTabel.Resultaat(List.of(), 0);
        }
        List<ItemStack> l = new ArrayList<>();
        long munten = 1350 + r.nextInt(850);
        for (String id : List.of("economie:zone11_baas_" + baas, "economie:zone11", "economie:zone10", "economie:zone9")) {
            LootTabel t = LootTabellen.van(id);
            if (t != null) {
                LootTabel.Resultaat basis = t.rol(level, r);
                l.addAll(basis.items());
                munten += basis.munten();
                break;
            }
        }
        l.add(zekerStuk(p, level, r));
        benoemd(baas, p, level, eersteKill, l, r);
        GoudenVeren.geef(p, eersteKill ? 2 : r.nextDouble() < 0.25 ? 1 : 0);
        return klaar(l, munten);
    }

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
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.zone11bazen.loot.guhddelijk", p.getDisplayName(),
                            Component.translatable("item.guhs." + b.item().getId().getPath())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
        }
        if (eerste) {
            if (!een && !legendarisch.isEmpty()) {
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
