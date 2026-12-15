package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * Guhscape golf 4 (agent lader): the ways from one place to another out of {@code plekken.csv}: {@code ingang} / {@code uitgang}
 * ("Binnengaan" / "Naar buiten"), {@code klimmen} ("Klimmen", a ladder or stairs to another floor) and {@code boot} ("Instappen").
 * The extra column holds the target: the id of another plek (its feet tile is where you arrive), or a place built by code
 * ({@link #CODE}: {@code riool} = the Tikkerdamse Riolen at x -24000). Empty extra: the plek with the same id of the other kind
 * (ingang X &lt;-&gt; uitgang X). An unknown target: the way is closed ("nog niet gebouwd"). The menu lines come from
 * {@code client.GsLaderClient}; the click is a kern click {@code lader_gaan} / {@code lader_onderzoek} (GsKlikken's hook).
 */
public final class GsOvergangen {
    public static final String GAAN = "lader_gaan", ONDERZOEK = "lader_onderzoek";
    /** Targets built by code: id -> what puts the player there (true = done). */
    public static final Map<String, Predicate<ServerPlayer>> CODE = new ConcurrentHashMap<>();

    static {
        CODE.put("riool", nl.juiced.guhs.feature.guhscape.riool.Riool::in);
    }

    private GsOvergangen() {
    }

    public static boolean isOvergang(String soort) {
        return soort.equals("ingang") || soort.equals("uitgang") || soort.equals("klimmen") || soort.equals("boot");
    }

    /** The way whose spot holds this block (the block itself, its ground, or the door / ladder up to 3 above), or null. Both sides. */
    @Nullable
    public static GsPlek bij(BlockPos b) {
        GsWereldPakket p = GsPlekken.pakket();
        if (p == null) {
            return null;
        }
        GsPlek beste = null;
        for (GsPlek pl : p.plekken) {
            if (!isOvergang(pl.soort())) {
                continue;
            }
            int dx = Math.abs(b.getX() - pl.x()), dz = Math.abs(b.getZ() - pl.z()), dy = b.getY() - pl.y();
            if (dx <= 1 && dz <= 1 && dy >= 0 && dy <= 3 && (beste == null || dx + dz < Math.abs(b.getX() - beste.x()) + Math.abs(b.getZ() - beste.z()))) {
                beste = pl;
            }
        }
        return beste;
    }

    /** The target id (the first word of extra; empty = the same id). */
    static String doelId(GsPlek p) {
        String e = p.extra().trim();
        if (e.isEmpty()) {
            return p.id();
        }
        int spatie = e.indexOf(' ');
        return spatie < 0 ? e : e.substring(0, spatie);
    }

    /** The plek you arrive at, or null (a code target or nothing). */
    @Nullable
    static GsPlek doel(GsPlek p) {
        String id = doelId(p);
        String tegen = switch (p.soort()) {
            case "ingang" -> "uitgang";
            case "uitgang" -> "ingang";
            default -> p.soort();
        };
        GsPlek d = GsPlekken.metId(tegen, id);
        if (d == null) {
            d = GsPlekken.zoekId(id, null);
        }
        return d == p ? null : d;
    }

    /** For status / the report. */
    static String doelTekst(GsPlek p) {
        String id = doelId(p);
        if (CODE.containsKey(id)) {
            return p.soort() + " naar code-plek " + id;
        }
        return doel(p) != null ? p.soort() + " naar " + id : "NIET: " + p.soort() + " " + p.id() + " heeft geen doel (" + p.extra() + "): dicht";
    }

    /** The menu verb's lang key. */
    public static String werkwoord(GsPlek p) {
        return "gui.guhs.guhscape.lader.actie." + p.soort();
    }

    /** The name: lang key gui.guhs.guhscape.lader.plek.&lt;id&gt; if it exists, else the kind's word. */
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

    /** Walk up to the spot (onto it or next to it), then through. */
    public record Gaan(GsPlek plek) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            BlockPos v = plek.voet();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.afstand(t, v) <= 1 && Math.abs(t.getY() - v.getY()) <= 2, v, plek);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(v));
            ga(p, plek);
            return Stand.KLAAR;
        }
    }

    /** Through the way: to the target plek's feet tile, or the code place; a closed way says so. */
    public static boolean ga(ServerPlayer p, GsPlek pl) {
        String id = doelId(pl);
        Predicate<ServerPlayer> code = CODE.get(id);
        if (code != null) {
            return code.test(p);
        }
        GsPlek d = doel(pl);
        ServerLevel level = GsKern.level(p.level().getServer());
        if (d == null || level == null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.lader.dicht");
            return false;
        }
        BlockPos tile = d.voet();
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
        GsBericht.stuur(p, "gui.guhs.guhscape.lader.gedaan." + pl.soort());
        return true;
    }
}
