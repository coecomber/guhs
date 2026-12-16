package nl.juiced.guhs.feature.guhscape.baas3;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * The menu action of pakket baas3 (kern's click, {@code baas3_*}: one line in GsKlikken): {@code baas3_verban} "Verbannen" a sagging
 * {@link Prutsel}: walk to a melee spot of his 2 x 2, then he is banished.
 */
public class Baas3Actie implements GsActie {
    private final Prutsel doel;

    public Baas3Actie(Prutsel doel) {
        this.doel = doel;
    }

    public static void klik(ServerPlayer p, String actie, @Nullable Entity e) {
        if (!"baas3_verban".equals(actie) || !(e instanceof Prutsel pr) || pr.isRemoved()) {
            return;
        }
        if (!pr.verzwakt) {
            GsBericht.stuur(p, "gui.guhs.guhscape.baas3.prutsel.te_kwiek");
            return;
        }
        GsTick.vervang(p, new Baas3Actie(pr));
    }

    @Override
    public Stand tick(ServerPlayer p, long nu) {
        if (doel.isRemoved() || doel.level() != p.level() || doel.dood) {
            return Stand.KLAAR;
        }
        BlockPos daar = doel.tile;
        GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> doel.gsMeleePlek(t, daar), daar, doel);
        if (u == GsBeweging.Uitkomst.VAST) {
            GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
            return Stand.KLAAR;
        }
        if (u == GsBeweging.Uitkomst.ONDERWEG) {
            return Stand.BEZIG;
        }
        GsTick.loper(p).kijkNaar(doel.position().add(0, doel.getBbHeight() * 0.5, 0));
        p.swing(InteractionHand.MAIN_HAND, true);
        doe(p);
        return Stand.KLAAR;
    }

    /** The action itself (next to him). */
    void doe(ServerPlayer p) {
        doel.verban(p);
    }

    @Override
    public void gestopt(ServerPlayer p) {
        GsTick.loper(p).kijkNaar(null);
    }
}
