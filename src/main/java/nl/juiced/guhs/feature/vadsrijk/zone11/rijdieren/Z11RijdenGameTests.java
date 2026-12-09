package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11, slice rijden: the three mounts and their B looks (files, bones, texts, seats, the speed rule), the quest action and the games'
 * three stars, riding and the tandem seat; the draisine net (the land's data, tracks per ring, haltes, wissels, the camps' free draisines),
 * the wagon (pumping, braking, the turntable at a wall, a wissel with A/D, getting off at a halte, getting on with your own draisine, log out
 * halfway = on the nearest halte), the belt ride of rq_draisine; the kite jump; Vahoegje 0.37 and the wing rule (per area, the flags from
 * the books, flying into forbidden air = sinking gently); and the walls: the Formulierenvlieger, the Rotsbok and the Glimrups never get over
 * or round a wall (the contract's per-player barriers). Run: {@code -Pgt=Z11Rijden,Z11Contract}.
 */
public class Z11RijdenGameTests {
    private static final String BATCH = "zone11_rijden";
    private static final Input NIETS = new Input(false, false, false, false, false, false, false), W = new Input(true, false, false, false, false, false, false),
            S = new Input(false, true, false, false, false, false, false), SPRING = new Input(false, false, false, false, true, false, false);

    private static boolean bestaat(String pad) {
        return Z11RijdenGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    private static JsonObject json(String pad) {
        try (InputStreamReader r = new InputStreamReader(Z11RijdenGameTests.class.getResourceAsStream("/assets/guhs/" + pad), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception ex) {
            throw new IllegalStateException(pad, ex);
        }
    }

    private static Set<String> botten(String model) {
        Set<String> b = new HashSet<>();
        for (JsonElement e : json("geckolib/models/entity/" + model + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            b.add(e.getAsJsonObject().get("name").getAsString());
        }
        return b;
    }

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        return p;
    }

    private static void schoon(ServerPlayer p) {
        Rijdieren.reset(p);
        Aankleden.reset(p);
        Spelers.data(p).extra.remove(Z11Draisines.DATA);
        Questlog.wisAlles(p);
        Z11Draisines.TEST_OPEN = false;
        Z11Rijdieren.TEST_OVERAL = false;
    }

    private static DraisineWagen wagen(GameTestHelper helper, Draisinenet.Baan b, double s, int richting) {
        DraisineWagen w = Z11RijdierenRegistry.WAGEN.get().create(helper.getLevel(), EntitySpawnReason.COMMAND);
        w.zet(b, s, richting);
        return w;
    }

    // ---- the mounts ------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH)
    public static void registratieEnBestanden(GameTestHelper helper) {
        Z11Rijdieren.registreer();
        List<String> fout = new ArrayList<>();
        Language taal = Language.getInstance();
        eis(fout, "the ids of Z11_IDS", Z11Rijdieren.SOORTEN.stream().map(RijdierSoort::id).toList().equals(Z11Ids.RIJDIEREN));
        eis(fout, "the B ids of Z11_IDS", Z11Rijdieren.SOORTEN.stream().map(Z11Rijdieren.B::get).toList().equals(Z11Ids.RIJDIEREN_B));
        for (RijdierSoort s : Z11Rijdieren.SOORTEN) {
            String id = s.id(), b = Z11Rijdieren.B.get(s);
            eis(fout, "entity type " + id, EcoSpul.soort(EcoSpul.type(s)) == s);
            eis(fout, "saddle item " + id, BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_item_zadel_" + id)).isPresent());
            eis(fout, "icon " + id, bestaat("items/vr_item_zadel_" + id + ".json") && bestaat("models/item/vr_item_zadel_" + id + ".json")
                    && bestaat("textures/item/vadsrijk/economie/vr_item_zadel_" + id + ".png"));
            for (String m : List.of("vr_eco_" + id, "vr_eco_" + id + "_" + b)) {
                eis(fout, "model + texture " + m, bestaat("textures/entity/" + m + ".png") && bestaat("geckolib/models/entity/" + m + ".geo.json"));
            }
            Set<String> a = botten("vr_eco_" + id), bb = botten("vr_eco_" + id + "_" + b);
            eis(fout, id + ": A and B have the same bones " + a + " / " + bb, a.equals(bb));
            JsonObject anims = json("geckolib/animations/entity/vr_eco_" + id + ".animation.json").getAsJsonObject("animations");
            for (String an : List.of("idle", "hop", "ren", "sprong")) {
                eis(fout, id + ": animation " + an, anims.has(an));
                if (anims.has(an)) {
                    for (String bone : anims.getAsJsonObject(an).getAsJsonObject("bones").keySet()) {
                        eis(fout, id + ": " + an + " moves a known bone " + bone, a.contains(bone));
                    }
                }
            }
            for (String k : List.of("entity.guhs.vr_eco_" + id, "vadsrijk.economie.rijdier." + id, "item.guhs.vr_item_zadel_" + id, "vadsrijk.economie.rijdier.eigen." + id,
                    "vadsrijk.economie.stal.nog_niet." + id, "vadsrijk.rijdier.bron.api.zone11_" + id, "vadsrijk.rijdier.vacht." + id + ".naturel",
                    "vadsrijk.rijdier.vacht." + id + "." + b, "vadsrijk.rijdier.bron.api.zone11_" + Z11Rijdieren.SPEL.get(s), Z11Rijdieren.K + "tip." + id)) {
                eis(fout, "text " + k, taal.has(k));
            }
            eis(fout, id + ": own models for A and B", Uiterlijk.zit(s, "") != null && Uiterlijk.heeftEigenModel(s, b));
            eis(fout, id + ": coats naturel + B", Uiterlijk.van(s, As.VACHT, Uiterlijk.NATUREL) != null && Uiterlijk.van(s, As.VACHT, b) != null);
        }
        for (String k : List.of(Z11Draisines.K + "op", Z11Draisines.K + "tip", Z11Draisines.K + "draaischijf", Z11Draisines.K + "dicht", Z11Draisines.K + "rit",
                Z11Draisines.K + "wissel.links", Z11Draisines.K + "uit.niet", Vleugels.K + "niet", Vleugels.K + "zone", Vleugels.K + "daalt", Vleugels.K + "aan.vasteland",
                Z11Rijdieren.K + "vliegersprong", Z11Rijdieren.K + "leen.proefvlieger", "entity.guhs.vr_zone11_draisinewagen")) {
            eis(fout, "text " + k, taal.has(k));
        }
        // what each can do (SPELEN11 4, BESLOTEN S4)
        eis(fout, "Ploegos TANDEM + STEVIG", RijdierSoort.PLOEGOS.zitplaatsen() == 2 && RijdierSoort.PLOEGOS.stevig());
        eis(fout, "Pompdraisine WEGRIJDER + TANDEM + BUIS, slow on the ground", RijdierSoort.POMPDRAISINE.heeft(RijdierSoort.Eigenschap.WEGRIJDER)
                && RijdierSoort.POMPDRAISINE.zitplaatsen() == 2 && RijdierSoort.POMPDRAISINE.heeft(RijdierSoort.Eigenschap.BUIS)
                && RijdierSoort.POMPDRAISINE.wegFactor(true) == RijdierSoort.DRAISINE_GROND && RijdierSoort.POMPDRAISINE.wegFactor(false) == RijdierSoort.DRAISINE_GROND);
        eis(fout, "Formulierenvlieger ZWEEFT, flatter than the sheep", RijdierSoort.FORMULIERENVLIEGER.zweeft()
                && RijdierSoort.FORMULIERENVLIEGER.zweefVal() < RijdierSoort.WOLKENSCHAAPJE.zweefVal());
        af(helper, fout);
    }

    /** Vahoegje 0.37 = the Guhwolf on every level; no zone-11 mount is faster on the ground; the draisine net is the fastest way of all. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void snelheid(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "Vahoegje 0.37", RijdierSoort.VAHOEGJE.snelheid == 0.37 && RijdierSoort.VAHOEGJE.vliegt());
        for (int lv = 1; lv <= RijdierSoort.MAX_LEVEL; lv++) {
            double v = RijdierSoort.VAHOEGJE.snelheid(lv);
            eis(fout, "lv " + lv + ": Vahoegje = Guhwolf", Math.abs(v - RijdierSoort.GUHWOLF.snelheid(lv)) < 1e-12);
            for (RijdierSoort s : RijdierSoort.values()) {
                if (s.water() || s.glijdt()) {
                    continue;   // (the boat, the carpet: their own physics)
                }
                for (boolean weg : new boolean[] {false, true}) {
                    if (s != RijdierSoort.VADSFIETS) {   // (the Vadsfiets on a road: a road niche, SPELEN11 4.1)
                        eis(fout, s.id() + " lv " + lv + " weg " + weg + ": never past the Vahoegje", s.snelheidOp(lv, weg) <= v + 1e-9);
                    }
                }
            }
        }
        // on the net: blocks a tick at level 1 vs the fastest ridden ground speed (speed 0.1 = walking ~0.216 blocks a tick)
        double grond = (RijdierSoort.VAHOEGJE.snelheid(1) + RijdierSoort.VAHOEGJE.continentBonus()) * 2.16;
        eis(fout, "the net is the fastest: " + DraisineWagen.TOP + " > " + grond, DraisineWagen.TOP > grond);
        af(helper, fout);
    }

    /** The quest action: A, B, the lent mounts; three stars in a game give B; unknown = nothing. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void actie(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            schoon(p);
            var actie = QuestMotor.ACTIES.get(Z11Ids.ACTIE_RIJDIER);
            eis(fout, "the action is registered", actie != null && QuestMotor.ACTIES.get(Z11Ids.ACTIE_DRAISINE) != null);
            for (RijdierSoort s : Z11Rijdieren.SOORTEN) {
                eis(fout, s.id() + ": not yet", !Rijdieren.heeft(p, s) && !Z11Rijdieren.heeftB(p, s));
                actie.accept(p, s.id());
                eis(fout, s.id() + ": given", Rijdieren.heeft(p, s));
                NpcApi.meld(p, Z11Ids.MELD_SPEL, Z11Rijdieren.SPEL.get(s) + ":ster");
                eis(fout, s.id() + ": one star is not B", !Z11Rijdieren.heeftB(p, s));
                NpcApi.meld(p, Z11Ids.MELD_SPEL, Z11Rijdieren.SPEL.get(s) + ":ster3");
                eis(fout, s.id() + ": three stars = B", Z11Rijdieren.heeftB(p, s) && Z11Rijdieren.heeftB(p, s.id()));
            }
            Aankleden.reset(p);
            for (RijdierSoort s : Z11Rijdieren.SOORTEN) {
                actie.accept(p, Z11Rijdieren.B.get(s));
                eis(fout, s.id() + ": B by the action", Z11Rijdieren.heeftB(p, s));
            }
            actie.accept(p, "onzin");
            Z11Rijdieren.TEST_OVERAL = true;
            actie.accept(p, Z11Rijdieren.PROEFVLIEGER);
            eis(fout, "the lent kite", p.getVehicle() instanceof RijdierEntity r && r.soort() == RijdierSoort.FORMULIERENVLIEGER && r.geleend() && r.rijLevel() == 1);
            if (p.getVehicle() instanceof RijdierEntity r) {
                p.stopRiding();
                r.discard();
            }
        } finally {
            schoon(p);
        }
        af(helper, fout);
    }

    /** Summon, ride, the seat, the tandem seat, get off: every mount, A and B. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void rijden(GameTestHelper helper) {
        ServerPlayer p = speler(helper), maat = speler(helper);
        List<RijdierEntity> weg = new ArrayList<>();
        List<String> fout = new ArrayList<>();
        try {
            schoon(p);
            for (RijdierSoort s : Z11Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                Z11Rijdieren.geefB(p, s);
                for (String vacht : List.of(Uiterlijk.NATUREL, Z11Rijdieren.B.get(s))) {
                    eis(fout, "wear " + vacht, Aankleden.kies(p, s, As.VACHT, vacht));
                    RijdierEntity r = Rijdieren.roep(p, s);
                    if (r == null) {
                        fout.add("no " + s.id());
                        continue;
                    }
                    eis(fout, "riding the " + s.id() + " " + vacht, p.getVehicle() == r && r.eigenRuiter() == p);
                    r.setYRot(0);   // south (+z)
                    r.positionRider(p);
                    double[] zit = Uiterlijk.zit(s, r.uiterlijk());
                    double hoog = p.getY() - r.getY(), voor = p.getZ() - r.getZ();
                    eis(fout, s.id() + " " + vacht + ": seat " + hoog + " / " + voor, zit != null && Math.abs(hoog - (zit[0] - 0.6)) < 0.05 && Math.abs(voor - zit[1]) < 0.02);
                    if (s.zitplaatsen() > 1) {
                        maat.startRiding(r, true, true);
                        r.positionRider(maat);
                        double[] z2 = RijdierEntity.ZIT2.get(s);
                        eis(fout, s.id() + ": the second seat behind", z2 != null && maat.getVehicle() == r && Math.abs((maat.getZ() - r.getZ()) - z2[1]) < 0.02
                                && maat.getZ() < p.getZ());
                        maat.stopRiding();
                    }
                    p.stopRiding();
                    weg.add(r);
                }
            }
        } finally {
            schoon(p);
        }
        helper.runAfterDelay(3, () -> {
            for (RijdierEntity r : weg) {
                eis(fout, "got off: it hopped home: " + r.soort().id(), r.isRemoved());
            }
            af(helper, fout);
        });
    }

    /** The kite jump off De Omroeptoren: start on the top, 40 blocks of glide without landing; landing first = no jump. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vliegersprong(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        BlockPos top = Z11WereldPlekken.plek("zone11_omroeptop");
        eis(fout, "the top of De Omroeptoren is a place", top != null);
        if (top != null) {
            Z11Rijdieren.Sprong s = new Z11Rijdieren.Sprong();
            double x = top.getX() + 0.5, y = top.getY(), z = top.getZ() + 0.5;
            eis(fout, "on the top: not yet", !Z11Rijdieren.stap(s, top, x, y, z, true));
            boolean klaar = false;
            int keer = 0;
            for (int i = 1; i <= 30; i++) {
                if (Z11Rijdieren.stap(s, top, x + 15 + i * 2, y - i, z, false)) {
                    klaar = true;
                    keer++;
                }
            }
            eis(fout, "the glide counts once", klaar && keer == 1);
            Z11Rijdieren.Sprong t = new Z11Rijdieren.Sprong();
            Z11Rijdieren.stap(t, top, x, y, z, true);
            Z11Rijdieren.stap(t, top, x + 20, y - 30, z, true);   // (landed)
            eis(fout, "landed before 40: nothing", !Z11Rijdieren.stap(t, top, x + 60, y - 30, z, false));
            eis(fout, "never from the ground", !Z11Rijdieren.stap(new Z11Rijdieren.Sprong(), top, x + 200, 90, z, false));
        }
        af(helper, fout);
    }

    // ---- the draisine net ------------------------------------------------------------------------------------------------------------

    /** The land's pipes: a track per ring (cut at the walls), haltes on them, the wissels, a free draisine for every camp. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void net(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "tracks", Draisinenet.BANEN.size() >= 12);
        Set<String> buizen = new HashSet<>();
        for (Draisinenet.Baan b : Draisinenet.BANEN) {
            buizen.add(b.buis);
            eis(fout, b.id + ": a real track", b.lengte() > 12 && b.punten.length >= 3);
            eis(fout, b.id + ": in its ring", b.ring >= 1 && b.ring <= 4 && Draisinenet.ringVan(b.op(b.lengte() / 2).x, b.op(b.lengte() / 2).z) == b.ring);
            // never through a wall: every point of a track stays in its ring's band (the wall line wobbles, so the band is widened by the
            // wobble and the thickness of the walls on both sides; the real line is the land's, the radii here may still be the contract's)
            Z11WereldPlekken.Muur binnen = b.ring <= 4 ? Z11WereldPlekken.muur(b.ring) : null, buiten = b.ring >= 2 ? Z11WereldPlekken.muur(b.ring - 1) : null;
            double rmin = binnen == null ? 0 : binnen.straal() - binnen.wiebel() - binnen.dik(), rmax = buiten == null ? 1e9 : buiten.straal() + buiten.wiebel() + buiten.dik();
            for (double s = 0; s <= b.lengte(); s += 4) {
                Vec3 p = b.op(s);
                double r = Math.hypot(p.x - Z11Ids.MIDDEN_X, p.z - Z11Ids.MIDDEN_Z);
                if (r < rmin || r > rmax) {
                    fout.add(b.id + ": leaves ring " + b.ring + " at " + (int) p.x + "," + (int) p.z + " (r " + (int) r + ")");
                    break;
                }
            }
        }
        eis(fout, "six pipes " + buizen, buizen.size() == 6);
        eis(fout, "a track of the belt (ring II) on every pipe", Draisinenet.inRing(2).size() >= 6);
        eis(fout, "haltes", Draisinenet.HALTES.size() >= 10 && Draisinenet.HALTES.stream().filter(h -> h.soort().equals("helling")).count() >= 5);
        for (Draisinenet.Halte h : Draisinenet.HALTES) {
            Vec3 p = h.plek();
            eis(fout, h.id() + ": on its track", h.baan().afstand(p.x, p.y, p.z) < 0.01 && h.s() >= 0 && h.s() <= h.baan().lengte());
        }
        eis(fout, "a wissel where the pipe from over the river ends on the second pipe at Pompstation Zuid",
                Draisinenet.WISSELS.stream().anyMatch(w -> w.a().buis.equals("pers_2") && w.b().buis.equals("rivier_zw") || w.a().buis.equals("rivier_zw") && w.b().buis.equals("pers_2")));
        for (String kamp : Z11Ids.KAMPEN) {
            Draisinenet.Halte h = Z11Draisines.kampHalte(kamp);
            eis(fout, kamp + ": a free draisine", h != null);
        }
        Draisinenet.Halte lb = Z11Draisines.kampHalte("zone11_lekke_buis");
        eis(fout, "Kamp Lekke Buis: its own ramp", lb != null && lb.id().startsWith("helling_lekke_buis"));
        eis(fout, "the real data (land + land1..4), not the snapshot: " + Draisinenet.BRON, Draisinenet.BRON.equals("land"));
        Draisinenet.Halte kk = Z11Draisines.kampHalte("zone11_kleurkelder"), lt = Z11Draisines.kampHalte("zone11_laatste_tree");
        eis(fout, "De Kleurkelder: land3's own ramp in ring III (" + (kk == null ? "-" : kk.id()) + ")", kk != null && kk.id().startsWith("helling_kleurkelder") && kk.baan().ring == 3);
        BlockPos ltA = Z11WereldPlekken.plek("zone11_draisine_laatste_tree");
        eis(fout, "Kamp Laatste Tree: land4's stop in ring IV (" + (lt == null ? "-" : lt.id()) + ")", lt != null && lt.baan().ring == 4 && ltA != null
                && Math.hypot(lt.plek().x - ltA.getX() - 0.5, lt.plek().z - ltA.getZ() - 0.5) < 3);
        for (Draisinenet.Baan b : Draisinenet.BANEN) {
            for (Vec3 p : b.punten) {
                if (p.y >= Z11WereldPlekken.KAMMEN_VANAF_Y && Z11WereldPlekken.inKammen(p.x, p.z)) {
                    fout.add(b.id + ": over De Grauwe Kammen at " + (int) p.x + "," + (int) p.z);
                    break;
                }
            }
        }
        af(helper, fout);
    }

    /** The wagon: W pumps (and it rolls on), S brakes, the top speed; a track end = the turntable, then back; jump at a halte = off. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void wagen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Draisinenet.Baan b = Draisinenet.inRing(2).get(0);
        DraisineWagen w = wagen(helper, b, b.lengte() / 2, 1);
        double s0 = w.s();
        for (int i = 0; i < 10; i++) {
            w.rij(null, W);
        }
        eis(fout, "W: it goes", w.s() > s0 && w.snelheid() > 0);
        for (int i = 0; i < 60; i++) {
            w.rij(null, W);
        }
        eis(fout, "the top speed " + w.snelheid(), Math.abs(w.snelheid() - DraisineWagen.TOP) < 1e-6);
        double s1 = w.s();
        w.rij(null, NIETS);
        eis(fout, "nothing: it rolls on", w.s() > s1 && Math.abs(w.snelheid() - DraisineWagen.TOP) < 1e-6);
        for (int i = 0; i < 30; i++) {
            w.rij(null, S);
        }
        eis(fout, "S: it stops", w.snelheid() == 0);
        // drive to the end: the turntable
        w.zet(b, b.lengte() - 3, 1);
        boolean gedraaid = false;
        for (int i = 0; i < 80; i++) {
            w.rij(null, W);
            gedraaid |= w.draait();
        }
        eis(fout, "the end of the track: turned on the turntable", gedraaid && w.richting() == -1 && w.s() <= b.lengte() && w.s() < b.lengte() - 1);
        // the other way round the same
        w.zet(b, 2, -1);
        for (int i = 0; i < 60; i++) {
            w.rij(null, W);
        }
        eis(fout, "the start of the track: turned too", w.richting() == 1 && w.s() >= 0);
        // a jump at a halte: off (the wagon is done)
        Draisinenet.Halte h = Draisinenet.HALTES.get(0);
        DraisineWagen w2 = wagen(helper, h.baan(), h.s(), 1);
        eis(fout, "jump at a halte: off", !w2.rij(null, SPRING) && w2.isRemoved());
        Draisinenet.Baan zonder = null;
        double vrij = 0;
        for (Draisinenet.Baan x : Draisinenet.BANEN) {
            for (double s = 10; s < x.lengte() - 10; s += 5) {
                Draisinenet.Halte n = Draisinenet.halteOp(x, s);
                if (n == null || Math.abs(n.s() - s) > 10) {
                    zonder = x;
                    vrij = s;
                    break;
                }
            }
            if (zonder != null) {
                break;
            }
        }
        if (zonder != null) {
            DraisineWagen w3 = wagen(helper, zonder, vrij, 1);
            eis(fout, "jump between haltes: stays on", w3.rij(null, SPRING) && !w3.isRemoved());
        }
        af(helper, fout);
    }

    /** A wissel: A takes the left branch, D the right one; they go opposite ways; without a choice it stays on its track mid-way. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void wissel(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "wissels", !Draisinenet.WISSELS.isEmpty());
        for (Draisinenet.Wissel w : Draisinenet.WISSELS) {
            for (Draisinenet.Wissel v : Draisinenet.wisselsOp(w.a())) {
                if (v.b() != w.b()) {
                    continue;
                }
                Vec3 heading = w.a().richting(v.sa());
                Vec3 links0 = new Vec3(heading.z, 0, -heading.x);
                boolean midden = v.sb() > 2 && v.sb() < v.b().lengte() - 2 && Math.abs(v.b().richting(v.sb()).dot(links0)) > 0.3;
                int links = DraisineWagen.kies(heading, v, -1), rechts = DraisineWagen.kies(heading, v, 1);
                if (midden) {
                    eis(fout, w.a().id + " -> " + w.b().id + ": A and D go opposite ways (" + links + ", " + rechts + ")", links != 0 && rechts != 0 && links == -rechts);
                }
            }
        }
        // driving through one: with A it changes track
        Draisinenet.Wissel v = null;
        for (Draisinenet.Wissel x : Draisinenet.WISSELS) {
            for (Draisinenet.Wissel y : List.of(x, new Draisinenet.Wissel(x.b(), x.sb(), x.a(), x.sa()))) {
                Vec3 hd = y.a().richting(y.sa());
                if (v == null && y.sb() > 4 && y.sb() < y.b().lengte() - 4 && y.sa() > 15 && y.sa() < y.a().lengte() - 15
                        && Math.abs(y.b().richting(y.sb()).dot(new Vec3(hd.z, 0, -hd.x))) > 0.4) {
                    v = y;
                }
            }
        }
        eis(fout, "a wissel in the middle of two tracks", v != null);
        if (v != null) {
            for (Input keuze : List.of(new Input(true, false, true, false, false, false, false), new Input(true, false, false, true, false, false, false))) {
                DraisineWagen d = wagen(helper, v.a(), v.sa() - 12, 1);
                boolean om = false;
                for (int i = 0; i < 40 && !om; i++) {
                    d.rij(null, keuze);
                    om = d.baan() == v.b();
                }
                eis(fout, "through the wissel with " + (keuze.left() ? "A" : "D"), om);
            }
            DraisineWagen d = wagen(helper, v.a(), v.sa() - 12, 1);
            for (int i = 0; i < 40; i++) {
                d.rij(null, W);
            }
            eis(fout, "without A/D: straight on", d.baan() == v.a());
        }
        af(helper, fout);
    }

    /** rq_draisine: the whole belt (ring II) driven = meld zone11:draisine_rit (once; again on getting on later). */
    @GuhTest(template = "empty", batch = BATCH)
    public static void gordelrit(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>(), meld = new ArrayList<>();
        NpcApi.MeldHaak haak = (q, soort, waarde) -> {
            if (q == p && Z11Ids.MELD.equals(soort)) {
                meld.add(waarde);
            }
        };
        NpcApi.MELD.add(haak);
        try {
            schoon(p);
            List<Draisinenet.Baan> gordel = Draisinenet.inRing(2);
            for (int k = 0; k < gordel.size(); k++) {
                Draisinenet.Baan b = gordel.get(k);
                DraisineWagen w = wagen(helper, b, 0, 1);
                for (double s = 0; s <= b.lengte(); s += 6) {
                    w.zet(b, s, 1);
                    Z11Draisines.gereden(p, w);
                }
                eis(fout, b.id + ": driven", Z11Draisines.dekking(b, Spelers.data(p).extra(Z11Draisines.DATA).getLongOr("dek_" + b.id, 0L)) >= Z11Draisines.DEKKING);
                if (k < gordel.size() - 1) {
                    eis(fout, "not before the last track", meld.isEmpty() && !Z11Draisines.klaar(p));
                }
            }
            eis(fout, "the whole belt: meld draisine_rit once " + meld, Z11Draisines.klaar(p) && meld.equals(List.of("draisine_rit")));
        } finally {
            NpcApi.MELD.remove(haak);
            schoon(p);
        }
        af(helper, fout);
    }

    /**
     * Getting on and off: not before hq08; your own Pompdraisine at a halte goes on the rails by itself; a free draisine at a camp (the
     * action); log out halfway = on the nearest halte of that track, the wagon and the draisine gone.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void opEnAf(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        List<net.minecraft.world.entity.Entity> opruimen = new ArrayList<>();
        try {
            schoon(p);
            Draisinenet.Halte h = Z11Draisines.kampHalte("zone11_lekke_buis");
            Vec3 o = h.plek();
            RijdierEntity r = EcoSpul.type(RijdierSoort.POMPDRAISINE).create(helper.getLevel(), EntitySpawnReason.COMMAND);
            r.zetLeen(p.getUUID());
            r.snapTo(o.x + 1, o.y, o.z, 0, 0);
            opruimen.add(r);
            p.startRiding(r, true, true);
            Z11Draisines.tik(p);
            eis(fout, "before hq08: not on the net", !r.isPassenger() && !Z11Draisines.open(p));
            klaar(p, Z11Draisines.OPEN_NA);
            eis(fout, "after hq08 open", Z11Draisines.open(p));
            Z11Draisines.tik(p);
            DraisineWagen w = r.getVehicle() instanceof DraisineWagen x ? x : null;
            eis(fout, "your draisine at a halte: on the rails", w != null && w.baan() == h.baan() && Math.abs(w.s() - h.s()) < 0.01 && p.getRootVehicle() == w);
            if (w != null) {
                opruimen.add(w);
                w.zet(h.baan(), Math.min(h.baan().lengte(), h.s() + 25), 1);
                Z11Draisines.uitgelogd(p);
                Draisinenet.Halte n = Draisinenet.halteOp(h.baan(), h.s() + 25);
                eis(fout, "log out halfway: on the nearest halte " + p.position(), p.getVehicle() == null && n != null && p.position().distanceTo(n.plek()) < 0.5
                        && w.isRemoved() && r.isRemoved());
            }
            // the free draisine of the camp (the action, as Monteur Spaak's role would call it)
            p.teleportTo(helper.absolutePos(BlockPos.ZERO).getX(), helper.absolutePos(BlockPos.ZERO).getY() + 2, helper.absolutePos(BlockPos.ZERO).getZ());
            QuestMotor.ACTIES.get(Z11Ids.ACTIE_DRAISINE).accept(p, "lekke_buis");
            eis(fout, "the camp's free draisine: lent, on the net at its halte", p.getVehicle() instanceof RijdierEntity v && v.geleend()
                    && v.soort() == RijdierSoort.POMPDRAISINE && v.getVehicle() instanceof DraisineWagen dw && dw.baan() == h.baan()
                    && Math.abs(dw.top() - DraisineWagen.TOP) < 1e-9);
            if (p.getRootVehicle() instanceof DraisineWagen dw) {
                opruimen.add(dw);
                opruimen.add(p.getVehicle());
            }
            // a parked one: a right click on it (an ownerless Pompdraisine with the tag)
            p.stopRiding();
            RijdierEntity geparkeerd = EcoSpul.type(RijdierSoort.POMPDRAISINE).create(helper.getLevel(), EntitySpawnReason.COMMAND);
            geparkeerd.snapTo(o.x, o.y, o.z, 0, 0);
            geparkeerd.addTag(Z11Draisines.TAG);
            opruimen.add(geparkeerd);
            eis(fout, "an untagged mount is not a free draisine", !Z11Draisines.klik(p, r));
            eis(fout, "the parked one: a click = on the net", Z11Draisines.klik(p, geparkeerd) && p.getRootVehicle() instanceof DraisineWagen);
            if (p.getRootVehicle() instanceof DraisineWagen dw) {
                opruimen.add(dw);
                opruimen.add(p.getVehicle());
            }
            // Knipsel's kite on De Omroeptoren: a click = the lent kite
            p.stopRiding();
            Z11Rijdieren.TEST_OVERAL = true;
            RijdierEntity vlieger = EcoSpul.type(RijdierSoort.FORMULIERENVLIEGER).create(helper.getLevel(), EntitySpawnReason.COMMAND);
            vlieger.addTag(Z11Draisines.TAG_VLIEGER);
            opruimen.add(vlieger);
            eis(fout, "Knipsel's kite: a click = lent", Z11Draisines.klik(p, vlieger) && p.getVehicle() instanceof RijdierEntity kv
                    && kv.soort() == RijdierSoort.FORMULIERENVLIEGER && kv.geleend());
            opruimen.add(p.getVehicle());
        } finally {
            p.stopRiding();
            for (var e : opruimen) {
                if (e != null) {
                    e.ejectPassengers();
                    e.discard();
                }
            }
            schoon(p);
        }
        af(helper, fout);
    }

    private static void klaar(ServerPlayer p, String quest) {
        net.minecraft.nbt.CompoundTag k = new net.minecraft.nbt.CompoundTag();
        k.putInt("s", Questlog.KLAAR);
        net.minecraft.nbt.CompoundTag q = Questlog.data(p).getCompoundOrEmpty("q").copy();
        q.put(quest, k);
        Questlog.data(p).put("q", q);
    }

    // ---- Vahoegje: the wing rule ----------------------------------------------------------------------------------------------------

    /** Islands and mainland apart; the flags follow the books (100 % exactly as the book shows); the Piep Paradijs does not count. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vleugelregel(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        double[] eiland = {0, 100, 0}, vasteland = {5000, 100, -300};
        try {
            eis(fout, "the spots: island / mainland", VadsrijkZones.zoneVan(eiland[0], eiland[2]) == VadsrijkZones.Zone.Z1
                    && VadsrijkZones.zoneVan(vasteland[0], vasteland[2]) == VadsrijkZones.Zone.Z8);
            eis(fout, "the flags per spot", Vahoegje.vleugelVlag(eiland[0], eiland[1], eiland[2]).equals(Z11Ids.VLAG_VLEUGELS_EILANDEN)
                    && Vahoegje.vleugelVlag(vasteland[0], vasteland[1], vasteland[2]).equals(Z11Ids.VLAG_VLEUGELS_VASTELAND));
            eis(fout, "nothing full: nowhere", !Vahoegje.magVliegen(p, eiland[0], eiland[1], eiland[2]) && !Vahoegje.magVliegen(p, vasteland[0], vasteland[1], vasteland[2]));
            Z11Stand.zet(p, Z11Ids.VLAG_VLEUGELS_EILANDEN, true);
            eis(fout, "the islands only", Vahoegje.magVliegen(p, eiland[0], eiland[1], eiland[2]) && !Vahoegje.magVliegen(p, vasteland[0], vasteland[1], vasteland[2]));
            Z11Stand.zet(p, Z11Ids.VLAG_VLEUGELS_EILANDEN, false);
            Z11Stand.zet(p, Z11Ids.VLAG_VLEUGELS_VASTELAND, true);
            eis(fout, "the mainland only", !Vahoegje.magVliegen(p, eiland[0], eiland[1], eiland[2]) && Vahoegje.magVliegen(p, vasteland[0], vasteland[1], vasteland[2]));
            // the books decide: a fresh player has no full book, so bereken puts the hand-set flag back off
            eis(fout, "not all books full", !Vleugels.eilanden(p) && !Vleugels.vasteland(p));
            eis(fout, "bereken: the flag follows the books", Vleugels.bereken(p) && !Z11Stand.vlag(p, Z11Ids.VLAG_VLEUGELS_VASTELAND)
                    && !Z11Stand.vlag(p, Z11Ids.VLAG_VLEUGELS_EILANDEN) && !Vleugels.bereken(p));
            eis(fout, "the Piep Paradijs is no wing zone, 6..11 are", !nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling.vleugelZone(0)
                    && nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling.vleugelZone(6) && nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling.vleugelZone(11));
            eis(fout, "the zones not full are named", Vleugels.nietVol(p, false).size() == 5);
            for (int n = 1; n <= 5; n++) {
                Voltooiing.ZoneBoek z = Vleugels.boek(n);
                eis(fout, "zone " + n + " has a book", z != null);
            }
            eis(fout, "the line", Vleugels.zegNiet(p, true) && !Vleugels.zegNiet(p, false));
        } finally {
            Z11Stand.zet(p, Z11Ids.VLAG_VLEUGELS_EILANDEN, false);
            Z11Stand.zet(p, Z11Ids.VLAG_VLEUGELS_VASTELAND, false);
            Vleugels.vergeet(p.getUUID());
            Questlog.wisAlles(p);
        }
        af(helper, fout);
    }

    /** Vahoegje where it may fly: no gravity in the air; where it may not: it sinks gently (never faster than 0.1 a tick) and lands. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void uitvliegenIsLanden(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                sl.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        RijdierEntity r = EcoSpul.type(RijdierSoort.VAHOEGJE).create(sl, EntitySpawnReason.COMMAND);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 12, 2)));
        r.snapTo(c.x, c.y, c.z, 0, 0);
        sl.addFreshEntity(r);
        r.zetLeen(p.getUUID());   // (an owner, so the rider steers; lent: no xp, and it hops away after the test)
        p.startRiding(r, true, true);
        String vlag = Vahoegje.vleugelVlag(c.x, c.y, c.z);
        Z11Stand.zet(p, vlag, true);
        r.vergeetVleugels();
        r.travel(Vec3.ZERO);
        eis(fout, "may fly here: it hovers", r.magNuVliegen() && r.isNoGravity() && !r.daalt());
        Z11Stand.zet(p, vlag, false);
        r.vergeetVleugels();
        double minDy = 0;
        for (int i = 0; i < 8; i++) {
            double y0 = r.getY();
            r.travel(Vec3.ZERO);
            minDy = Math.min(minDy, r.getY() - y0);
        }
        eis(fout, "may not: it sinks gently " + minDy, !r.magNuVliegen() && !r.isNoGravity() && r.daalt() && minDy >= -0.1 - 1e-6 && r.getY() < c.y);
        helper.runAfterDelay(60, () -> {
            eis(fout, "and lands", r.isRemoved() || r.onGround() || r.getY() < c.y - 3);
            p.stopRiding();
            r.discard();
            Z11Stand.zet(p, vlag, false);
            Questlog.wisAlles(p);
            af(helper, fout);
        });
    }

    // ---- the walls: no mount gets over or round them ---------------------------------------------------------------------------------

    /**
     * The Formulierenvlieger gliding over a wall, the Rotsbok and the Glimrups climbing it: over walls 1-3 the ceiling is shut (also with every
     * gate open, until the wings), the land behind each wall is shut without its gate; a rider there is put back and off his mount.
     */
    @GuhTest(template = "empty", batch = BATCH)
    public static void muren(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        List<RijdierEntity> weg = new ArrayList<>();
        ZonePoortConfig.TEST = 11;
        ZonePoortConfig.TEST_BOEK = 0;
        ZonePoort.TEST_STRENG = true;
        Voltooiing.ververs();
        try {
            for (int n = 1; n <= 3; n++) {
                Z11WereldPlekken.Muur m = Z11WereldPlekken.muur(n);
                if (m == null) {
                    fout.add("wall " + n);
                    continue;
                }
                int over = 0, achter = 0;
                for (int hoek = 0; hoek < 360; hoek += 5) {
                    double ux = Math.cos(Math.toRadians(hoek)), uz = Math.sin(Math.toRadians(hoek));
                    double wx = Z11Ids.MIDDEN_X + ux * m.straal(), wz = Z11Ids.MIDDEN_Z + uz * m.straal();
                    double bi = m.straal() - m.dik() / 2.0 - m.wiebel() - 6;
                    double bx = Z11Ids.MIDDEN_X + ux * bi, bz = Z11Ids.MIDDEN_Z + uz * bi;
                    if (VadsrijkZones.zoneVan(wx, wz) != VadsrijkZones.Zone.Z11 || VadsrijkZones.zoneVan(bx, bz) != VadsrijkZones.Zone.Z11) {
                        continue;
                    }
                    for (double y : new double[] {m.top() + 2, m.top() + 40, 300}) {
                        Z11Deuren.Deur d = Z11Deuren.dichtVoor(p, wx, y, wz);
                        over++;
                        eis(fout, "over wall " + n + " at " + hoek + " y " + (int) y + ": shut", d != null);
                    }
                    for (double y : new double[] {m.bodem() + 1, m.top() + 10}) {
                        achter++;
                        eis(fout, "behind wall " + n + " at " + hoek + " y " + (int) y + ": shut", Z11Deuren.dichtVoor(p, bx, y, bz) != null);
                    }
                }
                eis(fout, "wall " + n + ": checked " + over + " / " + achter, over > 20 && achter > 10);
            }
            // a rider over the wall or behind it: put back and off his mount (the kite, the goat, the caterpillar)
            BlockPos g1 = Z11WereldPlekken.plek("zone11_poort1");
            Z11WereldPlekken.Muur m1 = Z11WereldPlekken.muur(1);
            Vec3 buiten = Vec3.atBottomCenterOf(Z11WereldPlekken.plek("zone11_poort1_buiten"));
            BlockPos lb = Z11WereldPlekken.plek("zone11_lekke_buis");
            for (RijdierSoort s : List.of(RijdierSoort.FORMULIERENVLIEGER, RijdierSoort.ROTSBOK, RijdierSoort.GLIMRUPS)) {
                for (Vec3 waar : List.of(new Vec3(g1.getX() + 0.5, m1.top() + 8, g1.getZ() + 0.5), new Vec3(lb.getX() + 0.5, lb.getY() + 1, lb.getZ() + 0.5))) {
                    RijdierEntity r = EcoSpul.type(s).create(sl, EntitySpawnReason.COMMAND);
                    r.zetLeen(p.getUUID());
                    weg.add(r);
                    r.snapTo(waar.x, waar.y, waar.z, 0, 0);
                    p.snapTo(waar.x, waar.y, waar.z);
                    p.startRiding(r, true, true);
                    Barrieres.zetLaatstVrij(p, buiten);
                    boolean terug = Barrieres.controleer(sl, p, 4);
                    eis(fout, s.id() + " at " + (int) waar.x + "," + (int) waar.y + "," + (int) waar.z + ": put back and off", terug && p.getVehicle() == null
                            && p.position().distanceTo(buiten) < 0.5);
                    p.stopRiding();
                }
            }
            // with the wings the ceiling goes, the land behind the wall does not
            Questlog.zetVlag(p, Z11Ids.VLAG_VLEUGELS_VASTELAND, true);
            eis(fout, "the wings: the ceiling over wall 1 open", Z11Deuren.dichtVoor(p, g1.getX() + 0.5, m1.top() + 6, g1.getZ() + 0.5) == null);
            eis(fout, "the wings: behind the wall still shut without the gate", Z11Deuren.dichtVoor(p, lb.getX() + 0.5, lb.getY() + 1, lb.getZ() + 0.5) != null);
        } finally {
            for (RijdierEntity r : weg) {
                r.ejectPassengers();
                r.discard();
            }
            ZonePoortConfig.TEST = null;
            ZonePoortConfig.TEST_BOEK = null;
            ZonePoort.TEST_STRENG = false;
            Voltooiing.ververs();
            Barrieres.zetLaatstVrij(p, null);
            Questlog.wisAlles(p);
        }
        af(helper, fout);
    }
}
