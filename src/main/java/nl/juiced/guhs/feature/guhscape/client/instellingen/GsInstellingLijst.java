package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;

/**
 * Guhscape settings: every row of the settings screen, per category, with its key and default. The keys other slices read are
 * here too (with the default they use), so the screen shows them all:
 * {@code hulp.gebedsflick}, {@code hulp.baasteller}, {@code daken.verbergen}, {@code daken.boomkruinen}, {@code tooltip.aan},
 * {@code zonenaam.aan}. Texts: {@code gui.guhs.guhscape.instellingen.<sleutel>} (+ {@code .uitleg}, {@code .k<i>} for choices).
 */
public final class GsInstellingLijst {
    public enum Soort { AAN_UIT, GETAL, KEUZE, KNOP, SKILLS }

    /**
     * One row. GETAL: {@code min..max} in steps of {@code stap}, shown with {@code eenheid} ("%", "x"...); KEUZE: {@code keuzes}
     * options 0..n-1; KNOP: {@code doe} runs on a click.
     */
    public record Def(String sleutel, Soort soort, int standaard, int min, int max, int stap, int keuzes, String eenheid, Runnable doe) {
        public boolean aan() {
            return GsInstellingen.aan(sleutel, standaard != 0);
        }

        public int getal() {
            int v = GsInstellingen.getal(sleutel, standaard);
            return soort == Soort.KEUZE ? Math.floorMod(v, Math.max(1, keuzes)) : Math.max(min, Math.min(max, v));
        }

        public Component naam() {
            return Component.translatable(PREFIX + sleutel);
        }

        public Component uitleg() {
            return Component.translatable(PREFIX + sleutel + ".uitleg");
        }

        /** The value as text ("aan", "75%", "Langzaam"). */
        public Component waardeTekst() {
            return switch (soort) {
                case AAN_UIT -> Component.translatable(PREFIX + (aan() ? "aan" : "uit"));
                case GETAL -> Component.literal((min < 0 && getal() > 0 ? "+" : "") + getal() + eenheid);
                case KEUZE -> Component.translatable(PREFIX + sleutel + ".k" + getal());
                default -> Component.empty();
            };
        }

        public void standaardTerug() {
            if (soort == Soort.SKILLS) {
                for (String s : GsInstellingen.sleutels(sleutel + ".")) {
                    GsInstellingen.wis(s);
                }
            } else if (soort != Soort.KNOP) {
                GsInstellingen.wis(sleutel);
            }
        }
    }

    public record Categorie(String id, List<Def> rijen) {
        public Component naam() {
            return Component.translatable(PREFIX + "cat." + id);
        }
    }

    public static final String PREFIX = "gui.guhs.guhscape.instellingen.";

    // the keys (for the code of this slice; the other slices write the string)
    public static final String TOETSEN_AAN = "toetsen.aan", SHIFT_VALLEN = "klik.shift_laten_vallen", AANVALLEN = "klik.aanvallen",
            LINKSKLIK_KIEZEN = "klik.linksklik_kiezen", ZOOM_MIN = "camera.zoom_min", ZOOM_MAX = "camera.zoom_max",
            DRAAI_MUIS = "camera.draaisnelheid", DRAAI_PIJL = "camera.pijltjes", MIDDELKNOP = "camera.middelknop",
            CHAT_SPEL = "chat.spel", CHAT_PUBLIEK = "chat.publiek", CHAT_RUILEN = "chat.ruilen", XP_AAN = "xp.aan", XP_TELLER = "xp.teller",
            XP_SNELHEID = "xp.snelheid", XP_POSITIE = "xp.positie", XP_SKILL = "xp.skill", VOL_MUZIEK = "volume.muziek",
            VOL_EFFECTEN = "volume.effecten", VOL_OMGEVING = "volume.omgeving", UI_GROOTTE = "ui.grootte", MINIMAP_DRAAIT = "ui.minimap_draait",
            NAMEN_NPC = "namen.npc", NAMEN_GROND = "namen.grond", ECHTE_TEGEL = "hulp.echte_tegel", BESTEMMING = "hulp.bestemming",
            METRONOOM = "hulp.metronoom", METRONOOM_GELUID = "hulp.metronoom_geluid", GROTE_SPLATS = "hulp.grote_hitsplats",
            ESC_SLUIT = "toetsen.esc_sluit";

    /** Aanvallen: 0 = always right-click, 1 = left-click when the monster's level is lower or equal, 2 = always left-click. */
    public static final int AANVAL_RECHTS = 0, AANVAL_LAGER = 1, AANVAL_LINKS = 2;

    public static final List<Categorie> CATEGORIEEN = new ArrayList<>();

    static {
        CATEGORIEEN.add(new Categorie("bediening", List.of(
                aanUit(TOETSEN_AAN, true),
                knop("toetsen.instellen", GsToetsenScherm::open),
                aanUit(ESC_SLUIT, true),
                aanUit(SHIFT_VALLEN, false),
                keuze(AANVALLEN, AANVAL_LAGER, 3),
                aanUit(LINKSKLIK_KIEZEN, true))));
        CATEGORIEEN.add(new Categorie("camera", List.of(
                getal(ZOOM_MIN, 6, 4, 14, 1, ""),
                getal(ZOOM_MAX, 26, 14, 40, 2, ""),
                getal(DRAAI_MUIS, 100, 25, 300, 25, "%"),
                getal(DRAAI_PIJL, 100, 25, 300, 25, "%"),
                aanUit(MIDDELKNOP, true))));
        CATEGORIEEN.add(new Categorie("chat", List.of(
                keuze(CHAT_SPEL, 0, 2),
                keuze(CHAT_PUBLIEK, 0, 2),
                keuze(CHAT_RUILEN, 0, 2),
                aanUit(XP_AAN, true),
                aanUit(XP_TELLER, true),
                keuze(XP_SNELHEID, 1, 3),
                keuze(XP_POSITIE, 0, 3),
                new Def(XP_SKILL, Soort.SKILLS, 1, 0, 0, 0, 0, "", null))));
        CATEGORIEEN.add(new Categorie("geluid", List.of(
                getal(VOL_MUZIEK, 100, 0, 100, 10, "%"),
                getal(VOL_EFFECTEN, 100, 0, 100, 10, "%"),
                getal(VOL_OMGEVING, 100, 0, 100, 10, "%"))));
        CATEGORIEEN.add(new Categorie("weergave", List.of(
                getal(UI_GROOTTE, 0, -3, 3, 1, ""),
                aanUit(MINIMAP_DRAAIT, true),
                aanUit(NAMEN_NPC, true),
                aanUit(NAMEN_GROND, true),
                aanUit("tooltip.aan", true),
                aanUit("zonenaam.aan", true),
                aanUit("daken.verbergen", true),
                aanUit("daken.boomkruinen", false))));
        CATEGORIEEN.add(new Categorie("hulpjes", List.of(
                aanUit(ECHTE_TEGEL, true),
                aanUit(BESTEMMING, true),
                aanUit(METRONOOM, true),
                aanUit(METRONOOM_GELUID, false),
                aanUit(GROTE_SPLATS, true),
                aanUit("hulp.gebedsflick", true),
                aanUit("hulp.baasteller", true))));
        CATEGORIEEN.add(new Categorie("linksklik", List.of()));   // (filled live from the stored choices, see GsInstellingenScherm)
    }

    private GsInstellingLijst() {
    }

    private static Def aanUit(String s, boolean standaard) {
        return new Def(s, Soort.AAN_UIT, standaard ? 1 : 0, 0, 1, 1, 0, "", null);
    }

    private static Def getal(String s, int standaard, int min, int max, int stap, String eenheid) {
        return new Def(s, Soort.GETAL, standaard, min, max, stap, 0, eenheid, null);
    }

    private static Def keuze(String s, int standaard, int n) {
        return new Def(s, Soort.KEUZE, standaard, 0, n - 1, 1, n, "", null);
    }

    private static Def knop(String s, Runnable doe) {
        return new Def(s, Soort.KNOP, 0, 0, 0, 0, 0, "", doe);
    }

    /** The row of this key (any category), or null. */
    public static Def def(String sleutel) {
        for (Categorie c : CATEGORIEEN) {
            for (Def d : c.rijen()) {
                if (d.sleutel().equals(sleutel)) {
                    return d;
                }
            }
        }
        return null;
    }

    /** Shortcut for this slice's own readers: the value with the default from the list. */
    static boolean aan(String sleutel) {
        Def d = def(sleutel);
        return d != null ? d.aan() : GsInstellingen.aan(sleutel, true);
    }

    static int getal(String sleutel) {
        Def d = def(sleutel);
        return d != null ? d.getal() : GsInstellingen.getal(sleutel, 0);
    }
}
