package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts;
import nl.juiced.guhs.feature.guhscape.gevecht.GsEten;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;

/**
 * Kruidenkunde (first tier, lv 1-40; SKILLS 16): clean a dirty herb (inventory action "Schoonmaken", 1 tick), a herb in a flask of
 * water = an unfinished potion (1 tick), unfinished + the second ingredient = a potion of 4 sips (2 ticks, XP). Making goes on by
 * itself while you have the ingredients ("maak alles"). Flasks of water: use an empty flask on water (the channel by the patches, the
 * well, any water). The drinks are announced to the gevecht agent's {@link GsEten#registreerDrank} with their boosts
 * ({@link GsBoosts}); each sip leaves the next lower dose, the last one an empty flask.
 */
public final class Kruidenkunde {
    public static final int MENG_TICKS = 2, ONGEMENGD_TICKS = 1, VUL_TICKS = 1;

    /** The herbs up to lv 40 (clean level + XP from SKILLS 16). */
    public enum Kruid {
        BERMKRUID("bermkruid", 3, 2.5),
        KNABBELBLAD("knabbelblad", 5, 3.8),
        MOERASMUNT("moerasmunt", 11, 5),
        VADSBLAD("vadsblad", 20, 6.3),
        ROZENKRUID("rozenkruid", 25, 7.5),
        KLAVERHART("klaverhart", 30, 8),
        DISTELROOS("distelroos", 40, 8.8);

        public final String id;
        public final int level;
        public final double xp;

        Kruid(String id, int level, double xp) {
            this.id = id;
            this.level = level;
            this.xp = xp;
        }

        public String vuilId() {
            return "gs_vuil_" + id;
        }

        public String schoonId() {
            return "gs_" + id;
        }

        public String ongemengdId() {
            return "gs_ongemengd_" + id;
        }
    }

    /** The potions up to lv 40 (SKILLS 16). {@code tweede} = full item id of the second ingredient (some belong to other agents). */
    public enum Drank {
        AANVAL("aanval", 3, Kruid.BERMKRUID, "guhs:gs_kikkerdril", 25, GsSkill.AANVALLEN, 3, 10),
        TEGENGIF("tegengif", 5, Kruid.KNABBELBLAD, "guhs:gs_gemalen_slakkenhuis", 37.5, null, 0, 0),
        KRACHT("kracht", 12, Kruid.MOERASMUNT, "guhs:gs_brandnetel", 50, GsSkill.KRACHT, 3, 10),
        HERSTEL("herstel", 22, Kruid.VADSBLAD, "guhs:gs_rode_bessen", 62.5, null, 0, 0),
        ENERGIE("energie", 26, Kruid.VADSBLAD, "guhs:gs_koffieboon", 67.5, null, 0, 0),
        VERDEDIGING("verdediging", 30, Kruid.ROZENKRUID, "guhs:gs_ijzervijlsel", 75, GsSkill.VERDEDIGING, 3, 10),
        GEBED("gebed", 38, Kruid.KLAVERHART, "guhs:gs_wilde_honing", 87.5, null, 0, 0);

        public final String naam, tweede;
        public final int level, plus, procent;
        public final Kruid kruid;
        public final double xp;
        @Nullable
        public final GsSkill skill;

        Drank(String naam, int level, Kruid kruid, String tweede, double xp, @Nullable GsSkill skill, int plus, int procent) {
            this.naam = naam;
            this.level = level;
            this.kruid = kruid;
            this.tweede = tweede;
            this.xp = xp;
            this.skill = skill;
            this.plus = plus;
            this.procent = procent;
        }

        /** "gs_aanval_drankje_4". */
        public String id(int slokjes) {
            return "gs_" + naam + "_drankje_" + slokjes;
        }

        /** The boost on top of the real level: +plus + procent% (the SKILLS "+3 +10%"). */
        public int boost(int level) {
            return plus + level * procent / 100;
        }

        /**
         * What one sip does. Boost potions go through GsBoosts; gebed gives prayer points back (7 + Gebed/4), herstel raises drained
         * combat levels (10 + 30%); tegengif and energie only say so until poison and run energy exist.
         */
        void drink(ServerPlayer p) {
            if (skill != null) {
                int b = boost(GsSkills.level(p, skill));
                GsBoosts.boost(p, skill, b, b);
            } else if (this == GEBED) {
                nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden.herstel(p, 7 + GsSkills.level(p, GsSkill.GEBED) / 4);
            } else if (this == HERSTEL) {
                for (GsSkill s : new GsSkill[] {GsSkill.AANVALLEN, GsSkill.KRACHT, GsSkill.VERDEDIGING, GsSkill.BOOGSCHIETEN, GsSkill.MAGIE}) {
                    GsBoosts.herstel(p, s, 10 + GsSkills.level(p, s) * 30 / 100);
                }
            }
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.drank.effect." + naam);
        }
    }

    private Kruidenkunde() {
    }

    static int lv(ServerPlayer p) {
        return GsBoosts.effectief(p, GsSkill.KRUIDENKUNDE);
    }

    /** Announces every dose to the gevecht agent's food registry (each sip leaves the next lower dose; the last an empty flask). */
    static void registreerDranken() {
        for (Drank d : Drank.values()) {
            Consumer<ServerPlayer> effect = d::drink;
            for (int n = 4; n >= 1; n--) {
                GsEten.registreerDrank("guhs:" + d.id(n), effect, n > 1 ? "guhs:" + d.id(n - 1) : "guhs:gs_flesje");
            }
        }
    }

    @Nullable
    static Kruid vuilKruid(ItemStack s) {
        for (Kruid k : Kruid.values()) {
            if (DorpItems.is(s, k.vuilId())) {
                return k;
            }
        }
        return null;
    }

    /** For the inventory menu (one line in GsItemActie): is this a dirty herb? */
    public static boolean isVuilKruid(ItemStack s) {
        return vuilKruid(s) != null;
    }

    /** The inventory action "Schoonmaken" on slot {@code vak} (one line in GsInventaris.klik). */
    public static void schoonmaken(ServerPlayer p, int vak) {
        ItemStack s = GsInventaris.vak(p, vak);
        Kruid k = vuilKruid(s);
        if (k == null) {
            return;
        }
        if (lv(p) < k.level) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.kruid.te_laag", k.level));
            return;
        }
        GsInventaris.neemUit(p, vak, 1);
        GsInventaris.voegToe(p, DorpItems.stapel(k.schoonId(), 1));
        GsSkills.geefXp(p, GsSkill.KRUIDENKUNDE, k.xp);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.kruid.schoon", Component.translatable("item.guhs." + k.schoonId())));
    }

    // =====================================================================================================================
    // mixing: item on item (chained onto GsInventaris.gebruikOpHaak)
    // =====================================================================================================================

    /** One recipe: a + b -> uit (level, XP, ticks). */
    record Recept(Item a, Item b, String uit, int level, double xp, int ticks) {
    }

    @Nullable
    static Recept recept(ItemStack x, ItemStack y) {
        for (Kruid k : Kruid.values()) {
            if (heeftDrank(k) && paar(x, y, "gs_flesje_water", k.schoonId())) {
                return new Recept(DorpItems.eigen("gs_flesje_water"), DorpItems.eigen(k.schoonId()), k.ongemengdId(), k.level, 0, ONGEMENGD_TICKS);
            }
        }
        for (Drank d : Drank.values()) {
            Item tweede = DorpItems.item(d.tweede);
            if (tweede != null && (x.is(tweede) && DorpItems.is(y, d.kruid.ongemengdId()) || y.is(tweede) && DorpItems.is(x, d.kruid.ongemengdId()))) {
                return new Recept(DorpItems.eigen(d.kruid.ongemengdId()), tweede, d.id(4), d.level, d.xp, MENG_TICKS);
            }
        }
        return null;
    }

    private static boolean heeftDrank(Kruid k) {
        for (Drank d : Drank.values()) {
            if (d.kruid == k) {
                return true;
            }
        }
        return false;
    }

    private static boolean paar(ItemStack x, ItemStack y, String a, String b) {
        return DorpItems.is(x, a) && DorpItems.is(y, b) || DorpItems.is(x, b) && DorpItems.is(y, a);
    }

    /** Item on item: a recipe of ours starts the "make all" action; true = it was ours. */
    static boolean gebruikOp(ServerPlayer p, int a, int b) {
        Recept r = recept(GsInventaris.vak(p, a), GsInventaris.vak(p, b));
        if (r == null) {
            return false;
        }
        if (lv(p) < r.level) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.kruid.meng_te_laag", r.level));
            return true;
        }
        GsTick.vervang(p, new Meng(r));
        return true;
    }

    /** Make one; false = out of ingredients. */
    public static boolean mengEen(ServerPlayer p, Recept r) {
        if (GsInventaris.aantal(p, r.a()) < 1 || GsInventaris.aantal(p, r.b()) < 1) {
            return false;
        }
        GsInventaris.verwijder(p, r.a(), 1);
        GsInventaris.verwijder(p, r.b(), 1);
        GsInventaris.voegToe(p, DorpItems.stapel(r.uit(), 1));
        p.swing(InteractionHand.MAIN_HAND, true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.4f, 1.3f);
        if (r.xp() > 0) {
            GsSkills.geefXp(p, GsSkill.KRUIDENKUNDE, r.xp());
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.kruid.gemengd", Component.translatable("item.guhs." + r.uit())));
        }
        return true;
    }

    /** "Make all": one every {@code r.ticks} game ticks (ZWAK: any click stops it). */
    static final class Meng implements GsActie {
        private final Recept r;
        private long volgende = -1;

        Meng(Recept r) {
            this.r = r;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (volgende < 0) {
                volgende = tick + r.ticks();
                GsBeweging.stop(p);
            }
            if (tick < volgende) {
                return Stand.BEZIG;
            }
            volgende = tick + r.ticks();
            return mengEen(p, r) && GsInventaris.aantal(p, r.a()) > 0 && GsInventaris.aantal(p, r.b()) > 0 ? Stand.BEZIG : Stand.KLAAR;
        }
    }

    // =====================================================================================================================
    // flasks, the herb table, nettles and frogspawn (the second ingredients of Knabbelstede)
    // =====================================================================================================================

    /** Fill every empty flask from this water, one per tick. */
    static final class Vul implements GsActie {
        private final BlockPos water;
        private boolean begonnen;

        Vul(BlockPos water) {
            this.water = water.immutable();
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> DorpActies.naastWater(t, water), water, water);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(water));
            Item leeg = DorpItems.eigen("gs_flesje");
            if (!begonnen) {
                begonnen = true;
                if (GsInventaris.aantal(p, leeg) == 0) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.dorp.kruid.geen_flesje");
                    return Stand.KLAAR;
                }
                return Stand.BEZIG;
            }
            if (!GsInventaris.verwijder(p, leeg, 1)) {
                return Stand.KLAAR;
            }
            GsInventaris.voegToe(p, DorpItems.stapel("gs_flesje_water", 1));
            p.swing(InteractionHand.MAIN_HAND, true);
            p.level().playSound(null, water, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.6f, 1f);
            if (GsInventaris.aantal(p, leeg) == 0) {
                GsBericht.stuur(p, "gui.guhs.guhscape.dorp.kruid.gevuld");
                GsTick.loper(p).kijkNaar(null);
                return Stand.KLAAR;
            }
            return Stand.BEZIG;
        }
    }

    /** The herb table: empty flasks (until the Apotheek exists) and, once, the herb booklet (stand-in for Bosbes' unlock quest). */
    public static boolean tafel(ServerPlayer p, String wat) {   // (public: golf 3 tutorial, Tuinvrouw Onkruid)
        if ("boekje".equals(wat)) {
            DorpSpelerData d = DorpSpelerData.van(p);
            if (d.kruidenboekje) {
                GsBericht.stuur(p, "gui.guhs.guhscape.dorp.kruid.boekje_al");
                return false;
            }
            d.kruidenboekje = true;
            long nodig = GsXp.xpVoor(3) - GsSkills.xp(p, GsSkill.KRUIDENKUNDE);
            if (nodig > 0) {
                GsSkills.geefXp(p, GsSkill.KRUIDENKUNDE, Math.ceil(nodig / GsXp.RATE), false);
            }
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.kruid.boekje");
            return false;
        }
        int n = 0;
        while (n < 14 && GsInventaris.heeftRuimte(p)) {
            GsInventaris.voegToe(p, DorpItems.stapel("gs_flesje", 1));
            n++;
        }
        GsBericht.stuur(p, n > 0 ? "gui.guhs.guhscape.dorp.kruid.flesjes" : "guhscape.bericht.inventaris_vol");
        return false;
    }

    /** Nettles: picked one at a time (gone for everybody for a while); without gloves it stings. */
    static boolean netel(ServerPlayer p, DorpPlekken.Plek pl) {
        if (!(p.level() instanceof net.minecraft.server.level.ServerLevel sl)) {
            return false;
        }
        BlockPos staand = DorpBouw.eenNetel(sl, pl);
        if (staand == null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.netel.op");
            return false;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return false;
        }
        DorpBouw.plukNetel(sl, staand);
        GsInventaris.voegToe(p, DorpItems.stapel("gs_brandnetel", 1));
        p.swing(InteractionHand.MAIN_HAND, true);
        if (!handschoenen(p)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.netel.au");
            nl.juiced.guhs.feature.guhscape.gevecht.GsSchade.opSpeler(p, null, 1, nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType.ONWEERBAAR);
        } else {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.netel.geplukt");
        }
        return false;
    }

    /** Gloves in the bag (the leather gloves of whoever makes them). */
    private static boolean handschoenen(ServerPlayer p) {
        Item h = DorpItems.item("guhs:gs_leren_handschoenen");
        return h != null && GsInventaris.aantal(p, h) > 0;
    }

    /** Frogspawn: scooped off the water (gone for everybody for a while). */
    static boolean kikker(ServerPlayer p, DorpPlekken.Plek pl) {
        if (!(p.level() instanceof net.minecraft.server.level.ServerLevel sl)) {
            return false;
        }
        BlockPos dril = DorpBouw.eenDril(sl, pl);
        if (dril == null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.kikker.op");
            return false;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return false;
        }
        DorpBouw.schepDril(sl, dril);
        GsInventaris.voegToe(p, DorpItems.stapel("gs_kikkerdril", 1));
        p.swing(InteractionHand.MAIN_HAND, true);
        p.level().playSound(null, dril, SoundEvents.FROGSPAWN_BREAK, SoundSource.PLAYERS, 0.7f, 1f);
        GsBericht.stuur(p, "gui.guhs.guhscape.dorp.kikker.geschept");
        return false;
    }

    /** All dirty herbs, for loot tables. */
    static List<String> vuileKruiden(int maxLevel) {
        return java.util.Arrays.stream(Kruid.values()).filter(k -> k.level <= maxLevel).map(Kruid::vuilId).toList();
    }
}
