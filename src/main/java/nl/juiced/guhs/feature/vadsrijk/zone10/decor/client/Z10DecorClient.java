package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Poort;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 decor, client: everything of {@link Z10Decor} drawn for this viewer only.
 * <ul>
 * <li>per-viewer blocks ({@link ClientLaag}, checked twice a second and only near the spot): the grate of the Smokkelgeul, the cat flap, the great
 * doors (open: the slab becomes invisible barrier cells where the tiles are solid, so walking into the opening never rubber-bands against the
 * server's door, and the two leaves stand out on the square; shut: drawn only if the tiles ever leave the slab free), hall 7's cold campfire, the
 * mine bell, the boorkop kettle;</li>
 * <li>hall 5 grey ({@link KathedraalGrauw}: a palette swap in the client's chunk copy, no per-frame cost);</li>
 * <li>the fog of halls 5, 6, 7 drained by their grauw grade (warmer once coloured back), on top of the land's hall fog;</li>
 * <li>per frame, near only ({@link DecorTekenaar}): the steentjes in their niches, the watch-lamp beams;</li>
 * <li>a little life: ash over the cold fire, steam over the kettle, a sound when something opens or warms while you are near.</li>
 * </ul>
 * Registered with one line in {@code Z10HallenClient.init} (z10-decor).
 */
public final class Z10DecorClient {
    private static final ClientLaag ROOSTER = new ClientLaag(), LUIK = new ClientLaag(), POORT = new ClientLaag(), VUUR = new ClientLaag(),
            BEL = new ClientLaag(), KETEL = new ClientLaag();
    static final double BIJ = 96, POORT_BIJ = 160;
    private static int klok, poortNa;
    // the grate's cells (a flood of the mouth's free cross-section) and the gate's leaf silhouette, per level
    @Nullable
    private static ClientLevel roosterLevel, poortLevel;
    @Nullable
    private static List<ClientLaag.Wens> roosterWensen;
    @Nullable
    private static Set<Long> silhouet;
    // the fog
    private static float grijs, warm;
    private static int hal, mistKlok;

    private Z10DecorClient() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Z10DecorClient::kleur);
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterTranslucentBlocks e) -> DecorTekenaar.teken(e));
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getChunk() instanceof LevelChunk c) {
                KathedraalGrauw.geladen(c);
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getChunk() instanceof LevelChunk c) {
                KathedraalGrauw.weg(c);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            Z10Decor.Client.zet(0);
            DecorTekenaar.vergeet();
        });
        Z10Stand.Client.BIJ.add(s -> omslag(s[0], s[1]));
        Z10Decor.Client.BIJ.add(oud -> omslagBits(oud, Z10Decor.Client.bits()));
        WereldstandClient.init(modBus);   // z10-afwerking: the story's world changes (smoke, thumbs, drills, hall 6 warm, refugees, stalls, signs, boats)
    }

    // ---- every tick ------------------------------------------------------------------------------------------------------------------
    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        LocalPlayer p = mc.player;
        KathedraalGrauw.tik(mc);
        mist(mc);
        if (l == null || p == null) {
            return;
        }
        klok++;
        boolean in = Vadsrijk.in(l);
        Z10StandPayload s = Z10Stand.Client.nu();
        Vec3 oog = p.position();
        if (klok >= poortNa) {   // the gate spreads its cells over a few passes (every 5 ticks while it changes, else once a second)
            int n = POORT.werk(l, p, in && bij(Z10Decor.kattenluik(), oog, POORT_BIJ) ? poort(l, s) : List.of(), 900);
            poortNa = klok + (n > 0 ? 5 : 20);
        }
        if (klok % 10 == 0) {
            NisSteentjes.werk(l, oog, in, s);
            ROOSTER.werk(l, p, in && Z10Decor.roosterDicht(s) && bij(Z10Decor.rooster(), oog, BIJ) ? rooster(l) : List.of(), 64);
            LUIK.werk(l, p, in && bij(Z10Decor.kattenluik(), oog, BIJ) ? lucht(Z10Decor.kattenluik(s)) : List.of(), 16);
            BlockPos v = Z10Decor.kampvuur7();
            BlockState vuur = l.getBlockState(v);
            VUUR.werk(l, p, in && Z10Decor.vuurGrauw(s) && bij(v, oog, BIJ)
                    ? List.of(new ClientLaag.Wens(v, st -> st.is(Blocks.CAMPFIRE) && st.getValue(CampfireBlock.LIT),
                            Z10Decor.koudVuur(vuur.is(Blocks.CAMPFIRE) ? vuur : Blocks.CAMPFIRE.defaultBlockState())))
                    : List.of(), 4);
            BEL.werk(l, p, in && Z10Decor.Client.bel() && bij(Z10Decor.bel(), oog, BIJ)
                    ? List.of(new ClientLaag.Wens(Z10Decor.bel(), BlockState::isAir, Z10Decor.belBlok())) : List.of(), 4);
            KETEL.werk(l, p, in && Z10Decor.Client.ketel() && bij(Z10Decor.ketel(), oog, BIJ)
                    ? List.of(new ClientLaag.Wens(Z10Decor.ketel(), st -> st.is(Blocks.CAULDRON), Z10Decor.ketelBlok())) : List.of(), 4);
        }
        if (in && klok % 4 == 0 && !mc.isPaused()) {
            leven(l, s, oog);
        }
    }

    private static boolean bij(BlockPos b, Vec3 oog, double r) {
        return Vec3.atCenterOf(b).closerThan(oog, r);
    }

    private static List<ClientLaag.Wens> lucht(Map<BlockPos, BlockState> m) {
        List<ClientLaag.Wens> uit = new ArrayList<>(m.size());
        m.forEach((b, s) -> uit.add(new ClientLaag.Wens(b, BlockState::isAir, s)));
        return uit;
    }

    // ---- the grate: iron bars over the free cross-section of the mouth at zone10_rooster (water: waterlogged bars) ------------------------
    private static List<ClientLaag.Wens> rooster(ClientLevel l) {
        if (roosterLevel == l && roosterWensen != null) {
            return roosterWensen;
        }
        BlockPos r = Z10Decor.rooster();
        if (!l.isLoaded(r) || !l.isLoaded(r.offset(0, 0, 9)) || !l.isLoaded(r.offset(0, 0, -9))) {
            return List.of();
        }
        roosterLevel = l;
        roosterWensen = List.of();
        for (int dx : new int[] {0, 2, 4}) {   // the plane at the wall, else a little into the tunnel (its first 5 blocks are free)
            List<ClientLaag.Wens> c = roosterCellen(l, r.offset(dx, 0, 0));
            if (!c.isEmpty()) {
                roosterWensen = c;
                break;
            }
        }
        return roosterWensen;
    }

    /** The flood of free cells (air or still water) in the plane x = r.x round r, if it is a closed mouth (at most 120 cells, inside +-6 up/down, +-8 sideways), else none. */
    static List<ClientLaag.Wens> roosterCellen(ClientLevel l, BlockPos r) {
        List<ClientLaag.Wens> uit = new ArrayList<>();
        Set<BlockPos> gezien = new HashSet<>();
        ArrayDeque<BlockPos> rij = new ArrayDeque<>();
        rij.add(r);
        gezien.add(r);
        BlockState staaf = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        while (!rij.isEmpty()) {
            BlockPos b = rij.poll();
            BlockState st = l.getBlockState(b);
            boolean water = st.is(Blocks.WATER);
            if (!st.isAir() && !water) {
                continue;
            }
            uit.add(new ClientLaag.Wens(b, water ? x -> x.is(Blocks.WATER) : BlockState::isAir, staaf.setValue(BlockStateProperties.WATERLOGGED, water)));
            if (uit.size() > 120 || Math.abs(b.getY() - r.getY()) >= 7 || Math.abs(b.getZ() - r.getZ()) >= 9) {
                return List.of();   // not a closed mouth here (the plane runs on into the open): draw nothing rather than a wall
            }
            for (BlockPos n : new BlockPos[] {b.above(), b.below(), b.north(), b.south()}) {
                if (gezien.add(n)) {
                    rij.add(n);
                }
            }
        }
        return uit;
    }

    // ---- the great doors ---------------------------------------------------------------------------------------------------------------
    private static List<ClientLaag.Wens> poort(ClientLevel l, Z10StandPayload s) {
        List<Z10Poort.Cel> deur = Z10Poort.deur();
        List<ClientLaag.Wens> uit = new ArrayList<>();
        if (Z10Decor.poortOpen(s)) {
            Set<Long> sil = silhouet(l, deur);
            if (sil == null) {
                return POORT.leeg() ? List.of() : wensenNu();   // (not all loaded yet: keep what is drawn)
            }
            BlockState barriere = Blocks.BARRIER.defaultBlockState();
            for (Z10Poort.Cel c : deur) {
                uit.add(new ClientLaag.Wens(c.pos(), Z10Poort::deurMateriaal, barriere));
            }
            for (Z10Poort.Cel c : Z10Poort.vleugels()) {
                double b = Z10Poort.dichtB(c);
                if (sil.contains(Z10Poort.sleutel(b, c.pos().getY()))) {
                    uit.add(new ClientLaag.Wens(c.pos(), BlockState::isAir, Z10Poort.materiaal(b, c.pos().getY(), c.pos())));
                }
            }
            return uit;
        }
        // shut: the built tiles are shut already; only if they leave the slab free one day (a per-player door) is it drawn
        BlockPos proef = proef();
        BlockState st = l.isLoaded(proef) ? l.getBlockState(proef) : null;
        if (st == null || Z10Poort.deurMateriaal(st) || st.is(Blocks.BARRIER)) {
            return List.of();
        }
        for (Z10Poort.Cel c : deur) {
            uit.add(new ClientLaag.Wens(c.pos(), BlockState::isAir, Z10Poort.materiaal(c.b(), c.pos().getY(), c.pos())));
        }
        return uit;
    }

    /** A cell in the leaves' middle (a 8, b 12, y 100): door material = the tiles are shut. */
    private static BlockPos proef() {
        double[] w = Z10Poort.w(8, 12);
        return BlockPos.containing(w[0], 100, w[1]);
    }

    /** What is wished now = what is drawn (so a pass that cannot see everything leaves it be). */
    private static List<ClientLaag.Wens> wensenNu() {
        List<ClientLaag.Wens> uit = new ArrayList<>();
        POORT.gezet().forEach((b, r) -> uit.add(new ClientLaag.Wens(b, x -> false, r[1])));
        return uit;
    }

    /** The closed columns (b, y) the leaves fill: door material, our barrier or free passage; null until every door cell is loaded. */
    @Nullable
    private static Set<Long> silhouet(ClientLevel l, List<Z10Poort.Cel> deur) {
        if (poortLevel == l && silhouet != null) {
            return silhouet;
        }
        Set<Long> uit = new HashSet<>();
        for (Z10Poort.Cel c : deur) {
            if (!l.isLoaded(c.pos())) {
                return null;
            }
            BlockState st = l.getBlockState(c.pos());
            if (Z10Poort.deurMateriaal(st) || st.is(Blocks.BARRIER) || st.isAir()) {
                uit.add(Z10Poort.sleutel(c.b(), c.pos().getY()));
            }
        }
        poortLevel = l;
        silhouet = uit;
        return uit;
    }

    // ---- life: ash, steam -------------------------------------------------------------------------------------------------------------
    private static void leven(ClientLevel l, Z10StandPayload s, Vec3 oog) {
        var r = l.getRandom();
        BlockPos v = Z10Decor.kampvuur7();
        if (Z10Decor.vuurGrauw(s) && bij(v, oog, 32) && klok % 12 == 0) {
            l.addParticle(ParticleTypes.WHITE_ASH, v.getX() + 0.2 + r.nextDouble() * 0.6, v.getY() + 0.5, v.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.02, 0);
            l.addParticle(ParticleTypes.SMOKE, v.getX() + 0.5, v.getY() + 0.4, v.getZ() + 0.5, 0, 0.01, 0);
        }
        BlockPos k = Z10Decor.ketel();
        if (Z10Decor.Client.ketel() && bij(k, oog, 24) && klok % 8 == 0) {
            l.addParticle(ParticleTypes.CLOUD, k.getX() + 0.3 + r.nextDouble() * 0.4, k.getY() + 1.0, k.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.015, 0);
        }
    }

    // ---- when something changes while you are near ----------------------------------------------------------------------------------
    private static boolean aan(Z10StandPayload oud, Z10StandPayload nu, String vlag) {
        int i = Z10Stand.VLAGGEN.indexOf(vlag);
        return (oud.vlaggen() >> i & 1) == 0 && (nu.vlaggen() >> i & 1) != 0;
    }

    private static void omslag(Z10StandPayload oud, Z10StandPayload nu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !Vadsrijk.in(mc.level)) {
            return;
        }
        Vec3 oog = mc.player.position();
        if (aan(oud, nu, Z10Ids.VLAG_KLAAR) && bij(Z10Decor.kampvuur7(), oog, 48)) {
            BlockPos v = Z10Decor.kampvuur7();
            for (int i = 0; i < 24; i++) {
                mc.level.addParticle(ParticleTypes.FLAME, v.getX() + 0.5, v.getY() + 0.4, v.getZ() + 0.5, (mc.level.getRandom().nextDouble() - 0.5) * 0.15,
                        0.08 + mc.level.getRandom().nextDouble() * 0.1, (mc.level.getRandom().nextDouble() - 0.5) * 0.15);
            }
            klink(v, SoundEvents.FIRECHARGE_USE, 1f, 0.7f);
        }
        if (aan(oud, nu, Z10Ids.VLAG_HART) && Z10WereldPlekken.hal(oog.x, oog.y, oog.z) == 5) {
            klink(BlockPos.containing(oog), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 0.6f);
        }
        if (aan(oud, nu, Z10Ids.VLAG_SMOKKELROUTE) && bij(Z10Decor.rooster(), oog, 48)) {
            klink(Z10Decor.rooster(), SoundEvents.IRON_TRAPDOOR_OPEN, 1.2f, 0.6f);
        }
        if (aan(oud, nu, Z10Ids.VLAG_LUIK) && bij(Z10Decor.kattenluik(), oog, 48)) {
            klink(Z10Decor.kattenluik(), SoundEvents.WOODEN_TRAPDOOR_OPEN, 1f, 0.8f);
        }
        if (aan(oud, nu, Z10Ids.VLAG_POORT) && bij(Z10Decor.kattenluik(), oog, POORT_BIJ)) {
            klink(Z10Decor.kattenluik(), SoundEvents.IRON_DOOR_OPEN, 2f, 0.4f);
        }
    }

    private static void omslagBits(int oud, int nu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !Vadsrijk.in(mc.level)) {
            return;
        }
        Vec3 oog = mc.player.position();
        if ((oud & Z10Decor.BEL) == 0 && (nu & Z10Decor.BEL) != 0 && bij(Z10Decor.bel(), oog, 48)) {
            klink(Z10Decor.bel(), SoundEvents.BELL_BLOCK, 1.2f, 1f);
        }
        if ((oud & Z10Decor.KETEL) == 0 && (nu & Z10Decor.KETEL) != 0 && bij(Z10Decor.ketel(), oog, 32)) {
            klink(Z10Decor.ketel(), SoundEvents.BREWING_STAND_BREW, 1f, 0.8f);
        }
    }

    private static void klink(BlockPos b, SoundEvent s, float volume, float toon) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l != null) {
            l.playLocalSound(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, s, SoundSource.AMBIENT, volume, toon, false);
        }
    }

    // ---- the fog ------------------------------------------------------------------------------------------------------------------------
    private static void mist(Minecraft mc) {
        if (++mistKlok % 10 == 0) {   // (which hall: twice a second is plenty, the colour eases anyway)
            int h = 0;
            if (mc.level != null && Vadsrijk.in(mc.level) && mc.gameRenderer.getMainCamera().isInitialized()) {
                Vec3 c = mc.gameRenderer.getMainCamera().position();
                if (c.x > 4600 && c.x < 5900 && c.z > -3800 && c.z < -2050) {
                    h = Z10WereldPlekken.hal(c.x, c.y, c.z);
                }
            }
            hal = h;
        }
        int h = hal;
        Z10StandPayload s = Z10Stand.Client.nu();
        grijs = Mth.approach(grijs, h > 0 ? Z10Decor.grauwMist(s, h) : 0f, 0.02f);
        warm = Mth.approach(warm, h > 0 ? Z10Decor.warmMist(s, h) : 0f, 0.01f);
    }

    /** After the land's hall fog (LOW): drain the colour to its grey by the hall's grauw grade, or warm it a little once coloured back. */
    private static void kleur(ViewportEvent.ComputeFogColor e) {
        if (grijs <= 0.001f && warm <= 0.001f) {
            return;
        }
        float r = e.getRed(), g = e.getGreen(), b = e.getBlue();
        if (grijs > 0.001f) {
            float lum = 0.3f * r + 0.59f * g + 0.11f * b;
            r = Mth.lerp(grijs, r, lum);
            g = Mth.lerp(grijs, g, lum);
            b = Mth.lerp(grijs, b, lum * 1.03f);
        }
        if (warm > 0.001f) {
            r = Math.min(1f, r + warm * 0.08f);
            g = Math.min(1f, g + warm * 0.03f);
            b = Math.max(0f, b - warm * 0.02f);
        }
        e.setRed(r);
        e.setGreen(g);
        e.setBlue(b);
    }
}
