package nl.juiced.guhs.feature.vadsrijk.rijdier;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * T-RIJDIER: Vahoegje, the baby dragon from zone 3, grows with the story (WERELDVERHAAL §4.3: "groeit per deel";
 * VASTELAND_REVAMP "Vahoegje groeit", 2026-11-28):
 * <ul>
 *   <li>{@link #KLEIN} (hatched at the end of zone 3), {@link #MIDDEL} after zone 5 (story flag {@value #VLAG_ZONE5});</li>
 *   <li>then <b>+1 stage per distinct mainland raid cleared for the first time</b> ({@link #RAIDS}: De Sterrendovende Toren,
 *       De Wijstoren; the two choice-zone raids of Generaal Brie van Bluf and Maarschalk Drukduim add ONE line each later):
 *       "Vahoegje groeit dankzij de terugwinst van vahoegheid die de Mika's gestolen hadden". The stage is computed from the
 *       clears, so players who cleared before this update have it at once (VahoegjeGroei shows a line at login);</li>
 *   <li>{@link #keizerStadium()}: after the Mika Keizer (the quest flag {@value #VLAG_KEIZER}, or the action
 *       {@code vahoegje:keizer}) Vahoegje is big enough to RIDE and FLY (the mount {@code RijdierSoort.VAHOEGJE}).</li>
 * </ul>
 * Bigger = a bigger model ({@link #SCHAAL}, synced to the pet entity) and a stronger {@link Maatjes#DRAKENWARMTE} ({@link #groei}).
 * Dev override: {@code /guhs vadsrijk huisdier vahoegje <klein|middel|0..6|keizer|auto>}.
 */
public final class Vahoegje {
    public static final int KLEIN = 0, MIDDEL = 1;
    public static final String VLAG_ZONE5 = "zone5_klaar";
    /** The Questlog flag the Keizer raid sets on its clear (the Keizer does not exist yet: dev command / action for now). */
    public static final String VLAG_KEIZER = "keizer_verslagen";
    public static final String ID = "vahoegje";

    /** A mainland raid whose FIRST clear makes Vahoegje grow one stage. */
    public record Raid(String sleutel, Predicate<ServerPlayer> gehaald) {
    }

    /** The raids (add-only; one line per future choice-zone raid). */
    public static final List<Raid> RAIDS = new CopyOnWriteArrayList<>();
    /** How many raids there will be before the Keizer (zones 6, 7, 8 and 10): fixes the stage count. */
    public static final int GEPLANDE_RAIDS = 4;
    /** Extra "it has grown to MIDDEL" checks (other slices). */
    public static final List<Predicate<ServerPlayer>> GROEI = new CopyOnWriteArrayList<>();
    /** Render scale per stage (times the pet's own scale): modest steps, bigger each time, still a pet; the last = the Keizer form. */
    public static final float[] SCHAAL = {1.0f, 1.55f, 1.8f, 2.08f, 2.4f, 2.75f, 3.2f};

    static {
        RAIDS.add(new Raid("z6raid", p -> Spelers.data(p).extra("z6raid").getBooleanOr("clear", false)));   // De Sterrendovende Toren (Ringeling)
        RAIDS.add(new Raid("z7raid", p -> Spelers.data(p).extra("z7raid").getBooleanOr("clear", false)));   // De Wijstoren (Wijsneus)
        RAIDS.add(new Raid("z8raid", p -> Spelers.data(p).extra("z8raid").getBooleanOr("clear", false)));   // z8: De Rijdende Burcht
        RAIDS.add(new Raid("zone10raid", p -> Spelers.data(p).extra("zone10raid").getBooleanOr("clear", false)));   // z10: De Grote Pers (Drukduim), the fourth
        // later: the last of the four planned raids
    }

    private Vahoegje() {
    }

    /** The last stage before the Keizer (all planned raids done). */
    public static int maxVoorKeizer() {
        return MIDDEL + GEPLANDE_RAIDS;
    }

    /** The final, rideable stage. */
    public static int keizerStadium() {
        return maxVoorKeizer() + 1;
    }

    /** How many of the registered raids this player cleared at least once. */
    public static int raids(ServerPlayer p) {
        int n = 0;
        for (Raid r : RAIDS) {
            try {
                if (r.gehaald().test(p)) {
                    n++;
                }
            } catch (RuntimeException e) {
                // (a raid slice failed: it simply does not count)
            }
        }
        return n;
    }

    /** After the Mika Keizer (quest flag or the action / dev command)? */
    public static boolean keizer(ServerPlayer p) {
        try {
            if (Questlog.vlag(p, VLAG_KEIZER)) {
                return true;
            }
        } catch (RuntimeException e) {
            // (no quest data yet)
        }
        return Spelers.data(p).gezien.contains("vahoegje:keizer");
    }

    /** The stage for this player (dev override first). */
    public static int stadium(ServerPlayer p) {
        int dev = Spelers.data(p).extra("huisdieren").getIntOr("vahoegje_dev", -1);
        if (dev >= 0) {
            return Math.min(keizerStadium(), dev);
        }
        if (keizer(p)) {
            return keizerStadium();
        }
        int basis = KLEIN;
        try {
            if (Questlog.vlag(p, VLAG_ZONE5)) {
                basis = MIDDEL;
            }
        } catch (RuntimeException e) {
            // (no quest data yet)
        }
        for (Predicate<ServerPlayer> g : GROEI) {
            if (g.test(p)) {
                basis = MIDDEL;
            }
        }
        int r = raids(p);
        if (r > 0) {
            basis = MIDDEL;   // (a mainland raid means zone 5 is behind you, also on an old character without the flag)
        }
        return Math.min(maxVoorKeizer(), basis + r);
    }

    /** DRAKENWARMTE's strength factor for a stage: 1 up to MIDDEL, +12 % per raid stage, x1.6 in the Keizer form. */
    public static double groei(int stadium) {
        if (stadium >= keizerStadium()) {
            return 1.6;
        }
        return 1 + 0.12 * Math.max(0, stadium - MIDDEL);
    }

    public static double groei(ServerPlayer p) {
        return groei(stadium(p));
    }

    public static float schaal(int stadium) {
        return SCHAAL[Math.max(0, Math.min(SCHAAL.length - 1, stadium))];
    }

    // ---- zone11-rijden: the wing rule (ronde 13 + 15, BOUWPLAN11 6.1, SPELEN11 4.1) ------------------------------------------------

    /**
     * May the grown Vahoegje of player {@code p} fly at x/y/z? The islands (camp, zones 1-5 and their sea) with the flag
     * {@code vleugels_eilanden} (all five island books on 100 %), the mainland ({@code indeling.Continent}: zones 6-11, the no-man's-land,
     * Het Piep Paradijs, the raid pockets) with {@code vleugels_vasteland} (books 6-11 on 100 %; Het Piep Paradijs does not count, but once
     * the rule holds Vahoegje flies there too). Both sides: the server reads the player's state ({@code zone11.Z11Stand}), the riding client
     * the synced copy ({@code Z11Stand.Client}). zone11.rijdieren.Vleugels computes the two flags on every book change.
     */
    public static boolean magVliegen(net.minecraft.world.entity.player.Player p, double x, double y, double z) {
        String vlag = vleugelVlag(x, y, z);
        if (p instanceof ServerPlayer sp) {
            return nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.vlag(sp, vlag);
        }
        return p != null && p.level().isClientSide() && nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.Client.vlag(vlag);
    }

    /** Which of the two wing flags rules this spot: {@code vleugels_vasteland} on the mainland, else {@code vleugels_eilanden}. */
    public static String vleugelVlag(double x, double y, double z) {
        return nl.juiced.guhs.feature.vadsrijk.indeling.Continent.op(x, y, z) ? nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids.VLAG_VLEUGELS_VASTELAND
                : nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids.VLAG_VLEUGELS_EILANDEN;
    }

    /** Dev: force a stage (-1 = automatic again). */
    public static void zetDev(ServerPlayer p, int stadium) {
        if (stadium < 0) {
            Spelers.data(p).extra("huisdieren").remove("vahoegje_dev");
        } else {
            Spelers.data(p).extra("huisdieren").putInt("vahoegje_dev", stadium);
        }
    }
}
