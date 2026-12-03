package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Sieraden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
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
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Loot;

/**
 * The loot of the zone-10 field bosses (everything from a chest is gebonden except the trophies): the economie table when there is one, one
 * sure Episch+ piece of the field-boss set Bergwerk ({@code z10sets:bergwerk}), the named rolls, Gouden Veren; the first kill a named
 * Legendary + the trophy. The Bergeshart is a victim: no chest. The named items' effects ({@link #register}):
 * <ul>
 *   <li>Boorkop van de Huurworm: every 10 s your next hit +35 %; Koppelingboog: 12 % chance the hit goes through once more (30 %);</li>
 *   <li>Neuriescherf: your element hits +9 %; Reuzenpleister: in De Holle Berg 8 % less damage; Reuzensnurk: 8 % less damage from bosses;
 *       Moertje: pure stats (Guhddelijk).</li>
 * </ul>
 */
public final class Z10BazenLoot {
    public static final double EPISCH_KANS = 0.15;
    public static final String NOG_EENS = "zone10_koppeling";
    private static final Map<String, Long> AFKOEL = new ConcurrentHashMap<>();

    private Z10BazenLoot() {
    }

    public record Benoemd(String type, DeferredItem<Item> item, Zeldzaamheid zeldzaamheid, String baas, double kans) {
    }

    private static DeferredItem<Item> wapen(String id, String type) {
        return Z10BazenRegistry.ITEMS.registerItem(id, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    private static DeferredItem<Item> sieraad(String id, String type) {
        return Z10BazenRegistry.ITEMS.registerItem(id, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1));
    }

    public static final DeferredItem<Item> BOORKOPKNOTS = wapen("vr_zone10_baas_boorkopknots", "zone10_baas_boorkopknots");
    public static final DeferredItem<Item> KOPPELINGBOOG = wapen("vr_zone10_baas_koppelingboog", "zone10_baas_koppelingboog");
    public static final DeferredItem<Item> MOERTJE = sieraad("vr_zone10_baas_moertje", "zone10_baas_moertje");
    public static final DeferredItem<Item> NEURIESTAF = wapen("vr_zone10_baas_neuriestaf", "zone10_baas_neuriestaf");
    public static final DeferredItem<Item> REUZENPLEISTER = sieraad("vr_zone10_baas_reuzenpleister", "zone10_baas_reuzenpleister");
    public static final DeferredItem<Item> SNURKKRISTAL = sieraad("vr_zone10_baas_snurkkristal", "zone10_baas_snurkkristal");

    /** Who has a trophy. */
    public static final List<String> BAZEN = List.of("boorworm", "kristalreus");
    public static final List<DeferredItem<Item>> TROFEEEN = BAZEN.stream()
            .map(b -> Z10BazenRegistry.ITEMS.<Item>registerItem("vr_zone10_baas_trofee_" + b, BazenLoot.Trofee::new, () -> new Item.Properties().stacksTo(16))).toList();

    public static final List<Benoemd> BENOEMD = List.of(
            new Benoemd("zone10_baas_boorkopknots", BOORKOPKNOTS, Zeldzaamheid.LEGENDARISCH, "boorworm", 0.12),
            new Benoemd("zone10_baas_koppelingboog", KOPPELINGBOOG, Zeldzaamheid.LEGENDARISCH, "boorworm", 0.12),
            new Benoemd("zone10_baas_moertje", MOERTJE, Zeldzaamheid.GUHDDELIJK, "boorworm", 0.02),
            new Benoemd("zone10_baas_neuriestaf", NEURIESTAF, Zeldzaamheid.LEGENDARISCH, "kristalreus", 0.12),
            new Benoemd("zone10_baas_reuzenpleister", REUZENPLEISTER, Zeldzaamheid.LEGENDARISCH, "kristalreus", 0.10),
            new Benoemd("zone10_baas_snurkkristal", SNURKKRISTAL, Zeldzaamheid.GUHDDELIJK, "kristalreus", 0.02));

    /** The base types of the named items: a step above zone 9's. */
    public static void typen() {
        BasisTypes.registreer(BasisType.wapen("zone10_baas_boorkopknots", "guhs:vr_zone10_baas_boorkopknots", "knots", Klassen.RIDDER, Element.VUUR,
                11.9, 2.35, Stats.van(Stat.KRACHT, 19, Stat.KRITIEKSCHADE, 15), Stats.van(Stat.KRACHT, 1.25), 1));
        BasisTypes.registreer(BasisType.wapen("zone10_baas_koppelingboog", "guhs:vr_zone10_baas_koppelingboog", "boog", Klassen.JAGER, Element.VUUR,
                11.6, 2.32, Stats.van(Stat.BEHENDIGHEID, 18, Stat.KRITIEK, 5), Stats.van(Stat.BEHENDIGHEID, 1.25), 1));
        BasisTypes.registreer(BasisType.sieraad("zone10_baas_moertje", "guhs:vr_zone10_baas_moertje", Slot.RING,
                Stats.van(Stat.VADS, 132, Stat.LEVENSROOF, 2, Stat.BAZENSCHADE, 3), Stats.van(Stat.VADS, 7.2), 1));
        BasisTypes.registreer(BasisType.wapen("zone10_baas_neuriestaf", "guhs:vr_zone10_baas_neuriestaf", "staf", Klassen.MAGIER, Element.ROZE,
                11.6, 2.32, Stats.van(Stat.WIJSHEID, 19, Stat.HEALKRACHT, 14), Stats.van(Stat.WIJSHEID, 1.25), 1));
        BasisTypes.registreer(BasisType.sieraad("zone10_baas_reuzenpleister", "guhs:vr_zone10_baas_reuzenpleister", Slot.CAPE,
                Stats.van(Stat.VADS, 158, Stat.ELEMENTWEERSTAND, 13, Stat.VERDEDIGING, 12), Stats.van(Stat.VADS, 7.6), 1));
        BasisTypes.registreer(BasisType.sieraad("zone10_baas_snurkkristal", "guhs:vr_zone10_baas_snurkkristal", Slot.KETTING,
                Stats.van(Stat.KRITIEK, 7, Stat.KRITIEKSCHADE, 16, Stat.VADS, 98), Stats.van(Stat.VADS, 7.0), 1));
    }

    public static ItemStack maak(Benoemd b, int level, RandomSource r) {
        BasisType t = BasisTypes.van(b.type());
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, level, b.zeldzaamheid(), r).metGebonden(true));
    }

    public static ItemStack trofee(String baas) {
        int i = BAZEN.indexOf(baas);
        return i < 0 ? ItemStack.EMPTY : new ItemStack(TROFEEEN.get(i).get());
    }

    /** A piece of the zone pool for this player's class (an older pool while zone 10 has none). */
    private static ItemStack poolStuk(ServerPlayer p, int level, Zeldzaamheid z, RandomSource r) {
        for (int zone = 10; zone >= 8; zone--) {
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
        LootTabel set = LootTabellen.van(Z10Loot.TABEL_BERGWERK);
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
        long munten = 1250 + r.nextInt(800);
        for (String id : List.of("economie:zone10_baas_" + baas, "economie:zone10", "economie:zone9", "economie:zone8")) {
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
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.zone10bazen.loot.guhddelijk", p.getDisplayName(),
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

    // ---- the effects --------------------------------------------------------------------------------------------------------------

    public static void register() {
        Schade.VOOR_KLAP.add(Z10BazenLoot::voorKlap);
        Schade.NA_KLAP.add(Z10BazenLoot::naKlap);
    }

    private static String wapen(ServerPlayer p) {
        Uitrusting u = Spelers.wapen(p);
        return u == null || u.verpluisd() ? "" : u.type();
    }

    private static boolean draagt(ServerPlayer p, Slot s, String type) {
        Uitrusting u = Rollen.van(Sieraden.get(p, s));
        return u != null && !u.verpluisd() && type.equals(u.type()) && u.level() <= Spelers.level(p);
    }

    private static boolean klaarOm(String key, long nu, long ticks) {
        long tot = AFKOEL.getOrDefault(key, 0L);
        if (nu < tot && tot - nu <= ticks) {
            return false;
        }
        AFKOEL.put(key, nu + ticks);
        return true;
    }

    private static double voorKlap(Schade.Klap k, double n) {
        if ("status".equals(k.skillId()) || NOG_EENS.equals(k.skillId())) {
            return n;
        }
        if (k.bron() instanceof ServerPlayer p && Vadsrijk.in(p) && k.doel() instanceof VadsrijkMob && p.level() instanceof ServerLevel sl) {
            switch (wapen(p)) {
                case "zone10_baas_boorkopknots" -> n *= klaarOm(p.getUUID() + "boorkop", sl.getGameTime(), 200) ? 1.35 : 1;
                case "zone10_baas_neuriestaf" -> n *= k.element() != null && k.element() != Element.GEEN ? 1.09 : 1;
                default -> {
                }
            }
        }
        if (k.doel() instanceof ServerPlayer p && Vadsrijk.in(p)) {
            if (k.bron() instanceof VadsrijkBaas && draagt(p, Slot.KETTING, "zone10_baas_snurkkristal")) {
                n *= 0.92;
            }
            if (draagt(p, Slot.CAPE, "zone10_baas_reuzenpleister") && nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone10(p.getX(), p.getZ())) {
                n *= 0.92;
            }
        }
        return n;
    }

    private static void naKlap(Schade.Uitkomst u) {
        Schade.Klap k = u.klap();
        if (u.schade() > 0 && !NOG_EENS.equals(k.skillId()) && !"status".equals(k.skillId()) && k.bron() instanceof ServerPlayer p && k.doel() instanceof VadsrijkMob m
                && p.level() instanceof ServerLevel sl && Vadsrijk.in(p) && !m.geplofd() && "zone10_baas_koppelingboog".equals(wapen(p)) && p.getRandom().nextDouble() < 0.12) {
            sl.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + m.getBbHeight() * 0.7, m.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
            Schade.doe(new Schade.Klap(p, m, u.schade() * 0.3, k.element(), Schade.Soort.AFSTAND, false, NOG_EENS));
        }
    }
}
