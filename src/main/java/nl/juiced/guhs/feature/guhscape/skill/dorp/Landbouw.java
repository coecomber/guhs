package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Landbouw (first tier, lv 1-40): moestuin / bloem / kruid patches, per player in a shared place (MECHANIEK 4.6, SKILLS 19).
 * <ul>
 *   <li>A patch starts overgrown (3 weeds). "Harken" (a hark in the bag) takes off one weed per 3 ticks (+ onkruid, XP).</li>
 *   <li>"Planten" (a plantschepje + seeds: 3 for a moestuin, 1 otherwise) puts the best crop you may grow in it; "Bemesten" adds
 *   (super)compost; "Water-geven" (gieter) keeps the next growth step free of disease.</li>
 *   <li>Growth goes on <b>world time</b>: one step every 5 minutes ({@link #SLOT_TICKS} server ticks of the overworld clock), also
 *   while you are away or in the survival world (worked out lazily from the stored slot, see {@link #bij}).</li>
 *   <li>Disease may strike on a growth step (chance scaled to the number of steps, halved by compost, none when watered or, for a
 *   moestuin, when your own goudsbloem stands grown in the flower patch); diseased + another step = dead. "Snoeien" (snoeischaar)
 *   cures, "Opruimen" clears a dead plant.</li>
 *   <li>"Oogsten": one item per 2 ticks; each pick rolls MECHANIEK 4.1 to keep a harvest life (3 + compost).</li>
 *   <li>The compost bin: 15 onkruid or crops in ("Vullen"), it rots for 2 steps, then "Leeghalen" with buckets.</li>
 * </ul>
 * All of it per player in {@link DorpSpelerData}; the client draws your own crops ({@code client.DorpClient}).
 */
public final class Landbouw {
    /** One growth step = 5 minutes of world time (MECHANIEK 4.6: every 500 game ticks). */
    public static final long SLOT_TICKS = 500L * 12L;
    public static final int MAX_ONKRUID = 3, BAK_VOL = 15, BAK_ROT = 2;
    public static final int HARK_TICKS = 3, PLANT_TICKS = 3, OOGST_TICKS = 2, KLUS_TICKS = 3;

    public enum VakSoort { MOESTUIN, BLOEM, KRUID }

    /**
     * The crops of the first tier (SKILLS 19; herbs: SKILLS 16 "Ook Landbouw-lv"). {@code stappen} = growth steps of 5 minutes;
     * laag/hoog = the chance (in 256ths) to KEEP a harvest life per pick (0 = picked once, the flower).
     */
    public enum Gewas {
        AARDAPPEL("aardappel", VakSoort.MOESTUIN, 1, 3, 8, 9, 8, 101, 180),
        GOUDSBLOEM("goudsbloem", VakSoort.BLOEM, 2, 1, 8.5, 47, 4, 0, 0),
        UI("ui", VakSoort.MOESTUIN, 5, 3, 9.5, 10.5, 8, 101, 180),
        KOOL("kool", VakSoort.MOESTUIN, 7, 3, 10, 11.5, 8, 101, 180),
        BERMKRUID("bermkruid", VakSoort.KRUID, 9, 1, 11, 12.5, 16, 25, 80),
        VLAS("vlas", VakSoort.MOESTUIN, 10, 3, 12, 13, 10, 101, 180),
        TOMAAT("tomaat", VakSoort.MOESTUIN, 12, 3, 12.5, 14, 10, 101, 180),
        KNABBELBLAD("knabbelblad", VakSoort.KRUID, 14, 1, 13.5, 15, 16, 25, 80),
        MOERASMUNT("moerasmunt", VakSoort.KRUID, 19, 1, 16, 18, 16, 25, 80),
        MAIS("mais", VakSoort.MOESTUIN, 20, 3, 17, 19, 12, 101, 180),
        VADSBLAD("vadsblad", VakSoort.KRUID, 26, 1, 21.5, 24, 16, 25, 80),
        AARDBEI("aardbei", VakSoort.MOESTUIN, 31, 3, 26, 29, 12, 101, 180),
        ROZENKRUID("rozenkruid", VakSoort.KRUID, 32, 1, 27, 30.5, 16, 25, 80),
        KLAVERHART("klaverhart", VakSoort.KRUID, 38, 1, 34, 38.5, 16, 25, 80);

        public final String id;
        public final VakSoort vak;
        public final int level, zaden, stappen, laag, hoog;
        public final double plantXp, oogstXp;

        Gewas(String id, VakSoort vak, int level, int zaden, double plantXp, double oogstXp, int stappen, int laag, int hoog) {
            this.id = id;
            this.vak = vak;
            this.level = level;
            this.zaden = zaden;
            this.plantXp = plantXp;
            this.oogstXp = oogstXp;
            this.stappen = stappen;
            this.laag = laag;
            this.hoog = hoog;
        }

        public String zaadId() {
            return "gs_zaad_" + id;
        }

        /** What a pick gives: the crop, or for a herb its dirty leaf. */
        public String oogstId() {
            return vak == VakSoort.KRUID ? "gs_vuil_" + id : "gs_" + id;
        }

        public String naamSleutel() {
            return "gui.guhs.guhscape.dorp.gewas." + id;
        }

        /** Disease chance per growth step: like four OSRS stages of 1/8 spread over the steps; compost halves, super quarters. */
        double ziekKans(int compost) {
            return 0.125 * 4.0 / stappen / (compost == 2 ? 4 : compost == 1 ? 2 : 1);
        }

        @Nullable
        public static Gewas van(String id) {
            for (Gewas g : values()) {
                if (g.id.equals(id)) {
                    return g;
                }
            }
            return null;
        }
    }

    /** The state of one patch of one player. */
    public static final class Vak {
        public String gewas = "";
        public int onkruid = MAX_ONKRUID;
        public int stap, levens, compost, waterStap = -1, leegTeller;
        public boolean ziek, dood;
        /** The last growth slot worked out (-1: never). */
        public long slot = -1;

        @Nullable
        public Gewas gewas() {
            return gewas.isEmpty() ? null : Gewas.van(gewas);
        }

        public boolean leeg() {
            return gewas.isEmpty();
        }

        public boolean klaar() {
            Gewas g = gewas();
            return g != null && !dood && !ziek && stap >= g.stappen && levens > 0;
        }

        void maakLeeg() {
            gewas = "";
            onkruid = 0;
            stap = levens = compost = leegTeller = 0;
            waterStap = -1;
            ziek = dood = false;
        }
    }

    /** One player's compost bin. */
    public static final class Bak {
        public int aantal, klaar;
        public boolean superC = true;
        /** The slot it was closed (-1 = open). */
        public long dicht = -1;
    }

    private Landbouw() {
    }

    /** The lowest level a patch of this kind takes (for the tooltip). */
    static int laagsteLevel(DorpPlekken.Soort s) {
        int lv = 99;
        for (Gewas g : Gewas.values()) {
            if (g.vak.name().equals(s.name())) {
                lv = Math.min(lv, g.level);
            }
        }
        return lv;
    }

    static VakSoort vakSoort(DorpPlekken.Plek p) {
        return VakSoort.valueOf(p.soort.name());
    }

    // =====================================================================================================================
    // time
    // =====================================================================================================================

    /** The growth slot now for this player (world clock + the dev fast-forward). */
    public static long slot(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        long t = s == null ? 0 : s.overworld().getGameTime();
        return t / SLOT_TICKS + DorpSpelerData.van(p).extraSlots;
    }

    /** Works out every patch and the bins of this player up to now. */
    public static void bij(ServerPlayer p) {
        DorpSpelerData d = DorpSpelerData.van(p);
        long nu = slot(p);
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (pl.soort.isVak()) {
                bij(d.vak(pl.id), nu, beschermd(d, pl), p.getUUID().getLeastSignificantBits() ^ pl.id.hashCode());
            } else if (pl.soort == DorpPlekken.Soort.COMPOSTBAK) {
                Bak b = d.bak(pl.id);
                if (b.dicht >= 0 && nu >= b.dicht + BAK_ROT && b.klaar == 0) {
                    b.klaar = b.aantal;
                }
            }
        }
    }

    /** A moestuin is protected when the same player's flower patch of that place holds a grown goudsbloem. */
    private static boolean beschermd(DorpSpelerData d, DorpPlekken.Plek pl) {
        if (pl.soort != DorpPlekken.Soort.MOESTUIN) {
            return false;
        }
        Vak bloem = d.vakOfNull(pl.plaats.name().toLowerCase() + "_bloem");
        return bloem != null && "goudsbloem".equals(bloem.gewas) && bloem.klaar();
    }

    /** The lazy growth: every slot since {@code v.slot} is one step (weeds on an empty patch: one per two steps). */
    static void bij(Vak v, long nu, boolean beschermd, long zaad) {
        if (v.slot < 0 || nu < v.slot) {
            v.slot = nu;
            return;
        }
        Gewas g = v.gewas();
        for (long s = v.slot + 1; s <= nu; s++) {
            if (g == null) {
                if (v.onkruid < MAX_ONKRUID && ++v.leegTeller % 2 == 0) {
                    v.onkruid++;
                }
                continue;
            }
            if (v.dood || v.stap >= g.stappen) {
                break;
            }
            if (v.ziek) {
                v.dood = true;
                break;
            }
            v.stap++;
            if (v.stap >= g.stappen) {
                v.levens = g.vak == VakSoort.BLOEM ? 1 : 3 + v.compost;
                break;
            }
            if (!beschermd && v.waterStap != v.stap && RandomSource.create(zaad * 31 + s).nextDouble() < g.ziekKans(v.compost)) {
                v.ziek = true;
            }
        }
        v.slot = nu;
    }

    /** The visual stage of a growing crop, 0..max. */
    public static int stadium(Vak v, int max) {
        Gewas g = v.gewas();
        if (g == null) {
            return 0;
        }
        return Math.min(max, v.stap * max / g.stappen);
    }

    // =====================================================================================================================
    // the patch actions (logic; the walking is DorpActies)
    // =====================================================================================================================

    /** Which line the menu shows first for this patch (same order as the client's lines). */
    public enum Klus { HARKEN, PLANTEN, BEMESTEN, WATER, SNOEIEN, OOGSTEN, OPRUIMEN, BEKIJKEN }

    static boolean heeft(ServerPlayer p, String id) {
        return GsInventaris.aantal(p, DorpItems.eigen(id)) > 0;
    }

    static int lv(ServerPlayer p) {
        return GsBoosts.effectief(p, GsSkill.LANDBOUW);
    }

    /** One rake stroke. false = stop (done, no rake). */
    public static boolean harkStap(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        if (!v.leeg() || v.onkruid <= 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_onkruid");
            return false;
        }
        if (!heeft(p, "gs_hark")) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_hark");
            return false;
        }
        v.onkruid--;
        v.leegTeller = 0;
        if (GsInventaris.heeftRuimte(p)) {
            GsInventaris.voegToe(p, DorpItems.stapel("gs_onkruid", 1));
        }
        GsSkills.geefXp(p, GsSkill.LANDBOUW, 4);
        swing(p, pl);
        DorpFeature.syncVakken(p);
        if (v.onkruid == 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geharkt");
            return false;
        }
        return true;
    }

    /** The best crop you may plant here with the seeds you carry (highest level first), or null. */
    @Nullable
    public static Gewas besteZaad(ServerPlayer p, DorpPlekken.Plek pl) {
        Gewas best = null;
        for (Gewas g : Gewas.values()) {
            if (g.vak == vakSoort(pl) && lv(p) >= g.level && GsInventaris.aantal(p, DorpItems.eigen(g.zaadId())) >= g.zaden
                    && (best == null || g.level > best.level)) {
                best = g;
            }
        }
        return best;
    }

    /** Plants {@code g} (null: the best seed you carry). Checks everything and says why not. */
    public static boolean plant(ServerPlayer p, DorpPlekken.Plek pl, @Nullable Gewas g) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        if (!v.leeg()) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.al_bezet");
            return false;
        }
        if (v.onkruid > 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.eerst_harken");
            return false;
        }
        if (!heeft(p, "gs_plantschepje")) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_schepje");
            return false;
        }
        if (g == null) {
            g = besteZaad(p, pl);
            if (g == null) {
                GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_zaad." + vakSoort(pl).name().toLowerCase());
                return false;
            }
        }
        if (g.vak != vakSoort(pl)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.verkeerd_vak");
            return false;
        }
        if (lv(p) < g.level) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.landbouw.te_laag", g.level, Component.translatable(g.naamSleutel())));
            return false;
        }
        if (!GsInventaris.verwijder(p, DorpItems.eigen(g.zaadId()), g.zaden)) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.landbouw.te_weinig_zaad", g.zaden));
            return false;
        }
        v.gewas = g.id;
        v.stap = 0;
        v.ziek = v.dood = false;
        v.waterStap = -1;
        v.slot = slot(p);
        GsSkills.geefXp(p, GsSkill.LANDBOUW, g.plantXp);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.landbouw.geplant", Component.translatable(g.naamSleutel())));
        swing(p, pl);
        DorpFeature.syncVakken(p);
        return true;
    }

    /** (Super)compost on an empty or just planted patch. */
    public static boolean bemest(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        if (v.compost > 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.al_bemest");
            return false;
        }
        if (v.klaar() || v.dood || v.onkruid > 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.niet_bemesten");
            return false;
        }
        boolean superC = heeft(p, "gs_supercompost");
        String id = superC ? "gs_supercompost" : "gs_compost";
        if (!superC && !heeft(p, "gs_compost")) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_compost");
            return false;
        }
        GsInventaris.verwijder(p, DorpItems.eigen(id), 1);
        GsInventaris.voegToe(p, new ItemStack(emmer()));
        v.compost = superC ? 2 : 1;
        GsSkills.geefXp(p, GsSkill.LANDBOUW, superC ? 26 : 18);
        GsBericht.stuur(p, superC ? "gui.guhs.guhscape.dorp.landbouw.bemest_super" : "gui.guhs.guhscape.dorp.landbouw.bemest");
        swing(p, pl);
        DorpFeature.syncVakken(p);
        return true;
    }

    public static boolean water(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        Gewas g = v.gewas();
        if (g == null || v.dood || v.ziek || v.stap >= g.stappen || g.vak == VakSoort.KRUID) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_water_nodig");
            return false;
        }
        if (!heeft(p, "gs_gieter")) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_gieter");
            return false;
        }
        v.waterStap = v.stap + 1;
        GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.water");
        p.level().playSound(null, pl.anker, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.5f, 1.4f);
        swing(p, pl);
        return true;
    }

    public static boolean snoei(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        if (!v.ziek || v.dood) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.niet_ziek");
            return false;
        }
        if (!heeft(p, "gs_snoeischaar")) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.geen_snoeischaar");
            return false;
        }
        v.ziek = false;
        GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.gesnoeid");
        swing(p, pl);
        DorpFeature.syncVakken(p);
        return true;
    }

    public static boolean ruimOp(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        if (!v.dood) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.niet_dood");
            return false;
        }
        v.maakLeeg();
        GsSkills.geefXp(p, GsSkill.LANDBOUW, 2);
        GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.opgeruimd");
        swing(p, pl);
        DorpFeature.syncVakken(p);
        return true;
    }

    /** One pick. false = stop (empty patch, full bag). */
    public static boolean oogstStap(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        Gewas g = v.gewas();
        if (g == null || !v.klaar()) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.niks_te_oogsten");
            return false;
        }
        if (!GsInventaris.voegToe(p, DorpItems.stapel(g.oogstId(), 1))) {
            return false;
        }
        GsSkills.geefXp(p, GsSkill.LANDBOUW, g.oogstXp);
        swing(p, pl);
        boolean houd = g.laag > 0 && p.getRandom().nextDouble() < DorpKans.kans(g.laag, g.hoog, lv(p));
        if (!houd) {
            v.levens--;
        }
        if (v.levens <= 0) {
            v.maakLeeg();
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.landbouw.leeg_geoogst");
            DorpFeature.syncVakken(p);
            return false;
        }
        return GsInventaris.heeftRuimte(p);
    }

    /** "Bekijken": what is in it. */
    public static void bekijk(ServerPlayer p, DorpPlekken.Plek pl) {
        Vak v = DorpSpelerData.van(p).vak(pl.id);
        Gewas g = v.gewas();
        String k = "gui.guhs.guhscape.dorp.landbouw.staat.";
        if (g == null) {
            GsBericht.stuur(p, Component.translatable(k + (v.onkruid > 0 ? "onkruid" : "leeg"), v.onkruid));
        } else if (v.dood) {
            GsBericht.stuur(p, Component.translatable(k + "dood", Component.translatable(g.naamSleutel())));
        } else if (v.ziek) {
            GsBericht.stuur(p, Component.translatable(k + "ziek", Component.translatable(g.naamSleutel())));
        } else if (v.stap >= g.stappen) {
            GsBericht.stuur(p, Component.translatable(k + "klaar", Component.translatable(g.naamSleutel())));
        } else {
            GsBericht.stuur(p, Component.translatable(k + "groeit", Component.translatable(g.naamSleutel()), v.stap * 100 / g.stappen));
        }
        if (v.compost > 0) {
            GsBericht.stuur(p, v.compost == 2 ? "gui.guhs.guhscape.dorp.landbouw.staat.super" : "gui.guhs.guhscape.dorp.landbouw.staat.compost");
        }
    }

    // ---- the compost bin ------------------------------------------------------------------------------------------------

    static boolean composteerbaar(ItemStack s) {
        if (DorpItems.is(s, "gs_onkruid")) {
            return true;
        }
        for (Gewas g : Gewas.values()) {
            if (g.vak == VakSoort.MOESTUIN && DorpItems.is(s, g.oogstId())) {
                return true;
            }
        }
        return false;
    }

    /** One item into the bin. false = stop (full, nothing left, not open). */
    public static boolean vulStap(ServerPlayer p, DorpPlekken.Plek pl) {
        Bak b = DorpSpelerData.van(p).bak(pl.id);
        if (b.dicht >= 0) {
            GsBericht.stuur(p, b.klaar > 0 ? "gui.guhs.guhscape.dorp.compost.eerst_leeg" : "gui.guhs.guhscape.dorp.compost.rot");
            return false;
        }
        int vak = -1;
        List<ItemStack> l = GsInventaris.vakken(p);
        for (int i = l.size() - 1; i >= 0; i--) {
            if (composteerbaar(l.get(i))) {
                vak = i;
                break;
            }
        }
        if (vak < 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.compost.niks");
            return false;
        }
        ItemStack in = GsInventaris.neemUit(p, vak, 1);
        if (DorpItems.is(in, "gs_onkruid")) {
            b.superC = false;
        }
        b.aantal++;
        swing(p, pl);
        if (b.aantal >= BAK_VOL) {
            b.dicht = slot(p);
            GsSkills.geefXp(p, GsSkill.LANDBOUW, 8);
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.compost.dicht");
            DorpFeature.syncVakken(p);
            return false;
        }
        DorpFeature.syncVakken(p);
        return true;
    }

    /** One bucket of compost out (a bucket in the bag becomes compost). false = stop. */
    public static boolean leegStap(ServerPlayer p, DorpPlekken.Plek pl) {
        Landbouw.bij(p);
        Bak b = DorpSpelerData.van(p).bak(pl.id);
        if (b.klaar <= 0) {
            GsBericht.stuur(p, b.dicht >= 0 ? "gui.guhs.guhscape.dorp.compost.rot" : "gui.guhs.guhscape.dorp.compost.niet_klaar");
            return false;
        }
        Item emmer = emmer();
        if (!GsInventaris.verwijder(p, emmer, 1)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.compost.geen_emmer");
            return false;
        }
        GsInventaris.voegToe(p, DorpItems.stapel(b.superC ? "gs_supercompost" : "gs_compost", 1));
        GsSkills.geefXp(p, GsSkill.LANDBOUW, b.superC ? 8.5 : 4.5);
        swing(p, pl);
        b.klaar--;
        b.aantal--;
        if (b.klaar <= 0) {
            b.aantal = 0;
            b.klaar = 0;
            b.dicht = -1;
            b.superC = true;
            DorpFeature.syncVakken(p);
            return false;
        }
        DorpFeature.syncVakken(p);
        return true;
    }

    public static void bekijkBak(ServerPlayer p, DorpPlekken.Plek pl) {
        Landbouw.bij(p);
        Bak b = DorpSpelerData.van(p).bak(pl.id);
        String k = "gui.guhs.guhscape.dorp.compost.staat.";
        if (b.klaar > 0) {
            GsBericht.stuur(p, Component.translatable(k + "klaar", b.klaar));
        } else if (b.dicht >= 0) {
            GsBericht.stuur(p, k + "rot");
        } else {
            GsBericht.stuur(p, Component.translatable(k + "open", b.aantal, BAK_VOL));
        }
    }

    /** A bucket (whoever registers gs_emmer; a vanilla bucket meanwhile). */
    static Item emmer() {
        return DorpItems.itemOf("guhs:gs_emmer", Items.BUCKET);
    }

    // ---- the free starter kit at the patches ----------------------------------------------------------------------------

    /** The tool barrel: the four tools you lack, and 3 potato seeds when you have none (placeholder until the seed shop). */
    public static void gereedschap(ServerPlayer p) {
        List<String> kregen = new ArrayList<>();
        for (String t : new String[] {"gs_hark", "gs_plantschepje", "gs_gieter", "gs_snoeischaar"}) {
            if (!heeft(p, t) && GsInventaris.voegToe(p, DorpItems.stapel(t, 1))) {
                kregen.add(t);
            }
        }
        if (!heeft(p, Gewas.AARDAPPEL.zaadId()) && GsInventaris.voegToe(p, DorpItems.stapel(Gewas.AARDAPPEL.zaadId(), 6))) {
            kregen.add(Gewas.AARDAPPEL.zaadId());
        }
        if (!heeft(p, Gewas.GOUDSBLOEM.zaadId()) && GsInventaris.voegToe(p, DorpItems.stapel(Gewas.GOUDSBLOEM.zaadId(), 2))) {
            kregen.add(Gewas.GOUDSBLOEM.zaadId());
        }
        GsBericht.stuur(p, kregen.isEmpty() ? "gui.guhs.guhscape.dorp.gereedschap.niks" : "gui.guhs.guhscape.dorp.gereedschap.gekregen");
    }

    static void swing(ServerPlayer p, DorpPlekken.Plek pl) {
        p.swing(InteractionHand.MAIN_HAND, true);
        GsTick.loper(p).kijkNaar(Vec3.atCenterOf(pl.anker));
        p.level().playSound(null, pl.anker, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 0.5f, 0.9f + p.getRandom().nextFloat() * 0.2f);
    }

    /** The farming action of a patch line, as a repeating game-tick action (walk there first: {@link DorpActies.BijPlek}). */
    static GsActie actie(DorpPlekken.Plek pl, Klus k, @Nullable Gewas g) {
        return switch (k) {
            case HARKEN -> new DorpActies.BijPlek(pl, HARK_TICKS, true, p -> harkStap(p, pl));
            case PLANTEN -> new DorpActies.BijPlek(pl, PLANT_TICKS, false, p -> plant(p, pl, g));
            case BEMESTEN -> new DorpActies.BijPlek(pl, 2, false, p -> bemest(p, pl));
            case WATER -> new DorpActies.BijPlek(pl, KLUS_TICKS, false, p -> water(p, pl));
            case SNOEIEN -> new DorpActies.BijPlek(pl, KLUS_TICKS, false, p -> snoei(p, pl));
            case OOGSTEN -> new DorpActies.BijPlek(pl, OOGST_TICKS, true, p -> oogstStap(p, pl));
            case OPRUIMEN -> new DorpActies.BijPlek(pl, KLUS_TICKS, false, p -> ruimOp(p, pl));
            case BEKIJKEN -> new DorpActies.BijPlek(pl, 0, false, p -> {
                bekijk(p, pl);
                return false;
            });
        };
    }
}
