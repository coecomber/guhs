package nl.juiced.guhs.feature.guhscape.mob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsFormules;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/**
 * Guhscape: where the monsters live and their game tick (MECHANIEK 1.2 phase 3, then 5 and 6).
 * <ul>
 *   <li>Spawn points: every chicken pen of kern's {@link GsWereldData#hokken} (the test area's and Knabbelstede's Kippenhof), plus
 *   this slice's own fixed list {@link #VAST} (placed by code, never in the town NBT; copies in the test area, easy for the lead to
 *   move). A spawn point that misses monsters gets one back {@code respawn} ticks after the last death.</li>
 *   <li>Each game tick: every living monster of every loaded spawn point thinks once ({@link GsMonsterBrein#tick}); then the hits
 *   due land ({@link GsGevechtTick#naNpcs}).</li>
 * </ul>
 */
public final class GsMonsters {
    private static final Logger LOG = LogUtils.getLogger();

    /** One spawn point: which monster, the middle, how far they wander, how many. */
    public record Spawn(String id, GsMonsterSoort soort, BlockPos midden, int straal, int aantal) {
    }

    /** The fixed spawn points of this slice (test area: rats east of the bank, spiders south-east, wolves south-west). */
    public static final List<Spawn> VAST = List.of(
            new Spawn("test_rat", GsMonsterSoort.RAT, new BlockPos(22, 64, 16), 3, 3),
            new Spawn("test_reuzenspin", GsMonsterSoort.REUZENSPIN, new BlockPos(27, 64, 27), 3, 2),
            new Spawn("test_wolf", GsMonsterSoort.WOLF, new BlockPos(-24, 64, 26), 3, 2),
            new Spawn("test_distelkobold", GsMonsterSoort.DISTELKOBOLD, new BlockPos(14, 64, 28), 2, 2));

    /** Spawn points of other slices (golf 3 tutorial: the Guhschool's rat pen), added at start-up. */
    public static final List<Spawn> EXTRA = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static final Map<String, Long> TERUG = new HashMap<>();

    private GsMonsters() {
    }

    public static String hokId(BlockPos midden) {
        return "hok@" + midden.asLong();
    }

    /** Which entity type wears this monster. */
    static Supplier<? extends EntityType<? extends Mob>> type(GsMonsterSoort s) {
        Supplier<? extends EntityType<? extends Mob>> model = nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters.type(s);   // (golf 4: data monsters)
        if (model != null) {
            return model;
        }
        if (s == GsMonsterSoort.RAT) {
            return GsGevechtFeature.RAT;
        }
        if (s == GsMonsterSoort.REUZENSPIN) {
            return GsGevechtFeature.REUZENSPIN;
        }
        if (s == GsMonsterSoort.WOLF) {
            return GsGevechtFeature.WOLF;
        }
        if (s == GsMonsterSoort.DISTELKOBOLD) {
            return GsGevechtFeature.DISTELKOBOLD;
        }
        return GuhscapeFeature.KIP;
    }

    /** Every spawn point right now. */
    public static List<Spawn> alle(ServerLevel level) {
        List<Spawn> l = new ArrayList<>();
        boolean poc = !nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied.onderWereld();   // (golf 4 lader: in the new world no POC monsters, no old hokken)
        for (GsWereldData.Hok h : GsWereldData.van(level).hokken) {
            if (poc) {
                l.add(new Spawn(hokId(h.midden), GsMonsterSoort.KIP, h.midden, h.straal, h.aantal));
            }
        }
        if (poc && GsWereldData.van(level).gebouwd > 0) {
            l.addAll(VAST);
        }
        l.addAll(EXTRA);
        l.addAll(nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.monsterSpawns());   // (golf 4 lader: monster,<id> of plekken.csv)
        return l;
    }

    public static void tick(ServerLevel level, long nu) {
        for (Spawn s : alle(level)) {
            if (!level.hasChunkAt(s.midden())) {
                continue;
            }
            try {
                List<GsMonsterBrein> leden = leden(level, s);
                long levend = leden.stream().filter(GsMonsterBrein::levend).count();
                if (levend < s.aantal() && nu >= TERUG.getOrDefault(s.id(), 0L)) {
                    spawn(level, s);
                    TERUG.put(s.id(), nu + 2);   // (one at a time)
                }
                for (GsMonsterBrein b : leden) {
                    if (b.levend()) {
                        b.tick(level, nu);
                    }
                }
            } catch (RuntimeException e) {
                LOG.error("Guhscape: monsters of {} failed", s.id(), e);
            }
        }
        nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters.tickLos(level, nu);   // (golf 4: monsters without a spawn point)
        GsGevechtTick.naNpcs(level, nu);
    }

    /** The monsters of a spawn point (also the dying ones). */
    public static List<GsMonsterBrein> leden(ServerLevel level, Spawn s) {
        int r = s.straal() + s.soort().leiband() + 8;
        AABB doos = new AABB(s.midden()).inflate(r, 8, r);
        List<GsMonsterBrein> uit = new ArrayList<>();
        for (Entity e : level.getEntities((Entity) null, doos, e -> e instanceof GsMonsterEntity && !e.isRemoved())) {
            GsMonsterBrein b = ((GsMonsterEntity) e).gsBrein();
            if (b.spawnId.equals(s.id()) || (b.spawnId.isEmpty() && b.soort == s.soort() && s.midden().equals(b.thuis))) {
                b.spawnId = s.id();
                uit.add(b);
            }
        }
        return uit;
    }

    /** One new monster on a free tile of the spawn point. */
    public static Mob spawn(ServerLevel level, Spawn s) {
        RandomSource r = level.getRandom();
        for (int poging = 0; poging < 12; poging++) {
            int x = s.midden().getX() + r.nextInt(s.straal() * 2 + 1) - s.straal();
            int z = s.midden().getZ() + r.nextInt(s.straal() * 2 + 1) - s.straal();
            BlockPos t = GsPad.grond(level, x, s.midden().getY(), z);
            if (t == null || !GsMonsterBrein.magInKooi(s.midden(), t)) {   // (golf 4 samenvoeg: a caged spawn point spawns inside its cage)
                continue;
            }
            return maak(level, s, t);
        }
        return null;
    }

    /** A monster of this spawn point on exactly this tile (also for the game tests). */
    public static Mob maak(ServerLevel level, Spawn s, BlockPos t) {
        Mob m = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.maakMonster(level, s.id(), t);   // (golf 4 lader: by GsSpawnRegister)
        if (m == null) {
            m = type(s.soort()).get().create(level, EntitySpawnReason.EVENT);
        }
        if (m == null) {
            return null;
        }
        nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters.naMaak(m, s.soort());   // (golf 4: the data monster's variant)
        Vec3 p = GsBeweging.stand(level, t);
        m.snapTo(p.x, p.y, p.z, level.getRandom().nextFloat() * 360f, 0f);
        GsMonsterBrein b = ((GsMonsterEntity) m).gsBrein();
        b.thuis = s.midden();
        b.straal = s.straal();
        b.spawnId = s.id();
        level.addFreshEntity(m);
        b.zetOp(t);
        return m;
    }

    /** A monster died: its spawn point waits until {@code terugOp}. */
    static void gestorven(String spawnId, long terugOp) {
        if (!spawnId.isEmpty()) {
            TERUG.merge(spawnId, terugOp, Math::max);
        }
    }

    /** A monster's ranged or magic attack: rolled now, lands later (MECHANIEK 5.6); the prayer counts at landing. */
    static int projectiel(Mob bron, ServerPlayer p, GsMonsterSoort.Aanval a, long nu) {
        BlockPos van = ((GsMonsterEntity) bron).gsBrein().tile(), naar = GsTick.loper(p).tile;
        int d = GsPad.afstand(van, naar);
        int vertraging = a.type() == GsAanvalType.MAGIE ? GsFormules.vertragingMagie(d) : GsFormules.vertragingBoog(d);
        int schade = GsSchade.rol(((GsMonsterEntity) bron).gsStats(), p, a.type(), a.maxHit());
        GsGevechtTick.planNpcTreffer(nu + Math.max(0, a.raakTick()) + vertraging, bron, p, schade, a.type());   // (golf 4: released at its raakTick)
        if (bron.level() instanceof ServerLevel sl) {
            Vec3 a0 = bron.position().add(0, bron.getBbHeight() * 0.6, 0), b0 = p.position().add(0, 1, 0);
            for (int i = 0; i <= 8; i++) {
                Vec3 q = a0.lerp(b0, i / 8.0);
                sl.sendParticles(a.type() == GsAanvalType.MAGIE ? ParticleTypes.WITCH : ParticleTypes.CRIT, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            }
        }
        return schade;
    }
}
