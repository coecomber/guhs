package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.economie.Stal;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.tapijt.TapijtEntity;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 9, slice rijden: the two mounts (files, bones, texts, seats, balance), the quest action (the Voorleesboek only with all thirteen
 * closing lines, never at the stal), the book moves like the flying carpet, the mice beside the coach. Run: {@code -Pgt=Z9Rijdieren}.
 */
public class Z9RijdierenGameTests {
    private static final String BATCH = "z9_rijdieren";
    private static final RijdierSoort KOETS = RijdierSoort.POMPOENKOETS, BOEK = RijdierSoort.VOORLEESBOEK, TAPIJT = RijdierSoort.TAPIJT;

    private static boolean bestaat(String pad) {
        return Z9RijdierenGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    private static JsonObject json(String pad) {
        try (InputStreamReader r = new InputStreamReader(Z9RijdierenGameTests.class.getResourceAsStream("/assets/guhs/" + pad), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception ex) {
            throw new IllegalStateException(pad, ex);
        }
    }

    private static RijdierEntity maak(ServerLevel sl, RijdierSoort s, Vec3 v) {
        RijdierEntity e = EcoSpul.type(s).create(sl, EntitySpawnReason.COMMAND);
        e.snapTo(v.x, v.y, v.z, 0, 0);
        return e;
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void registratieEnBestanden(GameTestHelper helper) {
        Z9Rijdieren.registreer();
        Language taal = Language.getInstance();
        helper.assertTrue(Z9Rijdieren.SOORTEN.stream().map(RijdierSoort::id).toList().equals(Z9Ids.RIJDIEREN), "the ids of Z9_IDS");
        for (RijdierSoort s : Z9Rijdieren.SOORTEN) {
            String id = s.id();
            helper.assertTrue(EcoSpul.soort(EcoSpul.type(s)) == s, "entity type " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_item_zadel_" + id)).isPresent(), "saddle item " + id);
            helper.assertTrue(bestaat("items/vr_item_zadel_" + id + ".json") && bestaat("models/item/vr_item_zadel_" + id + ".json"), "icon " + id);
            helper.assertTrue(bestaat("textures/entity/vr_eco_" + id + ".png"), "texture " + id);
            Set<String> botten = new HashSet<>();
            for (JsonElement b : json("geckolib/models/entity/vr_eco_" + id + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
                botten.add(b.getAsJsonObject().get("name").getAsString());
            }
            JsonObject anims = json("geckolib/animations/entity/vr_eco_" + id + ".animation.json").getAsJsonObject("animations");
            for (String an : s.glijdt() ? List.of("idle", "zweef", "snel") : List.of("idle", "hop", "ren", "sprong")) {
                helper.assertTrue(anims.has(an), id + ": animation " + an);
            }
            for (String an : anims.keySet()) {
                helper.assertTrue(botten.containsAll(anims.getAsJsonObject(an).getAsJsonObject("bones").keySet()), id + ": the bones of " + an);
            }
            helper.assertTrue(botten.containsAll(s == KOETS ? List.of("muis_l", "muis_r", "wiel_vl", "wiel_vr", "wiel_al", "wiel_ar")
                    : List.of("helft_l", "helft_r", "blad_l0", "blad_l1", "blad_l2", "blad_r0", "blad_r1", "blad_r2")), id + ": what moves");
            helper.assertTrue(Uiterlijk.van(s, As.PATROON).isEmpty() && Uiterlijk.van(s, As.TUIG).isEmpty() && !Uiterlijk.heeftVarianten(s), id + " looks like itself");
            helper.assertTrue(Aankleden.SOORT_BRON.containsKey(s) && s.prijs == 0, "a source, not for sale: " + id);
            double[] zit = Uiterlijk.zit(s, "||");
            helper.assertTrue(zit != null && zit[0] == s.zit && zit[1] < 0, "its own seat: " + id);
            for (String k : List.of("entity.guhs.vr_eco_" + id, "item.guhs.vr_item_zadel_" + id, "vadsrijk.economie.rijdier." + id, "vadsrijk.economie.rijdier.eigen." + id,
                    "vadsrijk.economie.stal.nog_niet." + id, "vadsrijk.z9rijdier.tip." + id, Aankleden.SOORT_BRON.get(s).tekstKey())) {
                helper.assertTrue(taal.has(k), "text " + k);
            }
        }
        helper.assertTrue(taal.has("vadsrijk.z9rijdier.nog_slotregels") && taal.has("vadsrijk.z9rijdier.bong"), "the other texts");
        helper.assertTrue(bestaat("textures/entity/vr_eco_pompoenkoets_glowmask.png"), "the lanterns glow");
        helper.assertTrue(maak(helper.getLevel(), BOEK, Vec3.ZERO) instanceof TapijtEntity && !(maak(helper.getLevel(), KOETS, Vec3.ZERO) instanceof TapijtEntity),
                "the book is a carpet inside, the coach is not");
        helper.assertTrue(Z9Rijdieren.soort("tapijt") == null, "only zone-9 mounts");
        helper.succeed();
    }

    /** The coach is nowhere the best; the book is on purpose exactly the carpet (user decision), which is not the best everywhere either. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void balans(GameTestHelper helper) {
        double wolf = RijdierSoort.GUHWOLF.snelheid(1), hupper = RijdierSoort.springHoogte(RijdierSoort.DUINHUPPER.sprong(1));
        for (RijdierSoort s : Z9Rijdieren.SOORTEN) {
            helper.assertTrue(s.snelheidOp(1, false) < wolf && s.snelheidOp(1, true) < wolf, s.id() + ": not faster than the Guhwolf");
            helper.assertTrue(RijdierSoort.springHoogte(s.sprong(1)) < hupper, s.id() + ": jumps lower than the Duinhupper");
            helper.assertTrue(s.snelheidOp(1, false) > RijdierSoort.VADSFIETS.snelheidOp(1, false), s.id() + ": faster than the Vadsfiets off the road");
            helper.assertTrue(!s.zweeft() && !s.vliegt() && !s.stevig() && !s.water() && s.zitplaatsen() == 1, s.id() + ": no flying, no tandem");
        }
        helper.assertTrue(BOEK.snelheid == TAPIJT.snelheid && BOEK.sprong == TAPIJT.sprong && BOEK.breedte == TAPIJT.breedte && BOEK.hoogte == TAPIJT.hoogte && BOEK.glijdt(),
                "the Voorleesboek moves exactly like the flying carpet: the same numbers, on purpose");
        helper.assertTrue(!KOETS.glijdt() && KOETS.stap() == RijdierSoort.STAP && KOETS.snelheid == 0.335 && KOETS.sprong == 0.45, "the coach is an ordinary mount");
        double hup = RijdierSoort.springHoogte(KOETS.sprong(1));
        helper.assertTrue(hup > 1.2 && hup < 1.7, "a small hop: " + hup);
        helper.succeed();
    }

    /** z9_rijdier:pompoenkoets / voorleesboek; the book needs all thirteen closing lines; nothing is sold at the stal. */
    @GuhTest(template = "empty", batch = BATCH + "_actie")
    public static void questActie(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Rijdieren.reset(p);
        for (String k : Z9Ids.SPROOKJES) {
            Questlog.zetVlag(p, Z9Ids.slotVlag(k), false);
        }
        try {
            var actie = QuestMotor.ACTIES.get(Z9Ids.ACTIE_RIJDIER);
            helper.assertTrue(actie != null, "the action is registered");
            actie.accept(p, "Pompoenkoets");
            helper.assertTrue(Rijdieren.heeft(p, KOETS) && Rijdieren.actief(p) == KOETS, "the coach is given and (the first mount) chosen");
            actie.accept(p, "pompoenkoets");   // (before the test ride and at the end: twice is fine)
            actie.accept(p, "guhwolf");
            actie.accept(p, "onzin");
            actie.accept(p, "");
            actie.accept(p, null);
            helper.assertTrue(!Rijdieren.heeft(p, RijdierSoort.GUHWOLF) && !Rijdieren.heeft(p, TAPIJT), "only zone-9 mounts through this action");
            actie.accept(p, "voorleesboek");
            helper.assertTrue(!Rijdieren.heeft(p, BOEK), "no closing lines: no book");
            for (int i = 0; i < 12; i++) {
                Questlog.zetVlag(p, Z9Ids.slotVlag(Z9Ids.SPROOKJES.get(i)), true);
            }
            helper.assertTrue(Z9Stand.aantal(p) == 12 && !Z9Rijdieren.geef(p, BOEK) && !Rijdieren.heeft(p, BOEK), "twelve closing lines: still no book");
            Questlog.zetVlag(p, Z9Ids.slotVlag(Z9Ids.SPROOKJES.get(12)), true);
            actie.accept(p, "voorleesboek");
            helper.assertTrue(Rijdieren.heeft(p, BOEK) && !Rijdieren.heeft(p, TAPIJT), "all thirteen: the book, and not the carpet");
            helper.assertTrue(!Z9Rijdieren.geef(p, BOEK), "once");
            CompoundTag d = Stal.data(p, false);
            Set<String> rijen = new HashSet<>();
            for (int i = 0; i < d.getListOrEmpty("rijdieren").size(); i++) {
                CompoundTag t = d.getListOrEmpty("rijdieren").getCompoundOrEmpty(i);
                if (t.getBooleanOr("heeft", false)) {
                    rijen.add(t.getStringOr("soort", ""));
                }
            }
            helper.assertTrue(rijen.equals(Set.copyOf(Z9Ids.RIJDIEREN)), "both are in the mount list: " + rijen);
        } finally {
            for (String k : Z9Ids.SPROOKJES) {
                Questlog.zetVlag(p, Z9Ids.slotVlag(k), false);
            }
            Rijdieren.reset(p);
        }
        helper.succeed();
    }

    /** Called: you sit on the coach's cushion, and at the back of the book's cover. */
    @GuhTest(template = "empty", batch = BATCH + "_zit")
    public static void zitplaats(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        Rijdieren.reset(p);
        try {
            for (RijdierSoort s : Z9Rijdieren.SOORTEN) {
                Rijdieren.geef(p, s);
                RijdierEntity r = Rijdieren.roep(p, s);
                helper.assertTrue(r != null && p.getVehicle() == r, "on the " + s.id());
                r.setYRot(0);   // south (+z)
                r.positionRider(p);
                double hoog = p.getY() - r.getY(), achter = r.getZ() - p.getZ();
                helper.assertTrue(Math.abs(hoog - (s.zit - 0.6)) < 0.05, s.id() + ": feet " + hoog + " above it");
                helper.assertTrue(s == KOETS ? Math.abs(achter - 0.21) < 0.02 : Math.abs(achter - 0.87) < 0.02, s.id() + ": sits " + achter + " toward the back");
                Rijdieren.poef(r);
            }
        } finally {
            Rijdieren.reset(p);
        }
        helper.succeed();
    }

    /** Real blocks: the book floats to the same height as a carpet, and has its top speed. */
    @GuhTest(template = "empty", batch = BATCH + "_zweef", timeoutTicks = 120)
    public static void zweeftAlsHetTapijt(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                sl.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 3, 2)));
        TapijtEntity boek = (TapijtEntity) maak(sl, BOEK, c), tapijt = (TapijtEntity) maak(sl, TAPIJT, c);
        sl.addFreshEntity(boek);
        sl.addFreshEntity(tapijt);
        helper.assertTrue(boek.top() == tapijt.top() && boek.rijSprong() == tapijt.rijSprong() && boek.maxUpStep() == tapijt.maxUpStep() && boek.isFlyingVehicle(), "the same numbers");
        double grond = c.y - 2;
        helper.runAfterDelay(80, () -> {
            double a = boek.getY() - grond, b = tapijt.getY() - grond;
            helper.assertTrue(Math.abs(a - b) < 0.02 && Math.abs(a - boek.doel()) < 0.1, "both hover at the same height: book " + a + ", carpet " + b + ", aim " + boek.doel());
            boek.discard();
            tapijt.discard();
            helper.succeed();
        });
    }

    /** The mice: beside the coach on the ground, behind it along a wall, gone where there is no room; and where the model draws them. */
    @GuhTest(template = "empty", batch = BATCH + "_muizen")
    public static void muizen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                sl.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 2);
                for (int y = 1; y < 4; y++) {
                    sl.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
        RijdierEntity koets = maak(sl, KOETS, c);   // (yaw 0: south, +z; its right is west)
        Muizen m = new Muizen();
        for (int i = 0; i < 10; i++) {
            m.tik(koets);
        }
        for (int i = 0; i < 2; i++) {
            Muizen.Muis x = m.muizen[i];
            helper.assertTrue(x.zicht == 1 && Math.abs(x.y - c.y) < 0.01 && Math.abs(x.x - c.x - (i == 0 ? Muizen.OPZIJ : -Muizen.OPZIJ)) < 0.02, "mouse " + i + " beside it: " + x.op(1));
            float[] p = Muizen.inModel(x.op(1), x.yaw, c, 0);
            helper.assertTrue(Math.abs(p[0] - (i == 0 ? -Muizen.OPZIJ : Muizen.OPZIJ)) < 0.02 && Math.abs(p[2] - Muizen.VOOR) < 0.02 && Math.abs(p[3]) < 0.01, "in the model");
            float[] q = Muizen.inModel(c.add(1, 0, 0), -90, c, -90);   // (east, with the coach looking east: straight ahead)
            helper.assertTrue(Math.abs(q[0]) < 1e-4 && Math.abs(q[2] - 1) < 1e-4 && Math.abs(q[3]) < 1e-4, "any yaw");
        }
        // half a step up beside it, then a wall on the left (east)
        sl.setBlock(BlockPos.containing(c.add(-Muizen.OPZIJ, 0, Muizen.VOOR)), Blocks.STONE_SLAB.defaultBlockState(), 2);
        helper.assertTrue(Math.abs(Muizen.doel(sl, c, 0, 1)[1] - c.y - 0.5) < 0.01, "on the half step");
        for (int z = -4; z <= 4; z++) {
            for (int y = 0; y < 3; y++) {
                sl.setBlock(BlockPos.containing(c.add(Muizen.OPZIJ, y, z)), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        double[] d = Muizen.doel(sl, c, 0, -1);
        helper.assertTrue(d != null && Math.abs(d[2] - (c.z - Muizen.ACHTER)) < 0.01, "a wall: it runs behind the coach");
        for (int y = 0; y < 3; y++) {
            sl.setBlock(BlockPos.containing(c.add(Muizen.ACHTER_ZIJ, y, -Muizen.ACHTER)), Blocks.STONE.defaultBlockState(), 2);
        }
        helper.assertTrue(Muizen.doel(sl, c, 0, -1) == null, "no room at all");
        for (int i = 0; i < 6; i++) {
            m.tik(koets);
        }
        helper.assertTrue(m.muizen[0].zicht <= 0 && m.muizen[1].zicht == 1, "...then it is not drawn (the other one is)");
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                for (int y = 0; y < 4; y++) {
                    sl.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        helper.succeed();
    }
}
