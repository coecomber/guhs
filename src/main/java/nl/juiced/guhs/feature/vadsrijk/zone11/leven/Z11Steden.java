package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11's towns for the three town tables (slice leven): the shared tables read these lists, so nobody else edits them (SPELEN11 9, 10).
 * <ul>
 *   <li>The six villages of land I ({@link Z11Ids#DORPEN}) and Grauwhoven's {@code zone11_wachtrijplein} (land III): town life (walkers,
 *   cats, props, the gossip {@code roddel.z11}) ONLY for who freed that land: every town-life entity that joins zone 11 gets the npc-set tag
 *   {@code zone11_set:<ring>:na} ({@link Z11LevenRegistry}), so a grey viewer sees the still queues of {@link Z11Ritme} instead.</li>
 *   <li>Town tunes ({@link #MUZIEK}): each village its own song (accordion + fluitje) and the shared evening dance; Stilleveen has a fiddle
 *   without strings until r1_8 gives it its song back ({@link #STILLEVEEN_ZINGT}); Grauwhoven plays Mo's song. Per player: {@link #muziekStad}
 *   gives nothing while the viewer's land is grey (then GeluidPlan plays the grey ambience, Z11Leven).</li>
 *   <li>Day and night ({@link #ritme}): Zuchtdorp's paper "Het Zuchtje" by the pump, Grauwhoven's "Het Volgende Nummer" on the square.</li>
 * </ul>
 * Texts {@code vadsrijk.stadsleven.stad.<id>}, {@code vadsrijk.uritme.stad|krant.*.<id>}, ten lines {@code roddel.z11.0..9}; sounds
 * {@code vr.stad.muziek.<id>_1/_2}, {@code vr.stad.sfeer.<id>}: tools/features/vadsrijk_zone11_leven.py.
 */
public final class Z11Steden {
    public static final String STILLEVEEN = "zone11_stilleveen", STILLEVEEN_ZINGT = "zone11_stilleveen_zingt", WACHTRIJPLEIN = "zone11_wachtrijplein",
            ZUCHTDORP = "zone11_zuchtdorp";
    /** The towns with town life and tunes -> the land they lie in (grey or freed per player). */
    public static final Map<String, Integer> RING;
    /** stadsleven.Steden: town id -> its areas. */
    public static final Map<String, Set<String>> STADSLEVEN;
    /** stadsmuziek.StadsMuziek: town id -> its areas (two tunes each); Stilleveen's sung version has no area of its own (muziekStad picks it). */
    public static final Map<String, Set<String>> MUZIEK;

    static {
        Map<String, Integer> r = new LinkedHashMap<>();
        for (String d : Z11Ids.DORPEN) {
            r.put(d, 1);
        }
        r.put(WACHTRIJPLEIN, 3);
        RING = Collections.unmodifiableMap(r);
        Map<String, Set<String>> l = new LinkedHashMap<>(), m = new LinkedHashMap<>();
        for (String id : r.keySet()) {
            l.put(id, Set.of(id));
            m.put(id, Set.of(id));
        }
        m.put(STILLEVEEN_ZINGT, Set.of());
        STADSLEVEN = Collections.unmodifiableMap(l);
        MUZIEK = Collections.unmodifiableMap(m);
    }

    private Z11Steden() {
    }

    /** ritme.Steden: day/night towns (a method: that class is still loading when it asks): the area's box as an ellipse, the board. */
    public static List<Steden.Stad> ritme() {
        List<Steden.Stad> l = new ArrayList<>();
        stad(l, ZUCHTDORP, "zone11_dorpspomp_zuchtdorp");
        stad(l, WACHTRIJPLEIN, WACHTRIJPLEIN);
        return l;
    }

    private static void stad(List<Steden.Stad> l, String id, String bord) {
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(id);
        if (g == null) {
            return;
        }
        var k = g.kern();
        BlockPos b0 = Z11WereldPlekken.plek(bord);
        int y = b0 != null ? b0.getY() : 92;
        BlockPos midden = new BlockPos((k.minX() + k.maxX()) / 2, y, (k.minZ() + k.maxZ()) / 2);
        int minY = k.laag() != null && k.laag().heeftY() ? k.laag().minY() : y - 30, maxY = k.laag() != null && k.laag().heeftY() ? k.laag().maxY() : y + 60;
        l.add(new Steden.Stad(id, Z11Ids.ZONE, k.minX(), k.minZ(), k.maxX(), k.maxZ(), minY, maxY, Steden.Vorm.OVAAL,
                () -> {
                    BlockPos b = Z11WereldPlekken.plek(bord);
                    return b != null ? b : midden;
                }, null, List.of(id)));
    }

    /**
     * The town whose tunes play in area {@code gebied} for THIS client (StadsMuziek asks on the client): nothing while the viewer's land is
     * grey (the grey ambience plays), else the town; Stilleveen its sung version after r1_8. (On the server it is always grey.)
     */
    @Nullable
    public static String muziekStad(String gebied) {
        Integer ring = RING.get(gebied);
        if (ring == null || !Z11Stand.Client.vrij(ring)) {
            return null;
        }
        return stadVoor(gebied, Z11Leven.Client.zingt());
    }

    /** The town id of a freed town area (pure: the tests). */
    static String stadVoor(String gebied, boolean zingt) {
        return STILLEVEEN.equals(gebied) && zingt ? STILLEVEEN_ZINGT : gebied;
    }
}
