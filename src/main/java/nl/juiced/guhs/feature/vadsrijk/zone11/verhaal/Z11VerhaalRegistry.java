package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 11 "Het Keizerrijk", slice verhaal: quests (18 main, 41 side), NPCs and their two sets per ring, scenes, Kinderbriefjes, letters, the
 * pluiskoek, book page, travel, guide, titles. Empty (z11-contract) apart from the three lines below: the slice fills this class and its own
 * package {@code zone11.verhaal}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11VerhaalClient}
 * from VadsrijkClient. Lang prefix {@code vadsrijk.zone11verhaal.*}, TF module {@code tools/features/vadsrijk_zone11_verhaal.py}.
 */
public final class Z11VerhaalRegistry {
    private Z11VerhaalRegistry() {
    }

    public static void register(IEventBus modBus) {
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("zone11_"));   // the zone11_ places are found by this slice's own check
        // the zone's book page shows only once the server opened zone 11 (until then the grey "???" row)
        Voltooiing.VERBORGEN.put(Z11Ids.BOEK, p -> ZonePoort.open() >= Z11Ids.ZONE);
        Z11Reizen.registreer();
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
