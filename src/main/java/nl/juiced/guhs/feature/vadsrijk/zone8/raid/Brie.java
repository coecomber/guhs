package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Z8-RAID stop 6 (part 4): "Brie's Grote Bluf" (concept A, standing; two looks: with the badger helmet, and without it).
 * <ul>
 *   <li>He ANNOUNCES every move ({@link #kondigAan}) and waits 2.6 s. Does he fiddle with a medal (phase 2: his tail fiddles), then it is
 *       a <b>bluf</b>: nothing happens, or something very small. Are his paws still, then it is real.</li>
 *   <li>Stand where you are at a bluf (within 3 blocks): when at least half of the fighters do, it is seen through: a medal less, a layer
 *       of <b>Trots</b> less (every medal takes 7 % of your hits away) and he leaks air (5 s, +50 %). Most people ran: a medal more.</li>
 *   <li>Phase 2 (66 %, and half the medals gone), phase 3 (33 %, no medals left): he has nothing left to fiddle with and says only true
 *       things, and that is the scariest of all: "Ik kom van LINKS!"</li>
 * </ul>
 * The phases wait for their medals, but nobody gets stuck: after three believed blufs in a row his chest is so full that a medal pops off
 * by itself.
 */
public class Brie extends Z8RaidBaas {
    private static final EntityDataAccessor<Boolean> MASKER = SynchedEntityData.defineId(Brie.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MEDAILLES = SynchedEntityData.defineId(Brie.class, EntityDataSerializers.INT);
    static final double BLIJF = 3.0, TROTS = 0.07;
    static final int AANKONDIGING = 52;

    /** What he can announce. */
    public enum Zet {
        KANONNEN, DRAAK, VLOER, ONZICHTBAAR, WAPEN, OVERGAVE;

        String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private int zetCd = 60, aanT = -1, lek, opRij;
    @Nullable
    private Zet zet;
    private boolean bluf, klaargezet;
    private final Map<UUID, Vec3> plekken = new HashMap<>();
    private Zet vorige = Zet.OVERGAVE;
    private int vloerAs;
    /** Gametests: forced answers (null = random). */
    @Nullable
    public Boolean testBluf;
    public int aankondigingen, doorzien, geloofd, echteZetten, eerlijk;

    public Brie(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MASKER, true);
        b.define(MEDAILLES, 6);
    }

    public boolean masker() {
        return entityData.get(MASKER);
    }

    public int medailles() {
        return entityData.get(MEDAILLES);
    }

    public int maxMedailles() {
        return Z8Schaal.medailles(n());
    }

    void zetMedailles(int m) {
        entityData.set(MEDAILLES, Math.max(0, Math.min(maxMedailles(), m)));
    }

    @Override
    public String baasId() {
        return "brie";
    }

    @Override
    public int halte() {
        return 6;
    }

    @Override
    protected boolean raidEindbaas() {
        return true;
    }

    @Override
    protected double basisHp() {
        return 52000;
    }

    @Override
    protected double basisKlap() {
        return 275;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    protected int enrageTicks() {
        return (int) (20 * 60 * 10 * Z8Schaal.enrageFactor(n()));
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"roep", "friemel", "staart", "stil", "sla", "zwaai", "zwel", "leeg", "pop", "opgeven"};
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return (lek > 0 ? 1.5 : 1.0) * Math.max(0.4, 1 - TROTS * medailles());
    }

    /** A phase waits for its medals (a hair above the threshold, so the phase itself starts by a hit). */
    @Override
    protected double vadsVloer() {
        if (fase() == 1) {   // (never two phases in one hit)
            return medailles() * 2 > maxMedailles() ? 0.665 : 0.335;
        }
        return fase() == 2 && medailles() > 0 ? 0.335 : 0;
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.z8raid.brie.trots";
    }

    @Override
    public void schaal(int spelers) {
        boolean eerst = !klaargezet;
        super.schaal(spelers);
        if (eerst) {
            klaargezet = true;
            zetMedailles(maxMedailles());
        }
    }

    @Override
    protected void opFase(int fase) {
        if (fase == 2) {
            zetMasker(false);
            kaartAlle("vadsrijk.z8raid.brie.fase2", PAARS);
            zegGroep("vadsrijk.z8raid.brie.zeg.fase2");
        } else if (fase == 3) {
            zetMasker(false);
            zetMedailles(0);
            kaartAlle("vadsrijk.z8raid.brie.fase3", GEEL);
            zegGroep("vadsrijk.z8raid.brie.zeg.fase3");
            anim("leeg");
            aanT = -1;
            zet = null;
            zetCd = 40;
        }
    }

    /** POP: the helmet flies off (once). */
    void zetMasker(boolean op) {
        if (!op && masker() && level() instanceof ServerLevel sl) {
            entityData.set(MASKER, false);
            anim("pop");
            Vec3 v = position().add(0, getBbHeight(), 0);
            sl.sendParticles(ParticleTypes.POOF, v.x, v.y, v.z, 20, 0.4, 0.4, 0.4, 0.1);
            sl.playSound(null, blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.HOSTILE, 2f, 0.7f);
            zegGroep("vadsrijk.z8raid.brie.zeg.pop");
        } else if (op) {
            entityData.set(MASKER, true);
        }
    }

    // ---- announcements --------------------------------------------------------------------------------------------------------

    public boolean kondigtAan() {
        return aanT >= 0;
    }

    @Nullable
    public Zet zet() {
        return zet;
    }

    public boolean bluft() {
        return aanT >= 0 && bluf;
    }

    /** Announces this move; {@code b} = it is a bluf. */
    public void kondigAan(ServerLevel sl, Zet z, boolean b) {
        aankondigingen++;
        zet = z;
        bluf = b || z == Zet.DRAAK;
        aanT = 0;
        vorige = z;
        vloerAs = getRandom().nextInt(4);
        plekken.clear();
        for (ServerPlayer p : strijders()) {
            plekken.put(p.getUUID(), p.position());
        }
        getNavigation().stop();
        anim("roep");
        zegGroep("vadsrijk.z8raid.brie.kondig." + z.id());
        zeg("vadsrijk.z8raid.brie.zet." + z.id(), ChatFormatting.GOLD);   // (over the hotbar: a title card would hide his paws)
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.HOSTILE, 1.5f, 0.8f);
    }

    private void aanTick(ServerLevel sl, List<ServerPlayer> l) {
        if (aanT < 0) {
            return;
        }
        aanT++;
        getNavigation().stop();
        if (!l.isEmpty()) {
            getLookControl().setLookAt(l.get(0), 20, 20);
        }
        if (aanT >= 8 && aanT % 12 == 0) {
            if (bluf && fase() == 1) {
                anim("friemel");
                Vec3 v = position().add(getLookAngle().multiply(0.7, 0, 0.7).normalize().scale(0.9)).add(0, 2.1, 0);
                sl.sendParticles(ParticleTypes.WAX_ON, v.x, v.y, v.z, 5, 0.2, 0.2, 0.2, 0);
                sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 0.5f, 1.6f);
            } else if (bluf) {
                anim("staart");
                Vec3 v = position().subtract(getLookAngle().multiply(1, 0, 1).normalize().scale(1.1)).add(0, 1.2, 0);
                sl.sendParticles(ParticleTypes.CHERRY_LEAVES, v.x, v.y, v.z, 4, 0.2, 0.2, 0.2, 0);
            } else {
                anim("stil");
            }
        }
        if (aanT >= tg(AANKONDIGING)) {
            Zet z = zet;
            boolean b = bluf;
            aanT = -1;
            zet = null;
            if (b) {
                blufAf(sl, z);
            } else {
                echt(sl, z);
            }
        }
    }

    /** A bluf ends: who stood still? */
    void blufAf(ServerLevel sl, Zet z) {
        klein(sl, z);
        if (z == Zet.OVERGAVE) {
            for (ServerPlayer p : mechRond(position(), 5.5, 0.24, "overgave")) {
                duw(p, position(), 1.0);
            }
            anim("sla");
        }
        List<ServerPlayer> l = strijders();
        int stil = 0;
        for (ServerPlayer p : l) {
            Vec3 v = plekken.get(p.getUUID());
            if (v != null && v.subtract(p.position()).multiply(1, 0, 1).length() <= BLIJF) {
                stil++;
            }
        }
        if (l.isEmpty()) {
            return;
        }
        if (z == Zet.OVERGAVE || stil * 2 >= l.size()) {
            doorzien++;
            opRij = 0;
            zetMedailles(medailles() - 1);
            lek = 100;
            anim("leeg");
            Statussen.geef(this, Status.VERDOOFD, 40, 1, null);
            kaartAlle("vadsrijk.z8raid.brie.doorzien", GEEL);
            zegGroep("vadsrijk.z8raid.brie.zeg.doorzien." + getRandom().nextInt(4));
            Vfx.deeltjes(sl, Deeltje.ROOK, position().add(0, 2, 0), 20, 0xFFFFFF, 0.8, 0.1);
            sl.playSound(null, blockPosition(), SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.HOSTILE, 2f, 0.8f);
            if (doorzien == 1) {
                later(30, () -> zetMasker(false));
            }
        } else {
            geloofd++;
            anim("zwel");
            if (++opRij >= 3) {   // so full that one pops off: never a stuck fight
                opRij = 0;
                zetMedailles(medailles() - 1);
                zeg("vadsrijk.z8raid.brie.springt", ChatFormatting.GOLD);
            } else {
                zetMedailles(medailles() + 1);
                zeg("vadsrijk.z8raid.brie.geloofd", ChatFormatting.RED);
            }
            zegGroep("vadsrijk.z8raid.brie.zeg.geloofd");
            sl.playSound(null, blockPosition(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.HOSTILE, 2f, 0.9f);
        }
    }

    /** The little thing a bluf really is. */
    private void klein(ServerLevel sl, Zet z) {
        Vec3 v = position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(2)).add(0, 1, 0);
        switch (z) {
            case KANONNEN -> sl.sendParticles(ParticleTypes.ITEM_SLIME, v.x, v.y, v.z, 3, 0.1, 0.1, 0.1, 0.05);
            case DRAAK -> sl.sendParticles(ParticleTypes.END_ROD, v.x, v.y, v.z, 12, 0.3, 0.6, 0.3, 0.02);
            case VLOER -> sl.sendParticles(ParticleTypes.POOF, v.x, v.y - 0.9, v.z, 6, 0.4, 0.05, 0.4, 0.01);
            default -> sl.sendParticles(ParticleTypes.WHITE_ASH, v.x, v.y, v.z, 12, 0.3, 0.3, 0.3, 0.01);
        }
        if (z != Zet.OVERGAVE) {
            zeg("vadsrijk.z8raid.brie.klein." + z.id(), ChatFormatting.GRAY);
        }
    }

    // ---- the real ones ----------------------------------------------------------------------------------------------------------

    void echt(ServerLevel sl, Zet z) {
        echteZetten++;
        List<ServerPlayer> l = strijders();
        if (l.isEmpty()) {
            return;
        }
        switch (z) {
            case KANONNEN -> {   // four (or more) cheese cannons over the deck
                int n = 3 + m();
                for (int i = 0; i < n; i++) {
                    Vec3 v = i < l.size() ? voetVan(l.get(i)) : voetVan(zMidden().add(getRandom().nextGaussian() * 8, 0, getRandom().nextGaussian() * 8));
                    later(i * 5, () -> inslag(v, 3.6, 30, 0.24, "kaaskanon", null, ParticleTypes.EXPLOSION));
                }
                anim("sla");
                rustT = 50;
            }
            case VLOER -> vloer(sl);
            case ONZICHTBAAR -> {
                ServerPlayer p = l.get(getRandom().nextInt(l.size()));
                rook(sl, position(), 2);
                Vec3 achter = voetVan(p.position().subtract(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2)));
                later(14, () -> {
                    snapTo(achter.x, zMidden().y, achter.z, getYRot(), 0);
                    rook(sl, position(), 2);
                    inslag(position(), 3.8, 22, 0.24, "verrassing", null, ParticleTypes.SWEEP_ATTACK);
                    anim("sla");
                });
                rustT = 50;
            }
            case WAPEN -> zwaai(sl);
            default -> rustT = 20;
        }
    }

    /** Half the deck folds open: which half shows for two seconds. */
    void vloer(ServerLevel sl) {
        Vec3 m = zMidden();
        int as = vloerAs;
        double dx = as == 0 ? 1 : as == 1 ? -1 : 0, dz = as == 2 ? 1 : as == 3 ? -1 : 0;
        int w = tg(44);
        for (int i = 0; i < 4; i++) {
            double d = 2.2 + i * 4.2;
            Vec3 a = m.add(dx * d - dz * 17, 0, dz * d - dx * 17), b = m.add(dx * d + dz * 17, 0, dz * d + dx * 17);
            Telegraaf.lijn(sl, a, b, 4.2, w, ROOD);
        }
        sl.playSound(null, blockPosition(), SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.HOSTILE, 2f, 0.6f);
        later(w, () -> {
            for (ServerPlayer p : strijders()) {
                double s = (p.getX() - m.x) * dx + (p.getZ() - m.z) * dz;
                if (s > 0.3) {
                    mech(p, 0.32, "vloer");
                    p.setDeltaMovement(-dx * 1.1, 0.75, -dz * 1.1);
                    p.hurtMarked = true;
                }
            }
            Vfx.schud(sl, m, 24, 0.6f, 12);
            sl.playSound(null, blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.HOSTILE, 2f, 0.5f);
        });
        rustT = w + 30;
    }

    /** The banner goes round once: walk along with it, or stay inside its reach close to him. */
    void zwaai(ServerLevel sl) {
        Vec3 m = new Vec3(getX(), zMidden().y, getZ());
        ServerPlayer d = strijders().get(0);
        double start = Math.atan2(d.getZ() - m.z, d.getX() - m.x) + Math.PI * 0.6;
        double om = getRandom().nextBoolean() ? 1 : -1;
        int w = tg(30), duur = 56;
        Telegraaf.lijn(sl, m, m.add(Math.cos(start) * 16, 0, Math.sin(start) * 16), 2.4, w, ROOD);
        anim("zwaai");
        java.util.Set<UUID> geraakt = new java.util.HashSet<>();
        taak(t -> {
            if (t < w) {
                return false;
            }
            double a = start + om * (t - w) / (double) duur * Math.PI * 2;
            Vec3 b = m.add(Math.cos(a) * 16, 0, Math.sin(a) * 16);
            if ((t - w) % 2 == 0) {
                Vfx.straal(sl, m.add(0, 1.2, 0), b.add(0, 1.2, 0), 0.8, 0xF6F2E6, 3);
            }
            for (ServerPlayer p : strijders()) {
                if (!geraakt.contains(p.getUUID()) && p.position().subtract(m).multiply(1, 0, 1).length() > 2.2 && inStrook(p.position(), m, b, 1.3)) {
                    geraakt.add(p.getUUID());
                    mech(p, 0.22, "vaandel");
                    duw(p, m, 1.0);
                }
            }
            return t - w >= duur;
        });
        rustT = w + duur + 20;
    }

    /** Phase 3: "Ik kom van LINKS!" - and he does. 0 left (north), 1 right (south), 2 front (west), 3 back (east). */
    public void eerlijk(ServerLevel sl, int kant) {
        eerlijk++;
        zegGroep("vadsrijk.z8raid.brie.eerlijk." + kant);
        zeg("vadsrijk.z8raid.brie.kant." + kant, ChatFormatting.GOLD);
        Vec3 m = zMidden();
        double dx = kant == 2 ? -1 : kant == 3 ? 1 : 0, dz = kant == 0 ? -1 : kant == 1 ? 1 : 0;
        Vec3 van = m.add(dx * 15, 0, dz * 15), naar = m.subtract(dx * 4, 0, dz * 4);
        int w = tg(46);
        zSpring(van, 16, 3);
        later(6, () -> {
            for (int i = -1; i <= 1; i++) {
                Vec3 o = new Vec3(dz * i * 7, 0, dx * i * 7);
                Telegraaf.lijn(sl, van.add(o), naar.add(o), 7, w - 6, ROOD);
            }
        });
        later(w, () -> {
            anim("sla");
            zSpring(naar, 12, 1.2);
            for (ServerPlayer p : strijders()) {
                Vec3 r = p.position().subtract(m);
                double langs = r.x * dx + r.z * dz, opzij = Math.abs(r.x * dz + r.z * dx);
                if (langs > -4.5 && opzij < 10.5) {
                    mech(p, 0.26, "eerlijk");
                    p.setDeltaMovement(-dx * 0.9, 0.5, -dz * 0.9);
                    p.hurtMarked = true;
                }
            }
            Vfx.golf(sl, naar, 8, 0xFFF0C0, 10);
        });
        rustT = w + 40;
    }

    // ---- the rotation ---------------------------------------------------------------------------------------------------------

    @Override
    protected boolean bezig() {
        return super.bezig() || aanT >= 0;
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        rustT = 12;   // (announcements have their own clock, see vecht)
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("sla");
        zRaak(d, 1.0, "kaasmes");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (lek > 0) {
            lek--;
            if (tickCount % 4 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 1, 0.2, 0.2, 0.2, 0.08);
            }
        }
        aanTick(sl, l);
        if (inIntro() || l.isEmpty() || aanT >= 0 || zInSprong()) {
            return;
        }
        if (--zetCd > 0) {
            return;
        }
        if (fase() >= 3) {
            zetCd = 20 * 6;
            eerlijk(sl, getRandom().nextInt(4));
            return;
        }
        zetCd = fase() == 2 ? 20 * 8 : 20 * 9;
        Zet z = vorige;
        while (z == vorige || (z == Zet.OVERGAVE && fase() < 2)) {
            z = Zet.values()[getRandom().nextInt(Zet.values().length)];
        }
        boolean b = testBluf != null ? testBluf : z == Zet.OVERGAVE || z == Zet.DRAAK || getRandom().nextInt(100) < 58;
        kondigAan(sl, z, b);
    }

    @Override
    public List<Object[]> hudExtra() {
        return fase() >= 3 ? List.of() : List.of(new Object[][] {{"vadsrijk.z8raid.hud.medailles", (float) (medailles() / (double) Math.max(1, maxMedailles())), false}});
    }

    @Override
    protected void signatuur() {
        zegGroep("vadsrijk.z8raid.brie.zeg.start");
        anim("friemel");
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            zetMasker(false);
            aanT = -1;
            anim("opgeven");
            zegGroep("vadsrijk.z8raid.brie.zeg.einde1");
        }
        super.verslagen(laatste);
        if (!was && geplofd()) {
            zegGroep("vadsrijk.z8raid.brie.zeg.einde2");
        }
    }
}
