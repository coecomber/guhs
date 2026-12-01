package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Zoek;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Materialen.Materiaal;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepSfeer;

/**
 * Het Piep Paradijs: its gathering spots (like {@link NiemandslandHaken}). Anyone may enter without a level, but players come
 * here with a base level of 60 and up (owner, after test client 5): the crafts run from 48 to 75, with a spot at 50 or lower for every
 * activity (flower picking, fruit from the orchard, fishing in the lake, blossom honey; the cheese mill asks no level). The herbs and
 * fish are T5-T7; a spot of level 70+ now and then gives a top material, like the rest of the continent.
 * <ul>
 *   <li>The groups are {@link #ZONE} 99 in the ambacht tables only (a page of their own in the Ambachtsboek, own hive limit). Until 1.11.5
 *   it was 8; zone 8 is Het Ridderrijk now ({@link Imkeren#zoneVan} reads old hives by their group). The anchors are wereld's {@code pp_} spots ({@link PiepGebied#plek}).</li>
 *   <li>Materials: the normal ones of the spot's tier; the orchard gives {@code piepkers} instead, and some spots give a sweet extra
 *   (paradijsbloesem, parelkoi). The Paradise materials ({@link Materialen#PARADIJS}) are never on the Bestelbord, in the shops or in
 *   the 100 % of the Ambachtsboek ("sst...": shown as ??? until found).</li>
 *   <li>Every harvest is reported to the quests: {@code pp:gevist}, {@code pp:fruit}, {@code pp:geplukt}, {@code pp:honing}.</li>
 * </ul>
 */
public final class PiepHaken {
    /** The ambacht tables' number of the Paradise (NOT a Vadsrijk zone; the same as KampvuurReizen.PARADIJS). */
    public static final int ZONE = 99;

    /**
     * z9: the block of a zone in the Ambachtsboek's spots screen. Five columns x two rows: zones 1-9 in blocks 0-8, the Paradise
     * always in 9; without spots in zone 8 or 9 ({@code vijf} false) the old four columns, the Paradise in block 7.
     */
    public static int vak(int zone, boolean vijf) {
        return zone == ZONE ? vijf ? 9 : 7 : zone - 1;
    }

    public static final String PRE = "pp_", FRUIT = "pp_fruit_", KORF = "pp_korf_";
    public static final String BLOESEM = "paradijsbloesem", KERS = "piepkers", HONING = "paradijshoning", KOI = "parelkoi", KAASJE = "piepkaasje";

    /**
     * One group: id, kind, POI, spots, radius, its own level, the tier it gathers, its own main material ("" = the
     * tier's), an extra material ("" = none) and the chance on it.
     */
    public record Plek(String id, NodeSoort soort, String poi, int aantal, int straal, int level, int tier, String hoofd, String extra, double kans) {
        Zoek zoek() {
            return id.startsWith(FRUIT) ? Zoek.BOOM : soort.zoek;   // (fruit: a bush beside an orchard trunk)
        }
    }

    public static final List<Plek> PLEKKEN = List.of(
            // flowers and herbs
            new Plek("pp_pluk_bloemenvelden", NodeSoort.KRUID, "pp_bloemenvelden", 8, 40, 48, 5, "", BLOESEM, 0.40),
            new Plek("pp_pluk_heuvels", NodeSoort.KRUID, "pp_wortelholletjes", 6, 44, 52, 5, "", BLOESEM, 0.30),
            new Plek("pp_pluk_wolkenweide", NodeSoort.KRUID, "pp_wolkenweide", 6, 40, 56, 6, "", BLOESEM, 0.30),
            new Plek("pp_pluk_paddenstoelen", NodeSoort.KRUID, "pp_paddenstoelen", 5, 36, 60, 6, "", "", 0),
            new Plek("pp_pluk_vakantie", NodeSoort.KRUID, "pp_vakantiehoekje", 5, 32, 64, 7, "", BLOESEM, 0.30),
            new Plek("pp_pluk_theetuin", NodeSoort.KRUID, "pp_theetuin", 3, 16, 69, 7, "", BLOESEM, 0.50),
            new Plek("pp_pluk_bellendraak", NodeSoort.KRUID, "pp_bellendraaknest", 3, 24, 75, 7, "", "", 0),
            // fruit (drawn as the berry bush: Groep.uiterlijk)
            new Plek("pp_fruit_boomgaard", NodeSoort.KRUID, "pp_boomgaard", 7, 44, 50, 6, KERS, "", 0),
            new Plek("pp_fruit_bloesem", NodeSoort.KRUID, "pp_boomgaard", 5, 44, 66, 7, KERS, BLOESEM, 0.60),
            // fishing in the lake (and the pool under the Sluierval)
            new Plek("pp_vis_strandje", NodeSoort.VIS, "pp_anker_vis_1", 5, 34, 48, 5, "", KOI, 0.08),
            new Plek("pp_vis_oever", NodeSoort.VIS, "pp_anker_vis_5", 5, 40, 53, 6, "", KOI, 0.10),
            new Plek("pp_vis_wensboom", NodeSoort.VIS, "pp_wensboom", 5, 26, 58, 6, "", KOI, 0.15),
            new Plek("pp_vis_westoever", NodeSoort.VIS, "pp_anker_vis_6", 4, 30, 63, 7, "", KOI, 0.15),
            new Plek("pp_vis_plonsjesrots", NodeSoort.VIS, "pp_plonsjesrots", 4, 24, 68, 7, "", KOI, 0.25),
            new Plek("pp_vis_sluierval", NodeSoort.VIS, "pp_anker_sluierval", 3, 30, 74, 7, "", KOI, 0.20));

    /** A bee meadow: id, POI, spots, radius, level, honey. */
    public record Korf(String id, String poi, int aantal, int straal, int level, String honing) {
    }

    public static final List<Korf> KORVEN = List.of(
            new Korf("pp_korf_boomgaard", "pp_boomgaard", 4, 40, 50, HONING),
            new Korf("pp_korf_bloemenvelden", "pp_bloemenvelden", 4, 40, 62, HONING));

    private static boolean klaar;

    private PiepHaken() {
    }

    /** Adds the Paradise groups (once, at registration). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : PLEKKEN) {
            AmbachtPlekken.groep(p.id(), ZONE, p.poi(), p.soort(), p.tier(), p.aantal(), p.straal(), p.zoek(), AmbachtPlekken.LEEG_MIN,
                    AmbachtPlekken.LEEG_MAX);
            AmbachtPlekken.zetLevel(p.id(), p.level());
        }
        for (Korf k : KORVEN) {
            AmbachtPlekken.korfGroep(k.id(), ZONE, k.poi(), 6, k.honing(), k.aantal(), k.straal());
            AmbachtPlekken.zetLevel(k.id(), k.level());
        }
        nl.juiced.guhs.world.TikWacht.post("PiepHaken.gezien", e -> tik(e.getServer()));
    }

    @Nullable
    public static BlockPos plek(String id) {
        return PiepGebied.plek(id);
    }

    public static boolean is(Groep g) {
        return g.zone() == ZONE;
    }

    @Nullable
    static Plek van(Groep g) {
        for (Plek p : PLEKKEN) {
            if (p.id().equals(g.id())) {
                return p;
            }
        }
        return null;
    }

    /** The fruit bushes are drawn as tier 2's berry bush, whatever they gather. */
    static final int FRUIT_UITERLIJK = 2;

    // ---- found it? ---------------------------------------------------------------------------------------------------------------

    /** Has this player been in the Paradise? (the recipes, the Plekken tab: nothing shows before that) */
    public static boolean kent(ServerPlayer p) {
        return Spelers.data(p).extra("pp_ambacht").getBooleanOr("gezien", false);
    }

    public static void zetGezien(ServerPlayer p, boolean gezien) {
        Spelers.data(p).extra("pp_ambacht").putBoolean("gezien", gezien);
    }

    static void tik(MinecraftServer server) {
        if (server.getTickCount() % 40 != 29) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (PiepGebied.in(p.getX(), p.getY(), p.getZ()) && !kent(p)) {
                zetGezien(p, true);
            }
        }
    }

    // ---- harvesting ----------------------------------------------------------------------------------------------------------------

    /** The group's own main material (null: the tier's). */
    @Nullable
    static Materiaal hoofd(Groep g) {
        Plek p = van(g);
        return p == null || p.hoofd().isEmpty() ? null : Materialen.ALLE.get(p.hoofd());
    }

    /** After a harvest here ({@link Verzamelen#doeOogst}): the sweet extra and the quest event. Other groups: nothing. */
    static void oogst(ServerPlayer p, Groep g, int q, boolean zeldzaam) {
        Plek plek = van(g);
        if (plek == null) {
            return;
        }
        Materiaal x = plek.extra().isEmpty() ? null : Materialen.ALLE.get(plek.extra());
        if (x != null && (zeldzaam || p.getRandom().nextDouble() < plek.kans())) {
            MateriaalTas.geef(p, Materialen.stack(x.id(), q, 1));
            if (x.vis()) {
                p.sendSystemMessage(Component.translatable("vadsrijk.pp_ambacht.parelkoi", Component.translatable(x.naamKey())).withStyle(ChatFormatting.LIGHT_PURPLE));
                if (AmbachtData.voegToe(p, "vissen", x.id())) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.ambacht.vis.nieuw", Component.translatable(x.naamKey())).withStyle(ChatFormatting.AQUA));
                }
            }
        }
        PiepSfeer.meld(p, g.soort() == NodeSoort.VIS ? "gevist" : g.id().startsWith(FRUIT) ? "fruit" : "geplukt");
    }

    /** A hive here was emptied. */
    static void korf(ServerPlayer p, Groep g) {
        if (is(g)) {
            PiepSfeer.meld(p, "honing");
        }
    }

    // ---- the recipes ---------------------------------------------------------------------------------------------------------------

    /** Does this recipe need something that only grows in the Paradise? (hidden until found, never on the Bestelbord) */
    public static boolean recept(Recepten.Recept r) {
        for (Recepten.Ingredient i : r.in()) {
            boolean alleen = !i.opties().isEmpty();
            for (String o : i.opties()) {
                Materiaal m = Materialen.ALLE.get(o);
                alleen &= m != null && m.paradijs();
            }
            if (alleen) {
                return true;
            }
        }
        return false;
    }

    /** The Paradise materials. */
    public static List<Materiaal> materialen() {
        List<Materiaal> l = new ArrayList<>();
        for (Materiaal m : Materialen.ALLE.values()) {
            if (m.paradijs()) {
                l.add(m);
            }
        }
        return l;
    }
}
