package nl.juiced.guhs.feature.vadsrijk.client;

import net.neoforged.bus.api.IEventBus;

/** Het Vadsrijk, the client: kern's HUD/keys/scenes/renderers, then every slice's client class. */
public final class VadsrijkClient {
    private VadsrijkClient() {
    }

    public static void init(IEventBus modBus) {
        nl.juiced.guhs.feature.vadsrijk.kern.client.KernClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.klassen.client.KlassenClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.wezens.client.WezensClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.bazen.client.BazenClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.wereld.client.WereldClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.wereld.sfeer.client.SfeerClient.init(modBus);   // fix round 1: atmosphere
        nl.juiced.guhs.feature.vadsrijk.indeling.client.GrauweNevelClient.init(modBus);   // Ronde 19: the Grauwe nevel (mist wall + fog)
        nl.juiced.guhs.feature.vadsrijk.npc.client.NpcClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.vondst.client.VondstClient.init();
        nl.juiced.guhs.feature.vadsrijk.vondst.client.VondstWezensClient.init();
        nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone2.systemen.client.Z2SystemenClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone2.wezens.client.Z2WezensClient.init(modBus);   // zone 2 (z2-wezens)
        nl.juiced.guhs.feature.vadsrijk.momenten.client.MomentenClient.init(modBus);   // MOMENTEN-HOOK (fix round 1: wave + caravan)
        nl.juiced.guhs.feature.vadsrijk.zone2.bazen.client.Z2BazenClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.zone3.bazen.client.Z3BazenClient.init(modBus);
        nl.juiced.guhs.feature.vadsrijk.imker.client.ImkerClient.init(modBus);   // T-IMKER
        UitrustingTips.init();   // fix round 2 (g-ui): jewellery how-to, "Los stuk", set piece lists
        nl.juiced.guhs.feature.vadsrijk.huisdieren.client.HuisdierClient.init(modBus);   // G-PETS
        nl.juiced.guhs.feature.vadsrijk.voltooiing.client.VoltooiingClient.init(modBus);   // I-VOLTOOIING (Verkenningsboek, key B)
        nl.juiced.guhs.feature.vadsrijk.stadsmuziek.client.StadsMuziekSpeler.init();   // I-AUDIO: town music + town ambience
        nl.juiced.guhs.feature.vadsrijk.zone3.systemen.client.Z3SystemenClient.init(modBus);   // zone 3 (z3-systemen)
        nl.juiced.guhs.feature.vadsrijk.items.client.ItemsClient.init(modBus);   // T-ITEMS: drankjesriem, item tooltips
        nl.juiced.guhs.feature.vadsrijk.zone3.wezens.client.Z3WezensClient.init(modBus);   // zone 3 (z3-wezens)
        nl.juiced.guhs.feature.vadsrijk.zone4.wezens.client.Z4WezensClient.init(modBus);   // T-Z4WEZENS
        nl.juiced.guhs.feature.vadsrijk.zone4.bazen.client.Z4BazenClient.init(modBus);   // T-Z4WEZENS
        nl.juiced.guhs.feature.vadsrijk.zone5.wezens.client.Z5WezensClient.init(modBus);   // T-Z5WEZENS: zone-5 combat
        nl.juiced.guhs.feature.vadsrijk.zone5.droom.client.Z5DroomClient.init(modBus);   // T-DROOM: the Grauwe Droom
        nl.juiced.guhs.feature.vadsrijk.zone6.wezens.client.Z6WezensClient.init(modBus);   // U-Z6WEZENS: zone-6 combat + Bultguh anchors
        nl.juiced.guhs.feature.vadsrijk.zone7.wezens.client.Z7WezensClient.init(modBus);   // Z7-wezens: zone-7 renderers, the Dempers' silence, tooltips
        nl.juiced.guhs.feature.vadsrijk.beestjes.client.NlBeestjesClient.init(modBus);   // Z7-beestjes (ronde 19): the no-man's-land animals
        nl.juiced.guhs.feature.vadsrijk.vriendjes.client.VriendjesClient.init(modBus);   // N-EXTRA: the pink dragon + critters
        nl.juiced.guhs.feature.vadsrijk.dialoog.client.DialoogClient.init(modBus);   // T-DIALOOG: the Vadsrijk talking screen
        nl.juiced.guhs.feature.vadsrijk.geluid.client.GeluidClient.init(modBus);   // T-GELUID (after kern: wraps its title receiver)
        nl.juiced.guhs.feature.vadsrijk.vfx.client.VfxClient.init(modBus);   // T-VFX: decals, particles, cast bar, VFX level
        nl.juiced.guhs.feature.vadsrijk.zone4.boot.client.BootClient.init(modBus);   // T-Z4BOOT: the Zeilbootje (renderer, screen, tab, wind HUD)
        nl.juiced.guhs.feature.vadsrijk.tapijt.client.TapijtClient.init(modBus);   // U-TAPIJT: the flying carpet (rider pose, tilt, anchors)
        nl.juiced.guhs.feature.vadsrijk.zone7.rijdieren.client.Z7RijdierenClient.init(modBus);   // Z7-rijdieren: tack anchors, glow, steam puffs
        nl.juiced.guhs.feature.vadsrijk.piep.wezens.client.PpWezensClient.init(modBus);   // piep-wezens: creatures, bubbles, flower trail
        nl.juiced.guhs.feature.vadsrijk.ambacht.client.AmbachtClient.init(modBus);   // T-AMBACHT: the Ambachten (key Y, spots, screens)
        nl.juiced.guhs.feature.vadsrijk.opslag.client.OpslagClient.init(modBus);   // T-OPSLAG: knapzak/tas/bank screens + HUD additions
        nl.juiced.guhs.feature.vadsrijk.hud.client.UHudClient.init(modBus);   // U-HUD: party frames, emote wheel + poses, HUD editor (after T-OPSLAG)
        nl.juiced.guhs.feature.vadsrijk.kleding.client.KledingClient.init(modBus);   // T-KLEDING: Kledingkast (key O), wings, effects
        nl.juiced.guhs.feature.vadsrijk.piepcape.client.PiepcapeClient.init(modBus);   // 1.11: the Piepcape (angry eyebrows, the BOOS click)
        nl.juiced.guhs.feature.vadsrijk.luchtschip.client.LuchtschipClient.init(modBus);   // T-LUCHTSCHIP: airships + silhouettes
        nl.juiced.guhs.feature.vadsrijk.zone6.raid.client.Z6RaidClient.init(modBus);   // U-Z6RAID: raid renderers + raid frames
        nl.juiced.guhs.feature.vadsrijk.zone7.raid.client.Z7RaidClient.init(modBus);   // Z7-raid: De Wijstoren renderers, raid frames, the silence
        nl.juiced.guhs.feature.vadsrijk.karakter.client.KarakterClient.init(modBus);   // T-KARAKTER: character screen + badges
        nl.juiced.guhs.feature.vadsrijk.zichtbaar.client.ZichtbaarClient.init(modBus);   // U-ZICHTBAAR: cape/gloves/jewellery on the player model
        nl.juiced.guhs.feature.vadsrijk.ruiters.client.RuitersClient.init(modBus);   // U-RUITERS: riding guhs renderers
        nl.juiced.guhs.feature.vadsrijk.stadsleven.client.StadslevenClient.init(modBus);   // U-LEVEN-STAD: town life renderers + the Stadsleven setting
        nl.juiced.guhs.feature.vadsrijk.klassen.spec.client.SpecClient.init(modBus);   // U-SPECS: gear compare arrows (after kern: wraps its jewellery receiver)
        nl.juiced.guhs.feature.vadsrijk.toetsen.client.ToetsenClient.init(modBus);   // U-TOETSEN: key overview in the pause menu (+ /toetsen)
        nl.juiced.guhs.feature.vadsrijk.gilden.client.BondClient.init(modBus);   // U-GILDEN: bond tags above the head + the ⚑ inventory button
        nl.juiced.guhs.feature.vadsrijk.grotten.client.GrotSfeerClient.init(modBus);   // U-GROTTEN: cave particles + drips
        nl.juiced.guhs.feature.vadsrijk.grotkerker.client.GrotKerkerClient.init(modBus);   // U-GROTKERKER: the cave boss renderers
        nl.juiced.guhs.feature.vadsrijk.dungeon.client.DungeonScherm.installeer();   // W-GROT: the dungeon door window + ready check
        nl.juiced.guhs.feature.vadsrijk.dungeon.client.DungeonVerlaatKnop.installeer();   // 1.10.3: "Dungeon verlaten" in the inventory
        nl.juiced.guhs.feature.vadsrijk.ritme.client.RitmeClient.init(modBus);   // U-LEVEN-RITME: weather per zone, town lights, fireflies
        nl.juiced.guhs.feature.vadsrijk.questlopen.client.QuestLopenClient.init(modBus);   // U-QUESTLOPEN: the admin main-line screen
        nl.juiced.guhs.feature.vadsrijk.vitrine.client.VitrineClient.init(modBus);   // Y-VITRINE: the vitrine renderer
        nl.juiced.guhs.feature.vadsrijk.zone7.deco.client.VwDecoClient.init(modBus);   // 1.11 Vadswatt deco: moving parts
        nl.juiced.guhs.feature.vadsrijk.zone7.kerker.client.Z7KerkerClient.init(modBus);   // Z7-kerker: boss renderers + the Gedempt muffle
        nl.juiced.guhs.feature.vadsrijk.contra.client.ContraClient.init(modBus);   // VW-CONTRA: the moving machines' renderer
        nl.juiced.guhs.feature.vadsrijk.zone7.stad.client.StadClient.init(modBus);   // Z7-stad: per-player city light, clock, parade, bridge
        nl.juiced.guhs.feature.vadsrijk.piep.sfeer.client.PiepSfeerClient.init(modBus);   // piep-ambacht: the Paradise's rainbow + sparkles
        nl.juiced.guhs.feature.vadsrijk.piep.leven.client.PpLevenClient.init(modBus);   // piep-leven: the mouse and Blub NPCs of Het Piep Paradijs
        nl.juiced.guhs.feature.vadsrijk.party.client.PartyClient.init(modBus);   // W-PARTY: Party tab, invite toast, nep-speler renderer + setting
        nl.juiced.guhs.feature.vadsrijk.zone8.wereld.client.Z8WereldClient.init(modBus);   // z8-wereld
        nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.client.Z8VerhaalClient.init(modBus);   // z8-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone8.wezens.client.Z8WezensClient.init(modBus);   // z8-wezens
        nl.juiced.guhs.feature.vadsrijk.zone8.bazen.client.Z8BazenClient.init(modBus);   // z8-bazen
        nl.juiced.guhs.feature.vadsrijk.zone8.kerker.client.Z8KerkerClient.init(modBus);   // z8-kerker
        nl.juiced.guhs.feature.vadsrijk.zone8.raid.client.Z8RaidClient.init(modBus);   // z8-raid
        nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.client.Z8RijdierenClient.init(modBus);   // z8-rijdieren
        nl.juiced.guhs.feature.vadsrijk.zone8.spelen.client.Z8SpelenClient.init(modBus);   // z8-spelen
        nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client.Z8WapenClient.init(modBus);   // z8-wapen
        nl.juiced.guhs.feature.vadsrijk.zone8.beweging.client.Z8BewegingClient.init(modBus);   // z8-beweging
        nl.juiced.guhs.feature.vadsrijk.zone8.leven.client.Z8LevenClient.init(modBus);   // z8-leven
        nl.juiced.guhs.feature.vadsrijk.zone9.wereld.client.Z9WereldClient.init(modBus);   // z9-wereld
        nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.client.Z9VerhaalClient.init(modBus);   // z9-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone9.figuren.client.Z9FigurenClient.init(modBus);   // z9-figuren
        nl.juiced.guhs.feature.vadsrijk.zone9.wezens.client.Z9WezensClient.init(modBus);   // z9-wezens
        nl.juiced.guhs.feature.vadsrijk.zone9.bazen.client.Z9BazenClient.init(modBus);   // z9-bazen
        nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.client.Z9RijdierenClient.init(modBus);   // z9-rijdieren
        nl.juiced.guhs.feature.vadsrijk.zone9.decor.client.Z9DecorClient.init(modBus);   // z9-decor
        nl.juiced.guhs.feature.vadsrijk.zone9.spelen.client.Z9SpelenClient.init(modBus);   // z9-spelen
        nl.juiced.guhs.feature.vadsrijk.zone9.spullen.client.Z9SpullenClient.init(modBus);   // z9-spullen
        nl.juiced.guhs.feature.vadsrijk.zone9.leven.client.Z9LevenClient.init(modBus);   // z9-leven
        nl.juiced.guhs.feature.vadsrijk.zone10.wereld.client.Z10WereldClient.init(modBus);   // z10-wereld (land)
        nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.client.Z10VerhaalClient.init(modBus);   // z10-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone10.wezens.client.Z10WezensClient.init(modBus);   // z10-wezens
        nl.juiced.guhs.feature.vadsrijk.zone10.bazen.client.Z10BazenClient.init(modBus);   // z10-bazen
        nl.juiced.guhs.feature.vadsrijk.zone10.kerker.client.Z10KerkerClient.init(modBus);   // z10-kerker
        nl.juiced.guhs.feature.vadsrijk.zone10.raid.client.Z10RaidClient.init(modBus);   // z10-raid
        nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.client.Z10RijdierenClient.init(modBus);   // z10-rijden
        nl.juiced.guhs.feature.vadsrijk.zone10.hallen.client.Z10HallenClient.init(modBus);   // z10-hallen
        nl.juiced.guhs.feature.vadsrijk.zone10.spelen.client.Z10SpelenClient.init(modBus);   // z10-spelen
        nl.juiced.guhs.feature.vadsrijk.zone10.leven.client.Z10LevenClient.init(modBus);   // z10-leven
        nl.juiced.guhs.feature.vadsrijk.zone11.wereld.client.Z11WereldClient.init(modBus);   // z11-land
        nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client.Z11KleurClient.init(modBus);   // z11-kleur
        nl.juiced.guhs.feature.vadsrijk.zone11.land1.client.Z11Land1Client.init(modBus);   // z11-land1
        nl.juiced.guhs.feature.vadsrijk.zone11.land2.client.Z11Land2Client.init(modBus);   // z11-land2
        nl.juiced.guhs.feature.vadsrijk.zone11.land3.client.Z11Land3Client.init(modBus);   // z11-land3
        nl.juiced.guhs.feature.vadsrijk.zone11.land4.client.Z11Land4Client.init(modBus);   // z11-land4
        nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.client.Z11VerhaalClient.init(modBus);   // z11-verhaal
        nl.juiced.guhs.feature.vadsrijk.zone11.wezens.client.Z11WezensClient.init(modBus);   // z11-wezens
        nl.juiced.guhs.feature.vadsrijk.zone11.raid.client.Z11RaidClient.init(modBus);   // z11-raid
        nl.juiced.guhs.feature.vadsrijk.zone11.finale.client.Z11FinaleClient.init(modBus);   // z11-finale
        nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren.client.Z11RijdierenClient.init(modBus);   // z11-rijden
        nl.juiced.guhs.feature.vadsrijk.zone11.spelen.client.Z11SpelenClient.init(modBus);   // z11-spelen
        nl.juiced.guhs.feature.vadsrijk.zone11.leven.client.Z11LevenClient.init(modBus);   // z11-leven
        nl.juiced.guhs.feature.vadsrijk.zone11.afwerking.client.Z11AfwerkingClient.init(modBus);   // z11-afwerking
        nl.juiced.guhs.feature.vadsrijk.menu.client.MenuClient.init(modBus);   // U-TABS: the Vadsrijk-menu (key H, all tabs in one frame; keep last)
        nl.juiced.guhs.feature.vadsrijk.vint.client.VIntClient.init(modBus);   // V-INT: key H contexts (menu in the Vadsrijk, einde2 power elsewhere), bond/house/hud/spec tabs
    }
}
