package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;

/**
 * The zone-8 spawners (kern {@link Spawners}; what lives where: {@link Z8WezensPlekken#REGIOS}). Open air, but every kind only on its own
 * ground ({@link #goedeBodem}: grass and forest floor, sand, farmland, the ruin's stones), so nothing spawns on a roof, a branch, a
 * grandstand, a bridge or the soapbox track (the zone-7 street bug of 1.11.4); and never on a safe spot. Eight named area leaders.
 */
public final class Z8WezensSpawners {
    public static final double ELITE = 0.05;
    public static final List<Spawners.Spawner> ALLE = new ArrayList<>();
    /** Spawner id -> ground. */
    static final Map<String, Z8WezensPlekken.Bodem> BODEM = new HashMap<>();
    /** Kern area -> how many can live there together (quest creatures: at least 6 of a kind, VERHAAL 13b). */
    public static final Map<String, Integer> MAX_PER_GEBIED = new LinkedHashMap<>();
    private static boolean geregistreerd;

    private Z8WezensSpawners() {
    }

    public static void registreer() {
        if (!geregistreerd) {
            geregistreerd = true;
            // (surface only: the kerker lies at y 8..60 under the ruin)
            Spawners.VERBODEN.add((sl, p) -> p.getY() > 60 && Z8WezensPlekken.veiligPlek(p.getX() + 0.5, p.getZ() + 0.5)
                    && Z8WezensPlekken.inZone(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
            Spawners.VERBODEN_VOOR.add((s, p) -> {
                Z8WezensPlekken.Bodem b = BODEM.get(s.id());
                var server = ServerLifecycleHooks.getCurrentServer();
                ServerLevel sl = b == null || server == null ? null : Vadsrijk.level(server);
                return sl != null && !goedeBodem(sl.getBlockState(p.below()), b);
            });
        }
        ALLE.clear();
        MAX_PER_GEBIED.clear();
        BODEM.clear();
        for (Z8WezensPlekken.Regio r : Z8WezensPlekken.REGIOS) {
            r.wezens().forEach((soort, n) -> s(new Spawners.Spawner("z8wezens:" + r.id() + "#" + soort, r.centrum(), r.straal(), Z8WezensRegistry.SOORTEN.get(soort), n,
                    respawn(soort), r.minLevel(), r.maxLevel(), null, ELITE), r.bodem(), r.gebied()));
        }
        for (Z8WezensPlekken.Leider l : Z8WezensPlekken.LEIDERS) {
            s(new Spawners.Spawner("z8wezens:leider_" + l.naam(), l.plek(), 4, Z8WezensRegistry.SOORTEN.get(l.soort()), 1, 6000, l.level(), l.level(), null, 1.0),
                    l.bodem(), "leiders");
        }
    }

    private static int respawn(String soort) {
        return switch (soort) {
            case "meeuw", "mol" -> 700;
            case "everzwijn", "harnasje", "trommelaar" -> 1000;
            default -> 850;
        };
    }

    private static void s(Spawners.Spawner sp, Z8WezensPlekken.Bodem bodem, String gebied) {
        Spawners.registreer(sp);
        ALLE.add(sp);
        BODEM.put(sp.id(), bodem);
        MAX_PER_GEBIED.merge(gebied, sp.max(), Integer::sum);
    }

    /** May a creature of this ground spawn on this block? */
    public static boolean goedeBodem(BlockState s, Z8WezensPlekken.Bodem bodem) {
        Block b = s.getBlock();
        boolean aarde = s.is(BlockTags.DIRT) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT)
                || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MUD) || s.is(Blocks.MYCELIUM);
        boolean zand = s.is(BlockTags.SAND) || s.is(Blocks.SANDSTONE) || s.is(Blocks.GRAVEL);
        return switch (bodem) {
            case GRAS -> aarde || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.STONE) || s.is(Blocks.ANDESITE) || s.is(Blocks.GRAVEL)
                    || BuiltInRegistries.BLOCK.getKey(b).getPath().endsWith("_terracotta") && s.is(BlockTags.TERRACOTTA);
            case ZAND -> zand;
            case AKKER -> s.is(Blocks.FARMLAND) || aarde;
            case RUINE -> aarde || s.is(Blocks.STONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(BlockTags.STONE_BRICKS) || s.is(Blocks.ANDESITE)
                    || s.is(Blocks.GRAVEL) || s.is(Blocks.TUFF);
        };
    }

    /** How many of a kind can be alive at once in an area. */
    public static int tegelijk(String soort, String gebied) {
        return Z8WezensPlekken.regios(soort, gebied).stream().mapToInt(r -> r.wezens().get(soort)).sum();
    }

    public static int maxTotaal() {
        return MAX_PER_GEBIED.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Where this spot is far from every area (dev): the centre's kern area. */
    static String gebiedOp(BlockPos p) {
        var g = nl.juiced.guhs.feature.vadsrijk.kern.Gebieden.op(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        return g == null ? "-" : g.id();
    }
}
