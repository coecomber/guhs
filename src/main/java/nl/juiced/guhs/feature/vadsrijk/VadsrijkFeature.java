package nl.juiced.guhs.feature.vadsrijk;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Guhs 1.10.0 "Het Vadsrijk": the RPG dimension guhs:vadsrijk. The shared API and the slices: see CONTRACT_VADSRIJK.md.
 * Kern first (its registries and hooks), then every slice's registry class. Resources: tools/features/vadsrijk_*.py.
 */
public final class VadsrijkFeature {
    private VadsrijkFeature() {
    }

    public static void register(IEventBus modBus) {
        nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.dubbel.DubbelRegistry.register(modBus);   // U-DUBBEL: one of every unique boss/NPC (no doubles, no ghosts)
        nl.juiced.guhs.feature.vadsrijk.klassen.KlassenRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.wezens.WezensRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.wereld.WereldRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.wereld.sfeer.SfeerRegistry.register(modBus);   // fix round 1: atmosphere
        nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone2.npc.Z2NpcRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone3.npc.Z3NpcRegistry.register(modBus);   // Z3-NPC (zone 3 De Schemerwortel)
        nl.juiced.guhs.feature.vadsrijk.zone5.verhaal.Z5VerhaalRegistry.register(modBus);   // T-Z5VERHAAL (zone 5 Hoogvads: the story)
        nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalRegistry.register(modBus);   // U-Z6VERHAAL (zone 6 Het Zijdeland: the story)
        nl.juiced.guhs.feature.vadsrijk.zone7.verhaal.Z7VerhaalRegistry.register(modBus);   // Z7-verhaal (zone 7 Vadswatt: the story)
        nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8VerhaalRegistry.register(modBus);   // z8-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9VerhaalRegistry.register(modBus);   // z9-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10VerhaalRegistry.register(modBus);   // z10-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11VerhaalRegistry.register(modBus);   // z11-verhaal
        nl.juiced.guhs.feature.vadsrijk.niemandsland.NlRegistry.register(modBus);   // Z7-leven (round 3: life in no-man's-land 6-7)
        nl.juiced.guhs.feature.vadsrijk.piep.wereld.PpBlokken.register(modBus);   // piep-wereld: the Paradise's zone-only deco blocks
        nl.juiced.guhs.feature.vadsrijk.piep.leven.PpRegistry.register(modBus);   // piep-leven: Het Piep Paradijs (residents, little quests, book page)
        nl.juiced.guhs.feature.vadsrijk.zone4.verhaal.Z4VerhaalRegistry.register(modBus);   // T-Z4VERHAAL (zone 4 De Lampionkust, story)
        nl.juiced.guhs.feature.vadsrijk.economie.EconomieRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Z2SystemenRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone2.wezens.Z2WezensRegistry.register(modBus);   // zone 2 (z2-wezens)
        nl.juiced.guhs.feature.vadsrijk.momenten.MomentenRegistry.register(modBus);   // MOMENTEN-HOOK (fix round 1: wave + caravan)
        nl.juiced.guhs.feature.vadsrijk.zone2.bazen.Z2BazenRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3BazenRegistry.register(modBus);
        nl.juiced.guhs.feature.vadsrijk.imker.ImkerRegistry.register(modBus);   // T-IMKER: the secret zone-3 boss De Mika-imker
        nl.juiced.guhs.feature.vadsrijk.biomen.BiomenRegistry.register(modBus);   // fix round 2: one biome per area
        nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierenRegistry.register(modBus);   // G-PETS
        nl.juiced.guhs.feature.vadsrijk.rijdier.RijdierExtraRegistry.register(modBus);   // T-RIJDIER: mount looks + new mounts + pet abilities
        nl.juiced.guhs.feature.vadsrijk.voltooiing.VoltooiingRegistry.register(modBus);   // I-VOLTOOIING (Verkenningsboek)
        nl.juiced.guhs.feature.vadsrijk.stadsmuziek.StadsMuziek.register(modBus);   // I-AUDIO: town music + town ambience
        nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3SystemenRegistry.register(modBus);   // zone 3 (z3-systemen)
        nl.juiced.guhs.feature.vadsrijk.zone3.wezens.Z3WezensRegistry.register(modBus);   // zone 3 (z3-wezens)
        nl.juiced.guhs.feature.vadsrijk.zone4.wezens.Z4WezensRegistry.register(modBus);   // T-Z4WEZENS: zone 4 creatures + loot
        nl.juiced.guhs.feature.vadsrijk.zone4.bazen.Z4BazenRegistry.register(modBus);   // T-Z4WEZENS: Zeeslurf + Wrak
        nl.juiced.guhs.feature.vadsrijk.zone5.wezens.Z5WezensRegistry.register(modBus);   // T-Z5WEZENS: zone-5 combat
        nl.juiced.guhs.feature.vadsrijk.zone5.droom.Z5DroomRegistry.register(modBus);   // T-DROOM: the Grauwe Droom (finale phase DROOM)
        nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6WezensRegistry.register(modBus);   // U-Z6WEZENS: zone-6 creatures, bosses, dungeon, loot, Bultguh
        nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry.register(modBus);   // Z7-wezens: zone-7 creatures, field bosses, loot, pets (before ItemsRegistry)
        nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8WezensRegistry.register(modBus);   // z8-wezens
        nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenRegistry.register(modBus);   // z8-bazen
        nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9FigurenRegistry.register(modBus);   // z9-figuren
        nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Z9WezensRegistry.register(modBus);   // z9-wezens
        nl.juiced.guhs.feature.vadsrijk.zone9.bazen.Z9BazenRegistry.register(modBus);   // z9-bazen
        nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10WezensRegistry.register(modBus);   // z10-wezens
        nl.juiced.guhs.feature.vadsrijk.zone10.bazen.Z10BazenRegistry.register(modBus);   // z10-bazen
        nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11WezensRegistry.register(modBus);   // z11-wezens (+ field bosses, Mika's, magere beestjes, pets, sets)
        nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry.register(modBus);   // Z7-beestjes (ronde 19): little animals in the no-man's-land
        nl.juiced.guhs.feature.vadsrijk.vriendjes.DraakVriendjes.register(modBus);   // N-EXTRA: critters around the pink dragon
        nl.juiced.guhs.feature.vadsrijk.indeling.IndelingRegistry.register(modBus);   // T-WERELD: world layout W-3 (barriers, dev tp)
        nl.juiced.guhs.feature.vadsrijk.dialoog.RijkDialoog.register(modBus);   // T-DIALOOG: the Vadsrijk talking screen
        nl.juiced.guhs.feature.vadsrijk.geluid.GeluidRegistry.register(modBus);   // T-GELUID: area music, boss themes, stingers, ambience
        nl.juiced.guhs.feature.vadsrijk.tmodels.TModels.register(modBus);   // T-MODELS: kern slimes as GeckoLib models + /guhs vadsrijk models
        nl.juiced.guhs.feature.vadsrijk.vfx.VfxRegistry.register(modBus);   // T-VFX: VFX kit v1 + boss bouwdoos
        nl.juiced.guhs.feature.vadsrijk.zone4.boot.BootRegistry.register(modBus);   // T-Z4BOOT: the zone-4 Zeilbootje
        nl.juiced.guhs.feature.vadsrijk.tapijt.TapijtRegistry.register(modBus);   // U-TAPIJT: the flying carpet (zone 6)
        nl.juiced.guhs.feature.vadsrijk.zone7.rijdieren.Z7Rijdieren.register(modBus);   // Z7-rijdieren: Vadsfiets, Stoomstapper, Stoompony, Tandwielspin
        nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry.register(modBus);   // z8-rijdieren
        nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.Z9RijdierenRegistry.register(modBus);   // z9-rijdieren
        nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Z10RijdierenRegistry.register(modBus);   // z10-rijden
        nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.Z11RijdierenRegistry.register(modBus);   // z11-rijden
        nl.juiced.guhs.feature.vadsrijk.piep.wezens.PpWezens.register(modBus);   // piep-wezens: Het Piep Paradijs: creatures, residents, Knuffelalbum, pets, the Pluiseenhoorn
        nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobotRegistry.register(modBus);   // U-QUESTROBOT: /guhs vadsrijk questrobot
        nl.juiced.guhs.feature.vadsrijk.questlopen.QuestLopenRegistry.register(modBus);   // U-QUESTLOPEN: /guhs vadsrijk questlopen (admin main-line walker)
        nl.juiced.guhs.feature.vadsrijk.web.WebRegistry.register(modBus);   // S-SITE: guhs.nl/vadsrijk live export (off by default) + wiki dump
        nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtRegistry.register(modBus);   // T-AMBACHT: the Ambachten (professions)
        nl.juiced.guhs.feature.vadsrijk.items.ItemsRegistry.register(modBus);   // T-ITEMS: itemisatie 2.0 (keep last: its loot sees every table)
        nl.juiced.guhs.feature.vadsrijk.puzzels.PuzzelRegistry.register(modBus);   // T-PUZZELS: puzzle toolbox + puzzles/secrets zone 1-3
        nl.juiced.guhs.feature.vadsrijk.opslag.OpslagRegistry.register(modBus);   // T-OPSLAG: knapzak, materiaaltas, bank, HUD additions
        nl.juiced.guhs.feature.vadsrijk.hud.UHudRegistry.register(modBus);   // U-HUD: party frames, emotes, HUD editor
        nl.juiced.guhs.feature.vadsrijk.kleding.KledingRegistry.register(modBus);   // T-KLEDING: Kledingkast, wings, effects
        nl.juiced.guhs.feature.vadsrijk.piepcape.Piepcape.register(modBus);   // 1.11: the Piepcape (Graaf Piepvel's joke cape: guhs get BOOS)
        nl.juiced.guhs.feature.vadsrijk.luchtschip.LuchtschipRegistry.register(modBus);   // T-LUCHTSCHIP: scheduled airships + view
        nl.juiced.guhs.feature.vadsrijk.karakter.KarakterRegistry.register(modBus);   // T-KARAKTER: character slots + game modes
        nl.juiced.guhs.feature.vadsrijk.udeco.UDeco.register(modBus);   // U-DECO: arrival clearance, Honingtak bees, stair floor boards
        nl.juiced.guhs.feature.vadsrijk.contra.Contrapties.register(modBus);   // VW-CONTRA: the moving vadskracht machines of Vadswatt (zone 7)   // U-DECO: arrival clearance, Honingtak bees, stair floor boards
        nl.juiced.guhs.feature.vadsrijk.zone7.stad.Z7Stad.register(modBus);   // Z7-stad: the city comes alive per player (light, puzzles, tram, bridge, clock)
        nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8BewegingRegistry.register(modBus);   // z8-beweging
        nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry.register(modBus);   // z8-spelen
        nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8WapenRegistry.register(modBus);   // z8-wapen
        nl.juiced.guhs.feature.vadsrijk.zone8.leven.Z8LevenRegistry.register(modBus);   // z8-leven
        nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorRegistry.register(modBus);   // z9-decor
        nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelenRegistry.register(modBus);   // z9-spelen
        nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9SpullenRegistry.register(modBus);   // z9-spullen
        nl.juiced.guhs.feature.vadsrijk.zone9.leven.Z9LevenRegistry.register(modBus);   // z9-leven
        nl.juiced.guhs.feature.vadsrijk.zone10.hallen.Z10HallenRegistry.register(modBus);   // z10-hallen (hal1..hal7)
        nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelenRegistry.register(modBus);   // z10-spelen
        nl.juiced.guhs.feature.vadsrijk.zone10.leven.Z10LevenRegistry.register(modBus);   // z10-leven
        nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11KleurRegistry.register(modBus);   // z11-kleur (tint, per-viewer decor, npc sets, the wave, sky)
        nl.juiced.guhs.feature.vadsrijk.zone11.land1.Z11Land1Registry.register(modBus);   // z11-land1
        nl.juiced.guhs.feature.vadsrijk.zone11.land2.Z11Land2Registry.register(modBus);   // z11-land2
        nl.juiced.guhs.feature.vadsrijk.zone11.land3.Z11Land3Registry.register(modBus);   // z11-land3
        nl.juiced.guhs.feature.vadsrijk.zone11.land4.Z11Land4Registry.register(modBus);   // z11-land4
        nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelenRegistry.register(modBus);   // z11-spelen
        nl.juiced.guhs.feature.vadsrijk.zone11.leven.Z11LevenRegistry.register(modBus);   // z11-leven
        nl.juiced.guhs.feature.vadsrijk.zone11.afwerking.Z11AfwerkingRegistry.register(modBus);   // z11-afwerking
        nl.juiced.guhs.feature.vadsrijk.zichtbaar.ZichtbaarRegistry.register(modBus);   // U-ZICHTBAAR: worn gear visible on the player (sync)
        nl.juiced.guhs.feature.vadsrijk.grootte.GrootteRegistry.register(modBus);   // U-GROOTTE: /guhs vadsrijk grootte status (map pack)
        nl.juiced.guhs.feature.vadsrijk.ruiters.RuiterRegistry.register(modBus);   // U-RUITERS: ambient guhs riding Pluimguhs
        nl.juiced.guhs.feature.vadsrijk.stadsleven.StadslevenRegistry.register(modBus);   // U-LEVEN-STAD: town life (critters, pets, street life, playgrounds, terraces)
        nl.juiced.guhs.feature.vadsrijk.menu.MenuServer.register(modBus);   // U-TABS: the Vadsrijk-menu (/guhs vadsrijk menu [tab])
        nl.juiced.guhs.feature.vadsrijk.gilden.BondRegistry.register(modBus);   // U-GILDEN: Knuffelbonden (guilds), Bondenvallei, castles
        nl.juiced.guhs.feature.vadsrijk.huizen.HuizenRegistry.register(modBus);   // U-HUIZEN: Het Knuffelkwartier (player housing)
        nl.juiced.guhs.feature.vadsrijk.grotten.Grotten.register(modBus);   // U-GROTTEN: one atmosphere cave per zone (areas, elite, schat, book)
        nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeons.register(modBus);   // W-GROT: dungeons (door block, queue, ready check, commands)
        nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotKerker.register(modBus);   // U-GROTKERKER: every cave a repeatable mini-dungeon (run, boss, end chest)
        nl.juiced.guhs.feature.vadsrijk.vint.VInt.register(modBus);   // V-INT: round-U glue (spec in the Karakter tab + party frames)
        nl.juiced.guhs.feature.vadsrijk.ritme.RitmeRegistry.register(modBus);   // U-LEVEN-RITME: day/night in towns, weather, emote reactions, Pluizenblaadje
        nl.juiced.guhs.feature.vadsrijk.tijd.TijdRegistry.register(modBus);   // 1.10.1 p1101-tijd: own day/night clock (cycle length + day share)
        nl.juiced.guhs.feature.vadsrijk.zone6.raid.Z6RaidRegistry.register(modBus);   // U-Z6RAID: the raid De Sterrendovende Toren
        nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidRegistry.register(modBus);   // Z7-raid: De Wijstoren, raid van de stilte
        nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerRegistry.register(modBus);   // Z7-kerker: Het Hart van de Centrale + De Kopermijn
        nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidRegistry.register(modBus);   // z8-raid
        nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry.register(modBus);   // z8-kerker
        nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidRegistry.register(modBus);   // z10-raid
        nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerRegistry.register(modBus);   // z10-kerker
        nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidRegistry.register(modBus);   // z11-raid
        nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleRegistry.register(modBus);   // z11-finale
        nl.juiced.guhs.feature.vadsrijk.party.PartyRegistry.register(modBus);   // W-PARTY: Party tab (saved parties, group queue) + nep-spelers
        nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortRegistry.register(modBus);   // X-ZONE1: zone gate (open zones, safety net, soft cap)
        nl.juiced.guhs.feature.vadsrijk.vitrine.Vitrine.register(modBus);   // Y-VITRINE: the Vadsrijk-vitrine trophy block (survival base)
        nl.juiced.guhs.feature.vadsrijk.scheiding.Scheiding.register(modBus);   // Y-SCHEIDING: survival <-> Vadsrijk truly separate (body swap, border, menus)
        nl.juiced.guhs.feature.vadsrijk.ftb.VrFtbRegistry.register(modBus);   // Y-FTB: compact FTB chapter (tasks, claim rule, deco rewards)
        nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepSfeer.register(modBus);   // piep-ambacht: the Paradise's sounds, rainbow, cheese mill
        nl.juiced.guhs.feature.vadsrijk.klassen.spec.SpecRegistry.register(modBus);   // U-SPECS: specs + new advancements (keep LAST: re-lays the trees)
        nl.juiced.guhs.feature.vadsrijk.npc.ViaRoutes.register();   // 1.10.10: tracker "via" routes (lifts), last: after the zones' airship hops
    }

    public static void payloads(PayloadRegistrar registrar) {
        nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.klassen.KlassenRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.wezens.WezensRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.wereld.WereldRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.wereld.sfeer.SfeerRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.economie.EconomieRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Z2SystemenRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.momenten.MomentenRegistry.payloads(registrar);   // MOMENTEN-HOOK
        nl.juiced.guhs.feature.vadsrijk.zone2.bazen.Z2BazenRegistry.payloads(registrar);
        nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierenRegistry.payloads(registrar);   // G-PETS
        nl.juiced.guhs.feature.vadsrijk.voltooiing.VoltooiingRegistry.payloads(registrar);   // I-VOLTOOIING
        nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3SystemenRegistry.payloads(registrar);   // zone 3 (z3-systemen)
        nl.juiced.guhs.feature.vadsrijk.geluid.GeluidRegistry.payloads(registrar);   // T-GELUID
        nl.juiced.guhs.feature.vadsrijk.vfx.VfxRegistry.payloads(registrar);   // T-VFX
        nl.juiced.guhs.feature.vadsrijk.zone4.boot.BootRegistry.payloads(registrar);   // T-Z4BOOT
        nl.juiced.guhs.feature.vadsrijk.tapijt.TapijtRegistry.payloads(registrar);   // U-TAPIJT
        nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtRegistry.payloads(registrar);   // T-AMBACHT
        nl.juiced.guhs.feature.vadsrijk.items.ItemsRegistry.payloads(registrar);   // T-ITEMS
        nl.juiced.guhs.feature.vadsrijk.opslag.OpslagRegistry.payloads(registrar);   // T-OPSLAG
        nl.juiced.guhs.feature.vadsrijk.hud.UHudRegistry.payloads(registrar);   // U-HUD
        nl.juiced.guhs.feature.vadsrijk.kleding.KledingRegistry.payloads(registrar);   // T-KLEDING
        nl.juiced.guhs.feature.vadsrijk.piepcape.Piepcape.payloads(registrar);   // 1.11: the Piepcape (who is angry, the BOOS click)
        nl.juiced.guhs.feature.vadsrijk.luchtschip.LuchtschipRegistry.payloads(registrar);   // T-LUCHTSCHIP
        nl.juiced.guhs.feature.vadsrijk.karakter.KarakterRegistry.payloads(registrar);   // T-KARAKTER
        nl.juiced.guhs.feature.vadsrijk.zichtbaar.ZichtbaarRegistry.payloads(registrar);   // U-ZICHTBAAR
        nl.juiced.guhs.feature.vadsrijk.menu.MenuServer.payloads(registrar);   // U-TABS: the Vadsrijk-menu (Karakter tab, Reiskaart to look at)
        nl.juiced.guhs.feature.vadsrijk.gilden.BondRegistry.payloads(registrar);   // U-GILDEN
        nl.juiced.guhs.feature.vadsrijk.questlopen.QuestLopenRegistry.payloads(registrar);   // U-QUESTLOPEN
        nl.juiced.guhs.feature.vadsrijk.zone6.raid.Z6RaidRegistry.payloads(registrar);   // U-Z6RAID
        nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonNet.payloads(registrar);   // W-GROT: the dungeon door window + ready check
        nl.juiced.guhs.feature.vadsrijk.ritme.RitmeRegistry.payloads(registrar);   // U-LEVEN-RITME
        nl.juiced.guhs.feature.vadsrijk.stadsleven.StadslevenRegistry.payloads(registrar);   // U-LEVEN-STAD: the Stadsleven setting
        nl.juiced.guhs.feature.vadsrijk.party.PartyRegistry.payloads(registrar);   // W-PARTY
        nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8VerhaalRegistry.payloads(registrar);   // z8-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8WezensRegistry.payloads(registrar);   // z8-wezens
        nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenRegistry.payloads(registrar);   // z8-bazen
        nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry.payloads(registrar);   // z8-kerker
        nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidRegistry.payloads(registrar);   // z8-raid
        nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry.payloads(registrar);   // z8-rijdieren
        nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry.payloads(registrar);   // z8-spelen
        nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8WapenRegistry.payloads(registrar);   // z8-wapen
        nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8BewegingRegistry.payloads(registrar);   // z8-beweging
        nl.juiced.guhs.feature.vadsrijk.zone8.leven.Z8LevenRegistry.payloads(registrar);   // z8-leven
        nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand.payloads(registrar);   // z9 (contract)
        nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9VerhaalRegistry.payloads(registrar);   // z9-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9FigurenRegistry.payloads(registrar);   // z9-figuren
        nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Z9WezensRegistry.payloads(registrar);   // z9-wezens
        nl.juiced.guhs.feature.vadsrijk.zone9.bazen.Z9BazenRegistry.payloads(registrar);   // z9-bazen
        nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.Z9RijdierenRegistry.payloads(registrar);   // z9-rijdieren
        nl.juiced.guhs.feature.vadsrijk.zone9.decor.Z9DecorRegistry.payloads(registrar);   // z9-decor
        nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelenRegistry.payloads(registrar);   // z9-spelen
        nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9SpullenRegistry.payloads(registrar);   // z9-spullen
        nl.juiced.guhs.feature.vadsrijk.zone9.leven.Z9LevenRegistry.payloads(registrar);   // z9-leven
        nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand.payloads(registrar);   // z10 (contract)
        nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10VerhaalRegistry.payloads(registrar);   // z10-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10WezensRegistry.payloads(registrar);   // z10-wezens
        nl.juiced.guhs.feature.vadsrijk.zone10.bazen.Z10BazenRegistry.payloads(registrar);   // z10-bazen
        nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerRegistry.payloads(registrar);   // z10-kerker
        nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidRegistry.payloads(registrar);   // z10-raid
        nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Z10RijdierenRegistry.payloads(registrar);   // z10-rijden
        nl.juiced.guhs.feature.vadsrijk.zone10.hallen.Z10HallenRegistry.payloads(registrar);   // z10-hallen
        nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelenRegistry.payloads(registrar);   // z10-spelen
        nl.juiced.guhs.feature.vadsrijk.zone10.leven.Z10LevenRegistry.payloads(registrar);   // z10-leven
        nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.payloads(registrar);   // z11 (contract)
        nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11VerhaalRegistry.payloads(registrar);   // z11-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11WezensRegistry.payloads(registrar);   // z11-wezens
        nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidRegistry.payloads(registrar);   // z11-raid
        nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinaleRegistry.payloads(registrar);   // z11-finale
        nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.Z11RijdierenRegistry.payloads(registrar);   // z11-rijden
        nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11KleurRegistry.payloads(registrar);   // z11-kleur
        nl.juiced.guhs.feature.vadsrijk.zone11.land1.Z11Land1Registry.payloads(registrar);   // z11-land1
        nl.juiced.guhs.feature.vadsrijk.zone11.land2.Z11Land2Registry.payloads(registrar);   // z11-land2
        nl.juiced.guhs.feature.vadsrijk.zone11.land3.Z11Land3Registry.payloads(registrar);   // z11-land3
        nl.juiced.guhs.feature.vadsrijk.zone11.land4.Z11Land4Registry.payloads(registrar);   // z11-land4
        nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelenRegistry.payloads(registrar);   // z11-spelen
        nl.juiced.guhs.feature.vadsrijk.zone11.leven.Z11LevenRegistry.payloads(registrar);   // z11-leven
        nl.juiced.guhs.feature.vadsrijk.zone11.afwerking.Z11AfwerkingRegistry.payloads(registrar);   // z11-afwerking
    }
}
