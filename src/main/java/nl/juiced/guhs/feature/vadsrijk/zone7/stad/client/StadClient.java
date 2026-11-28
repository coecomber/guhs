package nl.juiced.guhs.feature.vadsrijk.zone7.stad.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlokEntity;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraSoort;
import nl.juiced.guhs.feature.vadsrijk.contra.VadswattAnkers;
import nl.juiced.guhs.feature.vadsrijk.contra.client.BrugDeel;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwBlok;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwDecoRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.StadPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.Z7Stad;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.Z7Wijken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.world.GuhTime;

/**
 * Z7-STAD client: draws the city the way THIS player brought it back (the server sends {@link StadPayloads.Staat}).
 * <ul>
 *   <li><b>Deco light per ward</b> ("half + vol"): every Vadswatt deco block with {@code aan} in a loaded zone-7 chunk is set on
 *   this client only: silent = off; HALF = the lamps, windows and pipes of that ward (anything that gives light) plus the ward's
 *   own moving sources (Ambachtswijk dakwindrozen/kappen/vanes, Stationswijk zonnebloempanelen/buizenpost); VOL = everything. The
 *   Zuidpoort clock follows {@code z7_stad:klok}. Cheap: a chunk is scanned once when it arrives (only sections that hold such a
 *   block) and fixed before it is meshed; later changes go through a bounded sweep ({@link #CHECKS} checks and {@link #SETS} block
 *   changes per tick) and the light is rechecked a few hundred blocks per tick.</li>
 *   <li><b>Machines</b> ({@link #machine}): frozen (no glow, no particles) until their ward runs, then they ease in.</li>
 *   <li><b>De Centrale ontwaakt</b>: "vol" spreads with a light wave ring by ring from the Guhrad ({@link #golfStraal}), pink steam.</li>
 *   <li>Bubbelbatterijen: one tower per lit ward fills (and its gauge lamps), the clock strikes the hours, the Klokspits parade
 *   every hour after "vol", the Poortwachter greets, the drawbridge in the arrival scene ({@link BrugDeel}).</li>
 * </ul>
 */
public final class StadClient {
    static final String K = Z7Stad.K;
    static final int CHECKS = 6000, SETS = 250, LICHT_PER_TIK = 256, LICHT_WACHT = 20;
    /** The light wave reaches the far corners of the zone. */
    static final double GOLF_MAX = 880;
    private static final byte KLOK_W = 9;

    // ---- the player's state -----------------------------------------------------------------------------------------------------
    private static final int[] LICHT = new int[Z7Wijken.WIJKEN.size()];
    private static int vlaggen;
    private static long golfStart = Long.MIN_VALUE;
    private static int golfDuur = 1;
    private static long brugStart = Long.MIN_VALUE;
    private static int brugWacht, brugDuur;
    private static long paradeStart = Long.MIN_VALUE;

    private StadClient() {
    }

    public static void init(IEventBus modBus) {
        StadPayloads.staatOntvanger = s -> Minecraft.getInstance().execute(() -> staat(s));
        StadPayloads.ontwaakOntvanger = s -> Minecraft.getInstance().execute(() -> ontwaak(s.ticks()));
        StadPayloads.brugOntvanger = s -> Minecraft.getInstance().execute(() -> brug(s.wacht(), s.ticks()));
        StadPayloads.paradeOntvanger = s -> Minecraft.getInstance().execute(StadClient::parade);
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ClientLevel cl && e.getChunk() instanceof LevelChunk lc) {
                geladen(cl, lc);
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ClientLevel) {
                Stuk s = STUKKEN.remove(e.getChunk().getPos().pack());
                if (s != null) {
                    LIJST.remove(s);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            wis();
            java.util.Arrays.fill(LICHT, 0);
            vlaggen = 0;
        });
    }

    private static boolean vlag(int v) {
        return (vlaggen & v) != 0;
    }

    private static void staat(StadPayloads.Staat s) {
        for (int w = 0; w < LICHT.length; w++) {
            LICHT[w] = s.wijk(w);
        }
        vlaggen = s.vlaggen();
        rondes = Math.max(rondes, 2);
    }

    private static void ontwaak(int ticks) {
        ClientLevel l = Minecraft.getInstance().level;
        golfStart = l == null ? 0 : l.getGameTime();
        golfDuur = Math.max(20, ticks);
        rondes = Math.max(rondes, 2);
    }

    private static void brug(int wacht, int ticks) {
        ClientLevel l = Minecraft.getInstance().level;
        BlockPos deel = Z7WereldPlekken.plek("anker_ophaalbrug_deel");
        if (l == null || deel == null) {
            return;
        }
        brugStart = l.getGameTime();
        brugWacht = wacht;
        brugDuur = Math.max(1, ticks);
        BrugDeel.vang(l, deel);
    }

    private static void parade() {
        ClientLevel l = Minecraft.getInstance().level;
        paradeStart = l == null ? 0 : l.getGameTime();
    }

    // ---- queries for the renderers -----------------------------------------------------------------------------------------------

    /** The drawbridge in the arrival scene: 1 = up, 0 = down; -1 = no scene. */
    public static float brugStand(float pt) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null || brugStart == Long.MIN_VALUE || !BrugDeel.bezig()) {
            return -1;
        }
        float t = l.getGameTime() - brugStart + pt;
        if (t < brugWacht) {
            return 1;
        }
        float f = Math.min(1, (t - brugWacht) / brugDuur);
        return 1 - f * f * (3 - 2 * f);
    }

    /** Seconds into the Klokspits parade, or -1. */
    public static float paradeTijd(float pt) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null || paradeStart == Long.MIN_VALUE) {
            return -1;
        }
        float s = (l.getGameTime() - paradeStart + pt) / 20f;
        return s < 0 || s > 30 ? -1 : s;
    }

    /** How far the light wave of the awakening has come (blocks from the Centrale); infinite when no wave runs. */
    public static double golfStraal() {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null || golfStart == Long.MIN_VALUE) {
            return Double.POSITIVE_INFINITY;
        }
        double f = (l.getGameTime() - golfStart) / (double) golfDuur;
        if (f >= 1) {
            return Double.POSITIVE_INFINITY;
        }
        f = Math.max(0, f);
        return GOLF_MAX * f * f * (3 - 2 * f);
    }

    private static boolean golfLoopt() {
        return golfStraal() != Double.POSITIVE_INFINITY;
    }

    private static boolean vol(BlockPos p) {
        return vlag(StadPayloads.VOL) && Z7Wijken.straal(p) <= golfStraal();
    }

    // ---- the machines -----------------------------------------------------------------------------------------------------------

    private static Map<Long, String> ANKERS;

    @Nullable
    private static String ankerId(ContraBlokEntity be) {
        if (be.ankerId == null) {
            if (ANKERS == null) {
                Map<Long, String> m = new java.util.HashMap<>();
                for (VadswattAnkers.Anker a : VadswattAnkers.ALLE) {
                    m.put(a.pos().asLong(), a.id());
                }
                ANKERS = m;
            }
            String id = ANKERS.get(be.getBlockPos().asLong());
            be.ankerId = id == null || !Vadsrijk.in(be.getLevel()) ? "" : id;
        }
        return be.ankerId.isEmpty() ? null : be.ankerId;
    }

    /** Does this machine run for this player? (Machines outside Vadswatt, e.g. dev previews, always run.) */
    static boolean aan(ContraBlokEntity be) {
        String id = ankerId(be);
        if (id == null) {
            return true;
        }
        BlockPos p = be.getBlockPos();
        return switch (id) {
            case "poortwachter" -> vlag(StadPayloads.POORTWACHTER) || brugStand(0) >= 0;
            case "tramring" -> vlag(StadPayloads.TRAM);
            case "bubbelbatterijen" -> vol(p) || ietsAan();
            case "vadsschip" -> true;
            default -> {
                int g = Z7Wijken.groep(id);
                if (g == Z7Wijken.BUITEN) {
                    yield true;
                }
                yield vol(p) || (g <= Z7Wijken.PLATTELAND && LICHT[g] > 0);
            }
        };
    }

    private static boolean ietsAan() {
        for (int l : LICHT) {
            if (l > 0) {
                return true;
            }
        }
        return false;
    }

    /** Should tower w of the Bubbelbatterijen be full? */
    private static boolean torenVol(ContraBlokEntity be, int w) {
        return vol(be.getBlockPos()) || (w < LICHT.length && LICHT[w] > 0);
    }

    /**
     * Called by the machine renderer every frame (and tick): decides silent/running for this player and the time the parts are
     * drawn at ({@code be.tZicht}): frozen where they stood, then easing in over a few seconds. Fills the battery towers.
     */
    public static void machine(ContraBlokEntity be, float t, int[] vulling) {
        boolean aan = aan(be);
        if (!be.bekend) {
            be.bekend = true;
            be.wasAan = aan;
            be.bevroren = (float) (Math.floorMod(be.getBlockPos().asLong(), 997L) * 0.37);
            be.aanSinds = aan ? Double.NEGATIVE_INFINITY : Double.NaN;
            for (int i = 0; i < ContraBlokEntity.TORENS; i++) {
                be.vulZicht[i] = torenVol(be, i) ? ContraBlokEntity.VOL : 0;
            }
        }
        if (aan != be.wasAan) {
            be.wasAan = aan;
            if (aan) {
                be.aanSinds = t;
            } else {
                be.bevroren = be.tZicht;
            }
        }
        be.stil = !aan;
        if (!aan) {
            be.tZicht = be.bevroren;
        } else if (be.aanSinds == Double.NEGATIVE_INFINITY || Double.isNaN(be.aanSinds)) {
            be.tZicht = t;
        } else {
            float dt = (float) (t - be.aanSinds), r = 3f;
            if (dt < 0) {
                be.aanSinds = Double.NEGATIVE_INFINITY;   // (the world clock wrapped)
                be.tZicht = t;
            } else {
                be.tZicht = be.bevroren + (dt < r ? dt * dt / (2 * r) : dt - r / 2);
            }
        }
        if (ankerId(be) != null && be.soort() == ContraSoort.BUBBELBATTERIJEN) {
            for (int i = 0; i < ContraBlokEntity.TORENS; i++) {
                vulling[i] = Math.round(be.vulZicht[i]);
            }
        }
    }

    // ---- the deco blocks --------------------------------------------------------------------------------------------------------

    /** The tracked deco blocks of one chunk. */
    private static final class Stuk {
        long[] pos = new long[32];
        short[] soort = new short[32];
        byte[] wijk = new byte[32];
        int n;

        void voeg(long p, short s, byte w) {
            if (n == pos.length) {
                pos = java.util.Arrays.copyOf(pos, n * 2);
                soort = java.util.Arrays.copyOf(soort, n * 2);
                wijk = java.util.Arrays.copyOf(wijk, n * 2);
            }
            pos[n] = p;
            soort[n] = s;
            wijk[n] = w;
            n++;
        }
    }

    private static final Long2ObjectOpenHashMap<Stuk> STUKKEN = new Long2ObjectOpenHashMap<>();
    private static final List<Stuk> LIJST = new ArrayList<>();
    private static int cursorStuk, cursorBlok, rondes;
    private static final ArrayDeque<long[]> LICHT_RIJ = new ArrayDeque<>();
    @Nullable
    private static ClientLevel vorigeLevel;

    // per kind: lit at HALF by itself (gives light and has no moving parts), and the wards whose own source it is
    private static IdentityHashMap<Block, Short> SOORT;
    private static boolean[] GEWOON;
    private static int[] BRON;
    private static final Predicate<BlockState> IS_DECO = s -> s.getBlock() instanceof VwBlok vb && vb.def.aan();

    private static void soorten() {
        if (SOORT != null) {
            return;
        }
        IdentityHashMap<Block, Short> m = new IdentityHashMap<>();
        List<Boolean> gewoon = new ArrayList<>();
        List<Integer> bron = new ArrayList<>();
        for (var h : VwDecoRegistry.PER_ID.values()) {
            if (h.get() instanceof VwBlok vb && vb.def.aan()) {
                m.put(vb, (short) gewoon.size());
                gewoon.add(vb.def.licht() > 0 && !vb.def.be());
                bron.add(bron(vb.def.id()));
            }
        }
        GEWOON = new boolean[gewoon.size()];
        BRON = new int[bron.size()];
        for (int i = 0; i < GEWOON.length; i++) {
            GEWOON[i] = gewoon.get(i);
            BRON[i] = bron.get(i);
        }
        SOORT = m;
    }

    /** "Bron per wijk" (ronde 16-17) among the deco: the wards (bits) this kind is the light source of. */
    static int bron(String id) {
        return switch (id) {
            case "vw_dakwindroos", "vw_schoorsteenkap", "vw_windwijzer", "vw_propellerbloem" -> 1 << Z7Wijken.AMBACHT;
            case "vw_zonnebloempaneel", "vw_buizenpost", "vw_postzuil" -> 1 << Z7Wijken.STATION;
            case "vw_regenton", "vw_waslijnkatrol" -> 1 << Z7Wijken.HAVEN;
            case "vw_sproeiarm", "vw_sproeibloembak", "vw_teslabol", "vw_ontladingsboog" -> (1 << Z7Wijken.PLATTELAND) | (1 << Z7Wijken.UITVINDER);
            case "vw_dakventilator", "vw_regenpijpturbine", "vw_automaatvogeltje" -> 1 << Z7Wijken.UITVINDER;
            default -> 0;
        };
    }

    /** Is this spot the Zuidpoort's own clock (it follows {@code z7_stad:klok})? */
    private static boolean zuidKlok(BlockPos p, VwBlok vb) {
        BlockPos k = Z7WereldPlekken.plek("zuidpoort_klok");
        return vb.def.id().equals("vw_vadsklok") && k != null && k.distSqr(p) < 20 * 20;
    }

    private static boolean wilAan(long pos, short soort, byte w) {
        if (w == KLOK_W) {
            return vlag(StadPayloads.KLOK);
        }
        BlockPos p = BlockPos.of(pos);
        if (w == Z7Wijken.BUITEN || vol(p)) {
            return true;
        }
        int lvl = w <= Z7Wijken.PLATTELAND ? Math.min(1, LICHT[w]) : 0;
        if (lvl <= 0) {
            return false;
        }
        return GEWOON[soort] || (BRON[soort] & (1 << w)) != 0;
    }

    private static boolean actief(@Nullable ClientLevel l) {
        return l != null && Vadsrijk.in(l);
    }

    /** A chunk arrived: find its deco blocks, set them right before it is meshed. */
    private static void geladen(ClientLevel cl, LevelChunk lc) {
        if (!actief(cl)) {
            return;
        }
        ChunkPos cp = lc.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        if (x0 + 15 < Z7WereldPlekken.MIN_X || x0 > Z7WereldPlekken.MAX_X || z0 + 15 < Z7WereldPlekken.MIN_Z || z0 > Z7WereldPlekken.MAX_Z) {
            return;
        }
        soorten();
        Stuk st = new Stuk();
        long nu = cl.getGameTime();
        LevelChunkSection[] secties = lc.getSections();
        for (int si = 0; si < secties.length; si++) {
            LevelChunkSection sec = secties[si];
            int sy = cl.getSectionYFromSectionIndex(si);
            if (sec == null || sec.hasOnlyAir() || sy < 2 || sy > 16 || !sec.maybeHas(IS_DECO)) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState s = sec.getBlockState(x, y, z);
                        if (!(s.getBlock() instanceof VwBlok vb) || !vb.def.aan()) {
                            continue;
                        }
                        Short soort = SOORT.get(vb);
                        if (soort == null) {
                            continue;
                        }
                        BlockPos p = new BlockPos(x0 + x, sy * 16 + y, z0 + z);
                        byte w = zuidKlok(p, vb) ? KLOK_W : (byte) Z7Wijken.wijk(p.getX() + 0.5, p.getZ() + 0.5);
                        long lp = p.asLong();
                        st.voeg(lp, soort, w);
                        boolean wil = wilAan(lp, soort, w);
                        if (s.getValue(VwBlok.AAN) != wil) {
                            BlockState n = s.setValue(VwBlok.AAN, wil);
                            sec.setBlockState(x, y, z, n, false);
                            BlockEntity be = lc.getBlockEntities().get(p);
                            if (be != null) {
                                be.setBlockState(n);
                            }
                            if (s.getLightEmission() != n.getLightEmission()) {
                                LICHT_RIJ.add(new long[]{lp, nu + LICHT_WACHT});
                            }
                        }
                    }
                }
            }
        }
        long sleutel = cp.pack();
        Stuk oud = STUKKEN.remove(sleutel);
        if (oud != null) {
            LIJST.remove(oud);
        }
        if (st.n > 0) {
            STUKKEN.put(sleutel, st);
            LIJST.add(st);
        }
    }

    private static void wis() {
        STUKKEN.clear();
        LIJST.clear();
        LICHT_RIJ.clear();
        cursorStuk = cursorBlok = 0;
        BrugDeel.herstel(vorigeLevel);
        brugStart = Long.MIN_VALUE;
        golfStart = Long.MIN_VALUE;
        paradeStart = Long.MIN_VALUE;
        bubbels.clear();
    }

    /** The bounded sweep: set what differs from what this player should see. */
    private static void veeg(ClientLevel cl) {
        if (LIJST.isEmpty()) {
            rondes = 0;
            return;
        }
        int checks = 0, sets = 0;
        while (checks < CHECKS && sets < SETS) {
            if (cursorStuk >= LIJST.size()) {
                cursorStuk = 0;
                cursorBlok = 0;
                if (--rondes <= 0 && !golfLoopt()) {
                    rondes = 0;
                    return;
                }
            }
            Stuk st = LIJST.get(cursorStuk);
            if (cursorBlok >= st.n) {
                cursorStuk++;
                cursorBlok = 0;
                continue;
            }
            int i = cursorBlok++;
            checks++;
            BlockPos p = BlockPos.of(st.pos[i]);
            BlockState s = cl.getBlockState(p);
            if (!(s.getBlock() instanceof VwBlok) || !s.hasProperty(VwBlok.AAN)) {
                continue;
            }
            boolean wil = wilAan(st.pos[i], st.soort[i], st.wijk[i]);
            if (s.getValue(VwBlok.AAN) != wil) {
                cl.setBlock(p, s.setValue(VwBlok.AAN, wil), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                sets++;
            }
        }
    }

    // ---- the tick ---------------------------------------------------------------------------------------------------------------

    private static final List<ContraBlokEntity> bubbels = new ArrayList<>();
    private static int tikken, vorigUur = -1, slagen, slagWacht;
    private static long laatsteGroet = Long.MIN_VALUE;

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel cl = mc.level;
        if (cl != vorigeLevel) {
            wis();
            vorigeLevel = cl;
        }
        if (cl == null || mc.player == null || !actief(cl)) {
            return;
        }
        tikken++;
        if (tikken % 200 == 0) {
            rondes = Math.max(rondes, 1);
        }
        if (golfStart != Long.MIN_VALUE && !golfLoopt()) {
            golfStart = Long.MIN_VALUE;   // the wave is through: two full passes so everything behind it is "vol"
            rondes = Math.max(rondes, 2);
        }
        if (rondes > 0 || golfLoopt()) {
            if (rondes <= 0) {
                rondes = 1;
            }
            veeg(cl);
        }
        // the light of blocks switched while their chunk arrived (after the server's light data is in)
        long nu = cl.getGameTime();
        for (int i = 0; i < LICHT_PER_TIK && !LICHT_RIJ.isEmpty() && LICHT_RIJ.peek()[1] <= nu; i++) {
            BlockPos p = BlockPos.of(LICHT_RIJ.poll()[0]);
            if (cl.isLoaded(p)) {
                cl.getChunkSource().getLightEngine().checkBlock(p);
            }
        }
        if (brugStart != Long.MIN_VALUE && nu > brugStart + brugWacht + brugDuur + 30) {
            BrugDeel.herstel(cl);
            brugStart = Long.MIN_VALUE;
        }
        batterijen(cl);
        Vec3 oog = mc.player.position();
        golfEffecten(cl, oog);
        klok(cl, oog);
        groet(mc, oog);
    }

    /** The battery towers fill slowly; their gauge lamps follow (this client only). */
    private static void batterijen(ClientLevel cl) {
        if (tikken % 40 == 0) {
            bubbels.clear();
            synchronized (ContraBlokEntity.CLIENT) {
                for (ContraBlokEntity be : ContraBlokEntity.CLIENT) {
                    if (!be.isRemoved() && be.getLevel() == cl && be.soort() == ContraSoort.BUBBELBATTERIJEN && ankerId(be) != null) {
                        bubbels.add(be);
                    }
                }
            }
        }
        for (ContraBlokEntity be : bubbels) {
            if (!be.bekend) {
                continue;
            }
            for (int t = 0; t < ContraBlokEntity.TORENS; t++) {
                float doel = torenVol(be, t) ? ContraBlokEntity.VOL : 0;
                float v = be.vulZicht[t];
                be.vulZicht[t] = v < doel ? Math.min(doel, v + 0.05f) : Math.max(doel, v - 0.1f);
                if (tikken % 10 == 0) {
                    for (int k = 0; k < 4; k++) {
                        BlockPos p = Bouwwerken.meterLamp(be.getBlockPos(), be.facing(), t, k);
                        BlockState s = cl.getBlockState(p);
                        boolean wil = be.vulZicht[t] > k + 0.5f;
                        if (s.getBlock() instanceof CopperBulbBlock && s.getValue(CopperBulbBlock.LIT) != wil) {
                            cl.setBlock(p, Bouwwerken.lamp(wil), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                }
            }
        }
    }

    /** Pink steam from the Centrale while the wave runs, a puff at the wave front near the player. */
    private static void golfEffecten(ClientLevel cl, Vec3 oog) {
        if (!golfLoopt()) {
            return;
        }
        BlockPos rad = Z7WereldPlekken.plek("centrale_guhrad");
        if (rad != null && rad.distToCenterSqr(oog) < 256 * 256) {
            DustParticleOptions roze = new DustParticleOptions(0xFF8CD2, 3f);
            for (int i = 0; i < 6; i++) {
                double x = rad.getX() + (cl.getRandom().nextDouble() - 0.5) * 50, z = rad.getZ() - 30 + (cl.getRandom().nextDouble() - 0.5) * 40;
                cl.addParticle(i % 2 == 0 ? roze : ParticleTypes.CAMPFIRE_COSY_SMOKE, x, rad.getY() + 20 + cl.getRandom().nextDouble() * 20, z,
                        0, 0.08, 0);
            }
        }
        double r = golfStraal(), d = Math.hypot(oog.x - Z7WereldPlekken.CENTRALE_X, oog.z - Z7WereldPlekken.CENTRALE_Z);
        if (Math.abs(r - d) < 12 && tikken % 3 == 0) {
            cl.playLocalSound(oog.x, oog.y, oog.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 0.8f, 1.4f, false);
        }
    }

    /** The Zuidpoort clock strikes the hours (after {@code z7_stad:klok}); the Klokspits parade starts on the hour (after vol). */
    private static void klok(ClientLevel cl, Vec3 oog) {
        long tod = GuhTime.timeOfDay(cl);
        int uur = (int) ((tod / 1000 + 6) % 24);
        if (vorigUur >= 0 && uur != vorigUur) {
            BlockPos k = Z7WereldPlekken.plek("zuidpoort_klok");
            if (vlag(StadPayloads.KLOK) && k != null && k.distToCenterSqr(oog) < 220 * 220) {
                slagen = uur % 12 == 0 ? 12 : uur % 12;
                slagWacht = 0;
            }
            BlockPos sp = Z7WereldPlekken.plek("klokspits");
            if (vlag(StadPayloads.VOL) && sp != null && sp.distToCenterSqr(oog) < 200 * 200) {
                paradeStart = cl.getGameTime();
            }
        }
        vorigUur = uur;
        if (slagen > 0 && --slagWacht <= 0) {
            BlockPos k = Z7WereldPlekken.plek("zuidpoort_klok");
            if (k != null) {
                cl.playLocalSound(k.getX() + 0.5, k.getY() + 0.5, k.getZ() + 0.5, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 4f, 0.62f, false);
            }
            slagen--;
            slagWacht = 28;
        }
    }

    /** The Poortwachter greets this player when they come near (every few minutes). */
    private static void groet(Minecraft mc, Vec3 oog) {
        if (!vlag(StadPayloads.POORTWACHTER) || mc.player == null || brugStand(0) >= 0) {
            return;
        }
        BlockPos pw = Z7WereldPlekken.plek("anker_poortwachter");
        if (pw == null || pw.distToCenterSqr(oog) > 26 * 26) {
            return;
        }
        long nu = mc.level.getGameTime();
        if (laatsteGroet != Long.MIN_VALUE && nu - laatsteGroet < 20 * 240) {
            return;
        }
        laatsteGroet = nu;
        int n = (int) Math.floorMod(nu / 7, 3L);
        mc.player.sendSystemMessage(Component.translatable(K + "poortwachter.groet." + n, mc.player.getName())
                .withStyle(ChatFormatting.GOLD));
        mc.level.playLocalSound(pw.getX() + 0.5, pw.getY() + 16, pw.getZ() + 0.5, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 2f, 0.7f, false);
        mc.level.playLocalSound(pw.getX() + 0.5, pw.getY() + 16, pw.getZ() + 0.5, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 2f, 0.94f, false);
    }

    // ---- tests -----------------------------------------------------------------------------------------------------------------

    /** (tests, same JVM) the HALF rule for a kind id in a ward. */
    public static boolean halfAan(String id, boolean geeftLicht, boolean beweegt, int wijk) {
        return (geeftLicht && !beweegt) || (bron(id) & (1 << wijk)) != 0;
    }
}
