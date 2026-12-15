package nl.juiced.guhs.feature.guhscape.riool;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;

/**
 * The Rattenkoning's attack song: learnable bars of five, one per phase, so a player can switch (and flick) the right protection
 * prayer before each hit. From the second bar on, a bar may be swapped for its variation (25 %): still readable from the wind-up.
 * <pre>
 *   fase 1 (100-80 %): BIJT BIJT STAART BIJT STENEN      (melee; staart/bijt may swap)
 *   fase 2 (80-30 %):  MAGIE BOOG MAGIE BOOG STENEN      (variations: BOOG MAGIE BOOG MAGIE / MAGIE MAGIE BOOG BOOG)
 *   fase 3 (< 30 %):   MAGIE MAGIE BOOG BOOG STENEN      (variation: BOOG BOOG MAGIE MAGIE), every 3 ticks instead of 4
 * </pre>
 */
public final class KoningLied {
    /** One attack: its animation, the kind it hits with (STENEN: typeless stones), ticks from the start to the hit. */
    public enum Soort {
        BIJT("aanval_bijt", GsAanvalType.STEEK, 1), STAART("aanval_staart", GsAanvalType.PLET, 1), MAGIE("aanval_magie", GsAanvalType.MAGIE, 3),
        BOOG("aanval_boog", GsAanvalType.BOOG, 3), STENEN("stenen_sprong", GsAanvalType.ONWEERBAAR, -1);

        public final String anim;
        public final GsAanvalType type;
        /** Ticks from the attack's start to its hit (STENEN: depends on the phase, see {@link Rattenkoning#steenVal}). */
        public final int raak;

        Soort(String anim, GsAanvalType type, int raak) {
            this.anim = anim;
            this.type = type;
            this.raak = raak;
        }

        public boolean melee() {
            return type.melee();
        }
    }

    private static final Soort[][] BASIS = {
            {Soort.BIJT, Soort.BIJT, Soort.STAART, Soort.BIJT, Soort.STENEN},
            {Soort.MAGIE, Soort.BOOG, Soort.MAGIE, Soort.BOOG, Soort.STENEN},
            {Soort.MAGIE, Soort.MAGIE, Soort.BOOG, Soort.BOOG, Soort.STENEN}};
    private static final Soort[][][] VARIATIE = {
            {{Soort.BIJT, Soort.STAART, Soort.BIJT, Soort.BIJT, Soort.STENEN}, {Soort.STAART, Soort.BIJT, Soort.BIJT, Soort.STAART, Soort.STENEN}},
            {{Soort.BOOG, Soort.MAGIE, Soort.BOOG, Soort.MAGIE, Soort.STENEN}, {Soort.MAGIE, Soort.MAGIE, Soort.BOOG, Soort.BOOG, Soort.STENEN}},
            {{Soort.BOOG, Soort.BOOG, Soort.MAGIE, Soort.MAGIE, Soort.STENEN}}};

    private final Random rnd;
    private final Deque<Soort> rij = new ArrayDeque<>();
    private int fase = 1, maten;

    public KoningLied(long zaad) {
        this.rnd = new Random(zaad);
    }

    /** A new phase starts a fresh bar of it. */
    public void fase(int f) {
        if (f != fase) {
            fase = f;
            rij.clear();
            maten = 0;
        }
    }

    public int fase() {
        return fase;
    }

    private void vul() {
        if (!rij.isEmpty()) {
            return;
        }
        Soort[] maat = BASIS[fase - 1];
        if (maten > 0 && rnd.nextInt(4) == 0) {
            Soort[][] v = VARIATIE[fase - 1];
            maat = v[rnd.nextInt(v.length)];
        }
        maten++;
        for (Soort s : maat) {
            rij.add(s);
        }
    }

    /** The next attack (not taken yet). */
    public Soort volgende() {
        vul();
        return rij.peekFirst();
    }

    /** Take the next attack. */
    public Soort neem() {
        vul();
        return rij.pollFirst();
    }
}
