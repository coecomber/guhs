package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 9, slice decor: what a viewer sees follows only his own state, stays the same after logging in again, the word under the dog-ear is
 * never there without all thirteen lines, no block ever changes, and the meshes stay small. Run: {@code runGameTestServer -Pgt=Z9Decor}.
 */
public class Z9DecorGameTests {
    private static final String B = "z9_decor";
    /** The limit per decor (BOUWPLAN9 4). */
    private static final int VLAKKEN = 6000;

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static void tik(Z9DecorStand s, int n) {
        for (int i = 0; i < n; i++) {
            s.tik(k -> true);
        }
    }

    /** A viewer who just logged in with this state. */
    private static Z9DecorStand kijker(int bits) {
        Z9DecorStand s = new Z9DecorStand();
        s.begin();
        s.zet(bits);
        tik(s, 1);
        return s;
    }

    private static String beeld(Z9DecorStand s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Z9Ids.AANTAL; i++) {
            b.append(s.vleugel(i, 30, 0)).append('/').append(s.letters(i, 80)).append(' ');
        }
        return b.append(s.waaier(0, 0)).append(' ').append(s.ezelsoor(0)).append(' ').append(s.woord(0)).append(' ').append(s.beschuit(0)).toString();
    }

    @GuhTest(template = "empty", batch = B)
    public static void standPerSpeler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper), q = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        Questlog.wisAlles(q);
        List<String> fout = new ArrayList<>();
        try {
            Z9DecorStand sp = kijker(Z9Stand.van(p).slots()), sq = kijker(Z9Stand.van(q).slots());
            for (int i = 0; i < Z9Ids.AANTAL; i++) {
                eis(fout, "new player: shut " + i, sp.vleugel(i, 0, 0) == 0 && sp.letters(i, 80) == 0);
            }
            // one line: opens, then the letters come one by one; nothing for the other player
            Z9Stand.zetSlot(p, "bigguhs", true);
            sp.zet(Z9Stand.van(p).slots());
            sq.zet(Z9Stand.van(q).slots());
            sp.tik(k -> false);
            eis(fout, "waits until he is near", sp.vleugel(2, 0, 0) == 0 && sp.letters(2, 80) == 0);
            eis(fout, "starts when he is near", sp.tik(k -> k == 2) == 2);
            tik(sp, Z9DecorStand.VLEUGEL / 2);
            float half = sp.vleugel(2, 0, 0);
            eis(fout, "half way " + half, half > 0.4f && half < 0.6f && sp.letters(2, 80) == 0);
            tik(sp, Z9DecorStand.LETTERS_NA - Z9DecorStand.VLEUGEL / 2 + 10);
            eis(fout, "open + first letters " + sp.letters(2, 80), sp.vleugel(2, 0, 0) == 1 && sp.letters(2, 80) == 10);
            tik(sp, 100);
            eis(fout, "whole line", sp.letters(2, 80) == 80);
            eis(fout, "only that one", sp.vleugel(1, 0, 0) == 0 && sp.vleugel(3, 0, 0) == 0);
            eis(fout, "the other player sees nothing", beeld(sq).equals(beeld(kijker(0))));
            // logging in again: the same picture at once
            eis(fout, "login again", beeld(kijker(Z9Stand.van(p).slots())).equals(beeld(sp)));
            // a character switch (several bits at once): no show, just the picture
            sp.zet(0b1111 << 4);
            eis(fout, "switch", sp.vleugel(2, 0, 0) == 0 && sp.vleugel(4, 0, 0) == 1 && sp.letters(4, 80) == 80);
            // the fourth house
            Z9DecorStand h = kijker(0);
            eis(fout, "rusks", h.beschuit(0) == 1);
            h.zet(1 << Z9Stand.BIT_VIERDE_HUIS);
            tik(h, 40);
            eis(fout, "no rusks", h.beschuit(0) == 0);
            // the thirteenth: the last layer comes after it, the dog-ear only with its flag (or when the story plays it)
            Z9DecorStand d = kijker((1 << 13) - 2);
            eis(fout, "twelve: nothing more", !d.speel("ezelsoor") && !d.speel("alle") && d.waaier(0, 0) == 0);
            d.zet((1 << 13) - 1);
            tik(d, 3);
            eis(fout, "the fan waits", d.waaier(0, 0) == 0);
            tik(d, Z9DecorStand.LETTERS_NA + Z9DecorStand.WAAIER + 5);
            eis(fout, "the fan", d.waaier(0, 0) == 1 && d.ezelsoor(0) == 0 && d.woord(0) == 0);
            eis(fout, "the story plays it", d.speel("ezelsoor"));
            tik(d, 30);
            d.zet((1 << 13) - 1 | 1 << Z9Stand.BIT_BOEKENLEGGER);
            float nu = d.ezelsoor(0);
            eis(fout, "another bit does not fold it back " + nu, nu > 0.2f && nu < 1);
            d.zet((1 << 13) - 1 | 1 << Z9Stand.BIT_EZELSOOR);
            eis(fout, "the flag does not start it again", d.ezelsoor(0) >= nu);
            eis(fout, "no letter before it lies flat", d.woord(0) == 0);
            tik(d, Z9DecorStand.EZELSOOR + 80);
            eis(fout, "the word", d.ezelsoor(0) == 1 && d.woord(0) == 1);
            Z9DecorStand weer = kijker((1 << 13) - 1 | 1 << Z9Stand.BIT_EZELSOOR);
            eis(fout, "login with everything", weer.ezelsoor(0) == 1 && weer.woord(0) == 1 && weer.waaier(0, 0) == 1);
        } finally {
            Questlog.wisAlles(p);
            Questlog.wisAlles(q);
        }
        af(helper, fout);
    }

    /** The word under the dog-ear: not with any twelve lines, whatever flag or order; and not in a text. */
    @GuhTest(template = "empty", batch = B)
    public static void geenWoord(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        int alle = (1 << Z9Ids.AANTAL) - 1, rest = 1 << Z9Stand.BIT_EZELSOOR | 1 << Z9Stand.BIT_DOORN | 1 << Z9Stand.BIT_BOEKENLEGGER | 1 << Z9Stand.BIT_VIERDE_HUIS;
        for (int i = 0; i < Z9Ids.AANTAL; i++) {
            Z9DecorStand s = kijker(alle & ~(1 << i) | rest);
            s.speel("ezelsoor");
            s.speel("alle");
            tik(s, 400);
            eis(fout, "without " + Z9Ids.SPROOKJES.get(i), s.woord(0) == 0 && s.ezelsoor(0) == 0 && s.waaier(0, 0) == 0);
            // all thirteen and then one taken away (dev command): gone at once
            s.zet(alle | rest);
            tik(s, 400);
            eis(fout, "thirteen " + i, s.woord(0) == 1);
            s.zet(alle & ~(1 << i) | rest);
            eis(fout, "taken away " + i, s.woord(0) == 0 && s.ezelsoor(0) == 0);
        }
        eis(fout, "thirteen without the dog-ear", kijker(alle).woord(0) == 0);
        Language taal = Language.getInstance();
        for (Map.Entry<String, String> e : taal.getLanguageData().entrySet()) {
            if (e.getKey().startsWith(Z9DecorRegistry.K) && e.getValue().toLowerCase(java.util.Locale.ROOT).contains("vadsig")) {
                fout.add("the word in " + e.getKey());
            }
        }
        for (String s : Z9Ids.SPROOKJES) {
            eis(fout, "text " + s, taal.has(Z9DecorRegistry.K + "slot." + s) && !taal.getOrDefault(Z9DecorRegistry.K + "slot." + s).contains("\u2014"));
        }
        af(helper, fout);
    }

    @GuhTest(template = "empty", batch = B)
    public static void meshgrootte(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        int totaal = 0;
        for (Z9WereldPlekken.Sprookje sp : Z9WereldPlekken.SPROOKJES) {
            String naam = String.format("decor_%02d", sp.nr());
            try {
                Z9Vorm v = new Z9Vorm(naam);
                int n = v.vlakken();
                totaal += n;
                eis(fout, naam + " " + n + " faces", n > 100 && n <= VLAKKEN);
                eis(fout, naam + " wings", v.delen.stream().anyMatch(d -> d.groep() == Z9Vorm.SLOT) && v.delen.stream().filter(d -> d.groep() == Z9Vorm.ALLE).count() == 1);
                eis(fout, naam + " the last layer is not there when shut", v.delen.stream().noneMatch(d -> d.groep() == Z9Vorm.ALLE && d.toon()));
                for (Z9Vorm.Deel d : v.delen) {
                    eis(fout, naam + " " + d.naam() + " hinge", Math.hypot(d.px(), d.pz()) < 60 && d.py() > -3 && d.py() < 80);
                    eis(fout, naam + " " + d.naam() + " opens", d.groep() != Z9Vorm.SLOT || d.open() == 0 && Math.abs(d.dicht()) > 80);
                }
                palet(fout, v);
            } catch (java.io.IOException e) {
                fout.add(naam + ": " + e);
            }
        }
        eis(fout, "all thirteen " + totaal, totaal < 60000);
        for (String naam : List.of("ezelsoor", "spiegel")) {
            try {
                Z9Vorm v = new Z9Vorm(naam);
                eis(fout, naam, v.vlakken() < 3000);
                palet(fout, v);
                if (naam.equals("ezelsoor")) {
                    for (Z9Vorm.Deel d : v.delen) {
                        for (int i = 0; i < d.vox().length; i += 4) {
                            if (d.vox()[i] < 0 || d.vox()[i] >= 58 || d.vox()[i + 1] != 0 || d.vox()[i + 2] < 0 || d.vox()[i + 2] >= 58) {
                                fout.add("outside the square: " + d.naam());
                                break;
                            }
                        }
                    }
                }
            } catch (java.io.IOException e) {
                fout.add(naam + ": " + e);
            }
        }
        af(helper, fout);
    }

    private static void palet(List<String> fout, Z9Vorm v) {
        for (String s : v.palet) {
            String kaal = s.contains("[") ? s.substring(0, s.indexOf('[')) : s;
            eis(fout, v.naam + " block " + s, BuiltInRegistries.BLOCK.getKey(Z9Vorm.staat(s).getBlock()).toString().equals(kaal));
        }
    }

    /** The blocks: empty, untouchable, never changing; the actions are safe. */
    @GuhTest(template = "empty", batch = B)
    public static void blokken(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = GuhMockPlayer.of(helper);
        Questlog.wisAlles(p);
        List<String> fout = new ArrayList<>();
        BlockPos[] plek = new BlockPos[4];
        BlockState[] staat = new BlockState[4];
        int[] hoog = new int[4];
        try {
            for (int i = 0; i < 4; i++) {
                Z9DecorBlok b = Z9DecorRegistry.ALLE.get(i).get();
                plek[i] = helper.absolutePos(new BlockPos(1 + i % 2, 2, 1 + i / 2));
                hoog[i] = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, plek[i].getX(), plek[i].getZ());
                staat[i] = b.defaultBlockState();
                sl.setBlock(plek[i], staat[i], Block.UPDATE_ALL);
                String id = BuiltInRegistries.BLOCK.getKey(b).toString();
                eis(fout, id + " id", id.equals(Guhs.MODID + ":" + b.soort.id()));
                eis(fout, id + " hook", sl.getBlockEntity(plek[i]) instanceof Z9DecorBlok.Anker a && a.soort() == b.soort);
                eis(fout, id + " no collision", staat[i].getCollisionShape(sl, plek[i]).isEmpty());
                eis(fout, id + " unbreakable, no item", staat[i].getDestroySpeed(sl, plek[i]) < 0 && b.asItem() == Items.AIR);
                eis(fout, id + " shape", b.soort == Z9DecorBlok.Soort.SLOTBORD ? staat[i].getRenderShape() == RenderShape.MODEL
                        : staat[i].getRenderShape() == RenderShape.INVISIBLE && staat[i].getShape(sl, plek[i]).isEmpty());
                eis(fout, id + " never in a height map", sl.getHeight(Heightmap.Types.MOTION_BLOCKING, plek[i].getX(), plek[i].getZ()) == hoog[i]);
                eis(fout, id + " name", Language.getInstance().has(b.getDescriptionId()));
            }
            eis(fout, "13 decors, 13 x 4 boards", Z9DecorRegistry.DECOR.get().getStateDefinition().getPossibleStates().size() == 13
                    && Z9DecorRegistry.SLOTBORD.get().getStateDefinition().getPossibleStates().size() == 52);
            // everything a player can get: not one block changes
            for (String s : Z9Ids.SPROOKJES) {
                Z9Stand.zetSlot(p, s, true);
                Z9DecorRegistry.speel(p, "slot_" + s);
            }
            Z9Stand.zetEzelsoor(p, true);
            var actie = QuestMotor.ACTIES.get(Z9DecorRegistry.ACTIE);
            eis(fout, "action", actie != null);
            if (actie != null) {
                for (String s : List.of("alle", "ezelsoor", "slot_toren", "", "niets", "slot_niets")) {
                    actie.accept(p, s);
                }
            }
            eis(fout, "what can be played", Z9DecorRegistry.bestaat("alle") && Z9DecorRegistry.bestaat("slot_repel") && !Z9DecorRegistry.bestaat("slot_x") && !Z9DecorRegistry.bestaat(""));
            for (int i = 0; i < 4; i++) {
                eis(fout, "unchanged " + staat[i], sl.getBlockState(plek[i]) == staat[i]);
            }
        } finally {
            for (BlockPos b : plek) {
                if (b != null) {
                    sl.removeBlock(b, false);
                }
            }
            Questlog.wisAlles(p);
        }
        af(helper, fout);
    }
}
