package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Slice hal1: the real anchors of the foot, the poortmond, Onderdak and gallery 1-2 (PL/hal1.json, tools/vadsrijk/zone10/hal_1.py) and the
 * lorry station bell. Run: {@code runGameTestServer -Pgt=Z10Hal1,Z10Contract}.
 */
public class Z10Hal1GameTests {
    private static final String B = "z10_hal1";
    /** Every spot hal1.json must hold (world anchors of Z10_IDS 11 in this part + the story's npc and poi spots, same ids). */
    static final String[] ANKERS = {"zone10_voet", "zone10_kampvuur_voet", "zone10_imkerplek", "zone10_deurmat", "zone10_bertrand", "zone10_dunnetje",
            "zone10_steentje_1", "zone10_steentje_2", "zone10_steentje_3", "zone10_verzetsmuur", "zone10_dichtbij", "zone10_lorrie_start",
            "zone10_onderdak", "zone10_kampvuur_onderdak", "zone10_soepkeuken", "zone10_kolenpan", "zone10_ketel", "zone10_leermeester_koken",
            "zone10_breihuis", "zone10_knus", "zone10_herberg", "zone10_wolsok", "zone10_post", "zone10_wisselpost", "zone10_bank",
            "zone10_kwartiermeester", "zone10_marktkraam", "zone10_kramer", "zone10_leermeester_smeden", "zone10_vluchthoek", "zone10_moos",
            "zone10_pikkie", "zone10_bed_1", "zone10_bed_2", "zone10_bed_3", "zone10_kraaiennest", "zone10_gal_12", "zone10_vleermuisnest",
            "zone10_spoor_1", "zone10_spoor_2", "zone10_spoor_3", "zone10_spoor_4"};
    /** In the town every npc is safe (no creatures spawn: soort stad, or rust in the gate mouth). */
    static final String[] STAD = {"zone10_knus", "zone10_dichtbij", "zone10_kolenpan", "zone10_wolsok", "zone10_moos", "zone10_pikkie", "zone10_wisselpost",
            "zone10_bank", "zone10_kwartiermeester", "zone10_kramer", "zone10_leermeester_smeden", "zone10_leermeester_koken", "zone10_onderdak",
            "zone10_kampvuur_onderdak", "zone10_kraaiennest", "zone10_steentje_3"};

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    /** The anchors exist, lie in zone 10, the town spots in the town (stad), the steentjes in hall 1, the campfires on their areas. */
    @GuhTest(template = "empty", batch = B)
    public static void ankers(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (String id : ANKERS) {
            BlockPos b = Z10WereldPlekken.plek(id);
            eis(fout, id + " missing", b != null);
            if (b != null) {
                eis(fout, id + " outside zone 10: " + b.toShortString(), VadsrijkZones.zoneVan(b.getX(), b.getY(), b.getZ()) == VadsrijkZones.Zone.Z10);
            }
        }
        for (String id : STAD) {
            BlockPos b = Z10WereldPlekken.plek(id);
            Z10WereldPlekken.Gebied g = b == null ? null : Z10WereldPlekken.gebied(b.getX() + .5, b.getY() + .5, b.getZ() + .5);
            eis(fout, id + " not on safe ground: " + (g == null ? "-" : g.id()), g != null && g.veilig() && g.hal() == 1);
        }
        for (int n = 1; n <= 3; n++) {
            BlockPos b = Z10WereldPlekken.plek(Z10Ids.steentjeVlag(n));
            eis(fout, "steentje " + n + " not in hall 1", b != null && Z10WereldPlekken.hal(b.getX() + .5, b.getY() + .5, b.getZ() + .5) == 1);
        }
        BlockPos o = Z10WereldPlekken.plek("zone10_onderdak");
        Z10WereldPlekken.Gebied go = o == null ? null : Z10WereldPlekken.gebied(o.getX() + .5, o.getY() + .5, o.getZ() + .5);
        eis(fout, "the plaza is the town", go != null && go.id().equals("zone10_onderdak") && go.stad());
        BlockPos v = Z10WereldPlekken.plek("zone10_kampvuur_voet");
        Z10WereldPlekken.Gebied gv = v == null ? null : Z10WereldPlekken.gebied(v.getX() + .5, v.getY() + .5, v.getZ() + .5);
        eis(fout, "campfire of the foot not on a safe area: " + (gv == null ? "-" : gv.id()), gv != null && gv.veilig());
        BlockPos k = Z10WereldPlekken.plek("zone10_kraaiennest");
        eis(fout, "Kraaiennest is the balcony at y 100", k != null && k.getY() == 100);
        BlockPos s = Z10WereldPlekken.plek("zone10_lorrie_start");
        eis(fout, "the station bell is found next to zone10_lorrie_start", s != null && Z10Hal1.stationsbel(s.offset(1, 0, 1)) && !Z10Hal1.stationsbel(s.offset(20, 0, 0)));
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
