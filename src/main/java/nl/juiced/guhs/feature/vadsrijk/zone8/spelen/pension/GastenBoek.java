package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;

/** The eight dragon guests and the guest book: per account (stays over a character switch) the best stars per dragon. */
public final class GastenBoek {
    /** A guest: its id (texture, texts), render scale, what it wants to eat. */
    public record Gast(String id, float schaal, int lekker) {
        public String naamKey() {
            return Pension.P + "gast." + id;
        }
    }

    /** The menu; a guest's {@code lekker} is an index in it. */
    public static final List<String> ETEN = List.of("marshmallow", "houtskool", "knoflookbrood", "knabbel", "kiezels", "dutjesthee", "waterlelie", "peper", "sneeuw", "appel");

    public static final List<Gast> GASTEN = List.of(new Gast("kooltje", 0.34f, 1), new Gast("oma_rook", 0.5f, 0), new Gast("knoflook", 0.4f, 2),
            new Gast("grote_kees", 0.16f, 3), new Gast("steentje", 0.4f, 4), new Gast("graaf_geeuw", 0.46f, 5), new Gast("zwaanvink", 0.38f, 6),
            new Gast("blaasbalg", 0.42f, 7));

    private GastenBoek() {
    }

    /** Today's guest, the same for everyone; in eight days all eight. */
    public static int vandaag() {
        return vanDag(LocalDate.parse(Z3Data.dag()));
    }

    public static int vanDag(LocalDate d) {
        return (int) Math.floorMod(d.toEpochDay(), (long) GASTEN.size());
    }

    static String sleutel(int gast) {
        return "gast_" + GASTEN.get(gast).id();
    }

    public static int sterren(ServerPlayer p, int gast) {
        return Z8SpelData.get(p.level().getServer()).ster(p.getUUID(), sleutel(gast));
    }

    static void schrijf(Z8SpelData data, UUID id, int gast, int sterren) {
        data.ster(id, sleutel(gast), sterren);
    }

    /** How many guests this account wrote down. */
    public static int aantal(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < GASTEN.size(); i++) {
            n += sterren(p, i) > 0 ? 1 : 0;
        }
        return n;
    }

    public static boolean eersteGast(ServerPlayer p) {
        return aantal(p) > 0;
    }

    public static boolean alleGasten(ServerPlayer p) {
        return aantal(p) == GASTEN.size();
    }
}
