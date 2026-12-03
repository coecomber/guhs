package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;

/**
 * Zone 10 raid: Knus' cushions (SPELEN10 5, "de kern"). Everybody carries ONE big cushion through the whole raid ({@link Item}, a
 * {@link LeenItem}: never dropped, never worth anything, gone as soon as you are out of the raid). Right mouse button = put it down where you look
 * (or at your feet); after 20 s (solo in the last fight 12 s) you may take a new one from a cushion basket. A cushion lies where it lies: the
 * presses can't pick it up; a blow flattens it.
 */
public final class Kussens {
    /** Next game time a player may take one from a basket. */
    private static final Map<UUID, Long> KLAAR = new HashMap<>();
    private static final Set<UUID> LIGGEN = new LinkedHashSet<>();
    /** Somebody put a cushion down (the stops listen: the press stops, the ceiling waits). */
    public static final List<Consumer<Kussen>> GELEGD = new CopyOnWriteArrayList<>();
    /** Gametests. */
    public static int gelegd;

    private Kussens() {
    }

    /** The cushion item: a loan thing of the raid. */
    public static class Item extends LeenItem {
        public Item(Properties p) {
            super(p, false, ItemUseAnimation.NONE);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer p && level instanceof ServerLevel sl) {
                ItemStack s = p.getItemInHand(hand);
                if (leg(sl, p) != null) {
                    s.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
            if (entity instanceof ServerPlayer p && !(Z10Raid.inGroep(p) && Z10Raid.inPers(p)) && !Z10Raid.DEV_MEE.contains(p.getUUID())) {
                stack.setCount(0);
            }
        }
    }

    public static boolean heeft(ServerPlayer p) {
        return LeenItem.heeft(p, Z10RaidRegistry.KUSSEN_ITEM.get());
    }

    /** Gives one (true) when the player has none and there is room in the bag. */
    static boolean geef(ServerPlayer p) {
        if (heeft(p) || LeenItem.vrij(p) <= 0) {
            return false;
        }
        return p.getInventory().add(new ItemStack(Z10RaidRegistry.KUSSEN_ITEM.get()));
    }

    /** Takes every cushion out of the bag (out of the raid, a new start). */
    static void neem(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(Z10RaidRegistry.KUSSEN_ITEM.get())) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** A basket: one cushion, if you have none and your wait is over. */
    static boolean pak(ServerLevel sl, ServerPlayer p, int n, int halte) {
        long nu = sl.getGameTime();
        if (heeft(p)) {
            Z10RaidBaas.meld(p, "vadsrijk.zone10raid.kussen.al", ChatFormatting.GRAY);
            return false;
        }
        long k = KLAAR.getOrDefault(p.getUUID(), 0L);
        if (nu < k) {
            Z10RaidBaas.meld(p, "vadsrijk.zone10raid.kussen.wacht", ChatFormatting.GRAY, (k - nu + 19) / 20);
            return false;
        }
        if (!geef(p)) {
            Z10RaidBaas.meld(p, "vadsrijk.zone10raid.kussen.vol", ChatFormatting.RED);
            return false;
        }
        KLAAR.put(p.getUUID(), nu + Z10Schaal.kussenTicks(n, halte));
        sl.playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1f, 1.2f);
        Z10RaidBaas.meld(p, "vadsrijk.zone10raid.kussen.gepakt", ChatFormatting.LIGHT_PURPLE);
        return true;
    }

    /** Where a cushion goes when this player puts it down: the block face it looks at (within 4.5), else at its feet. */
    static Vec3 plek(ServerLevel sl, ServerPlayer p) {
        Vec3 oog = p.getEyePosition(), ver = oog.add(p.getLookAngle().scale(4.5));
        BlockHitResult r = sl.clip(new ClipContext(oog, ver, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (r.getType() == HitResult.Type.BLOCK && r.getDirection() == net.minecraft.core.Direction.UP) {
            return r.getLocation();
        }
        Vec3 v = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.2));
        return new Vec3(v.x, Math.floor(p.getY() + 0.01), v.z);
    }

    /** Puts a cushion down for this player (the item is taken by the caller). */
    @Nullable
    static Kussen leg(ServerLevel sl, ServerPlayer p) {
        return leg(sl, plek(sl, p), p.getUUID(), Z10Raid.groep() == null ? 0 : Z10Raid.groep().halte);
    }

    @Nullable
    static Kussen leg(ServerLevel sl, Vec3 v, @Nullable UUID van, int halte) {
        Kussen k = Kussen.zet(sl, v, van, halte);
        if (k == null) {
            return null;
        }
        LIGGEN.add(k.getUUID());
        gelegd++;
        sl.playSound(null, BlockPos.containing(v), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.2f, 0.8f);
        Vfx.deeltjes(sl, Deeltje.PLUIS, v.add(0, 0.4, 0), 8, 0xFFD8EC, 0.5, 0.03);
        for (Consumer<Kussen> c : GELEGD) {
            c.accept(k);
        }
        return k;
    }

    /** Every whole cushion lying in the raid. */
    static List<Kussen> alle(ServerLevel sl) {
        List<Kussen> l = new ArrayList<>();
        for (UUID u : List.copyOf(LIGGEN)) {
            if (sl.getEntity(u) instanceof Kussen k && k.heel()) {
                l.add(k);
            } else if (!(sl.getEntity(u) instanceof Kussen)) {
                LIGGEN.remove(u);
            }
        }
        return l;
    }

    /** Whole cushions within r (horizontal) of v, |dy| < 3. */
    static List<Kussen> bij(ServerLevel sl, Vec3 v, double r) {
        List<Kussen> l = new ArrayList<>();
        for (Kussen k : alle(sl)) {
            double dx = k.getX() - v.x, dz = k.getZ() - v.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(k.getY() - v.y) < 3) {
                l.add(k);
            }
        }
        return l;
    }

    /** The nearest whole cushion within r of this player (null = none). */
    @Nullable
    static Kussen naast(ServerLevel sl, ServerPlayer p, double r) {
        Kussen best = null;
        double bd = r * r;
        for (Kussen k : alle(sl)) {
            double dx = k.getX() - p.getX(), dz = k.getZ() - p.getZ(), d = dx * dx + dz * dz;
            if (d <= bd && Math.abs(k.getY() - p.getY()) < 2.5) {
                bd = d;
                best = k;
            }
        }
        return best;
    }

    /** Standing on a cushion (half a block up)? */
    static boolean erop(ServerLevel sl, ServerPlayer p) {
        for (Kussen k : alle(sl)) {
            double dx = k.getX() - p.getX(), dz = k.getZ() - p.getZ(), dy = p.getY() - k.getY();
            if (dx * dx + dz * dz <= 1.1 * 1.1 && dy > 0.25 && dy < 1.0) {
                return true;
            }
        }
        return false;
    }

    /**
     * A blow over these players: every whole cushion near one of them takes it for up to two players (then it is flat). Returns the players NOT
     * protected; {@code platgedrukt} gets the number of cushions that went flat.
     */
    static List<ServerPlayer> vang(ServerLevel sl, List<ServerPlayer> wie, double r, int[] platgedrukt) {
        List<ServerPlayer> over = new ArrayList<>();
        Map<UUID, Integer> gevangen = new HashMap<>();
        for (ServerPlayer p : wie) {
            Kussen beste = null;
            double bd = r * r;
            for (Kussen k : alle(sl)) {
                if (gevangen.getOrDefault(k.getUUID(), 0) >= 2) {
                    continue;
                }
                double dx = k.getX() - p.getX(), dz = k.getZ() - p.getZ(), d = dx * dx + dz * dz;
                if (d <= bd && Math.abs(k.getY() - p.getY()) < 2.5) {
                    bd = d;
                    beste = k;
                }
            }
            if (beste == null) {
                over.add(p);
            } else {
                gevangen.merge(beste.getUUID(), 1, Integer::sum);
                Vfx.deeltjes(sl, Deeltje.HART, p.position().add(0, 1.6, 0), 3, 0xFF8AC0, 0.3, 0.03);
            }
        }
        for (UUID u : gevangen.keySet()) {
            if (sl.getEntity(u) instanceof Kussen k) {
                plet(sl, k);
                if (platgedrukt != null) {
                    platgedrukt[0]++;
                }
            }
        }
        return over;
    }

    static void plet(ServerLevel sl, Kussen k) {
        if (!k.heel()) {
            return;
        }
        k.plet();
        sl.playSound(null, k.blockPosition(), SoundEvents.WOOL_FALL, SoundSource.BLOCKS, 1.6f, 0.6f);
        Vfx.deeltjes(sl, Deeltje.PLUIS, k.position().add(0, 0.3, 0), 18, 0xFFE8F4, 0.8, 0.06);
    }

    /** Every cushion away (a new start, a wipe, the end). */
    static void wis(ServerLevel sl) {
        for (UUID u : List.copyOf(LIGGEN)) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        LIGGEN.clear();
    }

    static void vergeet() {
        KLAAR.clear();
        LIGGEN.clear();
    }

    /** Gametests: no waiting at the basket. */
    static void klaarNu(ServerPlayer p) {
        KLAAR.remove(p.getUUID());
    }
}
