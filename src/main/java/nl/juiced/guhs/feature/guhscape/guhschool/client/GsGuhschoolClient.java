package nl.juiced.guhs.feature.guhscape.guhschool.client;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.guhschool.GsGids;
import nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool;
import nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschoolPayloads;
import nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * Client side of the Guhschool: the guides are drawn as guhs (GuhRenderer), the kern's menu gets "Praten-met &lt;gids&gt;" (default,
 * top line), "Overslaan Guhschool" (on Juf Wijsvinger) and "Onderzoeken &lt;gids&gt;", and on the boat "Instappen Bootje"
 * ({@link #regels}: one line in GsInvoer.regels); the choice screen opens as soon as no other screen (the guh creator) is open; the
 * boat ride's fade is drawn above everything.
 */
public final class GsGuhschoolClient {
    static final int GEEL = 0xFFFFFF00, CYAAN = 0xFF00FFFF;
    /** The choice screen waits for the guh creator to close. */
    private static boolean keuzeWacht;
    /** The fade: start (ms), and the three parts in ms. */
    private static long fadeStart = -1;
    private static int fadeUit, fadeZwart, fadeIn;

    private GsGuhschoolClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(GsGuhschool.GIDS.get(), GuhRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Guhs.id("gs_guhschool_fade"), GsGuhschoolClient::fade));
        GsGuhschoolPayloads.keuzeOntvanger = k -> keuzeWacht = true;
        GsGuhschoolPayloads.fadeOntvanger = f -> {
            fadeStart = System.currentTimeMillis();
            fadeUit = f.uit() * 50;
            fadeZwart = f.zwart() * 50;
            fadeIn = f.in() * 50;
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (keuzeWacht && mc.player != null && mc.screen == null && GsKern.isInGuhscape(mc.player)) {
                keuzeWacht = false;
                mc.setScreen(new GsGuhschoolKeuzeScherm());
            }
            kijk(mc);
        });
    }

    // =====================================================================================================================
    // the menu
    // =====================================================================================================================

    /** Adds the Guhschool's menu lines for what is under this GUI point to the kern's list (default first, onderzoeken last). */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !GsKern.isInGuhscape(mc.player)) {
            return;
        }
        GsGids g = onder(gx, gy);
        laatsteGids = g == null ? null : g.gidsId();   // (the menu that opens next is this guide's: "rechtsklik" for the tutorial)
        if (g != null) {
            MutableComponent naam = g.getCustomName() != null ? g.getCustomName().copy() : Component.translatable("entity.guhs.gs_gids_guh").copy();
            Component doel = naam.withColor(GEEL);
            int id = g.getId();
            BlockPos pos = g.blockPosition();
            uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.praten"), doel, () -> stuur("praat", id, pos)));
            if ("juf_wijsvinger".equals(g.gidsId())) {
                uit.add(1, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.guhschool.actie.overslaan"),
                        Component.translatable("gui.guhs.guhscape.guhschool.naam").withColor(CYAAN), () -> stuur("overslaan", id, pos)));
            }
            uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), doel, () -> stuur("onderzoek", id, pos)));
            return;
        }
        BlockPos b = blokOnder(gx, gy);
        String oefen = b == null ? null : GsTutorialPlekken.soortOp(b);
        if (oefen != null) {
            // golf 3 tutorial: the stand-ins (TODO gevecht: dummy, target, Gerrit and the altar get the real combat / prayer / magic)
            Component doel = GsTutorialPlekken.naam(oefen).copy().withColor(CYAAN);
            uit.add(0, new GsMenuRegel(GsTutorialPlekken.werkwoord(oefen), doel, () -> stuur("tut_" + oefen, -1, b)));
            return;
        }
        if (b != null && GsGuhschool.isBoot(b)) {
            Component doel = Component.translatable("gui.guhs.guhscape.guhschool.boot").withColor(CYAAN);
            uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.guhschool.actie.instappen"), doel, () -> stuur("instappen", -1, b)));
            uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), doel, () -> stuur("onderzoek", -1, b)));
        }
    }

    // =====================================================================================================================
    // what the tutorial needs to know from the client (golf 3): camera turned, zoomed, the open tab, a right click on a guide
    // =====================================================================================================================

    private static float laatsteYaw = Float.NaN, gedraaid;
    private static double zoomRef = -1;
    private static int zooms;
    private static int laatsteTab = -1;
    private static boolean menuOpen;
    @Nullable
    private static String laatsteGids;

    /** Every client tick on the island: reports to the server (GsGuhschoolPayloads.Meld), each only when something happened. */
    static void kijk(Minecraft mc) {
        if (mc.player == null || mc.level == null || !GsKern.isInGuhscape(mc.player)
                || !GsGuhschool.doos(GsGuhschool.oorsprong()).inflate(4, 10, 4).contains(mc.player.position())) {
            laatsteYaw = Float.NaN;
            laatsteTab = -1;
            return;
        }
        float yaw = GsCamera.yaw();
        if (!Float.isNaN(laatsteYaw)) {
            gedraaid += Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - laatsteYaw));
            if (gedraaid >= 90f) {
                gedraaid = 0;
                meld("camera");
            }
        }
        laatsteYaw = yaw;
        GsCamera.Stand st = GsCamera.stand(1f);
        if (st != null) {
            Vec3 c = new Vec3(st.x(), st.y(), st.z());
            double d = c.distanceTo(mc.player.position().add(0, GsCamera.MIDDEN_HOOGTE, 0));
            if (zoomRef < 0) {
                zoomRef = d;
            } else if (Math.abs(d - zoomRef) > 1.5) {
                zoomRef = d;
                if (++zooms >= 2) {
                    zooms = 0;
                    meld("zoom");
                }
            }
        }
        int tab = nl.juiced.guhs.feature.guhscape.client.ui.GsUiBrug.tab();
        if (tab != laatsteTab) {
            laatsteTab = tab;
            meld("tab." + tab);
        }
        boolean open = nl.juiced.guhs.feature.guhscape.client.GsContextMenu.isOpen();
        if (open && !menuOpen && laatsteGids != null) {
            meld("rechtsklik." + laatsteGids);
        }
        menuOpen = open;
    }

    private static void meld(String wat) {
        ClientPacketDistributor.sendToServer(new GsGuhschoolPayloads.Meld(wat));
    }

    private static void stuur(String actie, int entity, BlockPos pos) {
        ClientPacketDistributor.sendToServer(new GsGuhschoolPayloads.Klik(actie, entity, pos));
    }

    /** The guide the ray through the cursor hits first (not behind a block), or null. */
    @Nullable
    static GsGids onder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Vec3[] s = GsCamera.straal(gx, gy);
        double bereik = 90;
        Vec3 van = s[0], naar = van.add(s[1].scale(bereik));
        BlockHitResult blok = level.clip(new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? bereik : blok.getLocation().distanceTo(van);
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(bereik, blokAfstand + 2)))).inflate(1.5);
        GsGids best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (GsGids g : level.getEntitiesOfClass(GsGids.class, zoek, g -> !g.isRemoved())) {
            Optional<Vec3> raak = g.getBoundingBox().inflate(0.2).clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.8 && a < bestAfstand) {
                    best = g;
                    bestAfstand = a;
                }
            }
        }
        return best;
    }

    /** The block the ray through the cursor hits (for the boat), or null. */
    @Nullable
    static BlockPos blokOnder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        Vec3[] s = GsCamera.straal(gx, gy);
        Vec3 van = s[0], naar = van.add(s[1].scale(90));
        BlockHitResult blok = mc.level.clip(new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        return blok.getType() == HitResult.Type.MISS ? null : blok.getBlockPos();
    }

    // =====================================================================================================================
    // the boat ride's fade
    // =====================================================================================================================

    private static void fade(GuiGraphicsExtractor g, DeltaTracker dt) {
        if (fadeStart < 0) {
            return;
        }
        long t = System.currentTimeMillis() - fadeStart;
        float a;
        if (t < fadeUit) {
            a = t / (float) Math.max(1, fadeUit);
        } else if (t < fadeUit + fadeZwart) {
            a = 1f;
        } else if (t < fadeUit + fadeZwart + fadeIn) {
            a = 1f - (t - fadeUit - fadeZwart) / (float) Math.max(1, fadeIn);
        } else {
            fadeStart = -1;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int alpha = Math.max(0, Math.min(255, Math.round(a * 255)));
        g.fill(0, 0, w, h, alpha << 24);
        if (a > 0.6f) {
            Component tekst = Component.translatable("gui.guhs.guhscape.guhschool.varen_bezig");
            int ta = Math.round((a - 0.6f) / 0.4f * 255);
            g.text(mc.font, tekst, (w - mc.font.width(tekst)) / 2, h / 2 - 4, (Math.max(4, ta) << 24) | 0xF2E6C8, false);
        }
    }
}
