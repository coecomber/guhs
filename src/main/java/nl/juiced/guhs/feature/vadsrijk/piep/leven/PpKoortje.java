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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.blub.BlubGeluid;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * The Blub-koortje in the Zangkom: a little rhythm game, once for the book ({@code pp:koortje_klaar}), again whenever you like. Zangmeester
 * Bubbelbas counts in; then {@value #MAAT} beats of the Blub lullaby (the tune of the Koorkom's Dirigent). The choir is five Blubs with
 * one note each (do..sol). The Blub whose turn it is lights up half a beat before; click it on the beat: perfect 2 points, a bit off 1,
 * the wrong Blub or too late 0. At {@value #GENOEG} points or more the whole choir sings along (the Blub's own song) and it is done for
 * good; below that: try again. Every player plays his own game (only he hears and sees it); nothing to unlock.
 */
public final class PpKoortje {
    /** The tune: notes 0-4 (do-sol), one per beat. */
    static final int[] WIJS = {0, 2, 4, 2, 0, 2, 4, 4, 3, 2, 1, 2, 0, 1, 2, 0};
    public static final int MAAT = WIJS.length, MAX = MAAT * 2, GENOEG = 10;
    /** Ticks per beat, the count-in (beats), how far a click may be off. */
    static final int TEL = 18, AFTEL = 4, RAAK_GOED = 8, RAAK_PERFECT = 3;
    static final double VER = 24;
    static final int[] HALVE_TONEN = {0, 2, 4, 5, 7};
    static final int[] KLEUR = {0xF4A6C8, 0xFFE38A, 0x8FE3E8, 0xC7A6F0, 0x8FB8F4};
    static final String K = PpHaken.Z + "koor.";

    private static final Map<UUID, PpKoortje> LOPEND = new ConcurrentHashMap<>();

    private final int[] oordeel = new int[MAAT];   // 0 = not yet, 1 = missed, 2 = good, 3 = perfect
    private int tik, punten, reeks, besteReeks;

    private PpKoortje() {
    }

    public static boolean bezig(ServerPlayer p) {
        return LOPEND.containsKey(p.getUUID());
    }

    /** The extra choice at Zangmeester Bubbelbas. */
    public static void begin(ServerPlayer p) {
        LOPEND.put(p.getUUID(), new PpKoortje());
        p.sendSystemMessage(Component.translatable(K + "uitleg").withStyle(ChatFormatting.LIGHT_PURPLE));
        geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1.2f);
    }

    static void vergeet(UUID id) {
        LOPEND.remove(id);
    }

    static void tick(ServerLevel sl) {
        if (LOPEND.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, PpKoortje> e : LOPEND.entrySet()) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
            if (p == null || p.level() != sl || p.distanceToSqr(Vec3.atCenterOf(PpLevenPlekken.poi("pp_zangkom"))) > VER * VER) {
                LOPEND.remove(e.getKey());
                if (p != null) {
                    p.sendOverlayMessage(Component.translatable(K + "gestopt").withStyle(ChatFormatting.GRAY));
                }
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
        int na = k == null ? -1 : k.tik - AFTEL * TEL;
        return na >= 0 && na % TEL == 0 && na / TEL < MAAT ? WIJS[na / TEL] : -1;
    }

    private void stap(ServerPlayer p, ServerLevel sl) {
        tik++;
        int na = tik - AFTEL * TEL;
        if (na < 0) {
            if (-na % TEL == 0) {
                geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.9f, 1.4f);
                p.sendOverlayMessage(Component.translatable(K + "aftellen", -na / TEL).withStyle(ChatFormatting.GOLD));
            }
            return;
        }
        // the Blub of the coming beat lights up from half a beat before (the first one already during the count-in's last beat)
        int volgende = Math.min(MAAT - 1, (na + TEL / 2) / TEL);
        if (oordeel[volgende] == 0 && tik % 3 == 0) {
            gloei(p, sl, WIJS[volgende]);
        }
        if (na % TEL == 0 && na / TEL < MAAT) {
            geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.3f, 1.8f);
            toon(p, na / TEL);
        }
        for (int i = 0; i < MAAT; i++) {
            if (oordeel[i] == 0 && na > i * TEL + RAAK_GOED) {
                oordeel[i] = 1;
                reeks = 0;
                geluid(p, SoundEvents.NOTE_BLOCK_BASS, 0.5f, 0.6f);
            }
        }
        if (na > (MAAT - 1) * TEL + RAAK_GOED) {
            einde(p, sl);
        }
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
        int na = tik - AFTEL * TEL, i = Math.round(na / (float) TEL);
        if (i < 0 || i >= MAAT || oordeel[i] != 0 || Math.abs(na - i * TEL) > RAAK_GOED) {
            return;   // (between the beats: nothing happens, the Blubs forgive)
        }
        float toonhoogte = 0.75f * (float) Math.pow(2, HALVE_TONEN[Math.max(0, noot)] / 12.0);
        if (WIJS[i] != noot) {
            oordeel[i] = 1;
            reeks = 0;
            geluid(p, Holder.direct(BlubGeluid.SCHRIK.get()), 0.6f, 1f);
            p.sendOverlayMessage(Component.translatable(K + "verkeerd", naam(WIJS[i])).withStyle(ChatFormatting.GRAY));
            return;
        }
        int pt = Math.abs(na - i * TEL) <= RAAK_PERFECT ? 2 : 1;
        oordeel[i] = 1 + pt;
        punten += pt;
        besteReeks = Math.max(besteReeks, ++reeks);
        geluid(p, SoundEvents.NOTE_BLOCK_BELL, 0.9f, toonhoogte);
        geluid(p, Holder.direct(BlubGeluid.BLIJ.get()), 0.5f, 0.9f + noot * 0.08f);
        if (p.level() instanceof ServerLevel sl) {
            Vec3 v = plek(sl, noot);
            sl.sendParticles(p, ParticleTypes.NOTE, false, false, v.x, v.y + 1.4, v.z, 0, noot / 24.0 * 4, 0, 0, 1);
            if (pt == 2) {
                sl.sendParticles(p, ParticleTypes.END_ROD, false, false, v.x, v.y + 1.2, v.z, 4, 0.2, 0.2, 0.2, 0.03);
            }
        }
    }

    /** Which note now, the streak, and what comes next. */
    private void toon(ServerPlayer p, int i) {
        MutableComponent c = Component.literal("♪ ").append(naam(WIJS[i]));
        if (i + 1 < MAAT) {
            c.append(Component.literal("  →  ").withStyle(ChatFormatting.GRAY)).append(naam(WIJS[i + 1]));
        }
        p.sendOverlayMessage(c.append(Component.literal("   " + (i + 1) + "/" + MAAT + (reeks > 1 ? "  x" + reeks : "")).withStyle(ChatFormatting.GRAY)));
    }

    private static MutableComponent naam(int noot) {
        return Component.translatable("vadsrijk.npc.naam." + PpNpcs.KOOR.get(noot)).withColor(KLEUR[noot]);
    }

    private static Vec3 plek(ServerLevel sl, int noot) {
        String id = PpNpcs.KOOR.get(noot);
        RijkGuh g = Npcs.levend(sl, id);
        return g != null ? g.position() : Vec3.atBottomCenterOf(PpLevenPlekken.NPC.get(id));
    }

    private static void gloei(ServerPlayer p, ServerLevel sl, int noot) {
        Vec3 v = plek(sl, noot);
        ParticleOptions stof = new DustParticleOptions(KLEUR[noot], 1.6f);
        sl.sendParticles(p, stof, true, false, v.x, v.y + 1.3, v.z, 6, 0.25, 0.2, 0.25, 0);
        sl.sendParticles(p, ParticleTypes.END_ROD, true, false, v.x, v.y + 1.7, v.z, 1, 0.1, 0.1, 0.1, 0.01);
    }

    /** 0-3 stars. */
    static int sterren(int punten) {
        return punten >= 28 ? 3 : punten >= 20 ? 2 : punten >= GENOEG ? 1 : 0;
    }

    private void einde(ServerPlayer p, ServerLevel sl) {
        LOPEND.remove(p.getUUID());
        int s = sterren(punten);
        p.sendSystemMessage(Component.translatable(K + "einde." + s, punten, MAX, besteReeks).withStyle(s > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        if (s == 0) {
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

    private static void geluid(ServerPlayer p, Holder<SoundEvent> s, float volume, float toon) {
        p.connection.send(new ClientboundSoundPacket(s, SoundSource.RECORDS, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }
}
