package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * The story moments of zone 7 (camera scenes with title cards and text lines, kern RijkScene; data-driven: {@link #DEFS}), the
 * travel (to Vadswatt, the zeppelin to De Vadshoeves), the end of the story, the epilogue after the raid, the Grauwe brieven and
 * the calls into the other zone-7 slices. The moving world itself (drawbridge, tram, light, the Centrale awakening, dungeon, cave,
 * raid) belongs to those slices; every call goes by string through {@link QuestMotor#ACTIES} and is null-safe: when a slice is
 * not in the tree a short fallback scene of ours plays instead and the quest meld still comes, so no quest ever soft-locks.
 * <ul>
 *   <li>brug (hq01 fallback when the stad slice is absent), bevel (hq02: Het Stiltebevel), tram (hq03 fallback), kerker (hq04
 *       fallback), leiding (hq04 lore: the Vadsleiding to Nooitgenoeg), ontwaken (fallback for {@code z7_licht:vol}),
 *       verzegeld + omroep (hq05: Wijsneus seals himself in, then flash F6: the Keizer speaks for the first time through the
 *       omroeptoeters), wijsneus (after the first raid clear: Wijsneus cheered up, Mo's song), zeppelin (the ride).</li>
 * </ul>
 */
public final class Z7Verhaal {
    public static final String SLEUTEL = "vr_z7_verhaal";
    public static final String Z = "vadsrijk.z7verhaal.";
    /** The end of the zone-7 story (z7_hq05): the raid is open. */
    public static final String VLAG_ZONE7 = "zone7_klaar";
    /** The Stiltebevel was read (z7_hq02). */
    public static final String VLAG_BEVEL = "z7_bevel_bekend";
    /** After main step 4 the town stops whispering (also derived from the quest; the flag is for other slices). */
    public static final String VLAG_LUID = "z7_luid";
    /** After the first raid clear: Wijsneus cheered up, the epilogue seen. */
    public static final String VLAG_WIJSNEUS = "z7_wijsneus_opgevrolijkt";

    /** A scene: duration, the text lines (lang keys under Z) and when they come, title timing, colours, darkness, its particles. */
    record Def(String id, int ticks, String[] regels, int[] op, int titelOp, int titelKleur, ChatFormatting kleur, boolean donker, ParticleOptions deeltje) {
    }

    static final Map<String, Def> DEFS = new HashMap<>();

    private static void def(String id, int ticks, int regels, int titelOp, int titelKleur, ChatFormatting kleur, boolean donker, ParticleOptions d) {
        String[] r = new String[regels];
        int[] op = new int[regels];
        for (int i = 0; i < regels; i++) {
            r[i] = "scene." + id + "." + i;
            op[i] = 15 + i * Math.max(30, (ticks - 60) / Math.max(1, regels));
        }
        DEFS.put(id, new Def(id, ticks, r, op, titelOp, titelKleur, kleur, donker, d));
    }

    private static void eigen(String id, int ticks, String[] regels, int[] op, int titelOp, int kleur, ChatFormatting c, ParticleOptions d) {
        DEFS.put(id, new Def(id, ticks, regels, op, titelOp, kleur, c, false, d));
    }

    static {
        def("brug", 260, 3, 160, 0xF0A0C8, ChatFormatting.GOLD, false, ParticleTypes.WHITE_ASH);
        def("bevel", 300, 4, 20, 0x9A90A8, ChatFormatting.GRAY, false, ParticleTypes.WHITE_ASH);
        def("leiding", 320, 5, 20, 0x9A90A8, ChatFormatting.AQUA, false, ParticleTypes.WHITE_ASH);
        def("ontwaken", 280, 3, 150, 0xFF80C0, ChatFormatting.LIGHT_PURPLE, false, ParticleTypes.CHERRY_LEAVES);
        def("verzegeld", 320, 5, 30, 0x8A8A9A, ChatFormatting.GRAY, false, ParticleTypes.WHITE_ASH);
        def("omroep", 340, 5, 60, 0x6A6A7A, ChatFormatting.DARK_GRAY, true, ParticleTypes.WHITE_ASH);
        def("wijsneus", 320, 5, 200, 0xFF9AD0, ChatFormatting.LIGHT_PURPLE, false, ParticleTypes.NOTE);
        eigen("tram", 220, new String[] {"tram.fallback"}, new int[] {30}, 20, 0xF0C080, ChatFormatting.GOLD, ParticleTypes.CLOUD);
        eigen("kerker", 200, new String[] {"kerker.binnen", "kerker.fallback"}, new int[] {15, 90}, 150, 0xFF80C0, ChatFormatting.LIGHT_PURPLE,
                ParticleTypes.CHERRY_LEAVES);
        eigen("zeppelin", 160, new String[] {"zeppelin.vlieg"}, new int[] {20}, 30, 0xF0C080, ChatFormatting.GOLD, ParticleTypes.CLOUD);
    }

    private record Loopt(String soort, long begin, Vec3 bron) {
    }

    private static final Map<UUID, Loopt> LOOPT = new HashMap<>();

    private Z7Verhaal() {
    }

    // ---- the gate ---------------------------------------------------------------------------------------------------------------

    /** Does this player know about Vadswatt (zone 6's story done, or zone 7 already started)? */
    public static boolean magZien(ServerPlayer p) {
        return Questlog.vlag(p, "zone6_klaar") || Questlog.status(p, Z7Haken.EERSTE) != 0;
    }

    /** Null when the travel map may take this player to Vadswatt, else the lang key of why not (QuestMotor.reisSlot "vadswatt"). */
    public static String slot(ServerPlayer p) {
        return Questlog.status(p, Z7Haken.EERSTE) != 0 ? null : "vadsrijk.npc.reis.slot.vadswatt";
    }

    public static boolean luid(ServerPlayer p) {
        return Questlog.klaar(p, Z7Haken.HQ04);
    }

    // ---- the calls into the other zone-7 slices (by string, null-safe) --------------------------------------------------------------

    /** Does another zone-7 slice's action exist ("z7_stad", "z7_licht", "z7_kerker", ...)? */
    public static boolean heeft(String actie) {
        return QuestMotor.ACTIES.containsKey(actie);
    }

    /** Runs "name:arg" through the quest actions (nothing when that slice is absent; a fallback for the big moments). */
    public static void doe(ServerPlayer p, String actie) {
        String naam = actie.contains(":") ? actie.substring(0, actie.indexOf(':')) : actie;
        if (!heeft(naam)) {
            fallback(p, actie);
            return;
        }
        QuestMotor.doeActie(p, actie, null);
    }

    /** "z7_doe:a:x+b:y": several actions in a row. */
    static void doeAlle(ServerPlayer p, String lijst) {
        for (String a : lijst.split("\\+")) {
            if (!a.isBlank()) {
                doe(p, a.trim());
            }
        }
    }

    /** What we do when a slice is not in the tree (the quests never wait for something that cannot come). */
    static void fallback(ServerPlayer p, String actie) {
        switch (actie) {
            case "z7_stad:brug" -> speel(p, "brug", null);   // (its end melds z7:brug_omlaag)
            case "z7_licht:vol" -> speel(p, "ontwaken", null);
            case "nl_pluimguh:training" -> {   // (the mounts slice gives the +50 % base speed; until then it waits: NlHaken.beloning)
                Questlog.zetVlag(p, "nl_pluimguh_wacht", true);
                p.sendSystemMessage(Component.translatable("vadsrijk.nlleven.pluim.wacht").withStyle(ChatFormatting.GRAY));
            }
            default -> {
            }
        }
    }

    // ---- travel ------------------------------------------------------------------------------------------------------------------

    /** To Vadswatt (the travel map): before step 1 to the bridgehead (the bridge has to come down), later the Poortplein. */
    public static void vlieg(ServerPlayer p) {
        BlockPos naar = Questlog.klaar(p, Z7Haken.EERSTE) ? Z7VerhaalPlekken.POORTPLEIN : Z7VerhaalPlekken.BRUGHOOFD;
        zet(p, naar, 180f);
        Vec3 k = Vec3.atCenterOf(naar);
        RijkScenes.speel(p, RijkScene.maak("npc:z7_vlucht", 120).camera(0, k.add(0, 40, 40), Vec3.atCenterOf(Z7VerhaalPlekken.KOEPEL))
                .camera(120, k.add(0, 6, 8), k).titel(Z + "scene.brug.titel", Z + "scene.brug.onder", 20, 70, 0xF0A0C8).bouw());
        geluid(p, SoundEvents.ELYTRA_FLYING, 0.5f, 0.8f);
        NpcApi.meld(p, "z7", "aangekomen");
    }

    /** May this player take the zeppelin (after main step 2, Ronde 13)? */
    public static boolean zeppelinOpen(ServerPlayer p) {
        return Questlog.klaar(p, Z7Haken.HQ02);
    }

    /** The zeppelin: a ride with a view from the Luchtschiphaven to De Vadshoeves ({@code naarHoeves}) or back. */
    public static void zeppelin(ServerPlayer p, boolean naarHoeves) {
        if (!zeppelinOpen(p)) {
            zeg(p, "zeppelin.dicht", ChatFormatting.GRAY);
            return;
        }
        BlockPos van = naarHoeves ? Z7VerhaalPlekken.LUCHTSCHIPHAVEN : Z7VerhaalPlekken.NPC.get("z7_mastwachter");
        BlockPos naar = naarHoeves ? Z7VerhaalPlekken.NPC.get("z7_mastwachter") : Z7VerhaalPlekken.NPC.get("z7_propeller");
        Vec3 a = Vec3.atCenterOf(van), b = Vec3.atCenterOf(naar), midden = a.add(b).scale(0.5).add(0, 60, 0);
        zet(p, naar, naarHoeves ? 90f : 270f);
        RijkScenes.speel(p, RijkScene.maak("npc:z7_zeppelin", 160).camera(0, a.add(0, 30, 0), midden).camera(80, midden, b)
                .camera(160, b.add(0, 12, 10), b).titel(Z + "scene.zeppelin.titel", Z + "scene.zeppelin.onder", 30, 60, 0xF0C080).bouw());
        zeg(p, naarHoeves ? "zeppelin.vlieg" : "zeppelin.terug", ChatFormatting.GOLD);
        geluid(p, SoundEvents.ELYTRA_FLYING, 0.5f, 0.6f);
        NpcApi.meld(p, "z7", "zeppelin");
    }

    // ---- the end of the story -----------------------------------------------------------------------------------------------------

    /** z7_hq05 handed in: the flag (once), the title card, the knight title, the listeners. The raid is open from now on. */
    static void zone7Klaar(ServerPlayer p) {
        if (Questlog.vlag(p, VLAG_ZONE7)) {
            return;
        }
        Questlog.zetVlag(p, VLAG_ZONE7, true);
        RijkScenes.titel(p, Component.translatable(Z + "zone7.klaar.titel").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.translatable(Z + "zone7.klaar.onder"), 80, 0xFF80C0);
        zeg(p, "zone7.klaar", ChatFormatting.GOLD);
        Cosmetica.geefTitel(p, "vr_ridder_van_vadswatt");
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1.2f);
        Z7VerhaalApi.ZONE7_KLAAR.forEach(h -> h.accept(p));
    }

    /** After the first raid clear (the raid's meld z7:raid_klaar / its clear flag): Wijsneus cheered up, Mo's song (once). */
    static void wijsneus(ServerPlayer p) {
        if (Questlog.vlag(p, VLAG_WIJSNEUS)) {
            return;
        }
        Questlog.zetVlag(p, VLAG_WIJSNEUS, true);
        speel(p, "wijsneus", null);
    }

    // ---- the Grauwe brieven ----------------------------------------------------------------------------------------------------

    static void brief(ServerPlayer p, String id) {
        if (!Z7Haken.eenmalig(p, "brief_" + id)) {
            return;
        }
        Questlog.map(p, Z7Haken.BRIEVEN).putBoolean(id, true);
        GuhAdvancements.grant(p, "vr_z7_brief_" + id);
        Questlog.geef(p, new ItemStack(Z7VerhaalRegistry.item("grauwe_brief")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
        Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "brief." + id + ".0"),
                new Praat.Regel(null, Z + "brief.naam", Z + "brief." + id + ".1"), new Praat.Regel(null, Z + "brief.naam", Z + "brief." + id + ".2")));
    }

    // ---- the scene runner ---------------------------------------------------------------------------------------------------------

    /** Plays scene {@code soort} (its CAMERA keyframes, or at {@code waar}). */
    static void speel(ServerPlayer p, String soort, BlockPos waar) {
        Def d = DEFS.get(soort);
        if (d == null) {
            return;
        }
        Vec3[] k = waar != null ? Z7VerhaalPlekken.bij(waar) : Z7VerhaalPlekken.CAMERA.getOrDefault(soort, Z7VerhaalPlekken.bij(p.blockPosition()));
        RijkScenes.speel(p, RijkScene.maak("npc:z7_" + soort, d.ticks()).camera(0, k[0], k[1]).camera(d.ticks(), k[2], k[3])
                .titel(Z + "scene." + soort + ".titel", Z + "scene." + soort + ".onder", d.titelOp(), 80, d.titelKleur()).bouw());
        if (d.donker()) {
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, d.ticks(), 0, false, false));
        }
        LOOPT.put(p.getUUID(), new Loopt(soort, p.level().getGameTime(), k[1]));
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || LOOPT.isEmpty()) {
            return;
        }
        long nu = sl.getGameTime();
        List<Runnable> daarna = new ArrayList<>();
        Iterator<Map.Entry<UUID, Loopt>> it = LOOPT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Loopt> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Loopt l = e.getValue();
            if (p == null || p.level() != sl) {
                it.remove();
                continue;
            }
            Def d = DEFS.get(l.soort());
            int t = (int) (nu - l.begin());
            for (int i = 0; i < d.regels().length; i++) {
                if (t == d.op()[i]) {
                    zeg(p, d.regels()[i], d.kleur());
                }
            }
            if (t % 4 == 0) {
                deeltjes(p, sl, d.deeltje(), l.bron().add(0, 2, 0), 12, 4, 2, 0.02);
                if (l.soort().equals("ontwaken") || l.soort().equals("wijsneus")) {
                    deeltjes(p, sl, new DustParticleOptions(0xFF80C0, 1.6f), l.bron().add(0, 1, 0), 16, 6, 3, 0);
                }
            }
            if (l.soort().equals("omroep") && t % 40 == 10) {
                geluid(p, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.9f, 0.5f);
            }
            if (t >= d.ticks()) {
                it.remove();
                daarna.add(() -> einde(p, l.soort()));
            }
        }
        daarna.forEach(Runnable::run);
    }

    /** What happens when a scene ends (also called at once by {@link #spoel} in tests). */
    static void einde(ServerPlayer p, String soort) {
        switch (soort) {
            case "brug" -> NpcApi.meld(p, "z7", "brug_omlaag");
            case "bevel" -> {
                Questlog.zetVlag(p, VLAG_BEVEL, true);
                NpcApi.meld(p, "z7", "bevel");
            }
            case "tram" -> NpcApi.meld(p, "z7", "tramrit");
            case "kerker" -> NpcApi.meld(p, "z7", "kerker_klaar");
            case "leiding" -> NpcApi.meld(p, "z7", "leiding");
            case "verzegeld" -> {
                NpcApi.meld(p, "z7", "verzegeld");
                speel(p, "omroep", null);   // (flash F6 follows at once)
            }
            case "omroep" -> NpcApi.meld(p, "z7", "omroep");
            case "wijsneus" -> {
                GuhAdvancements.grant(p, "vr_z7_wijsneus");
                zeg(p, "epiloog.0", ChatFormatting.LIGHT_PURPLE);
                zeg(p, "epiloog.1", ChatFormatting.LIGHT_PURPLE);
            }
            default -> {
            }
        }
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------------------

    static void zeg(ServerPlayer p, String key, ChatFormatting kleur) {
        p.sendSystemMessage(Component.translatable(Z + key).withStyle(kleur, ChatFormatting.ITALIC));
    }

    static void zet(ServerPlayer p, BlockPos b, float yaw) {
        if (b == null || !(p.level() instanceof ServerLevel sl && Vadsrijk.in(sl))) {
            return;   // (only inside the Vadsrijk; tests stay put)
        }
        double y = Npcs.vloer(sl, b);
        p.teleport(new TeleportTransition(sl, new Vec3(b.getX() + 0.5, y, b.getZ() + 0.5), Vec3.ZERO, yaw, 0f, TeleportTransition.DO_NOTHING));
        p.resetFallDistance();
    }

    static void deeltjes(ServerPlayer p, ServerLevel sl, ParticleOptions soort, Vec3 v, int n, double spreid, double hoog, double snel) {
        sl.sendParticles(p, soort, true, true, v.x, v.y, v.z, n, spreid, hoog, spreid, snel);
    }

    static void geluid(ServerPlayer p, SoundEvent s, float volume, float toon) {
        Holder<SoundEvent> h = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s);
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.AMBIENT, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }

    /** (tests/dev) */
    static void vergeet(ServerPlayer p) {
        LOOPT.remove(p.getUUID());
    }

    static boolean bezig(ServerPlayer p) {
        return LOOPT.containsKey(p.getUUID());
    }

    /** (tests) Is this scene running for the player? */
    static boolean speelt(ServerPlayer p, String soort) {
        Loopt l = LOOPT.get(p.getUUID());
        return l != null && l.soort().equals(soort);
    }

    /** (tests) Run a running scene to its end at once (the end may start the next one: that one too). */
    static void spoel(ServerPlayer p) {
        for (int i = 0; i < 4; i++) {
            Loopt l = LOOPT.remove(p.getUUID());
            if (l == null) {
                return;
            }
            einde(p, l.soort());
        }
    }
}
