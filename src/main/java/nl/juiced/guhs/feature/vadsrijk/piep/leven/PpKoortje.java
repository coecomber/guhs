package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.blub.BlubGeluid;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.RitmeSpel;

/**
 * The Blub-koortje in the Zangkom: a little rhythm game, once for the book ({@code pp:koortje_klaar}), again whenever you like. Zangmeester
 * Bubbelbas asks you onto the stage: first you stand on the conductor's spot in the middle of the choir (a lilac ring marks it), then he
 * counts in; then {@value #MAAT} beats of the Blub lullaby (the tune of the Koorkom's Dirigent). The choir is five Blubs with one note each
 * (do..sol). The Blub whose turn it is glows (outline + sparkles, only for you) exactly as long as you may tap it; tap it while it glows:
 * on the tick 2 points (perfect), a bit off 1, the wrong Blub or nothing 0. At {@value #GENOEG} points or more the whole choir sings along
 * (the Blub's own song) and it is done for good; below that: try again. Every player plays his own game (only he hears and sees it).
 * <p>
 * 1.12.1 (the user: "ik snap helemaal niks van het Blub-koortje"): the five Blubs stand eight blocks apart, a normal arm reaches three,
 * so from no spot could you tap them all and a click out of reach did nothing at all; the game started at Bubbelbas, ten blocks away;
 * every sound was on the Jukebox slider; the glow was a few specks of dust (and the first Blub never glowed); feedback vanished at the
 * next beat. Now: the conductor's spot, a longer arm while you play, a real glow, sounds on the Players slider and an overlay that says
 * whom to tap and how that went.
 */
public final class PpKoortje {
    /** The tune: notes 0-4 (do-sol), one per beat. */
    static final int[] WIJS = {0, 2, 4, 2, 0, 2, 4, 4, 3, 2, 1, 2, 0, 1, 2, 0};
    public static final int MAAT = WIJS.length, MAX = MAAT * 2, GENOEG = 10;
    /** Ticks per beat, the count-in (beats), how far a click may be off. */
    static final int TEL = 18, AFTEL = 4, RAAK_GOED = 8, RAAK_PERFECT = 3;
    static final double VER = 24;
    /** How close (horizontally) to the conductor's spot the count-in starts; how long the choir waits for you to get there (ticks). */
    static final double OP_PLEK = 1.5;
    static final int WACHT_MAX = 20 * 90;
    /** While you play your arm is this much longer for entities: from the conductor's spot every Blub is in reach (Do and Sol: ~4). */
    static final double EXTRA_REIK = 3.5;
    static final Identifier REIK = Guhs.id("pp_koortje_reik");
    /** How long a "perfect!" / "oeps" stays in front of the overlay (ticks). */
    static final int MELD_TICKS = 16;
    static final int[] HALVE_TONEN = {0, 2, 4, 5, 7};
    static final int[] KLEUR = {0xF4A6C8, 0xFFE38A, 0x8FE3E8, 0xC7A6F0, 0x8FB8F4};
    static final int LILA = 0xC7A6F0;
    static final String K = PpHaken.Z + "koor.";

    private static final Map<UUID, PpKoortje> LOPEND = new ConcurrentHashMap<>();

    /** (z8) The game itself: the same rhythm game as the dragon's burp in the Drakenpension. */
    private final RitmeSpel spel = new RitmeSpel(WIJS, TEL, AFTEL, RAAK_GOED, RAAK_PERFECT);
    /** On the conductor's spot once: from then on the count-in and the song run. */
    private boolean opPlek;
    private int wacht;
    /** The choir Blub (note) that glows for this player now, -1 = none. */
    private int gloeit = -1;
    private Component melding;
    private int meldingTot;

    private PpKoortje() {
    }

    public static boolean bezig(ServerPlayer p) {
        return LOPEND.containsKey(p.getUUID());
    }

    /** The extra choice at Zangmeester Bubbelbas. */
    public static void begin(ServerPlayer p) {
        PpKoortje oud = LOPEND.put(p.getUUID(), new PpKoortje());
        if (oud != null && p.level() instanceof ServerLevel sl) {
            oud.gloei(p, sl, -1);
        }
        for (int r = 1; r <= 3; r++) {
            p.sendSystemMessage(Component.translatable(K + "uitleg." + r, GENOEG, MAX).withStyle(r == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.WHITE));
        }
        reik(p, true);
        geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1.2f);
    }

    static void vergeet(UUID id) {
        LOPEND.remove(id);
    }

    /** Stops this player's game without a word (a reset); his arm gets its normal length back. */
    static void stop(ServerPlayer p) {
        PpKoortje k = LOPEND.remove(p.getUUID());
        if (k != null && p.level() instanceof ServerLevel sl) {
            k.gloei(p, sl, -1);
        }
        reik(p, false);
    }

    static void tick(ServerLevel sl) {
        if (LOPEND.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, PpKoortje> e : LOPEND.entrySet()) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
            if (p == null) {
                LOPEND.remove(e.getKey());
            } else if (p.level() != sl || p.distanceToSqr(Vec3.atCenterOf(PpLevenPlekken.poi("pp_zangkom"))) > VER * VER) {
                stop(p);
                p.sendOverlayMessage(Component.translatable(K + "gestopt").withStyle(ChatFormatting.GRAY));
            } else {
                e.getValue().stap(p, sl);
            }
        }
    }

    /** (tests) one tick of this player's game, without the distance check. */
    static void stapVoorTest(ServerPlayer p, ServerLevel sl) {
        PpKoortje k = LOPEND.get(p.getUUID());
        if (k != null) {
            k.stap(p, sl);
        }
    }

    /** (tests) the note (0-4) of the beat that is exactly now, -1 = none. */
    static int nuNoot(ServerPlayer p) {
        PpKoortje k = LOPEND.get(p.getUUID());
        int i = k == null ? -1 : k.spel.beat();
        return i < 0 ? -1 : WIJS[i];
    }

    /** (tests) the note of the Blub that glows for this player now, -1 = none. */
    static int gloeitVoorTest(ServerPlayer p) {
        PpKoortje k = LOPEND.get(p.getUUID());
        return k == null ? -1 : k.gloeit;
    }

    /** (tests) on the conductor's spot yet (the count-in runs)? */
    static boolean opPlekVoorTest(ServerPlayer p) {
        PpKoortje k = LOPEND.get(p.getUUID());
        return k != null && k.opPlek;
    }

    /** The conductor's spot: on the stage, in the middle of the five choir Blubs. */
    static Vec3 dirigeerplek() {
        double x = 0, y = 0, z = 0;
        for (String id : PpNpcs.KOOR) {
            Vec3 v = Vec3.atBottomCenterOf(PpLevenPlekken.NPC.get(id));
            x += v.x;
            y += v.y;
            z += v.z;
        }
        int n = PpNpcs.KOOR.size();
        return Vec3.atBottomCenterOf(BlockPos.containing(x / n, y / n, z / n));
    }

    private void stap(ServerPlayer p, ServerLevel sl) {
        if (meldingTot > 0) {
            meldingTot--;
        }
        if (!opPlek) {
            Vec3 d = dirigeerplek();
            double dx = p.getX() - d.x, dz = p.getZ() - d.z;
            if (dx * dx + dz * dz > OP_PLEK * OP_PLEK || Math.abs(p.getY() - d.y) > 1.5) {
                if (++wacht > WACHT_MAX) {
                    stop(p);
                    p.sendSystemMessage(Component.translatable(K + "wachtte").withStyle(ChatFormatting.GRAY));
                    return;
                }
                if (p.tickCount % 4 == 0) {
                    kring(p, sl, d);
                }
                if (p.tickCount % 10 == 0) {
                    p.sendOverlayMessage(Component.translatable(K + "opstellen").withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                return;
            }
            opPlek = true;   // (the count-in starts now)
            geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1.6f);
        }
        RitmeSpel.Oordeel o = spel.stap();
        // the Blub of the beat whose window is open glows: exactly as long as a tap on it counts (the first one already during the count-in)
        int i = raam();
        gloei(p, sl, i >= 0 ? WIJS[i] : -1);
        if (i >= 0 && p.tickCount % 3 == 0) {
            stof(p, sl, WIJS[i]);
        }
        if (spel.aftelTel() > 0) {
            geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.9f, 1.4f);
        } else if (spel.beat() >= 0) {
            geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.7f, 1.8f);
        }
        if (o == RitmeSpel.Oordeel.GEMIST) {
            int m = Math.max(0, Math.min(MAAT - 1, (spel.na() - RAAK_GOED - 1) / TEL));
            geluid(p, SoundEvents.NOTE_BLOCK_BASS, 0.6f, 0.6f);
            meld(Component.translatable(K + "gemist", naam(WIJS[m])).withStyle(ChatFormatting.GRAY));
        }
        if (spel.voorbij()) {
            einde(p, sl);
            return;
        }
        if (p.tickCount % 2 == 0 || o != RitmeSpel.Oordeel.NIETS) {
            toon(p);
        }
    }

    /** The beat you may tap now (its window is open and it was not played yet), -1 = none. */
    private int raam() {
        int i = spel.komend();
        return spel.open(i) && Math.abs(spel.na() - i * TEL) <= RAAK_GOED ? i : -1;
    }

    /** A click on a choir Blub: true = it was part of the game (no chatter). */
    static boolean klik(ServerPlayer p, RijkGuh g) {
        PpKoortje k = LOPEND.get(p.getUUID());
        if (k == null) {
            return false;
        }
        k.raak(p, PpNpcs.KOOR.indexOf(g.npcId()));
        return true;
    }

    void raak(ServerPlayer p, int noot) {
        if (!opPlek) {
            p.sendOverlayMessage(Component.translatable(K + "opstellen").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        RitmeSpel.Oordeel o = spel.raak(noot);
        if (o == RitmeSpel.Oordeel.NIETS) {
            // (between the beats nothing is lost, the Blubs forgive: but say what to wait for)
            meld(Component.translatable(K + "wacht").withStyle(ChatFormatting.YELLOW));
            toon(p);
            return;
        }
        int i = spel.laatsteRaak();
        if (o == RitmeSpel.Oordeel.FOUT) {
            geluid(p, Holder.direct(BlubGeluid.SCHRIK.get()), 0.6f, 1f);
            meld(Component.translatable(K + "fout", naam(Math.max(0, noot)), naam(WIJS[i])).withStyle(ChatFormatting.RED));
            toon(p);
            return;
        }
        float toonhoogte = 0.75f * (float) Math.pow(2, HALVE_TONEN[Math.max(0, noot)] / 12.0);
        geluid(p, SoundEvents.NOTE_BLOCK_BELL, 0.9f, toonhoogte);
        geluid(p, Holder.direct(BlubGeluid.BLIJ.get()), 0.5f, 0.9f + noot * 0.08f);
        int naast = spel.na() - i * TEL;
        meld(o == RitmeSpel.Oordeel.PERFECT ? Component.translatable(K + "perfect").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                : Component.translatable(K + (naast < 0 ? "goed.vroeg" : "goed.laat")).withStyle(ChatFormatting.GREEN));
        if (p.level() instanceof ServerLevel sl) {
            Vec3 v = plek(sl, noot);
            sl.sendParticles(p, ParticleTypes.NOTE, true, false, v.x, v.y + 1.4, v.z, 0, noot / 24.0 * 4, 0, 0, 1);
            if (o == RitmeSpel.Oordeel.PERFECT) {
                sl.sendParticles(p, ParticleTypes.END_ROD, true, false, v.x, v.y + 1.2, v.z, 6, 0.25, 0.25, 0.25, 0.04);
            }
            gloei(p, sl, -1);   // (done: it stops glowing right away)
        }
        toon(p);
    }

    private void meld(Component c) {
        melding = c;
        meldingTot = MELD_TICKS;
    }

    /** The overlay: how your last tap went, whom to tap now (or who is next), your points against what you need, the beat. */
    private void toon(ServerPlayer p) {
        MutableComponent c = Component.empty();
        if (meldingTot > 0 && melding != null) {
            c.append(melding).append(Component.literal("   "));
        }
        int i = raam();
        if (i >= 0) {
            c.append(Component.translatable(K + "nu", naam(WIJS[i]).withStyle(ChatFormatting.BOLD)).withStyle(ChatFormatting.WHITE));
        } else if (spel.telt()) {
            c.append(Component.translatable(K + "aftellen", Math.max(1, (-spel.na() + TEL - 1) / TEL)).withStyle(ChatFormatting.GOLD));
        } else {
            int v = spel.komend();   // (the beat of now when it was tapped already, else the coming one)
            v = spel.open(v) ? v : v + 1;
            if (v < MAAT) {
                c.append(Component.translatable(K + "straks", naam(WIJS[v])).withStyle(ChatFormatting.GRAY));
            }
        }
        int punten = spel.punten();
        c.append(Component.literal("   "));
        c.append(Component.translatable(K + "punten", punten, GENOEG).withStyle(punten >= GENOEG ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        int beat = Math.min(MAAT, Math.max(0, spel.komend()) + 1);
        c.append(Component.literal("   ♪ " + (spel.telt() ? 0 : beat) + "/" + MAAT).withStyle(ChatFormatting.DARK_GRAY));
        p.sendOverlayMessage(c);
    }

    private static MutableComponent naam(int noot) {
        return Component.translatable("vadsrijk.npc.naam." + PpNpcs.KOOR.get(noot)).withColor(KLEUR[noot]);
    }

    private static Vec3 plek(ServerLevel sl, int noot) {
        String id = PpNpcs.KOOR.get(noot);
        RijkGuh g = Npcs.levend(sl, id);
        return g != null ? g.position() : Vec3.atBottomCenterOf(PpLevenPlekken.NPC.get(id));
    }

    /** Makes this note's Blub glow for this player (and the one before stop); sent again now and then (its own flag changes reset it). */
    private void gloei(ServerPlayer p, ServerLevel sl, int noot) {
        if (gloeit >= 0 && gloeit != noot) {
            RijkGuh g = Npcs.levend(sl, PpNpcs.KOOR.get(gloeit));
            if (g != null) {
                g.gloeiVoor(p, false);
            }
        }
        if (noot >= 0 && (noot != gloeit || p.tickCount % 10 == 0)) {
            RijkGuh g = Npcs.levend(sl, PpNpcs.KOOR.get(noot));
            if (g != null) {
                g.gloeiVoor(p, true);
            }
        }
        gloeit = noot;
    }

    /** Sparkles in the Blub's own colour round the one that glows. */
    private static void stof(ServerPlayer p, ServerLevel sl, int noot) {
        Vec3 v = plek(sl, noot);
        ParticleOptions stof = new DustParticleOptions(KLEUR[noot], 1.6f);
        sl.sendParticles(p, stof, true, false, v.x, v.y + 1.1, v.z, 6, 0.3, 0.25, 0.3, 0);
        sl.sendParticles(p, ParticleTypes.END_ROD, true, false, v.x, v.y + 1.6, v.z, 1, 0.1, 0.1, 0.1, 0.01);
    }

    /** The lilac ring on the conductor's spot (only for you), with a note above it. */
    private static void kring(ServerPlayer p, ServerLevel sl, Vec3 d) {
        ParticleOptions stof = new DustParticleOptions(LILA, 1.4f);
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6 + p.tickCount * 0.05;
            sl.sendParticles(p, stof, true, false, d.x + Math.cos(a) * 0.7, d.y + 0.15, d.z + Math.sin(a) * 0.7, 1, 0, 0, 0, 0);
        }
        if (p.tickCount % 12 == 0) {
            sl.sendParticles(p, ParticleTypes.NOTE, true, false, d.x, d.y + 1.2, d.z, 0, 0.75, 0, 0, 1);
        }
    }

    /** While you play: a longer arm for entities, so every choir Blub is in reach from the conductor's spot. */
    private static void reik(ServerPlayer p, boolean aan) {
        AttributeInstance a = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (a == null) {
            return;
        }
        a.removeModifier(REIK);
        if (aan) {
            a.addTransientModifier(new AttributeModifier(REIK, EXTRA_REIK, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** 0-3 stars. */
    static int sterren(int punten) {
        return punten >= 28 ? 3 : punten >= 20 ? 2 : punten >= GENOEG ? 1 : 0;
    }

    private void einde(ServerPlayer p, ServerLevel sl) {
        stop(p);
        int punten = spel.punten(), s = sterren(punten);
        p.sendSystemMessage(Component.translatable(K + "einde." + s, punten, MAX, spel.besteReeks()).withStyle(s > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        p.sendOverlayMessage(Component.translatable(K + "punten", punten, GENOEG).withStyle(s > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        if (s == 0) {
            p.sendSystemMessage(Component.translatable(K + "einde.nodig", GENOEG).withStyle(ChatFormatting.WHITE));
            geluid(p, Holder.direct(BlubGeluid.SCHRIK.get()), 0.7f, 1f);
            return;
        }
        geluid(p, Holder.direct(BlubGeluid.LIEDJE.get()), 1f, 1f);   // (the whole choir sings the Blub's own song)
        for (int n = 0; n < PpNpcs.KOOR.size(); n++) {
            Vec3 v = plek(sl, n);
            sl.sendParticles(p, ParticleTypes.HEART, true, false, v.x, v.y + 1.3, v.z, 3, 0.3, 0.2, 0.3, 0);
            sl.sendParticles(p, ParticleTypes.NOTE, true, false, v.x, v.y + 1.6, v.z, 2, 0.3, 0.2, 0.3, 1);
        }
        boolean eerste = !PpHaken.meldGedaan(p, "koortje_klaar");
        if (eerste) {
            RijkScenes.titel(p, Component.translatable(K + "titel").withStyle(ChatFormatting.LIGHT_PURPLE), Component.translatable(K + "titel.onder"), 80, 0xC7A6F0);
            nl.juiced.guhs.quest.GuhAdvancements.grant(p, "vr_pp_koortje");
        }
        NpcApi.meld(p, "pp", "koortje_klaar");
    }

    /** On the Players slider (1.12.1: was Jukebox/Note Blocks, which many players have turned down: then the beat was silent). */
    private static void geluid(ServerPlayer p, Holder<SoundEvent> s, float volume, float toon) {
        p.connection.send(new ClientboundSoundPacket(s, SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }
}
