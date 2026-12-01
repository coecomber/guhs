package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * Z8-BEWEGING: getting on and off the tracks ({@link Banen}); quest action {@code z8_baan:<rit>}, the stations ({@link Toestellen}) and
 * the dev command all come here. Rules: a trip always ends with the rider on the floor at its end (arriving, sneaking off a swan,
 * logging out, the vehicle disappearing, a crash: at the next login); a cable or slide can not be left halfway; teleporting away
 * (a travel map, flauwvallen) simply ends the trip where the player went.
 */
public final class Z8Banen {
    static final String K = Z8BewegingRegistry.K + "baan.";
    /** Gametests ride in the test level. */
    static boolean test;
    private static long laatsteZwaan;

    private Z8Banen() {
    }

    /** Is this trip open to the player? (the Lange Baan: after its counterweights hang) */
    public static boolean open(ServerPlayer p, String rit) {
        return !rit.equals("lange_baan") || BewegingData.opgelost(p, "hert") || Questlog.klaar(p, "z8_he3_lange_baan");
    }

    /** {@code z8_baan:<rit>}: gets on. Null: not here, not open, unknown, or already riding. */
    @Nullable
    public static BaanZitje start(ServerPlayer p, String id) {
        Banen.Rit r = Banen.van(id);
        if (r == null || !(p.level() instanceof ServerLevel sl) || !(test || Vadsrijk.in(sl)) || p.getVehicle() instanceof BaanZitje || !p.isAlive()) {
            return null;
        }
        if (!open(p, id)) {
            p.sendSystemMessage(Component.translatable(K + "dicht").withStyle(ChatFormatting.GRAY));
            return null;
        }
        double van = r.van();
        long start = sl.getGameTime() + 10;
        if (r.baan().soort == Banen.Soort.ZWAAN) {
            // a garden-swan stop is on the water: whoever is not there boards at the jetty
            Vec3 h = r.baan().op(van);
            if (van > 0 && p.position().distanceToSqr(h) > 40 * 40) {
                van = 0;
            }
            start += Banen.wachttijd(van, start);
            if (start < laatsteZwaan + 70 && start >= laatsteZwaan - 70) {   // (two riders: one after the other)
                start = laatsteZwaan + 70;
            }
            laatsteZwaan = start;
        }
        BaanZitje z = Z8BewegingRegistry.ZITJE.get().create(sl, EntitySpawnReason.EVENT);
        if (z == null) {
            return null;
        }
        p.stopRiding();
        z.zetRit(r, van, start);
        sl.addFreshEntity(z);
        p.teleportTo(sl, z.getX(), z.getY() + 0.2, z.getZ(), java.util.Set.of(), z.getYRot(), 0, true);
        if (!p.startRiding(z, true, true)) {
            z.discard();
            neerzetten(p, r);
            return null;
        }
        BewegingData.zet(p, "rit", id);
        geluid(p, r, 1.5f);
        p.sendSystemMessage(Component.translatable(K + "start." + id).withStyle(ChatFormatting.GOLD));
        return z;
    }

    private static void geluid(ServerPlayer p, Banen.Rit r, float toon) {
        p.level().playSound(null, p.blockPosition(), r.baan().soort == Banen.Soort.ZWAAN ? SoundEvents.BOAT_PADDLE_WATER : SoundEvents.CHAIN_PLACE, SoundSource.AMBIENT,
                0.8f, toon);
    }

    /** The trip is over: down to the floor at its end. */
    static void aangekomen(ServerPlayer p, BaanZitje z) {
        z.uit = true;
        BewegingData.zet(p, "rit", "");
        p.stopRiding();
        neerzetten(p, z.rit());
        geluid(p, z.rit(), 1.0f);
        p.sendSystemMessage(Component.translatable(K + "klaar." + z.rit().baan().soort.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GOLD));
    }

    /** Where a trip puts its rider down. */
    static BlockPos eind(Banen.Rit r) {
        BlockPos b = Banen.plek(r.baan().uit);
        return b != null ? b : BlockPos.containing(r.baan().op(r.baan().lengte()));
    }

    static void neerzetten(ServerPlayer p, Banen.Rit r) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        BlockPos b = eind(r);
        double y = b.getY();
        if (Vadsrijk.in(sl)) {
            sl.getChunk(b);   // (load it: the floor has to be known before the rider lands)
            y = Npcs.vloer(sl, b);
        }
        p.teleportTo(sl, b.getX() + 0.5, y, b.getZ() + 0.5, java.util.Set.of(), Banen.yaw(r.baan().uit), 0, true);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    /** The mount event: may the rider get off here? Sneaking on a cable or slide: no. On a swan: yes (then: the jetty). */
    static boolean magUitstappen(Entity rider, BaanZitje z) {
        if (z.uit || z.isRemoved() || z.tijd(0) >= z.duur() || !rider.isAlive() || !(rider instanceof ServerPlayer p)) {
            return true;
        }
        return !p.isShiftKeyDown() || z.rit().baan().soort == Banen.Soort.ZWAAN;
    }

    /** Each tick, per player who was riding: did the seat go away without arriving? */
    static void tik(ServerPlayer p) {
        String rit = BewegingData.tekst(p, "rit");
        if (rit.isEmpty() || p.getVehicle() instanceof BaanZitje) {
            return;
        }
        BewegingData.zet(p, "rit", "");
        Banen.Rit r = Banen.van(rit);
        if (r != null && bij(p, r) && p.isAlive()) {
            neerzetten(p, r);
        }
    }

    /** Is the player still somewhere on (or falling from) this track? */
    private static boolean bij(ServerPlayer p, Banen.Rit r) {
        if (!(test || Vadsrijk.in(p))) {
            return false;
        }
        for (Vec3 v : r.baan().punten) {
            if (Math.hypot(v.x - p.getX(), v.z - p.getZ()) < 14 && p.getY() < v.y + 6) {
                return true;
            }
        }
        return false;
    }

    /** Logging out on a trip: put down at its end (never saved in the air). */
    static void uitgelogd(ServerPlayer p) {
        if (p.getVehicle() instanceof BaanZitje z) {
            z.uit = true;
            BewegingData.zet(p, "rit", "");
            p.stopRiding();
            neerzetten(p, z.rit());
            z.discard();
        }
    }

    /** Logging in: the server stopped in the middle of a trip. */
    static void ingelogd(ServerPlayer p) {
        if (!BewegingData.tekst(p, "rit").isEmpty() && !(p.getVehicle() instanceof BaanZitje)) {
            tik(p);
        }
    }
}
