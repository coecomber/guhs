package nl.juiced.guhs.feature.guhscape.skill;

/**
 * STUB by the kern slice (CONTRACT_POC.md: the ui slice owns GsSkill); at the merge THE UI SLICE'S VERSION WINS. The 23 skills in
 * the contract's order; kern only uses the constant names.
 */
public enum GsSkill {
    AANVALLEN(true), KRACHT(true), VERDEDIGING(true), LEVENSPUNTEN(true), BOOGSCHIETEN(true), MAGIE(true), GEBED(true),
    HOUTHAKKEN(true), VUURMAKEN(true), VISSEN(true), KOKEN(true), MIJNBOUW(true), SMEDEN(true), AMBACHT(true), PIJLMAKEN(true),
    KRUIDENKUNDE(true), BEHENDIGHEID(true), DIEVERIJ(true), LANDBOUW(true), JAGEN(true), BOUWEN(false), RUNENMAKEN(true),
    MONSTERJACHT(true);

    private final boolean beschikbaar;

    GsSkill(boolean beschikbaar) {
        this.beschikbaar = beschikbaar;
    }

    public boolean beschikbaar() {
        return beschikbaar;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
