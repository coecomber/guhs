package nl.juiced.guhs.feature.vadsrijk.zone7.rijdieren.client;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient;
import nl.juiced.guhs.feature.vadsrijk.rijdier.client.UiterlijkLaag;
import nl.juiced.guhs.feature.vadsrijk.rijdier.client.UiterlijkLaag.Anker;
import nl.juiced.guhs.feature.vadsrijk.rijdier.client.UiterlijkLaag.Plek;

/**
 * Z7-RIJDIEREN, client: where the tack sits on the four zone-7 mounts (bone + offset from the bone pivot in model pixels, from
 * tools/features/vadsrijk_z7rijdieren.py), their glowmasks (pink glow, full bright) and the puffs while riding: a pink puff from the
 * Vadsfiets' chimney, two steam puffs from the Stoomstapper, a glint from the Stoompony's key once it is wound up, steam from the
 * Tandwielspin's pipe and copper sparks while it climbs.
 */
public final class Z7RijdierenClient {
    private static final DustParticleOptions ROZE = new DustParticleOptions(0xFFB0D8, 1.3f);
    private static final DustParticleOptions ROZE_KLEIN = new DustParticleOptions(0xFF8CC8, 0.8f);
    private static final DustParticleOptions KOPER = new DustParticleOptions(0xE08A60, 0.7f);

    private Z7RijdierenClient() {
    }

    public static void init(IEventBus modBus) {
        ankers(RijdierSoort.VADSFIETS, new Anker("lamp", 0, 4.8f, -1.2f, 0.6f), new Anker("stuur", 0, 10.0f, -0.5f, 0.7f),
                new Anker("zadel", 0, 1.6f, 0f, 0.7f));
        ankers(RijdierSoort.STOOMSTAPPER, new Anker("cabine", 0, 11.0f, -5.0f, 1.0f), new Anker("cabine", 0, 0.5f, -7.2f, 1.0f),
                new Anker("cabine", 0, 12.1f, 0f, 1.1f));
        ankers(RijdierSoort.STOOMPONY, new Anker("hoofd", 0, 4.4f, -2.3f, 0.85f), new Anker("nek", 0, 2.0f, -4.6f, 0.8f),
                new Anker("zadel", 0, 1.4f, 0f, 1.0f));
        ankers(RijdierSoort.TANDWIELSPIN, new Anker("kop", 0, 3.2f, -2.7f, 0.8f), new Anker("kop", 0, -2.0f, -5.8f, 0.7f),
                new Anker("lijf", 0, 4.8f, 0f, 0.95f));
        for (RijdierSoort s : new RijdierSoort[] {RijdierSoort.VADSFIETS, RijdierSoort.STOOMSTAPPER, RijdierSoort.STOOMPONY, RijdierSoort.TANDWIELSPIN}) {
            EconomieClient.GLOED.put(s, Guhs.id("textures/entity/vr_eco_" + s.id() + "_glowmask.png"));
        }
        RijdierEntity.CLIENT_TIK.add(Z7RijdierenClient::puf);
    }

    private static void ankers(RijdierSoort s, Anker kop, Anker nek, Anker rug) {
        Map<Plek, Anker> m = new EnumMap<>(Plek.class);
        m.put(Plek.KOP, kop);
        m.put(Plek.NEK, nek);
        m.put(Plek.RUG, rug);
        UiterlijkLaag.ANKERS.put(s, m);
    }

    /**
     * A model point (Bedrock pixels as in the generator: front = -z) of this mount in the world. GeckoLib mirrors x and the
     * renderer turns the model to the body yaw, so model +x is world +x when the mount faces south (yaw 0).
     */
    private static Vec3 punt(RijdierEntity r, double x, double y, double z) {
        Vec3 voor = Vec3.directionFromRotation(0, r.getYRot());
        Vec3 modelX = new Vec3(voor.z, 0, -voor.x);
        return r.position().add(voor.scale(-z / 16)).add(modelX.scale(x / 16)).add(0, y / 16, 0);
    }

    private static void puf(RijdierEntity r) {
        if (r.voorbeeld || r.silhouet) {
            return;
        }
        RijdierSoort s = r.soort();
        Level l = r.level();
        double dx = r.getX() - r.xo, dz = r.getZ() - r.zo;
        boolean rijdt = dx * dx + dz * dz > 0.002;
        int elke = rijdt ? 3 : 12;
        if (r.tickCount % elke != 0) {
            return;
        }
        switch (s) {
            case VADSFIETS -> {
                Vec3 p = punt(r, 0, 21.5, 7);
                l.addParticle(ROZE, p.x, p.y, p.z, 0, 0.04, 0);
            }
            case STOOMSTAPPER -> {
                for (int kant = -1; kant <= 1; kant += 2) {
                    if (rijdt || r.getRandom().nextBoolean()) {
                        Vec3 p = punt(r, kant * 3.2, 38.5, 8);
                        l.addParticle(r.getRandom().nextInt(3) == 0 ? ROZE : ParticleTypes.CLOUD, p.x, p.y, p.z, 0, 0.03, 0);
                    }
                }
            }
            case STOOMPONY -> {
                if (r.opwindTicks() >= RijdierSoort.OPWIND_TICKS) {
                    Vec3 p = punt(r, 0, 24, 6);
                    l.addParticle(ParticleTypes.WAX_ON, p.x, p.y, p.z, 0, 0.02, 0);
                } else if (rijdt) {
                    Vec3 p = punt(r, 0, 23, 6);
                    l.addParticle(ROZE_KLEIN, p.x, p.y, p.z, 0, 0.02, 0);
                }
            }
            case TANDWIELSPIN -> {
                Vec3 p = punt(r, 3.1, 20, 6.9);
                l.addParticle(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, 0.02, 0);
                if (r.onClimbable() && !r.onGround()) {
                    Vec3 q = punt(r, 0, 4, -10);
                    for (int i = 0; i < 3; i++) {
                        l.addParticle(KOPER, q.x + (r.getRandom().nextDouble() - 0.5) * 1.2, q.y, q.z + (r.getRandom().nextDouble() - 0.5) * 1.2, 0, 0, 0);
                    }
                }
            }
            default -> {
            }
        }
    }
}
