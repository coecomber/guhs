package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;

/**
 * The zone-7 spawners (kern {@link Spawners}), per area a small mix (two kinds per spot), slow respawn, ~75 alive at most in the whole
 * zone (incl. the leaders):
 * <ul>
 *   <li>De stille straten (the town's alleys): Dempers of all four kinds + runaway Poetsers and Bezorgers;</li>
 *   <li>De Zuidoever: Stoomkevers, Bezorgers, Vonkjes;</li>
 *   <li>De Vadshoeves + the eastern meadows: Oogsters, Stoomkevers, Poetsers, a Wachter;</li>
 *   <li>De Kopermijn (surface): Kopervonken, Boor-automaten, Stoomkevers (the cave run inside is the kerker slice's own);</li>
 *   <li>De Weerheuvel (the broken masts): Vonkwezens, Vonkjes, Spoelvonken;</li>
 *   <li>Het Proefveld: Vonkwezens, Spoelvonken, Vonkjes, a Wachter; at NIGHT extra Vonkwezens on their own spot;</li>
 *   <li>one named area leader per area (elite, lv max + 1..2, 5 min).</li>
 * </ul>
 */
public final class Z7WezensSpawners {
    public static final double ELITE = 0.05;
    public static final List<Spawners.Spawner> ALLE = new ArrayList<>();
    public static final Map<String, Integer> MAX_PER_GEBIED = new LinkedHashMap<>();
    private static boolean geregistreerd;

    record Soort(String naam, Supplier<? extends EntityType<? extends VadsrijkMob>> type, int max, int respawn) {
        Soort metMax(int n) {
            return new Soort(naam, type, n, respawn);
        }
    }

    private Z7WezensSpawners() {
    }

    private static List<Soort> mix(String gebied) {
        Soort demper = new Soort("demper", Z7WezensRegistry.DEMPER, 2, 900);
        Soort toeter = new Soort("demper_toeteraar", Z7WezensRegistry.DEMPER_TOETERAAR, 2, 1000);
        Soort rook = new Soort("demper_rookguh", Z7WezensRegistry.DEMPER_ROOKGUH, 2, 1000);
        Soort poster = new Soort("demper_posterplakker", Z7WezensRegistry.DEMPER_POSTERPLAKKER, 2, 1000);
        Soort vonkje = new Soort("vonkje", Z7WezensRegistry.VONKJE, 3, 700);
        Soort vonkwezen = new Soort("vonkwezen", Z7WezensRegistry.VONKWEZEN, 2, 1000);
        Soort spoel = new Soort("spoelvonk", Z7WezensRegistry.SPOELVONK, 2, 1000);
        Soort koper = new Soort("kopervonk", Z7WezensRegistry.KOPERVONK, 3, 900);
        Soort poetser = new Soort("automaat_poetser", Z7WezensRegistry.AUTOMAAT_POETSER, 2, 900);
        Soort bezorger = new Soort("automaat_bezorger", Z7WezensRegistry.AUTOMAAT_BEZORGER, 2, 900);
        Soort oogster = new Soort("automaat_oogster", Z7WezensRegistry.AUTOMAAT_OOGSTER, 2, 1100);
        Soort boor = new Soort("automaat_boor", Z7WezensRegistry.AUTOMAAT_BOOR, 2, 1000);
        Soort wachter = new Soort("automaat_wachter", Z7WezensRegistry.AUTOMAAT_WACHTER, 1, 1400);
        Soort kever = new Soort("stoomkever", Z7WezensRegistry.STOOMKEVER, 3, 900);
        return switch (gebied) {
            case "straten" -> List.of(demper, toeter, poetser, rook, demper.metMax(2), poster, bezorger);
            case "zuidoever" -> List.of(kever, bezorger, vonkje.metMax(2));
            case "hoeves" -> List.of(oogster, kever, poetser, wachter);
            case "weiden" -> List.of(kever, oogster, bezorger.metMax(1));
            case "kopermijn" -> List.of(koper, boor, kever.metMax(2));
            case "weerheuvel" -> List.of(vonkwezen, vonkje, spoel);
            default -> List.of(vonkwezen, spoel, vonkje, wachter);
        };
    }

    public static void registreer() {
        if (!geregistreerd) {
            geregistreerd = true;
            Spawners.VERBODEN.add((sl, p) -> p.getY() >= Spawners.OPPERVLAK_MIN_Y && Z7WezensPlekken.veiligPlek(p.getX() + 0.5, p.getZ() + 0.5));   // (surface only: caves below are the kerker slice's)
            // the proefveld night spot: Vonkwezens only at night
            Spawners.VERBODEN.add((sl, p) -> sl.isBrightOutside() && Z7WezensPlekken.PROEF_NACHT.distToCenterSqr(p.getX(), Z7WezensPlekken.PROEF_NACHT.getY(), p.getZ())
                    <= (Z7WezensPlekken.PROEF_NACHT_STRAAL + 2) * (Z7WezensPlekken.PROEF_NACHT_STRAAL + 2));
        }
        ALLE.clear();
        MAX_PER_GEBIED.clear();
        Map<String, Integer> teller = new LinkedHashMap<>();
        for (Z7WezensPlekken.Regio r : Z7WezensPlekken.REGIOS) {
            List<Soort> m = mix(r.gebied());
            Z7WezensPlekken.Gebied g = Z7WezensPlekken.gebied(r.gebied());
            int i = teller.merge(r.gebied(), 1, Integer::sum) - 1;
            for (int k = 0; k < 2; k++) {
                Soort s = m.get((i * 2 + k) % m.size());
                s(r.gebied(), r.id() + "#" + s.naam(), r.centrum(), r.straal(), s.type(), Math.max(1, s.max() - k), s.respawn(), g.minLevel(), g.maxLevel(),
                        null, ELITE);
            }
        }
        s("proefveld", "z7w_proef_nacht#vonkwezen", Z7WezensPlekken.PROEF_NACHT, Z7WezensPlekken.PROEF_NACHT_STRAAL, Z7WezensRegistry.VONKWEZEN, 3, 800,
                69, 70, null, ELITE);
        leider("snor", Z7WezensRegistry.DEMPER, 64);
        leider("kever_ketel", Z7WezensRegistry.STOOMKEVER, 63);
        leider("ouwe_ploeg", Z7WezensRegistry.AUTOMAAT_OOGSTER, 66);
        leider("boorbaas_bram", Z7WezensRegistry.AUTOMAAT_BOOR, 68);
        leider("flits", Z7WezensRegistry.SPOELVONK, 70);
    }

    private static void s(String gebied, String naam, BlockPos c, int straal, Supplier<? extends EntityType<? extends VadsrijkMob>> type, int max, int respawn,
            int minLv, int maxLv, Element e, double elite) {
        Spawners.Spawner sp = new Spawners.Spawner("z7wezens:" + naam, c, straal, type, max, respawn, minLv, maxLv, e, elite);
        Spawners.registreer(sp);
        ALLE.add(sp);
        MAX_PER_GEBIED.merge(gebied, max, Integer::sum);
    }

    private static void leider(String naam, Supplier<? extends EntityType<? extends VadsrijkMob>> type, int lv) {
        BlockPos p = Z7WezensPlekken.LEIDERS.get(naam);
        Spawners.Spawner sp = new Spawners.Spawner("z7wezens:leider_" + naam, p, 3, type, 1, 6000, lv, lv, null, 1.0);
        Spawners.registreer(sp);
        ALLE.add(sp);
        MAX_PER_GEBIED.merge("leiders", 1, Integer::sum);
    }

    public static int maxTotaal() {
        return MAX_PER_GEBIED.values().stream().mapToInt(Integer::intValue).sum();
    }
}
