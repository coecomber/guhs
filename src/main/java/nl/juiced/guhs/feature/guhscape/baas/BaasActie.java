package nl.juiced.guhs.feature.guhscape.baas;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * The bosses' own menu actions (kern's click, {@code baas_*}: one line in GsKlikken): walk to a melee spot, then
 * <ul>
 *   <li>{@code baas_snoei} "Snoeien" a {@link Stekje} (a pruning shear or an axe: cut off at once);</li>
 *   <li>{@code baas_knoflook} "Knoflook voorhouden" to {@link BaronBloedworst} (one knoflookteen: 10 damage, weakened);</li>
 *   <li>{@code baas_staak} "Staken" the baron while he lies down healing (a houten staak and a hamer; the stake is used up).</li>
 * </ul>
 */
public class BaasActie implements GsActie {
    private final Entity doel;
    private final String actie;

    public BaasActie(Entity doel, String actie) {
        this.doel = doel;
        this.actie = actie;
    }

    public static void klik(ServerPlayer p, String actie, @Nullable Entity e) {
        if (e == null || e.isRemoved()) {
            return;
        }
        switch (actie) {
            case "baas_snoei" -> {
                if (!(e instanceof Stekje)) {
                    return;
                }
                if (!Stekje.kanSnoeien(p)) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.baas.mosmoeke.geen_schaar");
                    return;
                }
            }
            case "baas_knoflook" -> {
                if (!(e instanceof BaronBloedworst)) {
                    return;
                }
                if (Bazen.aantal(p, "guhs:gs_knoflookteen") == 0) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.baas.baron_bloedworst.geen_knoflook");
                    return;
                }
            }
            case "baas_staak" -> {
                if (!(e instanceof BaronBloedworst)) {
                    return;
                }
                if (Bazen.aantal(p, "guhs:gs_houten_staak") == 0 || Bazen.aantal(p, "guhs:gs_hamer") == 0) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.baas.baron_bloedworst.geen_staak");
                    return;
                }
            }
            default -> {
                return;
            }
        }
        GsTick.vervang(p, new BaasActie(e, actie));
    }

    private BlockPos tile() {
        if (doel instanceof GsBaas b) {
            return b.tile;
        }
        if (doel instanceof Stekje s) {
            return s.gsBrein().tile();
        }
        return doel.blockPosition();
    }

    @Override
    public Stand tick(ServerPlayer p, long nu) {
        if (doel.isRemoved() || doel.level() != p.level() || doel instanceof Stekje s && !s.gsBrein().levend()) {
            return Stand.KLAAR;
        }
        BlockPos daar = tile();
        GsVechter v = (GsVechter) doel;
        GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> v.gsMeleePlek(t, daar), daar, doel);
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

    /** The action itself (next to it). */
    void doe(ServerPlayer p) {
        switch (actie) {
            case "baas_snoei" -> {
                if (doel instanceof Stekje s && Stekje.kanSnoeien(p)) {
                    s.snoei(p);
                    GsBericht.stuur(p, "gui.guhs.guhscape.baas.mosmoeke.gesnoeid");
                }
            }
            case "baas_knoflook" -> {
                if (doel instanceof BaronBloedworst b && Bazen.aantal(p, "guhs:gs_knoflookteen") > 0 && b.knoflook(p)) {
                    neem(p, "guhs:gs_knoflookteen");
                }
            }
            case "baas_staak" -> {
                if (doel instanceof BaronBloedworst b && Bazen.aantal(p, "guhs:gs_houten_staak") > 0 && Bazen.aantal(p, "guhs:gs_hamer") > 0 && b.staak(p)) {
                    neem(p, "guhs:gs_houten_staak");
                }
            }
            default -> {
            }
        }
    }

    private static void neem(ServerPlayer p, String id) {
        Item it = Bazen.item(id);
        if (it != null) {
            GsInventaris.verwijder(p, it, 1);
        }
    }

    @Override
    public void gestopt(ServerPlayer p) {
        GsTick.loper(p).kijkNaar(null);
    }
}
