package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.List;

import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * One thing you can make at a station (or with a tool in your bag): what it costs, what it gives, the level and XP. Public data,
 * also for the later tooltip ("Vereist: 15 Smeden").
 *
 * @param id          unique, e.g. {@code smelt_brons}, {@code smeed_brons_dolk}, {@code vorm_pot}
 * @param station     where it is made
 * @param groep       the tab in the make screen (anvil: the metal; oven: "staven" / "sieraden")
 * @param skill       the skill that trains (and whose level counts)
 * @param level       the level needed
 * @param xp          base XP per make (x RATE in GsSkills)
 * @param uit         item id (without namespace) that comes out; may be another agent's (looked up at runtime)
 * @param uitAantal   how many come out per make
 * @param in          what is used up per make
 * @param gereedschap tools you must carry (not used up): hammer, moulds
 * @param ticks       game ticks per make
 * @param faalKans    chance a make fails and the materials are lost (iron: 0.5 without the Smeltring)
 */
public record GsRecept(String id, Station station, String groep, GsSkill skill, int level, double xp, String uit, int uitAantal,
                       List<Stuk> in, List<String> gereedschap, int ticks, double faalKans) {

    /** {@code n} of item {@code item} (id without namespace). */
    public record Stuk(String item, int n) {
    }

    /** Where things are made. BEITEL = anywhere, chisel on a rough gem (no block). */
    public enum Station {
        OVEN("oven"), AAMBEELD("aambeeld"), WIEL("pottenbakkerswiel"), POTTENOVEN("pottenoven"), WATERTON("waterton"), BEITEL("beitel");

        public final String id;

        Station(String id) {
            this.id = id;
        }

        public static Station van(String id) {
            for (Station s : values()) {
                if (s.id.equals(id)) {
                    return s;
                }
            }
            return null;
        }
    }
}
