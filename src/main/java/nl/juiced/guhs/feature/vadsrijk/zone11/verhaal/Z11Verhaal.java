package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * The story moments of zone 11: the calls into the other zone-11 slices (by string through {@link QuestMotor#ACTIES}, null-safe), our scenes
 * ({@code zone11_scene:<id>}: the text panel of zone 7; a camera for the four walls, the four waves, the throne room, op_drie and liedje_mo;
 * de_eerste_kom is a short walking memory: sepia, no HUD, the lines in chat, the text panel as its fallback), the state flags
 * ({@link Z11Stand#zet}, never Questlog.zetVlag, so the client sees it at once), the waves ({@code zone11_golf:<n>}: the ring flag FIRST, the
 * kleur slice draws the wave on the flip, then the scene), the titles. Scenes wait for each other and for an open conversation, per player.
 * The finale's scenes (vahoegje_groot, vleugels, bloeiwegen, the credits) are asked of the finale slice; while it is not in the tree (or does
 * not answer) our text version plays.
 */
public final class Z11Verhaal {
    public static final String SLEUTEL = "vr_zone11_verhaal", SCENE = "vr_zone11_scene";
    public static final String Z = "vadsrijk.zone11verhaal.";
    private static final int REGEL_TICKS = 80;
    /** A camera kind: the walking memory. */
    static final String HERINNERING = "herinnering";
    /** Where each wave starts (VERHAAL11 5.2): the pump of Stilleveen, the main tap of Zuid, the Omroeptoren, the barracks' doors. */
    static final List<String> GOLF_BRON = List.of("zone11_dorpspomp_stilleveen", "zone11_hoofdkraan", "zone11_omroeptoren", "zone11_kazernedeur");
    /** The colour of each ring's title card (VERHAAL11 5.1: star light blue, finger lilac, cheese gold, thumb orange). */
    static final int[] RING_KLEUR = {0, 0x9AD5FF, 0xC8A0FF, 0xFFD24A, 0xFF9A3A};
    /** Scenes the finale slice plays (ours is only the text fallback). */
    static final List<String> FINALE_SCENES = List.of("vahoegje_groot", "vleugels", "bloeiwegen", "na_de_aftiteling");

    /** The meld at the end ("" = none) and the camera ("" text panel, "poi:<id>", "poort:<n>", "golf:<n>", "troon", HERINNERING). */
    record Def(String meld, String camera) {
    }

    static final Map<String, Def> SCENES = new LinkedHashMap<>();

    static {
        SCENES.put("deelfeest", new Def("", ""));
        SCENES.put("op_drie", new Def("op_drie", "poi:zone11_hoofdkraan"));
        SCENES.put("besluit", new Def("besluit", ""));
        SCENES.put("liedje_mo", new Def("liedje", "poi:zone11_omroeptoren"));
        SCENES.put("de_eerste_kom", new Def("herinnering", HERINNERING));
        for (int n = 1; n <= 4; n++) {
            SCENES.put("ringpoort" + n, new Def("ring" + n, "poort:" + n));
            SCENES.put("grauw_weg_" + n, new Def("grauw_weg_" + n, "golf:" + n));
            SCENES.put("troonzaal11_" + n, new Def("", "troon"));
        }
        SCENES.put("piepvel_vrij", new Def("", ""));
        SCENES.put("vijf_vingers", new Def("", ""));
        SCENES.put("troondeur", new Def("", ""));
        SCENES.put("vahoegje_groot", new Def("vahoegje", ""));
        SCENES.put("vleugels", new Def("vleugels", ""));
        SCENES.put("bloeiwegen", new Def("bloeiwegen", ""));
        SCENES.put("na_de_aftiteling", new Def("", ""));
    }

    private record Loopt(String soort, long begin, boolean tekst) {
    }

    private static final Map<UUID, Loopt> LOOPT = new HashMap<>();
    private static final Map<UUID, Deque<String>> RIJ = new HashMap<>();
    /** Player -> finale scene asked of the finale slice -> game time asked. */
    private static final Map<UUID, Map<String, Long>> GEVRAAGD = new HashMap<>();

    private Z11Verhaal() {
    }

    // ---- the calls into the other zone-11 slices -------------------------------------------------------------------------------------

    /** Does another zone-11 slice's action exist ("zone11_spel", "zone11_finale", ...)? */
    public static boolean heeft(String actie) {
        return QuestMotor.ACTIES.containsKey(actie);
    }

    /** Runs "name:arg" through the quest actions (nothing when that slice is absent); "start:<quest>" too. */
    public static void doe(ServerPlayer p, String actie) {
        String naam = actie.contains(":") ? actie.substring(0, actie.indexOf(':')) : actie;
        if (heeft(naam) || naam.equals("start")) {
            QuestMotor.doeActie(p, actie, null);
        }
    }

    /** "zone11_doe:a:x+b:y": several actions in a row. */
    static void doeAlle(ServerPlayer p, String lijst) {
        for (String a : lijst.split("\\+")) {
            if (!a.isBlank()) {
                doe(p, a.trim());
            }
        }
    }

    static void registreerActies() {
        QuestMotor.ACTIES.put("zone11_doe", Z11Verhaal::doeAlle);
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_SCENE, Z11Verhaal::speelRij);
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_GOLF, (p, a) -> golf(p, Integer.parseInt(a.trim())));
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_REIS, Z11Reizen::reis);
        QuestMotor.ACTIES.put("zone11_titel", (p, a) -> titel(p, a));
        QuestMotor.ACTIES.put("zone11_vlag", (p, a) -> vlag(p, a, null));
        QuestMotor.ACTIES.put("zone11_schakelaar", (p, a) -> Z11Stand.zetSchakelaar(p, a, true));
        QuestMotor.ACTIES.put("zone11_brief", (p, a) -> Z11Vondsten.brief(p, a));
        QuestMotor.ACTIES.put("zone11_geheim", (p, a) -> Z11Vondsten.vindGeheim(p, a));
        QuestMotor.ACTIES.put("zone11_binnen", (p, a) -> vlag(p, Z11Ids.VLAG_BINNEN, "binnen"));
        QuestMotor.ACTIES.put("zone11_thuis", (p, a) -> thuis(p));
        QuestMotor.ACTIES.put("zone11_klaar", (p, a) -> klaar(p));
        Praat.luister(SCENE, (p, spreker, optie) -> {
            if (optie < 0) {
                klaar(p, true);   // (read to the end, or closed)
            }
        });
    }

    static void titel(ServerPlayer p, String id) {
        if (Z11Ids.TITELS.contains(id)) {
            Cosmetica.geefTitel(p, id);
        }
    }

    /** One of the state flags on (Z11Stand: the client sees it at once; another flag: Questlog), with its line the first time. */
    static void vlag(ServerPlayer p, String vlag, @Nullable String zin) {
        if (Questlog.vlag(p, vlag)) {
            return;
        }
        if (Z11Stand.VLAGGEN.contains(vlag)) {
            Z11Stand.zet(p, vlag, true);
        } else {
            Questlog.zetVlag(p, vlag, true);
        }
        if (zin != null) {
            zeg(p, zin, ChatFormatting.GOLD);
        }
    }

    // ---- the waves: the grey pulls away (VERHAAL11 5.2; Z11_CONTRACT 5: the flag at the START) ----------------------------------------

    /** {@code zone11_golf:<n>}: ring n freed for this player at once (kleur draws the wave on the flip), then the scene "het grauw trekt weg". */
    static void golf(ServerPlayer p, int n) {
        if (n < 1 || n > 4) {
            return;
        }
        boolean was = Z11Stand.vrij(p, n);
        if (!was) {
            Z11Stand.zet(p, Z11Ids.ringVrij(n), true);
        }
        if (!was || Z11Haken.wil(p, Z11Ids.MELD + ":grauw_weg_" + n)) {
            speel(p, "grauw_weg_" + n);
        }
    }

    /** hq18 taken: Vahoegje in the full Schaal, then the wing rule (asked of the finale slice; our text otherwise). */
    static void thuis(ServerPlayer p) {
        finaleScene(p, "vahoegje_groot");
    }

    /**
     * A scene of the finale slice: {@code zone11_finale:vahoegje} plays vahoegje_groot and vleugels (it melds vahoegje, vleugels; rit and bloeiwegen
     * follow there by themselves). Without that slice, or when its meld did not come within 3 minutes, our text version ({@link #finaleNet}).
     */
    static void finaleScene(ServerPlayer p, String id) {
        if (heeft(Z11Ids.ACTIE_FINALE) && !GEVRAAGD.computeIfAbsent(p.getUUID(), u -> new HashMap<>()).containsKey(id)) {
            GEVRAAGD.get(p.getUUID()).put(id, p.level().getGameTime());
            if (id.equals("vahoegje_groot")) {
                doe(p, Z11Ids.ACTIE_FINALE + ":vahoegje");
            }
            return;
        }
        if (!heeft(Z11Ids.ACTIE_FINALE)) {
            speel(p, id);
        }
    }

    /** (Z11Haken.langzaam) a finale scene that was asked more than 3 minutes ago and whose meld still waits: our text version now. */
    static void finaleNet(ServerPlayer p) {
        Map<String, Long> m = GEVRAAGD.get(p.getUUID());
        if (m == null) {
            return;
        }
        long nu = p.level().getGameTime();
        for (Map.Entry<String, Long> e : List.copyOf(m.entrySet())) {
            Def d = SCENES.get(e.getKey());
            if (nu - e.getValue() > 20 * 180 && d != null && !d.meld().isEmpty() && Z11Haken.wil(p, Z11Ids.MELD + ":" + d.meld()) && !staatInRij(p, e.getKey())) {
                speel(p, e.getKey());
            }
        }
    }

    /** hq18 handed in: the end of the story (flag, title, the Roze Maantje, a new pluiskoek, the credits). */
    static void klaar(ServerPlayer p) {
        if (Questlog.vlag(p, Z11Ids.VLAG_KLAAR)) {
            return;
        }
        Z11Stand.zet(p, Z11Ids.VLAG_KLAAR, true);
        GuhAdvancements.grant(p, "vr_zone11_klaar");
        titel(p, "vr_wie_wil_er_nog");
        doe(p, Z11Ids.ACTIE_HUISDIER + ":roze_maantje");
        Z11Pluiskoek.geef(p, true);
        RijkScenes.titel(p, Component.translatable(Z + "klaar.titel").withStyle(ChatFormatting.LIGHT_PURPLE), Component.translatable(Z + "klaar.onder"), 100, 0xFFA0D0);
        zeg(p, "klaar", ChatFormatting.LIGHT_PURPLE);
        if (heeft(Z11Ids.ACTIE_AFTITELING)) {
            doe(p, Z11Ids.ACTIE_AFTITELING);
        } else {
            speel(p, "na_de_aftiteling");
        }
    }

    // ---- scenes -----------------------------------------------------------------------------------------------------------------------

    /** Plays this scene now, or after the one that runs (and after the conversation that is open). */
    static void speel(ServerPlayer p, String id) {
        speel(p, id, false);
    }

    /** {@code zone11_scene:<a+b+...>}: these scenes one after the other (the raid's first clear may send "piepvel_vrij+vijf_vingers+troondeur"). */
    static void speelRij(ServerPlayer p, String rij) {
        List<String> l = List.of(rij.split("\\+"));
        if (l.contains("piepvel_vrij")) {
            Z11Haken.raidBoekhouding(p);
        }
        for (String id : l) {
            if (!id.isBlank()) {
                speel(p, id.trim());
            }
        }
    }

    /** (dev) The text-panel fallback of any scene. */
    static void speelTekst(ServerPlayer p, String id) {
        speel(p, id, true);
    }

    private static void speel(ServerPlayer p, String id, boolean tekst) {
        if (!SCENES.containsKey(id)) {
            return;
        }
        if (bezig(p) || Praat.bezig(p)) {
            if (!staatInRij(p, id)) {
                RIJ.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()).add(tekst ? "!" + id : id);
            }
            return;
        }
        begin(p, id, tekst);
    }

    static boolean staatInRij(ServerPlayer p, String id) {
        Loopt l = LOOPT.get(p.getUUID());
        Deque<String> r = RIJ.get(p.getUUID());
        return l != null && l.soort().equals(id) || r != null && (r.contains(id) || r.contains("!" + id));
    }

    /** The key of line i. */
    static String regelKey(String id, int i) {
        return Z + "scene." + id + "." + i;
    }

    /** How many lines a scene has (its lang keys). */
    static int regels(String id) {
        int n = 0;
        while (Language.getInstance().has(regelKey(id, n))) {
            n++;
        }
        return Math.max(1, n);
    }

    private static void begin(ServerPlayer p, String id, boolean tekst) {
        Def d = SCENES.get(id);
        LOOPT.put(p.getUUID(), new Loopt(id, p.level().getGameTime(), tekst));
        int regels = regels(id);
        if (tekst || d.camera().isEmpty()) {
            List<Praat.Regel> l = new ArrayList<>();
            for (int i = 0; i < regels; i++) {
                l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", regelKey(id, i)));
            }
            extra(p, id, l);
            Praat.scene(p, SCENE, l);
            return;
        }
        if (d.camera().equals(HERINNERING)) {   // walking memory: sepia, no HUD, slow; the lines come in chat
            RijkScenes.titel(p, Component.translatable(Z + "scene." + id + ".titel").withStyle(ChatFormatting.GOLD),
                    Component.translatable(Z + "scene." + id + ".onder"), 70, 0xC8A070);
            int duur = regels * REGEL_TICKS + 40;
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duur, 1, false, false, false));
            try {
                if (p.connection != null) {
                    KernPayloads.stuur(p, new HerinneringPayload(duur));
                }
            } catch (RuntimeException ex) {
                // (a test player without a connection)
            }
            return;
        }
        int duur = regels * REGEL_TICKS + 40;
        RijkScene.Builder s = RijkScene.maak("npc:zone11_" + id, duur);
        camera(p, d.camera(), duur, s);
        int kleur = id.startsWith("ringpoort") ? RING_KLEUR[id.charAt(9) - '0'] : id.startsWith("grauw_weg") ? 0xFFB0D8 : 0xFFB070;
        RijkScenes.speel(p, s.titel(Z + "scene." + id + ".titel", Z + "scene." + id + ".onder", 15, 90, kleur).bouw());
    }

    /** The camera path of a scene (never further than ~120 blocks from the player: farther away the land is not loaded). */
    private static void camera(ServerPlayer p, String soort, int duur, RijkScene.Builder s) {
        Vec3 ik = p.getEyePosition();
        if (soort.startsWith("poi:")) {
            BlockPos b = Z11VerhaalPlekken.poiOf(soort.substring(4), p.blockPosition());
            Vec3[] k = Z11VerhaalPlekken.camera(b.distSqr(p.blockPosition()) < 110 * 110 ? b : p.blockPosition());
            s.camera(0, k[0], k[1]).camera(duur, k[2], k[3]);
        } else if (soort.startsWith("poort:")) {
            int n = soort.charAt(6) - '0';
            BlockPos poort = Z11VerhaalPlekken.poiOf(Z11Ids.POORTEN.get(n - 1), p.blockPosition());
            BlockPos buiten = Z11VerhaalPlekken.poiOf("zone11_vatting_" + n, p.blockPosition());
            if (poort.distSqr(p.blockPosition()) > 110 * 110) {
                poort = p.blockPosition();
                buiten = poort.offset(-8, 0, 8);
            }
            Vec3 v = Vec3.atCenterOf(buiten).subtract(Vec3.atCenterOf(poort)).multiply(1, 0, 1);
            v = v.lengthSqr() < 1 ? new Vec3(-1, 0, 1).normalize() : v.normalize();
            Vec3 boven = Vec3.atCenterOf(poort).add(0, 16, 0);
            s.camera(0, Vec3.atCenterOf(poort).add(v.scale(18)).add(0, 6, 0), boven).camera(duur / 3, Vec3.atCenterOf(poort).add(v.scale(10)).add(0, 12, 0), boven)
                    .camera(duur, Vec3.atCenterOf(poort).add(v.scale(26)).add(0, 20, 0), Vec3.atCenterOf(poort).add(v.scale(-30)).add(0, 4, 0));
        } else if (soort.startsWith("golf:")) {
            int n = soort.charAt(5) - '0';
            BlockPos bron = Z11VerhaalPlekken.poiOf(GOLF_BRON.get(n - 1), p.blockPosition());
            if (bron.distSqr(p.blockPosition()) > 110 * 110) {
                bron = p.blockPosition();
            }
            BlockPos muur = Z11WereldPlekken.plek(Z11Ids.MUREN.get(n - 1));
            Vec3 b = Vec3.atCenterOf(bron);
            Vec3 naar = muur == null ? new Vec3(1, 0, -1).normalize() : Vec3.atCenterOf(muur).subtract(b).multiply(1, 0, 1);
            double ver = Math.min(120, Math.max(30, naar.length()));
            Vec3 r = naar.lengthSqr() < 1 ? new Vec3(1, 0, -1).normalize() : naar.normalize();
            Vec3 eind = b.add(r.scale(ver));
            s.camera(0, b.add(r.scale(-10)).add(0, 8, 0), b)
                    .camera(duur / 5, b.add(r.scale(-14)).add(0, 14, 0), b.add(r.scale(20)))
                    .camera(duur * 3 / 5, b.add(r.scale(ver * 0.6)).add(0, 22, 0), eind)
                    .camera(duur, eind.add(r.scale(-24)).add(0, 26, 0), eind.add(0, 20, 0));
        } else {   // "troon": from here the camera turns to the far grey Burcht, where the Oog hangs
            Vec3 m = new Vec3(Z11Ids.MIDDEN_X, 230, Z11Ids.MIDDEN_Z);
            Vec3 r = m.subtract(ik).multiply(1, 0, 1);
            r = r.lengthSqr() < 1 ? new Vec3(1, 0, 0) : r.normalize();
            s.camera(0, ik.add(0, 3, 0), ik.add(r.scale(60)).add(0, 20, 0)).camera(duur, ik.add(0, 10, 0), ik.add(r.scale(400)).add(0, 160, 0));
        }
    }

    /** The lines that depend on what this player did (all 28 Kinderbriefjes in na_de_aftiteling). */
    private static void extra(ServerPlayer p, String id, List<Praat.Regel> l) {
        if (id.equals("na_de_aftiteling") && (Z11Stand.briefjes(p) >= Z11Ids.BRIEFJES || Questlog.klaar(p, "zone11_na_1_briefjes"))) {
            l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "scene.na_de_aftiteling.briefjes"));
        }
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || LOOPT.isEmpty() && RIJ.isEmpty()) {
            return;
        }
        long nu = sl.getGameTime();
        List<ServerPlayer> af = new ArrayList<>();
        Iterator<Map.Entry<UUID, Loopt>> it = LOOPT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Loopt> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Loopt l = e.getValue();
            if (p == null || p.level() != sl) {
                it.remove();   // (logged out or left: the spot asks again, the nets in Z11Haken.langzaam do the rest)
                continue;
            }
            Def d = SCENES.get(l.soort());
            int t = (int) (nu - l.begin());
            int regels = regels(l.soort());
            if (l.tekst() || d.camera().isEmpty()) {
                if (t >= 20 && !SCENE.equals(Praat.lopend(p)) || t > 20 * 200) {
                    af.add(p);   // (another screen took its place, or it was never answered)
                }
                continue;
            }
            if (t >= 20 && (t - 20) % REGEL_TICKS == 0 && (t - 20) / REGEL_TICKS < regels) {
                p.sendSystemMessage(Component.translatable(regelKey(l.soort(), (t - 20) / REGEL_TICKS)).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }
            if (t >= regels * REGEL_TICKS + 40) {
                af.add(p);
            }
        }
        af.forEach(p -> klaar(p, false));
        for (UUID u : List.copyOf(RIJ.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null || p.level() != sl) {
                RIJ.remove(u);
            } else if (!bezig(p) && !Praat.bezig(p) && !RijkScenes.bezig(p)) {
                volgende(p);
            }
        }
    }

    private static boolean volgende(ServerPlayer p) {
        Deque<String> r = RIJ.get(p.getUUID());
        String id = r == null ? null : r.poll();
        if (r == null || r.isEmpty()) {
            RIJ.remove(p.getUUID());
        }
        if (id == null) {
            return false;
        }
        boolean tekst = id.startsWith("!");
        begin(p, tekst ? id.substring(1) : id, tekst);
        return true;
    }

    /** The running scene of this player ends (read, or its camera is done). */
    static void klaar(ServerPlayer p, boolean gelezen) {
        Loopt l = LOOPT.remove(p.getUUID());
        if (l != null) {
            einde(p, l.soort());
        }
    }

    private static void einde(ServerPlayer p, String id) {
        Def d = SCENES.get(id);
        if (id.startsWith("ringpoort")) {   // the gate flag at the END of the wall's scene (Z11_CONTRACT 5)
            int n = id.charAt(9) - '0';
            Z11Stand.zet(p, Z11Ids.poortVlag(n), true);
            zeg(p, "ring.gekregen", ChatFormatting.GOLD);
        }
        if (!d.meld().isEmpty()) {
            NpcApi.meld(p, Z11Ids.MELD, d.meld());
        }
        switch (id) {
            case "grauw_weg_1", "grauw_weg_2", "grauw_weg_3", "grauw_weg_4" -> {
                GuhAdvancements.grant(p, "vr_zone11_bevrijd_" + id.charAt(10));
                zeg(p, "golf", ChatFormatting.LIGHT_PURPLE);
            }
            case "vahoegje_groot" -> speel(p, "vleugels");   // (our text version: the next one too)
            case "bloeiwegen" -> {
                BlockPos b = nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.plek("zone10_onderdak");
                zet(p, b, 180f);
            }
            default -> {
            }
        }
    }

    // ---- the walking memory (client: sepia, no HUD) ------------------------------------------------------------------------------------

    /** Server -> client: the memory on the last tread runs for so many ticks (Z11VerhaalClient draws sepia). */
    public record HerinneringPayload(int ticks) implements CustomPacketPayload {
        public static final Type<HerinneringPayload> TYPE = new Type<>(Guhs.id("vr_zone11_herinnering"));
        public static final StreamCodec<ByteBuf, HerinneringPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, HerinneringPayload::ticks,
                HerinneringPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: a button on the Gids pages of the end (BESLOTEN S9: the finale again, without loot; a scene again). */
    public record HerinneringKnop(String wat) implements CustomPacketPayload {
        public static final Type<HerinneringKnop> TYPE = new Type<>(Guhs.id("vr_zone11_herinnering_knop"));
        public static final StreamCodec<ByteBuf, HerinneringKnop> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, HerinneringKnop::wat,
                HerinneringKnop::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The scenes the Gids may show again (the finale slice plays them; without it our text). */
    static final List<String> HERINNERINGEN = List.of("vahoegje_groot", "vleugels", "bloeiwegen", "aftiteling", "na_de_aftiteling");

    /** A Gids button: only after your own finale. */
    static void knop(ServerPlayer p, String wat) {
        if (!Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
            return;
        }
        if (wat.equals("opnieuw")) {
            doe(p, Z11Ids.ACTIE_FINALE + ":opnieuw");
        } else if (wat.startsWith("scene:") && HERINNERINGEN.contains(wat.substring(6))) {
            if (heeft(Z11Ids.ACTIE_FINALE)) {
                doe(p, Z11Ids.ACTIE_FINALE + ":" + wat);
            } else if (SCENES.containsKey(wat.substring(6))) {
                speelTekst(p, wat.substring(6));
            }
        }
    }

    /** Client side: until when (System.currentTimeMillis) the memory is shown; read by the client overlay. No client classes in here. */
    public static volatile long herinneringTot;

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    static void zeg(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendSystemMessage(Component.translatable(Z + key, args).withStyle(kleur, ChatFormatting.ITALIC));
    }

    /** A full key (from the data) in chat. */
    static void zegKey(ServerPlayer p, String key, ChatFormatting kleur) {
        p.sendSystemMessage(Component.translatable(key).withStyle(kleur, ChatFormatting.ITALIC));
    }

    static void hint(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendOverlayMessage(Component.translatable(Z + key, args).withStyle(kleur));
    }

    /** One line of an NPC in chat ("Name: ..."). */
    static void zegt(ServerPlayer p, String npc, String key, Object... args) {
        NpcDef d = Npcs.van(npc);
        p.sendSystemMessage(Component.translatable(Z + "zegt", Component.translatable(d == null ? "vadsrijk.npc.verteller" : d.naamKey()).withStyle(ChatFormatting.GOLD),
                Component.translatable(Z + key, args)));
    }

    static void zet(ServerPlayer p, @Nullable BlockPos b, float yaw) {
        if (b == null || !(p.level() instanceof ServerLevel sl && Vadsrijk.in(sl))) {
            return;   // (only inside the Vadsrijk; tests stay put)
        }
        double y = Npcs.vloer(sl, b);
        p.teleport(new TeleportTransition(sl, new Vec3(b.getX() + 0.5, y, b.getZ() + 0.5), Vec3.ZERO, yaw, 0f, TeleportTransition.DO_NOTHING));
        p.resetFallDistance();
    }

    static void geluid(ServerPlayer p, SoundEvent s, float volume, float toon) {
        if (p.connection == null) {
            return;
        }
        Holder<SoundEvent> h = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s);
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.AMBIENT, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }

    /** Does a scene of ours run for this player? */
    static boolean bezig(ServerPlayer p) {
        return LOOPT.containsKey(p.getUUID());
    }

    /** (tests/dev/logging out) */
    static void vergeet(ServerPlayer p) {
        LOOPT.remove(p.getUUID());
        RIJ.remove(p.getUUID());
        GEVRAAGD.remove(p.getUUID());
    }

    /** (tests, the quest robot) Run the running scene and everything that waits to their ends at once. */
    static void spoel(ServerPlayer p) {
        for (int i = 0; i < 24; i++) {
            if (bezig(p)) {
                if (SCENE.equals(Praat.lopend(p))) {
                    Praat.vergeet(p);
                }
                klaar(p, false);
            } else if (!volgende(p)) {
                return;
            }
        }
    }
}
