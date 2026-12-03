package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.client;

import java.util.Map;

import com.google.common.collect.MapMaker;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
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
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren.Z10Rijdieren;

/**
 * Zone 10, slice rijden, client: the glowmasks (lanterns, crystals, glow spots; the B models have their own), the Mijnlorre's rattle (louder on
 * the rails) and the trap-stoomlorre's steam puffs from its chimney, the Glimrups' glow motes, the Rotsbok's bleat when it leaps; and two
 * one-line hints for the rider (on the rails; no climbing around De Grote Pers).
 */
public final class Z10RijdierenClient {
    private static final DustParticleOptions LILA = new DustParticleOptions(0xD8B4FF, 0.9f);

    /** What we keep per mount in view (gone with the entity). */
    private static final class Bij {
        boolean spoor, lucht;
        long melding;
    }

    private static final Map<RijdierEntity, Bij> BIJ = new MapMaker().weakKeys().makeMap();   // (by identity)

    private Z10RijdierenClient() {
    }

    public static void init(IEventBus modBus) {
        EconomieClient.GLOED.put(RijdierSoort.MIJNLORRE, Guhs.id("textures/entity/vr_eco_mijnlorre_glowmask.png"));   // (the lantern)
        EconomieClient.GLOED.put(RijdierSoort.ROTSBOK, Guhs.id("textures/entity/vr_eco_rotsbok_glowmask.png"));   // (the lantern on the saddle)
        EconomieClient.GLOED.put(RijdierSoort.GLIMRUPS, Guhs.id("textures/entity/vr_eco_glimrups_glowmask.png"));
        EconomieClient.GLOED_VACHT.put("rotsbok:kristalbok", Guhs.id("textures/entity/vr_eco_rotsbok_kristalbok_glowmask.png"));
        EconomieClient.GLOED_VACHT.put("glimrups:lila_glimrups", Guhs.id("textures/entity/vr_eco_glimrups_lila_glimrups_glowmask.png"));
        RijdierEntity.CLIENT_TIK.add(Z10RijdierenClient::tik);
    }

    private static void tik(RijdierEntity r) {
        if (r.voorbeeld || r.silhouet || !Z10Rijdieren.SOORTEN.contains(r.soort())) {
            return;
        }
        Bij b = BIJ.computeIfAbsent(r, x -> new Bij());
        String vacht = Uiterlijk.delen(r.uiterlijk())[0];
        switch (r.soort()) {
            case MIJNLORRE -> lorre(r, b, "stoomlorre".equals(vacht));
            case ROTSBOK -> bok(r, b);
            case GLIMRUPS -> rups(r, "lila_glimrups".equals(vacht));
            default -> {
            }
        }
        var mc = Minecraft.getInstance();
        if (mc.player == null || r.getFirstPassenger() != mc.player) {
            return;
        }
        long nu = r.level().getGameTime();
        boolean opSpoor = r.spoor() != null;
        if (opSpoor && !b.spoor && nu - b.melding > 200) {
            mc.player.sendOverlayMessage(Component.translatable("vadsrijk.zone10rijdieren.spoor"));
            b.melding = nu;
        }
        b.spoor = opSpoor;
        if (r.soort().heeft(RijdierSoort.Eigenschap.KLIMT) && r.horizontalCollision && nu - b.melding > 60
                && Z10Rijdieren.klimVerbod(r.getX(), r.getY(), r.getZ())) {
            mc.player.sendOverlayMessage(Component.translatable("vadsrijk.zone10rijdieren.klimverbod"));
            b.melding = nu;
        }
    }

    private static void geluid(RijdierEntity r, SoundEvent s, float volume, float toon) {
        r.level().playLocalSound(r.getX(), r.getY(), r.getZ(), s, SoundSource.NEUTRAL, volume, toon, false);
    }

    private static double tempo(RijdierEntity r) {
        double dx = r.getX() - r.xo, dz = r.getZ() - r.zo;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** The cart rattles (on the rails: the clack of the joints, now and then a spark); the trap-stoomlorre puffs from its chimney. */
    private static void lorre(RijdierEntity r, Bij b, boolean stoom) {
        var rnd = r.getRandom();
        double v = tempo(r);
        Vec3 dir = Vec3.directionFromRotation(0, r.getYRot()), links = new Vec3(dir.z, 0, -dir.x);
        if (r.tickCount == 2) {
            geluid(r, stoom ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.WOOD_PLACE, 0.5f, stoom ? 1.4f : 1.1f);
        }
        if (v > 0.05 && r.onGround()) {
            boolean rail = r.spoor() != null || r.opRail();
            if (r.tickCount % (rail ? 6 : 9) == 0) {
                geluid(r, SoundEvents.MINECART_RIDING, (float) Math.min(rail ? 0.25 : 0.14, v * 0.4), (float) (0.9 + Math.min(0.5, v)));
            }
            if (rail && r.tickCount % 11 == 0) {
                geluid(r, SoundEvents.METAL_STEP, 0.25f, 1.6f + rnd.nextFloat() * 0.2f);   // (the joints in the rails: klak-klak)
            }
            if (rail && v > 0.3 && rnd.nextInt(14) == 0) {
                Vec3 w = r.position().add(dir.scale(-0.6)).add(links.scale(rnd.nextBoolean() ? 0.7 : -0.7));
                r.level().addParticle(ParticleTypes.SMALL_FLAME, w.x, w.y + 0.05, w.z, 0, 0.02, 0);
            }
        }
        if (stoom && (v > 0.12 ? r.tickCount % 4 == 0 : r.tickCount % 30 == 0)) {
            // the chimney: 6 pixels to the left, 13 back, its top at 2.1 blocks (tools/features/z10rijdieren: the concept model)
            Vec3 s = r.position().add(links.scale(0.375)).add(dir.scale(-0.81)).add(0, 2.15, 0);
            r.level().addParticle(ParticleTypes.CLOUD, s.x, s.y, s.z, -dir.x * v * 0.3, 0.06, -dir.z * v * 0.3);
            if (v > 0.25 && r.tickCount % 16 == 0) {
                geluid(r, SoundEvents.FIRE_EXTINGUISH, 0.12f, 1.8f);   // (a little sss)
            }
        }
    }

    /** The goat bleats when it leaps, and its hooves clack when it lands on stone. */
    private static void bok(RijdierEntity r, Bij b) {
        boolean lucht = !r.onGround() && r.getY() - r.yo > 0.2;
        if (lucht && !b.lucht && r.getFirstPassenger() != null) {
            geluid(r, SoundEvents.GOAT_LONG_JUMP, 0.6f, 1.1f);
        }
        if (b.lucht && r.onGround()) {
            geluid(r, SoundEvents.GOAT_STEP, 0.7f, 1.2f);
        }
        b.lucht = lucht || b.lucht && !r.onGround();
    }

    /** A few glowing motes drift up from its spots (green, or lilac for the crystal caterpillar). */
    private static void rups(RijdierEntity r, boolean lila) {
        var rnd = r.getRandom();
        if (rnd.nextInt(tempo(r) > 0.05 ? 4 : 9) != 0) {
            return;
        }
        Vec3 dir = Vec3.directionFromRotation(0, r.getYRot()), links = new Vec3(dir.z, 0, -dir.x);
        double langs = 0.1 - rnd.nextDouble() * 2.65;   // (its six rings: from just in front of the middle to 2.6 blocks back)
        Vec3 p = r.position().add(dir.scale(langs)).add(links.scale((rnd.nextBoolean() ? 1 : -1) * 0.55)).add(0, 0.5 + rnd.nextDouble() * 0.6, 0);
        ParticleOptions deeltje = lila ? LILA : ParticleTypes.GLOW;
        r.level().addParticle(deeltje, p.x, p.y, p.z, 0, 0.02, 0);
    }
}
