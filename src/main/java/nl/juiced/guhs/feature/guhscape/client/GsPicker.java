package nl.juiced.guhs.feature.guhscape.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied;

/**
 * What is under the cursor: a ray from the camera through the mouse ({@link GsCamera#straal}), checked against the Guhscape creatures,
 * the items on the ground, the trees, the bank booth and the ground (the tile you would walk to).
 */
public final class GsPicker {
    public static final double BEREIK = 90;

    public enum Soort {
        KIP, ITEM, BOOM, STRONK, LOKET
    }

    /** Something to click: a kind, the entity (creatures, items) or block, how far along the ray. */
    public record Doel(Soort soort, @Nullable Entity entity, BlockPos pos, double afstand) {
    }

    /** All of it: the targets (nearest first) and the tile under the cursor (null: the sky). */
    public record Resultaat(List<Doel> doelen, @Nullable BlockPos tile) {
        public static final Resultaat LEEG = new Resultaat(List.of(), null);
    }

    private GsPicker() {
    }

    public static Resultaat onder(double guiX, double guiY) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return Resultaat.LEEG;
        }
        Vec3[] s = GsCamera.straal(guiX, guiY);
        Vec3 van = s[0], naar = van.add(s[1].scale(BEREIK));
        BlockHitResult blok = clip(level, new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, mc.player), mc.player.blockPosition());
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? BEREIK : blok.getLocation().distanceTo(van);
        List<Doel> doelen = new ArrayList<>();
        BlockPos tile = null;
        if (blok.getType() == HitResult.Type.BLOCK) {
            BlockPos b = blok.getBlockPos();
            BlockState st = level.getBlockState(b);
            Soort soort = blokSoort(level, b, st);
            if (soort != null) {
                doelen.add(new Doel(soort, null, b, blokAfstand));
            }
            if (st.getCollisionShape(level, b).isEmpty()) {
                tile = b;   // (a flower, short grass, water: that tile itself)
            } else {
                tile = blok.getDirection() == Direction.UP ? b.above() : b.relative(blok.getDirection());
            }
        }
        // creatures and items along the ray (items count a little wider: they are small)
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(BEREIK, blokAfstand + 2)))).inflate(1.5);
        for (Entity e : level.getEntities((Entity) null, zoek, e -> e instanceof nl.juiced.guhs.feature.guhscape.gevecht.GsVechter || e instanceof ItemEntity)) {
            if (e instanceof net.minecraft.world.entity.LivingEntity k && (k.isDeadOrDying() || k.isRemoved())
                    || !zichtbaar(e)) {   // (wereldbeeld: above your storey)
                continue;
            }
            AABB doos = e.getBoundingBox().inflate(e instanceof ItemEntity ? 0.3 : 0.12);
            Optional<Vec3> raak = doos.clip(van, naar);
            if (doos.contains(van)) {
                continue;
            }
            boolean opTile = e instanceof ItemEntity && tile != null && e.blockPosition().getX() == tile.getX() && e.blockPosition().getZ() == tile.getZ();
            if (raak.isPresent() && raak.get().distanceTo(van) <= blokAfstand + 0.6) {
                doelen.add(new Doel(e instanceof nl.juiced.guhs.feature.guhscape.gevecht.GsVechter ? Soort.KIP : Soort.ITEM, e, e.blockPosition(), raak.get().distanceTo(van)));
            } else if (opTile) {
                doelen.add(new Doel(Soort.ITEM, e, e.blockPosition(), blokAfstand + 0.01));
            }
        }
        // creatures first, then items, then things in the world; nearest first within a kind
        doelen.sort(Comparator.comparingInt((Doel d) -> d.soort == Soort.KIP ? 0 : d.soort == Soort.ITEM ? 1 : 2).thenComparingDouble(Doel::afstand));
        return new Resultaat(doelen, tile);
    }

    /**
     * The ray against the world as the player sees it (EVERY Guhscape picker uses this, golf 5 invoer): straight through every
     * block that is not drawn (wereldbeeld's hidden roofs / upper floors / leaves, the exact rule of the mesh), and (golf 4
     * samenvoeg, as lader) under a ceiling (a cave, the Molshopengangen, the Wormgangen) also through everything from 3 above the
     * feet up: the camera sits inside the rock above, so else "Lopen hier" aims at a tile on top of the ceiling. Both at once
     * (indoors with daken verbergen the cut is feet + 2: that row of wall is not drawn, so not clickable either).
     */
    public static BlockHitResult clip(ClientLevel level, ClipContext ctx, BlockPos voet) {
        return nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken.clip(level, ctx, plafond(level, voet));
    }

    /** {@link #clip} from your own feet. */
    public static BlockHitResult clip(ClientLevel level, ClipContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? level.clip(ctx) : clip(level, ctx, mc.player.blockPosition());
    }

    /** {@link #clip} along a ray from {@code van} to {@code naar}: outlines, no fluids (most pickers). */
    public static BlockHitResult clip(ClientLevel level, Vec3 van, Vec3 naar) {
        return clip(level, van, naar, ClipContext.Fluid.NONE);
    }

    public static BlockHitResult clip(ClientLevel level, Vec3 van, Vec3 naar, ClipContext.Fluid vloeistof) {
        Minecraft mc = Minecraft.getInstance();
        return clip(level, new ClipContext(van, naar, ClipContext.Block.OUTLINE, vloeistof, mc.player));
    }

    /** May the mouse hit this creature / item? Not when it is not drawn (it stands on a hidden floor). */
    public static boolean zichtbaar(Entity e) {
        return !nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken.entityVerborgen(e);
    }

    /** The first y that is see-through because of a ceiling over your head, or MAX_VALUE. */
    static int plafond(net.minecraft.world.level.Level level, BlockPos voet) {
        return onderPlafond(level, voet) ? voet.getY() + 3 : Integer.MAX_VALUE;
    }

    /** Is there something solid over the head (2..12 above the feet)? */
    public static boolean onderPlafond(net.minecraft.world.level.Level level, BlockPos voet) {
        for (int dy = 2; dy <= 12; dy++) {
            if (level.getBlockState(voet.above(dy)).isSolidRender()) {
                return true;
            }
        }
        return false;
    }

    /** A tree, a stump or the bank booth? */
    @Nullable
    static Soort blokSoort(ClientLevel level, BlockPos b, BlockState st) {
        for (GsBoom.Soort s : GsBoom.Soort.values()) {
            if (st.is(s.log)) {
                BlockState boven = level.getBlockState(b.above());
                BlockState onder = level.getBlockState(b.below());
                return boven.is(s.log) || boven.is(s.blad) || onder.is(s.log) ? Soort.BOOM : Soort.STRONK;
            }
            if (st.is(s.blad)) {
                return Soort.BOOM;
            }
        }
        if (GsTestgebied.isLoket(level, b)) {
            return Soort.LOKET;
        }
        return null;
    }

    /** The kind of tree (for its name) of a tree block. */
    @Nullable
    static GsBoom.Soort boomSoort(ClientLevel level, BlockPos b) {
        BlockState st = level.getBlockState(b);
        for (GsBoom.Soort s : GsBoom.Soort.values()) {
            if (st.is(s.log) || st.is(s.blad)) {
                return s;
            }
        }
        return null;
    }
}
