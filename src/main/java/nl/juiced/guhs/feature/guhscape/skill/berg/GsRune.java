package nl.juiced.guhs.feature.guhscape.skill.berg;

import javax.annotation.Nullable;

import net.minecraft.util.StringRepresentable;

/**
 * The runes of Runenmaken and their altars (SKILLS.md §21, places in kaart/SKILLPLEKKEN.md): level, base XP per krabbelsteen,
 * the levels from which one stone gives one rune more, and the altar's name. Item id {@code gs_<id>_rune} (Magie of agent gevecht
 * uses them by that id). The altar block {@code guhs:gs_runenaltaar} has this as its {@code rune} property.
 */
public enum GsRune implements StringRepresentable {
    ZUCHT("zucht", 1, 5, "pluisaltaar", 0xF4E9F2, 11, 22, 33, 44, 55, 66, 77, 88, 99),
    PLENS("plens", 5, 6, "bronaltaar", 0x4FA3E8, 19, 38, 57, 76, 95),
    KRUIMEL("kruimel", 9, 6.5, "aardaltaar", 0x9B6B3E, 26, 52, 78),
    VONK("vonk", 14, 7, "vuuraltaar", 0xF2732B, 35, 70),
    PRUTTEL("pruttel", 20, 8, "slijkaltaar", 0x6E8B3D, 40, 80),
    STER("ster", 27, 8.5, "sterrenaltaar", 0xFFE36A, 59),
    GROEI("groei", 44, 9, "kringaltaar", 0x5CCB5F, 91),
    REIS("reis", 54, 9.5, "windaltaar", 0xB59CF0),
    NACHT("nacht", 65, 10, "bergtopaltaar", 0x3B3470),
    HART("hart", 77, 10.5, "diepaltaar", 0xE0475B),
    VADS("vads", 90, 11.5, "zonnealtaar", 0xFF8FC8);

    public final String id;
    public final int level;
    public final double xp;
    /** Lang key part of the altar ({@code gui.guhs.guhscape.berg.altaar.<altaar>}). */
    public final String altaar;
    /** The rune's colour (textures, particles). */
    public final int kleur;
    /** From these levels one stone gives one more rune. */
    public final int[] meer;

    GsRune(String id, int level, double xp, String altaar, int kleur, int... meer) {
        this.id = id;
        this.level = level;
        this.xp = xp;
        this.altaar = altaar;
        this.kleur = kleur;
        this.meer = meer;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String item() {
        return "gs_" + id + "_rune";
    }

    /** Runes per krabbelsteen at this Runenmaken level. */
    public int perSteen(int lv) {
        int n = 1;
        for (int m : meer) {
            if (lv >= m) {
                n++;
            }
        }
        return n;
    }

    public String altaarSleutel() {
        return "gui.guhs.guhscape.berg.altaar." + altaar;
    }

    @Nullable
    public static GsRune van(String id) {
        for (GsRune r : values()) {
            if (r.id.equals(id)) {
                return r;
            }
        }
        return null;
    }
}
