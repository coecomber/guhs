package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Het Piep Paradijs (piep-wezens): every creature's files (model, textures, every animation the code plays, sound), the album (texts,
 * pictures, counting, rare ones, full), pets + mount actions, no damage ever, the residents find their home and move, caps, Plonsje,
 * the soap bubbles, no hostile creature in the basin. Run: {@code runGameTestServer -Pgt=PpWezensGameTests}.
 */
public class PpWezensGameTests {
    private static final String BATCH = "pp_wezens";

    private static JsonObject json(String pad) {
        try (InputStream in = PpWezensGameTests.class.getResourceAsStream(pad)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean bestaat(String pad) {
        return PpWezensGameTests.class.getResource("/assets/guhs/" + pad) != null;
    }

    /** Model, textures, glow masks, sounds, and every animation name the code plays (GeckoLib crashes or freezes on a missing one). */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void bestanden(GameTestHelper helper) {
        JsonObject geluiden = json("/assets/guhs/sounds.json");
        for (PpSoort s : PpSoort.values()) {
            helper.assertTrue(bestaat("geckolib/models/entity/" + s.look.model() + ".geo.json"), s + ": model");
            JsonObject a = json("/assets/guhs/geckolib/animations/entity/" + s.look.anim() + ".animation.json");
            helper.assertTrue(a != null, s + ": animations");
            List<String> nodig = new ArrayList<>(s.look.rust());
            nodig.addAll(List.of(s.look.idle(), s.look.loop(), s.look.blij(), s.look.slaap()));
            switch (s.gedrag) {
                case EENHOORN -> nodig.add("ren");
                case DRAAK -> nodig.addAll(List.of("zit", "blaas", "blaas_nest", "blij_nest", "hop"));
                case FEE -> nodig.add("vlieg");
                case PLONS -> nodig.addAll(List.of("op", "duik", "onder", "eet", "verlegen", "zwem"));
                case VOGEL -> nodig.add("animation.pluisvinkje.fly");
                default -> {
                }
            }
            for (String n : nodig) {
                helper.assertTrue(a.getAsJsonObject("animations").has(n), s + ": animation " + n);
            }
            for (String t : s.look.tex()) {
                helper.assertTrue(bestaat(t), s + ": " + t);
                helper.assertTrue(!s.gloeit() || bestaat(t.replace(".png", "_glowmask.png")), s + ": glow mask of " + t);
            }
            helper.assertTrue(s.geluid.contains(":") ? BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse(s.geluid)) : geluiden.has(s.geluid), s + ": sound " + s.geluid);
        }
        for (Huisdier h : PpWezens.huisdieren()) {
            helper.assertTrue(bestaat("geckolib/models/entity/" + h.model() + ".geo.json") && bestaat(h.textuur()) && (h.gloed() == null || bestaat(h.gloed())), h.id() + ": files");
            JsonObject a = json("/assets/guhs/geckolib/animations/entity/" + h.animatie() + ".animation.json");
            for (String n : List.of("idle", "hop", "sprong")) {
                helper.assertTrue(a != null && a.getAsJsonObject("animations").has(n), h.id() + ": animation " + n);
            }
        }
        for (int i = 0; i < 5; i++) {
            helper.assertTrue(bestaat("textures/particle/pp_bloemetje_" + i + ".png"), "flower " + i);
        }
        helper.assertTrue(bestaat("particles/pp_bloemetje.json") && bestaat("textures/vadsrijk/piep/zeepbel.png"), "particle + bubble");
        helper.succeed();
    }

    /** The album's data, texts (nl + en the same Dutch) and pictures; every species has a kind and every kind a row. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void albumData(GameTestHelper helper) {
        JsonObject nl = json("/assets/guhs/lang/nl_nl.json"), en = json("/assets/guhs/lang/en_us.json");
        helper.assertTrue(PpAlbum.TOTAAL == 24 && PpAlbum.rijen().size() == 27, "24 + 3 rare: " + PpAlbum.TOTAAL + "/" + PpAlbum.rijen().size());
        Set<String> ids = new HashSet<>();
        for (PpAlbum.Rij r : PpAlbum.rijen()) {
            PpSoort s = PpSoort.van(r.id());
            helper.assertTrue(s != null && s.zeldzaam() == r.zeldzaam() && ids.add(r.id()), r.id() + ": a kind");
            for (String k : List.of(r.naamKey(), r.hintKey(), r.weetjeKey())) {
                helper.assertTrue(nl.has(k) && en.has(k) && nl.get(k).equals(en.get(k)), "text " + k);
            }
            helper.assertTrue(bestaat(r.icoon().getPath()), "picture " + r.icoon());
        }
        for (PpSoort s : PpSoort.values()) {
            helper.assertTrue(ids.contains(s.id()), s + ": a row");
            helper.assertTrue(s.zeldzaam() || PpPlaatsen.ALLE.stream().anyMatch(t -> t.soort() == s), s + ": lives somewhere");
        }
        for (Huisdier h : PpWezens.huisdieren()) {
            for (String k : List.of(h.naamKey(), h.tekstKey(), h.bronKey(), AltijdBonus.tekstKey(h.id()))) {
                helper.assertTrue(nl.has(k), "text " + k);
            }
            helper.assertTrue(AltijdBonus.van(h.id()) != null, h.id() + ": an always-bonus");
        }
        helper.succeed();
    }

    /** Petting counts once per species; rare ones are a bonus; the mount only with a full album; the pets. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void albumEnActies(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = GuhMockPlayer.of(helper);
        PpAlbum.reset(p);
        Rijdieren.reset(p);
        Huisdieren.reset(p);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        List<PpDier> dieren = new ArrayList<>();
        List<String> nieuw = new ArrayList<>();
        java.util.function.BiConsumer<ServerPlayer, PpAlbum.Rij> luister = (s, r) -> {
            if (s == p) {
                nieuw.add(r.id());
            }
        };
        PpAlbum.NIEUW.add(luister);
        try {
            QuestMotor.ACTIES.get("pp_rijdier").accept(p, "eenhoorn");
            helper.assertFalse(Rijdieren.heeft(p, RijdierSoort.PLUISEENHOORN), "no album: no mount");
            int n = 0;
            for (PpSoort s : PpSoort.values()) {
                PpDier d = PpDier.maak(sl, s, c, 0, 0, 1f);
                helper.assertTrue(d != null && d.soort() == s && d.getType() == PpWezens.type(s), s + " spawns");
                dieren.add(d);
                for (int i = 0; i < 2; i++) {
                    d.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
                }
                helper.assertTrue(PpAlbum.heeft(p, s.id()), s + " in the album");
                n += s.zeldzaam() ? 0 : 1;
                helper.assertTrue(PpAlbum.aantal(p) == n, s + ": counts once, " + PpAlbum.aantal(p) + " of " + n);
            }
            helper.assertTrue(nieuw.size() == PpSoort.values().length, "each one new exactly once: " + nieuw.size());
            helper.assertTrue(PpAlbum.vol(p) && PpAlbum.aantalZeldzaam(p) == 3 && PpAlbum.controleer(p), "the album is full");
            QuestMotor.ACTIES.get("pp_rijdier").accept(p, "eenhoorn");
            helper.assertTrue(Rijdieren.heeft(p, RijdierSoort.PLUISEENHOORN), "full album: the mount");
            for (String a : List.of("baby_pluiseenhoorntje", "baby_bellendraakje", "glimfeetje", "mini_plonsje")) {
                QuestMotor.ACTIES.get("pp_huisdier").accept(p, a);
                helper.assertTrue(Huisdieren.heeft(p, PpWezens.HUISDIEREN.get(a)), "pp_huisdier:" + a);
            }
            QuestMotor.ACTIES.get("pp_huisdier").accept(p, "njeg");   // (unknown: only a log line)
            helper.assertTrue(Huisdieren.aantal(p) == 4, "four pets: " + Huisdieren.aantal(p));
            helper.assertTrue(Huisdieren.kies(p, "pp_draakje") && Huisdieren.actief(p) == PpWezens.PET_DRAAKJE, "a pet can walk along");
        } finally {
            PpAlbum.NIEUW.remove(luister);
            dieren.forEach(Entity::discard);
            PpAlbum.reset(p);
            Rijdieren.reset(p);
            Huisdieren.reset(p);
            p.discard();
        }
        helper.succeed();
    }

    /** Nothing here can be hurt, saved or looted; a hit only scares it. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void geenSchade(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = GuhMockPlayer.of(helper);
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        for (PpSoort s : List.of(PpSoort.MUISJE, PpSoort.PLUISEENHOORNTJE, PpSoort.BELLENDRAAKJE, PpSoort.GLIMFEETJE, PpSoort.PLONSJE)) {
            PpDier d = PpDier.maak(sl, s, c, 0, 0, 1f);
            helper.assertFalse(d.hurtServer(sl, sl.damageSources().playerAttack(p), 100), s + ": no player damage");
            helper.assertFalse(d.hurtServer(sl, sl.damageSources().lava(), 100), s + ": no lava damage");
            helper.assertTrue(!d.isRemoved() && !d.isAttackable() && d.skipAttackInteraction(p), s + ": no target, a hit does nothing");
            p.attack(d);
            helper.assertTrue(!d.isRemoved(), s + ": still there after an attack");
            helper.assertTrue(!d.getType().canSerialize(), s + ": never saved");
            d.discard();
        }
        p.discard();
        helper.succeed();
    }

    /** A meadow with a deep pond: every kind finds its home, moves about, stays near and goes again. */
    @GuhTest(template = "empty", batch = BATCH + "_thuis", timeoutTicks = 200)
    public static void thuis(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        PpBewoners.alleWeg();
        BlockPos c = helper.absolutePos(new BlockPos(1, 3, 1));
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                boolean vijver = Math.abs(x) <= 3 && Math.abs(z) <= 3;
                for (int y = -4; y <= 0; y++) {
                    sl.setBlock(c.offset(x, y, z), (vijver && y > -4 ? Blocks.WATER : y == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
                }
                for (int y = 1; y <= 7; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        sl.setBlock(c.offset(6, 0, 0), Blocks.STONE_SLAB.defaultBlockState(), 2);   // (a half step)
        helper.assertTrue(PpBewoners.vloer(sl, c.getX() + 6.5, c.getY() + 1, c.getZ() + 0.5, 1, 2) == c.getY() + 0.5, "half steps are floor");
        helper.assertTrue(Double.isNaN(PpBewoners.vloer(sl, c.getX(), c.getY() + 1, c.getZ(), 1, 2)), "water is no floor");
        Vec3 water = Vec3.atBottomCenterOf(c).add(0, 1, 0), wei = Vec3.atBottomCenterOf(c.offset(5, 1, 5)), oever = Vec3.atBottomCenterOf(c.offset(4, 1, 0));
        int n = 0;
        for (PpSoort s : PpSoort.values()) {
            Vec3 bij = s.gedrag.water() ? water : s.gedrag == PpSoort.Gedrag.OEVER ? oever : wei;
            PpBewoners.Groep g = PpBewoners.maak(sl, "test:" + s.id(), s, bij, 3, 2, 1f, false);
            helper.assertTrue(g != null && g.aantal() >= 2, s + ": a group");
            n += g.aantal();
        }
        int totaal = n;
        for (int t = 1; t <= 60; t++) {
            helper.runAfterDelay(t, () -> PpBewoners.beweegAlles(sl));
        }
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(PpBewoners.groepen().size() == PpSoort.values().length && PpBewoners.totaal() == totaal, "all there: " + PpBewoners.totaal() + " of " + totaal);
            for (PpBewoners.Groep g : PpBewoners.groepen()) {
                for (PpDier d : g.dieren()) {
                    helper.assertTrue(!d.isRemoved() && d.position().distanceTo(g.thuis()) < 16, g.soort + ": near home");
                    if (!g.soort.gedrag.water() && g.soort.gedrag != PpSoort.Gedrag.FEE && g.soort.gedrag != PpSoort.Gedrag.VLINDER) {
                        BlockPos b = BlockPos.containing(d.getX(), d.getY() + 0.55, d.getZ());
                        helper.assertTrue(sl.getFluidState(b).isEmpty() && sl.getBlockState(b).getCollisionShape(sl, b).isEmpty(), g.soort + ": not in a wall or in water");
                    }
                }
            }
            PpBewoners.alleWeg();
            helper.assertTrue(PpBewoners.groepen().isEmpty() && PpBewoners.totaal() == 0, "all gone again");
            helper.succeed();
        });
    }

    /** Plonsje: hides, comes up, eats from your hand, dives when startled; the unicorn flees; bubbles are capped and pop. */
    @GuhTest(template = "empty", batch = BATCH + "_plons", timeoutTicks = 300)
    public static void plonsje(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        PpBewoners.alleWeg();
        BlockPos c = helper.absolutePos(new BlockPos(1, 4, 1));
        for (int x = -12; x <= 12; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean water = Math.abs(z) <= 4 && Math.abs(x) <= 11;
                for (int y = -5; y <= 0; y++) {
                    sl.setBlock(c.offset(x, y, z), (water && y > -5 ? Blocks.WATER : Blocks.STONE).defaultBlockState(), 2);
                }
                for (int y = 1; y <= 4; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        ServerPlayer p = GuhMockPlayer.of(helper);
        PpBewoners.Groep g = PpBewoners.maak(sl, "test:plonsje", PpSoort.PLONSJE, Vec3.atBottomCenterOf(c.above()), 8, 1, 1f, false);
        helper.assertTrue(g != null, "Plonsje lives in deep water");
        PpBewoners.Lid l = g.leden.get(0);
        helper.assertTrue(l.d.verstopt() && !l.d.isPickable(), "hidden: no target");
        p.snapTo(c.getX() - 14.5, c.getY() + 1, c.getZ() + 0.5);   // (on the bank)
        l.t = 1;
        l.pos = new Vec3(c.getX() + 8.5, g.waterY, c.getZ() + 0.5);
        for (int t = 1; t <= 60; t++) {
            helper.runAfterDelay(t, () -> {
                PpBewoners.beweegAlles(sl);
                l.d.tick();   // (the pond reaches into chunks that do not tick entities in a test)
            });
        }
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(l.toestand != PpPlonsje.ONDER && l.d.isPickable(), "it came up (state " + l.toestand + ")");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
            helper.assertTrue(!l.d.bezig() && PpPlonsje.lekkers(p.getMainHandItem()), "ready to eat (" + l.d.anim() + ")");
            l.d.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(p.getMainHandItem().getCount() == 2 && l.d.anim().equals("1:eet"), "one bite");
            helper.assertFalse(PpAlbum.heeft(p, "plonsje"), "feeding is not petting");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            l.d.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(PpAlbum.heeft(p, "plonsje"), "petted");
            // 1.11.6: cooked food and other food of the Vadsrijk; a wrong snack while you should feed it: petted + a line with examples
            for (var e : nl.juiced.guhs.feature.vadsrijk.ambacht.Eten.ITEM.values()) {
                helper.assertTrue(PpPlonsje.lekkers(new ItemStack(e.get())), "a cooked dish: " + e.get());
            }
            for (String eet : List.of("vr_amb_piepkers", "vr_amb_piepkaasje", "vr_amb_paradijshoning", "kaas_knabbels")) {
                helper.assertTrue(PpPlonsje.lekkers(new ItemStack(BuiltInRegistries.ITEM.getValue(Guhs.id(eet)))), "eats " + eet);
            }
            helper.assertFalse(PpPlonsje.lekkers(new ItemStack(Items.STICK)) || PpPlonsje.lekkers(new ItemStack(BuiltInRegistries.ITEM.getValue(Guhs.id("vr_amb_parelkoi")))),
                    "no sticks, no friends");
            nl.juiced.guhs.feature.vadsrijk.npc.Quest q = nl.juiced.guhs.feature.vadsrijk.npc.Quests.van("pp_plonsje2");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            helper.assertFalse(PpPlonsje.lustNiet(p), "no quest: no line");
            nl.juiced.guhs.feature.vadsrijk.npc.Questlog.neemAan(p, q);
            PpAlbum.reset(p);
            helper.assertTrue(PpPlonsje.moetVoeren(p), "should feed");
            PpAlbum.vergeet(p);   // (petted a moment ago)
            l.d.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(PpAlbum.heeft(p, "plonsje") && p.getMainHandItem().getCount() == 1, "petted all the same, the stick stays");
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.npc.Questlog.doelKlaar(p, q, 1) && !nl.juiced.guhs.feature.vadsrijk.npc.Questlog.doelKlaar(p, q, 0),
                    "the petting counts, not the feeding");
            helper.assertFalse(PpPlonsje.lustNiet(p), "it already said so");
            PpPlonsje.vergeet(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertFalse(PpPlonsje.lustNiet(p), "an empty hand: only petting");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            helper.assertTrue(PpPlonsje.lustNiet(p), "a line with what it likes");
            JsonObject nlTaal = json("/assets/guhs/lang/nl_nl.json"), enTaal = json("/assets/guhs/lang/en_us.json");
            for (int i = 1; i <= PpPlonsje.LUST_REGELS; i++) {
                String k = "vadsrijk.pp_wezens.plonsje.bah." + i;
                helper.assertTrue(nlTaal.has(k) && enTaal.has(k) && nlTaal.get(k).getAsString().contains("Piepkers"), "line " + k);
            }
            helper.assertTrue(q.doelen().get(0).plek().equals("poi:pp_plonsjesrots"), "the tracker: the rock");
            while (l.d.bezig()) {
                l.d.tick();
            }
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Guhs.id("vr_amb_piepkers"))));
            l.d.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(p.getMainHandItem().isEmpty() && nl.juiced.guhs.feature.vadsrijk.npc.Questlog.allesKlaar(p, q), "fed a Piepkers: done");
            nl.juiced.guhs.feature.vadsrijk.npc.Questlog.wisAlles(p);
            l.d.skipAttackInteraction(p);
            helper.assertTrue(l.toestand == PpPlonsje.DUIK && l.d.verstopt(), "startled: it dives");
            // the unicorn runs away from a startling player, without damage
            Vec3 land = Vec3.atBottomCenterOf(c.offset(-12, 1, 0));
            PpBewoners.Groep e = PpBewoners.maak(sl, "test:eenhoorn", PpSoort.PLUISEENHOORNTJE, land, 2, 1, 1f, false);
            helper.assertTrue(e != null, "a unicorn");
            PpNieuw.vlucht(e, e.leden.get(0), p);
            helper.assertTrue(e.leden.get(0).doel.distanceTo(p.position()) > 5, "away from the player");
            // bubbles: at most MAX, a touch pops them
            int geblazen = 0;
            for (int i = 0; i < PpZeepbel.MAX + 8; i++) {
                geblazen += PpZeepbel.blaas(sl, land.add(0, 3, 0), new Vec3(1, 0, 0)) ? 1 : 0;
            }
            helper.assertTrue(geblazen == PpZeepbel.MAX && PpBewoners.bellen(sl) == PpZeepbel.MAX, "capped: " + geblazen);
            PpZeepbel b = sl.getEntitiesOfClass(PpZeepbel.class, p.getBoundingBox().inflate(30)).get(0);
            b.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(b.isRemoved() && PpBewoners.bellen(sl) == PpZeepbel.MAX - 1, "popped");
            PpBewoners.alleWeg();
            helper.assertTrue(PpBewoners.bellen(sl) == 0, "bubbles gone");
            PpAlbum.reset(p);
            p.discard();
            helper.succeed();
        });
    }

    /** Where they live: inside the basin, keys unique, far below the cap for one visitor; nothing hostile appears in the basin. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void bekken(GameTestHelper helper) {
        helper.assertTrue(PpPlaatsen.inBekken(4950, -1380) && PpPlaatsen.inBekken(4714, -1500) && PpPlaatsen.inBekken(5160, -1270), "inside the basin");
        helper.assertFalse(PpPlaatsen.inBekken(4950, -960) || PpPlaatsen.inBekken(3840, -1920) || PpPlaatsen.inBekken(0, 0), "not outside");
        Set<String> sleutels = new HashSet<>();
        int muisjes = 0, alles = 0;
        for (PpPlaatsen.Thuis t : PpPlaatsen.ALLE) {
            helper.assertTrue(sleutels.add(t.sleutel()), "unique: " + t.sleutel());
            helper.assertTrue(PpPlaatsen.inBekken(t.plek().getX(), t.plek().getZ()), t.sleutel() + ": in the basin");
            alles += t.aantal();
            muisjes += t.soort() == PpSoort.MUISJE ? t.aantal() : 0;
        }
        helper.assertTrue(PpPlaatsen.ALLE.stream().allMatch(t -> t.soort() == PpSoort.MUISJE || t.aantal() > 0) && muisjes >= 30, "mice are the main residents: " + muisjes);
        for (PpPlaatsen.Thuis t : PpPlaatsen.ALLE) {   // one visitor at any home sees at most MAX creatures
            int rond = PpPlaatsen.ALLE.stream().filter(u -> u.plek().distSqr(t.plek()) < (PpBewoners.ZIEN + 8) * (PpBewoners.ZIEN + 8)).mapToInt(PpPlaatsen.Thuis::aantal).sum();
            helper.assertTrue(rond + 12 <= PpBewoners.MAX, t.sleutel() + ": " + rond + " around");
        }
        helper.assertTrue(alles < 230, "in all: " + alles);
        ServerLevel sl = helper.getLevel();
        Entity zombie = EntityType.ZOMBIE.create(sl, EntitySpawnReason.EVENT);
        zombie.setPos(4950, 66, -1380);
        helper.assertTrue(PpWezens.weiger(zombie), "no hostile creature in the basin");
        zombie.setPos(4950, 66, -900);
        helper.assertFalse(PpWezens.weiger(zombie), "outside: not our business");
        PpDier d = PpWezens.BEWONER.get().create(sl, EntitySpawnReason.EVENT);
        d.setPos(4950, 66, -1380);
        helper.assertFalse(PpWezens.weiger(d), "the residents are welcome");
        JsonObject biome = json("/data/guhs/worldgen/biome/vadsrijk_vl_paradijs.json");
        helper.assertTrue(biome.getAsJsonObject("spawners").isEmpty(), "no natural spawns in the biome");
        helper.succeed();
    }

    /** The Pluiseenhoorn: registered like every mount, and never the best at anything. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void rijdier(GameTestHelper helper) {
        PpWezens.registreer();
        RijdierSoort s = RijdierSoort.PLUISEENHOORN;
        String id = s.id();
        helper.assertTrue(EcoSpul.soort(EcoSpul.type(s)) == s && BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_item_zadel_" + id)).isPresent(), "entity + saddle");
        JsonObject a = json("/assets/guhs/geckolib/animations/entity/vr_eco_" + id + ".animation.json");
        for (String n : List.of("idle", "hop", "ren", "sprong")) {
            helper.assertTrue(a != null && a.getAsJsonObject("animations").has(n), "animation " + n);
        }
        helper.assertTrue(bestaat("geckolib/models/entity/vr_eco_" + id + ".geo.json") && bestaat("textures/entity/vr_eco_" + id + "_glowmask.png")
                && bestaat("textures/item/vadsrijk/economie/vr_item_zadel_" + id + ".png"), "files");
        var vachten = Uiterlijk.van(s, Uiterlijk.As.VACHT);
        helper.assertTrue(vachten.size() == 4, "four coats: " + vachten.size());
        JsonObject nl = json("/assets/guhs/lang/nl_nl.json");
        for (var v : vachten) {
            helper.assertTrue(bestaat("textures/entity/vr_eco_" + id + (v.id().equals(Uiterlijk.NATUREL) ? "" : "_" + v.id()) + ".png") && nl.has("vadsrijk.rijdier.vacht." + id + "." + v.id()),
                    "coat " + v.id());
        }
        helper.assertTrue(Aankleden.SOORT_BRON.containsKey(s) && s.prijs == 0, "a source, not for sale");
        helper.assertTrue(s.snelheid(1) < RijdierSoort.PLUIMGUH.snelheid(1) && s.snelheid(1) < RijdierSoort.GUHWOLF.snelheid(1) && s.sprong(1) < RijdierSoort.KNUFFELHERT.sprong(1)
                && s.sprong(1) < RijdierSoort.DUINHUPPER.sprong(1), "not the fastest, not the highest jumper");
        helper.assertTrue(s.continentBonus() == RijdierSoort.PLUIMGUH.continentBonus(), "the continent bonus as usual");
        for (RijdierSoort.Eigenschap e : RijdierSoort.Eigenschap.values()) {
            helper.assertFalse(s.heeft(e), "no special trait: " + e);
        }
        helper.succeed();
    }

    /** Test client 5: loose mice through the whole basin (moderate, even, clustered a little), about one Blub per 8-10 mouse spots. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void lossePieps(GameTestHelper helper) {
        int muis = 0, muisjes = 0, blub = 0, meest = 0, minst = 999, metingen = 0, som = 0, dagen = 8;
        for (long dag = 0; dag < dagen; dag++) {
            for (int cx = Math.floorDiv(4600, PpLosse.CEL); cx <= 5300 / PpLosse.CEL; cx++) {
                for (int cz = Math.floorDiv(-1720, PpLosse.CEL); cz <= Math.floorDiv(-1040, PpLosse.CEL); cz++) {
                    PpLosse.Cel c = PpLosse.cel(cx, cz, dag);
                    if (c == null) {
                        continue;
                    }
                    helper.assertTrue(PpPlaatsen.inBekken(c.x(), c.z()) && !PpLosse.druk(c.x(), c.z()) && c.aantal() >= 1 && c.aantal() <= 4, c + ": in the basin, not in a busy quarter");
                    muis += c.soort() == PpSoort.MUISJE ? 1 : 0;
                    muisjes += c.soort() == PpSoort.MUISJE ? c.aantal() : 0;
                    blub += c.soort() == PpSoort.BLUB ? 1 : 0;
                }
            }
        }
        double verhouding = muis / (double) Math.max(1, blub);
        for (int x = 4760; x <= 5140; x += 20) {   // everywhere something is alive, nowhere crowded
            for (int z = -1560; z <= -1180; z += 20) {
                if (PpPlaatsen.inBekken(x, z)) {
                    int n = PpLosse.rond(x, z, PpLosse.ZIEN, 1).stream().mapToInt(PpLosse.Cel::aantal).sum();
                    meest = Math.max(meest, n);
                    minst = Math.min(minst, n);
                    som += n;
                    metingen++;
                }
            }
        }
        com.mojang.logging.LogUtils.getLogger().info("pp losse pieps: per day {} mouse spots ({} mice), {} Blub spots (1 per {}); planned round a player {}..{}, mean {} ({} places)",
                muis / dagen, muisjes / dagen, blub / dagen, String.format("%.1f", verhouding), minst, meest, som / Math.max(1, metingen), metingen);
        helper.assertTrue(verhouding > 7.5 && verhouding < 10.8, "mouse spots per Blub spot: " + verhouding);
        helper.assertTrue(minst >= 8 && meest <= 75, "round a player: " + minst + ".." + meest);
        helper.succeed();
    }

    /** They live on soft ground and stay near; timing: what a full load (the cap) costs the server per tick. */
    @GuhTest(template = "empty", batch = BATCH + "_los", timeoutTicks = 100)
    public static void lossePiepsKosten(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        PpBewoners.alleWeg();
        BlockPos c = helper.absolutePos(new BlockPos(1, 3, 1));
        for (int x = -32; x <= 32; x++) {
            for (int z = -32; z <= 32; z++) {
                sl.setBlock(c.offset(x, -1, z), Blocks.DIRT.defaultBlockState(), 2);
                sl.setBlock(c.offset(x, 0, z), (x == 0 ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
                boolean bloem = Math.floorMod(x * 7 + z * 3, 11) == 0 && x != 0;
                sl.setBlock(c.offset(x, 1, z), (bloem ? Blocks.PINK_TULIP : Blocks.AIR).defaultBlockState(), 2);
                sl.setBlock(c.offset(x, 2, z), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        helper.assertTrue(PpLosse.zacht(sl, c.getX() + 3.5, c.getY() + 1, c.getZ() + 0.5) && !PpLosse.zacht(sl, c.getX() + 0.5, c.getY() + 0.94, c.getZ() + 0.5), "grass yes, road no");
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.snapTo(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5);
        for (int i = 0; PpLosse.aantal() < PpLosse.MAX - 3; i++) {
            Vec3 v = new Vec3(c.getX() + 1.5 + (i * 13 % 25 - 12), c.getY() + 1, c.getZ() + 0.5 + (i * 29 % 25 - 12));
            PpBewoners.Groep g = PpBewoners.maakPiep(sl, "test:piep" + i, i % 10 == 0 ? PpSoort.BLUB : PpSoort.MUISJE, v, 8, 1 + i % 4);
            helper.assertTrue(g != null, "a little family");
        }
        int n = PpLosse.aantal();
        helper.assertTrue(PpBewoners.vast() == 0 && PpBewoners.totaal() == n && PpBewoners.telling().values().stream().mapToInt(Integer::intValue).sum() == n,
                "counted, apart from the homes: " + n);
        List<PpDier> dieren = PpBewoners.groepen().stream().flatMap(g -> g.dieren().stream()).toList();
        for (int warm = 0; warm < 300; warm++) {
            PpBewoners.beweegAlles(sl);
            dieren.forEach(PpDier::tick);
        }
        long t0 = System.nanoTime();
        for (int t = 0; t < 400; t++) {
            PpBewoners.beweegAlles(sl);
        }
        long t1 = System.nanoTime();
        for (int t = 0; t < 400; t++) {
            dieren.forEach(PpDier::tick);
        }
        long t2 = System.nanoTime();
        for (int t = 0; t < 400; t++) {
            PpLosse.rond(4950 + t, -1380, PpLosse.ZIEN, 1);
        }
        double denk = (t1 - t0) / 400e6, entiteit = (t2 - t1) / 400e6, zoek = (System.nanoTime() - t2) / 400e6;
        com.mojang.logging.LogUtils.getLogger().info("pp losse pieps timing: {} creatures in {} groups: thinking {} ms/tick, entity tick {} ms/tick, cell search {} ms per player per 40 ticks",
                n, PpBewoners.groepen().size(), String.format("%.4f", denk), String.format("%.4f", entiteit), String.format("%.4f", zoek));
        helper.assertTrue(denk + entiteit < 4, "cheap: " + denk + " + " + entiteit + " ms a tick");
        int op = 0;
        for (PpBewoners.Groep g : PpBewoners.groepen()) {
            for (PpDier d : g.dieren()) {
                helper.assertTrue(d.position().distanceTo(g.thuis()) < 20 && Math.abs(d.getY() - c.getY() - 1) < 0.2, "near home, on the ground: " + d.position() + " home " + g.thuis());
                op += d.position().distanceToSqr(g.thuis()) > 0.04 ? 1 : 0;
            }
        }
        helper.assertTrue(op > n / 3, "they wander: " + op + " of " + n);
        PpBewoners.alleWeg();
        helper.assertTrue(PpLosse.aantal() == 0 && dieren.stream().allMatch(PpDier::isRemoved), "cleanup");
        p.discard();
        helper.succeed();
    }
}
