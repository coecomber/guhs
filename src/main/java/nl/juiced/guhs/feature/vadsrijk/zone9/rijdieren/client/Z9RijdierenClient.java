package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.client;

import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.MapMaker;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient;
import nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.Muizen;

/**
 * Zone 9, slice rijden, client: the Pompoenkoets' mice, rattle, squeaks and its clock (right twice a day); the Voorleesboek's pages (they
 * flap, and it rustles when it comes down) and the letters it loses. The carpet's renderer, pose and tilt do the rest of the book.
 */
public final class Z9RijdierenClient {
    /** What we keep per mount in view (gone with the entity). */
    private static final class Bij {
        final Muizen muizen = new Muizen();
        int daalt;
        boolean lucht;
    }

    private static final Map<RijdierEntity, Bij> BIJ = new MapMaker().weakKeys().makeMap();   // (by identity)
    private static long klok = Long.MIN_VALUE;

    private Z9RijdierenClient() {
    }

    public static void init(IEventBus modBus) {
        EconomieClient.GLOED.put(RijdierSoort.POMPOENKOETS, Guhs.id("textures/entity/vr_eco_pompoenkoets_glowmask.png"));   // (the lanterns)
        RijdierEntity.CLIENT_TIK.add(Z9RijdierenClient::tik);
    }

    @Nullable
    static Muizen muizen(RijdierEntity r) {
        Bij b = BIJ.get(r);
        return b == null ? null : b.muizen;
    }

    private static void tik(RijdierEntity r) {
        if (r.voorbeeld || r.silhouet) {
            return;
        }
        RijdierSoort s = r.soort();
        if (s == RijdierSoort.POMPOENKOETS) {
            koets(r, BIJ.computeIfAbsent(r, x -> new Bij()));
        } else if (s == RijdierSoort.VOORLEESBOEK) {
            boek(r, BIJ.computeIfAbsent(r, x -> new Bij()));
        }
    }

    private static void geluid(RijdierEntity r, SoundEvent s, float volume, float toon) {
        r.level().playLocalSound(r.getX(), r.getY(), r.getZ(), s, SoundSource.NEUTRAL, volume, toon, false);
    }

    private static double tempo(RijdierEntity r) {
        double dx = r.getX() - r.xo, dz = r.getZ() - r.zo;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static void koets(RijdierEntity r, Bij b) {
        b.muizen.tik(r);
        var rnd = r.getRandom();
        double v = tempo(r);
        if (r.tickCount == 2) {
            geluid(r, SoundEvents.NOTE_BLOCK_BELL.value(), 0.5f, 1.1f);
        }
        if (v > 0.06 && r.onGround()) {
            if (r.tickCount % 8 == 0) {
                geluid(r, SoundEvents.MINECART_RIDING, (float) Math.min(0.14, v * 0.3), (float) (1.0 + Math.min(0.5, v)));
            }
            if (r.tickCount % 5 == 0) {
                geluid(r, SoundEvents.WOOD_STEP, 0.12f, 1.3f + rnd.nextFloat() * 0.3f);   // (a cheese wheel is never quite round)
            }
            if (v > 0.25 && r.tickCount % 3 == 0) {
                Vec3 a = Vec3.directionFromRotation(0, r.getYRot()).scale(-1.0);
                r.level().addParticle(ParticleTypes.WHITE_SMOKE, r.getX() + a.x + (rnd.nextDouble() - 0.5), r.getY() + 0.1, r.getZ() + a.z + (rnd.nextDouble() - 0.5), 0, 0.02, 0);
            }
        }
        if (rnd.nextInt(v > 0.06 ? 110 : 260) == 0) {
            Muizen.Muis m = b.muizen.muizen[rnd.nextInt(2)];
            if (m.zicht > 0.5f) {
                r.level().playLocalSound(m.x, m.y + 0.4, m.z, SoundEvents.RABBIT_AMBIENT, SoundSource.NEUTRAL, 0.5f, 1.6f + rnd.nextFloat() * 0.3f, false);
            }
        }
        boolean lucht = !r.onGround() && Math.abs(r.getY() - r.yo) > 0.02;
        if (b.lucht && r.onGround()) {
            geluid(r, SoundEvents.SLIME_BLOCK_STEP, 0.5f, 0.9f);   // (cheese: it lands soft)
            geluid(r, SoundEvents.WOOD_FALL, 0.4f, 1.2f);
        }
        b.lucht = lucht || b.lucht && !r.onGround();
        if (r.getFirstPassenger() == Minecraft.getInstance().player && r.getFirstPassenger() != null) {
            klok(r);
        }
    }

    /** Noon and midnight: the clock on the back is right. */
    private static void klok(RijdierEntity r) {
        long t = r.level().getOverworldClockTime(), vorige = klok;
        klok = t;
        if (t > vorige && t - vorige < 40 && Math.floorDiv(t - 6000, 12000L) != Math.floorDiv(vorige - 6000, 12000L)) {
            geluid(r, SoundEvents.BELL_BLOCK, 0.8f, 0.8f);
            Minecraft.getInstance().player.sendOverlayMessage(Component.translatable("vadsrijk.z9rijdier.bong"));
        }
    }

    private static void boek(RijdierEntity r, Bij b) {
        var rnd = r.getRandom();
        double v = tempo(r), dy = r.getY() - r.yo;
        if (r.tickCount == 2) {
            geluid(r, SoundEvents.BOOK_PAGE_TURN, 0.9f, 0.8f);
        }
        // coming down: it rustles when it is back on its hover height
        if (dy < -0.05) {
            b.daalt++;
        } else if (dy > -0.03) {
            if (b.daalt >= 3) {
                geluid(r, SoundEvents.BOOK_PAGE_TURN, 0.9f, 0.75f);
                geluid(r, SoundEvents.BOOK_PUT, 0.5f, 1.1f);
                for (int i = 0; i < 10; i++) {
                    letter(r, 2.4);
                }
            }
            b.daalt = 0;
        }
        if (v > 0.15 && r.tickCount % (v > 0.45 ? 17 : 30) == 0) {
            geluid(r, SoundEvents.BOOK_PAGE_TURN, (float) Math.min(0.35, 0.15 + v * 0.3), 1.1f + rnd.nextFloat() * 0.2f);
        }
        if (r.tickCount % (v > 0.15 ? 3 : 14) == 0) {
            letter(r, 1.8);
        }
    }

    /** A letter (the enchanting table's) that falls out of the book. */
    private static void letter(RijdierEntity r, double breed) {
        var rnd = r.getRandom();
        Vec3 a = Vec3.directionFromRotation(0, r.getYRot()).scale(-0.6);
        double x = r.getX() + a.x + (rnd.nextDouble() - 0.5) * breed, z = r.getZ() + a.z + (rnd.nextDouble() - 0.5) * breed;
        // (this particle flies from its "speed" offset to its position: it starts above and ends below)
        r.level().addParticle(ParticleTypes.ENCHANT, x, r.getY() - 0.9, z, (rnd.nextDouble() - 0.5) * 0.4, 0.9 + rnd.nextDouble() * 0.3, (rnd.nextDouble() - 0.5) * 0.4);
    }
}
