// STUB golf3: de lead verwijdert dit bij het samenvoegen
package nl.juiced.guhs.feature.guhscape.skill.bos;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * STUB (skills-bos, golf 3): items of OTHER agents that skills-bos only uses by id string, registered here so the chains can be tested
 * on this branch. Owners: pijlpunten = berg; afgewerkte pijlen + bogen = gevecht; boogpees, meel, emmers = quests; rauwe kip / rauw
 * vlees = gevecht (drops). The lead deletes this file (and its one line in {@link GsBos#register}) when merging.
 */
public final class GsBosItemsStub {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    static {
        for (String m : new String[] {"brons", "ijzer", "staal"}) {
            ITEMS.registerSimpleItem("gs_" + m + "_pijlpunt", Item.Properties::new);
            ITEMS.registerSimpleItem("gs_" + m + "_pijl", Item.Properties::new);
        }
        for (String h : new String[] {"gewoon", "eiken", "wilgen"}) {
            ITEMS.registerSimpleItem("gs_" + h + "_kortboog", Item.Properties::new);
            ITEMS.registerSimpleItem("gs_" + h + "_langboog", Item.Properties::new);
        }
        for (String id : new String[] {"gs_boogpees", "gs_meel", "gs_emmer_water", "gs_emmer", "gs_rauwe_kip", "gs_rauw_vlees"}) {
            ITEMS.registerSimpleItem(id, Item.Properties::new);
        }
    }

    private GsBosItemsStub() {
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
