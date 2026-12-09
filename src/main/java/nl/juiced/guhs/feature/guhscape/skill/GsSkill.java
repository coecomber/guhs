package nl.juiced.guhs.feature.guhscape.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;

/**
 * Guhscape: the 23 skills, in the order of the Skills tab (3 columns, read row by row). Bouwen is there but not playable yet in
 * 1.14 ({@code beschikbaar = false}: grey icon, "komt later", gains no XP).
 */
public enum GsSkill {
    AANVALLEN("aanvallen", "Aanvallen", true),
    KRACHT("kracht", "Kracht", true),
    VERDEDIGING("verdediging", "Verdediging", true),
    LEVENSPUNTEN("levenspunten", "Levenspunten", true),
    BOOGSCHIETEN("boogschieten", "Boogschieten", true),
    MAGIE("magie", "Magie", true),
    GEBED("gebed", "Gebed", true),
    HOUTHAKKEN("houthakken", "Houthakken", true),
    VUURMAKEN("vuurmaken", "Vuurmaken", true),
    VISSEN("vissen", "Vissen", true),
    KOKEN("koken", "Koken", true),
    MIJNBOUW("mijnbouw", "Mijnbouw", true),
    SMEDEN("smeden", "Smeden", true),
    AMBACHT("ambacht", "Ambacht", true),
    PIJLMAKEN("pijlmaken", "Pijlmaken", true),
    KRUIDENKUNDE("kruidenkunde", "Kruidenkunde", true),
    BEHENDIGHEID("behendigheid", "Behendigheid", true),
    DIEVERIJ("dieverij", "Dieverij", true),
    LANDBOUW("landbouw", "Landbouw", true),
    JAGEN("jagen", "Jagen", true),
    BOUWEN("bouwen", "Bouwen", false),
    RUNENMAKEN("runenmaken", "Runenmaken", true),
    MONSTERJACHT("monsterjacht", "Monsterjacht", true);

    public static final int AANTAL = values().length;

    private final String id;
    private final String naamNl;
    private final boolean beschikbaar;

    GsSkill(String id, String naamNl, boolean beschikbaar) {
        this.id = id;
        this.naamNl = naamNl;
        this.beschikbaar = beschikbaar;
    }

    public String id() {
        return id;
    }

    public boolean beschikbaar() {
        return beschikbaar;
    }

    public String sleutel() {
        return "guhscape.skill." + id;
    }

    /** The Dutch name (lang key, the Dutch text as fallback). */
    public Component naam() {
        return Component.translatableWithFallback(sleutel(), naamNl);
    }

    /** The 16x16 icon (Bouwen: the grey one). */
    public Identifier icoon() {
        return Guhs.id("textures/gui/guhscape/skill/" + (beschikbaar ? id : id + "_grijs") + ".png");
    }

    public static GsSkill van(String id) {
        for (GsSkill s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return null;
    }

    public static GsSkill vanIndex(int i) {
        return i >= 0 && i < AANTAL ? values()[i] : null;
    }
}
