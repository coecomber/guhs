package nl.juiced.guhs.feature.vadsrijk.bazenboek;

import static nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek.K;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek.Toegang;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;

/**
 * 1.10.3 "Bazen" tab: the bosses' own access rules ({@link Bazenboek#REGELS}), each read from the gate the game itself uses. A rule
 * answers null when it has no objection: the arena respawn / dungeon cooldown / "Toegankelijk" follows.
 */
final class Regels {
    private Regels() {
    }

    static void register() {
        // the Zwamtempel's door: Zwamtempel.waaromDicht (level 18 always, from 16 with the temple quest)
        Bazenboek.REGELS.put("opperzwam", p -> {
            if (nl.juiced.guhs.feature.vadsrijk.bazen.opperzwam.Zwamtempel.waaromDicht(p) == null) {
                return null;
            }
            return Toegang.nee(Component.translatable(K + "toegang.tempel", nl.juiced.guhs.feature.vadsrijk.bazen.opperzwam.Zwamtempel.TEMPEL_ALTIJD_LEVEL,
                    Spelers.level(p), nl.juiced.guhs.feature.vadsrijk.bazen.BazenPlekken.TEMPEL_MIN_LEVEL));
        });
        // the Spiegelburcht's front door (WereldDeuren.SLEUTELS, 1.10.3): Spiegelzucht's quest from Prisma opens it
        Bazenboek.REGELS.put("spiegelzucht", p -> nl.juiced.guhs.feature.vadsrijk.wereld.WereldDeuren.ontgrendeld("spiegelburcht", p) ? null
                : Toegang.nee(Component.translatable(K + "toegang.spiegelburcht", questNaam("z2_hq11_spiegelzucht"))));
        // the Mika-boormeester sleeps until the 5 clues of the Splinterpieken woke him (Boormeester.ontgrendel); then a right-click
        Bazenboek.REGELS.put("boormeester", Regels::boormeester);
        // story fights that only exist during their quest
        Bazenboek.REGELS.put("mika_spion", p -> Bazenboek.alleenTijdensQuest(p, "geheim_spion"));
        Bazenboek.REGELS.put("grauwe_droom", p -> Bazenboek.alleenTijdensQuest(p, nl.juiced.guhs.feature.vadsrijk.zone5.verhaal.Z5Haken.HQ08));
        // the raid: four floors of De Sterrendovende Toren, only in a raid group
        for (String r : new String[] {"z6raid_zandwachter", "z6raid_spiegelvizier", "z6raid_sterrenbeelden", "z6raid_ringeling"}) {
            Bazenboek.REGELS.put(r, p -> Toegang.ja(Component.translatable(K + "toegang.raid")));
        }
        // Z7-RAID: De Wijstoren (three floors), only in a raid group; sealed until the quest opened it
        for (String r : new String[] {"z7raid_posterwand", "z7raid_omroep", "z7raid_wijsneus"}) {
            Bazenboek.REGELS.put(r, p -> nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7Raid.open(p) ? Toegang.ja(Component.translatable(K + "toegang.raid"))
                    : Toegang.nee(Component.translatable("vadsrijk.z7raid.toegang.verzegeld")));
        }
        // z8: De Rijdende Burcht (its phases' bosses), only in a raid group, after the Round Table (z8_hq05): no level asked
        for (String r : new String[] {"z8raid_stempel", "z8raid_streng", "z8raid_brie"}) {
            Bazenboek.REGELS.put(r, Regels::z8raid);
            // (their names and the raid's own name give the reveal away: no row before main step 4)
            Bazenboek.PAS_NA.put(r, p -> Questlog.vlag(p, nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids.VLAG_ONTHULD));
        }
        // z10-wezens: Het Bergeshart (a victim fight of hq06, started by the story); the Kristalreus' name is no secret, the heart's neither
        Bazenboek.REGELS.put("zone10_bergeshart", Regels::zone10Hart);
        // zone10-raid: De Grote Pers (Knarsbeen, Kwark, Drukduim), only in a raid group, after "Onder de duim" (zone10_hq07_pers): no level asked
        for (String r : new String[] {"zone10raid_knarsbeen", "zone10raid_kwark", "zone10raid_drukduim"}) {
            Bazenboek.REGELS.put(r, Regels::zone10raid);
            Bazenboek.PAS_NA.put(r, nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10Raid::open);
        }
        // z11-raid: Het Hof van Nooitgenoeg (Camembert, Mascarpone, Pecorino), only in a raid group, after "De laatste duim" (zone11_hq16_duimpoort):
        // no level asked; NOT a Vahoegje raid
        for (String r : new String[] {"zone11raid_camembert", "zone11raid_mascarpone", "zone11raid_pecorino"}) {
            Bazenboek.REGELS.put(r, Regels::zone11raid);
            Bazenboek.PAS_NA.put(r, nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11Raid::open);
        }
    }

    /** z10-wezens: Het Bergeshart only exists during hq06 (the story starts it); beaten once = always shown as done. */
    static Toegang zone10Hart(ServerPlayer p) {
        return Bazenboek.alleenTijdensQuest(p, nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids.HOOFD.get(5));
    }

    static Toegang zone10raid(ServerPlayer p) {
        return nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10Raid.open(p) ? Toegang.ja(Component.translatable(K + "toegang.raid"))
                : Toegang.nee(Component.translatable(nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10Raid.dichtTekst(p)));
    }

    static Toegang zone11raid(ServerPlayer p) {
        return nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11Raid.open(p) ? Toegang.ja(Component.translatable(K + "toegang.raid"))
                : Toegang.nee(Component.translatable(nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11Raid.dichtTekst(p)));
    }

    static Toegang z8raid(ServerPlayer p) {
        return nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8Raid.open(p) ? Toegang.ja(Component.translatable(K + "toegang.raid"))
                : Toegang.nee(Component.translatable(nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8Raid.dichtTekst(p)));
    }

    static Toegang boormeester(ServerPlayer p) {
        if (nl.juiced.guhs.feature.vadsrijk.zone2.bazen.boor.Boormeester.MAG_STARTEN.test(p)) {
            return Toegang.ja(Component.translatable(K + "toegang.boormeester.wakker"));
        }
        int heb = Questlog.map(p, nl.juiced.guhs.feature.vadsrijk.zone2.npc.Z2Haken.AANWIJZINGEN).size();
        int nodig = nl.juiced.guhs.feature.vadsrijk.zone2.npc.Z2NpcPlekken.AANWIJZING.size();
        return Toegang.nee(Component.translatable(K + "toegang.boormeester.slaapt", nodig, Math.min(heb, nodig), nodig));
    }

    static Component questNaam(String quest) {
        Quest q = Quests.van(quest);
        return q == null ? Component.literal(quest) : Component.translatable(q.titelKey());
    }
}
