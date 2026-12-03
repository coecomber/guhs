package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * The story moments of zone 10: the calls into the other zone-10 slices (by string through {@link QuestMotor#ACTIES}, null-safe), the
 * twelve scenes ({@code zone10_scene:<id>}: the text panel of zone 7; a camera for hartslag, poort_open, troonzaal10; keukenkatje is a
 * short walking memory: sepia, no HUD, the lines in chat, the text panel as its fallback), the state flags ({@link Z10Stand#zet}, never
 * Questlog.zetVlag, so the client sees it at once), the letters "Uit Nooitgenoeg", the titles. Scenes wait for each other and for an open
 * conversation, one after the other, per player.
 */
public final class Z10Verhaal {
    public static final String SLEUTEL = "vr_zone10_verhaal", SCENE = "vr_zone10_scene";
    public static final String Z = "vadsrijk.zone10verhaal.";
    private static final int REGEL_TICKS = 80;
    /** A camera scene's poi, or this for the walking memory. */
    static final String HERINNERING = "herinnering";

    /** Number of text lines, the meld at the end ("" = none), the poi a camera looks at ("" = only the text panel, HERINNERING = walking). */
    record Def(int regels, String meld, String camera) {
    }

    static final Map<String, Def> SCENES = new HashMap<>();

    static {
        SCENES.put("poortmond", new Def(4, "", ""));
        SCENES.put("staking", new Def(4, "staking", ""));
        SCENES.put("koningslaan", new Def(5, "", ""));
        SCENES.put("keukenkatje", new Def(6, "krijtje", HERINNERING));
        SCENES.put("hartslag", new Def(8, "hartslag", "zone10_hartplatform"));
        SCENES.put("meterzaal", new Def(6, "", ""));
        SCENES.put("poort_open", new Def(3, "", "zone10_poort"));
        SCENES.put("afscheid", new Def(5, "afscheid", ""));
        SCENES.put("ring", new Def(5, "", ""));
        SCENES.put("brief_zit", new Def(5, "", ""));
        SCENES.put("eerste_ding", new Def(5, "", ""));
        SCENES.put("troonzaal10", new Def(5, "", "zone10_poorttoren"));
    }

    private record Loopt(String soort, long begin, boolean tekst) {
    }

    private static final Map<UUID, Loopt> LOOPT = new HashMap<>();
    private static final Map<UUID, Deque<String>> RIJ = new HashMap<>();

    private Z10Verhaal() {
    }

    // ---- the calls into the other zone-10 slices -------------------------------------------------------------------------------------

    /** Does another zone-10 slice's action exist ("zone10_spel", "zone10_rijdier", ...)? */
    public static boolean heeft(String actie) {
        return QuestMotor.ACTIES.containsKey(actie);
    }

    /** Runs "name:arg" through the quest actions (nothing when that slice is absent). */
    public static void doe(ServerPlayer p, String actie) {
        String naam = actie.contains(":") ? actie.substring(0, actie.indexOf(':')) : actie;
        if (heeft(naam)) {
            QuestMotor.doeActie(p, actie, null);
        }
    }

    /** "zone10_doe:a:x+b:y": several actions in a row. */
    static void doeAlle(ServerPlayer p, String lijst) {
        for (String a : lijst.split("\\+")) {
            if (!a.isBlank()) {
                doe(p, a.trim());
            }
        }
    }

    static void registreerActies() {
        QuestMotor.ACTIES.put("zone10_doe", Z10Verhaal::doeAlle);
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_SCENE, Z10Verhaal::speelRij);
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_REIS, Z10Reizen::reis);
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_BOOT, Z10Boot::start);
        QuestMotor.ACTIES.put("zone10_titel", (p, a) -> titel(p, a));
        QuestMotor.ACTIES.put("zone10_smokkelroute", (p, a) -> vlag(p, Z10Ids.VLAG_SMOKKELROUTE, "smokkelroute"));
        QuestMotor.ACTIES.put("zone10_koningsvuur", (p, a) -> vlag(p, Z10Ids.VLAG_KONINGSVUUR, "koningsvuur"));
        QuestMotor.ACTIES.put("zone10_klaar", (p, a) -> klaar(p));
        Praat.luister(SCENE, (p, spreker, optie) -> {
            if (optie < 0) {
                klaar(p, true);   // (read to the end, or closed)
            }
        });
    }

    static void titel(ServerPlayer p, String id) {
        if (Z10Ids.TITELS.contains(id)) {
            Cosmetica.geefTitel(p, id);
        }
    }

    /** One of the state flags on (Z10Stand: the client sees it at once), with its line the first time. */
    static void vlag(ServerPlayer p, String vlag, @Nullable String zin) {
        if (Questlog.vlag(p, vlag)) {
            return;
        }
        Z10Stand.zet(p, vlag, true);
        if (zin != null) {
            zeg(p, zin, ChatFormatting.GOLD);
        }
    }

    /** hq08 handed in: the end of the story (flag, title card, the throne room). */
    static void klaar(ServerPlayer p) {
        if (Questlog.vlag(p, Z10Ids.VLAG_KLAAR)) {
            return;
        }
        Z10Stand.zet(p, Z10Ids.VLAG_KLAAR, true);
        GuhAdvancements.grant(p, "vr_zone10_klaar");
        RijkScenes.titel(p, Component.translatable(Z + "klaar.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z + "klaar.onder"), 100, 0xFFB070);
        zeg(p, "klaar", ChatFormatting.GOLD);
        speel(p, "troonzaal10");
    }

    // ---- the letters "Uit Nooitgenoeg" ------------------------------------------------------------------------------------------------

    /** May this letter be found now? (VERHAAL10 10) */
    static boolean briefOpen(ServerPlayer p, String id) {
        return switch (id) {
            case "meetlat" -> !Questlog.vlag(p, Z10Ids.VLAG_HART);   // (in Emmentaler's clipboard, before hq06)
            case "vingerhoed" -> Questlog.klaar(p, Z10Ids.HOOFD.get(1));
            case "kladje" -> Questlog.actief(p, Z10Ids.HOOFD.get(6)) || Questlog.klaar(p, Z10Ids.HOOFD.get(6));
            case "krabbel", "brie_liegt" -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM);
            default -> false;
        };
    }

    static boolean heeftBrief(ServerPlayer p, String id) {
        return Questlog.map(p, Z10Haken.BRIEVEN).getBooleanOr(id, false);
    }

    static void brief(ServerPlayer p, String id) {
        if (!briefOpen(p, id) || heeftBrief(p, id)) {
            return;
        }
        Questlog.map(p, Z10Haken.BRIEVEN).putBoolean(id, true);
        GuhAdvancements.grant(p, "vr_zone10_brief_" + id);
        Questlog.geef(p, new ItemStack(Z10VerhaalRegistry.item("grauwe_brief")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
        List<Praat.Regel> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            l.add(new Praat.Regel(null, i == 0 ? "vadsrijk.npc.verteller" : Z + "brief.naam", Z + "brief." + id + "." + i));
        }
        Praat.scene(p, SLEUTEL, l);
        NpcApi.meld(p, Z10Ids.MELD, "brief");
    }

    // ---- scenes -----------------------------------------------------------------------------------------------------------------------

    /** Plays this scene now, or after the one that runs (and after the conversation that is open). */
    static void speel(ServerPlayer p, String id) {
        speel(p, id, false);
    }

    /**
     * {@code zone10_scene:<a+b+...>}: these scenes one after the other. The raid's first clear sends "ring+brief_zit+eerste_ding" (also again
     * after a logout): then the clear's bookkeeping is ours (title, advancement) and the net of Z10Haken does not play them a second time.
     */
    static void speelRij(ServerPlayer p, String rij) {
        List<String> l = List.of(rij.split("\\+"));
        if (l.contains("ring")) {
            Z10Haken.eenmalig(p, "raid_scenes");
            GuhAdvancements.grant(p, "vr_zone10_duim_om");
            titel(p, "vr_duimbreed");
        }
        for (String id : l) {
            if (id.trim().equals("hartslag") && Questlog.vlag(p, Z10Ids.VLAG_HART) && !Z10Haken.wachtOp(p, Z10Ids.MELD + ":hartslag")) {
                continue;   // (a fight done again: the whole mountain came already)
            }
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

    private static void begin(ServerPlayer p, String id, boolean tekst) {
        Def d = SCENES.get(id);
        LOOPT.put(p.getUUID(), new Loopt(id, p.level().getGameTime(), tekst));
        if (tekst || d.camera().isEmpty()) {
            List<Praat.Regel> l = new ArrayList<>();
            for (int i = 0; i < d.regels(); i++) {
                l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", regelKey(id, i)));
                if (i == 3 && id.equals("hartslag") && Z10Stand.steentjes(p) > 0) {
                    l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "scene.hartslag.steentjes"));
                }
            }
            extra(p, id, l);
            Praat.scene(p, SCENE, l);
            return;
        }
        if (d.camera().equals(HERINNERING)) {   // walking memory: sepia, no HUD, slow; the lines come in chat
            RijkScenes.titel(p, Component.translatable(Z + "scene." + id + ".titel").withStyle(ChatFormatting.GOLD),
                    Component.translatable(Z + "scene." + id + ".onder"), 70, 0xC8A070);
            int duur = d.regels() * REGEL_TICKS + 40;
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
        BlockPos b = Z10VerhaalPlekken.poiOf(d.camera(), p.blockPosition());
        boolean dichtbij = b.distSqr(p.blockPosition()) < 110 * 110;   // (else the picture would be unloaded land: look round here)
        Vec3[] k = Z10VerhaalPlekken.camera(dichtbij ? b : p.blockPosition());
        if (id.equals("troonzaal10") && dichtbij) {   // (from the gate tower: the camera turns to the far grey east, where the Oog hangs)
            Vec3 v = Vec3.atCenterOf(b);
            k = new Vec3[] {v.add(-6, 4, 6), v.add(200, 60, -200), v.add(-10, 12, 10), v.add(400, 140, -400)};
        }
        int duur = d.regels() * REGEL_TICKS + 40;
        RijkScenes.speel(p, RijkScene.maak("npc:zone10_" + id, duur).camera(0, k[0], k[1]).camera(duur, k[2], k[3])
                .titel(Z + "scene." + id + ".titel", Z + "scene." + id + ".onder", 15, 70, 0xFFB070).bouw());
    }

    /** The lines that depend on what this player did (Flapoor, the full wall). */
    private static void extra(ServerPlayer p, String id, List<Praat.Regel> l) {
        boolean flapoor = Questlog.klaar(p, "zone10_on3_flapoor");
        switch (id) {
            case "afscheid" -> {
                if (flapoor) {
                    l.add(1, new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "scene.afscheid.flapoor"));
                }
                if (Z10Stand.steentjes(p) >= Z10Ids.STEENTJES) {
                    l.add(l.size() - 2, new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "scene.afscheid.wand"));
                }
            }
            case "eerste_ding" -> l.add(1, new Praat.Regel(null, "vadsrijk.npc.verteller", Z + (flapoor ? "scene.eerste_ding.flapoor" : "scene.eerste_ding.koekje")));
            default -> {
            }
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
                it.remove();   // (logged out or left: the spot asks again, the nets in Z10Haken.langzaam do the rest)
                continue;
            }
            Def d = SCENES.get(l.soort());
            int t = (int) (nu - l.begin());
            if (l.tekst() || d.camera().isEmpty()) {
                if (t >= 20 && !SCENE.equals(Praat.lopend(p)) || t > 20 * 150) {
                    af.add(p);   // (another screen took its place, or it was never answered)
                }
                continue;
            }
            if (t >= 20 && (t - 20) % REGEL_TICKS == 0 && (t - 20) / REGEL_TICKS < d.regels()) {
                p.sendSystemMessage(Component.translatable(regelKey(l.soort(), (t - 20) / REGEL_TICKS)).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }
            if (t >= d.regels() * REGEL_TICKS + 40) {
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
        if (!d.meld().isEmpty()) {
            NpcApi.meld(p, Z10Ids.MELD, d.meld());
        }
        switch (id) {
            case "keukenkatje" -> zeg(p, "vahoegje.krijtje", ChatFormatting.LIGHT_PURPLE);
            case "hartslag" -> {
                vlag(p, Z10Ids.VLAG_HART, null);
                GuhAdvancements.grant(p, "vr_zone10_hart");
            }
            case "ring" -> {
                if (!Keizersringen.heeft(p, Z10Ids.RING)) {
                    Keizersringen.geef(p, Z10Ids.RING);
                }
                p.sendSystemMessage(Component.translatable(Z + "ring.gekregen", Keizersringen.aantal(p)).withStyle(ChatFormatting.GOLD));
            }
            case "eerste_ding" -> zeg(p, "vahoegje.ring", ChatFormatting.LIGHT_PURPLE);
            case "poort_open" -> vlag(p, Z10Ids.VLAG_POORT, null);
            default -> {
            }
        }
    }

    // ---- the walking memory (client: sepia, no HUD) ------------------------------------------------------------------------------------

    /** Server -> client: the memory of Nogsteeds runs for so many ticks (Z10VerhaalClient draws sepia and hides the HUD). */
    public record HerinneringPayload(int ticks) implements CustomPacketPayload {
        public static final Type<HerinneringPayload> TYPE = new Type<>(Guhs.id("vr_zone10_herinnering"));
        public static final StreamCodec<ByteBuf, HerinneringPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, HerinneringPayload::ticks,
                HerinneringPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client side: until when (System.currentTimeMillis) the memory is shown; read by the client overlay. No client classes in here. */
    public static volatile long herinneringTot;

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    static void zeg(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendSystemMessage(Component.translatable(Z + key, args).withStyle(kleur, ChatFormatting.ITALIC));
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
