package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape Koken, level 1-40: raw food on a fire (a lit campfire, also the ones Vuurmaken leaves) or a fornuis (a smoker or furnace
 * block; burns less). One item per 4 ticks until that raw food is gone (MECHANIEK 4.3, a ZWAK "make all"). The burn chance falls with
 * your level and is 0 from the dish's "stop" level on (SKILLS: kook-level + 15..30). Bread and the vispasteitje bake on a fornuis only.
 * <p>Combining (use item on item, no tick cost): meel + emmer water = brooddeeg (+ the empty bucket); brooddeeg + a cooked river fish
 * (grondel, voorn, forel) = rauw vispasteitje (Koken 20).
 */
public final class GsKoken {
    public static final int KOOK_TICKS = 4;
    /** A fornuis counts as this many levels higher for burning (it burns less). */
    public static final int FORNUIS_BONUS = 5;
    /** Item ids of other agents: the meel (molen, quests) and the buckets. */
    public static final String MEEL = "guhs:gs_pot_meel", POT = "guhs:gs_pot", EMMER_WATER = "guhs:gs_emmer_water", EMMER = "guhs:gs_emmer";

    /**
     * A dish: id (GsBosItems.GERECHTEN), Koken level, the level from which it never burns (fire; a fornuis reaches it
     * {@link #FORNUIS_BONUS} levels sooner), base XP, fornuis only, and the raw items (ids) it is made from.
     */
    public enum Gerecht {
        GARNALEN("garnalen", 1, 34, 30, false),
        KIP("kip", 1, 34, 30, false, "guhs:gs_rauwe_kip", "minecraft:chicken"),
        VLEES("vlees", 1, 34, 30, false, "guhs:gs_rauw_vlees", "minecraft:beef"),
        BROOD("brood", 1, 35, 40, true, "guhs:gs_brooddeeg"),
        GRONDEL("grondel", 5, 38, 40, false),
        PATRIJS("patrijs", 9, 40, 50, false),
        VOORN("voorn", 10, 41, 50, false),
        STEKELBAARS("stekelbaars", 15, 34, 30, false),
        FOREL("forel", 20, 50, 70, false),
        VISPASTEITJE("vispasteitje", 20, 52, 110, true),
        SNOEK("snoek", 25, 52, 80, false),
        ZALM("zalm", 30, 58, 90, false),
        KNIJPKREEFT("knijpkreeft", 35, 64, 100, false),
        PALING("paling", 40, 70, 110, false);

        public final String id;
        public final int level, stop;
        public final double xp;
        public final boolean alleenFornuis;
        private final String[] rauwIds;

        Gerecht(String id, int level, int stop, double xp, boolean alleenFornuis, String... rauwIds) {
            this.id = id;
            this.level = level;
            this.stop = stop;
            this.xp = xp;
            this.alleenFornuis = alleenFornuis;
            this.rauwIds = rauwIds;
        }

        public GsEis eis() {
            return new GsEis(GsSkill.KOKEN, level);
        }

        public Item gaar() {
            return GsBosItems.GERECHTEN.get(id).gaar().get();
        }

        public Item verbrand() {
            return GsBosItems.GERECHTEN.get(id).verbrand().get();
        }

        /** The raw items this dish is cooked from (only the ones that are registered). */
        public List<Item> rauw() {
            List<Item> l = new ArrayList<>();
            var eigen = GsBosItems.GERECHTEN.get(id).rauw();
            if (eigen != null) {
                l.add(eigen.get());
            }
            for (String s : rauwIds) {
                Item i = GsBosItems.item(s);
                if (i != null) {
                    l.add(i);
                }
            }
            return l;
        }

        /**
         * The chance not to burn it at Koken level {@code lv} (MECHANIEK 4.1 shape): ~55 % at the dish's own level, 100 % at its stop
         * level; a fornuis counts {@link #FORNUIS_BONUS} levels higher.
         */
        public double kans(int lv, boolean fornuis) {
            double helling = 115.0 / Math.max(1, stop - level);
            int laag = (int) Math.round(140 - helling * (level - 1));
            int hoog = (int) Math.round(140 + helling * (99 - level));
            return GsEis.kans(laag, hoog, lv + (fornuis ? FORNUIS_BONUS : 0));
        }

        /** The dish this raw item cooks into, or null. */
        @Nullable
        public static Gerecht van(Item rauw) {
            for (Gerecht g : values()) {
                if (g.rauw().contains(rauw)) {
                    return g;
                }
            }
            return null;
        }
    }

    /** What you cook on. */
    public enum Bron {
        VUUR, FORNUIS
    }

    private GsKoken() {
    }

    /** Is this block something to cook on (a lit campfire = fire, a smoker/furnace = fornuis)? */
    @Nullable
    public static Bron bron(BlockState s) {
        if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) {
            return Bron.VUUR;
        }
        if (s.is(Blocks.SMOKER) || s.is(Blocks.FURNACE)) {
            return Bron.FORNUIS;
        }
        return null;
    }

    /** The first raw item in the bag that can be cooked (slot order), or null. */
    @Nullable
    static Item eersteRauw(ServerPlayer p) {
        for (ItemStack s : GsInventaris.vakken(p)) {
            if (!s.isEmpty() && Gerecht.van(s.getItem()) != null) {
                return s.getItem();
            }
        }
        return null;
    }

    /** "Koken" on a fire/fornuis: cook {@code rauw} (null = the first raw food in the bag). */
    static void begin(ServerPlayer p, BlockPos bron, @Nullable Item rauw) {
        Item r = rauw != null ? rauw : eersteRauw(p);
        if (r == null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.niks");
            return;
        }
        Gerecht g = Gerecht.van(r);
        if (g == null) {
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.kan_niet");
            return;
        }
        GsTick.vervang(p, new Kook(bron, g, r));
    }

    /** Cooking one kind of raw food, one per 4 ticks, until it is gone. */
    public static final class Kook implements GsActie {
        private final BlockPos bron;
        private final Gerecht gerecht;
        private final Item rauw;
        private boolean begonnen;

        public Kook(BlockPos bron, Gerecht gerecht, Item rauw) {
            this.bron = bron.immutable();
            this.gerecht = gerecht;
            this.rauw = rauw;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            Level level = p.level();
            Bron b = bron(level.getBlockState(bron));
            if (b == null) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.vuur_uit");
                return Stand.KLAAR;
            }
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, bron) || (GsPad.afstand(t, bron) == 1 && Math.abs(t.getY() - bron.getY()) <= 1),
                    bron, bron);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(Vec3.atCenterOf(bron));
            if (!begonnen) {
                if (!gerecht.eis().heeft(p)) {
                    GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.bos.koken.te_laag", gerecht.level, GsBosItems.naam(gerecht.gaar())));
                    return Stand.KLAAR;
                }
                if (gerecht.alleenFornuis && b != Bron.FORNUIS) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.alleen_fornuis");
                    return Stand.KLAAR;
                }
                begonnen = true;
                l.actieBegin = tick;
                l.rolTimer = Math.max(tick + 1, l.rolTimer);
            }
            if (tick < l.rolTimer) {
                return Stand.BEZIG;
            }
            if (GsInventaris.aantal(p, rauw) <= 0) {
                l.kijkNaar(null);
                return Stand.KLAAR;
            }
            l.rolTimer = tick + KOOK_TICKS;
            kookEen(p, b);
            if (GsInventaris.aantal(p, rauw) <= 0) {
                l.kijkNaar(null);
                return Stand.KLAAR;
            }
            return Stand.BEZIG;
        }

        private void kookEen(ServerPlayer p, Bron b) {
            if (!GsInventaris.verwijder(p, rauw, 1)) {
                return;
            }
            p.swing(InteractionHand.MAIN_HAND, true);
            int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.KOKEN);
            boolean gelukt = p.getRandom().nextDouble() < gerecht.kans(lv, b == Bron.FORNUIS);
            GsInventaris.voegToe(p, new ItemStack(gelukt ? gerecht.gaar() : gerecht.verbrand()));
            if (gelukt) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.bos.koken.gelukt", GsBosItems.naam(gerecht.gaar())));
                GsSkills.geefXp(p, GsSkill.KOKEN, gerecht.xp);
                p.level().playSound(null, bron, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 1.2f);
            } else {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.bos.koken.verbrand", GsBosItems.naam(gerecht.gaar())));
                p.level().playSound(null, bron, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.4f);
                if (p.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SMOKE, bron.getX() + 0.5, bron.getY() + 1.0, bron.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.01);
                }
            }
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    // ---- combining ------------------------------------------------------------------------------------------------------------

    /** Use a on b (either order): a Koken combination? True = handled (made, or a message why not). */
    static boolean combineer(ServerPlayer p, Item a, Item b) {
        Item meel = GsBosItems.item(MEEL), water = GsBosItems.item(EMMER_WATER);
        if (meel != null && water != null && paar(a, b, meel, water)) {
            GsInventaris.verwijder(p, meel, 1);
            GsInventaris.verwijder(p, water, 1);
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.BROODDEEG.get()));
            Item emmer = GsBosItems.item(EMMER), pot = GsBosItems.item(POT);
            if (emmer != null) {
                GsInventaris.voegToe(p, new ItemStack(emmer));
            }
            if (pot != null) {
                GsInventaris.voegToe(p, new ItemStack(pot));   // (the pot of flour leaves an empty pot)
            }
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.deeg");
            return true;
        }
        Item deeg = GsBosItems.BROODDEEG.get();
        Item vis = a == deeg ? b : b == deeg ? a : null;
        if (vis != null && pasteivis(vis)) {
            if (nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.KOKEN) < Gerecht.VISPASTEITJE.level) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.bos.koken.te_laag", Gerecht.VISPASTEITJE.level,
                        GsBosItems.naam(Gerecht.VISPASTEITJE.gaar())));
                return true;
            }
            GsInventaris.verwijder(p, deeg, 1);
            GsInventaris.verwijder(p, vis, 1);
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.GERECHTEN.get("vispasteitje").rauw().get()));
            GsBericht.stuur(p, "gui.guhs.guhscape.bos.koken.pasteitje");
            return true;
        }
        return false;
    }

    /** The cooked river fish that go into a vispasteitje. */
    static boolean pasteivis(Item i) {
        return i == Gerecht.GRONDEL.gaar() || i == Gerecht.VOORN.gaar() || i == Gerecht.FOREL.gaar();
    }

    static boolean paar(Item a, Item b, Item x, Item y) {
        return (a == x && b == y) || (a == y && b == x);
    }
}
