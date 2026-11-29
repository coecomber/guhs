package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Kopermijn;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken;

/**
 * De Ontspoorde Boorkop (the end boss of De Kopermijn, lv 68, De Boorput at the bottom of the shaft): the mine's giant drill
 * automaton, copper body on two tracks, a huge drill for a nose and a worried little face in its cabin window. The silence
 * made it lose count: it only drills DOWN now. Set right, it toots and lets off pink steam.
 * <ul>
 *   <li><b>Boorstoot</b>: a red strip from the Boorkop to the edge (1.5 s), then it charges along it: 30 %. When it rams the
 *       wall it is stuck for 3 s and takes double damage.</li>
 *   <li><b>Steenregen</b>: its drilling shakes stones loose: red circles under every fighter and a few more (2 s): 20 %.</li>
 *   <li><b>Boorgat</b> (going down!): it drills into the floor and is gone; a red circle grows under someone (2 s) and it
 *       comes up there: 35 % and a lift.</li>
 *   <li>At 66 % and 33 % Kopervonken fly out of the veins it hit (1 + half the group).</li>
 * </ul>
 */
public class Boorkop extends Z7Baas {
    private static final EntityDataAccessor<Boolean> ONDER = SynchedEntityData.defineId(Boorkop.class, EntityDataSerializers.BOOLEAN);
    private int stootCd = 100, regenCd = 160, gatCd = 260, vastT;
    /** The run's fixed group size (the HP scaling stays what the run started with). */
    public int vasteSpelers;
    /** Gametests. */
    public int stoten, gaten;

    public Boorkop(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ONDER, false);
    }

    public boolean onder() {
        return entityData.get(ONDER);
    }

    @Override
    public String baasId() {
        return "boorkop";
    }

    @Override
    public boolean eindbaas() {
        return true;
    }

    /** 1.11.1 (balansronde): the Kopermijn run takes twice as long as the other caves: 0.60 of a level, also on later runs. */
    public static final double DEEL = 0.60;

    @Override
    public int xp() {
        int l = Math.max(1, Math.min(nl.juiced.guhs.feature.vadsrijk.kern.Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(nl.juiced.guhs.feature.vadsrijk.kern.Levels.beloningXp(l) * DEEL));
    }

    /** (not capped at half a level: the xp is part of the run) */
    @Override
    public long baasXp(boolean eerste) {
        return xp();
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "stoot", "duik", "boven", "vast", "toet"};
    }

    @Override
    protected double hp(int level) {
        return 15000 + 460 * level;
    }

    @Override
    protected double klap(int level) {
        return 24 + 2.6 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    public int losseStraal() {
        return Z7KerkerPlekken.BOORPUT_STRAAL;
    }

    @Override
    public void schaal(int spelers) {
        super.schaal(vasteSpelers > 0 ? vasteSpelers : spelers);
    }

    @Override
    protected double jaagSnelheid() {
        return 0.55;
    }

    @Override
    protected boolean immuun() {
        return onder();
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.z7grot.boorkop.onder";
    }

    @Override
    protected boolean bezig() {
        return onder() || vastT > 0;
    }

    @Override
    protected double schadeFactor(LivingEntity bron) {
        return vastT > 0 ? 2 : 1;
    }

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        kaart("vadsrijk.z7grot.boorkop.fase", PAARS);
        int n = roep(sl, "kopervonk", 1 + strijders().size() / 2, zMidden(), 8);
        zegAlle("vadsrijk.z7grot.boorkop.vonken", ChatFormatting.GOLD, n);
    }

    /** Charges along a strip to the edge (dev/tests too). */
    public void boorstoot(ServerLevel sl, Vec3 naar) {
        stoten++;
        Vec3 a = voetVan(position()), r = naar.subtract(a).multiply(1, 0, 1);
        Vec3 dir = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 m = zMidden();
        // to the wall: where the line leaves the round hall
        double t = 1;
        for (double s = 1; s < 2 * Z7KerkerPlekken.BOORPUT_STRAAL + 2; s += 0.5) {
            Vec3 q = a.add(dir.scale(s));
            if (Math.hypot(q.x - m.x, q.z - m.z) > Z7KerkerPlekken.BOORPUT_STRAAL - 1.8) {
                break;
            }
            t = s;
        }
        Vec3 b = a.add(dir.scale(t));
        Z6Vfx.windup(this, tg(30));
        sl.playSound(null, blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 2f, 0.5f);
        rol(a, b, 3.0, 30, 12, 0.3, "boorstoot", ParticleTypes.CRIT, null);
        later(tg(30), () -> {
            speel("stoot");
            zSpring(b, 12, 0.3);
        });
        later(tg(30) + 13, () -> {
            vastT = 60;
            speel("vast");
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), b.x, b.y + 1, b.z, 60, 1, 1, 1, 0.2);
            sl.playSound(null, b.x, b.y, b.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2f, 0.5f);
            zegAlle("vadsrijk.z7grot.boorkop.vast", ChatFormatting.GOLD);
            Statussen.geef(this, Status.VERDOOFD, 60, 1, null);
        });
    }

    /** Stones from the ceiling (dev/tests too). */
    public void steenregen(ServerLevel sl) {
        List<ServerPlayer> l = strijders();
        Vec3 m = zMidden();
        for (ServerPlayer p : l) {
            inslag(voetVan(p), 2.5, 40, 0.2, "steenregen", null, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()));
        }
        for (int i = 0; i < 2 + l.size(); i++) {
            double a = getRandom().nextDouble() * Math.PI * 2, r = getRandom().nextDouble() * (Z7KerkerPlekken.BOORPUT_STRAAL - 2);
            inslag(voetVan(m.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 2.5, 40, 0.2, "steenregen", null,
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()));
        }
        sl.playSound(null, blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
        speel("aanval");
    }

    /** Down into the floor and up under someone (dev/tests too). */
    public void boorgat(ServerLevel sl, ServerPlayer doel) {
        gaten++;
        speel("duik");
        Vec3 van = position();
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.POLISHED_DEEPSLATE.defaultBlockState()), van.x, van.y + 0.5, van.z, 80, 1.5, 0.4, 1.5, 0.2);
        sl.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 2f, 0.4f);
        later(20, () -> {
            entityData.set(ONDER, true);
            setInvisible(true);
            Vec3 waar = voetVan(doel);
            Z6Vfx.cirkel(sl, waar, 3, tg(40), ROOD);
            later(tg(40), () -> {
                teleportTo(waar.x, waar.y, waar.z);
                entityData.set(ONDER, false);
                setInvisible(false);
                speel("boven");
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()), waar.x, waar.y + 0.5, waar.z, 90, 1.8, 0.6, 1.8,
                        0.3);
                sl.playSound(null, waar.x, waar.y, waar.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 0.7f);
                for (ServerPlayer p : mechRond(waar, 3, 0.35, "boorgat")) {
                    p.setDeltaMovement(p.getDeltaMovement().add(0, 0.9, 0));
                    p.hurtMarked = true;
                }
            });
        });
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        boolean snel = fase() >= 2;
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        if (gatCd <= 0) {
            boorgat(sl, d);
            gatCd = snel ? 260 : 340;
            rustT = 20 + tg(40) + 30;
            laatsteAanval = "boorgat";
            return;
        }
        if (stootCd <= 0) {
            boorstoot(sl, voetVan(d));
            stootCd = snel ? 160 : 210;
            rustT = tg(30) + 80;
            laatsteAanval = "boorstoot";
            return;
        }
        if (regenCd <= 0) {
            steenregen(sl);
            regenCd = snel ? 180 : 240;
            rustT = 30;
            laatsteAanval = "steenregen";
            return;
        }
        rustT = 10;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        stootCd--;
        regenCd--;
        gatCd--;
        if (vastT > 0) {
            vastT--;
        }
        if (tickCount % 40 == 0 && !onder()) {
            Vec3 v = position().add(0, getBbHeight() * 0.6, 0).add(getLookAngle().scale(1.6));
            sl.sendParticles(ParticleTypes.SMOKE, v.x, v.y, v.z, 4, 0.2, 0.2, 0.2, 0.01);
        }
    }

    @Override
    protected void naVerslagenAlle(ServerLevel sl, List<ServerPlayer> wie) {
        speel("toet");
        Kopermijn.baasVerslagen(sl, this, wie);
    }

    /** (dev/tests) the spot it stands on. */
    public BlockPos plek() {
        return blockPosition();
    }
}
