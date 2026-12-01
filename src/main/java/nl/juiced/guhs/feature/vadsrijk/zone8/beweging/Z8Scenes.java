package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.SceneLaden;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.verhaal.Cutscene;
import nl.juiced.guhs.feature.verhaal.Cutscenes;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.feature.verhaal.VerhaalPayloads;

/**
 * Z8-BEWEGING: the scenes of zone 8, quest action {@code z8_scene:<id>} (several in a row: {@code z8_scene:medaille+brief+knabbel}).
 * Eight are told on the talking screen with a title card (the player reads at their own pace); three are films ({@link Z8Films}).
 * Every scene ends exactly once and then sends its meld ({@link Def#meld}):
 * <ul>
 *   <li>a film that can not play (another dimension, already watching something, broken off by a dimension change) is told as text;</li>
 *   <li>logging out in the middle: at the next login the scene is told as text, then it ends;</li>
 *   <li>a screen that was closed early counts as read.</li>
 * </ul>
 */
public final class Z8Scenes {
    static final String SLEUTEL = "vr_z8beweging_scene";
    /** The story's texts (Z8_IDS 9): {@code vadsrijk.z8verhaal.scene.<id>.titel | onder | 0..n}; the generator is ours. */
    public static final String S = "vadsrijk.z8verhaal.scene.";

    /** @param regels how many pages; @param film the Cutscene id or null; @param plek the film's anchor (null: above the viewer); @param meld z8:<...> or null */
    public record Def(String id, int regels, @Nullable String film, @Nullable BlockPos plek, @Nullable String meld, int kleur) {
    }

    public static final Map<String, Def> DEFS = new LinkedHashMap<>();

    private static void def(String id, int regels, @Nullable String film, @Nullable BlockPos plek, @Nullable String meld, int kleur) {
        DEFS.put(id, new Def(id, regels, film, plek, meld, kleur));
    }

    static {
        def("poort", 4, null, null, null, 0xF0C060);
        def("vier_tenten", 6, null, null, "vier_tenten", 0xF0C060);
        def("burcht_schuift", 4, Z8Films.SCHUIFT, Z8Films.DAS, "burcht_schuift", 0xE8E8E8);
        def("finale", 15, Z8Films.FINALE, Z8Films.LIJST, "finale", 0xF0C060);
        def("tafel", 6, null, null, "tafel", 0xF0C060);
        def("broodmes", 4, null, null, null, 0xD8A860);
        def("mol_boven", 4, null, null, "mol_boven", 0xC890E0);
        def("medaille", 7, null, null, null, 0xF0C060);
        def("brief", 5, null, null, null, 0xE0D0B0);
        def("knabbel", 6, null, null, null, 0xF0C060);
        def("troonzaal8", 6, Z8Films.TROON, null, null, 0x8A8A9A);
    }

    /** The page of {@code knabbel} that differs for who found the moles. */
    static final int MOL_REGEL = 4;

    private static final class Loopt {
        final Def d;
        final List<String> rest;
        final long begin;
        boolean film;

        Loopt(Def d, List<String> rest, long begin) {
            this.d = d;
            this.rest = rest;
            this.begin = begin;
        }
    }

    private static final Map<UUID, Loopt> LOOPT = new ConcurrentHashMap<>();
    /** After a login: tell the scene that was cut off, from this server tick on. */
    private static final Map<UUID, Integer> NA_LOGIN = new ConcurrentHashMap<>();

    private Z8Scenes() {
    }

    static void init() {
        Praat.luister(SLEUTEL, (p, e, optie) -> {
            Loopt l = LOOPT.get(p.getUUID());
            if (optie < 0 && l != null && !l.film) {
                einde(p, l);
            }
        });
    }

    /** {@code z8_scene:<id>[+<id>...]}. */
    public static void speel(ServerPlayer p, String arg) {
        List<String> ids = ids(arg);
        if (ids.isEmpty()) {
            return;
        }
        Loopt l = LOOPT.get(p.getUUID());
        if (l != null) {   // one at a time: the rest waits (a scene that is already on is not queued twice)
            for (String s : ids) {
                if (!s.equals(l.d.id()) && !l.rest.contains(s)) {
                    l.rest.add(s);
                }
            }
            bewaar(p, l);
            return;
        }
        begin(p, ids, true);
    }

    private static List<String> ids(String arg) {
        List<String> ids = new ArrayList<>();
        for (String s : arg.split("\\+")) {
            if (DEFS.containsKey(s.trim())) {
                ids.add(s.trim());
            }
        }
        return ids;
    }

    private static void bewaar(ServerPlayer p, Loopt l) {
        BewegingData.zet(p, "scene", l.rest.isEmpty() ? l.d.id() : l.d.id() + "+" + String.join("+", l.rest));
    }

    private static void begin(ServerPlayer p, List<String> ids, boolean film) {
        Def d = DEFS.get(ids.get(0));
        Loopt l = new Loopt(d, new ArrayList<>(ids.subList(1, ids.size())), p.level().getServer().getTickCount());
        LOOPT.put(p.getUUID(), l);
        bewaar(p, l);
        if (!(film && d.film() != null && film(p, l))) {
            tekst(p, l);
        }
    }

    /** The film; false: it can not play here and now. */
    private static boolean film(ServerPlayer p, Loopt l) {
        Cutscene c = Cutscene.van(l.d.film());
        if (c == null || Cutscenes.bezig(p) || !testFilm && !(Vadsrijk.in(p) && kanKijken(p))) {
            return false;
        }
        BlockPos anker = l.d.plek() == null ? BlockPos.containing(p.getX(), Math.min(p.level().getMaxY() - 24, p.getY() + 150), p.getZ())
                : l.d.plek();
        l.film = true;
        if (!Cutscenes.speel(p, c, anker, Rotation.NONE, x -> einde(x, l))) {
            l.film = false;
            return false;
        }
        RijkScene.Builder b = RijkScene.maak("z8film:" + l.d.id(), c.duur());   // (never sent: only tells SceneLaden where the camera goes)
        List<Vec3> pad = Z8Films.pad(c, anker);
        for (int i = 0; i < pad.size(); i++) {
            b.camera(c.camera().get(i).t(), pad.get(i), pad.get(i));
        }
        SceneLaden.film(p, b.bouw());
        return true;
    }

    /** Gametests: play films in the test level, for a player without a client. */
    static boolean testFilm;

    /** Does this player have a client that shows films? (the quest robot and other stand-ins get the text) */
    private static boolean kanKijken(ServerPlayer p) {
        return p.connection != null && p.connection.hasChannel(VerhaalPayloads.Speel.TYPE);
    }

    /** As text: the title card, then the pages. */
    private static void tekst(ServerPlayer p, Loopt l) {
        l.film = false;
        Def d = l.d;
        RijkScenes.titel(p, Component.translatable(S + d.id() + ".titel").withStyle(ChatFormatting.GOLD), Component.translatable(S + d.id() + ".onder"), 80, d.kleur());
        List<Praat.Regel> r = new ArrayList<>();
        for (int i = 0; i < d.regels(); i++) {
            r.add(new Praat.Regel(null, S + d.id() + ".titel", regelKey(p, d, i)));
        }
        Praat.scene(p, SLEUTEL, r);
    }

    static String regelKey(ServerPlayer p, Def d, int i) {
        boolean mol = d.id().equals("knabbel") && i == MOL_REGEL && mol(p);
        return S + d.id() + "." + i + (mol ? ".mol" : "");
    }

    static boolean mol(ServerPlayer p) {
        return Questlog.vlag(p, Z8Ids.VLAG_MOL_BOVEN) || Questlog.klaar(p, "z8_mol3_boven");
    }

    /** The end of a scene, exactly once; then its meld, then the next one. */
    private static void einde(ServerPlayer p, Loopt l) {
        if (!LOOPT.remove(p.getUUID(), l)) {
            return;
        }
        if (l.film) {
            SceneLaden.filmKlaar(p);
        }
        BewegingData.zet(p, "scene", String.join("+", l.rest));
        if (l.d.meld() != null) {
            NpcApi.meld(p, Z8Ids.MELD, l.d.meld());
        }
        if (!l.rest.isEmpty()) {
            if (LOOPT.containsKey(p.getUUID())) {
                speel(p, String.join("+", l.rest));
            } else {
                begin(p, l.rest, true);
            }
        }
    }

    static boolean bezig(ServerPlayer p) {
        return LOOPT.containsKey(p.getUUID());
    }

    @Nullable
    static String bezigMet(ServerPlayer p) {
        Loopt l = LOOPT.get(p.getUUID());
        return l == null ? null : l.d.id();
    }

    static boolean isFilm(ServerPlayer p) {
        Loopt l = LOOPT.get(p.getUUID());
        return l != null && l.film;
    }

    /** Once a second: scenes whose screen or film went away without an end. */
    static void tik(MinecraftServer server) {
        int nu = server.getTickCount();
        for (Map.Entry<UUID, Loopt> e : List.copyOf(LOOPT.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Loopt l = e.getValue();
            if (p == null) {
                LOOPT.remove(e.getKey(), l);
            } else if (l.film) {
                if (!Cutscenes.bezig(p) && nu - l.begin > 20 && p.isAlive()) {   // (broken off: another dimension, fainted)
                    SceneLaden.filmKlaar(p);
                    tekst(p, l);
                }
            } else if (nu - l.begin > 60 && !SLEUTEL.equals(Praat.lopend(p)) || nu - l.begin > 20 * 600) {
                einde(p, l);
            }
        }
        for (Map.Entry<UUID, Integer> e : List.copyOf(NA_LOGIN.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) {
                NA_LOGIN.remove(e.getKey());
            } else if (nu >= e.getValue() && !Praat.bezig(p) && !Cutscenes.bezig(p) && p.isAlive()) {
                NA_LOGIN.remove(e.getKey());
                hervat(p);
            }
        }
    }

    /** Tell the scene that was cut off (and then the ones that waited behind it). */
    static void hervat(ServerPlayer p) {
        String s = BewegingData.tekst(p, "scene");
        if (s.isEmpty() || bezig(p)) {
            return;
        }
        List<String> ids = ids(s);
        if (ids.isEmpty()) {
            BewegingData.zet(p, "scene", "");
        } else {
            begin(p, ids, false);
        }
    }

    static void ingelogd(ServerPlayer p) {
        if (!BewegingData.tekst(p, "scene").isEmpty()) {
            NA_LOGIN.put(p.getUUID(), p.level().getServer().getTickCount() + 100);
        }
    }

    static void uitgelogd(ServerPlayer p) {
        LOOPT.remove(p.getUUID());   // (BewegingData "scene" stays: ingelogd)
        NA_LOGIN.remove(p.getUUID());
    }

    /** (tests, quest robot) everything that runs ends now. */
    static void spoel(ServerPlayer p) {
        for (int i = 0; i < 12; i++) {
            Loopt l = LOOPT.get(p.getUUID());
            if (l == null) {
                return;
            }
            einde(p, l);
        }
    }
}
