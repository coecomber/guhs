package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid, stop 3 (the cell hall): Sleutelmeester Mascarpone (mini boss; SPELEN11 5.3): soft, white, a bunch of keys he can't hold (they
 * keep sliding out of his hands). He throws keys like throwing stars (lines), and keys that slip out of his hands clatter round him (small
 * circles). Phase 2 (below 50 %): the cells shift, the floor turns a quarter: four of the eight tiles glow; stand on a glowing tile. End: "Ik heb
 * nooit iets vast kunnen houden. Hier. Neem ze allemaal." He gives all the keys; Graaf Piepvel's cell opens. He doesn't flee. He sits.
 */
public class Mascarpone extends Z11RaidBaas {
    private int draaiT;
    private final List<Vec3> gloei = new ArrayList<>();
    private long draaiOp = -1;
    /** Gametests. */
    public int draaien, geraakt;

    public Mascarpone(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "mascarpone";
    }

    @Override
    public int halte() {
        return 3;
    }

    @Override
    protected double basisHp() {
        return 26000;
    }

    @Override
    protected double basisKlap() {
        return 170;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.50};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.45;
    }

    @Override
    public double zStraal() {
        return 18;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"werp", "glip", "draai"};
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            rustT = 20;
            return;
        }
        if (getRandom().nextInt(3) > 0) {   // keys like throwing stars: lines at one or more players
            anim("werp");
            List<ServerPlayer> kies = new ArrayList<>(l);
            java.util.Collections.shuffle(kies, new java.util.Random(getRandom().nextLong()));
            for (int i = 0; i < Math.min(m(), kies.size()); i++) {
                Vec3 r = kies.get(i).position().subtract(position()).multiply(1, 0, 1);
                r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
                rol(position(), position().add(r.scale(16)), 1.3, tg(26), 10, 0.2, "sleutelster", ParticleTypes.CRIT, null);
            }
            rustT = 70;
        } else {   // keys slip out of his hands: small circles round him
            anim("glip");
            zegGroep("vadsrijk.zone11raid.mascarpone.zeg.glip");
            for (int i = 0; i < 3 + m(); i++) {
                double a = getRandom().nextDouble() * Math.PI * 2, d = 2 + getRandom().nextDouble() * 6;
                inslag(position().add(Math.cos(a) * d, 0, Math.sin(a) * d), 1.8, tg(28), 0.18, "sleutelbos", null, ParticleTypes.CRIT);
            }
            rustT = 80;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("werp");
        zRaak(d, 1.0, "sleutelbos_klap");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || fase() < 2) {
            return;
        }
        long nu = sl.getGameTime();
        if (draaiOp >= 0 && nu >= draaiOp) {
            draai(sl);
        }
        if (--draaiT <= 0 && draaiOp < 0) {
            draaiT = Z11Schaal.draaiTicks(n());
            gloei(sl);
        }
    }

    /** Phase 2: four of the eight tiles glow: stand on one before the floor turns. */
    void gloei(ServerLevel sl) {
        gloei.clear();
        List<int[]> t = new ArrayList<>(List.of(Z11RaidPlekken.TEGELS));
        java.util.Collections.shuffle(t, new java.util.Random(getRandom().nextLong()));
        int w = tg(Z11Schaal.DRAAI_VOOR);
        Telegraaf.cirkel(sl, zMidden(), 17, w, ROOD);
        for (int i = 0; i < 4; i++) {
            Vec3 v = Z11RaidPlekken.punt(t.get(i));
            gloei.add(v);
            Telegraaf.veilig(sl, v, 1.8, w);
        }
        draaiOp = sl.getGameTime() + w;
        anim("draai");
        zegGroep("vadsrijk.zone11raid.mascarpone.zeg.draai");
    }

    /** The floor turns: who is not on a glowing tile gets it. */
    void draai(ServerLevel sl) {
        draaien++;
        draaiOp = -1;
        for (ServerPlayer p : strijders()) {
            boolean veilig = false;
            for (Vec3 v : gloei) {
                double dx = p.getX() - v.x, dz = p.getZ() - v.z;
                veilig |= dx * dx + dz * dz <= 1.9 * 1.9;
            }
            if (!veilig) {
                geraakt++;
                mech(p, 0.35, "draaivloer");
                duw(p, zMidden(), 1.0);
            }
        }
        Vfx.schud(sl, zMidden(), 30, 0.5f, 12);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 2f, 0.4f);
        gloei.clear();
    }

    /** Gametests: the tiles that glow now. */
    List<Vec3> gloeit() {
        return gloei;
    }

    @Override
    protected void opFase(int f) {
        if (f >= 2) {
            draaiT = 40;
            zegGroep("vadsrijk.zone11raid.mascarpone.zeg.fase2");
            kaartAlle("vadsrijk.zone11raid.mascarpone.fase2", GEEL);
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        return List.of();
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            gloei.clear();
            draaiOp = -1;
            zegGroep("vadsrijk.zone11raid.mascarpone.zeg.einde");
            if (level() instanceof ServerLevel sl) {
                Vfx.deeltjes(sl, Deeltje.STER, position().add(0, 1.4, 0), 18, 0xFFD86A, 0.8, 0.06);
            }
        }
        super.verslagen(laatste);
    }
}
