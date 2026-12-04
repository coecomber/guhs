package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Recepten;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10, the finishing slice: the deco recipes of De Holle Berg ({@link Z10Sier}) and the rare cosmetics ({@link Z10Sierkleding}).
 * Run: {@code runGameTestServer -Pgt=Z10AfwerkSier,Z10Contract}.
 */
public class Z10AfwerkSierGameTests {
    private static final String B = "z10_afwerk_sier";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The six blocks are there; every deco recipe (level 60-80, T7) gives a stack the Post may take home. */
    @GuhTest(template = "empty", batch = B)
    public static void sier(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (String id : Z10Sier.EIGEN) {
            eis(fout, "block " + id, BuiltInRegistries.BLOCK.containsKey(Guhs.id(Z10Sier.VOOR + id)) && BuiltInRegistries.ITEM.containsKey(Guhs.id(Z10Sier.VOOR + id)));
            eis(fout, "ours: " + id, Z10Sier.is(Z10Sier.stapel(id, 1).getItem()));
        }
        eis(fout, "vispotje glows", Z10Sier.blok("vispotje").defaultBlockState().getLightEmission() >= 10);
        eis(fout, "seven recipes (the Duimkoekje is spelen's)", Z10Sier.RECEPTEN.size() == 7 && Z10Sier.RECEPTEN.containsAll(Z10Sier.EIGEN));
        java.util.Set<Integer> levels = new java.util.HashSet<>();
        for (String id : Z10Sier.RECEPTEN) {
            Recepten.Recept r = Recepten.van("post_zone10_" + id);
            eis(fout, "recipe " + id, r != null);
            if (r == null) {
                continue;
            }
            levels.add(r.level());
            eis(fout, id + ": level 60..80, T7", r.level() >= 60 && r.level() <= 80 && r.tier() == 7 && r.soort().equals("post"));
            ItemStack s = Recepten.toon(r);
            eis(fout, id + ": gives something that may go home", !s.isEmpty() && ThuisWaren.mag(s));
        }
        eis(fout, "spread over the levels", levels.size() == Z10Sier.RECEPTEN.size());
        af(helper, fout);
    }

    /** The three cosmetics are listed with their secret sources (zone 10), and the raid's / mine's flags unlock them. */
    @GuhTest(template = "empty", batch = B)
    public static void kleding(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Cosmetica.Ding hoed = Cosmetica.van(Z10Sierkleding.VINGERHOEDJE), spoor = Cosmetica.van(Z10Sierkleding.DUIMAFDRUKJES), lamp = Cosmetica.van(Z10Sierkleding.LAMP);
        eis(fout, "hat", hoed != null && hoed.soort() == Cosmetica.Soort.ACCESSOIRE && hoed.bron().equals("geheim:zone10raid_vingerhoedje"));
        eis(fout, "trail", spoor != null && spoor.soort() == Cosmetica.Soort.SPOOR && spoor.bron().equals("geheim:zone10raid_duimafdrukjes"));
        eis(fout, "aura", lamp != null && lamp.soort() == Cosmetica.Soort.AURA && lamp.bron().equals("geheim:zone10kerker_lamp"));
        for (Cosmetica.Ding d : new Cosmetica.Ding[] {hoed, spoor, lamp}) {
            eis(fout, "zone 10 behind the gate: " + d, d != null && Garderobe.zone(d) == 10 && !Garderobe.zichtbaar(d, false, 9) && Garderobe.zichtbaar(d, false, 10));
        }
        ServerPlayer p = GuhMockPlayer.of(helper);
        var gezien = Spelers.data(p).gezien;
        try {
            for (String id : List.of(Z10Sierkleding.VINGERHOEDJE, Z10Sierkleding.DUIMAFDRUKJES, Z10Sierkleding.LAMP)) {
                Kledingkast.vergeet(p, id);
            }
            Z10Sierkleding.VLAGGEN.keySet().forEach(gezien::remove);
            eis(fout, "nothing without the flags", Z10Sierkleding.check(p) == 0 && !Kledingkast.heeft(p, Z10Sierkleding.VINGERHOEDJE));
            gezien.add("zone10raid:vingerhoedje");
            gezien.add("zone10raid:duimafdrukjes");
            eis(fout, "the raid's two", Z10Sierkleding.check(p) == 2 && Kledingkast.heeft(p, Z10Sierkleding.VINGERHOEDJE)
                    && Kledingkast.heeft(p, Z10Sierkleding.DUIMAFDRUKJES) && !Kledingkast.heeft(p, Z10Sierkleding.LAMP));
            eis(fout, "only once", Z10Sierkleding.check(p) == 0);
            eis(fout, "never the lamp on the first kill", !Z10Sierkleding.lampKans(p, true, RandomSource.create(1)) && !gezien.contains(Z10Sierkleding.VLAG_LAMP));
            gezien.add(Z10Sierkleding.VLAG_LAMP);
            eis(fout, "the lamp", Z10Sierkleding.check(p) == 1 && Kledingkast.heeft(p, Z10Sierkleding.LAMP));
        } finally {
            for (String id : List.of(Z10Sierkleding.VINGERHOEDJE, Z10Sierkleding.DUIMAFDRUKJES, Z10Sierkleding.LAMP)) {
                Kledingkast.vergeet(p, id);
            }
            Z10Sierkleding.VLAGGEN.keySet().forEach(gezien::remove);
        }
        af(helper, fout);
    }

    /** The texts (both languages, no long dashes). */
    @GuhTest(template = "empty", batch = B)
    public static void teksten(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        List<String> sleutels = new ArrayList<>(List.of("vadsrijk.kleding.ding.accessoire.zone10_vingerhoedje", "vadsrijk.kleding.ding.accessoire.zone10_vingerhoedje.bron",
                "vadsrijk.kleding.ding.spoor.zone10_duimafdrukjes", "vadsrijk.kleding.ding.spoor.zone10_duimafdrukjes.bron", "vadsrijk.kleding.ding.aura.zone10_knipperlicht",
                "vadsrijk.kleding.ding.aura.zone10_knipperlicht.bron", "vadsrijk.zone10afwerking.lamp.gevonden"));
        for (String id : Z10Sier.EIGEN) {
            sleutels.add("block.guhs." + Z10Sier.VOOR + id);
            sleutels.add(Z10Sier.LORE + id);
        }
        for (String id : Z10Sier.RECEPTEN) {
            sleutels.add("vadsrijk.ambacht.recept.post_zone10_" + id);
        }
        for (String taal : List.of("nl_nl", "en_us")) {
            JsonObject t;
            try (InputStreamReader r = new InputStreamReader(Z10AfwerkSierGameTests.class.getResourceAsStream("/assets/guhs/lang/" + taal + ".json"), StandardCharsets.UTF_8)) {
                t = JsonParser.parseReader(r).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(ex);
            }
            for (String k : sleutels) {
                eis(fout, taal + ": " + k, t.has(k));
                if (t.has(k)) {
                    String v = t.get(k).getAsString();
                    eis(fout, taal + ": a long dash in " + k, v.indexOf(0x2014) < 0 && v.indexOf(0x2013) < 0);
                }
            }
        }
        af(helper, fout);
    }
}
