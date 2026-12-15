package nl.juiced.guhs.feature.guhscape.skill.berg.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergBlokken;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergPayloads;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRune;

/**
 * Client side of skills-berg: the right-click menu lines for our blocks ({@link #regels}: one line in GsInvoer.regels) and the make
 * screen ({@link GsMaakScherm}) when the server opens it.
 * <ul>
 *   <li>a full rock: "Mijnen Koperrots" (default, top line); an empty one only "Onderzoeken Lege rots";</li>
 *   <li>oven "Smelten", anvil "Smeden", wheel "Vormen", kiln "Bakken", barrel "Natmaken", altar "Runen-maken";</li>
 *   <li>always "Onderzoeken &lt;naam&gt;" at the bottom.</li>
 * </ul>
 */
public final class GsBergClient {
    static final int CYAAN = 0xFF00FFFF;

    private GsBergClient() {
    }

    public static void init(IEventBus modBus) {
        GsBergPayloads.schermOntvanger = s -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new GsMaakScherm(s)));
    }

    /** Adds our menu lines for what is under this GUI point (the default action first, "Onderzoeken" last). */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        Vec3 van = s[0], naar = van.add(s[1].scale(90));
        BlockHitResult hit = level.clip(new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState st = level.getBlockState(pos);
        String actie;
        Component naam;
        String doe;
        if (st.getBlock() instanceof GsBergBlokken.Rots) {
            boolean vol = st.getValue(GsBergBlokken.Rots.VOL);
            naam = Component.translatable(vol ? st.getValue(GsBergBlokken.Rots.SOORT).naamSleutel() : "gui.guhs.guhscape.berg.rots.leeg").withColor(CYAAN);
            actie = vol ? "gui.guhs.guhscape.berg.actie.mijnen" : null;
            doe = "berg_mijn";
        } else if (st.getBlock() instanceof GsBergBlokken.Altaar) {
            GsRune r = st.getValue(GsBergBlokken.Altaar.RUNE);
            naam = Component.translatable(r.altaarSleutel()).withColor(CYAAN);
            actie = "gui.guhs.guhscape.berg.actie.runen_maken";
            doe = "berg_runen";
        } else {
            Station station = GsBergBlokken.station(st);
            if (station == null) {
                return;
            }
            naam = Component.translatable("gui.guhs.guhscape.berg.station." + station.id).withColor(CYAAN);
            actie = "gui.guhs.guhscape.berg.actie." + station.id;
            doe = "berg_station";
        }
        if (actie != null) {
            uit.add(0, new GsMenuRegel(Component.translatable(actie), naam, () -> stuur(doe, pos)));
        }
        uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), naam, () -> stuur("berg_onderzoek", pos)));
    }

    static void stuur(String actie, BlockPos pos) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, -1, pos));
    }
}
