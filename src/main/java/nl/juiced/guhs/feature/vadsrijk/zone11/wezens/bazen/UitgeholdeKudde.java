package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * De Uitgeholde Kudde (field boss, lv 93, the meadow of land I; SPELEN11 2.1, quest {@code zone11_r1_4_kudde}): twelve Holschapen led by
 * LEEGWOL, a hollow ram as big as a barn with curly horns of mist. They follow nothing (an order once given).
 * <ul>
 *   <li><b>Fase 1, De Kudde:</b> the sheep storm across the meadow in lines (a dust trail 1.5 s), each time from another side. Leegwol stands
 *       in the middle and cannot be hit while more than 6 sheep stand round him: fill sheep (their own fill meter) until they turn pink and
 *       step out of the flock;</li>
 *   <li><b>Fase 2, De Herder</b> (below 60 %): Leegwol calls the flock into a ring round him (a wall of wool). Ring the SHEPHERD'S BELL of
 *       Herderin Bel (at the fence: right-click it) and half the flock walks to the bell for three counts: hit Leegwol in the gap;</li>
 *   <li><b>Fase 3, Leeg</b> (below 25 %): Leegwol turns almost invisible, only his horns glow; he storms straight across the meadow (a long
 *       line, 2 s). Follow the horns.</li>
 * </ul>
 * Full: a fat white ram with pink horns; the flock bleats, all at once, all off key. Herderin Bel cries. A lamb stays behind (the pet of r1_4).
 */
public class UitgeholdeKudde extends Z11Baas {
    private static final EntityDataAccessor<Boolean> LEEG = SynchedEntityData.defineId(UitgeholdeKudde.class, EntityDataSerializers.BOOLEAN);
    public static final int SCHAPEN = 12, DICHT = 6, BEL_TICKS = 120, STORM_WAARSCHUW = 40;
    public static final double OM_HEM = 8;
    private int stootCd = 100, stormCd = 160, belT, stormT = -1, roepT;
    private Vec3 stormVan = Vec3.ZERO, stormTot = Vec3.ZERO;
    private final Set<UUID> stormGeraakt = new HashSet<>();
    /** Sheep busy charging (not in the formation) until that tick, by number. */
    private final int[] bezigTot = new int[SCHAPEN];
    /** Gametests. */
    public int stoten, gebeld, stormen, gevuld;

    public UitgeholdeKudde(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LEEG, false);
    }

    /** Phase 3: almost invisible, only the horns glow (the client draws him nearly see-through). */
    public boolean leeg() {
        return entityData.get(LEEG);
    }

    @Override
    public String baasId() {
        return "kudde";
    }

    @Override
    protected String melding() {
        return "kudde_vol";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "blaat", "storm"};
    }

    @Override
    protected double hp(int level) {
        return 13200 + 430 * level;
    }

    @Override
    protected double klap(int level) {
        return 28 + 3.0 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return stormT >= 0 ? 0 : 0.45;
    }

    @Override
    protected double bereik() {
        return 4;
    }

    @Override
    protected boolean bezig() {
        return stormT >= 0;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** The fill meter's value (0 empty .. 1 full). */
    public double vulling() {
        return Math.max(0, Math.min(1, 1 - vads() / Math.max(1, maxVads())));
    }

    // ---- the flock ---------------------------------------------------------------------------------------------------------------

    public List<Z3Doel> schapen() {
        return doelen(Z11BazenRegistry.SCHAAP.get());
    }

    public List<Z3Doel> leegSchapen() {
        List<Z3Doel> l = new ArrayList<>();
        for (Z3Doel d : schapen()) {
            if (d.stand() == 0) {
                l.add(d);
            }
        }
        return l;
    }

    /** How many unfilled sheep stand round him now. */
    public int omHem() {
        int n = 0;
        for (Z3Doel d : leegSchapen()) {
            if (d.position().distanceToSqr(position()) <= OM_HEM * OM_HEM && tickCount >= bezigTot[d.nummer]) {
                n++;
            }
        }
        return n;
    }

    @Override
    protected boolean immuun() {
        return omHem() > DICHT;
    }

    /** Tests. */
    public boolean immuunNu() {
        return immuun();
    }

    @Override
    protected String immuunKey() {
        return key("kudde.immuun");
    }

    private void kudde(ServerLevel sl) {
        if (!schapen().isEmpty()) {
            return;
        }
        double hp = maxVads() * 0.035;
        for (int i = 0; i < SCHAPEN; i++) {
            zetDoel(sl, Z11BazenRegistry.SCHAAP.get(), i, hp, formatie(i));
        }
    }

    /** Where sheep i stands when it is not charging (a loose flock round him; in phase 2 a tight ring). */
    private Vec3 formatie(int i) {
        double r = fase() >= 2 ? 2.6 : 3.4 + (i % 3) * 1.1;
        return Z11BazenPlekken.rond(position(), i * 30 + (fase() >= 2 ? 0 : tickCount * 0.2), r);
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (!(level() instanceof ServerLevel sl) || d.getType() != Z11BazenRegistry.SCHAAP.get()) {
            return;
        }
        gevuld++;
        d.zetStand(1);   // (filled: the client draws holschaap_vol)
        Z11Wezen.vullen(sl, d.position(), 1.6, 0.8);
        sl.playSound(null, d.blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 1f, 1.3f);
        Vec3 rand = Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(zMidden(), d.nummer * 30, zStraal() - 1.5));
        d.zetPlek(rand);   // (it steps out of the flock and stays at the fence, happy)
        if (bron instanceof ServerPlayer p) {
            p.sendOverlayMessage(Component.translatable(key("kudde.schaap_vol"), leegSchapen().size()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ---- phase 1: the charge ---------------------------------------------------------------------------------------------------------

    /** Four sheep storm across the meadow in a line, from another side every time (dev/tests too). */
    public void stoot(ServerLevel sl) {
        ontwaak();
        List<Z3Doel> l = leegSchapen();
        if (l.isEmpty()) {
            return;
        }
        stoten++;
        speel("blaat");
        double hoek = getRandom().nextDouble() * 360, lang = Math.min(zStraal() - 2, 14);   // (a line through the flock, from another side every time)
        Vec3 c = position();
        Vec3 a = Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(c, hoek, lang)), b = Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(c, hoek + 180, lang));
        int n = Math.min(4, l.size());
        int w = tg(30), duur = 26;
        List<Z3Doel> loop = new ArrayList<>(l.subList(0, n));
        java.util.Collections.shuffle(loop, new java.util.Random(getRandom().nextLong()));
        Vec3 dwars = new Vec3(-(b.z - a.z), 0, b.x - a.x).normalize();
        for (int i = 0; i < loop.size(); i++) {
            Z3Doel d = loop.get(i);
            bezigTot[d.nummer] = tickCount + w + duur + 30;
            Vec3 start = a.add(dwars.scale((i - (n - 1) / 2.0) * 1.3)), eind = b.add(dwars.scale((i - (n - 1) / 2.0) * 1.3));
            Vec3 van = d.position();
            taak(t -> {
                if (d.isRemoved() || d.stand() != 0) {
                    return true;
                }
                if (t < w) {
                    d.zetPlek(van.lerp(start, (double) t / w));
                    return false;
                }
                double f = Math.min(1, (double) (t - w) / duur);
                Vec3 v = start.lerp(eind, f);
                d.zetPlek(v);
                d.kijk((float) Math.toDegrees(Math.atan2(-(eind.x - start.x), eind.z - start.z)));
                return f >= 1;
            });
        }
        rol(a, b, 3.2 + n * 0.6, 30, duur, 0.14, "kudde_stoot", ParticleTypes.CLOUD, null);
    }

    // ---- phase 2: the shepherd's bell --------------------------------------------------------------------------------------------

    private void bel(ServerLevel sl) {
        if (!doelen(Z11BazenRegistry.HERDERSBEL.get()).isEmpty()) {
            return;
        }
        Vec3 c = zMidden(), v;
        BlockPos hek = Z11BazenPlekken.KUDDE_HEK;
        if (hek != null && arena() != null) {   // (at the fence of the meadow, just inside the fight: hittable from inside the arena)
            Vec3 h = Vec3.atBottomCenterOf(hek), r = h.subtract(c).multiply(1, 0, 1);
            v = r.length() <= zStraal() - 1.5 ? h : c.add(r.normalize().scale(zStraal() - 1.5));
        } else {
            v = Z11BazenPlekken.rond(c, 200, Math.min(zStraal() - 1.5, 14));
        }
        zetDoel(sl, Z11BazenRegistry.HERDERSBEL.get(), 0, 0, Z11BazenPlekken.opVloer(sl, v));
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (d.getType() == Z11BazenRegistry.HERDERSBEL.get() && level() instanceof ServerLevel sl) {
            luid(sl, d.position(), p);
        }
    }

    /** The bell rings: half the flock walks to it for three counts (dev/tests too). */
    public void luid(ServerLevel sl, Vec3 waar, @Nullable ServerPlayer p) {
        if (belT > 0) {
            return;
        }
        gebeld++;
        belT = tg(BEL_TICKS);
        sl.playSound(null, BlockPos.containing(waar), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 2f, 1.1f);
        sl.sendParticles(ParticleTypes.NOTE, waar.x, waar.y + 1.4, waar.z, 6, 0.4, 0.3, 0.4, 0.5);
        zegAlle(key("kudde.bel"), ChatFormatting.GOLD);
        List<Z3Doel> l = leegSchapen();
        for (int i = 0; i < (l.size() + 1) / 2; i++) {
            Z3Doel d = l.get(i);
            bezigTot[d.nummer] = tickCount + belT;
            Vec3 van = d.position(), naar = Z11BazenPlekken.rond(waar, i * 40, 1.6);
            int duur = belT;
            taak(t -> {
                if (d.isRemoved() || d.stand() != 0) {
                    return true;
                }
                d.zetPlek(van.lerp(naar, Math.min(1, t / 40.0)));
                return t >= duur;
            });
        }
    }

    // ---- phase 3: empty ------------------------------------------------------------------------------------------------------------

    /** He storms straight across the meadow (a long line, 2 s; dev/tests too). */
    public void storm(ServerLevel sl, @Nullable ServerPlayer doel) {
        ontwaak();
        stormen++;
        Vec3 naar = doel != null ? doel.position() : zMidden();
        Vec3 r = naar.subtract(position()).multiply(1, 0, 1);
        r = r.lengthSqr() < 0.01 ? voor() : r.normalize();
        stormVan = position();
        stormTot = Z11BazenPlekken.opVloer(sl, position().add(r.scale(Math.min(24, zStraal() * 1.4))));
        Vec3 c = zMidden();
        if (stormTot.distanceTo(c) > zStraal()) {
            stormTot = Z11BazenPlekken.opVloer(sl, c.add(stormTot.subtract(c).multiply(1, 0, 1).normalize().scale(zStraal() - 1)));
        }
        stormT = 0;
        stormGeraakt.clear();
        getNavigation().stop();
        kijkNaar(stormTot);
        speel("storm");
        Telegraaf.lijn(sl, stormVan, stormTot, 3.4, tg(STORM_WAARSCHUW), ROOD);
    }

    private void stormTick(ServerLevel sl) {
        int w = tg(STORM_WAARSCHUW);
        stormT++;
        if (stormT < w) {
            getNavigation().stop();
            if (stormT % 4 == 0) {
                Vec3 h = position().add(0, getBbHeight() * 0.9, 0);
                sl.sendParticles(new DustParticleOptions(ROZE_K, 1.6f), h.x, h.y, h.z, 4, 0.8, 0.2, 0.8, 0);
            }
            return;
        }
        double f = Math.min(1, (stormT - w) / 18.0);
        Vec3 v = stormVan.lerp(stormTot, f);
        setPos(v.x, v.y, v.z);
        sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 0.4, v.z, 6, 1.2, 0.3, 1.2, 0.02);
        for (ServerPlayer p : strijders()) {
            if (!stormGeraakt.contains(p.getUUID()) && vlak(p, v) < 2.6 && Math.abs(p.getY() - v.y) < 3) {
                stormGeraakt.add(p.getUUID());
                mech(p, 0.2, "kudde_storm");
                duw(p, v, 1.0);
            }
        }
        if (f >= 1) {
            stormT = -1;
        }
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            kaart(key("kudde.fase2"), PAARS);
            praat("kudde.herder");
            bel(sl);
            roepT = 30;
        } else if (fase == 3) {
            entityData.set(LEEG, true);
            kaart(key("kudde.fase3"), PAARS);
            praat("kudde.leeg");
            stormCd = 40;
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || bezig()) {
            return;
        }
        rustT = 10;
        if (fase() >= 3 && stormCd <= 0) {
            storm(sl, l.get(getRandom().nextInt(l.size())));
            stormCd = 170;
            laatsteAanval = "storm";
            rustT = 70;
        } else if (stootCd <= 0 && fase() < 3) {
            stoot(sl);
            stootCd = fase() >= 2 ? 170 : 130;
            laatsteAanval = "stoot";
            rustT = 50;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.95, "leegwol_kop");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        stootCd--;
        stormCd--;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            Vec3 g = Z11BazenPlekken.opVloer(sl, Vec3.atBottomCenterOf(arena().centrum()));
            setPos(g.x, g.y, g.z);
            zetThuis(g);
        }
        if (geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (tickCount % 30 == 0) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 1, 0.8, 0.2, 0.8, 0);
            }
            return;
        }
        if (tickCount > 5) {
            kudde(sl);
        }
        if (belT > 0) {
            belT--;
        }
        if (roepT > 0 && --roepT == 0) {
            speel("blaat");
            sl.playSound(null, blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.HOSTILE, 2f, 0.4f);
        }
        if (stormT >= 0) {
            stormTick(sl);
        }
        if (fase() >= 3 && tickCount % 6 == 0) {   // (only his horns glow)
            Vec3 h = position().add(voor().scale(0.8)).add(0, getBbHeight() * 0.92, 0);
            sl.sendParticles(new DustParticleOptions(ROZE_K, 1.2f), h.x, h.y, h.z, 3, 0.6, 0.15, 0.6, 0);
        }
        if (tickCount % 2 == 0) {   // (the flock follows him in its formation, unless a sheep is charging or at the bell)
            for (Z3Doel d : leegSchapen()) {
                if (tickCount >= bezigTot[d.nummer]) {
                    Vec3 doel = formatie(d.nummer);
                    Vec3 nu = d.position();
                    d.zetPlek(nu.lerp(new Vec3(doel.x, Z11BazenPlekken.opVloer(sl, doel).y, doel.z), 0.2));
                }
            }
        }
    }

    @Override
    protected void zLeeg() {
        praat("kudde.weg");
        super.zLeeg();
    }

    // ---- cheered up -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 360;
    }

    @Override
    protected void opPlof() {
        stormT = -1;
        entityData.set(LEEG, false);
        super.opPlof();
        praat("kudde.vol.1");
        if (level() instanceof ServerLevel sl) {
            Z11Wezen.vullen(sl, position(), getBbHeight(), getBbWidth());
            sl.playSound(null, blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 3f, 0.7f);
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 70, () -> {
                if (!isRemoved()) {
                    praat("kudde.vol.2");
                }
            });
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("kudde.klaar"), ChatFormatting.LIGHT_PURPLE);
    }
}
