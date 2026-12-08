package nl.juiced.guhs.feature.vadsrijk.party;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.zone6.raid.Z6Raid;

/**
 * W-PARTY: group queueing from the Party tab. The party leader puts the whole party (the online members in the Vadsrijk) in the
 * queue of a dungeon ({@link #DUNGEON}, w-grot's finder through an adapter) or of the raid ({@link Z6Raid#partyInRij}).
 */
public final class Wachtrijen {
    /** Set by integration (an adapter around w-grot's DungeonRij); null = no dungeon finder yet. */
    @Nullable
    public static DungeonWachtrij DUNGEON;
    /** Gametests: no Vadsrijk check for the members. */
    public static boolean TEST;

    private Wachtrijen() {
    }

    /** The leader + the online members in the Vadsrijk (leader first); an empty list when p is no leader. */
    public static List<ServerPlayer> groep(ServerPlayer p) {
        List<ServerPlayer> uit = new ArrayList<>();
        Partijen.Party party = Partijen.party(p);
        if (party == null) {
            uit.add(p);
            return uit;
        }
        if (!party.leider.equals(p.getUUID())) {
            return uit;
        }
        uit.add(p);
        for (ServerPlayer l : Partijen.leden(p)) {
            if (l != p && (TEST || Vadsrijk.in(l))) {
                uit.add(l);
            }
        }
        return uit;
    }

    /** The leader queues the party for a dungeon. Returns null when queued, else the reason. */
    @Nullable
    public static Component dungeon(ServerPlayer p, String dungeon) {
        if (DUNGEON == null) {
            return Component.translatable("vadsrijk.party.rij.geen_dungeons");
        }
        List<ServerPlayer> wie = groep(p);
        if (wie.isEmpty()) {
            return Component.translatable("vadsrijk.kern.party.niet_leider");
        }
        return DUNGEON.partyInRij(p, wie, dungeon);
    }

    /** The leader queues the party for the raid. Returns null when queued, else the reason. */
    @Nullable
    public static Component raid(ServerPlayer p) {
        return raid(p, "");
    }

    /**
     * Z7-RAID: which raid ("z6", "z7", "z8"; "" = by where the leader stands: in zone 8 or the raid's pocket = De Rijdende Burcht, in
     * zone 7 or the Wijstoren's pocket = De Wijstoren, else De Sterrendovende Toren).
     */
    @Nullable
    public static Component raid(ServerPlayer p, String welke) {
        List<ServerPlayer> wie = groep(p);
        if (wie.isEmpty()) {
            return Component.translatable("vadsrijk.kern.party.niet_leider");
        }
        String r = switch (welk(p, welke)) {
            case "zone10" -> nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10Raid.partyInRij(wie);   // z10: De Grote Pers
            case "zone11" -> nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11Raid.partyInRij(wie);   // z11: Het Hof van Nooitgenoeg
            case "z8" -> nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8Raid.partyInRij(wie);
            case "z7" -> nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7Raid.partyInRij(wie);
            default -> Z6Raid.partyInRij(wie);
        };
        return r == null ? null : Component.translatable(r);
    }

    /** The raids of the party queue (commands, buttons). */
    public static final List<String> RAIDS = List.of("z6", "z7", "z8", "zone10", "zone11");   // z10: "zone10" (its data extra("zone10raid")); z11: "zone11" (extra("zone11raid"); NOT a Vahoegje raid)

    /** "z6" / "z7" / "z8": the raid asked for, else the one of the place where the leader stands. */
    public static String welk(ServerPlayer p, String welke) {
        if (RAIDS.contains(welke)) {
            return welke;
        }
        double x = p.getX(), y = p.getY(), z = p.getZ();
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone11(x, z) || nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidPlekken.in(x, y, z)
                || nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinalePlekken.in(x, y, z)) {
            return "zone11";   // z11: Het Hof van Nooitgenoeg (before zone 10: their tiles overlap)
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone10(x, z) || nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidPlekken.in(x, y, z)) {
            return "zone10";   // z10: De Grote Pers
        }
        if (nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.zoneVan(x, y, z) == nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.Zone.Z8
                || nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone9(x, z)   // z9: no raid of its own, the nearest one
                || nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidPlekken.in(x, y, z)) {
            return "z8";
        }
        return nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken.inTegels(x, z)
                || nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidPlekken.inToren(x, y, z) ? "z7" : "z6";
    }
}
