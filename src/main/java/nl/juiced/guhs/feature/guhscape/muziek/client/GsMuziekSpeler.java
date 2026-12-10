package nl.juiced.guhs.feature.guhscape.muziek.client;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.guhscape.client.GsLoginScherm;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekGebied;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekGebieden;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekNummer;

/**
 * Guhscape music (client): which track should play now, and the crossfade to it (2 s out, 2 s in, overlapping).
 * <ul>
 *   <li>the retro guh-pc's login screen open: "inloggen";</li>
 *   <li>in {@code guhs:guhscape}: Automatisch = the track of the area you stand in (outside every area the last one keeps
 *   playing, as in the genre), Handmatig = the track clicked in the list (looping), Willekeurig = a random unlocked track, the
 *   next one when it ends;</li>
 *   <li>elsewhere, or volume "uit": nothing (the vanilla music is free again).</li>
 * </ul>
 */
final class GsMuziekSpeler {
    static final int FADE = 40;
    /** The unlocked tracks (synced by the server; the free ones before the first sync). */
    static final Set<GsMuziekNummer> VRIJ = EnumSet.noneOf(GsMuziekNummer.class);

    @Nullable
    private static GsMuziekLus huidig;
    private static final List<GsMuziekLus> UIT = new ArrayList<>();
    /** The last area track (Automatisch), the clicked track (Handmatig), the shuffled one (Willekeurig). */
    @Nullable
    private static GsMuziekNummer gebiedNummer, gekozen, willekeurig;
    /** A track that did not start (missing file): not retried until the wanted track changes. */
    @Nullable
    private static GsMuziekNummer mislukt;
    private static final RandomSource RANDOM = RandomSource.create();

    static {
        standaard();
    }

    private GsMuziekSpeler() {
    }

    static void standaard() {
        VRIJ.clear();
        for (GsMuziekNummer n : GsMuziekNummer.values()) {
            if (n.standaardVrij()) {
                VRIJ.add(n);
            }
        }
    }

    /** What plays right now (null = nothing of ours). */
    @Nullable
    static GsMuziekNummer speelt() {
        return huidig == null || huidig.gaatUit() ? null : huidig.nummer;
    }

    /** Is our music busy (so the vanilla music must stay quiet)? */
    static boolean actief() {
        Minecraft mc = Minecraft.getInstance();
        return huidig != null || mc.screen instanceof GsLoginScherm || mc.player != null && GsKern.isInGuhscape(mc.player);
    }

    /** A click in the list: play this track (switches to Handmatig, as in the genre). */
    static void kies(GsMuziekNummer n) {
        if (!VRIJ.contains(n)) {
            return;
        }
        gekozen = n;
        if (GsMuziekInstellingen.modus != GsMuziekInstellingen.Modus.HANDMATIG) {
            GsMuziekInstellingen.modus = GsMuziekInstellingen.Modus.HANDMATIG;
            GsMuziekInstellingen.bewaar();
        }
    }

    static void modusGewijzigd() {
        willekeurig = null;
        if (GsMuziekInstellingen.modus == GsMuziekInstellingen.Modus.HANDMATIG && gekozen == null) {
            gekozen = speelt();
        }
    }

    @Nullable
    private static GsMuziekNummer gewenst(Minecraft mc) {
        if (GsMuziekInstellingen.volume <= 0) {
            return null;
        }
        if (mc.screen instanceof GsLoginScherm) {
            return GsMuziekNummer.INLOGGEN;
        }
        if (mc.player == null || !GsKern.isInGuhscape(mc.player)) {
            gebiedNummer = null;
            return null;
        }
        GsMuziekGebied g = GsMuziekGebieden.op(mc.player.blockPosition());
        if (g != null) {
            gebiedNummer = g.nummer();
        }
        return switch (GsMuziekInstellingen.modus) {
            case AUTOMATISCH -> gebiedNummer;
            case HANDMATIG -> gekozen != null && VRIJ.contains(gekozen) ? gekozen : gebiedNummer;
            case WILLEKEURIG -> {
                if (willekeurig == null || !VRIJ.contains(willekeurig)) {
                    willekeurig = schud(null);
                }
                yield willekeurig;
            }
        };
    }

    /** A random unlocked track, not {@code niet} when there is another one. */
    @Nullable
    private static GsMuziekNummer schud(@Nullable GsMuziekNummer niet) {
        List<GsMuziekNummer> l = new ArrayList<>(VRIJ);
        l.remove(GsMuziekNummer.INLOGGEN);   // (the login tune belongs to the login screen)
        if (l.size() > 1 && niet != null) {
            l.remove(niet);
        }
        return l.isEmpty() ? null : l.get(RANDOM.nextInt(l.size()));
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        UIT.removeIf(GsMuziekLus::klaar);
        boolean shuffle = GsMuziekInstellingen.modus == GsMuziekInstellingen.Modus.WILLEKEURIG && !(mc.screen instanceof GsLoginScherm);
        if (huidig != null && huidig.klaar()) {
            if (shuffle && huidig.nummer == willekeurig && !huidig.isLooping()) {
                willekeurig = schud(huidig.nummer);   // (ended by itself: the next one)
            } else if (huidig.isLooping()) {
                mislukt = huidig.nummer;              // (a loop never ends by itself: the file is missing or broken)
            }
            huidig = null;
        }
        GsMuziekNummer doel = gewenst(mc);
        if (doel != mislukt) {
            mislukt = null;
        }
        GsMuziekNummer nu = huidig == null ? null : huidig.nummer;
        boolean lus = !shuffle;
        if (doel == nu && (huidig == null || huidig.isLooping() == lus)) {
            return;
        }
        if (huidig != null) {
            huidig.uit(FADE);
            UIT.add(huidig);
            huidig = null;
        }
        if (doel != null && doel != mislukt) {
            mc.getMusicManager().stopPlaying();
            huidig = new GsMuziekLus(doel, lus, nu == null ? 20 : FADE);
            mc.getSoundManager().play(huidig);
        }
    }

    /** Everything off at once (logging out). */
    static void stopAlles() {
        if (huidig != null) {
            huidig.stopNu();
        }
        for (GsMuziekLus l : UIT) {
            l.stopNu();
        }
        UIT.clear();
        huidig = null;
        gebiedNummer = null;
        gekozen = null;
        willekeurig = null;
        mislukt = null;
    }
}
