package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.wereld.Later;

/**
 * Zone 10, hall 3 Dieptal (slice hal3): the liftkooi of De Lichtschacht (BOUWPLAN10 BESLOTEN B2). The world is built by
 * {@code tools/vadsrijk/zone10/hal_3.py}: a square well 9 x 9 from terrace 94 to De Platte Top (y 262) with a spiral stair of half steps along the
 * walls (the walking route) and in the middle a cage of iron bars at both ends. Right-click the cage (or the chain, the bars, its grate) at one end:
 * a short ride scene with the camera along the shaft (never a free teleport), then you stand in the cage at the other end. Works for everyone, any
 * time (the stair is the same way on foot).
 */
public final class Z10Hal3 {
    /** Stand spots in the middle of the cage: bottom (terrace 94) and top (De Platte Top, inside the shaft house). */
    public static final BlockPos KOOI_ONDER = new BlockPos(5076, 94, -2903), KOOI_BOVEN = new BlockPos(5076, 262, -2903);
    /** How far (horizontally) from the cage's middle a click still rides; and the height window above the stand spot. */
    static final int KLIK_RUIM = 3, KLIK_ONDER = -2, KLIK_BOVEN = 5;

    private Z10Hal3() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.RightClickBlock e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND || !Vadsrijk.in(p)) {
                return;
            }
            Boolean omhoog = stop(e.getPos());
            if (omhoog != null && rijd(p, omhoog)) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
    }

    /** Which way a click on this block rides: true = up (bottom cage), false = down (top cage), null = not the lift. */
    @Nullable
    public static Boolean stop(BlockPos pos) {
        for (boolean onder : new boolean[] {true, false}) {
            BlockPos s = onder ? KOOI_ONDER : KOOI_BOVEN;
            int dy = pos.getY() - s.getY();
            if (Math.abs(pos.getX() - s.getX()) <= KLIK_RUIM && Math.abs(pos.getZ() - s.getZ()) <= KLIK_RUIM && dy >= KLIK_ONDER && dy <= KLIK_BOVEN) {
                return onder;
            }
        }
        // the chain in the middle of the well counts all the way up: ride from the nearer end
        if (pos.getX() == KOOI_ONDER.getX() && pos.getZ() == KOOI_ONDER.getZ() && pos.getY() > KOOI_ONDER.getY() && pos.getY() < KOOI_BOVEN.getY()) {
            return pos.getY() - KOOI_ONDER.getY() < KOOI_BOVEN.getY() - pos.getY();
        }
        return null;
    }

    /** Ride the cage up (omhoog) or down: a camera scene along the shaft, then the player stands in the other cage. */
    public static boolean rijd(ServerPlayer p, boolean omhoog) {
        if (!(p.level() instanceof ServerLevel sl) || RijkScenes.bezig(p)) {
            return false;
        }
        Vec3 van = Vec3.atBottomCenterOf(omhoog ? KOOI_ONDER : KOOI_BOVEN);
        Vec3 naar = Vec3.atBottomCenterOf(omhoog ? KOOI_BOVEN : KOOI_ONDER);
        int duur = 140;
        RijkScene.Builder b = RijkScene.maak("vr_zone10_hal3_liftkooi", duur);
        for (int i = 0; i <= 4; i++) {
            double f = i / 4.0;
            Vec3 c = van.lerp(naar, f).add(2.6, 1.6, 2.6);
            b.camera((int) Math.round(f * (duur - 2)), c, c.add(-2.6, omhoog ? 6 : -6, -2.6));
        }
        b.titel("vadsrijk.zone10hallen.hal3.lift.titel", omhoog ? "vadsrijk.zone10hallen.hal3.lift.omhoog" : "vadsrijk.zone10hallen.hal3.lift.omlaag",
                10, 60, 0xFFD27A);
        RijkScenes.speel(p, b.bouw());
        sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1f, 0.7f);
        Later.na(duur / 2, () -> sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1f, 0.8f));
        for (int t = 20; t <= duur; t += 40) {
            Later.na(t, () -> zet(p, naar));
        }
        Later.na(duur, () -> zet(p, naar));
        return true;
    }

    static void zet(ServerPlayer p, Vec3 a) {
        if (p.isRemoved() || !(p.level() instanceof ServerLevel sl) || p.position().distanceToSqr(a) < 0.5) {
            return;
        }
        p.teleport(new TeleportTransition(sl, a, Vec3.ZERO, p.getYRot(), p.getXRot(), TeleportTransition.DO_NOTHING));
        p.resetFallDistance();
    }
}
