package nl.juiced.guhs.feature.vadsrijk.voltooiing;

import net.minecraft.ChatFormatting;
import nl.juiced.guhs.feature.titels.Titels;

/** The 100 % titles ("Kenner van Zwamzoet"...): earned once the zone's reward was handed out (shown in the normal world too). */
final class VoltooiingTitels {
    private VoltooiingTitels() {
    }

    /** User 2026-11-28: the separate title for everything on the continent so far. The book ids; later continent zones join this list. */
    static final java.util.List<String> CONTINENT = java.util.List.of("zone6", "zone7", "zone6_niemandsland", "zone7_niemandsland",
            "zone_piep");   // (user 2026-11-29: the hidden Piep Paradijs counts for "Nerd" too)
    static final String CONTINENT_TITEL = "vr_kenner_van_het_continent";

    static void registreerContinent() {
        if (Titels.van(CONTINENT_TITEL) == null) {
            Titels.registreer(new Titels.Titel(CONTINENT_TITEL, "gui.guhs.titels.naam." + CONTINENT_TITEL, ChatFormatting.GOLD, "minecraft:filled_map",
                    p -> CONTINENT.stream().allMatch(id -> Voltooiing.beloond(p, id))));
        }
    }

    static void registreer(Voltooiing.ZoneBoek z) {
        if (z.titelId().isEmpty() || Titels.van(z.titelId()) != null) {
            return;
        }
        Titels.registreer(new Titels.Titel(z.titelId(), "gui.guhs.titels.naam." + z.titelId(), ChatFormatting.LIGHT_PURPLE, "minecraft:writable_book",
                p -> Voltooiing.beloond(p, z.id())));
    }
}
