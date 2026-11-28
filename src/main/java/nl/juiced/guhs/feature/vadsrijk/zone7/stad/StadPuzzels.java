package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Z7-STAD: the five ward contraption puzzles (VASTELAND_REVAMP ronde 11), played on the Vadsrijk talking screen like the
 * zone-6 puzzles ({@code Z6Puzzels}), but each a small machine with a real state you change step by step (shown on every page):
 * <ul>
 *   <li><b>ambacht</b> "De laatste klok" (Messinggieterij): pick the bell mould, then open the valves in the order of the
 *   gietmeester's rhyme (vuur, smelt, giet, koel); a valve too early = everything snaps shut (the mould stays).</li>
 *   <li><b>haven</b> "Ronkie in de sluis": two sluice slides and two lock gates; get Raderboot Ronkie down into the
 *   binnenhaven, then fill the lock again for the next boat. A gate only opens on a level water, never two at once.</li>
 *   <li><b>uitvinder</b> "Het spoelenpad": the spark jumps from coil to coil, only to a coil of the same colour or number, never
 *   into one with a vonkwezen in it; from the Teslatoren to the Academie in five jumps (a wrong jump = back to the start).</li>
 *   <li><b>station</b> "De wissels": three tube-post switches; send three letters to the right address (a wrong address comes
 *   back, the Wijstoren's grey box makes them grey).</li>
 *   <li><b>platteland</b> "Draden over de masten": hang the three wires on the right masts (Boer Bougie's clues), then switch them
 *   on from soft to strong.</li>
 * </ul>
 * Solo-friendly: nothing is timed, a mistake explains itself. Solved: {@code NpcApi.meld(p, "z7", "puzzel_<wijk>")} every time
 * (the quest picks up the first), the console sparkles, a title. Usable any time (also without the quest).
 */
public final class StadPuzzels {
    static final String SLEUTEL = "vr_z7stad_puzzel";
    static final String K = Z7Stad.K + "puzzel.";
    static final int STOP = 99;

    /** The open puzzle of a player: which ward, its state, where the console is (or null). */
    private static final class Open {
        final String wijk;
        final int[] s = new int[8];
        @Nullable
        final BlockPos kast;

        Open(String wijk, @Nullable BlockPos kast) {
            this.wijk = wijk;
            this.kast = kast;
        }
    }

    private static final Map<UUID, Open> OPEN = new ConcurrentHashMap<>();

    private StadPuzzels() {
    }

    static void init() {
        Praat.luister(SLEUTEL, StadPuzzels::antwoord);
    }

    // ---- data -------------------------------------------------------------------------------------------------------------------

    // ambacht: moulds (1 = the bell with guh ears), valves in order
    static final int AMB_VORMEN = 4, AMB_GOEDE_VORM = 1;
    static final String[] AMB_KLEPPEN = {"vuur", "smelt", "giet", "koel"};
    /** The order the valves are shown in (not the right order). */
    static final int[] AMB_KNOPPEN = {2, 0, 3, 1};

    // uitvinder: per jump the three coils {kleur, getal, vonkwezen}; the current coil before jump 0 is the Teslatoren (roze 3)
    static final int ROZE = 0, BLAUW = 1, GROEN = 2, GEEL = 3;
    static final int[][][] SPOELEN = {
            {{BLAUW, 3, 0}, {GROEN, 5, 0}, {GEEL, 1, 0}},
            {{ROZE, 2, 0}, {BLAUW, 6, 1}, {GEEL, 3, 0}},
            {{GROEN, 4, 0}, {GEEL, 4, 0}, {ROZE, 1, 0}},
            {{GROEN, 4, 0}, {BLAUW, 2, 0}, {GEEL, 7, 1}},
            {{BLAUW, 5, 0}, {GROEN, 2, 1}, {ROZE, 4, 0}}};
    static final int[] START_SPOEL = {ROZE, 3, 0};

    // station: the letters (address index) and the network: W1 links -> W2, rechts -> W3; W2 links stadhuis, rechts bakkerij;
    // W3 links academie, rechts wijstoren
    static final String[] ADRESSEN = {"stadhuis", "bakkerij", "academie", "wijstoren"};
    static final int[] BRIEVEN = {0, 1, 2};

    // platteland: masts noord, midden, zuid; wires windvlieger, molen, schuur; the right wire per mast, then the switch order
    static final String[] DRADEN = {"windvlieger", "molen", "schuur"};
    static final int[] MAST_DRAAD = {0, 1, 2};
    static final int[] AAN_VOLGORDE = {0, 1, 2};

    // ---- opening ----------------------------------------------------------------------------------------------------------------

    /** Opens a ward puzzle for this player (from the console, the quest action or the dev command). */
    public static void open(ServerPlayer p, String wijk, @Nullable BlockPos kast) {
        if (Z7Wijken.index(wijk) < 0) {
            return;
        }
        Open o = new Open(wijk, kast);
        begin(o);
        OPEN.put(p.getUUID(), o);
        List<Praat.Regel> r = new ArrayList<>();
        r.add(regel(o, "intro"));
        if (StadData.puzzelOpgelost(p, wijk)) {
            r.add(regel(o, "weer"));
        }
        toon(p, o, r);
    }

    private static void begin(Open o) {
        java.util.Arrays.fill(o.s, 0);
        if (o.wijk.equals("haven")) {
            // slides open (1), gates closed (0), level middle (1), Ronkie in the lock (0)
            o.s[0] = 1;
            o.s[1] = 1;
            o.s[4] = 1;
        }
    }

    private static Praat.Regel regel(Open o, String deel, Object... args) {
        return new Praat.Regel(null, K + o.wijk + ".titel", K + o.wijk + "." + deel, args);
    }

    /** Shows the lines + the state page with the options for the current state. */
    private static void toon(ServerPlayer p, Open o, List<Praat.Regel> r) {
        List<Praat.Optie> opties = new ArrayList<>();
        switch (o.wijk) {
            case "ambacht" -> {
                if (o.s[0] == 0) {
                    r.add(regel(o, "vorm.vraag"));
                    for (int i = 0; i < AMB_VORMEN; i++) {
                        opties.add(new Praat.Optie(i, K + "ambacht.vorm." + i));
                    }
                } else {
                    r.add(regel(o, "klep.stand", kleppen(o.s[1])));
                    for (int i : AMB_KNOPPEN) {
                        opties.add(new Praat.Optie(10 + i, K + "ambacht.klep." + AMB_KLEPPEN[i]));
                    }
                    opties.add(new Praat.Optie(20, K + "ambacht.klep.fluit"));
                }
            }
            case "haven" -> {
                r.add(regel(o, "stand", stand(o.s[0] == 1), stand(o.s[1] == 1), deur(o.s[2] == 1), deur(o.s[3] == 1),
                        Component.translatable(K + "haven.peil." + o.s[4]), Component.translatable(K + "haven.ronkie." + o.s[5])));
                opties.add(new Praat.Optie(0, K + "haven.optie.boven_" + (o.s[0] == 1 ? "dicht" : "open")));
                opties.add(new Praat.Optie(1, K + "haven.optie.onder_" + (o.s[1] == 1 ? "dicht" : "open")));
                opties.add(new Praat.Optie(2, K + "haven.optie.bovendeur_" + (o.s[2] == 1 ? "dicht" : "open")));
                opties.add(new Praat.Optie(3, K + "haven.optie.onderdeur_" + (o.s[3] == 1 ? "dicht" : "open")));
                if (o.s[5] == 0) {
                    opties.add(new Praat.Optie(4, K + "haven.optie.vooruit"));
                }
            }
            case "uitvinder" -> {
                int[] nu = o.s[0] == 0 ? START_SPOEL : SPOELEN[o.s[0] - 1][o.s[1]];
                r.add(regel(o, "stand", spoel(nu), o.s[0] + 1, SPOELEN.length));
                for (int i = 0; i < 3; i++) {
                    opties.add(new Praat.Optie(i, K + "uitvinder.spoel." + o.s[0] + "." + i));
                }
            }
            case "station" -> {
                r.add(regel(o, "stand", Component.translatable(K + "station.brief." + BRIEVEN[o.s[0]]), o.s[0] + 1, BRIEVEN.length,
                        kant(o.s[1]), kant(o.s[2]), kant(o.s[3])));
                for (int i = 0; i < 3; i++) {
                    opties.add(new Praat.Optie(i, K + "station.optie.w" + (i + 1)));
                }
                opties.add(new Praat.Optie(3, K + "station.optie.verstuur"));
            }
            case "platteland" -> {
                if (o.s[0] < 3) {
                    r.add(regel(o, "mast.vraag", Component.translatable(K + "platteland.mast." + o.s[0])));
                    for (int i = 0; i < DRADEN.length; i++) {
                        opties.add(new Praat.Optie(i, K + "platteland.draad." + DRADEN[i]));
                    }
                } else {
                    r.add(regel(o, "aan.vraag", o.s[1], DRADEN.length));
                    for (int i = 0; i < DRADEN.length; i++) {
                        opties.add(new Praat.Optie(10 + i, K + "platteland.schakel." + DRADEN[i]));
                    }
                }
            }
            default -> {
            }
        }
        opties.add(new Praat.Optie(STOP, K + "stop"));
        Praat.scene(p, SLEUTEL, r, opties.toArray(new Praat.Optie[0]));
    }

    private static Component kleppen(int open) {
        MutableComponent c = Component.empty();
        for (int i = 0; i < AMB_KLEPPEN.length; i++) {
            c.append(Component.translatable(K + "ambacht.klep." + AMB_KLEPPEN[i])
                    .withStyle(i < open ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
            c.append(Component.literal(i < open ? " ●  " : " ○  "));
        }
        return c;
    }

    private static Component stand(boolean open) {
        return Component.translatable(K + "haven." + (open ? "open" : "dicht"));
    }

    private static Component deur(boolean open) {
        return Component.translatable(K + "haven." + (open ? "deur_open" : "deur_dicht"));
    }

    private static Component kant(int k) {
        return Component.translatable(K + "station." + (k == 0 ? "links" : "rechts"));
    }

    private static Component spoel(int[] s) {
        return Component.translatable(K + "uitvinder.kleur." + s[0], s[1]);
    }

    // ---- answers ----------------------------------------------------------------------------------------------------------------

    private static void antwoord(ServerPlayer p, @Nullable Entity spreker, int optie) {
        if (!OPEN.containsKey(p.getUUID())) {
            return;
        }
        if (optie < 0 || optie == STOP) {
            OPEN.remove(p.getUUID());
            if (optie == STOP) {
                Praat.sluit(p);
            }
            return;
        }
        kies(p, optie);
    }

    /** Choose an option for the open puzzle (also the test path). False when no puzzle is open. */
    static boolean kies(ServerPlayer p, int k) {
        Open o = OPEN.get(p.getUUID());
        if (o == null) {
            return false;
        }
        List<Praat.Regel> r = new ArrayList<>();
        boolean klaar = switch (o.wijk) {
            case "ambacht" -> ambacht(p, o, k, r);
            case "haven" -> haven(p, o, k, r);
            case "uitvinder" -> uitvinder(p, o, k, r);
            case "station" -> station(p, o, k, r);
            case "platteland" -> platteland(p, o, k, r);
            default -> false;
        };
        if (klaar) {
            opgelost(p, o);
        } else {
            toon(p, o, r);
        }
        return true;
    }

    private static boolean ambacht(ServerPlayer p, Open o, int k, List<Praat.Regel> r) {
        if (o.s[0] == 0) {
            if (k == AMB_GOEDE_VORM) {
                o.s[0] = 1;
                goed(p, o, 1);
                r.add(regel(o, "vorm.goed"));
            } else if (k >= 0 && k < AMB_VORMEN) {
                fout(p, o);
                r.add(regel(o, "vorm.fout." + k));
            }
            return false;
        }
        if (k == 20) {
            StadScenes.geluid(p, SoundEvents.NOTE_BLOCK_FLUTE, 1f, 1.4f);
            r.add(regel(o, "klep.fluittoon"));
            return false;
        }
        int klep = k - 10;
        if (klep == o.s[1]) {
            o.s[1]++;
            goed(p, o, o.s[1]);
            if (o.s[1] >= AMB_KLEPPEN.length) {
                return true;
            }
            r.add(regel(o, "klep.goed." + klep));
        } else if (klep >= 0 && klep < AMB_KLEPPEN.length) {
            o.s[1] = 0;
            fout(p, o);
            r.add(regel(o, "klep.fout"));
        }
        return false;
    }

    /** haven: s0 bovenschuif, s1 onderschuif, s2 bovendeur, s3 onderdeur (1 = open), s4 peil 0..2, s5 Ronkie 0 kolk / 1 haven. */
    private static boolean haven(ServerPlayer p, Open o, int k, List<Praat.Regel> r) {
        int[] s = o.s;
        switch (k) {
            case 0, 1 -> {
                s[k] = 1 - s[k];
                StadScenes.geluid(p, SoundEvents.CHAIN_PLACE, 0.8f, 0.7f);
                int oud = s[4];
                s[4] = s[0] == 1 && s[1] == 0 ? 2 : s[0] == 0 && s[1] == 1 ? 0 : s[0] == 1 ? 1 : s[4];
                r.add(regel(o, s[4] > oud ? "peil.stijgt" : s[4] < oud ? "peil.zakt" : "peil.blijft"));
            }
            case 2, 3 -> {
                int ander = k == 2 ? 3 : 2;
                if (s[k] == 1) {
                    s[k] = 0;
                    StadScenes.geluid(p, SoundEvents.IRON_DOOR_CLOSE, 1f, 0.6f);
                    r.add(regel(o, "deur.dicht"));
                } else if (s[ander] == 1) {
                    fout(p, o);
                    r.add(regel(o, "deur.twee"));
                } else if ((k == 2 && s[4] != 2) || (k == 3 && s[4] != 0)) {
                    fout(p, o);
                    r.add(regel(o, "deur.druk"));
                } else {
                    s[k] = 1;
                    goed(p, o, 2);
                    r.add(regel(o, "deur.open"));
                }
            }
            case 4 -> {
                if (s[5] == 0 && s[3] == 1) {
                    s[5] = 1;
                    goed(p, o, 3);
                    StadScenes.geluid(p, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2), 1f, 1.2f);
                    r.add(regel(o, "ronkie.weg"));
                } else if (s[5] == 0 && s[2] == 1) {
                    fout(p, o);
                    r.add(regel(o, "ronkie.verkeerd"));
                } else {
                    fout(p, o);
                    r.add(regel(o, "ronkie.toet"));
                }
            }
            default -> {
            }
        }
        if (s[5] == 1 && s[2] == 0 && s[3] == 0 && s[4] == 2) {
            return true;
        }
        if (s[5] == 1 && s[2] == 0 && s[3] == 0 && s[4] != 2) {
            r.add(regel(o, "bijna"));
        }
        return false;
    }

    /** uitvinder: s0 = jumps made, s1 = the coil index of the last jump. */
    private static boolean uitvinder(ServerPlayer p, Open o, int k, List<Praat.Regel> r) {
        if (k < 0 || k > 2) {
            return false;
        }
        int[] nu = o.s[0] == 0 ? START_SPOEL : SPOELEN[o.s[0] - 1][o.s[1]];
        int[] doel = SPOELEN[o.s[0]][k];
        if (doel[2] == 1) {
            fout(p, o);
            o.s[0] = 0;
            r.add(regel(o, "vonkwezen"));
            return false;
        }
        if (doel[0] != nu[0] && doel[1] != nu[1]) {
            fout(p, o);
            o.s[0] = 0;
            r.add(regel(o, "dooft"));
            return false;
        }
        o.s[0]++;
        o.s[1] = k;
        goed(p, o, o.s[0]);
        if (o.s[0] >= SPOELEN.length) {
            return true;
        }
        r.add(regel(o, "sprong"));
        return false;
    }

    /** station: s0 = letter, s1..s3 = switches (0 links, 1 rechts). */
    private static boolean station(ServerPlayer p, Open o, int k, List<Praat.Regel> r) {
        if (k >= 0 && k < 3) {
            o.s[1 + k] = 1 - o.s[1 + k];
            StadScenes.geluid(p, SoundEvents.LEVER_CLICK, 1f, 1f);
            return false;
        }
        if (k != 3) {
            return false;
        }
        int adres = adres(o.s[1], o.s[2], o.s[3]);
        StadScenes.geluid(p, SoundEvents.BREEZE_WIND_CHARGE_BURST, 0.6f, 1.6f);
        if (adres == BRIEVEN[o.s[0]]) {
            o.s[0]++;
            goed(p, o, o.s[0]);
            if (o.s[0] >= BRIEVEN.length) {
                return true;
            }
            r.add(regel(o, "goed", Component.translatable(K + "station.adres." + ADRESSEN[adres])));
        } else {
            fout(p, o);
            r.add(regel(o, adres == 3 ? "grauw" : "fout", Component.translatable(K + "station.adres." + ADRESSEN[adres])));
        }
        return false;
    }

    /** Where the capsule ends with these switches. */
    static int adres(int w1, int w2, int w3) {
        return w1 == 0 ? (w2 == 0 ? 0 : 1) : (w3 == 0 ? 2 : 3);
    }

    /** platteland: s0 = masts done (0..3), s1 = switches on (0..3). */
    private static boolean platteland(ServerPlayer p, Open o, int k, List<Praat.Regel> r) {
        if (o.s[0] < 3) {
            if (k == MAST_DRAAD[o.s[0]]) {
                o.s[0]++;
                goed(p, o, o.s[0]);
                r.add(regel(o, o.s[0] < 3 ? "mast.goed" : "mast.klaar"));
            } else if (k >= 0 && k < DRADEN.length) {
                fout(p, o);
                r.add(regel(o, "mast.fout." + k));
            }
            return false;
        }
        int d = k - 10;
        if (d < 0 || d >= DRADEN.length) {
            return false;
        }
        if (d == AAN_VOLGORDE[o.s[1]]) {
            o.s[1]++;
            goed(p, o, 3 + o.s[1]);
            if (o.s[1] >= DRADEN.length) {
                return true;
            }
            r.add(regel(o, "aan.goed"));
        } else {
            o.s[1] = 0;
            fout(p, o);
            r.add(regel(o, "aan.fout"));
        }
        return false;
    }

    // ---- feedback ---------------------------------------------------------------------------------------------------------------

    private static Vec3 waar(ServerPlayer p, Open o) {
        return o.kast != null ? Vec3.atCenterOf(o.kast) : p.position().add(0, 1.5, 0);
    }

    private static void goed(ServerPlayer p, Open o, int stap) {
        StadScenes.geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.8f + 0.1f * stap);
        if (p.level() instanceof ServerLevel sl) {
            Vec3 v = waar(p, o);
            sl.sendParticles(p, new DustParticleOptions(0xFF5FC8, 1.2f), true, true, v.x, v.y + 0.6, v.z, 12, 0.4, 0.4, 0.4, 0);
        }
    }

    private static void fout(ServerPlayer p, Open o) {
        StadScenes.geluid(p, SoundEvents.NOTE_BLOCK_BASS.value(), 0.8f, 0.6f);
        if (p.level() instanceof ServerLevel sl) {
            Vec3 v = waar(p, o);
            sl.sendParticles(p, ParticleTypes.SMOKE, true, true, v.x, v.y + 0.6, v.z, 10, 0.3, 0.3, 0.3, 0.02);
        }
    }

    private static void opgelost(ServerPlayer p, Open o) {
        OPEN.remove(p.getUUID());
        Praat.scene(p, SLEUTEL, List.of(regel(o, "klaar")));
        StadScenes.geluid(p, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.4f);
        if (p.level() instanceof ServerLevel sl) {
            Vec3 v = waar(p, o);
            sl.sendParticles(p, ParticleTypes.FIREWORK, true, true, v.x, v.y + 1, v.z, 40, 0.6, 1, 0.6, 0.12);
            sl.sendParticles(p, new DustParticleOptions(0xFF5FC8, 2f), true, true, v.x, v.y + 2, v.z, 30, 1, 1.5, 1, 0);
        }
        RijkScenes.titel(p, Component.translatable(K + o.wijk + ".titel").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable(K + "opgelost"), 60, 0xFF5FC8);
        StadData.zetPuzzel(p, o.wijk);
        NpcApi.meld(p, "z7", "puzzel_" + o.wijk);
    }

    // ---- tests / dev ------------------------------------------------------------------------------------------------------------

    /** The right answers for the open puzzle from its start (a valid solution through the real input). */
    static int[] oplossing(String wijk) {
        return switch (wijk) {
            case "ambacht" -> new int[]{AMB_GOEDE_VORM, 10, 11, 12, 13};
            case "haven" -> new int[]{0, 3, 4, 3, 1, 0};
            case "uitvinder" -> new int[]{0, 2, 1, 0, 2};
            // letter 1 stadhuis (links, links): send; letter 2 bakkerij (W2 rechts): send; letter 3 academie (W1 rechts, W3 links)
            case "station" -> new int[]{3, 1, 3, 0, 3};
            case "platteland" -> new int[]{0, 1, 2, 10, 11, 12};
            default -> new int[0];
        };
    }

    /** (dev/tests) solves the open puzzle through the real input. True when it ended solved. */
    static boolean losOp(ServerPlayer p) {
        Open o = OPEN.get(p.getUUID());
        if (o == null) {
            return false;
        }
        for (int k : oplossing(o.wijk)) {
            if (!OPEN.containsKey(p.getUUID())) {
                break;
            }
            kies(p, k);
        }
        return !OPEN.containsKey(p.getUUID());
    }

    @Nullable
    static String open(ServerPlayer p) {
        Open o = OPEN.get(p.getUUID());
        return o == null ? null : o.wijk;
    }

    static void vergeet(ServerPlayer p) {
        OPEN.remove(p.getUUID());
    }
}
