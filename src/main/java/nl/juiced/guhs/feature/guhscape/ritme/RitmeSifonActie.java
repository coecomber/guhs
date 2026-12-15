package nl.juiced.guhs.feature.guhscape.ritme;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/** "Omdraaien Sifon": walk up next to the siphon (not diagonally), then turn it, that same tick ({@link RitmeFasen#draaiOm}). */
public record RitmeSifonActie(BlockPos sifon) implements GsActie {
    @Override
    public Stand tick(ServerPlayer p, long tick) {
        RitmeArena.Sessie s = RitmeArena.sessie(p);
        if (s == null || s.fase != RitmeArena.Fase.SIFON || !s.sifons.contains(sifon) || s.sifonsOm.contains(sifon)) {
            return Stand.KLAAR;
        }
        GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, sifon.atY(t.getY())), sifon, sifon);
        if (u == GsBeweging.Uitkomst.ONDERWEG) {
            return Stand.BEZIG;
        }
        if (u == GsBeweging.Uitkomst.VAST) {
            GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
            return Stand.KLAAR;
        }
        GsTick.loper(p).kijkNaar(Vec3.atCenterOf(sifon));
        p.swing(InteractionHand.MAIN_HAND, true);
        RitmeFasen.draaiOm((ServerLevel) p.level(), s, p, sifon);
        return Stand.KLAAR;
    }
}
