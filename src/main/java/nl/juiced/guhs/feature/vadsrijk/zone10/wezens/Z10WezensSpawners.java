package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * The zone-10 spawners (kern {@link Spawners}; what lives where: {@link Z10WezensPlekken#REGIOS}). Every one in the halls and galleries is a
 * cave spawner {@code grot(minY, maxY)} round the floor of its spot; the old goat outside is open air. Never in a town, rest area, the
 * empty mountain or a boss arena ({@link Z10WereldPlekken#veilig}), never within {@link #KAMPVUUR} of a campfire of zone 10.
 */
public final class Z10WezensSpawners {
    public static final double ELITE = 0.05;
    public static final int KAMPVUUR = 10;
    public static final List<Spawners.Spawner> ALLE = new ArrayList<>();
    private static final Set<String> IDS = new HashSet<>();
    /** Area -> how many can live there together. */
    public static final Map<String, Integer> MAX_PER_GEBIED = new LinkedHashMap<>();
    private static boolean geregistreerd;

    private Z10WezensSpawners() {
    }

    public static void registreer() {
        if (!geregistreerd) {
            geregistreerd = true;
            Spawners.VERBODEN.add((sl, p) -> VadsrijkZones.inZone10(p.getX() + 0.5, p.getZ() + 0.5) && verboden(p));
        }
        for (Spawners.Spawner s : ALLE) {
            Spawners.afmelden(s.id());
        }
        ALLE.clear();
        IDS.clear();
        MAX_PER_GEBIED.clear();
        for (Z10WezensPlekken.Regio r : Z10WezensPlekken.REGIOS) {
            r.wezens().forEach((soort, n) -> {
                Spawners.Spawner s = new Spawners.Spawner("z10wezens:" + r.id() + "#" + soort, r.centrum(), r.straal(), Z10WezensRegistry.SOORTEN.get(soort), n,
                        respawn(soort), r.minLevel(), r.maxLevel(), null, soort.equals("oude_bok") ? 0 : ELITE);
                s(r.grot() ? s.grot(r.minY(), r.maxY()) : s, r.gebied());
            });
        }
    }

    /** A town, a rest area, the rock, a boss arena or a campfire: nothing of ours spawns here. */
    public static boolean verboden(BlockPos p) {
        if (Z10WereldPlekken.veilig(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)) {
            Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
            Z10WereldPlekken.Gebied buiten = g == null ? Z10WereldPlekken.gebied(p.getX() + 0.5, p.getZ() + 0.5) : null;
            if (g != null || buiten == null || buiten.veilig()) {
                return true;   // (outside the halls the flank has no height: the flat lookup decides)
            }
        }
        for (String kv : Z10Ids.KAMPVUREN) {
            BlockPos b = Z10WereldPlekken.plek("zone10_kampvuur_" + kv.substring(7));
            if (b != null && Math.abs(b.getY() - p.getY()) <= 16) {
                double dx = b.getX() - p.getX(), dz = b.getZ() - p.getZ();
                if (dx * dx + dz * dz <= KAMPVUUR * KAMPVUUR) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int respawn(String soort) {
        return switch (soort) {
            case "oude_bok" -> 6000;
            case "grotvleermuis", "stofmot" -> 700;
            default -> 850;
        };
    }

    private static void s(Spawners.Spawner sp, String gebied) {
        Spawners.registreer(sp);
        ALLE.add(sp);
        IDS.add(sp.id());
        MAX_PER_GEBIED.merge(gebied, sp.max(), Integer::sum);
    }

    public static boolean ons(String spawnerId) {
        return IDS.contains(spawnerId);
    }

    public static int maxTotaal() {
        return MAX_PER_GEBIED.values().stream().mapToInt(Integer::intValue).sum();
    }
}
