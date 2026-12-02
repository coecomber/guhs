package nl.juiced.guhs.feature.vadsrijk.niemandsland;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.bus.api.IEventBus;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * Round 3, slice leven: life in no-man's-land between Het Zijdeland and Vadswatt ({@link NlNpcs}, {@link NlHaken},
 * {@link NlPlekken}). The small quests are data in data/guhs/vadsrijk/npc/quests_nl.json (ids {@code z7_nl_*}: they follow zone 7's
 * gate); texts tools/features/vadsrijk_nl_leven.py. Their Verkenningsboek place (2026-11-28): the sub-page "Niemandsland" of the
 * nearest main zone, see {@link NiemandslandBoek} ({@link #boek}; texts tools/features/vadsrijk_voltooiing.py).
 */
public final class NlRegistry {
    /** Vadsmunten for a full no-man's-land page. */
    static final long BELONING = 20000;

    /** The quest objects you see lying about (1.11.6, VondstLook): only looks, nobody ever has one. */
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    static {
        for (String id : List.of("vr_nl_dobber", "vr_nl_veertje", "vr_nl_bloemetjes")) {
            ITEMS.registerSimpleItem(id, () -> new Item.Properties());
        }
    }

    private NlRegistry() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        NlNpcs.init();
        NlHaken.registreer();
        boek();
        nl.juiced.guhs.world.TikWacht.post("NlRegistry:tick", e -> NlHaken.tick(e.getServer()));
    }

    /** The no-man's-land pages round zone 6 and 7: what there is to find; the spots decide the page. */
    private static void boek() {
        String t = ZoneBoeken.T;
        NiemandslandBoek.pagina(6, BELONING);
        NiemandslandBoek.pagina(7, BELONING);
        NiemandslandBoek.pagina(8, BELONING);   // z8: the strip Zijdeland - Het Ridderrijk (hidden until the server opens zone 8: Z8VerhaalRegistry)
        NiemandslandBoek.quests(id -> id.startsWith("z7_nl_"), q -> NlPlekken.NPC.get(q.gever()));
        NiemandslandBoek.bron("uitkijk", t + "cat.uitkijk", "minecraft:spyglass", () -> {
            List<WereldPlekken.Uitkijk> uit = new ArrayList<>();
            for (String id : NlPlekken.UITKIJK_IDS) {
                uit.add(new WereldPlekken.Uitkijk(id, NlPlekken.poi(id)));
            }
            return ZoneBoeken.uitkijken(uit, List.of());
        });
        NiemandslandBoek.bron("kampvuur", t + "cat.kampvuur", "minecraft:campfire", () -> NlPlekken.KAMPVUREN.entrySet().stream()
                .map(e -> ZoneBoeken.kampvuur(e.getValue(), t + "nl.vuur." + e.getKey())).toList());
        NiemandslandBoek.bron("knuffel", t + "cat.knuffel", "minecraft:pink_wool",
                () -> ZoneBoeken.geheimen(NlHaken.KNUFFELS, NlPlekken.KNUFFEL, "vadsrijk.nlleven.knuffel.", List.of()));
        NiemandslandBoek.plekjes("grenspaal", t + "cat.grenspaal", "minecraft:chiseled_polished_blackstone", t + "nl.", NlPlekken.GRENSPALEN);
        NiemandslandBoek.plekjes("plekje", t + "cat.plekje", "minecraft:oak_sign", t + "nl.", NlPlekken.PLEKJES);
    }
}
