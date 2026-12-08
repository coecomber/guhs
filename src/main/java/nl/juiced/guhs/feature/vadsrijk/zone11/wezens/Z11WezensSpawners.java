package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * The zone-11 spawners (kern {@link Spawners}; what lives where: {@link Z11WezensPlekken}). Open air in land I, a band round the floor
 * ({@code grot(minY, maxY)}) everywhere else (land II's sheds and tanks, every terrace of Grauwhoven, the stairs, the barracks). Never in a
 * town, rest area, the empty land or a boss arena ({@link Z11WereldPlekken#veilig}), never within {@link #KAMPVUUR} of a zone-11 campfire.
 * <p><b>Freed land per player (BESLOTEN B4):</b> a spawner only counts the players who have NOT freed its land (or, for a restgrauw corner,
 * whose corner is not coloured yet): {@code Spawners.TELT} (a kern hook, z11-wezens VERZOEK). Two players side by side: the one who still
 * needs the creatures wakes the spawner, the other one does not.
 */
public final class Z11WezensSpawners {
    public static final double ELITE = 0.05;
    public static final int KAMPVUUR = 12;
    public static final List<Spawners.Spawner> ALLE = new ArrayList<>();
    private static final Set<String> IDS = new HashSet<>();
    public static final Map<String, Integer> MAX_PER_GEBIED = new LinkedHashMap<>();
    private static boolean geregistreerd;

    private Z11WezensSpawners() {
    }

    public static void registreer() {
        if (!geregistreerd) {
            geregistreerd = true;
            Spawners.VERBODEN.add((sl, p) -> VadsrijkZones.zoneVan(p.getX() + 0.5, p.getZ() + 0.5) == VadsrijkZones.Zone.Z11 && verboden(p));
            Spawners.TELT.add(Z11WezensSpawners::telt);   // z11-wezens VERZOEK (kern Spawners.TELT)
        }
        for (Spawners.Spawner s : ALLE) {
            Spawners.afmelden(s.id());
        }
        ALLE.clear();
        IDS.clear();
        MAX_PER_GEBIED.clear();
        for (Z11WezensPlekken.Regio r : Z11WezensPlekken.REGIOS) {
            r.wezens().forEach((soort, n) -> {
                var type = Z11WezensRegistry.SOORTEN.get(soort);
                if (type == null) {
                    return;
                }
                int[] lv = Z11WezensPlekken.levels(soort, r);
                Spawners.Spawner s = new Spawners.Spawner("z11wezens:" + r.id() + "#" + soort, r.centrum(), r.straal(), type, n, respawn(soort), lv[0], lv[1],
                        null, ELITE);
                s(r.grot() ? s.grot(r.minY(), r.maxY()) : s, r.gebied());
            });
        }
    }

    /** Does this player wake this spawner? Every spawner that is not ours: yes. Ours: only while he has not freed its land. */
    public static boolean telt(Spawners.Spawner s, ServerPlayer p) {
        if (!IDS.contains(s.id())) {
            return true;
        }
        int ring = Z11WezensPlekken.ringVanSpawner(s.id());
        return ring == 0 || !Z11Wezen.vrij(p, ring);
    }

    /** A town, a rest area, the empty land, a boss arena or a campfire: nothing of ours spawns here. */
    public static boolean verboden(BlockPos p) {
        if (Z11WereldPlekken.veilig(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)) {
            return true;
        }
        for (String kv : Z11Ids.KAMPVUREN) {
            BlockPos b = Z11WereldPlekken.plek("zone11_kampvuur_" + kv.substring("zone11_".length()));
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
            case "holle_wachter" -> 900;
            case "leegkraai", "holschaap" -> 700;
            default -> 800;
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
}
