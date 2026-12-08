package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.kern.Sieraden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;

/**
 * The zone-11 sets. The stat part is {@link #stats} (kern's {@code Spelers.EXTRA_STATS}); the damage parts in Z11WezensRegistry's Schade hooks.
 * <ul>
 *   <li><b>Verzetsset</b> Ridder (6): 2 = Verdediging +18, Vads +110; 4 = Kracht +16; 6 = Schade tegen bazen +9%. Jager: 2 = Behendigheid +14;
 *       4 = Aanvalssnelheid +6%; 6 = Kritiek +4%. Magier: 2 = Wijsheid +14; 4 = Heal-kracht +16; 6 = Elementschade +8%.</li>
 *   <li><b>Bevrijdersset</b> Ridder (6): 2 = Vads +150; 4 = Verdediging +20; 6 = Schade tegen bazen +10%. Jager: 2 = Kritiekschade +12%;
 *       4 = Behendigheid +16; 6 = Aanvalssnelheid +7%. Magier: 2 = Cooldownreductie +3%; 4 = Wijsheid +16; 6 = Elementschade +9%.</li>
 *   <li><b>Veldbazenset</b> (4): 2 = Vads +170; 4 = Schade tegen bazen +12%.</li>
 * </ul>
 */
public final class Z11Sets {
    public static final Map<String, List<String>> SETS = new LinkedHashMap<>();
    public static final double BAZEN_VERZET = 1.09, BAZEN_BEVRIJDER = 1.10, BAZEN_VELD = 1.12, WELGENOEG_SCHUT = 0.93;
    private static final EquipmentSlot[] HARNAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Slot[] VIRTUEEL = {Slot.HANDSCHOENEN, Slot.CAPE, Slot.ARMBAND, Slot.RING};

    static {
        SETS.put("verzet_r", Z11Loot.VERZET_R);
        SETS.put("verzet_j", Z11Loot.VERZET_J);
        SETS.put("verzet_m", Z11Loot.VERZET_M);
        SETS.put("bevrijder_r", Z11Loot.BEVRIJDER_R);
        SETS.put("bevrijder_j", Z11Loot.BEVRIJDER_J);
        SETS.put("bevrijder_m", Z11Loot.BEVRIJDER_M);
        SETS.put("veldbazen", Z11Loot.VELDBAZEN);
    }

    private Z11Sets() {
    }

    public static List<String> stukkenVan(String set) {
        return SETS.getOrDefault(set, List.of());
    }

    /** How many pieces a full set has. */
    public static int max(String set) {
        return stukkenVan(set).size();
    }

    @Nullable
    public static String setVan(String basisType) {
        for (Map.Entry<String, List<String>> e : SETS.entrySet()) {
            if (e.getValue().contains(basisType)) {
                return e.getKey();
            }
        }
        return null;
    }

    public static int stukken(LivingEntity e, String set) {
        if (!(e instanceof Player p)) {
            return 0;
        }
        List<String> stukken = stukkenVan(set);
        int n = 0;
        for (EquipmentSlot es : HARNAS) {
            ItemStack s = p.getItemBySlot(es);
            Uitrusting u = Rollen.van(s);
            if (u != null && !u.verpluisd() && stukken.contains(u.type()) && u.basisType() != null && u.basisType().slot().vanilla == es) {
                n++;
            }
        }
        if (p instanceof ServerPlayer sp) {
            for (Slot s : VIRTUEEL) {
                Uitrusting u = Rollen.van(Sieraden.get(sp, s));
                if (u != null && !u.verpluisd() && stukken.contains(u.type()) && u.level() <= Spelers.level(sp)) {
                    n++;
                }
            }
        }
        return n;
    }

    /** What these numbers of pieces give (pure; keys of {@link #SETS}). */
    public static Stats stats(Map<String, Integer> n) {
        Stats s = new Stats();
        int vr = n.getOrDefault("verzet_r", 0), vj = n.getOrDefault("verzet_j", 0), vm = n.getOrDefault("verzet_m", 0);
        int br = n.getOrDefault("bevrijder_r", 0), bj = n.getOrDefault("bevrijder_j", 0), bm = n.getOrDefault("bevrijder_m", 0);
        if (vr >= 2) {
            s.plus(Stat.VERDEDIGING, 18);
            s.plus(Stat.VADS, 110);
        }
        if (vr >= 4) {
            s.plus(Stat.KRACHT, 16);
        }
        if (vj >= 2) {
            s.plus(Stat.BEHENDIGHEID, 14);
        }
        if (vj >= 4) {
            s.plus(Stat.AANVALSSNELHEID, 6);
        }
        if (vj >= 6) {
            s.plus(Stat.KRITIEK, 4);
        }
        if (vm >= 2) {
            s.plus(Stat.WIJSHEID, 14);
        }
        if (vm >= 4) {
            s.plus(Stat.HEALKRACHT, 16);
        }
        if (vm >= 6) {
            s.plus(Stat.ELEMENTSCHADE, 8);
        }
        if (br >= 2) {
            s.plus(Stat.VADS, 150);
        }
        if (br >= 4) {
            s.plus(Stat.VERDEDIGING, 20);
        }
        if (bj >= 2) {
            s.plus(Stat.KRITIEKSCHADE, 12);
        }
        if (bj >= 4) {
            s.plus(Stat.BEHENDIGHEID, 16);
        }
        if (bj >= 6) {
            s.plus(Stat.AANVALSSNELHEID, 7);
        }
        if (bm >= 2) {
            s.plus(Stat.COOLDOWNREDUCTIE, 3);
        }
        if (bm >= 4) {
            s.plus(Stat.WIJSHEID, 16);
        }
        if (bm >= 6) {
            s.plus(Stat.ELEMENTSCHADE, 9);
        }
        if (n.getOrDefault("veldbazen", 0) >= 2) {
            s.plus(Stat.VADS, 170);
        }
        return s;
    }

    public static Map<String, Integer> tel(Player p) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String set : SETS.keySet()) {
            m.put(set, stukken(p, set));
        }
        return m;
    }

    public static Stats stats(Player p) {
        return stats(tel(p));
    }

    /** The boss-damage factor of this player's sets (Verzetsset Ridder 6, Bevrijdersset Ridder 6, Veldbazenset 4). */
    public static double bazenFactor(Player p) {
        return (stukken(p, "verzet_r") >= 6 ? BAZEN_VERZET : 1) * (stukken(p, "bevrijder_r") >= 6 ? BAZEN_BEVRIJDER : 1)
                * (stukken(p, "veldbazen") >= 4 ? BAZEN_VELD : 1);
    }

    /** No set of this slice shields against bosses (the raid's Welgenoeg is the raid slice's own). */
    public static double bazenSchutFactor(Player p) {
        return 1;
    }
}
