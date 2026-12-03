package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10, hall 3 Dieptal (slice hal3): the real anchors of {@code PL/hal3.json} win, the town spots lie in the town, the hall's spots in hall 3,
 * the liftkooi of De Lichtschacht knows its two ends. Run: {@code runGameTestServer -Pgt=Z10Hal3}.
 */
public class Z10Hal3GameTests {
    private static final String B = "z10_hal3";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    /** Every anchor of hal3.json is the one the game uses (no later source overrides a hall-3 spot by accident), and they lie where they should. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject o = null;
        try (InputStream in = Z10Hal3GameTests.class.getResourceAsStream("/data/guhs/vadsrijk/zone10/plekken/hal3.json")) {
            o = in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            fout.add("hal3.json: " + e);
        }
        eis(fout, "hal3.json present and built", o != null && o.get("gebouwd").getAsBoolean());
        if (o != null) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("plekken").entrySet()) {
                JsonArray a = e.getValue().getAsJsonArray();
                BlockPos b = new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
                eis(fout, e.getKey() + " used as written: " + Z10WereldPlekken.plek(e.getKey()), b.equals(Z10WereldPlekken.plek(e.getKey())));
                eis(fout, e.getKey() + ": zone10_", e.getKey().startsWith("zone10_"));
            }
        }
        for (String id : List.of("zone10_ploeghuis", "zone10_gelukswand", "zone10_mijnbel", "zone10_kampvuur_dieptal", "zone10_smidse", "zone10_koor_plek")) {
            BlockPos b = Z10WereldPlekken.plek(id);
            Z10WereldPlekken.Gebied g = b == null ? null : Z10WereldPlekken.gebied(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, id + " in the town: " + (g == null ? "-" : g.id()), g != null && g.id().equals("zone10_dorp_dieptal"));
        }
        for (String id : List.of("zone10_lorrietoren", "zone10_spaarschacht", "zone10_bovenste_trede", "zone10_lichtschacht", "zone10_put", "zone10_schacht13",
                "zone10_schacht_nul", "zone10_steentje_7", "zone10_steentje_8", "zone10_steentje_9", "zone10_gal_35")) {
            BlockPos b = Z10WereldPlekken.plek(id);
            int hal = b == null ? -1 : Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, id + " in hall 3 (or its gallery): " + hal, hal == 3 || (id.equals("zone10_gal_35") && hal == 0));
        }
        BlockPos p = Z10WereldPlekken.plek("zone10_put");
        Z10WereldPlekken.Gebied g = p == null ? null : Z10WereldPlekken.gebied(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
        eis(fout, "zone10_put is the boss area", g != null && g.id().equals("zone10_put"));
        for (int n = 7; n <= 9; n++) {
            eis(fout, "steentje " + n, Z10WereldPlekken.plek(Z10Ids.steentjeVlag(n)) != null);
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The liftkooi: a click in or at the bottom cage rides up, at the top cage down, on the chain from the nearer end, elsewhere nothing. */
    @GuhTest(template = "empty", batch = B)
    public static void liftkooi(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        BlockPos o = Z10Hal3.KOOI_ONDER, b = Z10Hal3.KOOI_BOVEN;
        eis(fout, "bottom grate rides up", Boolean.TRUE.equals(Z10Hal3.stop(o.below())));
        eis(fout, "bottom bars ride up", Boolean.TRUE.equals(Z10Hal3.stop(o.offset(-2, 1, 2))));
        eis(fout, "top cage rides down", Boolean.FALSE.equals(Z10Hal3.stop(b.offset(1, 0, -1))));
        eis(fout, "chain low: up", Boolean.TRUE.equals(Z10Hal3.stop(o.above(20))));
        eis(fout, "chain high: down", Boolean.FALSE.equals(Z10Hal3.stop(b.below(20))));
        eis(fout, "the stair is not the lift", Z10Hal3.stop(o.offset(4, 30, 0)) == null && Z10Hal3.stop(o.offset(10, 0, 0)) == null);
        Language taal = Language.getInstance();
        for (String k : List.of("titel", "omhoog", "omlaag")) {
            eis(fout, "text " + k, taal.has("vadsrijk.zone10hallen.hal3.lift." + k));
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
