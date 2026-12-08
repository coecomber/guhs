package nl.juiced.guhs.feature.vadsrijk.npc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * The airship's travel map (fix round 2, g-ux; reworked in 1.10.3): every airship NPC opens an illustrated map of the Vadsrijk
 * (client {@code npc/client/ReiskaartScherm}, art by tools/features/vadsrijk_reiskaart_art.py), the Vadsrijk menu shows the same
 * map look-only. All seven places sit at their real spots ({@link ReiskaartIndeling}: one linear world -> image mapping). A place
 * is open once the main story brought you there; the others are greyed with a "?" and a short requirement line; places in a zone
 * that is closed for you are teasers under a grey mist. 1.10.3: the map also gets your real position, the main area names and the
 * campfires you lit, but only for zones open for you ({@link #namen}, {@link #vuren}). A click on an open place flies there
 * through {@link QuestMotor#vliegNaar} (the same flights as the bells).
 */
public final class Reiskaart {
    /** All places in map order (their spots: {@link ReiskaartIndeling#PLEKKEN}). */
    public static final List<String> PLEKKEN = List.of("knuffelkamp", "zwamzoet", "kandijkom", "schemerwortel", "lampionkust", "hoogvads", "zijdeland", "vadswatt", "ridderrijk", "opengeslagen_boek", "holle_berg", "keizerrijk");   // T-Z4VERHAAL: zone4 -> lampionkust; T-Z5VERHAAL: + hoogvads; U-Z6VERHAAL: + zijdeland; Z7-verhaal: + vadswatt
    /** States: open (click to fly), you are here, not discovered yet (grey "?", reason), a teaser for later (grey "?"). */
    public static final int OPEN = 0, HIER = 1, ONBEKEND = 2, TEASER = 3;
    /** How long after opening the map a choice is accepted (ticks): the map can only be used at an airship NPC. */
    static final long GELDIG = 20 * 60 * 3;
    private static final Map<UUID, Long> OPEN_SINDS = new ConcurrentHashMap<>();

    private Reiskaart() {
    }

    /** Where the player is now: the camp island, zone 1's mainland or zone 2. */
    public static String hier(ServerPlayer p) {
        if (!Vadsrijk.in(p)) {
            return "";   // (g-int: outside the dimension you are at none of them; a gametest far at z -7M looked like zone 2)
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone5.verhaal.Z5VerhaalPlekken.zone5(p.getX(), p.getY(), p.getZ())) {
            return "hoogvads";   // T-Z5VERHAAL
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.zone6(p.getX(), p.getY(), p.getZ())) {
            return "zijdeland";   // U-Z6VERHAAL
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone7.verhaal.Z7VerhaalPlekken.zone7(p.getX(), p.getY(), p.getZ())) {
            return "vadswatt";   // Z7-verhaal
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8VerhaalPlekken.zone8(p.getX(), p.getY(), p.getZ())) {
            return "ridderrijk";   // z8
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9VerhaalPlekken.zone9(p.getX(), p.getY(), p.getZ())) {
            return "opengeslagen_boek";   // z9
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11VerhaalPlekken.zone11(p.getX(), p.getY(), p.getZ())) {
            return "keizerrijk";   // z11 (before zone 10: their tiles overlap)
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10VerhaalPlekken.zone10(p.getX(), p.getY(), p.getZ())) {
            return "holle_berg";   // z10
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone4.verhaal.Z4VerhaalPlekken.zone4(p.getX(), p.getY(), p.getZ())) {
            return "lampionkust";   // T-Z4VERHAAL
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone3.wereld.Z3WereldPlekken.inZone3(p.getX(), p.getZ())) {
            return "schemerwortel";   // [z3-wereld]
        }
        return QuestStap.zone2(p.getX(), p.getZ()) ? "kandijkom" : QuestStap.eiland(p.getX(), p.getZ()) ? "knuffelkamp" : "zwamzoet";
    }

    /** One place for this player: its state, the reason key (ONBEKEND/TEASER) and its argument (the player's level). */
    public static NpcPayloads.ReisPlek plek(ServerPlayer p, String id) {
        String poort = nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.reisSlot(p, id);
        if (poort != null) {   // X-ZONE1: a closed zone: grey, "binnenkort"; 1.10.2: closed for this player: the book % to reach
            if (nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.isEis(poort)) {
                int z = nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.plekZone(id);
                int[] amb = nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtVerhaal.telling(p, Math.max(1, z - 1));
                if (amb[0] < amb[1] && nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.verhaalKlaar(p, Math.max(1, z - 1))) {   // 1.10.4
                    return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.zonepoort.eis.kaart_ambacht", amb[1] - amb[0]);
                }
                return new NpcPayloads.ReisPlek(id, TEASER, nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.verhaalKlaar(p, Math.max(1, z - 1))
                        ? "vadsrijk.zonepoort.eis.kaart" : "vadsrijk.zonepoort.eis.kaart_verhaal",
                        nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.boekProcent(p, Math.max(1, z - 1)));
            }
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.zonepoort.kaart", 0);
        }
        if (id.equals("schemerwortel") && !nl.juiced.guhs.feature.vadsrijk.zone3.wereld.Z3Reizen.zone2Klaar(p)
                && !nl.juiced.guhs.feature.vadsrijk.zone3.wereld.Z3Reizen.bereikt(p)) {   // [z3-wereld] a real place once zone 2 is done
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("zijdeland") && !nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6Verhaal.magZien(p)) {   // U-Z6VERHAAL: a teaser until the great swim
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("vadswatt") && !nl.juiced.guhs.feature.vadsrijk.zone7.verhaal.Z7Verhaal.magZien(p)) {   // Z7-verhaal: a teaser until zone 6's story is done
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("ridderrijk") && !nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8Reizen.magZien(p)) {   // z8
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("opengeslagen_boek") && !nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9Reizen.magZien(p)) {   // z9
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("holle_berg") && !nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Reizen.magZien(p)) {   // z10
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("keizerrijk") && !nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11Reizen.magZien(p)) {   // z11
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("hoogvads") && !nl.juiced.guhs.feature.vadsrijk.zone5.verhaal.Z5Verhaal.magZien(p)) {   // T-Z5VERHAAL: a teaser until zone 4 is done
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        if (id.equals("lampionkust") && !nl.juiced.guhs.feature.vadsrijk.zone3.npc.Z3NpcApi.zone3Klaar(p)
                && !nl.juiced.guhs.feature.vadsrijk.zone4.verhaal.Z4Verhaal.bereikt(p)) {   // T-Z4VERHAAL: a real place once zone 3 is done
            return new NpcPayloads.ReisPlek(id, TEASER, "vadsrijk.npc.reiskaart.binnenkort", 0);
        }
        String slot = QuestMotor.reisSlot(p, id);
        if (slot != null) {
            return new NpcPayloads.ReisPlek(id, ONBEKEND, slot + ".kort", Spelers.level(p));
        }
        return new NpcPayloads.ReisPlek(id, id.equals(hier(p)) ? HIER : OPEN, "", 0);
    }

    public static NpcPayloads.Reiskaart bouw(ServerPlayer p) {
        List<NpcPayloads.ReisPlek> l = new ArrayList<>();
        for (String id : PLEKKEN) {
            if (id.equals("ridderrijk") && nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.serverDicht(p, 8)) {
                continue;   // z8: no teaser before the server opens it (who lives there is a surprise)
            }
            if (id.equals("opengeslagen_boek") && nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.serverDicht(p, 9)) {
                continue;   // z9: likewise
            }
            if (id.equals("holle_berg") && nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.serverDicht(p, 10)) {
                continue;   // z10: likewise
            }
            if (id.equals("keizerrijk") && nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.serverDicht(p, 11)) {
                continue;   // z11: likewise
            }
            l.add(plek(p, id));
        }
        return new NpcPayloads.Reiskaart(hier(p), l, p.getBlockX(), p.getBlockZ(), namen(p), vuren(p));
    }

    /** 1.10.3: may the map show names / campfires of zone {@code zone} to this player? (zone 0 = the camp: always.) */
    public static boolean zoneZichtbaar(ServerPlayer p, int zone) {
        return zone <= 0 || !nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.dicht(p, zone);
    }

    /** 1.10.3: the area labels of the zones that are open for this player (no spoilers for closed zones). */
    public static List<NpcPayloads.ReisNaam> namen(ServerPlayer p) {
        List<NpcPayloads.ReisNaam> l = new ArrayList<>();
        boolean[] zicht = new boolean[nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.MAX_ZONE + 1];
        for (int z = 0; z < zicht.length; z++) {
            zicht[z] = zoneZichtbaar(p, z);
        }
        for (ReiskaartIndeling.Naam n : ReiskaartIndeling.NAMEN) {
            if (n.zone() >= 0 && n.zone() < zicht.length && zicht[n.zone()]) {
                l.add(new NpcPayloads.ReisNaam(n.gebied(), n.zone(), n.x(), n.z()));
            }
        }
        if (nl.juiced.guhs.feature.vadsrijk.piep.leven.PpGebied.gevonden(p)) {   // Piep-leven: hidden until you found it
            ReiskaartIndeling.Naam n = ReiskaartIndeling.PARADIJS;
            l.add(new NpcPayloads.ReisNaam(n.gebied(), n.zone(), n.x(), n.z()));
        }
        return l;
    }

    /** 1.10.3: the campfires this player lit/used (the Verkenningsboek's memory + the checkpoint), in zones open for him. */
    public static List<NpcPayloads.ReisVuur> vuren(ServerPlayer p) {
        List<net.minecraft.core.BlockPos> alle = new ArrayList<>(nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.vuren(p));
        net.minecraft.core.BlockPos cp = Spelers.data(p).checkpoint;
        if (cp != null && alle.stream().noneMatch(b -> b.distSqr(cp) <= 9)) {
            alle.add(cp);
        }
        List<NpcPayloads.ReisVuur> l = new ArrayList<>();
        for (net.minecraft.core.BlockPos b : alle) {
            int zone = nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.zoneOp(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            if (zoneZichtbaar(p, zone) && l.size() < 1000) {
                l.add(new NpcPayloads.ReisVuur(b.getX(), b.getZ(), zone));
            }
        }
        return l;
    }

    /** Opens the map for this player (at an airship NPC). */
    public static void open(ServerPlayer p) {
        OPEN_SINDS.put(p.getUUID(), p.level().getGameTime());
        NpcPayloads.stuur(p, bouw(p));
    }

    /** The player clicked a place on the map: fly when it is open (and the map was opened at an airship NPC just now). */
    static void kies(ServerPlayer p, String id) {
        Long sinds = OPEN_SINDS.remove(p.getUUID());
        if (sinds == null || p.level().getGameTime() - sinds > GELDIG || !(Vadsrijk.in(p) || QuestMotor.VLIEG_TEST != null)) {
            return;
        }
        NpcPayloads.ReisPlek pl = PLEKKEN.contains(id) ? plek(p, id) : null;
        if (pl == null || pl.staat() != OPEN) {
            if (pl != null && pl.staat() == ONBEKEND) {
                String s = QuestMotor.reisSlot(p, id);
                p.sendOverlayMessage(Component.translatable(nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.sleutel(s),
                        nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.args(p, s)).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            return;
        }
        if (!nl.juiced.guhs.feature.vadsrijk.luchtschip.Luchtschepen.luxe(p, id, QuestMotor.VLIEG_TEST != null)) {   // T-LUCHTSCHIP: luxury ticket
            return;
        }
        QuestMotor.vliegNaar(p, "kaart", id);
    }

    /** (tests) choose as if clicked on the open map. */
    public static void kiesVoorTest(ServerPlayer p, String id) {
        kies(p, id);
    }

    @Nullable
    static Long openSinds(UUID id) {
        return OPEN_SINDS.get(id);
    }

    static void vergeet(UUID id) {
        OPEN_SINDS.remove(id);
    }
}
