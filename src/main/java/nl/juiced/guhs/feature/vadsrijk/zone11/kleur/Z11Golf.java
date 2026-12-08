package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

/**
 * Zone 11 kleur: one recolour wave ("het grauw trekt weg", VERHAAL11 5.2, BOUWPLAN11 4.3), pure math shared by server (the npc sets swap
 * behind the front) and client (the chunk sections are rebuilt behind the front). The front is a circle round {@code (ox, oz)} that grows in
 * three phases, so the part near the player is on screen long enough:
 * <ul>
 * <li>0 .. {@link #A}: fast from the start to {@code V} blocks before the player;</li>
 * <li>{@link #A} .. {@link #B}: slowly over the player ({@code 2V} blocks in 7 s);</li>
 * <li>{@link #B} .. {@link #DUUR}: on to the far side of the ring ({@code rMax}).</li>
 * </ul>
 * {@code afstand} = the player's flat distance to the start when it began. After {@link #DUUR} everything of the ring is freed.
 */
public record Z11Golf(int ring, double ox, double oz, double afstand, double rMax) {
    /** Ticks: 18 s in all (the brief: ~15-20 s). */
    public static final int A = 60, B = 200, DUUR = 360;

    private double v() {
        return Math.min(120, Math.max(24, rMax * 0.3));
    }

    public double straal(double t) {
        if (t <= 0) {
            return 0;
        }
        if (t >= DUUR) {
            return rMax + 2;
        }
        double v = v(), dichtbij = Math.max(0, Math.min(afstand - v, rMax)), voorbij = Math.max(dichtbij, Math.min(afstand + v, rMax));
        if (t < A) {
            return dichtbij * glad(t / A);
        }
        if (t < B) {
            return dichtbij + (voorbij - dichtbij) * (t - A) / (B - A);
        }
        double v0 = Math.max((voorbij - dichtbij) / (B - A), 0.05), n = DUUR - B, dt = t - B, l = rMax - voorbij;
        if (l <= v0 * n) {
            return Math.min(rMax, voorbij + v0 * dt);
        }
        double a = (l - v0 * n) / (n * n);
        return Math.min(rMax, voorbij + v0 * dt + a * dt * dt);
    }

    /** Is the spot at x/z behind the front (freed) at time t? */
    public boolean voorbij(double x, double z, double t) {
        double r = straal(t), dx = x - ox, dz = z - oz;
        return dx * dx + dz * dz < r * r;
    }

    private static double glad(double f) {
        return f * f * (3 - 2 * f);
    }

    /** The wave of ring n from (ox, oz) for a player at (px, pz): reaches the far side of the ring (or {@code bereik} when > 0). */
    public static Z11Golf van(int ring, double ox, double oz, double px, double pz, double bereik) {
        double rMax = bereik > 0 ? bereik : Z11Ring.r(ox, oz) + Z11Ring.R_BUITEN[Math.max(1, Math.min(5, ring)) - 1];
        return new Z11Golf(ring, ox, oz, Math.hypot(px - ox, pz - oz), rMax);
    }
}
