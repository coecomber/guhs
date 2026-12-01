package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken;

/**
 * The zone-9 spawners (kern {@link Spawners}; what lives where: {@link Z9WezensPlekken#REGIOS}). Open air, only on the book's own ground
 * ({@link #goedeBodem}: paper grass, its slab with blades, ink letters, bare paper, earth), so never on a roof, a pop-up, the ribbon or a
 * bridge, and never on safe ground (a tale's circle + 4, De Boekenlegger, the campfires). Plain paper slabs are no ground for kern's
 * open-air search (it wants a block you stand ON), the full blocks between them are. Six named leaders.
 */
public final class Z9WezensSpawners {
    public static final double ELITE = 0.05;
    public static final List<Spawners.Spawner> ALLE = new ArrayList<>();
    private static final Set<String> IDS = new HashSet<>();
    /** Kern area -> how many can live there together. */
    public static final Map<String, Integer> MAX_PER_GEBIED = new LinkedHashMap<>();
    private static boolean geregistreerd;

    private Z9WezensSpawners() {
    }

    public static void registreer() {
        if (!geregistreerd) {
            geregistreerd = true;
            Spawners.VERBODEN.add((sl, p) -> Z9WezensPlekken.inZone(p.getX() + 0.5, p.getY(), p.getZ() + 0.5) && Z9WezensPlekken.veiligPlek(p.getX() + 0.5, p.getZ() + 0.5));
            Spawners.VERBODEN_VOOR.add((s, p) -> {
                if (!IDS.contains(s.id())) {
                    return false;
                }
                var server = ServerLifecycleHooks.getCurrentServer();
                ServerLevel sl = server == null ? null : Vadsrijk.level(server);
                return sl != null && !goedeBodem(sl.getBlockState(p.below()));
            });
        }
        ALLE.clear();
        IDS.clear();
        MAX_PER_GEBIED.clear();
        for (Z9WezensPlekken.Regio r : Z9WezensPlekken.REGIOS) {
            r.wezens().forEach((soort, n) -> s(new Spawners.Spawner("z9wezens:" + r.id() + "#" + soort, r.centrum(), r.straal(), Z9WezensRegistry.SOORTEN.get(soort), n,
                    respawn(soort), r.minLevel(), r.maxLevel(), null, ELITE), r.gebied()));
        }
        for (Z9WezensPlekken.Leider l : Z9WezensPlekken.LEIDERS) {
            s(new Spawners.Spawner("z9wezens:leider_" + l.naam(), l.plek(), 5, Z9WezensRegistry.SOORTEN.get(l.soort()), 1, 6000, l.level(), l.level(), null, 1.0), "leiders");
        }
    }

    private static int respawn(String soort) {
        return switch (soort) {
            case "doornrank", "vouwvogel" -> 700;
            default -> 850;
        };
    }

    private static void s(Spawners.Spawner sp, String gebied) {
        Spawners.registreer(sp);
        ALLE.add(sp);
        IDS.add(sp.id());
        MAX_PER_GEBIED.merge(gebied, sp.max(), Integer::sum);
    }

    /** May a creature of the book spawn on this block? */
    public static boolean goedeBodem(BlockState s) {
        return s.is(Z9Blokken.PAPIERGRAS.get()) || s.is(Z9Blokken.SPRIETPLAAT.get()) || s.is(Z9Blokken.PAPIERGRAS_PLAAT.get()) || s.is(Z9Blokken.INKTLETTER.get())
                || s.is(Z9Blokken.INKTLETTER_PLAAT.get()) || s.is(Z9Blokken.PAPIER.get()) || s.is(Z9Blokken.PAPIER_PLAAT.get()) || s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK)
                || s.is(Blocks.MOSS_BLOCK);
    }

    /** How many of a kind can be alive at once in an area. */
    public static int tegelijk(String soort, String gebied) {
        return Z9WezensPlekken.regios(soort, gebied).stream().mapToInt(r -> r.wezens().get(soort)).sum();
    }

    public static int maxTotaal() {
        return MAX_PER_GEBIED.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** The kern area here (dev). */
    static String gebiedOp(BlockPos p) {
        var g = nl.juiced.guhs.feature.vadsrijk.kern.Gebieden.op(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        return g == null ? "-" : g.id();
    }
}
