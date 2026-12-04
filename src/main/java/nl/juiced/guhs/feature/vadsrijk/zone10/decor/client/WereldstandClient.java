package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeest;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Wereldstand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 decor (z10-afwerking), client: everything of {@link Z10Wereldstand} for this viewer only, with the decor slice's own tools
 * ({@link ClientLaag} for client blocks, {@link PaletWissel} for a palette swap, client-only figures like {@link NisSteentjes}).
 * Checked twice a second and only near the spot; per frame only the thumbs ({@link PersDuimen}) and the boats ({@link Smokkelbootjes}).
 * <ul>
 * <li>smoke from the peaks (signal smoke, seen from outside and from De Platte Top) and from the print's cracks, warm air on De Platte Top
 * after the raid (warmer fog, a line once); cold cracks before;</li>
 * <li>hall 6 after the raid: its cold lamps glow warm (palette swap in the hall's oval), a campfire with seats on De Kade, two lanterns in Het
 * Duimtuintje;</li>
 * <li>hall 5 before the heart: the drills grind (pink crystal dust where the bit goes in, smoke over the winch houses, the grind); after:
 * still, with candy heads (the drill head at the foot and the bit at the heart, pink and white);</li>
 * <li>refugees in De Vluchthoek (hq01, hq06, hq08), sellers and goods at the stalls of hall 7 (hq08), strike signs in Dieptal (hq03 until the
 * heart).</li>
 * </ul>
 * Registered with one line in {@code Z10DecorClient.init}.
 */
public final class WereldstandClient {
    private static final ClientLaag PERS6 = new ClientLaag(), SNOEP = new ClientLaag(), STAKING = new ClientLaag(), KRAAM = new ClientLaag();
    private static final PaletWissel HAL6 = new PaletWissel("zone10_pers_buiten", Z10Wereldstand.WARM, 60, 190,
            () -> Z10Wereldstand.pers6Warm(Z10Stand.Client.nu()));
    private static final double BIJ = 96, FIGUUR_BIJ = 56;
    private static int klok;
    // the candy cells per level (read once the drill chunks are there)
    @Nullable
    private static ClientLevel snoepLevel;
    @Nullable
    private static List<ClientLaag.Wens> snoepWensen;
    // client-only figures: refugees (0..6), sellers (10..12)
    private static final Map<Integer, NlBeest> FIGUREN = new HashMap<>();
    private static int volgnummer = -7_320_000;
    @Nullable
    private static ClientLevel figuurLevel;
    // De Platte Top
    private static float warm;
    private static boolean warmGezegd;

    private WereldstandClient() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterTranslucentBlocks e) -> {
            PersDuimen.teken(e);
            Smokkelbootjes.teken(e);
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getChunk() instanceof LevelChunk c && c.getLevel() instanceof ClientLevel) {
                HAL6.geladen(c);
                PersDuimen.geladen(c);
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getChunk() instanceof LevelChunk c && c.getLevel() instanceof ClientLevel) {
                HAL6.weg(c);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, WereldstandClient::kleur);
    }

    private static boolean bij(Vec3 p, Vec3 oog, double r) {
        return p.closerThan(oog, r);
    }

    private static boolean bij(BlockPos b, Vec3 oog, double r) {
        return Vec3.atCenterOf(b).closerThan(oog, r);
    }

    private static void tik() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        LocalPlayer p = mc.player;
        HAL6.tik(mc);
        PersDuimen.tik(mc);
        if (l == null || p == null) {
            warm = 0;
            return;
        }
        klok++;
        boolean in = Vadsrijk.in(l);
        Z10StandPayload s = Z10Stand.Client.nu();
        Vec3 oog = p.position();
        warm = Mth.approach(warm, in && Z10Wereldstand.rook(s) && Z10Wereldstand.opPlatteTop(oog.x, oog.y, oog.z) ? 0.35f : 0f, 0.01f);
        if (warm > 0.3f && !warmGezegd) {
            warmGezegd = true;
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone10afwerking.platte_top.warm"));
        }
        if (klok % 10 == 0) {
            lagen(l, p, in, s, oog);
            figuren(l, in, s, oog);
        }
        if (in && !mc.isPaused()) {
            deeltjes(mc, l, s, oog);
        }
    }

    // ---- client blocks --------------------------------------------------------------------------------------------------------------
    private static List<ClientLaag.Wens> lucht(Map<BlockPos, BlockState> m) {
        List<ClientLaag.Wens> uit = new ArrayList<>(m.size());
        m.forEach((b, st) -> uit.add(new ClientLaag.Wens(b, BlockState::isAir, st)));
        return uit;
    }

    private static void lagen(ClientLevel l, LocalPlayer p, boolean in, Z10StandPayload s, Vec3 oog) {
        BlockPos kade = new BlockPos(5295, 78, -3152);
        PERS6.werk(l, p, in && Z10Wereldstand.pers6Warm(s) && bij(kade, oog, 160) ? lucht(Z10Wereldstand.pers6Blokken()) : List.of(), 8);
        Z10Wereldstand.Boor b2 = Z10Wereldstand.boor(2);
        SNOEP.werk(l, p, in && Z10Wereldstand.snoepkoppen(s) && bij(b2.instap(), oog, 260) ? snoep(l) : List.of(), 256);
        List<BlockPos> borden = Z10Wereldstand.stakingsBorden();
        if (STAKING.werk(l, p, in && Z10Wereldstand.stakingsborden(s, Z10Decor.Client.bits()) && bij(borden.get(0), oog, BIJ)
                ? borden.stream().map(b -> new ClientLaag.Wens(b, BlockState::isAir, Z10Wereldstand.stakingsBord())).toList() : List.of(), 8) > 0) {
            for (int i = 0; i < borden.size(); i++) {
                tekst(l, borden.get(i), i, true);
            }
        }
        BlockPos k0 = Z10Wereldstand.kraamBord(1);
        if (KRAAM.werk(l, p, in && Z10Wereldstand.kraampjes(s) && bij(k0, oog, BIJ) ? lucht(Z10Wereldstand.kraamWaren()) : List.of(), 16) > 0) {
            for (int i = 0; i < Z10Wereldstand.KRAAMPJES.length; i++) {
                tekst(l, Z10Wereldstand.kraamBord(i), i, false);
            }
        }
    }

    /** The lines of a client sign (translatable: they follow the chosen language). */
    private static void tekst(ClientLevel l, BlockPos b, int i, boolean staking) {
        if (l.isLoaded(b) && l.getBlockEntity(b) instanceof SignBlockEntity bord) {
            SignText t = new SignText();
            for (int r = 0; r < 4; r++) {
                t = t.setMessage(r, Component.translatable(staking ? Z10Wereldstand.stakingTekst(i, r) : Z10Wereldstand.kraamTekst(i, r)));
            }
            bord.setText(t, true);
        }
    }

    /** The candy heads: every drill-head cell at the foot of the three towers, and the bit at the heart, pink and white. */
    private static List<ClientLaag.Wens> snoep(ClientLevel l) {
        if (snoepLevel == l && snoepWensen != null) {
            return snoepWensen;
        }
        List<ClientLaag.Wens> uit = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int n = 1; n <= 3; n++) {
            Z10Wereldstand.Boor b = Z10Wereldstand.boor(n);
            if (!l.isLoaded(BlockPos.containing(b.kop())) || !l.isLoaded(BlockPos.containing(b.bitBuiten())) || !l.isLoaded(BlockPos.containing(b.bitBinnen()))) {
                return List.of();   // (later: not all there yet)
            }
            // the drill head on its cradle: a cone r 2.4 -> 0 over y 71..76
            for (int y = 71; y <= 76; y++) {
                double r = 2.4 * (1 - (y - 70.5) / 6.5) + 0.7;
                for (int x = Mth.floor(b.kop().x - 3); x <= Mth.floor(b.kop().x + 3); x++) {
                    for (int z = Mth.floor(b.kop().z - 3); z <= Mth.floor(b.kop().z + 3); z++) {
                        if (Math.hypot(x + 0.5 - b.kop().x, z + 0.5 - b.kop().z) > r) {
                            continue;
                        }
                        BlockState st = l.getBlockState(m.set(x, y, z));
                        BlockState zoet = Z10Wereldstand.snoep(st);
                        if (zoet != null) {
                            uit.add(new ClientLaag.Wens(m.immutable(), x2 -> Z10Wereldstand.snoep(x2) != null, zoet));
                        }
                    }
                }
            }
            // the bit at the heart: stripes along its length
            Vec3 a = b.bitBuiten(), c = b.bitBinnen();
            Vec3 as = c.subtract(a);
            double len = as.length();
            Vec3 u = as.normalize();
            for (int x = Mth.floor(Math.min(a.x, c.x) - 3); x <= Mth.floor(Math.max(a.x, c.x) + 3); x++) {
                for (int y = Mth.floor(a.y - 3); y <= Mth.floor(a.y + 3); y++) {
                    for (int z = Mth.floor(Math.min(a.z, c.z) - 3); z <= Mth.floor(Math.max(a.z, c.z) + 3); z++) {
                        Vec3 q = new Vec3(x + 0.5, y + 0.5, z + 0.5).subtract(a);
                        double t = Mth.clamp(q.dot(u), 0, len);
                        double r = 2.4 + (0.5 - 2.4) * t / len + 0.7;
                        if (q.subtract(u.scale(t)).length() > r) {
                            continue;
                        }
                        BlockState st = l.getBlockState(m.set(x, y, z));
                        if (st.is(net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE)) {
                            BlockState zoet = ((int) Math.floor(t / 1.2)) % 2 == 0 ? net.minecraft.world.level.block.Blocks.PINK_WOOL.defaultBlockState()
                                    : net.minecraft.world.level.block.Blocks.WHITE_CONCRETE.defaultBlockState();
                            uit.add(new ClientLaag.Wens(m.immutable(), x2 -> x2.is(net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE), zoet));
                        }
                    }
                }
            }
        }
        snoepLevel = l;
        snoepWensen = List.copyOf(uit);
        return snoepWensen;
    }

    // ---- figures (client-only, like the niche stones) ------------------------------------------------------------------------------
    private static void figuren(ClientLevel l, boolean in, Z10StandPayload s, Vec3 oog) {
        if (l != figuurLevel) {
            FIGUREN.clear();   // (the old level's entities went with it)
            figuurLevel = l;
        }
        Map<Integer, Z10Wereldstand.Figuur> wil = new HashMap<>();
        if (in) {
            int n = Z10Wereldstand.vluchtelingen(s);
            for (int i = 0; i < n; i++) {
                Z10Wereldstand.Figuur f = Z10Wereldstand.VLUCHTHOEK.get(i);
                if (bij(f.waar(), oog, FIGUUR_BIJ)) {
                    wil.put(i, f);
                }
            }
            if (Z10Wereldstand.kraampjes(s)) {
                List<Z10Wereldstand.Figuur> v = Z10Wereldstand.verkopers();
                for (int i = 0; i < v.size(); i++) {
                    if (bij(v.get(i).waar(), oog, FIGUUR_BIJ)) {
                        wil.put(10 + i, v.get(i));
                    }
                }
            }
        }
        for (var it = FIGUREN.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            if (!wil.containsKey(e.getKey()) || e.getValue().isRemoved()) {
                e.getValue().discard();
                it.remove();
            }
        }
        RandomSource r = l.getRandom();
        for (var e : wil.entrySet()) {
            NlBeest b = FIGUREN.get(e.getKey());
            if (b == null) {
                Z10Wereldstand.Figuur f = e.getValue();
                b = NlBeest.client(BeestjesRegistry.FIGUUR.get(), l, f.waar(), f.yaw(), f.model(), "idle", f.schaal());
                b.setId(volgnummer--);
                l.addEntity(b);
                FIGUREN.put(e.getKey(), b);
            } else if (r.nextInt(12) == 0) {
                b.anim(r.nextInt(3) == 0 ? "praat" : "idle");   // (now and then a word with the neighbour)
            }
        }
    }

    // ---- particles and sound ------------------------------------------------------------------------------------------------------
    private static void deeltjes(Minecraft mc, ClientLevel l, Z10StandPayload s, Vec3 oog) {
        RandomSource r = l.getRandom();
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        boolean rook = Z10Wereldstand.rook(s);
        // the chimneys in the peaks (seen from outside the halls only)
        if (rook && klok % 10 == 0 && cam.y > 60 && Z10WereldPlekken.hal(cam.x, cam.y, cam.z) == 0) {
            for (BlockPos t : Z10Wereldstand.TOPPEN) {
                if (Math.abs(t.getX() - cam.x) < 480 && Math.abs(t.getZ() - cam.z) < 480) {
                    l.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, t.getX() + r.nextDouble(), t.getY() + 0.3, t.getZ() + r.nextDouble(),
                            0.01, 0.06, 0.0);
                }
            }
        }
        // the cracks of De Platte Top: smoke after the raid, a cold breath before
        Vec3 top = Z10Wereldstand.platteTop();
        if (bij(top, oog, 64)) {
            for (BlockPos sp : Z10Wereldstand.spleten()) {
                if (rook && klok % 6 == 0) {
                    l.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, sp.getX() + 0.3 + r.nextDouble() * 0.4, sp.getY() + 0.1,
                            sp.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.04, 0);
                } else if (!rook && klok % 30 == 0) {
                    l.addParticle(ParticleTypes.SNOWFLAKE, sp.getX() + r.nextDouble(), sp.getY() + 0.2, sp.getZ() + r.nextDouble(), 0, 0.02, 0);
                }
            }
            if (rook && klok % 4 == 0 && Z10Wereldstand.opPlatteTop(oog.x, oog.y, oog.z)) {   // warm air shimmering up round you
                l.addParticle(ParticleTypes.WHITE_ASH, oog.x + (r.nextDouble() - 0.5) * 8, oog.y + 0.2, oog.z + (r.nextDouble() - 0.5) * 8, 0, 0.03, 0);
            }
        }
        // the drills of hall 5 until the heart
        if (Z10Wereldstand.borenDraaien(s)) {
            for (int n = 1; n <= 3; n++) {
                Z10Wereldstand.Boor b = Z10Wereldstand.boor(n);
                Vec3 in = b.instap();
                if (!bij(in, oog, 64)) {
                    continue;
                }
                if (klok % 3 == 0) {
                    Vec3 u = b.naarHart();
                    l.addParticle(new DustParticleOptions(0xFFA0D0, 1.1f), in.x - u.x * 0.8 + (r.nextDouble() - 0.5) * 2, in.y + (r.nextDouble() - 0.5) * 2,
                            in.z - u.z * 0.8 + (r.nextDouble() - 0.5) * 2, -u.x * 0.1, 0.02, -u.z * 0.1);
                }
                if (klok % 12 == n * 3) {
                    l.addAlwaysVisibleParticle(ParticleTypes.SMOKE, true, b.toren().x + (r.nextDouble() - 0.5) * 3, 121.2, b.toren().z + (r.nextDouble() - 0.5) * 3,
                            0, 0.05, 0);
                }
                if (klok % 40 == n * 11 && bij(in, oog, 40)) {
                    l.playLocalSound(in.x, in.y, in.z, SoundEvents.GRINDSTONE_USE, SoundSource.AMBIENT, 0.45f, 0.5f + r.nextFloat() * 0.1f, false);
                }
            }
        }
    }

    // ---- the warm air of De Platte Top ------------------------------------------------------------------------------------------------
    private static void kleur(ViewportEvent.ComputeFogColor e) {
        if (warm <= 0.001f) {
            return;
        }
        e.setRed(Math.min(1f, e.getRed() + warm * 0.10f));
        e.setGreen(Math.min(1f, e.getGreen() + warm * 0.04f));
        e.setBlue(Math.max(0f, e.getBlue() - warm * 0.03f));
    }
}
