package nl.juiced.guhs.feature.wereld;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.guhpixel.Kluis;
import nl.juiced.guhs.feature.guhpixel.Sessies;
import nl.juiced.guhs.feature.guhpixel.Vertrek;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhwinter.lootjes.Bouwkist;
import nl.juiced.guhs.feature.snuffel.Eiland;
import nl.juiced.guhs.feature.snuffel.Hondvorm;
import nl.juiced.guhs.feature.snuffel.SnuffelKluis;
import nl.juiced.guhs.feature.vadsrijk.kern.KernEvents;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * Every place of the mod where a player has ANOTHER inventory than at home (1.14.1). Each of them puts the ordinary things away in
 * its own way and at its own moment, and that goes wrong when somebody travels from one straight into another ({@code /home},
 * {@code /back}, {@code /tpa}, {@code /tp}): the second one stashes what the first one left in the pockets and takes it for the
 * ordinary things, and the first one then gives the real ones back on the wrong side.
 * <p>
 * The one rule, for every pair and every direction: <b>the old one unpacks completely before the new one packs.</b> So there is
 * never more than one of them active, and what any of them puts away is always the real home inventory. {@link #reis} sees to it,
 * first of all listeners, whenever somebody arrives in a world that has an inventory of its own. A journey to or from home does
 * not need it: there the places themselves do what they always did.
 * <p>
 * <b>A new place with its own inventory signs up here</b> ({@link #meldAan}, while registering) and is then safe with all others;
 * the game test {@code EigenTassenGameTests.alleParen} walks every pair there and back. Give it its own side in that test as well.
 */
public final class EigenTassen {
    private static final Logger LOG = LogUtils.getLogger();

    /**
     * {@code heeft}: does it hold this player's things now; {@code hoort}: is the player in its world, where it will pack by itself
     * on arrival (false when that happens later, like a game that still has to start); {@code uit}: give everything back, now.
     */
    public record Tas(String id, Predicate<ServerPlayer> heeft, Predicate<ServerPlayer> hoort, Consumer<ServerPlayer> uit) {
    }

    public static final String VADSRIJK = "vadsrijk", GUHSCAPE = "guhscape", SNUFFEL = "snuffeleiland", GUHPIXEL = "guhpixel", BOUWVELD = "bouwveld";

    private static final List<Tas> ALLE = new CopyOnWriteArrayList<>(List.of(
            new Tas(VADSRIJK, p -> Spelers.data(p).binnen, Vadsrijk::in, KernEvents::verzoen),
            new Tas(GUHSCAPE, p -> GsSpelerData.van(p).binnen, GsKern::isInGuhscape, GsKern::verzoen),
            new Tas(SNUFFEL, SnuffelKluis::heeft, Eiland::in, p -> {
                Hondvorm.controleer(p);
                if (SnuffelKluis.heeft(p) && !Eiland.in(p)) {
                    SnuffelKluis.herstel(p);                               // (a safe without a dog: a leftover)
                }
            }),
            new Tas(GUHPIXEL, Kluis::heeft, p -> false, p -> {
                Sessies.verlaat(p, Vertrek.DIMENSIE);
                Kluis.herstel(p);                                          // (does nothing when the game gave it back)
            }),
            new Tas(BOUWVELD, Bouwkist::bouwt, p -> false, Bouwkist::herstel)));

    private EigenTassen() {
    }

    /** Before anybody else hears that a player changed worlds, logged in or respawned. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerChangedDimensionEvent e) -> reis(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedInEvent e) -> reis(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerRespawnEvent e) -> reis(e.getEntity()));
    }

    private static void reis(Player speler) {
        if (speler instanceof ServerPlayer p) {
            reis(p);
        }
    }

    /** Signs up a place with its own inventory. */
    public static void meldAan(Tas t) {
        if (ALLE.stream().anyMatch(x -> x.id().equals(t.id()))) {
            throw new IllegalStateException("Dubbele eigen tas: " + t.id());
        }
        ALLE.add(t);
    }

    public static List<Tas> alle() {
        return List.copyOf(ALLE);
    }

    /** Does any place but this one ({@code null}: any at all) hold this player's things? */
    public static boolean andere(ServerPlayer p, @Nullable String behalve) {
        for (Tas t : ALLE) {
            if (!t.id().equals(behalve) && t.heeft().test(p)) {
                return true;
            }
        }
        return false;
    }

    /** Which places (but this one) hold this player's things now; for the log. */
    public static List<String> wie(ServerPlayer p, @Nullable String behalve) {
        return ALLE.stream().filter(t -> !t.id().equals(behalve) && t.heeft().test(p)).map(Tas::id).toList();
    }

    /** Every place but this one gives back what it holds. False: one of them could not, so nobody else may pack now. */
    public static boolean pakUit(ServerPlayer p, @Nullable String behalve) {
        boolean goed = true;
        for (Tas t : ALLE) {
            if (t.id().equals(behalve) || !t.heeft().test(p)) {
                continue;
            }
            try {
                t.uit().accept(p);
            } catch (RuntimeException e) {
                LOG.error("Eigen tas {}: teruggeven aan {} ging mis", t.id(), p.getScoreboardName(), e);
            }
            goed &= !t.heeft().test(p);
        }
        return goed;
    }

    /** (first thing after a change of world, a login or a respawn) Straight from one such place into another: the old one first. */
    public static void reis(ServerPlayer p) {
        if (p.isDeadOrDying() || p.hasDisconnected()) {
            return;
        }
        for (Tas t : ALLE) {
            if (t.hoort().test(p)) {
                if (andere(p, t.id()) && pakUit(p, t.id())) {
                    LOG.info("Eigen tassen: {} ging rechtstreeks naar {}; eerst is alles van de vorige plek teruggegeven", p.getScoreboardName(), t.id());
                }
                return;
            }
        }
    }
}
