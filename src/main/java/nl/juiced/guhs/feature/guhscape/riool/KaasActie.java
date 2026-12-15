package nl.juiced.guhs.feature.guhscape.riool;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * "Wegtrappen" / "Oppakken" on a {@link Kaasbrok}: walk next to it (or onto it), then kick it away (gone) or put it in the inventory
 * as a {@code gs_kaasbrokje} (a snack, heals 4). Not any more once the Rattenkoning has his teeth in it.
 */
public class KaasActie implements GsActie {
    private final Kaasbrok kaas;
    private final boolean trap;

    public KaasActie(Kaasbrok kaas, boolean trap) {
        this.kaas = kaas;
        this.trap = trap;
    }

    /** The kern's click ({@code riool_trap}, {@code riool_pak}, {@code riool_onderzoek}): one line in GsKlikken. */
    public static void klik(ServerPlayer p, String actie, @Nullable Entity e) {
        if (!(e instanceof Kaasbrok k) || !k.levend()) {
            return;
        }
        if ("riool_onderzoek".equals(actie)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.riool.onderzoek.kaasbrok");
            return;
        }
        GsTick.vervang(p, new KaasActie(k, "riool_trap".equals(actie)));
    }

    @Override
    public Stand tick(ServerPlayer p, long nu) {
        if (!kaas.levend() || kaas.level() != p.level()) {
            return Stand.KLAAR;
        }
        BlockPos k = kaas.tile;
        GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.afstand(t, k) <= 1 && Math.abs(t.getY() - k.getY()) <= 1, k, kaas);
        if (u == GsBeweging.Uitkomst.VAST) {
            GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
            return Stand.KLAAR;
        }
        if (u == GsBeweging.Uitkomst.ONDERWEG) {
            return Stand.BEZIG;
        }
        return doe(p) ? Stand.KLAAR : Stand.KLAAR;
    }

    /** Kick or take it now (next to it). False when it could not. */
    public boolean doe(ServerPlayer p) {
        if (!kaas.levend()) {
            return false;
        }
        if (kaas.wordtGegeten) {
            GsBericht.stuur(p, "gui.guhs.guhscape.riool.kaas_bezet");
            return false;
        }
        ServerLevel level = (ServerLevel) p.level();
        if (trap) {
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            level.sendParticles(ParticleTypes.WAX_ON, kaas.getX(), kaas.getY() + 0.3, kaas.getZ(), 14, 0.3, 0.3, 0.3, 0.2);
            level.sendParticles(ParticleTypes.POOF, kaas.getX(), kaas.getY() + 0.3, kaas.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
            level.playSound(null, kaas.getX(), kaas.getY(), kaas.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 0.7f);
            GsBericht.stuur(p, "gui.guhs.guhscape.riool.kaas_getrapt");
        } else {
            if (!GsInventaris.voegToe(p, new ItemStack(RioolFeature.KAASBROKJE.get()))) {
                GsBericht.stuur(p, "gui.guhs.guhscape.riool.kaas_vol");
                return false;
            }
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 0.8f);
            GsBericht.stuur(p, "gui.guhs.guhscape.riool.kaas_gepakt");
        }
        kaas.discard();
        return true;
    }
}
