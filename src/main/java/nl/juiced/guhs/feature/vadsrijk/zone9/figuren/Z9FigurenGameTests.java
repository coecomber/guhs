package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Zone 9, slice figuren. Run: {@code runGameTestServer -Pgt=Z9Figuren}. */
public class Z9FigurenGameTests {
    private static final String B = "z9_figuren";
    /** The 64 npc ids of VERHAAL9 11 / Z9_IDS 9 (without z9_). */
    private static final List<String> IDS = List.of("kantlijn", "voetnoot", "zetfout", "garen", "leeslamp", "kolom", "hoofdletter", "vlechtje", "optijd", "huurder", "geeuw",
            "wekker", "doornguhsje", "wafel", "peperkoek", "kaas", "wolf", "guhbin", "kleinejan", "tukje", "guhcinderella", "schoenlepel", "poef", "truffel", "roodguhpje",
            "wolfbed", "stamppot", "kiek", "sneeuwguhtje", "nat", "natter", "natst", "plons", "spetter", "drup", "handdoek", "spiegel", "kijkmij", "kikkerblub", "stuiter",
            "hein", "lelijk", "kwaak", "koor", "reiger", "guheizer", "sleep", "niks", "noppes", "zegthet", "alice", "haas", "hoedenguh", "grijnsguh", "hartenguhgin",
            "remise", "pietje", "gelaarsd", "markies", "grootspraak", "links", "repelguhtje", "vlasje", "nogmeer");
    /** Too tall for a door of two (VERHAAL9 13 and the sheets): they stand outside or in high halls. */
    private static final Set<String> HOOG = Set.of("wolf", "kleinejan", "wolfbed", "kijkmij", "kikkerblub", "stuiter", "reiger", "guheizer", "hoedenguh", "hartenguhgin",
            "grootspraak");

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static JsonObject json(String pad) {
        try (InputStream in = Z9FigurenGameTests.class.getResourceAsStream("/assets/guhs/" + pad)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            return null;
        }
    }

    /** Model, animations and texture of one thing: all there, the animated bones exist, the texture is the size the model says (or a multiple). */
    private static void model(List<String> fout, String map, String model, String textuur, boolean breed, List<String> anim) {
        JsonObject geo = json("geckolib/models/" + map + "/" + model + ".geo.json"), an = json("geckolib/animations/" + map + "/" + model + ".animation.json");
        if (geo == null || an == null) {
            fout.add(model + ": no model or no animations");
            return;
        }
        JsonObject g = geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        Set<String> bones = new HashSet<>();
        for (JsonElement b : g.getAsJsonArray("bones")) {
            JsonObject o = b.getAsJsonObject();
            if (o.has("parent") && !bones.contains(o.get("parent").getAsString())) {
                fout.add(model + ": bone " + o.get("name") + " before its parent");
            }
            if (!bones.add(o.get("name").getAsString())) {
                fout.add(model + ": bone twice " + o.get("name"));
            }
        }
        JsonObject anims = an.getAsJsonObject("animations");
        for (String a : anim) {
            if (!anims.has(a)) {
                fout.add(model + ": no animation " + a);
            }
        }
        for (Map.Entry<String, JsonElement> e : anims.entrySet()) {
            for (String b : e.getValue().getAsJsonObject().getAsJsonObject("bones").keySet()) {
                if (!bones.contains(b)) {
                    fout.add(model + ": animation " + e.getKey() + " moves " + b);
                }
            }
        }
        try (InputStream in = Z9FigurenGameTests.class.getResourceAsStream("/assets/guhs/textures/entity/" + textuur + ".png")) {
            BufferedImage img = in == null ? null : ImageIO.read(in);
            if (img == null) {
                fout.add(textuur + ": no texture");
                return;
            }
            JsonObject d = g.getAsJsonObject("description");
            double w = d.get("texture_width").getAsDouble(), h = d.get("texture_height").getAsDouble();
            if (Math.abs(img.getWidth() / w - img.getHeight() / h) > 1e-6 || img.getWidth() / w != Math.floor(img.getWidth() / w)) {
                fout.add(textuur + ": " + img.getWidth() + "x" + img.getHeight() + " for a model of " + w + "x" + h);
            }
            if (breed && img.getWidth() > 512) {
                fout.add(textuur + ": wider than 512");
            }
        } catch (IOException e) {
            fout.add(textuur + ": " + e);
        }
    }

    @GuhTest(template = "empty", batch = B)
    public static void alleIds(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        if (IDS.size() != 64 || new HashSet<>(IDS).size() != 64) {
            fout.add("the list itself: " + IDS.size());
        }
        for (String id : IDS) {
            if (!Z9Figuren.SOORTEN.containsKey(id)) {
                fout.add("no figure " + id);
            } else if (Npcs.type("z9_" + id) != Z9Figuren.TYPES.get(id).get()) {
                fout.add("npc z9_" + id + " has another type");
            }
        }
        for (String id : Z9Figuren.SOORTEN.keySet()) {
            if (!IDS.contains(id)) {
                fout.add("figure without npc: " + id);
            }
        }
        if (Npcs.type("z9_slip") != Z9Figuren.type("sleep")) {
            fout.add("Slip is not the second page");
        }
        if (Z9Figuren.type("z9_bestaat_niet") != null || Z9Figuren.type("z9_vlechtje") != Z9Figuren.type("vlechtje")) {
            fout.add("type()");
        }
        af(helper, fout);
    }

    @GuhTest(template = "empty", batch = B)
    public static void modellen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Language taal = Language.getInstance();
        for (String id : Z9Figuren.SOORTEN.keySet()) {
            model(fout, "entity", "vr_z9_npc_" + (Z9Figuren.BLUBS.contains(id) ? "blub" : id), "vr_z9_npc_" + id, true, List.of("idle", "walk", "blij", "praat"));
            if (!taal.has("entity.guhs.vr_z9_npc_" + id)) {
                fout.add("no name " + id);
            }
        }
        for (String d : Z9Figuur.deeltjes()) {
            if (!BuiltInRegistries.PARTICLE_TYPE.containsKey(Guhs.id(d))) {
                fout.add("no particle " + d);
            }
        }
        af(helper, fout);
    }

    /** What changes per viewer exists in the model, and the tale exists. */
    @GuhTest(template = "empty", batch = B)
    public static void wissels(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Map.Entry<String, Z9Wissels.Wissel> e : Z9Wissels.ALLE.entrySet()) {
            if (!Z9Ids.SPROOKJES.contains(e.getValue().sprookje())) {
                fout.add(e.getKey() + ": no tale " + e.getValue().sprookje());
            }
            JsonObject geo = json("geckolib/models/entity/vr_z9_npc_" + e.getKey() + ".geo.json");
            Set<String> bones = new HashSet<>();
            if (geo != null) {
                geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones").forEach(b -> bones.add(b.getAsJsonObject().get("name").getAsString()));
            }
            for (List<String> l : List.of(e.getValue().voor(), e.getValue().na())) {
                for (String b : l) {
                    if (!bones.contains(b)) {
                        fout.add(e.getKey() + ": no bone " + b);
                    }
                }
            }
        }
        JsonObject blub = json("geckolib/models/entity/vr_z9_npc_blub.geo.json");
        String s = blub == null ? "" : blub.toString();
        for (String b : Z9Figuren.BLUBS) {
            if (!s.contains("\"v_" + b + "\"")) {
                fout.add("no bone for Blub " + b);
            }
        }
        af(helper, fout);
    }

    /** Every figure spawns as the NPC it is, has its size, fits a door of two unless it is one of the tall ones, and is never saved. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void spawnt(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        BlockPos p = helper.absolutePos(new BlockPos(1, 2, 1));
        for (String id : IDS) {
            Z9Figuur f = Z9Figuren.type(id).create(helper.getLevel(), EntitySpawnReason.EVENT);
            if (f == null) {
                fout.add(id + ": not made");
                continue;
            }
            Z9Figuren.Maat m = Z9Figuren.maat("z9_" + id);
            f.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            f.stelIn(new NpcDef("z9_" + id, p, 0f, GuhVariant.NORMAL, List.of(), NpcDef.Gedrag.STAAN, null, 1f));
            if (Math.abs(f.getBbHeight() - m.hoog()) > 0.01 || Math.abs(f.getBbWidth() - m.breed()) > 0.01) {
                fout.add(id + ": " + f.getBbWidth() + " x " + f.getBbHeight() + " instead of " + m);
            }
            if (!HOOG.contains(id) && f.getBbHeight() > 1.96f) {
                fout.add(id + ": " + f.getBbHeight() + " high, does not fit a door");
            }
            if (m.top() < 0.8f || m.top() > 5.5f || m.schaal() < 0.5f || m.schaal() > 1.8f) {
                fout.add(id + ": odd size " + m);
            }
            if (f.shouldBeSaved() || !f.soort().equals(id) || !f.npcId().equals("z9_" + id)) {
                fout.add(id + ": saved, or somebody else");
            }
            f.discard();
        }
        // a bigger one (Alice): the size of the NpcDef still counts
        Z9Figuur alice = Z9Figuren.type("alice").create(helper.getLevel(), EntitySpawnReason.EVENT);
        alice.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        alice.stelIn(new NpcDef("z9_alice", p, 0f, GuhVariant.NORMAL, List.of(), NpcDef.Gedrag.STAAN, null, 1.5f));
        alice.refreshDimensions();
        if (alice.getBbHeight() < 2.4f) {
            fout.add("a big Alice is not big: " + alice.getBbHeight());
        }
        alice.discard();
        af(helper, fout);
    }

    /** Who sees whom: one "no" hides it for that player. */
    @GuhTest(template = "empty", batch = B)
    public static void zicht(GameTestHelper helper) {
        // (z9-verhaal: not the wolf, the story hides him until his quest is done)
        List<String> fout = new ArrayList<>();
        ServerPlayer p = GuhMockPlayer.of(helper);
        Z9Figuur f = Z9Figuren.type("alice").create(helper.getLevel(), EntitySpawnReason.EVENT);
        Vec3 w = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        f.snapTo(w.x, w.y, w.z);
        f.stelIn(new NpcDef("z9_alice", BlockPos.containing(w), 0f, GuhVariant.NORMAL, List.of(), NpcDef.Gedrag.STAAN, null, 1f));
        boolean eerst = f.broadcastToPlayer(p);
        java.util.function.BiPredicate<ServerPlayer, String> nee = (q, id) -> !id.equals("z9_alice");
        Z9Figuren.ZICHT.add(nee);
        boolean dan = f.broadcastToPlayer(p);
        Z9Figuren.ZICHT.remove(nee);
        if (!eerst || dan) {
            fout.add("seen " + eerst + ", then " + dan);
        }
        f.discard();
        af(helper, fout);
    }

    @GuhTest(template = "empty", batch = B)
    public static void losseModellen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Language taal = Language.getInstance();
        BlockPos p = new BlockPos(1, 2, 1);
        for (String id : Z9Dingen.SOORTEN.keySet()) {
            model(fout, "block", "vr_z9_ding_" + id, "vr_z9_ding_" + id, true, List.of("idle"));
            if (!taal.has("block.guhs.vr_z9_ding_" + id)) {
                fout.add("no name " + id);
            }
            if (json("blockstates/vr_z9_ding_" + id + ".json") == null) {
                fout.add("no block state " + id);
            }
            BlockState s = Z9Dingen.BLOKKEN.get(id).get().defaultBlockState().setValue(Z9Ding.DRAAI, 5);
            helper.setBlock(p, s);
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(p)) instanceof Z9DingBlockEntity be) || !be.soort().equals(id) || be.draai() != 112.5f) {
                fout.add(id + ": no block entity of its own");
            }
            if (!s.getCollisionShape(helper.getLevel(), helper.absolutePos(p)).isEmpty() || !s.getShape(helper.getLevel(), helper.absolutePos(p)).isEmpty()) {
                fout.add(id + ": in the way");
            }
        }
        if (Z9Dingen.SOORTEN.size() < 50) {
            fout.add("only " + Z9Dingen.SOORTEN.size() + " loose models");
        }
        af(helper, fout);
    }
}
