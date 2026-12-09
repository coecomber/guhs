package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren;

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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.SpelerData;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10, slice rijden: the three mounts and their B looks (files, bones, glow, texts, seats, balance), the quest action (A, B, the lent
 * lorries), B through the games and the lookouts, summoning / riding / getting off for every mount and look, the abilities on real blocks
 * (the Mijnlorre follows a rail through a curve, the Rotsbok steps up 3, the Glimrups climbs a wall but not at De Grote Pers), the lorrie
 * line, and saving (owned mounts and looks survive, a mount in the world never does). Run: {@code -Pgt=Z10Rijdieren}.
 */
public class Z10RijdierenGameTests {
    private static final String BATCH = "z10_rijdieren";
    private static final RijdierSoort LORRE = RijdierSoort.MIJNLORRE, BOK = RijdierSoort.ROTSBOK, RUPS = RijdierSoort.GLIMRUPS;

    private static boolean bestaat(String pad) {
        return Z10RijdierenGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    private static JsonObject json(String pad) {
        try (InputStreamReader r = new InputStreamReader(Z10RijdierenGameTests.class.getResourceAsStream("/assets/guhs/" + pad), StandardCharsets.UTF_8)) {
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

    private static RijdierEntity zet(GameTestHelper helper, RijdierSoort s, BlockPos rel, float yaw) {
        ServerLevel sl = helper.getLevel();
        RijdierEntity r = EcoSpul.type(s).create(sl, EntitySpawnReason.COMMAND);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(rel));
        r.snapTo(c.x, c.y, c.z, yaw, 0);
        sl.addFreshEntity(r);   // (no owner: it just stands there, also outside the Vadsrijk)
        return r;
    }

    private static void vloer(GameTestHelper helper, int n) {
        ServerLevel sl = helper.getLevel();
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                sl.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 2);
                for (int y = 1; y < 6; y++) {
                    sl.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void schoon(ServerPlayer p) {
        Rijdieren.reset(p);
        Aankleden.reset(p);
        Z10Ids.UITKIJK.forEach(u -> Spelers.data(p).gezien.remove("vr_w_uitkijk_" + u));
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void registratieEnBestanden(GameTestHelper helper) {
        Z10Rijdieren.registreer();
        Language taal = Language.getInstance();
        helper.assertTrue(Z10Rijdieren.SOORTEN.stream().map(RijdierSoort::id).toList().equals(Z10Ids.RIJDIEREN), "the ids of Z10_IDS");
        helper.assertTrue(Z10Rijdieren.SOORTEN.stream().map(Z10Rijdieren.B::get).toList().equals(Z10Ids.RIJDIEREN_B), "the B ids of Z10_IDS");
        for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
            String id = s.id(), b = Z10Rijdieren.B.get(s);
            helper.assertTrue(EcoSpul.soort(EcoSpul.type(s)) == s, "entity type " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_item_zadel_" + id)).isPresent(), "saddle item " + id);
            helper.assertTrue(bestaat("items/vr_item_zadel_" + id + ".json") && bestaat("models/item/vr_item_zadel_" + id + ".json"), "icon " + id);
            for (String m : List.of("vr_eco_" + id, "vr_eco_" + id + "_" + b)) {
                helper.assertTrue(bestaat("textures/entity/" + m + ".png") && bestaat("geckolib/models/entity/" + m + ".geo.json"), "model + texture " + m);
            }
            Set<String> a = botten("vr_eco_" + id), bb = botten("vr_eco_" + id + "_" + b);
            helper.assertTrue(a.equals(bb), id + ": A and B have the same bones (one animation file): " + a + " / " + bb);
            JsonObject anims = json("geckolib/animations/entity/vr_eco_" + id + ".animation.json").getAsJsonObject("animations");
            for (String an : List.of("idle", "hop", "ren", "sprong")) {
                helper.assertTrue(anims.has(an), id + ": animation " + an);
            }
            for (String an : anims.keySet()) {
                helper.assertTrue(a.containsAll(anims.getAsJsonObject(an).getAsJsonObject("bones").keySet()), id + ": the bones of " + an);
            }
            helper.assertTrue(a.containsAll(switch (s) {
                case MIJNLORRE -> List.of("wiel_vl", "wiel_vr", "wiel_al", "wiel_ar", "hendel", "trappers", "schoorsteen");
                case ROTSBOK -> List.of("leg_fl", "leg_fr", "leg_bl", "leg_br", "hoofd", "tail");
                default -> List.of("seg0", "seg1", "seg2", "seg3", "seg4", "seg5", "hoofd");
            }), id + ": what moves");
            helper.assertTrue(Uiterlijk.van(s, As.PATROON).isEmpty() && Uiterlijk.van(s, As.TUIG).isEmpty(), id + ": no patterns or tack");
            helper.assertTrue(Uiterlijk.van(s, As.VACHT, Uiterlijk.NATUREL) != null && Uiterlijk.van(s, As.VACHT, b) != null && Uiterlijk.heeftEigenModel(s, b),
                    id + ": naturel + B with its own model");
            helper.assertTrue(Aankleden.SOORT_BRON.containsKey(s) && s.prijs == 0 && "quest".equals(s.bron), "a quest source, not for sale: " + id);
            double[] zitA = Uiterlijk.zit(s, "||"), zitB = Uiterlijk.zit(s, Uiterlijk.maak(b, "", ""));
            helper.assertTrue(zitA != null && zitA[0] == s.zit && zitA[1] < 0 && zitB != null && zitB[0] > 0.5, "own seats: " + id);
            List<String> sleutels = new ArrayList<>(List.of("entity.guhs.vr_eco_" + id, "item.guhs.vr_item_zadel_" + id, "vadsrijk.economie.rijdier." + id,
                    "vadsrijk.economie.rijdier.eigen." + id, "vadsrijk.economie.stal.nog_niet." + id, "vadsrijk.zone10rijdieren.tip." + id,
                    Aankleden.SOORT_BRON.get(s).tekstKey(), "vadsrijk.rijdier.vacht." + id + ".naturel", "vadsrijk.rijdier.vacht." + id + "." + b,
                    Uiterlijk.van(s, As.VACHT, b).bron().tekstKey()));
            for (String k : sleutels) {
                helper.assertTrue(taal.has(k), "text " + k);
                helper.assertTrue(!taal.getOrDefault(k).contains("—") && !taal.getOrDefault(k).contains("–"), "no long dash: " + k);
            }
        }
        for (String k : List.of("al", "leen.verzetslorrie", "leen.knarretje", "leen.niet", "spoor", "lorrielijn", "klimverbod")) {
            helper.assertTrue(taal.has("vadsrijk.zone10rijdieren." + k), "text vadsrijk.zone10rijdieren." + k);
        }
        for (String g : List.of("mijnlorre", "rotsbok", "rotsbok_kristalbok", "glimrups", "glimrups_lila_glimrups")) {
            helper.assertTrue(bestaat("textures/entity/vr_eco_" + g + "_glowmask.png"), "it glows: " + g);
        }
        helper.assertTrue(Z10Rijdieren.soort("ridderpaard") == null && Z10Rijdieren.vanB("dikke_pony") == null, "only zone-10 mounts");
        helper.succeed();
    }

    /** Nowhere the best: never faster than the Vahoegje on any ground (Z10_CONTRACT 5), and each good at one thing. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void balans(GameTestHelper helper) {
        double vahoegje = RijdierSoort.VAHOEGJE.snelheid(1), wolf = RijdierSoort.GUHWOLF.snelheid(1), hupper = RijdierSoort.springHoogte(RijdierSoort.DUINHUPPER.sprong(1));
        for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
            for (boolean weg : new boolean[] {true, false}) {
                for (int lv : new int[] {1, RijdierSoort.MAX_LEVEL}) {
                    helper.assertTrue(s.snelheidOp(lv, weg) <= RijdierSoort.VAHOEGJE.snelheid(lv) + 1e-9, s.id() + ": not faster than the Vahoegje (lv " + lv + ", weg " + weg + ")");
                }
            }
            helper.assertTrue(s.snelheidOp(1, true) < wolf && RijdierSoort.springHoogte(s.sprong(1)) < hupper, s.id() + ": below the Guhwolf and the Duinhupper");
            helper.assertTrue(s.snelheidOp(1, false) > RijdierSoort.VADSFIETS.snelheidOp(1, false), s.id() + ": faster than the Vadsfiets off the road");
            helper.assertTrue(!s.zweeft() && !s.vliegt() && !s.stevig() && !s.water() && !s.glijdt() && s.zitplaatsen() == 1 && !s.traag(), s.id() + ": a plain land mount");
        }
        helper.assertTrue(LORRE.heeft(RijdierSoort.Eigenschap.WEGRIJDER) && LORRE.heeft(RijdierSoort.Eigenschap.SPOOR), "the Mijnlorre: road and rails");
        helper.assertTrue(LORRE.snelheidOp(1, true) > LORRE.snelheidOp(1, false) * 1.3 && LORRE.snelheidOp(1, true) > vahoegje - 0.02,   // (z11-rijden: the Vahoegje is 0.37 now, ronde 13; the lorre stays 0.354, just below it)
                "the Mijnlorre on road and rail: about the Vahoegje, much slower off them: " + LORRE.snelheidOp(1, true) + " / " + LORRE.snelheidOp(1, false));
        helper.assertTrue(BOK.heeft(RijdierSoort.Eigenschap.HOOGSTAP) && BOK.stap() == RijdierSoort.HOOG_STAP && LORRE.stap() == RijdierSoort.STAP && RUPS.stap() == RijdierSoort.STAP,
                "only the Rotsbok steps 3");
        double bok = RijdierSoort.springHoogte(BOK.sprong(1));
        helper.assertTrue(bok > 2.6 && bok < 3.6 && bok > RijdierSoort.springHoogte(LORRE.sprong(1)), "the goat jumps ~3 blocks: " + bok);
        helper.assertTrue(RUPS.heeft(RijdierSoort.Eigenschap.KLIMT) && RUPS.snelheid(1) < BOK.snelheid(1) && RUPS.snelheid(1) < LORRE.snelheidOp(1, false),
                "the Glimrups climbs and is the slowest of the three");
        helper.succeed();
    }

    /** zone10_rijdier:&lt;id&gt; / &lt;b&gt; / verzetslorrie; three stars and the seven lookouts give B; only zone-10 mounts. */
    @GuhTest(template = "empty", batch = BATCH + "_actie")
    public static void questActie(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        Z10Rijdieren.TEST_OVERAL = true;
        try {
            var actie = QuestMotor.ACTIES.get(Z10Ids.ACTIE_RIJDIER);
            helper.assertTrue(actie != null, "the action is registered");
            actie.accept(p, "Mijnlorre");
            helper.assertTrue(Rijdieren.heeft(p, LORRE) && Rijdieren.actief(p) == LORRE, "the Mijnlorre is given and (the first mount) chosen");
            actie.accept(p, "mijnlorre");
            for (String onzin : new String[] {"ridderpaard", "guhwolf", "dikke_pony", "onzin", "", null}) {
                actie.accept(p, onzin);
            }
            helper.assertTrue(!Rijdieren.heeft(p, RijdierSoort.RIDDERPAARD) && !Rijdieren.heeft(p, RijdierSoort.GUHWOLF), "only zone-10 mounts through this action");
            actie.accept(p, "rotsbok");
            actie.accept(p, "glimrups");
            helper.assertTrue(Rijdieren.heeft(p, BOK) && Rijdieren.heeft(p, RUPS) && Rijdieren.actief(p) == LORRE, "all three, the active one stays");
            // B: the games (meld of slice spelen) and the action
            NpcApi.meld(p, Z10Ids.MELD_SPEL, "lorrierace:ster");
            helper.assertTrue(!Z10Rijdieren.heeftB(p, LORRE), "one star: no stoomlorre yet");
            NpcApi.meld(p, Z10Ids.MELD_SPEL, Z10Rijdieren.LORRIE_STER3);
            NpcApi.meld(p, Z10Ids.MELD_SPEL, Z10Rijdieren.STEMMEN_STER3);
            helper.assertTrue(Z10Rijdieren.heeftB(p, LORRE) && Z10Rijdieren.heeftB(p, RUPS) && !Z10Rijdieren.heeftB(p, BOK), "three stars: stoomlorre and lila glimrups");
            // B of the goat: the seven lookouts
            for (int i = 0; i < 6; i++) {
                Spelers.data(p).gezien.add("vr_w_uitkijk_" + Z10Ids.UITKIJK.get(i));
            }
            helper.assertTrue(!Z10Rijdieren.uitkijk(p) && !Z10Rijdieren.heeftB(p, BOK), "six lookouts: not yet");
            Spelers.data(p).gezien.add("vr_w_uitkijk_" + Z10Ids.UITKIJK.get(6));
            helper.assertTrue(Z10Rijdieren.uitkijk(p) && Z10Rijdieren.heeftB(p, BOK) && !Z10Rijdieren.uitkijk(p), "all seven: the kristalbok, once");
            Aankleden.reset(p);
            actie.accept(p, "kristalbok");
            helper.assertTrue(Z10Rijdieren.heeftB(p, BOK) && !Uiterlijk.delen(Aankleden.uiterlijk(p, BOK))[0].equals("kristalbok"),
                    "the B look by the action (owned, not worn yet)");
            // a lent lorrie: you ride it, it is not yours
            Rijdieren.reset(p);
            actie.accept(p, Z10Rijdieren.VERZETSLORRIE);
            helper.assertTrue(p.getVehicle() instanceof RijdierEntity r && r.soort() == LORRE && r.geleend() && p.getUUID().equals(r.eigenaar()) && r.rijLevel() == 1,
                    "on a lent lorrie");
            helper.assertTrue(!Rijdieren.heeft(p, LORRE), "...which is not yours");
            RijdierEntity leen = (RijdierEntity) p.getVehicle();
            actie.accept(p, Z10Rijdieren.KNARRETJE);
            helper.assertTrue(leen.isRemoved() && p.getVehicle() instanceof RijdierEntity k && k.geleend() && k != leen, "Knarretje: the old one hops home first");
            Rijdieren.poef((RijdierEntity) p.getVehicle());
        } finally {
            Z10Rijdieren.TEST_OVERAL = false;
            p.stopRiding();
            schoon(p);
        }
        helper.succeed();
    }

    /** Summon, ride, the seat, get off: every mount, A and B. Outside the Vadsrijk a called mount hops home at once (its own tick). */
    @GuhTest(template = "empty", batch = BATCH + "_rijden", timeoutTicks = 60)
    public static void rijden(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        List<RijdierEntity> weg = new ArrayList<>();
        try {
            for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                Z10Rijdieren.geefB(p, s);
                for (String vacht : List.of(Uiterlijk.NATUREL, Z10Rijdieren.B.get(s))) {
                    helper.assertTrue(Aankleden.kies(p, s, As.VACHT, vacht), "wear " + vacht);
                    RijdierEntity r = Rijdieren.roep(p, s);
                    helper.assertTrue(r != null && p.getVehicle() == r && r.getControllingPassenger() == p && r.eigenRuiter() == p, "riding the " + s.id() + " " + vacht);
                    String look = Uiterlijk.delen(r.uiterlijk())[0];
                    helper.assertTrue(vacht.equals(Uiterlijk.NATUREL) ? look.isEmpty() || look.equals(Uiterlijk.NATUREL) : look.equals(vacht), "the look " + r.uiterlijk());
                    r.setYRot(0);   // south (+z)
                    r.positionRider(p);
                    double[] zit = Uiterlijk.zit(s, r.uiterlijk());
                    double hoog = p.getY() - r.getY(), achter = r.getZ() - p.getZ();
                    helper.assertTrue(Math.abs(hoog - (zit[0] - 0.6)) < 0.05 && Math.abs(achter + zit[1]) < 0.02, s.id() + " " + vacht + ": seat " + hoog + " / " + achter);
                    helper.assertTrue(Math.abs(r.maxUpStep() - s.stap()) < 1e-6, s.id() + ": step " + r.maxUpStep());
                    p.stopRiding();
                    helper.assertTrue(p.getVehicle() == null && !r.isVehicle(), "off the " + s.id());
                    weg.add(r);
                }
            }
        } finally {
            schoon(p);
        }
        helper.runAfterDelay(3, () -> {
            for (RijdierEntity r : weg) {
                helper.assertTrue(r.isRemoved(), "got off (and outside the Vadsrijk): it hopped home: " + r.soort().id());
            }
            helper.succeed();
        });
    }

    /** The Mijnlorre on rails: along a straight track, through a curve and out at the end; both ways; it knows rails from grass. */
    @GuhTest(template = "empty", batch = BATCH + "_spoor", timeoutTicks = 60)
    public static void spoor(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 10);
        // an L: east along z = 1 from x = 1 to 6, the curve at (7, 1), south along x = 7 to z = 7
        List<BlockPos> baan = new ArrayList<>();
        for (int x = 1; x <= 6; x++) {
            baan.add(new BlockPos(x, 1, 1));
        }
        baan.add(new BlockPos(7, 1, 1));
        for (int z = 2; z <= 7; z++) {
            baan.add(new BlockPos(7, 1, z));
        }
        for (BlockPos b : baan) {
            RailShape vorm = b.getX() < 7 ? RailShape.EAST_WEST : b.getZ() == 1 ? RailShape.SOUTH_WEST : RailShape.NORTH_SOUTH;
            sl.setBlock(helper.absolutePos(b), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, vorm), 2);
        }
        for (BlockPos b : baan) {   // (vanilla may reshape a rail when its neighbour comes: it must still be this L)
            RailShape v = Spoor.vorm(sl, helper.absolutePos(b));
            RailShape wil = b.getX() < 7 ? RailShape.EAST_WEST : b.getZ() == 1 ? RailShape.SOUTH_WEST : RailShape.NORTH_SOUTH;
            helper.assertTrue(v == wil, "rail " + b + ": " + v);
        }
        Vec3 o = Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO));
        helper.assertTrue(Spoor.vorm(sl, helper.absolutePos(new BlockPos(1, 0, 1))) == null && !Spoor.opRail(sl, o.add(5.5, 1, 5.5)) && Spoor.opRail(sl, o.add(3.5, 1, 1.5)),
                "rails from stone");
        // drive it: 0.3 a step from the west end, heading east
        String heen = rit(sl, o, o.add(1.5, 1, 1.3), new Vec3(1, 0, 0));
        helper.assertTrue(heen.startsWith("ok"), "east, round the curve, south to the end: " + heen);
        String terug = rit(sl, o, o.add(7.5, 1, 7.4), new Vec3(0, 0, -1));
        helper.assertTrue(terug.startsWith("ok"), "and back the other way: " + terug);
        // on the entity: on a rail it counts as road for the Mijnlorre's speed
        RijdierEntity opRail = zet(helper, LORRE, new BlockPos(3, 1, 1), -90), opGras = zet(helper, LORRE, new BlockPos(3, 1, 5), -90);
        helper.runAfterDelay(3, () -> {
            try {
                helper.assertTrue(opRail.opRail() && !opGras.opRail(), "the cart knows the rail: " + opRail.opRail() + " / " + opGras.opRail());
            } finally {
                opRail.discard();
                opGras.discard();
            }
            helper.succeed();
        });
    }

    /** Steps of 0.3 along the track with Spoor.volg: "ok ..." when it went the whole L and rolled off the end; else what went wrong. */
    private static String rit(ServerLevel sl, Vec3 o, Vec3 start, Vec3 richting) {
        Vec3 pos = start, r = richting;
        boolean bocht = false;
        double maxAf = 0;
        for (int i = 0; i < 200; i++) {
            Vec3 v = Spoor.volg(sl, pos, r);
            if (v == null) {
                double lx = pos.x - o.x, lz = pos.z - o.z;
                boolean eindZuid = lz > 7.9 && Math.abs(lx - 7.5) < 0.45, eindWest = lx < 1.1 && Math.abs(lz - 1.5) < 0.45;
                return (bocht && (eindZuid || eindWest) ? "ok" : "stopped") + String.format(" at %.2f %.2f after %d steps, off the line %.2f", lx, lz, i, maxAf);
            }
            r = v;
            pos = pos.add(v.scale(0.3));
            double lx = pos.x - o.x, lz = pos.z - o.z;
            double af = lz < 1.6 && lx < 6.8 ? Math.abs(lz - 1.5) : lx > 7.2 && lz > 2.2 ? Math.abs(lx - 7.5) : 0;   // (in the curve block: free)
            maxAf = Math.max(maxAf, af);
            if (af > 0.45) {
                return String.format("off the rail at %.2f %.2f", lx, lz);
            }
            bocht |= lx > 7 && lz > 1 && lz < 2;
        }
        return "never got to the end";
    }

    /** The Rotsbok steps up a 2.5-high ledge without jumping (it steps 3); the Mijnlorre (2) does not; the Glimrups climbs a stone wall, never up a barrier or at the Pers. */
    @GuhTest(template = "empty", batch = BATCH + "_kunnen", timeoutTicks = 60)
    public static void hoogstapEnKlimmen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 9);
        for (int x = 0; x < 9; x++) {   // a ledge 2.5 high from z = 4 on (two stone + a slab; room above it): too high for a step of 2
            for (int z = 4; z < 9; z++) {
                for (int y = 1; y <= 2; y++) {
                    sl.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.STONE.defaultBlockState(), 2);
                }
                sl.setBlock(helper.absolutePos(new BlockPos(x, 3, z)), Blocks.STONE_SLAB.defaultBlockState(), 2);
            }
        }
        RijdierEntity bok = zet(helper, BOK, new BlockPos(2, 1, 2), 0), lorre = zet(helper, LORRE, new BlockPos(6, 1, 2), 0);
        RijdierEntity rups = zet(helper, RUPS, new BlockPos(4, 1, 2), 0);
        ServerPlayer p = GuhMockPlayer.of(helper);
        double grond = helper.absolutePos(BlockPos.ZERO).getY() + 1;
        helper.runAfterDelay(3, () -> {
            try {
                for (RijdierEntity r : List.of(bok, lorre)) {
                    r.setOnGround(true);
                    r.move(MoverType.SELF, new Vec3(0, 0, 1.6));
                }
                helper.assertTrue(Math.abs(bok.getY() - (grond + 2.5)) < 0.01, "the Rotsbok stepped onto the ledge: " + (bok.getY() - grond));
                helper.assertTrue(Math.abs(lorre.getY() - grond) < 0.01, "the Mijnlorre did not: " + (lorre.getY() - grond));
                // climbing: the caterpillar's nose at the wall (z 4): it may, with a rider
                rups.snapTo(rups.getX(), grond, helper.absolutePos(new BlockPos(0, 0, 4)).getZ() - RUPS.breedte / 2 - 0.05, 0, 0);
                helper.assertTrue(!rups.magKlimmen(), "no rider: no climbing");
                helper.assertTrue(p.startRiding(rups), "riding the Glimrups");
                helper.assertTrue(rups.magKlimmen(), "a stone wall in front: it climbs");
                BlockPos voor = BlockPos.containing(rups.getX(), grond + 0.4, rups.getZ() + RUPS.breedte / 2 + 0.35);
                sl.setBlock(voor, Blocks.BARRIER.defaultBlockState(), 2);
                helper.assertTrue(!rups.magKlimmen(), "never up a barrier");
                sl.setBlock(voor, Blocks.STONE.defaultBlockState(), 2);
                // De Grote Pers: no climbing there (pure, on the anchors; the test world is far from it)
                Z10Rijdieren.registreer();
                for (String id : List.of("zone10_pers", "zone10_raid_ingang", "zone10_duimtuintje")) {
                    BlockPos b = Z10WereldPlekken.plek(id);
                    helper.assertTrue(b != null && Z10Rijdieren.klimVerbod(b.getX() + 3, b.getY(), b.getZ() - 2), "no climbing at " + id);
                }
                for (String id : List.of("zone10_onderdak", "zone10_glimgrot", "zone10_kathedraal", "zone10_zuiltrap")) {
                    BlockPos b = Z10WereldPlekken.plek(id);
                    helper.assertTrue(b != null && !Z10Rijdieren.klimVerbod(b.getX(), b.getY(), b.getZ()), "climbing is fine at " + id);
                }
                helper.assertTrue(!Z10Rijdieren.klimVerbod(0, 70, 0) && !RijdierEntity.KLIM_VERBOD.isEmpty(), "only in zone 10; the ban is hooked in");
            } finally {
                p.stopRiding();
                for (RijdierEntity r : List.of(bok, lorre, rups)) {
                    r.discard();
                }
            }
            helper.succeed();
        });
    }

    /** The lorrie line: hall 1, hall 2, hall 3 in that order, with rails under you; a walk, a wrong order or a short ride does not count. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void lorrielijn(GameTestHelper helper) {
        Z10Rijdieren.Rit rit = new Z10Rijdieren.Rit();
        int[] hallen = {1, 1, 0, 2, 2, 0, 0, 3};
        boolean klaar = false;
        double z = 0;
        for (int h : hallen) {
            z += 30;
            klaar |= Z10Rijdieren.stap(rit, h, true, 0, z);
        }
        helper.assertTrue(klaar && rit.fase == 3 && rit.rail >= Z10Rijdieren.LIJN_RAIL, "Onderdak, Glimgrot, Dieptal on rails: done (" + rit.rail + ")");
        helper.assertTrue(!Z10Rijdieren.stap(rit, 3, true, 0, z + 25), "once per ride");
        Z10Rijdieren.Rit lopen = new Z10Rijdieren.Rit();
        z = 0;
        for (int h : hallen) {
            z += 30;
            helper.assertTrue(!Z10Rijdieren.stap(lopen, h, false, 0, z), "beside the rails: no");
        }
        Z10Rijdieren.Rit omgekeerd = new Z10Rijdieren.Rit();
        z = 0;
        for (int h : new int[] {3, 3, 0, 2, 2, 0, 1, 1}) {
            z += 30;
            helper.assertTrue(!Z10Rijdieren.stap(omgekeerd, h, true, 0, z), "Dieptal to Onderdak is the other way: no");
        }
        Z10Rijdieren.Rit kort = new Z10Rijdieren.Rit();
        helper.assertTrue(!Z10Rijdieren.stap(kort, 1, true, 0, 0) & !Z10Rijdieren.stap(kort, 2, true, 0, 30) & !Z10Rijdieren.stap(kort, 3, true, 0, 60),
                "a short hop over the hall borders: no");
        helper.succeed();
    }

    /** Saving: owned mounts and B looks survive the player file; a mount in the world (called or lent) never survives a reload. */
    @GuhTest(template = "empty", batch = BATCH + "_opslaan", timeoutTicks = 60)
    public static void opslaan(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        schoon(p);
        Z10Rijdieren.TEST_OVERAL = true;
        List<RijdierEntity> kopie = new ArrayList<>();
        try {
            for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                Z10Rijdieren.geefB(p, s);
            }
            Rijdieren.geefXp(p, BOK, RijdierSoort.xpNodig(1) + 5);
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
            Spelers.data(p).serialize(out);
            SpelerData d = new SpelerData();
            d.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
            CompoundTag eco = d.extra("economie"), rij = eco.getCompoundOrEmpty("rijdieren");
            String garderobe = eco.getStringOr("garderobe", "");
            for (RijdierSoort s : Z10Rijdieren.SOORTEN) {
                helper.assertTrue(rij.contains(s.id()), "saved: " + s.id());
                helper.assertTrue(List.of(garderobe.split(",")).contains("vacht:" + s.id() + ":" + Z10Rijdieren.B.get(s)), "saved B: " + s.id() + " in " + garderobe);
            }
            helper.assertTrue(rij.getCompoundOrEmpty("rotsbok").getIntOr("level", 1) == 2, "the riding level too");
            // a mount in the world: saved and loaded = it hops home (a whistled one is never kept over a restart)
            for (int i = 0; i < 2; i++) {
                RijdierEntity r = i == 0 ? Rijdieren.roep(p, LORRE) : Z10Rijdieren.leen(p, Z10Rijdieren.VERZETSLORRIE);
                helper.assertTrue(r != null && (i == 0) != r.geleend(), "a mount to save (called, lent)");
                TagValueOutput t = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
                r.saveWithoutId(t);
                RijdierEntity k = EcoSpul.type(LORRE).create(helper.getLevel(), EntitySpawnReason.LOAD);
                k.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), t.buildResult()));
                Vec3 v = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2 + 2 * i)));
                k.snapTo(v.x, v.y, v.z, 0, 0);
                k.setUUID(java.util.UUID.randomUUID());   // (the original is still in the world this tick)
                helper.assertTrue(helper.getLevel().addFreshEntity(k), "the loaded copy is in the world");
                kopie.add(k);
                p.stopRiding();
                Rijdieren.poef(r);
            }
        } finally {
            Z10Rijdieren.TEST_OVERAL = false;
            p.stopRiding();
            schoon(p);
        }
        helper.runAfterDelay(3, () -> {
            for (RijdierEntity k : kopie) {
                helper.assertTrue(k.isRemoved(), "a loaded mount is gone (the whistle brings a new one)");
            }
            helper.succeed();
        });
    }
}
