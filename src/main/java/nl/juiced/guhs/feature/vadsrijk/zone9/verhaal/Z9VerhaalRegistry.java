package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 9 "Het Opengeslagen Boek", slice verhaal: quests, NPCs, scenes, strips, letters, book page, travel, titles. Empty (z9-contract):
 * the slice fills this class and its own package {@code zone9.verhaal}; it is called from VadsrijkFeature ({@code register},
 * {@code payloads}) and {@code client.Z9VerhaalClient} from VadsrijkClient. Lang prefix {@code vadsrijk.z9verhaal.*}, dev command
 * {@code /guhs vadsrijk z9verhaal}.
 */
public final class Z9VerhaalRegistry {
    private Z9VerhaalRegistry() {
    }

    public static void register(IEventBus modBus) {
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("z9_"));   // the z9_ places are found by this slice's own check
        // the zone's book page shows only once the server opened zone 9 (until then the grey "???" row); there is no no-man's-land page 9
        Voltooiing.VERBORGEN.put("zone9", p -> ZonePoort.open() >= 9);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
