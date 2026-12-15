package nl.juiced.guhs.feature.guhscape.mob;

import java.util.List;

import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;

/**
 * Guhscape: the data of one kind of monster (MECHANIEK 6.1; names and levels SKILLS 25). The rules that use it are the same for every
 * monster ({@link GsMonsterBrein}); only these numbers differ.
 *
 * @param aanvallen    its attacks (the first one in reach is used; most monsters have one)
 * @param agressief    attacks players on sight when {@code spelerCombat <= 2 * zijnCombat} (or always: altijdAgressief)
 * @param jachtBereik  how far it looks for players (tiles, max 8)
 * @param dwaalStraal  how far it wanders from its spawn
 * @param lijn         the leash: further than this from its spawn and it gives up and walks home (0 = dwaalStraal + 8)
 * @param respawn      game ticks after its death until a new one comes
 * @param loot         its drops (the first entries with kans 1 are "always")
 * @param onderzoek    the examine text key
 */
public record GsMonsterSoort(String id, GsMonsterStats stats, List<Aanval> aanvallen, boolean agressief, boolean altijdAgressief,
                             int jachtBereik, int dwaalStraal, int lijn, int respawn, List<Loot> loot, String onderzoek) {

    /**
     * One attack: kind, max hit, speed in game ticks, reach (1 = melee straight next to it), projectile delay kind. Golf 4 (models):
     * the animation it plays, {@code raakTick} (game ticks from the start of the animation to the hit, or to the release of a
     * projectile; 0 = the hit lands at once, the golf 3 behaviour) and whether it flies ({@code projectiel}).
     */
    public record Aanval(GsAanvalType type, int maxHit, int snelheid, int bereik, String anim, int raakTick, boolean projectiel) {
        /** The golf 3 form: hits at once; beyond melee reach it is a projectile. */
        public Aanval(GsAanvalType type, int maxHit, int snelheid, int bereik) {
            this(type, maxHit, snelheid, bereik, "aanval_melee", 0, bereik > 1);
        }
    }

    /** A drop: item id string (with a vanilla fallback while the owner's item does not exist yet), count min..max, 1 in {@code kans}. */
    public record Loot(String itemId, String reserve, int min, int max, int kans) {
    }

    public int leiband() {
        return lijn > 0 ? lijn : dwaalStraal + 8;
    }

    private static GsMonsterStats st(String id, int lv, int hp, int aan, int kr, int verd, int boog, int mag, int vSteek, int vHak, int vPlet,
            int vBoog, int vMag) {
        return new GsMonsterStats("entity.guhs." + id, lv, hp, aan, kr, verd, boog, mag, vSteek, vHak, vPlet, vBoog, vMag);
    }

    private static final Loot BOTTEN = new Loot("guhs:gs_botten", "minecraft:bone", 1, 1, 1);

    /** Kip (cb 1): pecks back, never starts. */
    public static final GsMonsterSoort KIP = new GsMonsterSoort("gs_kip", st("gs_kip", 1, 3, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0),
            List.of(new Aanval(GsAanvalType.STEEK, 1, 4, 1)), false, false, 0, 4, 0, 25,
            List.of(BOTTEN, new Loot("guhs:gs_rauwe_kip", "minecraft:chicken", 1, 1, 1), new Loot("guhs:gs_veer", "minecraft:feather", 5, 15, 2)),
            "gui.guhs.guhscape.onderzoek.kip");

    /** Rat (cb 3): a cheeky biter that starts on beginners. */
    public static final GsMonsterSoort RAT = new GsMonsterSoort("gs_rat", st("gs_rat", 3, 5, 3, 3, 2, 0, 0, 0, 0, 0, 0, 0),
            List.of(new Aanval(GsAanvalType.STEEK, 1, 4, 1)), true, false, 3, 3, 0, 30, List.of(BOTTEN),
            "gui.guhs.guhscape.gevecht.onderzoek.rat");

    /** Reuzenspin (cb 5): fast, so it hates arrows. No bones. */
    public static final GsMonsterSoort REUZENSPIN = new GsMonsterSoort("gs_reuzenspin", st("gs_reuzenspin", 5, 7, 6, 5, 4, 0, 0, 2, 2, 0, -10, 0),
            List.of(new Aanval(GsAanvalType.STEEK, 2, 4, 1)), true, false, 3, 3, 0, 30,
            List.of(new Loot("guhs:gs_munten", "minecraft:gold_nugget", 2, 8, 4)), "gui.guhs.guhscape.gevecht.onderzoek.reuzenspin");

    /** Wolf (cb 18): a proper fight for a fresh guh in bronze. Weak to arrows. */
    public static final GsMonsterSoort WOLF = new GsMonsterSoort("gs_wolf", st("gs_wolf", 18, 22, 15, 16, 12, 0, 0, 6, 5, 4, -15, 4),
            List.of(new Aanval(GsAanvalType.STEEK, 3, 4, 1)), true, false, 4, 4, 0, 40,
            List.of(new Loot("guhs:gs_grote_botten", "minecraft:bone", 1, 1, 1), new Loot("guhs:gs_wolvenvacht", "minecraft:leather", 1, 1, 3)),
            "gui.guhs.guhscape.gevecht.onderzoek.wolf");

    /** Distelkobold (cb 7): throws prickly thistle magic from a distance, hates being hit in the face (weak to melee). */
    public static final GsMonsterSoort DISTELKOBOLD = new GsMonsterSoort("gs_distelkobold", st("gs_distelkobold", 7, 9, 1, 1, 4, 0, 8, -5, -5, -5, 0, 10),
            List.of(new Aanval(GsAanvalType.MAGIE, 2, 5, 5)), true, false, 5, 3, 0, 35,
            List.of(BOTTEN, new Loot("guhs:gs_brons_dolk", "minecraft:air", 1, 1, 16), new Loot("guhs:gs_vuil_bermkruid", "minecraft:short_grass", 1, 1, 4)),
            "gui.guhs.guhscape.gevecht.onderzoek.distelkobold");

    public static final List<GsMonsterSoort> ALLE = List.of(KIP, RAT, REUZENSPIN, DISTELKOBOLD, WOLF);
}
