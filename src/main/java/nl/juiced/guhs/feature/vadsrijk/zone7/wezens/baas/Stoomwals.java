package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Toegang;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;

/**
 * De Ontspoorde Stoomwals (field boss, lv 66, by DAY, shared; Ronde 12/18): a giant copper road-roller automaton that rolls laps over
 * the eastern platteland ({@code stoomwals_1..7}) since the Centrale went quiet. You fight it WHERE YOU CATCH IT: a fight circle of
 * {@link Z7WezensPlekken#STOOMWALS_GEVECHT} blocks round the spot it stopped (the arena at its depot is only where it appears and
 * where the countdown board hangs). Beaten it is "afgesteld": it puffs pink steam, toots, and rolls on happily.
 * <ul>
 *   <li><b>Fase 1</b> - <i>Walsrit</i>: a red strip from it through a player (1.5 s), then it rolls along it (28 %). <i>Stoomfluit</i>:
 *       a purple ring round it (3-9 blocks, 1.3 s, 18 % + dizzy): hug the roller or step far away.</li>
 *   <li><b>Fase 2</b> (66 %) - <i>Ontspoord!</i>: three brass valves (stelkleppen) pop out round the fight. While one is open, its
 *       steam shields it (65 % less damage) and pressure bursts under everyone every 5 s. Right-click a valve twice to set it right.
 *       All three set: it stalls (6 s stunned, 8 s +50 % damage).</li>
 *   <li><b>Fase 3</b> (33 %) - the valves again + <i>Kolenregen</i> (red circles on everyone) and a double Walsrit (there and back).</li>
 * </ul>
 */
public class Stoomwals extends Z7Baas {
    private static final EntityDataAccessor<Boolean> STOOM = SynchedEntityData.defineId(Stoomwals.class, EntityDataSerializers.BOOLEAN);
    public static final int KLEP_KLIKKEN = 2;
    @Nullable
    private Vec3 gevecht;
    private int ronde = -1, rustLeeg, ritCd = 60, fluitCd = 140, regenCd = 200, drukT = 100, hapert;
    private final List<UUID> kleppen = new ArrayList<>();
    private final Set<UUID> introGehad = new HashSet<>();
    /** Gametests: moves done. */
    public int ritten, fluiten, afgesteld;

    public Stoomwals(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STOOM, false);
    }

    /** Client: the steam shield is up (the valves are open): its texture puffs. */
    public boolean stoomschild() {
        return entityData.get(STOOM);
    }

    @Override
    public String baasId() {
        return "stoomwals";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "rit", "fluit", "kolen", "hapert"};
    }

    @Override
    protected double hp(int level) {
        return 18000 + 560 * level;
    }

    @Override
    protected double klap(int level) {
        return 26 + 2.8 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.VUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.75;
    }

    @Override
    protected double bereik() {
        return getBbWidth() / 2 + 2.6;
    }

    public boolean inGevecht() {
        return gevecht != null;
    }

    public int open() {
        return kleppen.size();
    }

    // ---- the fight is where you catch it --------------------------------------------------------------------------------------

    @Override
    public Vec3 zMidden() {
        return gevecht != null ? gevecht : position();
    }

    @Override
    public double zStraal() {
        return gevecht != null ? Z7WezensPlekken.STOOMWALS_GEVECHT : 14;
    }

    @Override
    public boolean zDoetMee(Player p) {
        if (p.isSpectator() || !p.isAlive()) {
            return false;
        }
        Vec3 m = zMidden();
        double r = zStraal(), dx = p.getX() - m.x, dz = p.getZ() - m.z;
        if (dx * dx + dz * dz > r * r || Math.abs(p.getY() - m.y) > 16) {
            return false;
        }
        return !(p instanceof ServerPlayer sp) || Z3Toegang.mag(sp, this);
    }

    @Override
    public boolean inGevecht(Player p) {
        return zDoetMee(p);
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return zDoetMee(p) && super.magIntro(p);
    }

    @Override
    public void schaal(int spelers) {
        super.schaal(Math.max(spelers, gevecht != null ? strijders().size() : 0));
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        if (introGehad.add(p.getUUID())) {
            super.intro(p, eersteKeer);
        }
    }

    @Override
    protected boolean bezig() {
        return gevecht == null || super.bezig();
    }

    // ---- rolling laps -------------------------------------------------------------------------------------------------------------

    private void rolRondjes(ServerLevel sl) {
        List<BlockPos> r = Z7WezensPlekken.STOOMWALS_RONDE;
        if (r.isEmpty()) {
            return;
        }
        if (ronde < 0) {   // (first tick: from the depot onto the nearest lap point)
            int best = 0;
            for (int i = 1; i < r.size(); i++) {
                if (r.get(i).distToCenterSqr(position()) < r.get(best).distToCenterSqr(position())) {
                    best = i;
                }
            }
            ronde = best;
        }
        BlockPos doel = r.get(ronde % r.size());
        double dx = doel.getX() + 0.5 - getX(), dz = doel.getZ() + 0.5 - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 5) {
            ronde = (ronde + 1) % r.size();
            sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.HOSTILE, 2f, 0.5f);
            return;
        }
        if (tickCount % 20 == 0 || getNavigation().isDone()) {
            double s = Math.min(1, 22 / d);   // (never path further than ~22 blocks at once)
            int x = (int) Math.floor(getX() + dx * s), z = (int) Math.floor(getZ() + dz * s);
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            getNavigation().moveTo(x + 0.5, y, z + 0.5, 0.55);
        }
        if (tickCount % 8 == 0) {
            Z7Vfx.stoom(sl, position().add(0, getBbHeight() + 0.4, 0), 0.6);
        }
        if (tickCount % 10 == 0) {   // rolling over someone who stands in the way: they are in the fight now
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(1.2), this::zDoetMee)) {
                zRaak((ServerPlayer) p, 0.6, "overgewalst");
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel sl) || geplofd()) {
            return;
        }
        List<ServerPlayer> l = strijders();
        if (gevecht == null) {
            if (!l.isEmpty()) {
                gevecht = position();   // caught! the fight is here
                getNavigation().stop();
                zetThuis(gevecht);
                speel("hapert");
                zeg("vadsrijk.z7wezens.sw.gestopt", ChatFormatting.GOLD);
                sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 3f, 0.5f);
            } else {
                rolRondjes(sl);
                return;
            }
        }
        for (ServerPlayer p : l) {
            if (!introGehad.contains(p.getUUID())) {
                intro(p, Spelers.data(p).gezien.add("baas:" + arenaId));
            }
        }
        if (l.isEmpty() && vads() >= maxVads() * 0.999) {
            if (++rustLeeg > 200) {   // nobody hit it and everyone left: roll on
                gevecht = null;
                rustLeeg = 0;
                introGehad.clear();
                ruimKleppen(sl);
            }
        } else {
            rustLeeg = 0;
        }
    }

    // ---- damage ----------------------------------------------------------------------------------------------------------------------

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        if (hapert > 0) {
            return 1.5;
        }
        return kleppen.isEmpty() ? 1 : 0.35;
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.z7wezens.sw.schild";
    }

    // ---- phases -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        kaart("vadsrijk.z7wezens.sw.fase" + fase, fase == 3 ? ROOD : PAARS);
        if (level() instanceof ServerLevel sl) {
            kleppenEruit(sl);
        }
    }

    /** Fase 2/3: three valves pop out round the fight (dev/tests too). */
    public void kleppenEruit(ServerLevel sl) {
        ruimKleppen(sl);
        double start = getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            Vec3 v = voetVan(ring(zMidden(), 9, start + i * Math.PI * 2 / 3));
            if (Z7WezensRegistry.STELKLEP.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Z3Doel d) {
                d.koppel(this, i, 1000, v);
                d.zetRaakbaar(false);
                sl.addFreshEntity(d);
                kleppen.add(d.getUUID());
                Z7Vfx.stoom(sl, v.add(0, 1, 0), 1.2);
            }
        }
        entityData.set(STOOM, true);
        speel("kolen");
        zeg("vadsrijk.z7wezens.sw.kleppen", ChatFormatting.LIGHT_PURPLE);
        sl.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 3f, 0.6f);
    }

    private void ruimKleppen(ServerLevel sl) {
        for (UUID u : kleppen) {
            if (sl.getEntity(u) instanceof Z3Doel d) {
                d.discard();
            }
        }
        kleppen.clear();
        entityData.set(STOOM, false);
    }

    /** A player turns a valve (2 clicks = set right). */
    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl) || !kleppen.contains(d.getUUID())) {
            return;
        }
        d.zetStand(d.stand() + 1);
        d.speel("draai");
        sl.playSound(null, d.blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 1f, 0.8f + 0.3f * d.stand());
        if (d.stand() < KLEP_KLIKKEN) {
            p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.z7wezens.sw.klep_half").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        Z7Vfx.stoom(sl, d.position().add(0, 1, 0), 1.0);
        kleppen.remove(d.getUUID());
        d.discard();
        afgesteld++;
        zeg("vadsrijk.z7wezens.sw.klep_goed", ChatFormatting.LIGHT_PURPLE, 3 - kleppen.size());
        if (kleppen.isEmpty()) {
            entityData.set(STOOM, false);
            hapert = 160;
            Statussen.geef(this, Status.VERDOOFD, 120, 1, p);
            speel("hapert");
            zeg("vadsrijk.z7wezens.sw.hapert", ChatFormatting.GOLD);
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5f, 0.6f);
        }
    }

    // ---- moves ------------------------------------------------------------------------------------------------------------------------

    /** Walsrit: a red strip through a player, then it rolls along (dev/tests too). Fase 3: back again. */
    public void walsrit(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer p = op != null ? op : zDoel();
        if (p == null) {
            return;
        }
        ritten++;
        Vec3 van = voetVan(position());
        Vec3 r = p.position().subtract(van).multiply(1, 0, 1);
        Vec3 dir = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 naar = voetVan(van.add(dir.scale(16)));
        boolean terug = fase() >= 3;
        Z7Vfx.lijn(sl, van, naar, 3.4, tg(30), ROOD);
        speel("rit");
        nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx.cast(this, "walsrit", tg(30));
        later(tg(30), () -> rol(sl, van, naar, terug));
    }

    private void rol(ServerLevel sl, Vec3 van, Vec3 naar, boolean daarnaTerug) {
        Set<UUID> geraakt = new HashSet<>();
        taak(t -> {
            double f = Math.min(1, t / 12.0);
            Vec3 v = van.lerp(naar, f);
            setPos(v.x, v.y, v.z);
            setDeltaMovement(Vec3.ZERO);
            if (t % 2 == 0) {
                Z7Vfx.stoom(sl, v.add(0, 1.2, 0), 0.8);
            }
            for (ServerPlayer p : strijders()) {
                if (!geraakt.contains(p.getUUID()) && p.position().distanceTo(new Vec3(v.x, p.getY(), v.z)) < 2.4) {
                    geraakt.add(p.getUUID());
                    mech(p, 0.28, "walsrit");
                    duw(p, v, 1.0);
                }
            }
            if (f >= 1) {
                sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 2f, 0.5f);
                if (daarnaTerug) {
                    Z7Vfx.lijn(sl, naar, van, 3.4, tg(20), ROOD);
                    later(tg(20), () -> rol(sl, naar, van, false));
                }
                return true;
            }
            return false;
        });
    }

    /** Stoomfluit: a purple ring round it (dev/tests too). */
    public void stoomfluit(ServerLevel sl) {
        fluiten++;
        Vec3 c = voetVan(position());
        Z7Vfx.donut(sl, c, 3, 9, tg(26), PAARS);
        speel("fluit");
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.HOSTILE, 3f, 0.6f);
        later(tg(26), () -> {
            Z7Vfx.golf(sl, c, 9, Z7Vfx.VADSROZE);
            Z7Vfx.stoom(sl, c.add(0, getBbHeight(), 0), 2);
            for (ServerPlayer p : strijders()) {
                double d = p.position().distanceTo(new Vec3(c.x, p.getY(), c.z));
                if (d >= 3 && d <= 9 && Math.abs(p.getY() - c.y) < 4) {
                    mech(p, 0.18, "stoomfluit");
                    Statussen.geef(p, Status.DUIZELIG, 30, 1, this);
                }
            }
        });
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || gevecht == null) {
            return;
        }
        if (fase() >= 3 && regenCd <= 0) {
            for (ServerPlayer p : l) {
                inslag(voetVan(p), 2.5, tg(26), 0.16, "kolenregen", null, ParticleTypes.LARGE_SMOKE);
            }
            speel("kolen");
            regenCd = 240;
            rustT = 30;
            laatsteAanval = "kolenregen";
            return;
        }
        if (ritCd <= 0) {
            walsrit(sl, null);
            ritCd = fase() >= 3 ? 170 : 220;
            rustT = tg(30) + 30;
            laatsteAanval = "walsrit";
            return;
        }
        if (fluitCd <= 0) {
            stoomfluit(sl);
            fluitCd = 260;
            rustT = tg(26) + 20;
            laatsteAanval = "stoomfluit";
            return;
        }
        rustT = 10;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        ritCd--;
        fluitCd--;
        regenCd--;
        if (hapert > 0) {
            hapert--;
        }
        kleppen.removeIf(u -> !(sl.getEntity(u) instanceof Z3Doel d) || !d.isAlive());
        if (kleppen.isEmpty() && stoomschild()) {
            entityData.set(STOOM, false);
        }
        if (!kleppen.isEmpty() && --drukT <= 0) {
            drukT = 100;
            for (ServerPlayer p : l) {
                inslag(voetVan(p), 2.2, tg(20), 0.12, "drukgolf", null, ParticleTypes.CLOUD);
            }
        }
        if (tickCount % 10 == 0) {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight() + 0.5, getZ(), 2, 0.3, 0.2, 0.3, 0.01);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            ruimKleppen(sl);
        }
        super.remove(reason);
    }

    @Override
    protected void opPlof() {
        entityData.set(STOOM, false);
        super.opPlof();
        zegAlle("vadsrijk.z7wezens.sw.blij", ChatFormatting.LIGHT_PURPLE);
    }

    public boolean blij() {
        return geplofd();
    }
}
