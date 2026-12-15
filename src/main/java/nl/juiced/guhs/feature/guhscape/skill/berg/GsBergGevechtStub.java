// STUB golf3: de lead verwijdert dit bij het samenvoegen
package nl.juiced.guhs.feature.guhscape.skill.berg;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * STUB golf3: de lead verwijdert dit bij het samenvoegen (and the one line in {@link GsBerg#register}).
 * Agent gevecht owns the weapons and armour ({@code gs_<metaal>_<soort>}); agent berg only names them by id. For berg's own tests
 * and screenshots these stand-ins are registered here (bronze, iron and steel; no models: they look like the missing texture).
 * The axe ({@code gs_<metaal>_bijl}) is also stubbed: berg does not register axes (Houthakken / gevecht decide who owns them).
 */
public final class GsBergGevechtStub {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    static {
        for (String m : new String[] {"brons", "ijzer", "staal"}) {
            for (GsRecepten.Smeedsel s : GsRecepten.SMEEDSELS) {
                String id = "gs_" + m + "_" + s.soort();
                if (!GsBergItems.ALLE.containsKey(id)) {
                    ITEMS.registerSimpleItem(id, () -> new net.minecraft.world.item.Item.Properties());
                }
            }
        }
    }

    private GsBergGevechtStub() {
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
