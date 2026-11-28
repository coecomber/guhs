package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot;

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
 * The four zone-7 sets (copper/brass steampunk; clear stat names). The stat part is {@link #stats}; the damage parts live in
 * Z7WezensRegistry's Schade hooks.
 * <ul>
 *   <li><b>Monteur</b> (6, Ridder + Jager): 2 = Verdediging +15 en Vads +86; 4 = Schade tegen bazen +8%; 6 = Aanvalssnelheid +6%.</li>
 *   <li><b>Uitvinder</b> (6, Magier): 2 = Wijsheid +11; 4 = Heal-kracht +13; 6 = Elementschade +7%.</li>
 *   <li><b>Raderwacht</b> (4, field bosses, Episch): 2 = Vads +130; 4 = Schade tegen bazen +10%.</li>
 *   <li><b>Centralewacht</b> (6, Episch, for the dungeon's chests): 2 = Kritiek +4%; 4 = Cooldownreductie +6%; 6 = "Stoomdruk":
 *       every 20 s your next hit does +40% damage.</li>
 * </ul>
 */
public final class Z7Sets {
    public static final String MONTEUR = "monteur", UITVINDER = "uitvinder", RADERWACHT = "raderwacht", CENTRALEWACHT = "centralewacht";
    public static final List<String> SETS = List.of(MONTEUR, UITVINDER, RADERWACHT, CENTRALEWACHT);
    public static final double BAZEN_4 = 1.08, RADER_BAZEN_4 = 1.10, STOOMDRUK = 1.4;
    public static final int STOOMDRUK_TICKS = 20 * 20;
    private static final EquipmentSlot[] HARNAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Slot[] VIRTUEEL = {Slot.HANDSCHOENEN, Slot.CAPE, Slot.ARMBAND};
    private static final Map<UUID, Long> DRUK = new ConcurrentHashMap<>();

    private Z7Sets() {
    }

    public static List<String> stukkenVan(String set) {
        return switch (set) {
            case MONTEUR -> Z7Loot.MONTEUR;
            case UITVINDER -> Z7Loot.UITVINDER;
            case RADERWACHT -> Z7Loot.RADERWACHT;
            default -> Z7Loot.CENTRALEWACHT;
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

    public static Stats stats(Player p) {
        Stats s = new Stats();
        int mo = stukken(p, MONTEUR), ui = stukken(p, UITVINDER), ra = stukken(p, RADERWACHT), ce = stukken(p, CENTRALEWACHT);
        if (mo >= 2) {
            s.plus(Stat.VERDEDIGING, 15);
            s.plus(Stat.VADS, 86);
        }
        if (mo >= 6) {
            s.plus(Stat.AANVALSSNELHEID, 6);
        }
        if (ui >= 2) {
            s.plus(Stat.WIJSHEID, 11);
        }
        if (ui >= 4) {
            s.plus(Stat.HEALKRACHT, 13);
        }
        if (ui >= 6) {
            s.plus(Stat.ELEMENTSCHADE, 7);
        }
        if (ra >= 2) {
            s.plus(Stat.VADS, 130);
        }
        if (ce >= 2) {
            s.plus(Stat.KRITIEK, 4);
        }
        if (ce >= 4) {
            s.plus(Stat.COOLDOWNREDUCTIE, 6);
        }
        return s;
    }

    /** The boss-damage factor of this player's sets (Monteur 4, Raderwacht 4). */
    public static double bazenFactor(Player p) {
        double f = 1;
        if (stukken(p, MONTEUR) >= 4) {
            f *= BAZEN_4;
        }
        if (stukken(p, RADERWACHT) >= 4) {
            f *= RADER_BAZEN_4;
        }
        return f;
    }

    /** Centralewacht 6: is the steam pressure ready (and use it)? */
    public static boolean stoomdruk(ServerPlayer p) {
        if (stukken(p, CENTRALEWACHT) < 6) {
            return false;
        }
        long nu = p.level().getGameTime();
        Long vorig = DRUK.get(p.getUUID());
        if (vorig != null && nu - vorig < STOOMDRUK_TICKS && nu >= vorig) {
            return false;
        }
        DRUK.put(p.getUUID(), nu);
        return true;
    }
}
