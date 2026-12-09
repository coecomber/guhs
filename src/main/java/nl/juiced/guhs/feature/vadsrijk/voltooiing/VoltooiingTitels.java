package nl.juiced.guhs.feature.vadsrijk.voltooiing;

import net.minecraft.ChatFormatting;
import nl.juiced.guhs.feature.titels.Titels;

/** The 100 % titles ("Kenner van Zwamzoet"...): earned once the zone's reward was handed out (shown in the normal world too). */
final class VoltooiingTitels {
    private VoltooiingTitels() {
    }

    /** User 2026-11-28: the separate title for everything on the continent so far. The book ids; later continent zones join this list. */
    static final java.util.List<String> CONTINENT = java.util.List.of("zone6", "zone7", "zone8", "zone9", "zone10", "zone11", "zone6_niemandsland", "zone7_niemandsland",
            "zone8_niemandsland", "zone_piep");   // (user 2026-11-29: the hidden Piep Paradijs counts for "Nerd" too)
    /** User 2026-11-30: "Nerd" is for 100 % of the WHOLE continent: nobody can have it until that exists (up to the Keizerzone).
     *  1.13.0: zones 10 + 11 are out, the continent is complete: earnable. */
    static final boolean CONTINENT_AF = true;
    private static final String UITGELEGD = "guhs_nerd_later";
    static final String CONTINENT_TITEL = "vr_kenner_van_het_continent";

    static void registreerContinent() {
        if (Titels.van(CONTINENT_TITEL) == null) {
            Titels.registreer(new Titels.Titel(CONTINENT_TITEL, "gui.guhs.titels.naam." + CONTINENT_TITEL, ChatFormatting.GOLD, "minecraft:filled_map",
                    p -> CONTINENT_AF && CONTINENT.stream().allMatch(id -> Voltooiing.beloond(p, id))));
        }
    }

    /** At login: who wore or earned "Nerd" before 1.12.0 shows no title instead of some other one, with one line why (once). */
    static void nerdAf(net.minecraft.server.level.ServerPlayer p) {
        net.minecraft.nbt.CompoundTag t = nl.juiced.guhs.quest.GuhQuests.saved(p);
        java.util.List<String> bekend = new java.util.ArrayList<>(java.util.List.of(t.getStringOr(Titels.BEKEND, "").split(",")));
        boolean droeg = Titels.keuze(p).equals(CONTINENT_TITEL);
        if (CONTINENT_AF || !droeg && !bekend.contains(CONTINENT_TITEL)) {
            return;
        }
        if (droeg) {
            t.putString(Titels.KEUZE, Titels.GEEN);
        }
        bekend.remove(CONTINENT_TITEL);   // (announced again when it is really earned)
        t.putString(Titels.BEKEND, String.join(",", bekend));
        if (!t.getBooleanOr(UITGELEGD, false)) {
            t.putBoolean(UITGELEGD, true);
            p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.voltooiing.nerd_later").withStyle(ChatFormatting.GOLD));
        }
        Titels.ververs(p);
    }

    static void registreer(Voltooiing.ZoneBoek z) {
        if (z.titelId().isEmpty() || Titels.van(z.titelId()) != null) {
            return;
        }
        Titels.registreer(new Titels.Titel(z.titelId(), "gui.guhs.titels.naam." + z.titelId(), ChatFormatting.LIGHT_PURPLE, "minecraft:writable_book",
                p -> Voltooiing.beloond(p, z.id())));
    }
}
