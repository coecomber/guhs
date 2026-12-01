package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 8 "Het Ridderrijk", slice verhaal: quests, NPCs, scenes' texts, secrets, book pages, travel, titles, FTB. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.verhaal}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8VerhaalClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8verhaal.*}, dev command {@code /guhs vadsrijk z8verhaal}.
 */
public final class Z8VerhaalRegistry {
    private Z8VerhaalRegistry() {
    }

    public static void register(IEventBus modBus) {
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("z8_"));   // the z8_ places are found by this slice's own check
        // the zone's two book pages show only once the server opened zone 8 (until then the grey "???" row)
        Voltooiing.VERBORGEN.put("zone8", p -> ZonePoort.open() >= 8);
        Voltooiing.VERBORGEN.put(NiemandslandBoek.id(8), p -> ZonePoort.open() >= 8);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
