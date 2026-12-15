package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeKegel.Kant;

/**
 * The ritme arena (ontwerp Ronde 11-14, a proof of concept for tick-exact boss fights): a round sand plain with pillars, far away
 * from everything in {@code guhs:guhscape}, one per player at a time ({@link #SLOTS} slots side by side, each built on first use).
 * Only for creative players / operators: {@code /guhs guhscape ritme <makkelijk|medium|moeilijk>}, out with {@code ... ritme uit}
 * or when the fight is over.
 * <p>
 * A fight, one game tick (0.6 s) at a time, right after the players have moved ({@link #spelTick}):
 * <ol>
 *   <li>AFTELLEN: 3, 2, 1 (the Mika can't be hit yet);</li>
 *   <li>VECHT: every {@link RitmeNiveau#interval} ticks the Mika slams one cone ({@link RitmeKegel}) in the order of
 *   {@link RitmePatroon}. {@link RitmeNiveau#waarschuwing} ticks before, the cone's floor turns red (only for this player: fake
 *   block updates, the world itself never changes), with a hi-hat. The model's slam animation (7 ticks at speed 1, hit at 2.4 s)
 *   plays at speed 7 / interval and starts {@link RitmeMika#voorsprong} server ticks early, so it fills one beat and its hit lands
 *   on the beat (the red warning falls inside its wind-up); on the beat it
 *   lands (drum + thump, dust): whoever stands in the cone then takes {@link RitmeNiveau#schade} (typeless, {@code ONWEERBAAR}),
 *   the floor flashes and is sand again a tick later. In between you hit him back (gevecht's "Aanvallen", melee spots from {@link RitmeKegel#melee}).
 *   Beaten within {@link #LIMIET} ticks: your time goes on the scoreboard ({@link RitmeData}, the board by the entrance, a chat
 *   line for a record). Too late: the fight ends.</li>
 *   <li>Fainting in the arena (a slam that would take your last Levenspunten) costs nothing: back to the start of the arena with
 *   full Levenspunten, the Mika healed, count down again.</li>
 *   <li>KLAAR: a few ticks later you are back where you came from, with the Levenspunten you came with.</li>
 * </ol>
 */
public final class RitmeArena {
    private static final Logger LOG = LogUtils.getLogger();
    /** Where the slots lie (feet y; the sand is one lower), how far apart, how many. */
    public static final int BASIS_X = 24000, BASIS_Z = 24000, VOET_Y = 65, SLOT_AFSTAND = 64, SLOTS = 8;
    /** The sand circle (tiles from the middle) and the back row the Mika sits against (middle-relative z). */
    public static final double STRAAL = 11.5;
    public static final int ACHTER_Z = -10;
    /** Where the Mika's front row lies (middle-relative z: the Mika's frame z 0) and where you start (middle-relative z). */
    public static final int ANKER_Z = -6, START_Z = 8;
    /** Raise to have every slot built again. */
    public static final int VERSIE = 2;
    /** Time limit of a fight (game ticks: 3 minutes). */
    public static final int LIMIET = 500;
    /** Count-down ticks and the ticks between the end and being sent back. */
    public static final int AFTEL = 5, NA = 5;   // (count-down: the model's "opduiken", 3 s; "3, 2, 1" on its last three ticks)
    public static final String BORD_TAG = "gs_ritme_bord";

    public enum Fase {
        AFTELLEN, VECHT, SIFON, WOEDE, KLAAR
    }

    /** One player's fight. */
    public static final class Sessie {
        public final UUID speler;
        public final int slot;
        public final RitmeNiveau niveau;
        final BlockPos terug;
        final int terugHp;
        @Nullable
        RitmeMika mika;
        public Fase fase = Fase.AFTELLEN;
        long faseTick;
        public long begin;
        public long volgende;
        public Kant kant;
        RitmePatroon patroon;
        boolean accent;
        /** The floor tiles shown differently to this player now (real states come back from the level). */
        final Set<BlockPos> getoond = new HashSet<>();
        long opruimen = -1;
        public int pogingen = 1;
        public boolean gewonnen;
        /** The server tick at which the next slam animation starts, and its side (-1: none planned). */
        long animMc = -1;
        Kant animKant = Kant.MIDDEN;
        /** Test/screenshot helper: no beats while paused. */
        public boolean pauze;
        /** For the game tests: slams / lightning / shockwaves that hit this player (count) and the last slam's damage. */
        public int geraakt, laatsteSchade, bliksemGeraakt, schokgolfGeraakt;
        // ---- the phases (RitmeFasen) ----
        /** The next siphon threshold (index into RitmeFasen.DREMPELS); enraged yet? */
        public int drempel;
        public boolean woest;
        /** The siphons standing now, the ones turned, until when they stand; the outcome animation's end and its shockwave tick. */
        public final List<BlockPos> sifons = new ArrayList<>();
        public final Set<BlockPos> sifonsOm = new HashSet<>();
        int sifonTotaal;
        long sifonEinde, uitkomstTot = -1, schokgolfOp = -1;
        /** Lightning strikes on their way; the collapsed floor tiles, the one cracking now (and when it falls). */
        final List<RitmeFasen.Inslag> inslagen = new ArrayList<>();
        public final Set<BlockPos> ingestort = new HashSet<>();
        @Nullable
        BlockPos instortend;
        long instortOp, volgendeBliksem, volgendeInstort;

        Sessie(UUID speler, int slot, RitmeNiveau niveau, BlockPos terug, int terugHp) {
            this.speler = speler;
            this.slot = slot;
            this.niveau = niveau;
            this.terug = terug;
            this.terugHp = terugHp;
        }
    }

    private static final Map<UUID, Sessie> SESSIES = new HashMap<>();
    /** Game tests: the arenas lie here instead (in the test level; the test server has no Guhscape dimension). */
    @Nullable
    public static BlockPos proefOorsprong;
    private static long laatsteNu = Long.MIN_VALUE;
    /** The server tick at which the current game tick began. */
    private static long nuMc;
    /** Seed of the next fight's song (tests fix it). */
    public static long zaad = -1;

    private RitmeArena() {
    }

    // =====================================================================================================================
    // where
    // =====================================================================================================================

    /** The middle of a slot's sand circle (feet height). */
    public static BlockPos midden(int slot) {
        BlockPos o = proefOorsprong != null ? proefOorsprong : new BlockPos(BASIS_X, VOET_Y, BASIS_Z);
        return o.offset(slot * SLOT_AFSTAND, 0, 0);
    }

    /** The Mika's frame (0, 0): the middle of its front row. */
    public static BlockPos anker(int slot) {
        return midden(slot).offset(0, 0, ANKER_Z);
    }

    public static BlockPos start(int slot) {
        return midden(slot).offset(0, 0, START_Z);
    }

    /** A tile in the Mika's frame -> the world (the Mika faces +z; frame +x = east = his left). */
    public static BlockPos wereld(int slot, int x, int z) {
        return anker(slot).offset(x, 0, z);
    }

    /** Is this middle-relative tile sand you can walk on (not the body: that is barriers)? */
    public static boolean vloer(int dx, int dz) {
        return dx * dx + dz * dz <= STRAAL * STRAAL && dz >= ACHTER_Z;
    }

    /** Is this world position inside one of the slots (the box around the circle)? */
    public static int slotVan(BlockPos p) {
        for (int s = 0; s < SLOTS; s++) {
            BlockPos m = midden(s);
            if (Math.abs(p.getX() - m.getX()) <= 16 && Math.abs(p.getZ() - m.getZ()) <= 16 && Math.abs(p.getY() - m.getY()) <= 12) {
                return s;
            }
        }
        return -1;
    }

    // =====================================================================================================================
    // in and out
    // =====================================================================================================================

    @Nullable
    public static Sessie sessie(ServerPlayer p) {
        return SESSIES.get(p.getUUID());
    }

    @Nullable
    public static Sessie sessieVan(UUID speler) {
        return SESSIES.get(speler);
    }

    /** {@code /guhs guhscape ritme <niveau>}: into a free arena (logging into Guhscape first when needed). */
    public static boolean begin(ServerPlayer p, RitmeNiveau n) {
        if (!GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
            return false;
        }
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return false;
        }
        Sessie oud = SESSIES.get(p.getUUID());
        BlockPos terug = oud != null ? oud.terug : GsTick.loper(p).tile;
        int terugHp = oud != null ? oud.terugHp : GsGevecht.hp(p);
        int slot = oud != null ? oud.slot : vrijSlot();
        if (oud != null) {
            ruimOp(level, oud, p);
            SESSIES.remove(p.getUUID());
        }
        if (slot < 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.ritme.bezet");
            return false;
        }
        if (slotVan(terug) >= 0) {
            terug = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);   // (never "back" into an arena)
        }
        zorg(level, slot);
        Sessie s = new Sessie(p.getUUID(), slot, n, terug, terugHp);
        SESSIES.put(p.getUUID(), s);
        RitmeOefenset.aan(p);   // (user decision: the practice kit; own things kept, back on the way out)
        ververs(level);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.welkom", niveauNaam(n), tijd(LIMIET)));
        opnieuw(level, s, p);
        return true;
    }

    /** {@code /guhs guhscape ritme uit}: stop and go back. */
    public static boolean uit(ServerPlayer p) {
        Sessie s = SESSIES.get(p.getUUID());
        if (s == null) {
            return false;
        }
        GsBericht.stuur(p, "gui.guhs.guhscape.ritme.uit");
        stop(p, s, true);
        return true;
    }

    /** The fight is over (or left): the floor and the Mika cleared, back where you came from (when {@code terug}). */
    static void stop(@Nullable ServerPlayer p, Sessie s, boolean terug) {
        SESSIES.remove(s.speler);
        MinecraftServer server = p != null ? p.level().getServer() : null;
        ServerLevel level = server != null ? GsKern.level(server) : null;
        if (level != null) {
            ruimOp(level, s, p);
        }
        if (p != null) {
            RitmePayloads.stuur(p, RitmePayloads.Hud.uit());
            if (terug) {
                zetSpeler(p, s.terug);
            }
            RitmeOefenset.terug(p);
            GsSpelerData.van(p).hp = Math.min(Math.max(1, s.terugHp), GsGevecht.maxHp(p));
        }
    }

    /** The player left Guhscape / logged out: end the fight without moving them. */
    public static void weg(UUID speler, @Nullable ServerPlayer p, MinecraftServer server) {
        Sessie s = SESSIES.remove(speler);
        if (s == null) {
            return;
        }
        ServerLevel level = GsKern.level(server);
        if (level != null) {
            ruimOp(level, s, null);
        }
        if (p != null) {
            RitmePayloads.stuur(p, RitmePayloads.Hud.uit());
            RitmeOefenset.terug(p);
            GsSpelerData.van(p).hp = Math.min(Math.max(1, s.terugHp), GsGevecht.maxHp(p));
        }
    }

    /** Logged in standing in an arena (the server restarted during a fight): to Knabbelstede. */
    public static void naLogin(ServerPlayer p) {
        if (SESSIES.get(p.getUUID()) == null && RitmeOefenset.terug(p)) {   // (crashed / stopped during a fight: own things back)
            GsSpelerData.van(p).hp = Math.min(GsSpelerData.van(p).hp, GsGevecht.maxHp(p));
        }
        if (GsKern.isInGuhscape(p) && SESSIES.get(p.getUUID()) == null && slotVan(GsTick.loper(p).tile) >= 0) {
            ServerLevel level = GsKern.level(p.level().getServer());
            if (level != null) {
                GsKern.zetOp(p, nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level));
            }
        }
    }

    private static int vrijSlot() {
        boolean[] bezet = new boolean[SLOTS];
        for (Sessie s : SESSIES.values()) {
            bezet[s.slot] = true;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (!bezet[i]) {
                return i;
            }
        }
        return -1;
    }

    /** (Re)start the fight from the top: at the start tile, full Levenspunten, a fresh Mika, counting down. */
    static void opnieuw(ServerLevel level, Sessie s, ServerPlayer p) {
        herstel(level, s, p);
        RitmeFasen.ruimOp(level, s, p);
        s.opruimen = -1;
        s.animMc = -1;
        zetSpeler(p, start(s.slot));
        RitmeOefenset.vul(p);   // (every attempt starts with the full practice kit)
        GsGevecht.heel(p);
        if (s.mika != null && (!s.mika.isAlive() || s.mika.isRemoved())) {
            s.mika.discard();
            s.mika = null;
        }
        if (s.mika != null) {
            s.mika.hp = s.niveau.hp;
            s.mika.open = false;
            s.mika.duikOp();   // (rises again from the sand)
        }
        zorgMika(level, s);
        s.fase = Fase.AFTELLEN;
        s.faseTick = GsTick.nu() + 1;   // (the first game tick after this one says "3")
        s.patroon = new RitmePatroon(zaad >= 0 ? zaad : level.getRandom().nextLong());
        s.kant = null;
    }

    /**
     * The Mika stands there (made when missing). Only once its spot is entity-ticking: the arena's chunks are loaded by building, not
     * held, and the Mika is never saved, so one made before the player's own chunk ticket arrives would be dropped with the chunk.
     */
    static void zorgMika(ServerLevel level, Sessie s) {
        if (s.mika != null && !s.mika.isRemoved()) {
            return;
        }
        BlockPos a = anker(s.slot);
        if (proefOorsprong == null && !level.isPositionEntityTicking(a)) {   // (a game test's arena is loaded right next to the test)
            return;
        }
        s.mika = maakMika(level, s);
        if (s.mika != null) {
            s.mika.open = s.fase == Fase.VECHT;
        }
    }

    @Nullable
    private static RitmeMika maakMika(ServerLevel level, Sessie s) {
        RitmeMika m = RitmeFeature.RITME_MIKA.get().create(level, EntitySpawnReason.EVENT);
        if (m == null) {
            return null;
        }
        BlockPos a = anker(s.slot);
        int midZ = (RitmeKegel.LIJF_Z0 + RitmeKegel.LIJF_Z1) / 2;
        m.zet(new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + midZ + 0.5), s.niveau, s.speler);
        if (!level.addFreshEntity(m)) {
            LOG.warn("Guhscape ritme: the ritme-Mika of slot {} was not let into the level", s.slot);
            return null;
        }
        return m;
    }

    private static void ruimOp(ServerLevel level, Sessie s, @Nullable ServerPlayer p) {
        herstel(level, s, p);
        RitmeFasen.ruimOp(level, s, p);
        if (s.mika != null) {
            s.mika.discard();
            s.mika = null;
        }
    }

    // =====================================================================================================================
    // the beat
    // =====================================================================================================================

    /** Every server tick (after the kern's GsTick): once per game tick, every fight moves on one tick. */
    static void serverTick(MinecraftServer server) {
        if (proefOorsprong != null) {
            return;   // (a game test drives its fight itself)
        }
        long nu = GsTick.nu();
        int mc = server.getTickCount();
        if (SESSIES.isEmpty()) {
            laatsteNu = nu;
            return;
        }
        animaties(mc);
        if (nu == laatsteNu) {
            return;
        }
        laatsteNu = nu;
        nuMc = mc;
        ServerLevel level = GsKern.level(server);
        if (level == null) {
            return;
        }
        for (Sessie s : new ArrayList<>(SESSIES.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(s.speler);
            if (p == null || !GsKern.isInGuhscape(p)) {
                weg(s.speler, p, server);
                continue;
            }
            if (slotVan(p.blockPosition()) != s.slot) {   // (teleported out, a spell, fainted elsewhere: the fight ends, own things back)
                stop(p, s, false);
                continue;
            }
            try {
                spelTick(level, s, p, nu);
            } catch (RuntimeException e) {
                LOG.error("Guhscape ritme: tick of {} failed", p.getScoreboardName(), e);
                stop(p, s, true);
            }
        }
    }

    /**
     * Every server tick: a planned slam animation starts when its server tick has come ({@link Sessie#animMc}), so that the model's
     * hit (2.4 s into it, played at 7 / beat) lands exactly on the beat, also when that is between two game ticks' worth of frames.
     */
    private static void animaties(int mc) {
        for (Sessie s : SESSIES.values()) {
            if (s.animMc >= 0 && mc >= s.animMc && !s.pauze) {
                s.animMc = -1;
                if (s.mika != null && s.mika.levend() && s.fase == Fase.VECHT) {
                    s.mika.slag(s.animKant);
                }
            }
        }
    }

    /** The next slam is planned (beat {@link Sessie#volgende}, side {@link Sessie#kant}): plan its animation's start too. */
    static void planAnimatie(Sessie s, long nu) {
        s.animKant = s.kant;
        s.animMc = nuMc + (s.volgende - nu) * GsTick.SERVER_TICKS - RitmeMika.voorsprong(s.niveau.interval);
    }

    /** One game tick of one fight (also called directly by the game tests). */
    public static void spelTick(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        if (s.fase != Fase.KLAAR) {
            zorgMika(level, s);
        }
        if (s.pauze) {
            hud(s, p, nu);
            return;
        }
        switch (s.fase) {
            case AFTELLEN -> {
                long t = nu - s.faseTick;
                if (t < 0) {
                    // (not yet: the count starts next game tick)
                } else if (t < AFTEL) {
                    int getal = (int) (AFTEL - t);
                    if (getal <= 3) {
                        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.aftel", getal).withStyle(ChatFormatting.YELLOW));
                        geluid(level, s, SoundEvents.NOTE_BLOCK_PLING.value(), 0.9f, 1.0f);
                    }
                } else {
                    s.fase = Fase.VECHT;
                    s.faseTick = nu;
                    s.begin = nu;
                    s.volgende = nu + s.niveau.interval;
                    s.kant = s.patroon.volgende();
                    planAnimatie(s, nu);
                    s.accent = s.patroon.eersteVanMaat();
                    if (s.mika != null) {
                        s.mika.open = true;
                    }
                    GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.vecht").withStyle(ChatFormatting.GOLD));
                    geluid(level, s, SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 2.0f);
                }
            }
            case VECHT, SIFON, WOEDE -> {
                if (nu - s.begin >= LIMIET) {
                    herstel(level, s, p);
                    RitmeFasen.weg(level, s);
                    RitmeFasen.wisInslagen(level, s, p);
                    GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.te_laat").withStyle(ChatFormatting.RED));
                    geluid(level, s, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1f, 0.6f);
                    klaar(s, nu);
                } else {
                    switch (s.fase) {
                        case VECHT -> vecht(level, s, p, nu);
                        case SIFON -> RitmeFasen.tickSifon(level, s, p, nu);
                        default -> RitmeFasen.tickWoede(level, s, p, nu);
                    }
                    if (s.fase == Fase.VECHT || s.fase == Fase.SIFON || s.fase == Fase.WOEDE) {
                        RitmeFasen.tickInslagen(level, s, p, nu);
                    }
                }
            }
            case KLAAR -> {
                if (nu - s.faseTick >= NA) {
                    stop(p, s, true);
                    return;
                }
            }
        }
        hud(s, p, nu);
    }

    private static void vecht(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        if (nu == s.opruimen) {
            herstel(level, s, p);
            s.opruimen = -1;
        }
        if (RitmeFasen.controleer(level, s, p, nu)) {
            return;   // (a siphon phase or the enrage begins: no beat now)
        }
        if (nu == s.volgende - s.niveau.waarschuwing) {
            toon(level, s, p, s.kant, Blocks.RED_CONCRETE.defaultBlockState());
            geluid(level, s, SoundEvents.NOTE_BLOCK_HAT.value(), s.accent ? 1.0f : 0.7f, toonhoogte(s.kant) * 1.4f);
        }
        if (nu >= s.volgende) {
            slag(level, s, p, nu);
        }
        if (s.fase == Fase.VECHT) {
            RitmeFasen.tickWoest(level, s, p, nu);
        }
    }

    /** The slam lands: damage for whoever stands in the cone, sound, dust, the floor flashes; then the next beat is planned. */
    static void slag(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        Kant k = s.kant;
        herstel(level, s, p);
        toon(level, s, p, k, Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState());
        s.opruimen = nu + 1;
        geluid(level, s, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), s.accent ? 1.6f : 1.2f, toonhoogte(k));
        geluid(level, s, SoundEvents.MACE_SMASH_GROUND, 0.55f, 0.75f);
        BlockParticleOption stof = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (int[] t : RitmeKegel.tegels(k)) {
            BlockPos w = wereld(s.slot, t[0], t[1]);
            level.sendParticles(stof, w.getX() + 0.5, w.getY() + 0.1, w.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.1);
        }
        s.volgende = nu + s.niveau.interval;
        s.kant = s.patroon.volgende();
        planAnimatie(s, nu);
        s.accent = s.patroon.eersteVanMaat();
        RitmeFasen.verweg(s, p, nu);   // (far away: a lightning shadow on your own tile)
        BlockPos tile = GsTick.loper(p).tile;
        BlockPos a = anker(s.slot);
        if (RitmeKegel.in(k, tile.getX() - a.getX(), tile.getZ() - a.getZ())) {
            int schade = s.niveau.schade(GsGevecht.maxHp(p));
            s.geraakt++;
            s.laatsteSchade = schade;
            raakSpeler(level, s, p, schade);
        }
    }

    /**
     * Damage on the player (typeless, {@code ONWEERBAAR}); the last Levenspunten = fainted, back to the start of the arena (it is
     * practice). True = fainted (the fight started over).
     */
    static boolean raakSpeler(ServerLevel level, Sessie s, ServerPlayer p, int schade) {
        if (schade >= GsGevecht.hp(p)) {
            GsGevecht.splat(p, GsGevecht.hp(p), nl.juiced.guhs.feature.guhscape.kern.GsPayloads.SPLAT_RAAK, 0, GsGevecht.maxHp(p));
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.plat").withStyle(ChatFormatting.RED));
            s.pogingen++;
            opnieuw(level, s, p);
            return true;
        }
        GsSchade.opSpeler(p, s.mika, schade, GsAanvalType.ONWEERBAAR);
        return false;
    }

    /** The Mika's Levenspunten reached 0 ({@link RitmeMika#gsDood}): the time counts. */
    static void mikaVerslagen(RitmeMika m, ServerPlayer p) {
        Sessie s = m.speler == null ? null : SESSIES.get(m.speler);
        if (s == null || s.fase != Fase.VECHT || s.mika != m) {
            return;
        }
        ServerLevel level = (ServerLevel) m.level();
        long nu = GsTick.nu();
        if (!s.woest) {
            m.hp = 1;   // (no dying before the enrage: the killing blow starts it)
            RitmeFasen.startWoede(level, s, p, nu);
            return;
        }
        int ticks = (int) Math.max(1, nu - s.begin);
        herstel(level, s, p);
        RitmeFasen.wisInslagen(level, s, p);
        m.open = false;
        m.val();
        s.gewonnen = true;
        geluid(level, s, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.gewonnen", tijd(ticks), niveauNaam(s.niveau)).withStyle(ChatFormatting.GREEN));
        RitmeData d = RitmeData.van(level);
        if (d.probeer(s.niveau, ticks, p.getScoreboardName())) {
            Component regel = Component.translatable("gui.guhs.guhscape.ritme.record", niveauNaam(s.niveau), tijd(ticks), p.getScoreboardName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
            for (ServerPlayer o : level.players()) {
                GsBericht.stuur(o, regel, GsBericht.LEVEL);
            }
            ververs(level);
        }
        klaar(s, nu);
    }

    private static void klaar(Sessie s, long nu) {
        s.fase = Fase.KLAAR;
        s.faseTick = nu;
        if (s.mika != null) {
            s.mika.open = false;
        }
    }

    // =====================================================================================================================
    // the floor (only this player sees it change)
    // =====================================================================================================================

    /** Shows this cone's sand tiles as this block (fake block updates to this player only). */
    static void toon(ServerLevel level, Sessie s, ServerPlayer p, Kant k, BlockState als) {
        for (int[] t : RitmeKegel.tegels(k)) {
            BlockPos w = wereld(s.slot, t[0], t[1]);
            BlockPos m = midden(s.slot);
            if (!vloer(w.getX() - m.getX(), w.getZ() - m.getZ())) {
                continue;
            }
            BlockPos grond = w.below();
            s.getoond.add(grond);
            if (p != null) {
                p.connection.send(new ClientboundBlockUpdatePacket(grond, als));
            }
        }
    }

    /** Everything shown differently back to what really lies there. */
    static void herstel(ServerLevel level, Sessie s, @Nullable ServerPlayer p) {
        if (p != null) {
            for (BlockPos g : s.getoond) {
                p.connection.send(new ClientboundBlockUpdatePacket(g, level.getBlockState(g)));
            }
        }
        s.getoond.clear();
    }

    // =====================================================================================================================
    // sound, hud, texts
    // =====================================================================================================================

    /** Pitch per side: left low, middle in between, right high (you can hear which way he slams). */
    static float toonhoogte(Kant k) {
        return switch (k) {
            case LINKS -> 0.7f;
            case MIDDEN -> 0.9f;
            case RECHTS -> 1.15f;
            case BEIDE -> 0.8f;
        };
    }

    static void geluidOp(ServerLevel level, Sessie s, SoundEvent e, float volume, float pitch) {
        geluid(level, s, e, volume, pitch);
    }

    private static void geluid(ServerLevel level, Sessie s, SoundEvent e, float volume, float pitch) {
        BlockPos a = anker(s.slot);
        level.playSound(null, a.getX() + 0.5, a.getY() + 1, a.getZ() + 3.5, e, SoundSource.HOSTILE, volume, pitch);
    }

    private static void hud(Sessie s, ServerPlayer p, long nu) {
        int fase = switch (s.fase) {
            case AFTELLEN -> RitmePayloads.AFTELLEN;
            case VECHT -> RitmePayloads.VECHT;
            case SIFON -> RitmePayloads.SIFON;
            case WOEDE -> RitmePayloads.WOEDE;
            case KLAAR -> RitmePayloads.KLAAR;
        };
        int totSlag = s.fase == Fase.VECHT ? (int) Math.max(0, s.volgende - nu)
                : s.fase == Fase.SIFON && s.uitkomstTot < 0 ? (int) Math.max(0, s.sifonEinde - nu) : 0;
        int kant = s.fase == Fase.VECHT && !s.getoond.isEmpty() && s.opruimen < 0 && s.kant != null ? s.kant.ordinal() : -1;
        int verstreken = s.fase == Fase.AFTELLEN ? 0 : (int) Math.max(0, (s.fase == Fase.KLAAR ? s.faseTick : nu) - s.begin);
        int aftel = s.fase == Fase.AFTELLEN ? (int) Math.max(0, AFTEL - (nu - s.faseTick)) : 0;
        RitmePayloads.stuur(p, new RitmePayloads.Hud(s.mika != null ? s.mika.getId() : -1, fase, totSlag, kant, s.niveau.interval, verstreken,
                LIMIET, s.niveau.ordinal(), aftel, s.sifonsOm.size(), s.sifonTotaal, s.woest));
    }

    public static Component niveauNaam(RitmeNiveau n) {
        return Component.translatable("gui.guhs.guhscape.ritme.niveau." + n.id());
    }

    /** Game ticks as m:ss.t (one tick = 0.6 s). */
    public static String tijd(int ticks) {
        int tiendes = ticks * 6;
        int sec = tiendes / 10;
        return String.format(java.util.Locale.ROOT, "%d:%02d.%d", sec / 60, sec % 60, tiendes % 10);
    }

    // =====================================================================================================================
    // building
    // =====================================================================================================================

    /** Builds this slot when it is not there yet (or an older version). */
    public static void zorg(ServerLevel level, int slot) {
        RitmeData d = RitmeData.van(level);
        if (d.gebouwd[slot] < VERSIE) {
            bouw(level, slot);
            d.gebouwd[slot] = VERSIE;
            d.setDirty();
        }
    }

    /**
     * The arena: a sandstone base, the sand circle ({@link #STRAAL}) with a cut-sandstone ring and a pink guh face in the middle, a low
     * wall round it with 12 pillars (guh ears on top), a high back wall behind the Mika, four pillars on the plain (out of reach of
     * the slams), barriers where the Mika's body is, and the scoreboard above the back wall.
     */
    public static void bouw(ServerLevel level, int slot) {
        BlockPos m = midden(slot);
        final int voetY = m.getY();
        BlockState lucht = Blocks.AIR.defaultBlockState(), zandsteen = Blocks.SANDSTONE.defaultBlockState();
        BlockState zand = Blocks.SAND.defaultBlockState(), glad = Blocks.SMOOTH_SANDSTONE.defaultBlockState(), gesneden = Blocks.CUT_SANDSTONE.defaultBlockState();
        BlockState bewerkt = Blocks.CHISELED_SANDSTONE.defaultBlockState(), roze = Blocks.PINK_TERRACOTTA.defaultBlockState();
        BlockState oortje = blok("guhs:dakoortje", Blocks.PINK_WOOL.defaultBlockState());
        int f = Block.UPDATE_CLIENTS;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                for (int y = voetY - 4; y <= voetY + 9; y++) {
                    q.set(m.getX() + dx, y, m.getZ() + dz);
                    BlockState st;
                    if (y < voetY - 1) {
                        st = zandsteen;
                    } else if (y == voetY - 1) {
                        st = vloer(dx, dz) ? vloerBlok(dx, dz, d, zand, gesneden, roze) : d <= 13.6 || dz < ACHTER_Z ? zandsteen : zand;
                    } else if (vloer(dx, dz)) {
                        st = lucht;
                    } else if (dz < ACHTER_Z && Math.abs(dx) <= 7 && d <= 14.5) {
                        st = y <= voetY + 4 ? (y == voetY + 3 ? roze : y == voetY + 4 ? bewerkt : gesneden) : lucht;   // the back wall
                    } else if (d <= 13.6) {
                        st = y == voetY ? glad : y == voetY + 1 ? gesneden : lucht;   // the low ring wall
                    } else {
                        st = lucht;
                    }
                    level.setBlock(q, st, f);
                }
            }
        }
        // ears on the back wall
        for (int dx : new int[] {-6, -3, 3, 6}) {
            level.setBlock(m.offset(dx, 5, ACHTER_Z - 1), oortje, f);
        }
        // 12 pillars on the ring wall
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30 + 15);
            int dx = (int) Math.round(Math.sin(a) * 12.6), dz = (int) Math.round(Math.cos(a) * 12.6);
            if (vloer(dx, dz)) {
                continue;
            }
            zuil(level, m.offset(dx, 0, dz), 5, bewerkt, gesneden, roze, oortje);
        }
        // four pillars on the plain (all of them out of reach of the slams)
        for (int[] z : ZUILEN) {
            zuil(level, m.offset(z[0], 0, z[1]), 3, bewerkt, gesneden, roze, Blocks.LANTERN.defaultBlockState());
        }
        // the Mika's body: barriers (nobody stands under him)
        BlockState barriere = Blocks.BARRIER.defaultBlockState();
        for (int x = -RitmeKegel.LIJF_X; x <= RitmeKegel.LIJF_X; x++) {
            for (int z = RitmeKegel.LIJF_Z0; z <= RitmeKegel.LIJF_Z1; z++) {
                for (int y = 0; y < 3; y++) {
                    level.setBlock(wereld(slot, x, z).above(y), barriere, f);
                }
            }
        }
        bord(level, slot);   // (the scoreboard floats above the back wall, right of the Mika)
    }

    /** The pillars on the plain (middle-relative x, z). */
    static final int[][] ZUILEN = {{-7, 3}, {7, 3}, {-4, 7}, {4, 7}};
    /** The scoreboard's pedestal (middle-relative x, z). */
    static final int[] BORD = {5, -12};
    /** Its height above the feet level (over the back wall, right of the Mika). */
    static final int BORD_Y = 5;

    /** The sand (or ring / face tile) that belongs at this middle-relative tile. */
    static BlockState vloerBlok(int dx, int dz) {
        return vloerBlok(dx, dz, Math.sqrt(dx * dx + dz * dz), Blocks.SAND.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(),
                Blocks.PINK_TERRACOTTA.defaultBlockState());
    }

    /** A pillar on the plain or the board here (middle-relative)? */
    static boolean bezet(int dx, int dz) {
        for (int[] z : ZUILEN) {
            if (z[0] == dx && z[1] == dz) {
                return true;
            }
        }
        return BORD[0] == dx && BORD[1] == dz;
    }

    private static BlockState vloerBlok(int dx, int dz, double d, BlockState zand, BlockState ring, BlockState roze) {
        if (d >= 9.0 && d < 9.9) {
            return ring;
        }
        // a pink guh face in the middle: round face, two ears, two dark eyes
        int fx = dx, fz = dz;
        if (fx * fx + fz * fz <= 5 || (Math.abs(fx) == 2 && (fz == -2 || fz == -3))) {
            if (fz == -1 && Math.abs(fx) == 1) {
                return Blocks.BROWN_TERRACOTTA.defaultBlockState();
            }
            return roze;
        }
        return zand;
    }

    private static void zuil(ServerLevel level, BlockPos voet, int hoog, BlockState bewerkt, BlockState gesneden, BlockState roze, BlockState top) {
        for (int y = 0; y < hoog; y++) {
            BlockState st = y == 0 || y == hoog - 1 ? bewerkt : gesneden;
            level.setBlock(voet.above(y), st, Block.UPDATE_CLIENTS);
        }
        level.setBlock(voet.above(hoog), roze, Block.UPDATE_CLIENTS);
        level.setBlock(voet.above(hoog + 1), top, Block.UPDATE_CLIENTS);
    }

    private static BlockState blok(String id, BlockState anders) {
        Identifier rl = Identifier.tryParse(id);
        if (rl == null) {
            return anders;
        }
        return BuiltInRegistries.BLOCK.getOptional(rl).map(Block::defaultBlockState).orElse(anders);
    }

    // =====================================================================================================================
    // the scoreboard (a text display above its pedestal in every built slot)
    // =====================================================================================================================

    /** Every built slot's board shows the current best times. */
    static void ververs(ServerLevel level) {
        RitmeData d = RitmeData.van(level);
        for (int s = 0; s < SLOTS; s++) {
            if (d.gebouwd[s] > 0) {
                bord(level, s);
            }
        }
    }

    static Component bordTekst(ServerLevel level) {
        RitmeData d = RitmeData.van(level);
        MutableComponent t = Component.translatable("gui.guhs.guhscape.ritme.bord.titel").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (RitmeNiveau n : RitmeNiveau.values()) {
            int b = d.beste[n.ordinal()];
            t.append(Component.literal("\n"));
            t.append(b > 0 ? Component.translatable("gui.guhs.guhscape.ritme.bord.regel", niveauNaam(n), tijd(b), d.naam[n.ordinal()]).withStyle(ChatFormatting.WHITE)
                    : Component.translatable("gui.guhs.guhscape.ritme.bord.leeg", niveauNaam(n)).withStyle(ChatFormatting.GRAY));
        }
        return t;
    }

    static void bord(ServerLevel level, int slot) {
        BlockPos m = midden(slot);
        BlockPos plek = m.offset(BORD[0], BORD_Y, BORD[1]);
        level.getChunk(plek);
        for (net.minecraft.world.entity.Display.TextDisplay oud : level.getEntitiesOfClass(net.minecraft.world.entity.Display.TextDisplay.class,
                new net.minecraft.world.phys.AABB(m).inflate(20), e -> e.entityTags().contains(BORD_TAG))) {
            oud.discard();
        }
        net.minecraft.world.entity.Display.TextDisplay bord = RitmeBord.maak(level, bordTekst(level));
        if (bord != null) {
            bord.snapTo(plek.getX() + 0.5, plek.getY() + 0.1, plek.getZ() + 0.5, 180f, 0f);
            bord.addTag(BORD_TAG);
            level.addFreshEntity(bord);
        }
    }

    /** Puts the player on this tile (the kern's way; in a game test, outside Guhscape, by hand). */
    static void zetSpeler(ServerPlayer p, BlockPos tile) {
        if (GsKern.zetOp(p, tile) || proefOorsprong == null) {
            return;
        }
        GsTick.stop(p);
        Vec3 pos = nl.juiced.guhs.feature.guhscape.kern.GsBeweging.stand(p.level(), tile);
        p.teleportTo(pos.x, pos.y, pos.z);
        nl.juiced.guhs.feature.guhscape.kern.GsBeweging.zet(p, tile);
    }

    /**
     * Game tests: a fight in slot 0 at {@link #proefOorsprong} (set it first), built there, with this song seed. The test drives it with
     * {@link #spelTick} (the server tick leaves it alone while {@link #proefOorsprong} is set); end it with {@link #proefEinde}.
     */
    public static Sessie proefSessie(ServerLevel level, ServerPlayer p, RitmeNiveau n, long seed) {
        bouw(level, 0);
        Sessie s = new Sessie(p.getUUID(), 0, n, start(0), GsGevecht.maxHp(p));
        SESSIES.put(p.getUUID(), s);
        zaad = seed;
        opnieuw(level, s, p);
        zaad = -1;
        return s;
    }

    public static void proefEinde(ServerPlayer p, Sessie s) {
        stop(p, s, false);
        if (s.mika != null) {
            s.mika.discard();
        }
        proefOorsprong = null;
    }

    /** For the game tests: every running fight. */
    public static List<Sessie> sessies() {
        return new ArrayList<>(SESSIES.values());
    }
}
