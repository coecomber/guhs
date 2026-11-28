package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * VW-CONTRA: the moving vadskracht machines of Vadswatt (zone 7). One anchor block per machine (block state {@code soort}).
 * Per kind: the box the moving parts can reach (local, facing south, block offsets from the anchor; used for culling) and the
 * distance (blocks) up to which the client draws it at all. See guhs_vw_tools/CONTRA_IDS.md.
 */
public enum ContraSoort implements StringRepresentable {
    RADERKADE(-8, -8, 0, 10, 15, 5, 160),
    ZONNEKROON(-45, -1, -45, 45, 32, 45, 224),
    STORMVANGER(-6, -1, -6, 10, 64, 6, 256),
    WINDVLIEGER(-13, -1, -5, 13, 52, 24, 256),
    /** (Z7-STAD: the box reaches over the drawbridge east of him: he draws the lowering deck in the arrival scene.) */
    POORTWACHTER(-11, -6, -13, 26, 25, 6, 160),
    STOOMGEISERS(-11, -1, -14, 11, 20, 11, 128),
    HEMELORRERY(-14, -1, -14, 14, 13, 14, 192),
    RADERLIFT(-8, -3, -10, 6, 18, 10, 160),
    BUBBELBATTERIJEN(-8, -1, -8, 8, 28, 8, 160),
    VADSSCHROEF(-4, -4, -23, 9, 22, 2, 160),
    STOOMCARROUSEL(-11, -1, -11, 11, 17, 11, 128),
    /** Extra: het reuzen-Guhrad on the Centrale (anchor = the hub). */
    GUHRAD(-24, -24, -7, 24, 24, 4, 256),
    /** Het Vadsschip's berth: the anchor only keeps the ship entity (schip.Vadsschip); it draws nothing itself. */
    VADSSCHIP(-6, -4, -20, 6, 12, 20, 64),
    /** Z7-STAD: the Klokspits' automatenparade (anchor = the reserved spot in the tower; no frame): every hour, after the Centrale woke. */
    KLOKSPITS(-6, -6, -6, 6, 6, 6, 128),
    /** Z7-STAD: the tram cabins on the ring cable (anchor 3 below the perron of the Radertoren; ring centre at -92, 5, -92; no frame). */
    TRAMRING(-227, -8, -227, 43, 8, 43, 400);

    public final int x0, y0, z0, x1, y1, z1;
    /** Draw distance in blocks (the client also needs the chunk to be within its render distance). */
    public final int zicht;

    ContraSoort(int x0, int y0, int z0, int x1, int y1, int z1, int zicht) {
        this.x0 = x0;
        this.y0 = y0;
        this.z0 = z0;
        this.x1 = x1;
        this.y1 = y1;
        this.z1 = z1;
        this.zicht = zicht;
    }

    public String naam() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return naam();
    }

    public static ContraSoort van(String naam) {
        for (ContraSoort s : values()) {
            if (s.naam().equals(naam)) {
                return s;
            }
        }
        return null;
    }
}
