package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Golf;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11KleurRegistry;

/**
 * Zone 11 Het Keizerrijk, slice kleur, client: the tints (layer A, {@link Z11Tinten}), the wave ({@link Z11GolfClient}), the decor
 * ({@link Z11DecorRenderer}, {@link Z11DecorClient}), fog and filter (layer E, {@link Z11Sfeer}); the Oog is drawn by {@code WereldLucht}.
 * The flags come from the contract's {@code Z11Stand.Client} (no sync of its own). Registered with one line in VadsrijkClient.
 */
public final class Z11KleurClient {
    /** Ticks since joining: a flag flip in the first two seconds is the join itself, not a wave. */
    private static int sindsLogin;

    private Z11KleurClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterColorHandlersEvent.BlockTintSources e) -> Z11Tinten.registreer(e));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Z11KleurRegistry.ANKER.get(), Z11DecorRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent e) -> {
            e.registerBelowAll(Guhs.id("zone11_grauwfilter"), Z11Sfeer::filter);
            e.registerAboveAll(Guhs.id("zone11_golf_flits"), Z11GolfClient::tekenFlits);
        });
        ModList.get().getModContainerById(Guhs.MODID).ifPresent(c -> c.registerConfig(ModConfig.Type.CLIENT, Z11KleurConfig.SPEC, "guhs-vadsrijk-keizerrijk.toml"));
        Z11DecorClient.init();
        Z11Kleur.Client.BIJ.add(oud -> {
            int nu = Z11Kleur.Client.bits();
            int verschil = oud < 0 ? Z11Kleur.RINGEN : (oud ^ nu) & Z11Kleur.RINGEN;
            Z11Golf g = Z11Kleur.Client.golf();
            if (g != null) {
                verschil &= ~Z11Kleur.ringBit(g.ring());   // (that ring follows the front)
            }
            if (verschil != 0) {
                Z11GolfClient.herteken(verschil);
            }
        });
        // the one source of truth: the contract's Z11Stand; a ring flag that turns on while playing starts the wave
        Z11Stand.Client.BIJ.add(paar -> Minecraft.getInstance().execute(() -> {
            int oud = Z11Kleur.bits(paar[0]), nu = Z11Kleur.bits(paar[1]);
            boolean vers = sindsLogin < 40;
            int nieuw = nu & ~oud & Z11Kleur.RINGEN;
            Minecraft mc = Minecraft.getInstance();
            if (!vers && nieuw != 0 && mc.player != null) {
                for (int n = 5; n >= 1; n--) {
                    if ((nieuw & Z11Kleur.ringBit(n)) != 0) {
                        Z11GolfClient.start(Z11Kleur.golfVoor(n, mc.player.getX(), mc.player.getZ(), Z11Kleur.Client.proef()));
                        break;
                    }
                }
            }
            Z11Kleur.Client.zet(nu, vers);
        }));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> {
            sindsLogin = 0;
            Z11Kleur.Client.zet(Z11Kleur.bits(Z11Stand.Client.nu()), true);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (sindsLogin < 1000) {
                sindsLogin++;
            }
            Z11GolfClient.tick();
            Z11Sfeer.tick();
            Z11DecorClient.tick();
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> Z11GolfClient.frame());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterTranslucentBlocks e) -> Z11Ankers.teken(e));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (ViewportEvent.RenderFog e) -> Z11Sfeer.mist(e));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (ViewportEvent.ComputeFogColor e) -> Z11Sfeer.kleur(e));
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getChunk() instanceof LevelChunk c && c.getLevel() != null && c.getLevel().isClientSide()) {
                Z11GolfClient.geladen(c);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            Z11Kleur.Client.wis();
            Z11GolfClient.stop();
            Z11DecorClient.wis();
            Z11Ankers.vergeet();
            if (Minecraft.getInstance().level == null) {
                Z11DecorRenderer.vergeet();
            }
        });
    }
}
