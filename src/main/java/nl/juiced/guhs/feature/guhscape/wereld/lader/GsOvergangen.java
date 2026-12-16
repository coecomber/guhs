package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * Guhscape golf 4 (agent lader): the ways out of {@code plekken.csv}: {@code ingang} / {@code uitgang} ("Binnengaan" / "Naar
 * buiten"), {@code klimmen} ("Klimmen", ladders and stairs between floors) and {@code boot} ("Instappen").
 * <p>
 * The target is the first word of the extra (before {@code ;} or a space); the rest may hold a price ("5 guhlden": paid in
 * {@code guhs:gs_munten}, the Guhlden) or a note ("na de quest": open for now, the quest does not exist yet; "eenmalig"). Finding
 * the plek you arrive at ({@link #doel}), in this order:
 * <ol>
 *   <li>a plek with exactly that id (the counterpart kind first: ingang &lt;-&gt; uitgang);</li>
 *   <li>a way whose own target is THIS plek (e.g. {@code uitgang guhschool_aankomst} -&gt; {@code guhschool_boot}: the landing);</li>
 *   <li>a way whose target (by rule 4/5) is this plek (the boat back: meeuwenrotsen_terug -&gt; meeuwenrotsen_boot);</li>
 *   <li>a way of the same kind whose id contains the target ({@code snorrehaven} -&gt; {@code veerpont_snorrehaven});</li>
 *   <li>a way of the same kind whose id contains a word of the target ({@code waterpoort_tikkerdam} -&gt; {@code vlot_waterpoort}).</li>
 * </ol>
 * Code targets ({@link #CODE}): {@code riool} = the Tikkerdamse Riolen of the Rattenkoning ({@code Riool.in}). Special: the Guhschool
 * boat ({@code guhschool_boot}) is the tutorial's own "varen" (GsGuhschool); a gate without target but with a price (the
 * {@code tolpoort}) lets you through to the other side; {@code tombe} and other unknown targets stay shut with a line. An
 * {@code uitgang} whose target is a boat is only a landing (no menu).
 */
public final class GsOvergangen {
    public static final String GAAN = "lader_gaan", ONDERZOEK = "lader_onderzoek";
    /** Targets built by code: id -> what puts the player there (true = done). */
    public static final Map<String, Predicate<ServerPlayer>> CODE = new ConcurrentHashMap<>();
    private static final Pattern PRIJS = Pattern.compile("(\\d+)\\s*guhlden");
    private static final List<String> SOORTEN = List.of("ingang", "uitgang", "klimmen", "boot");
    /** Horizontal reach (tiles) from which a way can be used when its spot itself cannot be walked onto (a molehill, a ladder). */
    public static final int BEREIK = 6;

    static {
        CODE.put("riool", nl.juiced.guhs.feature.guhscape.riool.Riool::in);
    }

    private GsOvergangen() {
    }

    public static boolean isOvergang(String soort) {
        return SOORTEN.contains(soort);
    }

    private static List<GsPlek> alle() {
        List<GsPlek> l = new ArrayList<>();
        for (String s : SOORTEN) {
            l.addAll(GsPlekken.van(s));
        }
        return l;
    }

    /** The way whose spot holds this block (the block itself, its ground, or the door / ladder up to 3 above), or null. Both sides. */
    @Nullable
    public static GsPlek bij(BlockPos b) {
        GsPlek beste = null;
        for (GsPlek pl : alle()) {
            int dx = Math.abs(b.getX() - pl.x()), dz = Math.abs(b.getZ() - pl.z()), dy = b.getY() - pl.y();
            if (dx <= 1 && dz <= 1 && dy >= 0 && dy <= 3 && !isLanding(pl)
                    && (beste == null || dx + dz < Math.abs(b.getX() - beste.x()) + Math.abs(b.getZ() - beste.z()))) {
                beste = pl;
            }
        }
        return beste;
    }

    /** The target id: the first word of extra (empty = the same id). */
    static String doelId(GsPlek p) {
        String e = p.extra().trim();
        if (e.isEmpty()) {
            return p.id();
        }
        String w = e.split("[;\\s(]", 2)[0].trim();
        return w.isEmpty() || Character.isDigit(w.charAt(0)) ? "" : w;
    }

    /** The price in Guhlden ("5 guhlden" in the extra), 0 = free. */
    public static int prijs(GsPlek p) {
        Matcher m = PRIJS.matcher(p.extra().toLowerCase());
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** An uitgang whose target is a boat: only where the boat lands, no way back from there. */
    static boolean isLanding(GsPlek p) {
        if (!p.soort().equals("uitgang")) {
            return false;
        }
        GsPlek d = GsPlekken.metId("boot", doelId(p));
        return d != null;
    }

    /** The plek you arrive at (rules 1-5 above), or null. */
    @Nullable
    static GsPlek doel(GsPlek p) {
        GsPlek d = rechtstreeks(p);
        if (d != null) {
            return d;
        }
        for (GsPlek q : alle()) {   // 2. a way that points at this one
            if (q != p && doelId(q).equals(p.id())) {
                return q;
            }
        }
        for (GsPlek q : alle()) {   // 3. a way whose target (by name) is this one
            if (q != p && q.soort().equals(p.soort()) && rechtstreeks(q) == p) {
                return q;
            }
        }
        return null;
    }

    /** Rules 1, 4, 5. */
    @Nullable
    private static GsPlek rechtstreeks(GsPlek p) {
        String id = doelId(p);
        if (id.isEmpty() || CODE.containsKey(id)) {
            return null;
        }
        String tegen = switch (p.soort()) {
            case "ingang" -> "uitgang";
            case "uitgang" -> "ingang";
            default -> p.soort();
        };
        GsPlek d = GsPlekken.metId(tegen, id);
        for (int i = 0; d == null && i < SOORTEN.size(); i++) {
            d = GsPlekken.metId(SOORTEN.get(i), id);   // (only ways: "snorrehaven" is also a bank)
        }
        if (d == null) {
            d = GsPlekken.metId("respawn", id);
        }
        if (d != null && d != p) {
            return d;
        }
        for (GsPlek q : GsPlekken.van(p.soort())) {
            if (q != p && q.id().contains(id)) {
                return q;
            }
        }
        for (String woord : id.split("_")) {
            if (woord.length() < 4) {
                continue;
            }
            for (GsPlek q : GsPlekken.van(p.soort())) {
                if (q != p && q.id().contains(woord)) {
                    return q;
                }
            }
        }
        return null;
    }

    /** For status / the report. */
    static String doelTekst(GsPlek p) {
        if (isLanding(p)) {
            return "aankomstplek van " + doelId(p);
        }
        if (p.id().equals("guhschool_boot")) {
            return "Guhschool-boot (GsGuhschool.varen)";
        }
        String id = doelId(p);
        if (CODE.containsKey(id)) {
            return p.soort() + " naar code-plek " + id;
        }
        GsPlek d = doel(p);
        if (d != null) {
            return p.soort() + " naar " + d.id() + (prijs(p) > 0 ? " (" + prijs(p) + " guhlden)" : "");
        }
        if (prijs(p) > 0) {
            return "poort: " + prijs(p) + " guhlden, dan erdoor";
        }
        return "NIET: " + p.soort() + " " + p.id() + " gaat nog nergens heen (" + p.extra() + "): dicht";
    }

    public static String werkwoord(GsPlek p) {
        return "gui.guhs.guhscape.lader.actie." + p.soort();
    }

    public static String naamSleutel(GsPlek p) {
        return "gui.guhs.guhscape.lader.plek." + p.id();
    }

    // =====================================================================================================================
    // the click
    // =====================================================================================================================

    /** GsKlikken's hook for {@code lader_*}. */
    public static void klik(ServerPlayer p, String actie, BlockPos pos) {
        GsPlek pl = bij(pos);
        if (pl == null) {
            return;
        }
        if (ONDERZOEK.equals(actie)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.lader.onderzoek." + pl.soort());
        } else if (GAAN.equals(actie)) {
            GsTick.vervang(p, new Gaan(pl));
        }
    }

    /** Walk up to the spot (onto it or next to it; a spot you cannot walk onto, such as a molehill, from within reach), then through. */
    public record Gaan(GsPlek plek) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            BlockPos v = plek.voet();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.afstand(t, v) <= 1 && Math.abs(t.getY() - v.getY()) <= 2, v, plek);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST && GsPad.afstand(GsTick.loper(p).tile, v) > BEREIK) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(v));
            ga(p, plek);
            return Stand.KLAAR;
        }
    }

    /** The guhlden: guhs:gs_munten once a slice registers it, else gold nuggets (as dorp, quest and the POC; never air). */
    private static Item munten() {
        return nl.juiced.guhs.feature.guhscape.skill.dorp.DorpItems.munten();
    }

    /** Through the way: pay, then to the target plek's feet tile / the code place / the other side of a gate; a shut way says so. */
    public static boolean ga(ServerPlayer p, GsPlek pl) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return false;
        }
        if (pl.id().equals("guhschool_boot")) {
            nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.varen(p);   // (the tutorial's own boat: finishes the school)
            return true;
        }
        String id = doelId(pl);
        Predicate<ServerPlayer> code = CODE.get(id);
        GsPlek d = code == null ? doel(pl) : null;
        int prijs = prijs(pl);
        boolean poort = code == null && d == null && prijs > 0;
        if (code == null && d == null && !poort) {
            GsBericht.stuur(p, pl.id().equals("tombe") ? "gui.guhs.guhscape.lader.tombe" : "gui.guhs.guhscape.lader.dicht");
            return false;
        }
        if (prijs > 0) {
            if (GsInventaris.aantal(p, munten()) < prijs || !GsInventaris.verwijder(p, munten(), prijs)) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.lader.te_weinig", prijs));
                return false;
            }
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.lader.betaald", prijs));
        }
        if (code != null) {
            return code.test(p);
        }
        BlockPos tile = poort ? overkant(level, p, pl) : d.voet();
        if (tile == null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.lader.dicht");
            return false;
        }
        GsWereldLader.nu(level, tile);
        if (!GsPad.staanbaar(level, tile)) {
            BlockPos g = GsPad.grond(level, tile.getX(), tile.getY() + 1, tile.getZ());
            tile = g != null ? g : tile;
        }
        GsKern.zetOp(p, tile);
        SoundEvent geluid = switch (pl.soort()) {
            case "klimmen" -> SoundEvents.LADDER_STEP;
            case "boot" -> SoundEvents.BOAT_PADDLE_WATER;
            default -> SoundEvents.WOODEN_TRAPDOOR_OPEN;
        };
        level.playSound(null, p.getX(), p.getY(), p.getZ(), geluid, SoundSource.PLAYERS, 0.8f, 1.0f);
        GsBericht.stuur(p, "gui.guhs.guhscape.lader.gedaan." + (poort ? "poort" : pl.soort()));
        return true;
    }

    /** A gate: the standable tile on the other side of the spot, seen from the player (2 to 4 tiles on). */
    @Nullable
    static BlockPos overkant(ServerLevel level, ServerPlayer p, GsPlek pl) {
        BlockPos hier = GsTick.loper(p).tile, v = pl.voet();
        int dx = Integer.signum(v.getX() - hier.getX()), dz = Integer.signum(v.getZ() - hier.getZ());
        if (Math.abs(v.getX() - hier.getX()) < Math.abs(v.getZ() - hier.getZ())) {
            dx = 0;
        } else if (Math.abs(v.getX() - hier.getX()) > Math.abs(v.getZ() - hier.getZ())) {
            dz = 0;
        }
        if (dx == 0 && dz == 0) {
            dz = 1;
        }
        for (int n = 2; n <= 4; n++) {
            BlockPos g = GsPad.grond(level, v.getX() + dx * n, v.getY(), v.getZ() + dz * n);
            if (g != null) {
                return g;
            }
        }
        return null;
    }
}
