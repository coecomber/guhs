package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * Zone 11, slice rijden: Vahoegje's wing rule, the server half (ronde 13 + 15; BOUWPLAN11 6.1, SPELEN11 4.1). The flight itself is
 * {@code RijdierEntity.vlieg}, asked through {@code rijdier.Vahoegje#magVliegen}; this class keeps the two flags right:
 * <ul>
 *   <li>{@code vleugels_eilanden}: the books of zone 1-5 ALL at 100 %; {@code vleugels_vasteland}: the books of zone 6-11 ALL at 100 %
 *       ({@link BoekIndeling#vleugelZone}: Het Piep Paradijs does not count). 100 % = exactly what the Verkenningsboek shows
 *       ({@code Voltooiing.tel(p, boek).vol()}); a zone without a book yet = not 100 %;</li>
 *   <li>recomputed every {@link #ELKE} ticks for every player in the Vadsrijk (the book changes through hundreds of things; the book itself
 *       checks as often) and set with {@code Z11Stand.zet} when they differ (then synced at once; the contract drops the wall ceilings with
 *       {@code vleugels_vasteland});</li>
 *   <li>the line where he may not fly (holding space, or flying into such air): at most once a minute, with the zones that are not full yet:
 *       "Vahoegje kent deze lucht nog niet. Zwamzoet: 100 %. ..." (SPELEN11 4.1).</li>
 * </ul>
 */
public final class Vleugels {
    public static final int ELKE = 100;
    public static final String K = "vadsrijk.zone11rijden.vleugels.";
    /** Ticks between two "not here" lines. */
    public static final int REGEL_WACHT = 1200;
    static final Map<UUID, Long> REGEL = new ConcurrentHashMap<>();
    static final Map<UUID, Integer> SPATIE = new ConcurrentHashMap<>();
    static final Map<UUID, Boolean> VLOOG = new ConcurrentHashMap<>();

    private Vleugels() {
    }

    /** The book of zone n (book id "zone<n>"), or null when it is not there (yet). */
    static Voltooiing.ZoneBoek boek(int n) {
        return Voltooiing.zone("zone" + n);
    }

    /** Is the book of zone n on 100 % for p (exactly as the book shows it)? */
    public static boolean vol(ServerPlayer p, int n) {
        Voltooiing.ZoneBoek z = boek(n);
        return z != null && Voltooiing.tel(p, z).vol();
    }

    /** All the island books (zones 1-5) on 100 %? */
    public static boolean eilanden(ServerPlayer p) {
        for (int n = 1; n <= BoekIndeling.EILANDEN; n++) {
            if (!vol(p, n)) {
                return false;
            }
        }
        return true;
    }

    /** All the mainland books (zones 6-11; Het Piep Paradijs does not count) on 100 %? */
    public static boolean vasteland(ServerPlayer p) {
        for (int n = BoekIndeling.EILANDEN + 1; n <= BoekIndeling.MAX_ZONE; n++) {
            if (BoekIndeling.vleugelZone(n) && !vol(p, n)) {
                return false;
            }
        }
        return true;
    }

    /** Recompute both flags and set them when they differ (true = one changed). */
    public static boolean bereken(ServerPlayer p) {
        boolean veranderd = zet(p, Z11Ids.VLAG_VLEUGELS_EILANDEN, eilanden(p));
        return zet(p, Z11Ids.VLAG_VLEUGELS_VASTELAND, vasteland(p)) || veranderd;
    }

    private static boolean zet(ServerPlayer p, String vlag, boolean aan) {
        if (Z11Stand.vlag(p, vlag) == aan) {
            return false;
        }
        Z11Stand.zet(p, vlag, aan);
        if (aan) {
            p.sendSystemMessage(Component.translatable(K + "aan." + (vlag.equals(Z11Ids.VLAG_VLEUGELS_EILANDEN) ? "eilanden" : "vasteland"))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return true;
    }

    /** The zones of this group that are not full, as "Zwamzoet: 87 %." parts. */
    public static List<Component> nietVol(ServerPlayer p, boolean vasteland) {
        List<Component> l = new ArrayList<>();
        int van = vasteland ? BoekIndeling.EILANDEN + 1 : 1, tot = vasteland ? BoekIndeling.MAX_ZONE : BoekIndeling.EILANDEN;
        for (int n = van; n <= tot; n++) {
            Voltooiing.ZoneBoek z = boek(n);
            int pct = z == null ? 0 : Voltooiing.tel(p, z).procent();
            if (z == null || pct < 100) {
                l.add(Component.translatable(K + "zone", z == null ? Component.translatable(K + "zone_nr", n) : Component.translatable(z.naamKey()), pct));
            }
        }
        return l;
    }

    /** The "not here" line (at most once a minute unless {@code altijd}). True = said. */
    public static boolean zegNiet(ServerPlayer p, boolean altijd) {
        long nu = p.level().getGameTime();
        Long was = REGEL.get(p.getUUID());
        if (!altijd && was != null && nu - was < REGEL_WACHT) {
            return false;
        }
        REGEL.put(p.getUUID(), nu);
        boolean vast = Z11Ids.VLAG_VLEUGELS_VASTELAND.equals(Vahoegje.vleugelVlag(p.getX(), p.getY(), p.getZ()));
        MutableComponent zones = Component.empty();
        for (Component c : nietVol(p, vast)) {
            zones.append(" ").append(c);
        }
        p.sendSystemMessage(Component.translatable(K + "niet", zones).withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** Every tick for a player on the grown Vahoegje: space held where he may not fly, or flying into such air = the line. */
    static void tik(ServerPlayer p) {
        if (!(p.getVehicle() instanceof RijdierEntity r) || r.soort() != RijdierSoort.VAHOEGJE || r.eigenRuiter() != p) {
            SPATIE.remove(p.getUUID());
            VLOOG.remove(p.getUUID());
            return;
        }
        boolean mag = Vahoegje.magVliegen(p, r.getX(), r.getY(), r.getZ());
        boolean vloog = VLOOG.getOrDefault(p.getUUID(), false);
        if (!mag && vloog && !r.onGround()) {
            zegNiet(p, false);   // (flew into air it may not fly in: it sinks gently, the client does that)
        }
        VLOOG.put(p.getUUID(), mag && !r.onGround());
        if (!mag && p.getLastClientInput().jump()) {
            int n = SPATIE.merge(p.getUUID(), 1, Integer::sum);
            if (n == 12) {
                zegNiet(p, false);
            }
        } else {
            SPATIE.remove(p.getUUID());
        }
    }

    static void vergeet(UUID id) {
        REGEL.remove(id);
        SPATIE.remove(id);
        VLOOG.remove(id);
    }
}
