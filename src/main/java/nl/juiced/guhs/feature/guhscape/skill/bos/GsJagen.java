package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape Jagen, level 1-20ish, kept simple (MECHANIEK 4.6): you lay a vogelstrik or a kooival on your own tile inside a jaagveld
 * ("Zetten" in the inventory, 2 ticks, then a step aside). Every 2 ticks a creature of that field may come by and the trap rolls
 * (4.1); caught = the trap shows it; "Controleren" gives the loot + XP and the trap back, "Vrijlaten" only a little XP ("Je zegt de
 * kwetterpieper gedag."). An empty trap collapses after 100 ticks (it lies on the ground again). Max traps: 1 + Jagen/20 (max 5).
 * The creatures never show dying: they are caught, and plucked or let go. Kwetterpieper, Patrijs and the Wolpluisje (our own fluffy
 * rodent that lives off the sheep's loose wool) are the first three.
 */
public final class GsJagen {
    public static final int CHECK_TICKS = 2, INSTORT_TICKS = 100, ZET_TICKS = 2;
    /** Chance per check that a creature comes by the trap at all. */
    public static final double LANGS_KANS = 0.25;

    public enum ValSoort {
        STRIK(() -> GsBosItems.STRIK.get(), () -> GsBosItems.VOGELSTRIK_GEZET.get()),
        KOOIVAL(() -> GsBosItems.KOOIVAL.get(), () -> GsBosItems.KOOIVAL_GEZET.get());

        public final Supplier<Item> item;
        public final Supplier<Block> blok;

        ValSoort(Supplier<Item> item, Supplier<Block> blok) {
            this.item = item;
            this.blok = blok;
        }

        @Nullable
        public static ValSoort van(Item i) {
            for (ValSoort s : values()) {
                if (s.item.get() == i) {
                    return s;
                }
            }
            return null;
        }

        @Nullable
        public static ValSoort van(BlockState s) {
            for (ValSoort v : values()) {
                if (s.is(v.blok.get())) {
                    return v;
                }
            }
            return null;
        }
    }

    /** A creature: id, trap, Jagen level, base XP, chance laag/hoog. */
    public enum Beest {
        KWETTERPIEPER("kwetterpieper", ValSoort.STRIK, 1, 34, 80, 256),
        PATRIJS("patrijs", ValSoort.STRIK, 9, 48, 60, 220),
        WOLPLUISJE("wolpluisje", ValSoort.KOOIVAL, 15, 70, 48, 200);

        public final String id;
        public final ValSoort val;
        public final int level, laag, hoog;
        public final double xp;

        Beest(String id, ValSoort val, int level, double xp, int laag, int hoog) {
            this.id = id;
            this.val = val;
            this.level = level;
            this.xp = xp;
            this.laag = laag;
            this.hoog = hoog;
        }

        public GsEis eis() {
            return new GsEis(GsSkill.JAGEN, level);
        }

        /** What "Controleren" gives. */
        public List<ItemStack> buit(RandomSource r) {
            List<ItemStack> l = new ArrayList<>();
            switch (this) {
                case KWETTERPIEPER -> l.add(new ItemStack(GsBosItems.VEER.get(), 3 + r.nextInt(4)));
                case PATRIJS -> {
                    l.add(new ItemStack(GsBosItems.VEER.get(), 5 + r.nextInt(6)));
                    l.add(new ItemStack(GsBosItems.GERECHTEN.get("patrijs").rauw().get()));
                }
                case WOLPLUISJE -> l.add(new ItemStack(GsBosItems.WOLPLUISVACHTJE.get()));
            }
            return l;
        }
    }

    /** A hunting field: a box in the world and the creatures that live there. */
    public record Jaagveld(String naam, AABB doos, List<Beest> beesten) {
        public boolean bevat(BlockPos p) {
            return doos.contains(Vec3.atCenterOf(p));
        }
    }

    /** The fields (set by {@link GsBosWereld}: Knabbelstede's Schapenwei edge and the test area). */
    public static final List<Jaagveld> VELDEN = new ArrayList<>();

    private GsJagen() {
    }

    public static int maxVallen(int jagen) {
        return Math.min(5, 1 + jagen / 20);
    }

    @Nullable
    public static Jaagveld veld(BlockPos p) {
        for (Jaagveld v : VELDEN) {
            if (v.bevat(p)) {
                return v;
            }
        }
        return null;
    }

    /** "Zetten" from the inventory (slot {@code vak}). */
    public static void zetVanuit(ServerPlayer p, int vak) {
        ItemStack s = GsInventaris.vak(p, vak);
        ValSoort soort = ValSoort.van(s.getItem());
        if (soort == null || !GsKern.isInGuhscape(p)) {
            return;
        }
        GsTick.vervang(p, new Zet(soort));
    }

    /** Why a trap can't go on this tile (lang key), or null. */
    @Nullable
    static String magZetten(ServerPlayer p, ServerLevel level, BlockPos tile, ValSoort soort) {
        if (veld(tile) == null) {
            return "gui.guhs.guhscape.bos.jagen.geen_veld";
        }
        GsBosData d = GsBosData.van(level);
        if (d.vallenVan(p.getUUID()) >= maxVallen(nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.JAGEN))) {
            return "gui.guhs.guhscape.bos.jagen.te_veel";
        }
        BlockState s = level.getBlockState(tile);
        if (d.valOp(tile) != null || d.vuurOp(tile) != null || !(s.isAir() || s.canBeReplaced()) || !level.getFluidState(tile).isEmpty()) {
            return "gui.guhs.guhscape.bos.jagen.hier_niet";
        }
        return null;
    }

    /** Laying a trap on your own tile (2 ticks), then a step aside. */
    public static final class Zet implements GsActie {
        private final ValSoort soort;
        private long klaarOp = -1;

        public Zet(ValSoort soort) {
            this.soort = soort;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (!(p.level() instanceof ServerLevel level)) {
                return Stand.KLAAR;
            }
            BlockPos tile = GsTick.loper(p).tile;
            if (klaarOp < 0) {
                String fout = magZetten(p, level, tile, soort);
                if (fout != null) {
                    GsBericht.stuur(p, fout);
                    return Stand.KLAAR;
                }
                klaarOp = tick + ZET_TICKS;
                p.swing(InteractionHand.MAIN_HAND, true);
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.jagen.zetten." + soort.name().toLowerCase());
                return Stand.BEZIG;
            }
            if (tick < klaarOp) {
                return Stand.BEZIG;
            }
            if (magZetten(p, level, tile, soort) != null || !GsInventaris.verwijder(p, soort.item.get(), 1)) {
                return Stand.KLAAR;
            }
            level.setBlock(tile, soort.blok.get().defaultBlockState(), Block.UPDATE_ALL);
            GsBosData d = GsBosData.van(level);
            d.vallen.add(new GsBosData.Val(tile, p.getUUID(), soort, level.getGameTime()));
            d.setDirty();
            nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld(p, "val.gezet");   // (golf 3 tutorial: listening hook)
            level.playSound(null, tile, SoundEvents.TRIPWIRE_ATTACH, SoundSource.PLAYERS, 0.6f, 1.0f);
            BlockPos opzij = GsVuurmaken.stapOpzij(level, tile);
            if (opzij != null) {
                GsTick.plan(p, new GsActies.Loop(opzij));
            }
            return Stand.KLAAR;
        }
    }

    /** "Controleren" / "Vrijlaten" / "Weghalen" at a trap: walk next to it, then one tick. */
    public static final class Haal implements GsActie {
        private final BlockPos pos;
        private final boolean vrijlaten;

        public Haal(BlockPos pos, boolean vrijlaten) {
            this.pos = pos.immutable();
            this.vrijlaten = vrijlaten;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (!(p.level() instanceof ServerLevel level)) {
                return Stand.KLAAR;
            }
            GsBosData d = GsBosData.van(level);
            GsBosData.Val v = d.valOp(pos);
            if (v == null) {
                return Stand.KLAAR;
            }
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.afstand(t, pos) <= 1 && Math.abs(t.getY() - pos.getY()) <= 1, pos, pos);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(Vec3.atCenterOf(pos));
            if (!v.eigenaar.equals(p.getUUID())) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.jagen.niet_jouw");
                return Stand.KLAAR;
            }
            List<ItemStack> krijg = new ArrayList<>();
            krijg.add(new ItemStack(v.soort.item.get()));
            Beest b = v.vangst;
            if (b != null && !vrijlaten) {
                krijg.addAll(b.buit(p.getRandom()));
            }
            int nodig = 0;
            for (ItemStack s : krijg) {
                nodig += GsInventaris.stapelbaar(s) && GsInventaris.aantal(p, s.getItem()) > 0 ? 0 : GsInventaris.stapelbaar(s) ? 1 : s.getCount();
            }
            if (GsInventaris.vrijeVakken(p) < nodig) {
                GsBericht.stuur(p, "gui.guhs.guhscape.inventaris_vol");
                return Stand.KLAAR;
            }
            p.swing(InteractionHand.MAIN_HAND, true);
            haalWeg(level, d, v);
            for (ItemStack s : krijg) {
                GsInventaris.voegToe(p, s);
            }
            if (b == null) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.jagen.weg." + v.soort.name().toLowerCase());
            } else if (vrijlaten) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.jagen.vrij." + b.id);
                GsSkills.geefXp(p, GsSkill.JAGEN, b.xp / 4);
            } else {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.jagen.buit." + b.id);
                GsSkills.geefXp(p, GsSkill.JAGEN, b.xp);
            }
            l.kijkNaar(null);
            return Stand.KLAAR;
        }
    }

    /** The trap block goes and the entry too (nothing is given). */
    static void haalWeg(ServerLevel level, GsBosData d, GsBosData.Val v) {
        if (ValSoort.van(level.getBlockState(v.pos)) != null) {
            level.setBlock(v.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        d.vallen.remove(v);
        d.setDirty();
    }

    /** The trap falls over / its owner left: it lies on its tile as a ground item again. */
    static void valOm(ServerLevel level, GsBosData d, GsBosData.Val v) {
        haalWeg(level, d, v);
        GsKippen.leg(level, Vec3.atBottomCenterOf(v.pos), new ItemStack(v.soort.item.get()));
    }

    /** Every game tick: owners gone, collapsing, and every 2 ticks a roll per empty trap. */
    static void tick(ServerLevel level, long nu) {
        GsBosData d = GsBosData.van(level);
        if (d.vallen.isEmpty()) {
            return;
        }
        long tijd = level.getGameTime();
        for (GsBosData.Val v : new ArrayList<>(d.vallen)) {
            if (!level.isLoaded(v.pos)) {
                continue;
            }
            ServerPlayer eigenaar = level.getServer().getPlayerList().getPlayer(v.eigenaar);
            if (eigenaar == null || eigenaar.level() != level) {
                valOm(level, d, v);
                continue;
            }
            if (v.vangst != null || nu % CHECK_TICKS != 0) {
                continue;
            }
            if (tijd - v.gezetOp > (long) INSTORT_TICKS * GsTick.SERVER_TICKS) {
                valOm(level, d, v);
                GsBericht.stuur(eigenaar, "gui.guhs.guhscape.bos.jagen.ingestort." + v.soort.name().toLowerCase());
                continue;
            }
            rol(level, d, v, eigenaar);
        }
    }

    /** One check of an empty trap: maybe a creature comes by, then the catch roll. */
    static void rol(ServerLevel level, GsBosData d, GsBosData.Val v, ServerPlayer eigenaar) {
        Jaagveld veld = veld(v.pos);
        RandomSource r = level.getRandom();
        if (veld == null || r.nextDouble() >= LANGS_KANS) {
            return;
        }
        int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(eigenaar, GsSkill.JAGEN);
        List<Beest> kan = new ArrayList<>();
        for (Beest b : veld.beesten()) {
            if (b.val == v.soort && b.level <= lv) {
                kan.add(b);
            }
        }
        if (kan.isEmpty()) {
            return;
        }
        Beest b = kan.get(r.nextInt(kan.size()));
        if (r.nextDouble() >= GsEis.kans(b.laag, b.hoog, lv)) {
            return;
        }
        vang(level, d, v, b);
        GsBericht.stuur(eigenaar, Component.translatable("gui.guhs.guhscape.bos.jagen.gevangen." + b.id));
    }

    /** Something is caught: the trap shows it (also used by the tests). */
    static void vang(ServerLevel level, GsBosData d, GsBosData.Val v, Beest b) {
        v.vangst = b;
        d.setDirty();
        BlockState s = level.getBlockState(v.pos);
        if (ValSoort.van(s) != null) {
            level.setBlock(v.pos, s.setValue(GsValBlok.VOL, true), Block.UPDATE_ALL);
        }
        level.playSound(null, v.pos, b.val == ValSoort.STRIK ? SoundEvents.BAT_TAKEOFF : SoundEvents.RABBIT_HURT, SoundSource.NEUTRAL, 0.4f, 1.6f);
    }

    /** A player logs out or leaves Guhscape: their traps lie on the ground again. */
    static void eigenaarWeg(ServerLevel level, ServerPlayer p) {
        GsBosData d = GsBosData.van(level);
        for (GsBosData.Val v : new ArrayList<>(d.vallen)) {
            if (v.eigenaar.equals(p.getUUID())) {
                valOm(level, d, v);
            }
        }
    }
}
