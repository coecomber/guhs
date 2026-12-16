package nl.juiced.guhs.feature.guhscape.skill.bos.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.guhscape.client.GsContextMenu;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiStaat;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsBosItems;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsBosPayloads;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsJagen;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsKoken;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsValBlok;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsVisplek;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsVissen;

/**
 * Client side of skills-bos: the fishing spot has no body (only its own particles), and the kern's right-click menu gets our lines
 * for what is under the cursor ({@link #regels}, one line in GsInvoer): "Netten Visplek" / "Aasvissen Visplek", "Koken-op Vuur",
 * "Gebruik -> Fornuis" (with an item chosen with "Gebruik"), "Controleren Vogelstrik"... The default action goes on top (left click).
 * A question of the server ({@link GsBosPayloads.Keuze}) opens as a small menu at the mouse.
 */
public final class GsBosClient {
    static final int CYAAN = 0xFF00FFFF, GEEL = 0xFFFFFF00;
    static final double BEREIK = 90;

    private GsBosClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(GsBosItems.VISPLEK.get(), NoopRenderer::new));
        GsBosPayloads.keuzeOntvanger = p -> Minecraft.getInstance().execute(() -> keuze(p.regels()));
    }

    /** The server asks: a menu at the mouse, a line answers with {@code bos_keuze:<n>}. */
    static void keuze(List<Component> teksten) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        List<GsMenuRegel> l = new ArrayList<>();
        for (int i = 0; i < teksten.size(); i++) {
            int n = i;
            l.add(new GsMenuRegel(teksten.get(i), null, () -> stuur("bos_keuze:" + n, -1, Minecraft.getInstance().player.blockPosition())));
        }
        double x = mc.mouseHandler.getScaledXPos(mc.getWindow()), y = mc.mouseHandler.getScaledYPos(mc.getWindow());
        GsContextMenu.open((int) Math.round(x), (int) Math.round(y), l);
    }

    /** Adds our menu lines for what is under this GUI point (main action on top, examine at the bottom). */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        Vec3 van = s[0], naar = van.add(s[1].scale(BEREIK));
        BlockHitResult blok = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level, van, naar);
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? BEREIK : blok.getLocation().distanceTo(van);
        List<GsMenuRegel> boven = new ArrayList<>(), onder = new ArrayList<>();
        // a fishing spot along the ray (on the water: the ray through it hits the river bed behind it, so it is in front)
        GsVisplek plek = visplek(level, van, naar, blokAfstand);
        int gekozen = GsUiStaat.gekozenVak();
        if (plek != null) {
            Component naam = Component.translatable("gui.guhs.guhscape.bos.visplek").withColor(CYAAN);
            List<GsVissen.Methode> m = plek.soort().methodes;
            for (int i = 0; i < m.size(); i++) {
                boven.add(regel("gui.guhs.guhscape.bos.actie." + m.get(i).werkwoord, naam, "bos_vis:" + i, plek.getId(), plek.blockPosition()));
            }
            onder.add(regel("gui.guhs.guhscape.actie.onderzoeken", naam, "bos_onderzoek", plek.getId(), plek.blockPosition()));
        }
        if (blok.getType() == HitResult.Type.BLOCK) {
            BlockPos b = blok.getBlockPos();
            BlockState st = level.getBlockState(b);
            GsKoken.Bron bron = GsKoken.bron(st);
            GsJagen.ValSoort val = GsJagen.ValSoort.van(st);
            if (bron != null) {
                Component naam = Component.translatable("gui.guhs.guhscape.bos." + (bron == GsKoken.Bron.VUUR ? "vuur" : "fornuis")).withColor(CYAAN);
                if (gekozen >= 0) {
                    boven.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.bos.actie.gebruik_op"), naam, () -> {
                        stuur("bos_kook:" + gekozen, -1, b);
                        GsUiStaat.wisGekozen();
                    }));
                }
                boven.add(regel("gui.guhs.guhscape.bos.actie.koken", naam, "bos_kook", -1, b));
                onder.add(regel("gui.guhs.guhscape.actie.onderzoeken", naam, "bos_onderzoek", -1, b));
            } else if (val != null) {
                boolean vol = st.getValue(GsValBlok.VOL);
                Component naam = Component.translatable("gui.guhs.guhscape.bos." + val.name().toLowerCase()).withColor(CYAAN);
                if (vol) {
                    boven.add(regel("gui.guhs.guhscape.bos.actie.controleren", naam, "bos_val", -1, b));
                    boven.add(regel("gui.guhs.guhscape.bos.actie.vrijlaten", naam, "bos_val_vrij", -1, b));
                } else {
                    boven.add(regel("gui.guhs.guhscape.bos.actie.weghalen", naam, "bos_val", -1, b));
                }
                onder.add(regel("gui.guhs.guhscape.actie.onderzoeken", naam, "bos_onderzoek", -1, b));
            }
        }
        uit.addAll(0, boven);
        uit.addAll(onder);
    }

    private static GsMenuRegel regel(String actie, Component doel, String soort, int entity, BlockPos pos) {
        return new GsMenuRegel(Component.translatable(actie), doel, () -> stuur(soort, entity, pos));
    }

    /** The fishing spot the ray passes first (not behind a block), or null. */
    @Nullable
    static GsVisplek visplek(ClientLevel level, Vec3 van, Vec3 naar, double blokAfstand) {
        Vec3 richting = naar.subtract(van).normalize();
        AABB zoek = new AABB(van, van.add(richting.scale(Math.min(BEREIK, blokAfstand + 2)))).inflate(1.0);
        GsVisplek best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (GsVisplek v : level.getEntitiesOfClass(GsVisplek.class, zoek, v -> !v.isRemoved() && nl.juiced.guhs.feature.guhscape.client.GsPicker.zichtbaar(v))) {
            AABB doos = v.getBoundingBox().inflate(0.15, 0.35, 0.15);
            Optional<Vec3> raak = doos.clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 1.0 && a < bestAfstand) {
                    best = v;
                    bestAfstand = a;
                }
            }
        }
        return best;
    }

    private static void stuur(String actie, int entity, BlockPos pos) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, entity, pos));
    }
}
