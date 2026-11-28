package nl.juiced.guhs.feature.vadsrijk.beestjes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;

/**
 * The fixed animal spots of the no-man's-land between zone 6 and 7 (Ronde 19; the land slice builds the places, guhs_vw_tools/
 * NIEMANDSLAND.md, final coordinates 2026-11-28). Each spot always gets its own group when a player comes within {@link NlBeestjes#ZIEN} blocks; the group searches
 * its habitat (water / grass) within 14 blocks, so the spot may be a little off. When the land slice's spot class exists
 * ({@code feature.vadsrijk.niemandsland.NlWereldPlekken#plek(String)}, by reflection) its real spot wins over the target here.
 */
public final class NlPlekken {
    /** A fixed spot: key (one group per key), the land slice's spot id, what lives there, the target position. */
    public record Plek(String sleutel, String id, NlBeestjes.Soort soort, BlockPos pos) {
    }

    public static final List<Plek> ALLE = new ArrayList<>();

    static {
        p("vissersplek_eendjes", "nl_vissersplek", NlBeestjes.Soort.EENDJES, 4015, -1420);
        p("vissersplek_otter", "nl_vissersplek", NlBeestjes.Soort.OTTER, 4008, -1428);
        p("vissersplek_visjes", "nl_vissersplek", NlBeestjes.Soort.VISJES, 4022, -1412);
        p("bloemenweide_vlinders", "nl_bloemenweide", NlBeestjes.Soort.VLINDERS, 3765, -1508);
        p("bloemenweide_konijntjes", "nl_bloemenweide", NlBeestjes.Soort.KONIJNTJES, 3752, -1497);
        p("brugwachter_eendjes", "nl_brugwachter", NlBeestjes.Soort.EENDJES, 3890, -1385);
        p("brugwachter_kikkers", "nl_brugwachter", NlBeestjes.Soort.KIKKERS, 3886, -1372);
        p("karavaanrust_kudde", "nl_karavaanrust", NlBeestjes.Soort.GUHKUDDE, 3716, -1252);
        p("omgevallen_kar_blubs", "nl_omgevallen_kar", NlBeestjes.Soort.BLUBKUDDE, 4285, -1436);
    }

    private NlPlekken() {
    }

    private static void p(String sleutel, String id, NlBeestjes.Soort soort, int x, int z) {
        BlockPos echt = echt(id);
        int dx = x - doelX(id), dz = z - doelZ(id);   // (keep the offset from the place itself)
        ALLE.add(new Plek(sleutel, id, soort, echt != null ? echt.offset(dx, 0, dz) : new BlockPos(x, 64, z)));
    }

    private static int doelX(String id) {
        return switch (id) {
            case "nl_vissersplek" -> 4008;
            case "nl_bloemenweide" -> 3760;
            case "nl_brugwachter" -> 3890;
            case "nl_karavaanrust" -> 3698;
            default -> 4294;
        };
    }

    private static int doelZ(String id) {
        return switch (id) {
            case "nl_vissersplek" -> -1434;
            case "nl_bloemenweide" -> -1505;
            case "nl_brugwachter" -> -1361;
            case "nl_karavaanrust" -> -1236;
            default -> -1428;
        };
    }

    /** The land slice's real spot (reflection, so this compiles without it), or null. */
    static BlockPos echt(String id) {
        try {
            Object o = Class.forName("nl.juiced.guhs.feature.vadsrijk.niemandsland.NlWereldPlekken").getMethod("plek", String.class).invoke(null, id);
            return o instanceof BlockPos b ? b : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return null;
        }
    }
}
