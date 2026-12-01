package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnpaardEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Lijnrijder;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 8, slice rijden: the three mounts (files of both models, the same bones, empty coat-of-arms faces, sources, the action contract,
 * wearing B, balance: none is the best everywhere), the swan on water, the soapbox on a slope, and the rail rider.
 * Run: {@code runGameTestServer -Pgt=Z8Rijdieren}.
 */
public class Z8RijdierenGameTests {
    private static final String BATCH = "z8_rijdieren";

    private static boolean bestaat(String pad) {
        return Z8RijdierenGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    private static JsonObject json(String pad) {
        try (InputStreamReader r = new InputStreamReader(Z8RijdierenGameTests.class.getResourceAsStream("/assets/guhs/" + pad), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception ex) {
            throw new IllegalStateException(pad, ex);
        }
    }

    private static Set<String> botten(String model) {
        Set<String> s = new HashSet<>();
        for (JsonElement b : json("geckolib/models/entity/" + model + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            s.add(b.getAsJsonObject().get("name").getAsString());
        }
        return s;
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void registratieEnBestanden(GameTestHelper helper) {
        Z8Rijdieren.registreer();
        Language taal = Language.getInstance();
        for (RijdierSoort s : Z8Rijdieren.SOORTEN) {
            String id = s.id(), b = Z8Rijdieren.B.get(s);
            helper.assertTrue(EcoSpul.soort(EcoSpul.type(s)) == s, "entity type " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_item_zadel_" + id)).isPresent(), "saddle item " + id);
            helper.assertTrue(Aankleden.SOORT_BRON.containsKey(s) && s.prijs == 0, "a source, not for sale: " + id);
            Set<String> a = botten("vr_eco_" + id), bb = botten("vr_eco_" + id + "_" + b);
            JsonObject anims = json("geckolib/animations/entity/vr_eco_" + id + ".animation.json").getAsJsonObject("animations");
            for (String an : List.of("idle", "hop", "ren", "sprong")) {
                helper.assertTrue(anims.has(an), id + ": animation " + an);
            }
            helper.assertTrue(s != RijdierSoort.REUZENZWAAN || anims.has("zwem") && anims.has("zwemsnel"), "the swan swims");
            for (String an : anims.keySet()) {
                for (String bot : anims.getAsJsonObject(an).getAsJsonObject("bones").keySet()) {
                    helper.assertTrue(a.contains(bot) && bb.contains(bot), id + " " + an + ": bone " + bot + " in A and B");
                }
            }
            if (s != RijdierSoort.REUZENZWAAN) {
                List<String> vlak = s == RijdierSoort.RIDDERPAARD ? List.of("wapen_l", "wapen_r") : List.of("wapen_vlag_l", "wapen_vlag_r");
                helper.assertTrue(a.containsAll(vlak) && bb.containsAll(vlak), id + ": the coat-of-arms faces on A and B");
            }
            List<Uiterlijk.Variant> v = Uiterlijk.van(s, As.VACHT);
            helper.assertTrue(v.size() >= 3 && v.get(0).id().equals(Uiterlijk.NATUREL) && v.get(1).id().equals(b), "naturel, then B: " + id);
            helper.assertTrue(Uiterlijk.van(s, As.PATROON).isEmpty() && Uiterlijk.van(s, As.TUIG).isEmpty(), id + " wears no patterns or tack (its cloth is for the arms)");
            for (Uiterlijk.Variant x : v) {
                boolean naturel = x.id().equals(Uiterlijk.NATUREL);
                helper.assertTrue(bestaat("textures/entity/vr_eco_" + id + (naturel ? "" : "_" + x.id()) + ".png"), "texture " + x.sleutel());
                helper.assertTrue(taal.has(x.naamKey()) && (naturel || taal.has(x.bron().tekstKey())), "texts " + x.sleutel());
                helper.assertTrue(Uiterlijk.heeftEigenModel(s, x.id()) == x.id().equals(b), "only B has its own model: " + x.sleutel());
            }
            double[] zitA = Uiterlijk.zit(s, "||"), zitB = Uiterlijk.zit(s, Uiterlijk.maak(b, "", ""));
            helper.assertTrue(zitA != null && zitB != null && zitA[0] != zitB[0], "A and B have their own seat: " + id);
            for (String k : List.of("vadsrijk.economie.rijdier." + id, "vadsrijk.economie.rijdier.eigen." + id, "vadsrijk.economie.stal.nog_niet." + id,
                    "vadsrijk.z8rijdier.tip." + id, Aankleden.SOORT_BRON.get(s).tekstKey())) {
                helper.assertTrue(taal.has(k), "text " + k);
            }
        }
        helper.assertTrue(Uiterlijk.zit(RijdierSoort.PLUIMGUH, "||") == null && Z8Rijdieren.soort("guhwolf") == null, "older mounts untouched");
        helper.succeed();
    }

    /** No mount of zone 8 is the best at everything, and no mount at all is the best on every ground. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void balans(GameTestHelper helper) {
        double wolf = RijdierSoort.GUHWOLF.snelheid(1), hupper = RijdierSoort.springHoogte(RijdierSoort.DUINHUPPER.sprong(1));
        for (RijdierSoort s : Z8Rijdieren.SOORTEN) {
            helper.assertTrue(s.snelheidOp(1, false) < wolf && s.snelheidOp(1, true) < wolf, s.id() + ": not faster than the Guhwolf on plain ground or a road");
            helper.assertTrue(RijdierSoort.springHoogte(s.sprong(1)) < hupper, s.id() + ": jumps lower than the Duinhupper");
            helper.assertTrue(s.stap() >= 1.0, s.id() + ": climbs the half-step routes and a block");
            helper.assertTrue(!s.zweeft() && !s.vliegt() && s.zitplaatsen() == 1, s.id() + ": no flying, no tandem");
        }
        RijdierSoort paard = RijdierSoort.RIDDERPAARD, zwaan = RijdierSoort.REUZENZWAAN, kist = RijdierSoort.ZEEPKIST;
        helper.assertTrue(paard.stevig() && !zwaan.stevig() && !kist.stevig(), "only the horse shrugs off a hit");
        double gras = RijdierSoort.VADSFIETS.snelheidOp(1, false), boot = 0.6;
        helper.assertTrue(zwaan.snelheidOp(1, false) < gras && zwaan.continentBonus() == 0, "the swan waddles on land (slower than the Vadsfiets off the road)");
        helper.assertTrue(zwaan.zwemSnelheid(1) > boot * 1.3 && zwaan.zwemSnelheid(10) > zwaan.zwemSnelheid(1), "on water much faster than the sailboat, and it grows");
        helper.assertTrue(paard.zwemSnelheid(1) == 0 && kist.zwemSnelheid(1) == 0, "the others don't swim");
        helper.assertTrue(kist.snelheid(1) * RijdierSoort.rolFactor(0) < gras && kist.continentBonus() == 0, "the soapbox on the flat: slower than the Vadsfiets off the road");
        helper.assertTrue(kist.snelheid(1) * RijdierSoort.rolFactor(-0.4) > wolf, "...but downhill faster than the Guhwolf");
        double vorig = 99;
        for (double h = -0.6; h <= 0.61; h += 0.05) {
            double f = RijdierSoort.rolFactor(h);
            helper.assertTrue(f <= vorig + 1e-9 && f >= RijdierSoort.BERGOP_MIN - 1e-9 && f <= RijdierSoort.BERGAF_MAX + 1e-9, "steeper down = faster, within bounds (" + h + ")");
            vorig = f;
        }
        // the best on each ground is not one and the same mount
        Set<RijdierSoort> beste = new HashSet<>();
        beste.add(besteVan(s -> s.snelheidOp(1, false, true)));
        beste.add(besteVan(s -> s.snelheidOp(1, true, true)));
        beste.add(besteVan(s -> s.zwemSnelheid(1)));
        beste.add(besteVan(s -> RijdierSoort.springHoogte(s.sprong(1))));
        beste.add(besteVan(s -> s == kist ? s.snelheid(1) * RijdierSoort.rolFactor(-0.4) : s.water() ? 0 : s.snelheidOp(1, false)));
        helper.assertTrue(beste.size() >= 5 && beste.contains(zwaan) && beste.contains(kist), "no mount is the best everywhere: " + beste);
        helper.succeed();
    }

    private static RijdierSoort besteVan(java.util.function.ToDoubleFunction<RijdierSoort> f) {
        RijdierSoort b = RijdierSoort.PLUIMGUH;
        for (RijdierSoort s : RijdierSoort.values()) {
            if (!s.water() && f.applyAsDouble(s) > f.applyAsDouble(b)) {
                b = s;
            }
        }
        return b;
    }

    /** z8_rijdier:&lt;id&gt;, &lt;id&gt;_b, the saddle; three stars in a game = the B look; wearing it survives (stored look = what a new one gets). */
    @GuhTest(template = "empty", batch = BATCH + "_actie")
    public static void questActieEnB(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Rijdieren.reset(p);
        Aankleden.reset(p);
        try {
            var actie = QuestMotor.ACTIES.get(Z8Ids.ACTIE_RIJDIER);
            helper.assertTrue(actie != null, "the action is registered");
            actie.accept(p, "ridderpaard");
            actie.accept(p, "Reuzenzwaan");
            actie.accept(p, "zeepkist");
            for (RijdierSoort s : Z8Rijdieren.SOORTEN) {
                helper.assertTrue(Rijdieren.heeft(p, s), "given: " + s.id());
                helper.assertTrue(!Aankleden.kies(p, s, As.VACHT, Z8Rijdieren.B.get(s)), "B is not yours yet: " + s.id());
            }
            actie.accept(p, "guhwolf");
            actie.accept(p, "onzin_b");
            actie.accept(p, "");
            helper.assertTrue(!Rijdieren.heeft(p, RijdierSoort.GUHWOLF), "only zone-8 mounts through this action");
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "steek:ster1");
            helper.assertTrue(!Aankleden.kies(p, RijdierSoort.RIDDERPAARD, As.VACHT, "dikke_pony"), "one star is not enough");
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "steek:ster3");
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "zeepkist:ster3");
            actie.accept(p, "reuzenzwaan_b");
            actie.accept(p, Z8Rijdieren.ZADEL);
            for (RijdierSoort s : Z8Rijdieren.SOORTEN) {
                helper.assertTrue(Aankleden.kies(p, s, As.VACHT, Z8Rijdieren.B.get(s)), "B is yours: " + s.id());
                helper.assertTrue(Aankleden.uiterlijk(p, s).startsWith(Z8Rijdieren.B.get(s) + "|"), "worn and stored: " + s.id());
            }
            helper.assertTrue(Aankleden.kies(p, RijdierSoort.RIDDERPAARD, As.VACHT, "ridderzadel"), "the craft quest's saddle");
            helper.assertTrue(Z8Rijdieren.paardLook(p).startsWith("ridderzadel|") && Z8Rijdieren.kistLook(p).startsWith("badkuip|"), "the game mounts look like yours");
            // log out, log in: the summoned mount has the same look (it comes from the stored data, not from the old entity)
            RijdierEntity r = Rijdieren.roep(p, RijdierSoort.ZEEPKIST);
            helper.assertTrue(r != null && r.uiterlijk().startsWith("badkuip|"), "called: the bathtub");
            double hoog = r == null ? 0 : p.getY() - r.getY();
            Rijdieren.poef(r);
            Aankleden.kies(p, RijdierSoort.ZEEPKIST, As.VACHT, "");
            RijdierEntity r2 = Rijdieren.roep(p, RijdierSoort.ZEEPKIST);
            helper.assertTrue(r2 != null && hoog - (p.getY() - r2.getY()) > 0.2, "the bathtub's seat is higher than the crate's (" + hoog + ")");
            Rijdieren.poef(r2);
        } finally {
            Rijdieren.reset(p);
            Aankleden.reset(p);
        }
        ServerPlayer q = GuhMockPlayer.of(helper);
        Rijdieren.reset(q);
        helper.assertTrue(Z8Rijdieren.paardLook(q).startsWith("dikke_pony|") && Z8Rijdieren.kistLook(q).isEmpty(), "without a mount: the stable pony, a plain crate");
        helper.succeed();
    }

    /** Real blocks: the swan floats, the soapbox knows up from down. */
    @GuhTest(template = "empty", batch = BATCH + "_beweging", timeoutTicks = 60)
    public static void waterEnHelling(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                boolean rand = x == 0 || z == 0 || x == 6 || z == 6;
                sl.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 2);
                sl.setBlock(helper.absolutePos(new BlockPos(x, 1, z)), (rand ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
                sl.setBlock(helper.absolutePos(new BlockPos(x, 2, z)), (rand ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
            }
        }
        RijdierEntity zwaan = EcoSpul.type(RijdierSoort.REUZENZWAAN).create(sl, EntitySpawnReason.COMMAND);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        zwaan.snapTo(c.x, c.y, c.z, 0, 0);
        sl.addFreshEntity(zwaan);
        double top = c.y + 8 / 9.0;
        // a slope of half steps, south (+z) goes down, east of the pool
        for (int z = 0; z < 8; z++) {
            for (int x = 8; x < 11; x++) {
                int h = 8 - z;
                BlockPos b = helper.absolutePos(new BlockPos(x, 1 + h / 2, z));
                sl.setBlock(b, h % 2 == 0 ? Blocks.STONE_SLAB.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
            }
        }
        RijdierEntity kist = EcoSpul.type(RijdierSoort.ZEEPKIST).create(sl, EntitySpawnReason.COMMAND);
        Vec3 k = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(9, 4, 4)));
        kist.snapTo(k.x, k.y, k.z, 0, 0);   // yaw 0 = south
        helper.assertTrue(kist.helling() < -0.2, "downhill ahead: " + kist.helling());
        kist.setYRot(180);
        helper.assertTrue(kist.helling() > 0.2, "uphill ahead: " + kist.helling());
        kist.discard();
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(zwaan.zwemt() && !Double.isNaN(zwaan.waterTop()), "the swan is on the water");
            helper.assertTrue(zwaan.getY() > top - 0.6 && zwaan.getY() < top + 0.1, "it floats at the surface: " + (zwaan.getY() - top));
            zwaan.discard();
            helper.succeed();
        });
    }

    // ---- the line ------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH)
    public static void baanSommen(GameTestHelper helper) {
        Baan recht = new Baan(List.of(new Vec3(0, 10, 0), new Vec3(0, 8, 10), new Vec3(0, 6, 20), new Vec3(0, 4, 30)));
        helper.assertTrue(Math.abs(recht.lengte - Math.sqrt(30 * 30 + 36)) < 0.2, "length " + recht.lengte);
        helper.assertTrue(recht.helling(15) < -0.15 && Math.abs(recht.bocht(15)) < 1e-6, "down, straight");
        Vec3 r = recht.op(15, 2);
        helper.assertTrue(r.x < -1.9, "going south, right is west: " + r);
        helper.assertTrue(Math.abs(recht.yaw(15)) < 1, "yaw south");
        List<Vec3> boog = new ArrayList<>();
        for (int i = 0; i <= 24; i++) {   // a right-hand bend: from south to west, radius 20
            double a = Math.toRadians(i * 90 / 24.0);
            boog.add(new Vec3(-20 + 20 * Math.cos(a), 0, 20 * Math.sin(a)));
        }
        Baan b = new Baan(boog);
        helper.assertTrue(Math.abs(b.bocht(b.lengte / 2) - 1 / 20.0) < 0.01, "a right-hand bend is +1/r: " + b.bocht(b.lengte / 2));
        Baan terug = Baan.lees(b.tag());
        helper.assertTrue(terug != null && Math.abs(terug.lengte - b.lengte) < 1e-9 && terug.op(7, 1).distanceTo(b.op(7, 1)) < 1e-9, "the client builds exactly the same line");
        helper.assertTrue(Math.abs(b.dichtstbij(b.midden(12)) - 12) < 0.3, "nearest spot");
        LijnEntity.Stand st = new LijnEntity.Stand();
        int t = 0;
        while (st.s < recht.lengte - 0.05 && t++ < 400) {
            LijnpaardEntity.galop(recht, st, new LijnEntity.Invoer(0, 1, t % 25 == 0), 0.5, 3);
            helper.assertTrue(Math.abs(st.lat) <= 3 && st.v <= 0.5 + 1e-9 && st.hup >= 0, "inside its width, never too fast");
        }
        helper.assertTrue(t < 100 && st.lat > 2.9, "a gallop arrives, steering right gets to the right edge (" + t + ")");
        helper.succeed();
    }

    /** A player rides to the end: klaar once; sneaking off is refused; a false report changes nothing. */
    @GuhTest(template = "empty", batch = BATCH + "_lijn", timeoutTicks = 200)
    public static void lijnrijder(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Vec3 v = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 3, 1)));
        AtomicInteger klaar = new AtomicInteger();
        List<Vec3> lijn = List.of(v, v.add(0, 4, 0.5), v.add(0, 8, 0), v.add(0, 12, 0.5));   // (straight up: only the plot's own chunk ticks in a gametest)
        Lijnrijder.start(p, lijn, 0.6, 0.4, klaar::incrementAndGet);
        helper.assertTrue(p.getVehicle() instanceof LijnpaardEntity, "on the horse");
        LijnpaardEntity e = (LijnpaardEntity) p.getVehicle();
        helper.assertTrue(Lijnrijder.plek(p) == 0 && Lijnrijder.paard(p) == e && e.uiterlijk().startsWith("dikke_pony|"), "the stable pony at the start");
        p.setShiftKeyDown(true);
        p.stopRiding();
        helper.assertTrue(p.getVehicle() == e, "no sneaking off");
        p.setShiftKeyDown(false);
        p.setLastClientInput(new Input(false, false, false, true, false, false, false));
        helper.runAfterDelay(10, () -> {
            double s = Lijnrijder.plek(p);
            helper.assertTrue(s > 0.3 && s < 4 && Lijnrijder.zij(p) > 0.1, "riding and steering right: s " + s + ", lat " + Lijnrijder.zij(p));
            helper.assertTrue(p.position().distanceTo(e.position()) < 3, "the rider comes along");
            int gen = e.gen();
            helper.assertTrue(!e.meld(p, gen + 1, 9, 0, 1, 0) && Lijnrijder.plek(p) == s, "a report about another generation: ignored");
            e.meld(p, gen, 500, 40, 30, 0);
            helper.assertTrue(Lijnrijder.plek(p) < s + 1.5 && Math.abs(Lijnrijder.zij(p)) <= 0.6 + 1e-9 && e.st.v <= e.maxV() && e.gecorrigeerd, "far too fast: held back and marked");
            double s2 = Lijnrijder.plek(p);
            e.meld(p, gen, s2 - 3, 0, 0.1, 0);
            helper.assertTrue(Lijnrijder.plek(p) == s2, "never backwards");
            Lijnrijder.zetPlek(p, 0);
            helper.assertTrue(!e.meld(p, gen, s2 + 0.2, 0, 0.3, 0) && Lijnrijder.plek(p) == 0, "put back: the old generation says nothing any more");
            e.gezien = false;   // (this rider's game is silent again: the server drives)
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(klaar.get() == 1, "arrived once: " + klaar.get() + "; plek " + Lijnrijder.plek(p) + " of " + (e.baan() == null ? -1 : e.baan().lengte) + ", v " + e.st.v
                    + ", removed " + e.isRemoved() + ", riding " + (p.getVehicle() == e) + ", gezien " + e.gezien + ", fase " + e.fase() + ", ticks " + e.tickCount);
            helper.assertTrue(Lijnrijder.plek(p) == -1 && p.getVehicle() == null && e.isRemoved(), "off the horse, the horse is gone");
        });
    }

    /** Stopping (faint, log-out, by code): no klaar, nothing stays behind. */
    @GuhTest(template = "empty", batch = BATCH + "_stop", timeoutTicks = 60)
    public static void lijnStopt(GameTestHelper helper) {
        AtomicInteger klaar = new AtomicInteger();
        Vec3 v = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 3, 1)));
        List<Vec3> lijn = List.of(v, v.add(0, 0, 10), v.add(0, 0, 60));
        ServerPlayer a = GuhMockPlayer.of(helper), b = GuhMockPlayer.of(helper);
        Lijnrijder.start(a, lijn, 2, 0.3, klaar::incrementAndGet);
        Lijnrijder.start(b, lijn, 2, 0.3, klaar::incrementAndGet);
        LijnpaardEntity ea = Lijnrijder.paard(a), eb = Lijnrijder.paard(b);
        Lijnrijder.stop(a);
        helper.assertTrue(a.getVehicle() == null && ea.isRemoved() && Lijnrijder.plek(a) == -1, "stopped by code");
        b.stopRiding();   // (as a teleport does it)
        helper.assertTrue(b.getVehicle() == null, "a teleport takes you off");
        Lijnrijder.start(a, lijn, 2, 0.3, klaar::incrementAndGet);
        Lijnrijder.start(a, lijn, 2, 0.3, klaar::incrementAndGet);
        helper.assertTrue(Lijnrijder.paard(a) != null && a.getVehicle() == Lijnrijder.paard(a), "a second start replaces the first");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(eb.isRemoved() && Lijnrijder.plek(b) == -1, "his horse is gone by itself");
            Lijnrijder.stop(a);
            helper.assertTrue(klaar.get() == 0, "never klaar");
            helper.succeed();
        });
    }
}
