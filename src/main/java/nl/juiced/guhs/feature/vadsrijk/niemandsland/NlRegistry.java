package nl.juiced.guhs.feature.vadsrijk.niemandsland;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.bus.api.IEventBus;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;

/**
 * Round 3, slice leven: life in no-man's-land between Het Zijdeland and Vadswatt ({@link NlNpcs}, {@link NlHaken},
 * {@link NlPlekken}). The six small quests are data in data/guhs/vadsrijk/npc/quests_nl.json (ids {@code z7_nl_*}: they count for
 * zone 7 and follow its gate); texts tools/features/vadsrijk_nl_leven.py. Their Verkenningsboek place: zone 7's page, the quests in
 * "zij" (automatic) and the sights in the category {@link #CATEGORIE} ({@link #categorie}, added by Z7VerhaalRegistry).
 */
public final class NlRegistry {
    /** The Verkenningsboek category id of the sights of no-man's-land on zone 7's page (guhs_vw_tools/NIEMANDSLAND.md). */
    public static final String CATEGORIE = "niemandsland";

    private NlRegistry() {
    }

    public static void register(IEventBus modBus) {
        NlNpcs.init();
        NlHaken.registreer();
        nl.juiced.guhs.world.TikWacht.post("NlRegistry:tick", e -> NlHaken.tick(e.getServer()));
    }

    /** Zone 7's book category "niemandsland": the knuffel at the overturned cart, the lookout tower, the travel campfire. */
    public static Categorie categorie() {
        List<Ding> l = new ArrayList<>(ZoneBoeken.geheimen(NlHaken.KNUFFELS, NlPlekken.KNUFFEL, "vadsrijk.nlleven.knuffel.", List.of()));
        List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
        for (String id : NlPlekken.UITKIJK_IDS) {
            uit.add(new WereldPlekken.Uitkijk(id, NlPlekken.poi(id)));
        }
        l.addAll(ZoneBoeken.uitkijken(uit, List.of()));
        l.addAll(ZoneBoeken.kampvuren(List.of(NlPlekken.KAMPVUUR), List.of()));
        return new Categorie(CATEGORIE, "vadsrijk.nlleven.categorie", "minecraft:oak_sign", l);
    }
}
