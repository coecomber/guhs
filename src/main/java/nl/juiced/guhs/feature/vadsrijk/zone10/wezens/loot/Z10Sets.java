package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
 * The zone-10 sets. The stat part is {@link #stats} (kern's {@code Spelers.EXTRA_STATS}); the damage parts live in Z10WezensRegistry's
 * Schade hooks.
 * <ul>
 *   <li><b>Stut</b> (6, Ridder): 2 = Verdediging +17 en Vads +100; 4 = Kracht +15; 6 = Schade tegen bazen +9%.</li>
 *   <li><b>Smokkel</b> (6, Jager): 2 = Behendigheid +13; 4 = Aanvalssnelheid +6%; 6 = Kritiek +4%.</li>
 *   <li><b>Zoem</b> (6, Magier): 2 = Wijsheid +13; 4 = Heal-kracht +15; 6 = Elementschade +8%.</li>
 *   <li><b>Bergwerk</b> (4, field bosses): 2 = Vads +150; 4 = Schade tegen bazen +11%.</li>
 *   <li><b>Mijnkoning</b> (4, De Diepe Mijn): 2 = Verdediging +19; 4 = "Eén, twee, hak": every 20 s your next hit does +44%.</li>
 *   <li><b>Persvilt</b> (4 of your class, De Grote Pers): 2 = Vads +160; 4 = 6% minder schade van bazen.</li>
 * </ul>
 */
public final class Z10Sets {
    public static final String STUT = "stut", SMOKKEL = "smokkel", ZOEM = "zoem", BERGWERK = "bergwerk", MIJNKONING = "mijnkoning", PERSVILT = "persvilt";
    public static final List<String> SETS = List.of(STUT, SMOKKEL, ZOEM, BERGWERK, MIJNKONING, PERSVILT);
    public static final double STUT_BAZEN = 1.09, BERGWERK_BAZEN = 1.11, HAK = 1.44, PERSVILT_BAZEN = 0.94;
    public static final int HAK_TICKS = 20 * 20;
    private static final EquipmentSlot[] HARNAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Slot[] VIRTUEEL = {Slot.HANDSCHOENEN, Slot.CAPE, Slot.ARMBAND};
    private static final Map<UUID, Long> GEBRUIKT = new ConcurrentHashMap<>();
    private static final List<String> PERSVILT_ALLE = new ArrayList<>();

    static {
        PERSVILT_ALLE.addAll(Z10Loot.PERSVILT_R);
        PERSVILT_ALLE.addAll(Z10Loot.PERSVILT_J);
        PERSVILT_ALLE.addAll(Z10Loot.PERSVILT_M);
    }

    private Z10Sets() {
    }

    public static List<String> stukkenVan(String set) {
        return switch (set) {
            case STUT -> Z10Loot.STUT;
            case SMOKKEL -> Z10Loot.SMOKKEL;
            case ZOEM -> Z10Loot.ZOEM;
            case BERGWERK -> Z10Loot.BERGWERK;
            case MIJNKONING -> Z10Loot.MIJNKONING;
            default -> PERSVILT_ALLE;
        };
    }

    @Nullable
    public static String setVan(String basisType) {
        for (String s : SETS) {
            if (stukkenVan(s).contains(basisType)) {
                return s;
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

    /** What these numbers of pieces give (pure). */
    public static Stats stats(int stut, int smokkel, int zoem, int bergwerk, int mijnkoning, int persvilt) {
        Stats s = new Stats();
        if (stut >= 2) {
            s.plus(Stat.VERDEDIGING, 17);
            s.plus(Stat.VADS, 100);
        }
        if (stut >= 4) {
            s.plus(Stat.KRACHT, 15);
        }
        if (smokkel >= 2) {
            s.plus(Stat.BEHENDIGHEID, 13);
        }
        if (smokkel >= 4) {
            s.plus(Stat.AANVALSSNELHEID, 6);
        }
        if (smokkel >= 6) {
            s.plus(Stat.KRITIEK, 4);
        }
        if (zoem >= 2) {
            s.plus(Stat.WIJSHEID, 13);
        }
        if (zoem >= 4) {
            s.plus(Stat.HEALKRACHT, 15);
        }
        if (zoem >= 6) {
            s.plus(Stat.ELEMENTSCHADE, 8);
        }
        if (bergwerk >= 2) {
            s.plus(Stat.VADS, 150);
        }
        if (mijnkoning >= 2) {
            s.plus(Stat.VERDEDIGING, 19);
        }
        if (persvilt >= 2) {
            s.plus(Stat.VADS, 160);
        }
        return s;
    }

    public static Stats stats(Player p) {
        return stats(stukken(p, STUT), stukken(p, SMOKKEL), stukken(p, ZOEM), stukken(p, BERGWERK), stukken(p, MIJNKONING), stukken(p, PERSVILT));
    }

    /** The boss-damage factor of this player's sets (Stut 6, Bergwerk 4). */
    public static double bazenFactor(Player p) {
        return (stukken(p, STUT) >= 6 ? STUT_BAZEN : 1) * (stukken(p, BERGWERK) >= 4 ? BERGWERK_BAZEN : 1);
    }

    /** Persvilt 4: less damage from bosses. */
    public static double bazenSchutFactor(Player p) {
        return stukken(p, PERSVILT) >= 4 ? PERSVILT_BAZEN : 1;
    }

    /** Mijnkoning 4: is "Eén, twee, hak" ready (and use it)? */
    public static boolean hak(ServerPlayer p) {
        if (stukken(p, MIJNKONING) < 4) {
            return false;
        }
        long nu = p.level().getGameTime();
        Long vorig = GEBRUIKT.get(p.getUUID());
        if (vorig != null && nu - vorig < HAK_TICKS && nu >= vorig) {
            return false;
        }
        GEBRUIKT.put(p.getUUID(), nu);
        return true;
    }
}
