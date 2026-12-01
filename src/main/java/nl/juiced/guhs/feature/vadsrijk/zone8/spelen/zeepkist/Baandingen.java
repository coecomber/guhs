package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.RuiterEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;
import nl.juiced.guhs.storage.Nbt;

/**
 * Zone 8, the race: what you see on the track while somebody races (bubbles, mud, chicken-guhs, the two posts of every gate), shared by
 * all races in a level; made as racers come near, gone with the last race. Only looks: what it does is {@link ZeepkistRijden}.
 */
public final class Baandingen {
    /** A thing on the track: a block display of our own type that is never saved. */
    public static class Ding extends Display.BlockDisplay {
        public Ding(EntityType<?> type, Level level) {
            super(type, level);
        }
    }

    private static final double ZICHT = 70;
    private static final Map<ServerLevel, Baandingen> ALLE = new HashMap<>();

    private final Set<Object> races = new HashSet<>();
    private final Map<Integer, Entity> dingen = new HashMap<>();
    private final Map<Integer, Integer> opzij = new HashMap<>();

    private Baandingen() {
    }

    static void erbij(ServerLevel sl, Object race) {
        ALLE.computeIfAbsent(sl, k -> new Baandingen()).races.add(race);
    }

    static void eraf(ServerLevel sl, Object race) {
        Baandingen b = ALLE.get(sl);
        if (b != null) {
            b.races.remove(race);
            if (b.races.isEmpty()) {
                b.dingen.values().forEach(Entity::discard);
                ALLE.remove(sl);
            }
        }
    }

    public static void wis() {
        ALLE.clear();
    }

    /** (tests) how many are in the world. */
    static int aantal(ServerLevel sl) {
        Baandingen b = ALLE.get(sl);
        return b == null ? 0 : (int) b.dingen.values().stream().filter(e -> !e.isRemoved()).count();
    }

    /** Every few ticks: what is near one of these racers is there. */
    static void tik(ServerLevel sl, List<Double> waar) {
        Baandingen b = ALLE.get(sl);
        if (b == null) {
            return;
        }
        Zeepkistbaan z = Zeepkistbaan.nu();
        for (int i = 0; i < z.dingen.size(); i++) {
            Zeepkistbaan.Ding d = z.dingen.get(i);
            if (dichtbij(waar, d.s())) {
                b.zorg(sl, z, i, d.s(), d.lat(), d.soort());
            }
            Integer o = b.opzij.get(i);
            if (o != null && o <= 0) {
                b.opzij.remove(i);
                Entity e = b.dingen.get(i);
                if (e != null && !e.isRemoved()) {
                    Vec3 v = z.baan.op(d.s(), d.lat());
                    e.snapTo(v.x, v.y, v.z, z.baan.yaw(d.s()) + 90, 0);
                }
            } else if (o != null) {
                b.opzij.put(i, o - 4);
            }
        }
        for (int p = 0; p < z.poorten.size(); p++) {
            Zeepkistbaan.Poort g = z.poorten.get(p);
            if (dichtbij(waar, g.s())) {
                b.zorg(sl, z, 10_000 + p * 2, g.s(), g.lat() - Zeepkistbaan.POORT, null);
                b.zorg(sl, z, 10_001 + p * 2, g.s(), g.lat() + Zeepkistbaan.POORT, null);
            }
        }
    }

    private static boolean dichtbij(List<Double> waar, double s) {
        for (double w : waar) {
            if (s > w - 25 && s < w + ZICHT) {
                return true;
            }
        }
        return false;
    }

    /** The chickens between these two places hop aside for a moment (the horn). */
    static void kippenOpzij(ServerLevel sl, double van, double tot) {
        Baandingen b = ALLE.get(sl);
        if (b == null) {
            return;
        }
        Zeepkistbaan z = Zeepkistbaan.nu();
        for (int i = 0; i < z.dingen.size(); i++) {
            Zeepkistbaan.Ding d = z.dingen.get(i);
            Entity e = b.dingen.get(i);
            if (d.soort() == Zeepkistbaan.Soort.KIP && d.s() > van && d.s() < tot && e != null && !e.isRemoved()) {
                double kant = d.lat() > 0 ? -1 : 1;
                Vec3 v = z.baan.op(d.s(), d.lat() + kant * 2.4);
                e.snapTo(v.x, v.y, v.z, z.baan.yaw(d.s()), 0);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.WHITE_SMOKE, v.x, v.y + 0.5, v.z, 6, 0.3, 0.2, 0.3, 0.02);
                b.opzij.put(i, 48);
            }
        }
    }

    private void zorg(ServerLevel sl, Zeepkistbaan z, int id, double s, double lat, @Nullable Zeepkistbaan.Soort soort) {
        Entity oud = dingen.get(id);
        if (oud != null && !oud.isRemoved()) {
            return;
        }
        Vec3 v = z.baan.op(s, lat);
        if (!sl.isPositionEntityTicking(BlockPos.containing(v))) {
            return;
        }
        Entity e = soort == Zeepkistbaan.Soort.KIP ? RuiterEntity.maak(sl, GuhVariant.KNABBELKIPPETJE, List.of(), null) : blok(sl, soort, z.baan.yaw(s));
        if (e == null) {
            return;
        }
        e.snapTo(v.x, v.y + (soort == Zeepkistbaan.Soort.BEL ? 0.75 : soort == Zeepkistbaan.Soort.MODDER ? 0.03 : 0), v.z, soort == Zeepkistbaan.Soort.KIP ? z.baan.yaw(s) + 90 : 0, 0);
        if (sl.addFreshEntity(e)) {
            dingen.put(id, e);
        }
    }

    @Nullable
    private static Entity blok(ServerLevel sl, @Nullable Zeepkistbaan.Soort soort, float yaw) {
        Ding d = Z8RijdierenRegistry.BAANDING.get().create(sl, EntitySpawnReason.EVENT);
        if (d == null) {
            return null;
        }
        String blok = soort == null ? "minecraft:yellow_wool" : soort == Zeepkistbaan.Soort.BEL ? "minecraft:light_blue_stained_glass" : "minecraft:mud";
        float[] m = soort == null ? new float[] {0.3f, 2.2f, 0.3f} : soort == Zeepkistbaan.Soort.BEL ? new float[] {0.8f, 0.8f, 0.8f} : new float[] {2.4f, 0.06f, 3.2f};
        CompoundTag tag = new CompoundTag(), st = new CompoundTag(), tf = new CompoundTag();
        st.putString("Name", blok);
        tag.put("block_state", st);
        double h = Math.toRadians(-yaw) / 2;
        boolean bel = soort == Zeepkistbaan.Soort.BEL;
        // (the block's corner is its origin: move it back by half its turned size)
        double cos = Math.cos(Math.toRadians(-yaw)), sin = Math.sin(Math.toRadians(-yaw));
        double x = -m[0] / 2, zz = -m[2] / 2;
        tf.put("translation", lijst((float) (x * cos + zz * sin), bel ? -m[1] / 2 : 0f, (float) (-x * sin + zz * cos)));
        tf.put("left_rotation", lijst(0, (float) Math.sin(h), 0, (float) Math.cos(h)));
        tf.put("scale", lijst(m));
        tf.put("right_rotation", lijst(0, 0, 0, 1));
        tag.put("transformation", tf);
        tag.putFloat("view_range", 1.5f);
        Nbt.load(d, tag);
        return d;
    }

    private static ListTag lijst(float... f) {
        ListTag l = new ListTag();
        for (float x : f) {
            l.add(FloatTag.valueOf(x));
        }
        return l;
    }
}
