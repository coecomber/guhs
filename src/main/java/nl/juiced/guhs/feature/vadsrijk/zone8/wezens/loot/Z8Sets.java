package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot;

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
 * The five zone-8 sets: one classic knight's harness per class, in one style (plate, tinted in the colours of an order). The stat part is
 * {@link #stats}; the damage parts live in Z8WezensRegistry's Schade hooks.
 * <ul>
 *   <li><b>Beer</b> (6, Ridder): 2 = Verdediging +16 en Vads +94; 4 = Kracht +14; 6 = Schade tegen bazen +9%.</li>
 *   <li><b>Hert</b> (6, Jager): 2 = Behendigheid +12; 4 = Aanvalssnelheid +6%; 6 = Kritiek +4%.</li>
 *   <li><b>Zwaan</b> (6, Magier): 2 = Wijsheid +12; 4 = Heal-kracht +14; 6 = Elementschade +8%.</li>
 *   <li><b>Toernooi</b> (4, field bosses): 2 = Vads +140; 4 = Schade tegen bazen +11%.</li>
 *   <li><b>Kroonwacht</b> (6, the dungeon's chests): 2 = Verdediging +18; 4 = Cooldownreductie +6%; 6 = "Na u": every 20 s your next hit
 *       does +42%.</li>
 * </ul>
 */
public final class Z8Sets {
    public static final String BEER = "beer", HERT = "hert", ZWAAN = "zwaan", TOERNOOI = "toernooi", KROONWACHT = "kroonwacht";
    public static final List<String> SETS = List.of(BEER, HERT, ZWAAN, TOERNOOI, KROONWACHT);
    public static final double BEER_BAZEN = 1.09, TOERNOOI_BAZEN = 1.11, NA_U = 1.42;
    public static final int NA_U_TICKS = 20 * 20;
    private static final EquipmentSlot[] HARNAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Slot[] VIRTUEEL = {Slot.HANDSCHOENEN, Slot.CAPE, Slot.ARMBAND};
    private static final Map<UUID, Long> GEBRUIKT = new ConcurrentHashMap<>();

    private Z8Sets() {
    }

    public static List<String> stukkenVan(String set) {
        return switch (set) {
            case BEER -> Z8Loot.BEER;
            case HERT -> Z8Loot.HERT;
            case ZWAAN -> Z8Loot.ZWAAN;
            case TOERNOOI -> Z8Loot.TOERNOOI;
            default -> Z8Loot.KROONWACHT;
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
    public static Stats stats(int beer, int hert, int zwaan, int toernooi, int kroon) {
        Stats s = new Stats();
        if (beer >= 2) {
            s.plus(Stat.VERDEDIGING, 16);
            s.plus(Stat.VADS, 94);
        }
        if (beer >= 4) {
            s.plus(Stat.KRACHT, 14);
        }
        if (hert >= 2) {
            s.plus(Stat.BEHENDIGHEID, 12);
        }
        if (hert >= 4) {
            s.plus(Stat.AANVALSSNELHEID, 6);
        }
        if (hert >= 6) {
            s.plus(Stat.KRITIEK, 4);
        }
        if (zwaan >= 2) {
            s.plus(Stat.WIJSHEID, 12);
        }
        if (zwaan >= 4) {
            s.plus(Stat.HEALKRACHT, 14);
        }
        if (zwaan >= 6) {
            s.plus(Stat.ELEMENTSCHADE, 8);
        }
        if (toernooi >= 2) {
            s.plus(Stat.VADS, 140);
        }
        if (kroon >= 2) {
            s.plus(Stat.VERDEDIGING, 18);
        }
        if (kroon >= 4) {
            s.plus(Stat.COOLDOWNREDUCTIE, 6);
        }
        return s;
    }

    public static Stats stats(Player p) {
        return stats(stukken(p, BEER), stukken(p, HERT), stukken(p, ZWAAN), stukken(p, TOERNOOI), stukken(p, KROONWACHT));
    }

    /** The boss-damage factor of this player's sets (Beer 6, Toernooi 4). */
    public static double bazenFactor(Player p) {
        return (stukken(p, BEER) >= 6 ? BEER_BAZEN : 1) * (stukken(p, TOERNOOI) >= 4 ? TOERNOOI_BAZEN : 1);
    }

    /** Kroonwacht 6: is "Na u" ready (and use it)? */
    public static boolean naU(ServerPlayer p) {
        if (stukken(p, KROONWACHT) < 6) {
            return false;
        }
        long nu = p.level().getGameTime();
        Long vorig = GEBRUIKT.get(p.getUUID());
        if (vorig != null && nu - vorig < NA_U_TICKS && nu >= vorig) {
            return false;
        }
        GEBRUIKT.put(p.getUUID(), nu);
        return true;
    }
}
