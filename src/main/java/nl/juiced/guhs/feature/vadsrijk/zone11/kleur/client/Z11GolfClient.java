package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Golf;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11TintBlok;

/**
 * Zone 11 kleur, client: the recolour wave (BOUWPLAN11 4.3). Only chunk sections that hold tint blocks of the wave's ring are rebuilt, each when
 * the front reaches its near edge and again when it has passed its far edge (a queue by distance, at most {@link #PER_FRAME} sections per
 * frame); the tint decides per block from {@link Z11Kleur.Client#vrijOp}. On the front, only near the camera: one strip of pink petals and dust
 * (no particles over the whole land). Fallback (the {@code keizerrijkGolf} option off, sneaking to skip, or a slow frame rate): a short white
 * flash with "De vads komt terug..." for one second, then everything at once.
 * <p>Also {@link #herteken}: a ring turned on / off without a wave (joining, a dev command): only the sections with that ring's tint blocks.
 */
final class Z11GolfClient {
    static final int PER_FRAME = 8;
    private static final int ROZE = 0xFF8FC8, LICHTROZE = 0xFFC8E4, WIT = 0xFFF4FA;
    private static final RandomSource R = RandomSource.create();

    /** A section with tint blocks of the ring, its distance range to the start, and how far it is done (0 none, 1 near, 2 all). */
    private static final class Sectie {
        final int cx, sy, cz;
        final double dmin, dmax;
        int klaar;

        Sectie(int cx, int sy, int cz, double dmin, double dmax) {
            this.cx = cx;
            this.sy = sy;
            this.cz = cz;
            this.dmin = dmin;
            this.dmax = dmax;
        }
    }

    @Nullable
    private static Z11Golf golf;
    private static double t;
    private static long laatsteNano;
    private static final List<Sectie> SECTIES = new ArrayList<>();
    private static final ArrayDeque<long[]> RIJ = new ArrayDeque<>();
    /** The fallback flash: ticks left (0 = none). */
    private static int flits;
    private static int traagFrames, frames;
    private static boolean geklonken;

    private Z11GolfClient() {
    }

    // ---- start / stop -----------------------------------------------------------------------------------------------------------------
    static void start(Z11Golf g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        golf = g;
        t = 0;
        laatsteNano = System.nanoTime();
        traagFrames = 0;
        frames = 0;
        geklonken = false;
        Z11Kleur.Client.golf(g, 0);
        SECTIES.clear();
        RIJ.clear();
        zoek(mc, g.ring());
        // every section of the ring goes grey first (it may have been drawn freed: a replayed wave)
        for (Sectie s : SECTIES) {
            RIJ.add(new long[] {s.cx, s.sy, s.cz});
        }
        if (Z11KleurConfig.kort()) {
            kort();
        }
    }

    /** The fallback: white flash, then the whole ring at once. */
    static void kort() {
        if (golf == null) {
            return;
        }
        int ring = golf.ring();
        golf = null;
        Z11Kleur.Client.golf(null, 0);
        SECTIES.clear();
        RIJ.clear();
        flits = 30;
        herteken(Z11Kleur.ringBit(ring));
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.3f);
        }
    }

    static void stop() {
        golf = null;
        Z11Kleur.Client.golf(null, 0);
        SECTIES.clear();
        RIJ.clear();
        flits = 0;
    }

    static boolean loopt() {
        return golf != null;
    }

    // ---- which sections -------------------------------------------------------------------------------------------------------------
    private static boolean heeftRing(LevelChunkSection sec, int ringMasker) {
        return !sec.hasOnlyAir() && sec.maybeHas((BlockState st) -> st.getBlock() instanceof Z11TintBlok.Tint && (ringMasker & Z11Kleur.ringBit(Z11TintBlok.ring(st))) != 0);
    }

    /** Collects the loaded sections that hold tint blocks of the ring, with their distance range to the wave's start. */
    private static void zoek(Minecraft mc, int ring) {
        ClientLevel l = mc.level;
        int view = mc.options.getEffectiveRenderDistance() + 1;
        int pcx = mc.player.chunkPosition().x(), pcz = mc.player.chunkPosition().z();
        int masker = Z11Kleur.ringBit(ring);
        for (int cx = pcx - view; cx <= pcx + view; cx++) {
            for (int cz = pcz - view; cz <= pcz + view; cz++) {
                LevelChunk c = l.getChunkSource().getChunk(cx, cz, false);
                if (c != null) {
                    voegToe(c, masker);
                }
            }
        }
    }

    private static void voegToe(LevelChunk c, int masker) {
        Z11Golf g = golf;
        if (g == null) {
            return;
        }
        LevelChunkSection[] secs = c.getSections();
        int cx = c.getPos().x(), cz = c.getPos().z();
        double x0 = cx * 16 - g.ox(), x1 = x0 + 16, z0 = cz * 16 - g.oz(), z1 = z0 + 16;
        double nx = x0 > 0 ? x0 : x1 < 0 ? -x1 : 0, nz = z0 > 0 ? z0 : z1 < 0 ? -z1 : 0;
        double fx = Math.max(Math.abs(x0), Math.abs(x1)), fz = Math.max(Math.abs(z0), Math.abs(z1));
        double dmin = Math.sqrt(nx * nx + nz * nz), dmax = Math.sqrt(fx * fx + fz * fz);
        for (int i = 0; i < secs.length; i++) {
            if (heeftRing(secs[i], masker)) {
                SECTIES.add(new Sectie(cx, c.getSectionYFromSectionIndex(i), cz, dmin, dmax));
            }
        }
    }

    /** A chunk arrived during the wave: its sections join (its first mesh already reads the front). */
    static void geladen(LevelChunk c) {
        if (golf != null) {
            int n = SECTIES.size();
            voegToe(c, Z11Kleur.ringBit(golf.ring()));
            for (int i = n; i < SECTIES.size(); i++) {
                Sectie s = SECTIES.get(i);
                double r = golf.straal(t);
                s.klaar = r >= s.dmax ? 2 : r >= s.dmin ? 1 : 0;
            }
        }
    }

    /** Rebuilds every loaded section with tint blocks of these rings (bit mask, {@link Z11Kleur#ringBit}). */
    static void herteken(int ringMasker) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || mc.player == null || mc.levelRenderer == null || (ringMasker & Z11Kleur.RINGEN) == 0) {
            return;
        }
        int view = mc.options.getEffectiveRenderDistance() + 1;
        int pcx = mc.player.chunkPosition().x(), pcz = mc.player.chunkPosition().z();
        for (int cx = pcx - view; cx <= pcx + view; cx++) {
            for (int cz = pcz - view; cz <= pcz + view; cz++) {
                LevelChunk c = l.getChunkSource().getChunk(cx, cz, false);
                if (c == null) {
                    continue;
                }
                LevelChunkSection[] secs = c.getSections();
                for (int i = 0; i < secs.length; i++) {
                    if (heeftRing(secs[i], ringMasker)) {
                        mc.levelRenderer.setSectionDirty(cx, c.getSectionYFromSectionIndex(i), cz);
                    }
                }
            }
        }
    }

    // ---- per frame / tick -------------------------------------------------------------------------------------------------------------
    /** Per frame: the wave's clock (smooth, in ticks) and up to {@link #PER_FRAME} sections rebuilt. */
    static void frame() {
        Minecraft mc = Minecraft.getInstance();
        Z11Golf g = golf;
        long nu = System.nanoTime();
        double dt = (nu - laatsteNano) / 5e7;   // (50 ms = one tick)
        laatsteNano = nu;
        if (g == null || mc.level == null || mc.levelRenderer == null) {
            return;
        }
        if (!mc.isPaused()) {
            t += Math.min(dt, 4);
            // a weak pc: the first 2 s at under ~20 fps -> the short way
            if (++frames < 120 && t < 40 && dt > 2.6) {
                traagFrames++;
            }
            if (t >= 40 && t < 41 && traagFrames > frames / 2) {
                kort();
                return;
            }
        }
        Z11Kleur.Client.golfT(t);
        double r = g.straal(t);
        for (Sectie s : SECTIES) {
            if (s.klaar < 2 && r >= s.dmax) {
                s.klaar = 2;
                RIJ.add(new long[] {s.cx, s.sy, s.cz});
            } else if (s.klaar < 1 && r >= s.dmin) {
                s.klaar = 1;
                RIJ.add(new long[] {s.cx, s.sy, s.cz});
            }
        }
        for (int i = 0; i < PER_FRAME && !RIJ.isEmpty(); i++) {
            long[] s = RIJ.poll();
            mc.levelRenderer.setSectionDirty((int) s[0], (int) s[1], (int) s[2]);
        }
        if (t >= Z11Golf.DUUR + 5 && RIJ.isEmpty()) {
            golf = null;
            Z11Kleur.Client.golf(null, 0);
            SECTIES.clear();
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (flits > 0) {
            flits--;
        }
        Z11Golf g = golf;
        if (g == null || mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        // skip: sneak (not in the first second: a sneak that may still be held)
        InputConstants.Key k = mc.options.keyShift.getKey();
        if (t > 20 && k.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), k.getValue()) && mc.screen == null) {
            kort();
            return;
        }
        double r = g.straal(t);
        bloesemstrook(mc, g, r);
        Vec3 p = mc.player.position();
        double d = Math.hypot(p.x - g.ox(), p.z - g.oz());
        if (!geklonken && r >= d) {
            geklonken = true;
            mc.level.playLocalSound(p.x, p.y, p.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 1.2f, 1.2f, false);
            mc.level.playLocalSound(p.x, p.y, p.z, SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 0.7f, 1.6f, false);
            mc.level.playLocalSound(p.x, p.y, p.z, nl.juiced.guhs.registry.ModSounds.GUH_HAPPY.get(), SoundSource.AMBIENT, 1f, 1.1f, false);
        }
    }

    /** The front near the camera: pink dust rising, cherry petals, a few sparkles (one emitter that follows the camera). */
    private static void bloesemstrook(Minecraft mc, Z11Golf g, double r) {
        ClientLevel lvl = mc.level;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        double cx = cam.x - g.ox(), cz = cam.z - g.oz(), dc = Math.sqrt(cx * cx + cz * cz);
        double bereik = 110;
        if (r < 1 || r > g.rMax() || Math.abs(dc - r) > bereik) {
            return;
        }
        double hoek = Math.atan2(cz, cx), breed = Math.min(Math.PI, bereik / Math.max(r, 1) * 1.2);
        for (int i = 0; i < 60; i++) {
            double a = hoek + (R.nextDouble() * 2 - 1) * breed;
            double x = g.ox() + Math.cos(a) * (r + (R.nextDouble() - 0.7) * 3), z = g.oz() + Math.sin(a) * (r + (R.nextDouble() - 0.7) * 3);
            double ddx = x - cam.x, ddz = z - cam.z;
            if (ddx * ddx + ddz * ddz > bereik * bereik) {
                continue;
            }
            int y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            if (y <= lvl.getMinY() + 1) {
                continue;
            }
            double hy = y + R.nextDouble() * 3.5;
            double vx = Math.cos(a) * 0.08, vz = Math.sin(a) * 0.08;
            int kl = R.nextInt(3) == 0 ? LICHTROZE : R.nextInt(5) == 0 ? WIT : ROZE;
            lvl.addAlwaysVisibleParticle(new DustParticleOptions(kl, 2.2f + R.nextFloat() * 1.2f), true, x, hy, z, vx, 0.05, vz);
            if (R.nextInt(2) == 0) {
                lvl.addAlwaysVisibleParticle(ParticleTypes.CHERRY_LEAVES, true, x, hy + 1.2, z, vx, 0.02, vz);
            }
            if (R.nextInt(12) == 0) {
                lvl.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, x, y + 3 + R.nextDouble() * 2, z, vx * 0.5, 0.04, vz * 0.5);
            }
        }
    }

    /** The white flash of the fallback (over the whole screen, then the line). */
    static void tekenFlits(GuiGraphicsExtractor gr, DeltaTracker delta) {
        if (flits <= 0) {
            return;
        }
        float f = (flits - delta.getGameTimeDeltaPartialTick(false)) / 30f;
        int a = Mth.clamp((int) (255 * Math.min(1f, f * 1.6f)), 0, 255);
        gr.fill(0, 0, gr.guiWidth(), gr.guiHeight(), (a << 24) | 0xFFF6FA);
        if (f > 0.15f) {
            Minecraft mc = Minecraft.getInstance();
            gr.centeredText(mc.font, Component.translatable(Z11Kleur.K + "golf.kort"), gr.guiWidth() / 2, gr.guiHeight() / 2 - 4,
                    (Mth.clamp((int) (255 * Math.min(1f, f * 2f)), 8, 255) << 24) | 0xC0508A);
        }
    }
}
