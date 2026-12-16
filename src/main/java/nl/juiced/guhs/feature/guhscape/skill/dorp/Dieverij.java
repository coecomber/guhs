package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Dieverij (first tier, lv 1-40; SKILLS 18). <b>Never from guhs</b> (ontwerp ronde 10): only stalls, chests and louche Mika's.
 * <ul>
 *   <li><b>Stalls</b> (shared, MECHANIEK 4.5): "Stelen-van" takes 2 ticks; a success empties the stall for everybody for a while. Its
 *   guh owner ({@link DorpKraamGuh}) keeps an eye on it, but looks away now and then: steal while he looks (within 5 tiles, line of
 *   sight) and he shouts "njeg!" and chases you off a few tiles (no fight, no loot).</li>
 *   <li><b>Louche Mika's</b> ({@link DorpMika}): "Zakkenrollen" (2 ticks, MECHANIEK 4.1 chance per Mika). Fail: a slap (1-3) and
 *   you stand stunned for {@link #VERDOOFD} ticks (clicks are ignored, {@link DorpBezig}).</li>
 *   <li><b>Chests</b>: "Openpeuteren" (3 ticks, chance); fail = a little trap (damage, a short stun); a success empties it for a while.</li>
 * </ul>
 */
public final class Dieverij {
    public static final int STEEL_TICKS = 2, ZAK_TICKS = 2, KIST_TICKS = 3, VERDOOFD = 4, WEGGEJAAGD = 3, ZICHT = 5;

    /** One loot line: an item (full id; the stand-in when nobody registers it yet), how many, how likely. */
    record Buit(String id, @Nullable Item anders, int min, int max, int gewicht) {
        @Nullable
        Item item() {
            if (id.equals(DorpItems.MUNTEN) || id.equals("guhs:gs_munten")) {
                return DorpItems.munten();
            }
            Item i = DorpItems.item(id);
            return i != null ? i : anders;
        }
    }

    static Buit b(String id, @Nullable Item anders, int min, int max, int gewicht) {
        return new Buit(id.contains(":") ? id : "guhs:" + id, anders, min, max, gewicht);
    }

    /** The stalls (SKILLS 18 + the Knabbelstede vegetable stall of SKILLPLEKKEN). {@code leeg} = game ticks it stays empty. */
    public enum Kraam {
        KOEK("koekkraam", 2, 16, 4),
        GROENTE("groentekraam", 8, 19, 8),
        STOFFEN("stoffenkraam", 20, 24, 14),
        VIS("viskraam", 25, 42, 16),
        KRUIDEN("kruidenkraam", 35, 54, 20),
        OEFEN("oefenkraam", 1, 8, 4);   // (golf 3 tutorial: Kramer Achterdocht's practice stall on the Guhschool island)

        public final String id;
        public final int level, leeg;
        public final double xp;

        Kraam(String id, int level, double xp, int leeg) {
            this.id = id;
            this.level = level;
            this.xp = xp;
            this.leeg = leeg;
        }

        List<Buit> buit() {
            return switch (this) {
                case KOEK -> List.of(b("gs_brood", Items.BREAD, 1, 1, 2), b("minecraft:cookie", null, 1, 1, 3));
                case GROENTE -> List.of(b("gs_aardappel", null, 1, 1, 3), b("gs_ui", null, 1, 1, 3), b("gs_kool", null, 1, 1, 2),
                        b("gs_zaad_aardappel", null, 1, 3, 1));
                case STOFFEN -> List.of(b("gs_zijde", Items.STRING, 1, 1, 1));
                case VIS -> List.of(b("gs_rauwe_sardine", Items.COD, 1, 1, 2), b("gs_rauwe_haring", Items.SALMON, 1, 1, 1));
                case KRUIDEN -> Kruidenkunde.vuileKruiden(20).stream().map(k -> b(k, null, 1, 1, 1)).toList();
                case OEFEN -> List.of(b("gs_taartpuntje", Items.PUMPKIN_PIE, 1, 1, 1));
            };
        }

        public String naamSleutel() {
            return "gui.guhs.guhscape.dorp.plek." + id;
        }

        /** The owner guh's name key. */
        public String eigenaarSleutel() {
            return "gui.guhs.guhscape.dorp.eigenaar." + id;
        }
    }

    /** The louche Mika's up to lv 40 (SKILLS 18). laag/hoog: pickpocket chance; slap = damage on a fail. */
    public enum MikaSoort {
        KWAJONGEN("kwajongen", 1, 8, 180, 240, 1, 1, false),
        BOERENKNECHT("boerenknecht", 10, 14.5, 150, 240, 1, 2, true),
        STRAATVENTER("straatventer", 20, 26, 120, 235, 1, 3, false),
        MATROOS("matroos", 30, 40, 100, 230, 2, 3, true);

        public final String id;
        public final int level, laag, hoog, tikMin, tikMax;
        public final double xp;
        /** The Mika's look: the stall Mika's apron and cap (true) or the plain Mika. */
        public final boolean schort;

        MikaSoort(String id, int level, double xp, int laag, int hoog, int tikMin, int tikMax, boolean schort) {
            this.id = id;
            this.level = level;
            this.xp = xp;
            this.laag = laag;
            this.hoog = hoog;
            this.tikMin = tikMin;
            this.tikMax = tikMax;
            this.schort = schort;
        }

        List<Buit> buit() {
            return switch (this) {
                case KWAJONGEN -> List.of(b(DorpItems.MUNTEN, null, 3, 3, 9), b("gs_vuil_bermkruid", null, 1, 1, 1));
                case BOERENKNECHT -> List.of(b("gs_zaad_aardappel", null, 1, 3, 4), b("gs_zaad_ui", null, 1, 2, 3), b("gs_zaad_kool", null, 1, 2, 2),
                        b("gs_zaad_goudsbloem", null, 1, 1, 2), b("gs_zaad_bermkruid", null, 1, 1, 1), b("gs_zaad_knabbelblad", null, 1, 1, 1));
                case STRAATVENTER -> List.of(b(DorpItems.MUNTEN, null, 15, 15, 6), b("gs_pruttelrune", null, 2, 2, 2));
                case MATROOS -> List.of(b(DorpItems.MUNTEN, null, 20, 20, 5), b("gs_aas", null, 5, 10, 2));
            };
        }

        public String naamSleutel() {
            return "entity.guhs.gs_dorp_mika." + id;
        }

        public static MikaSoort van(int i) {
            return values()[Math.floorMod(i, values().length)];
        }
    }

    /** The chests up to lv 40 (SKILLS 18). */
    public enum Kist {
        MUNTENKISTJE("muntenkistje", 13, 7.8, 150, 250, 1, 2, 12),
        RIOOLKIST("rioolkist", 28, 25, 120, 240, 2, 3, 20),
        OEFENKISTJE("oefenkistje", 1, 5, 255, 256, 0, 0, 6);   // (golf 3 tutorial: the practice chest on the Guhschool island)

        public final String id;
        public final int level, laag, hoog, tikMin, tikMax, leeg;
        public final double xp;

        Kist(String id, int level, double xp, int laag, int hoog, int tikMin, int tikMax, int leeg) {
            this.id = id;
            this.level = level;
            this.xp = xp;
            this.laag = laag;
            this.hoog = hoog;
            this.tikMin = tikMin;
            this.tikMax = tikMax;
            this.leeg = leeg;
        }

        List<Buit> buit() {
            if (this == OEFENKISTJE) {
                return List.of(b(DorpItems.MUNTEN, null, 2, 2, 1));
            }
            return this == MUNTENKISTJE ? List.of(b(DorpItems.MUNTEN, null, 10, 10, 1))
                    : List.of(b(DorpItems.MUNTEN, null, 25, 25, 3), b("gs_rattenbotten", Items.BONE, 1, 1, 1));
        }
    }

    // =====================================================================================================================
    // where (PUBLIC, see DorpPlekken): stalls, chests, Mika's
    // =====================================================================================================================

    public record KraamPlek(DorpPlekken.Plaats plaats, Kraam kraam, BlockPos counter, Direction kant) {
        public BlockPos eigenaar() {
            return counter.relative(kant.getOpposite());
        }
    }

    public record KistPlek(DorpPlekken.Plaats plaats, Kist kist, BlockPos pos) {
    }

    public record MikaPlek(DorpPlekken.Plaats plaats, MikaSoort soort, BlockPos pos, float yaw) {
    }

    public static List<KraamPlek> kraamPlekken() {
        List<KraamPlek> l = new ArrayList<>();
        int[] k = DorpPlekken.KS_KOEK, g = DorpPlekken.KS_GROENTE;
        // (golf 4 lader: kraam,<koekkraam|bakker|groentekraam|groente> of plekken.csv first, facing in extra)
        l.add(new KraamPlek(DorpPlekken.Plaats.KS, Kraam.KOEK, nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.pos("kraam", DorpPlekken.ks(k[0], k[1], k[2]),
                "koekkraam", "koek", "bakker"), nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.kant("kraam", Direction.EAST, "koekkraam", "koek", "bakker")));
        l.add(new KraamPlek(DorpPlekken.Plaats.KS, Kraam.GROENTE, nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.pos("kraam", DorpPlekken.ks(g[0], g[1], g[2]),
                "groentekraam", "groente"), nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.kant("kraam", Direction.WEST, "groentekraam", "groente")));
        int y = DorpPlekken.TEST_Y;
        l.add(new KraamPlek(DorpPlekken.Plaats.TEST, Kraam.KOEK, new BlockPos(72, y, -26), Direction.EAST));
        l.add(new KraamPlek(DorpPlekken.Plaats.TEST, Kraam.GROENTE, new BlockPos(72, y, -20), Direction.EAST));
        l.add(new KraamPlek(DorpPlekken.Plaats.TEST, Kraam.STOFFEN, new BlockPos(72, y, -14), Direction.EAST));
        l.add(new KraamPlek(DorpPlekken.Plaats.TEST, Kraam.VIS, new BlockPos(82, y, -26), Direction.EAST));
        l.add(new KraamPlek(DorpPlekken.Plaats.GS, Kraam.OEFEN, nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.kraam(),
                nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.kraamKant()));   // (golf 3 tutorial)
        l.add(new KraamPlek(DorpPlekken.Plaats.TEST, Kraam.KRUIDEN, new BlockPos(82, y, -20), Direction.EAST));
        return l;
    }

    public static List<KistPlek> kistPlekken() {
        int y = DorpPlekken.TEST_Y;
        return List.of(new KistPlek(DorpPlekken.Plaats.TEST, Kist.MUNTENKISTJE, new BlockPos(90, y, -14)),
                new KistPlek(DorpPlekken.Plaats.TEST, Kist.RIOOLKIST, new BlockPos(94, y, -14)),
                new KistPlek(DorpPlekken.Plaats.GS, Kist.OEFENKISTJE, nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.kist()));   // (golf 3 tutorial)
    }

    public static List<MikaPlek> mikaPlekken() {
        int[] kw = DorpPlekken.KS_KWAJONGEN;
        BlockPos t = DorpPlekken.ksTuin();
        int y = DorpPlekken.TEST_Y;
        return List.of(new MikaPlek(DorpPlekken.Plaats.KS, MikaSoort.KWAJONGEN, DorpPlekken.ks(kw[0], kw[1], kw[2]), 270f),
                new MikaPlek(DorpPlekken.Plaats.KS, MikaSoort.BOERENKNECHT, t.offset(18, 0, 3), 90f),
                new MikaPlek(DorpPlekken.Plaats.TEST, MikaSoort.KWAJONGEN, new BlockPos(76, y, -8), 0f),
                new MikaPlek(DorpPlekken.Plaats.TEST, MikaSoort.BOERENKNECHT, new BlockPos(79, y, -8), 0f),
                new MikaPlek(DorpPlekken.Plaats.TEST, MikaSoort.STRAATVENTER, new BlockPos(82, y, -8), 0f),
                new MikaPlek(DorpPlekken.Plaats.TEST, MikaSoort.MATROOS, new BlockPos(85, y, -8), 0f));
    }

    private Dieverij() {
    }

    static int lv(ServerPlayer p) {
        return GsBoosts.effectief(p, GsSkill.DIEVERIJ);
    }

    @Nullable
    static ItemStack rol(List<Buit> buit, RandomSource r) {
        int tot = 0;
        for (Buit b : buit) {
            tot += b.item() != null ? b.gewicht() : 0;
        }
        if (tot <= 0) {
            return null;
        }
        int n = r.nextInt(tot);
        for (Buit b : buit) {
            Item i = b.item();
            if (i == null) {
                continue;
            }
            n -= b.gewicht();
            if (n < 0) {
                return new ItemStack(i, b.min() + r.nextInt(b.max() - b.min() + 1));
            }
        }
        return null;
    }

    /** A stunned player: no clicks for {@code ticks}, little stars over the head. */
    static void verdoof(ServerPlayer p, int ticks) {
        GsTick.stop(p);
        DorpBezig.zet(p, ticks, true);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.3, 0.15, 0.3, 0.05);
        }
    }

    // =====================================================================================================================
    // stalls
    // =====================================================================================================================

    /** Is the owner of this stall looking, close enough, with a clear view of {@code tile}? */
    static boolean betrapt(ServerLevel level, DorpPlekken.Plek pl, BlockPos tile) {
        DorpKraamGuh e = DorpBouw.eigenaar(level, pl);
        if (e == null || !e.kijkt()) {
            return false;
        }
        if (GsPad.afstand(e.blockPosition(), tile) > ZICHT) {
            return false;
        }
        Vec3 oog = e.getEyePosition(), doel = Vec3.atCenterOf(tile).add(0, 0.3, 0);
        BlockHitResult h = level.clip(new ClipContext(oog, doel, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        return h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(tile);
    }

    /** One theft (after the 2 ticks). Returns false always (one per click, as in the old game). */
    public static boolean steel(ServerPlayer p, DorpPlekken.Plek pl) {
        Kraam k = kraam(pl);
        if (!(p.level() instanceof ServerLevel sl) || k == null) {
            return false;
        }
        if (lv(p) < k.level) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.dief.kraam_te_laag", k.level));
            return false;
        }
        DorpWereldData d = DorpWereldData.van(sl);
        if (d.leeg(sl, pl.id)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.dief.kraam_leeg");
            return false;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return false;
        }
        if (betrapt(sl, pl, GsTick.loper(p).tile)) {
            wegjagen(p, sl, pl, k);
            return false;
        }
        ItemStack buit = rol(k.buit(), p.getRandom());
        if (buit == null || !GsInventaris.voegToe(p, buit)) {
            return false;
        }
        p.swing(InteractionHand.MAIN_HAND, true);
        GsSkills.geefXp(p, GsSkill.DIEVERIJ, k.xp);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.dief.gestolen", buit.getHoverName()));
        d.maakLeeg(sl, pl.id, k.leeg);
        DorpBouw.kraamWaren(sl, pl, false);
        nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld(p, "kraam." + k.id);   // (golf 3 tutorial: listening hook)
        return false;
    }

    @Nullable
    static Kraam kraam(DorpPlekken.Plek pl) {
        for (Kraam k : Kraam.values()) {
            if (k.id.equals(pl.type)) {
                return k;
            }
        }
        return null;
    }

    /** The owner saw it: he shouts and chases the thief a few tiles away (STERK, no fight). */
    static void wegjagen(ServerPlayer p, ServerLevel sl, DorpPlekken.Plek pl, Kraam k) {
        DorpKraamGuh e = DorpBouw.eigenaar(sl, pl);
        Component naam = Component.translatable(k.eigenaarSleutel()).withStyle(ChatFormatting.YELLOW);
        int n = 1 + p.getRandom().nextInt(3);
        GsBericht.stuur(p, naam.copy().append(Component.literal(": ").withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("gui.guhs.guhscape.dorp.dief.roep" + n).withStyle(ChatFormatting.WHITE)), GsBericht.OPENBAAR);
        GsBericht.stuur(p, "gui.guhs.guhscape.dorp.dief.weggejaagd");
        if (e != null) {
            e.boos();
        }
        sl.playSound(null, pl.anker, SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8f, 1.4f);
        // two steps straight away from the counter (only where you can stand)
        GsTick.stop(p);
        BlockPos van = GsTick.loper(p).tile;
        Direction weg = pl.kant != null ? pl.kant : Direction.SOUTH;
        List<Vec3> punten = new ArrayList<>();
        BlockPos t = van;
        for (int i = 0; i < 2; i++) {
            BlockPos v = GsPad.stap(sl, t, weg.getStepX(), weg.getStepZ());
            if (v == null) {
                break;
            }
            t = v;
            punten.add(GsBeweging.stand(sl, t));
        }
        if (!punten.isEmpty()) {
            GsBeweging.beweegLangs(p, t, punten);
        }
        DorpBezig.zet(p, WEGGEJAAGD, true);
    }

    // =====================================================================================================================
    // pickpocketing
    // =====================================================================================================================

    public static boolean zakkenrol(ServerPlayer p, DorpMika m) {
        MikaSoort s = m.soort();
        if (lv(p) < s.level) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.dief.mika_te_laag", s.level));
            return false;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return false;
        }
        p.swing(InteractionHand.MAIN_HAND, true);
        if (p.getRandom().nextDouble() < DorpKans.kans(s.laag, s.hoog, lv(p))) {
            ItemStack buit = rol(s.buit(), p.getRandom());
            if (buit != null) {
                GsInventaris.voegToe(p, buit);
            }
            GsSkills.geefXp(p, GsSkill.DIEVERIJ, s.xp);
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.dief.zakken", Component.translatable(s.naamSleutel())));
            return false;
        }
        // caught: a slap and a stun (no fight: the Mika is only louche)
        m.betrapt(p);
        Component naam = Component.translatable(s.naamSleutel()).withStyle(ChatFormatting.YELLOW);
        GsBericht.stuur(p, naam.copy().append(Component.literal(": ").withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("gui.guhs.guhscape.dorp.dief.mika_roep" + (1 + p.getRandom().nextInt(3))).withStyle(ChatFormatting.WHITE)),
                GsBericht.OPENBAAR);
        GsBericht.stuur(p, "gui.guhs.guhscape.dorp.dief.betrapt");
        GsSchade.opSpeler(p, m, s.tikMin + p.getRandom().nextInt(s.tikMax - s.tikMin + 1), GsAanvalType.ONWEERBAAR);
        verdoof(p, VERDOOFD);
        return false;
    }

    /** "Zakkenrollen": walk next to the Mika (it may stand still), 2 ticks, one try. */
    static final class Zakkenrol implements GsActie {
        private final DorpMika m;
        private long klaar = -1;

        Zakkenrol(DorpMika m) {
            this.m = m;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (m.isRemoved() || m.level() != p.level()) {
                return Stand.KLAAR;
            }
            BlockPos daar = m.blockPosition();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, daar), daar, daar);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(m.position().add(0, 0.4, 0));
            if (klaar < 0) {
                klaar = tick + ZAK_TICKS;
                m.blijfStaan(ZAK_TICKS + 2);
                GsBericht.stuur(p, "gui.guhs.guhscape.dorp.dief.probeer_zak");
                return Stand.BEZIG;
            }
            if (tick < klaar) {
                return Stand.BEZIG;
            }
            zakkenrol(p, m);
            GsTick.loper(p).kijkNaar(null);
            return Stand.KLAAR;
        }
    }

    // =====================================================================================================================
    // chests
    // =====================================================================================================================

    @Nullable
    static Kist kist(DorpPlekken.Plek pl) {
        for (Kist k : Kist.values()) {
            if (k.id.equals(pl.type)) {
                return k;
            }
        }
        return null;
    }

    public static boolean peuter(ServerPlayer p, DorpPlekken.Plek pl) {
        Kist k = kist(pl);
        if (!(p.level() instanceof ServerLevel sl) || k == null) {
            return false;
        }
        if (lv(p) < k.level) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.dief.kist_te_laag", k.level));
            return false;
        }
        DorpWereldData d = DorpWereldData.van(sl);
        if (d.leeg(sl, pl.id)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.dief.kist_leeg");
            return false;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return false;
        }
        if (p.getRandom().nextDouble() >= DorpKans.kans(k.laag, k.hoog, lv(p))) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.dief.valletje");
            sl.playSound(null, pl.anker, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 1f, 0.8f);
            GsSchade.opSpeler(p, null, k.tikMin + p.getRandom().nextInt(k.tikMax - k.tikMin + 1), GsAanvalType.ONWEERBAAR);
            verdoof(p, 2);
            return false;
        }
        ItemStack buit = rol(k.buit(), p.getRandom());
        if (buit != null) {
            GsInventaris.voegToe(p, buit);
        }
        GsSkills.geefXp(p, GsSkill.DIEVERIJ, k.xp);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.dief.kist_open", buit != null ? buit.getHoverName() : Component.empty()));
        d.maakLeeg(sl, pl.id, k.leeg);
        DorpBouw.kistOpen(sl, pl, true);
        nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld(p, "kist." + k.id);   // (golf 3 tutorial: listening hook)
        return false;
    }
}
