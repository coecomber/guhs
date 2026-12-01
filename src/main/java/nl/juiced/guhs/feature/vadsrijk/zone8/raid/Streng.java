package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.vfx.BaasVfx;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Z8-RAID stop 5 (part 3): Sergeant Streng, de brulboei (concept B, flat on his belly).
 * <ul>
 *   <li><b>AAAAAN... GETREDEN!</b> ({@link #brul}): his roar rolls over the floor as a ring; jump over it (feet off the ground when it
 *       passes). Phase 2: two rings;</li>
 *   <li><b>De schijnridders</b> ({@link #rij}): a row of knights of Hert, Zwaan and Beer, some of them Mika's. Right-click = offer a knabbel:
 *       a real one eats it ("Njam!"), a Mika refuses and is unmasked. Cuddle the unmasked ones out; a real knight hit first costs you.
 *       While there are Mika's in the row Streng hides behind his list (takes 25 %); all out = he is dizzy for 7 s;</li>
 *   <li>the drill: knechten charge in strips. Phase 3 (25 %): he tears up his list and becomes soft for the first time: small, slow
 *       rings, no more rows.</li>
 * </ul>
 */
public class Streng extends Z8RaidBaas {
    public static final double GOLF_V = 0.5, GOLF_MAX = 22, SPRING = 0.45;

    /** One ring on its way. */
    private static final class Golf {
        final Vec3 m;
        final double fractie;
        final double v;
        double r = 1.5;
        final List<UUID> geraakt = new ArrayList<>();

        Golf(Vec3 m, double fractie, double v) {
            this.m = m;
            this.fractie = fractie;
            this.v = v;
        }
    }

    private final List<Golf> golven = new ArrayList<>();
    private final List<UUID> ridders = new ArrayList<>();
    private final List<Boolean> nepLijst = new ArrayList<>();
    private int brulCd = 80, rijCd = 20 * 12, rijT = -1, dizzy, charge = 20 * 9;
    /** Gametests. */
    public int brullen, golfGeraakt, rijen, gehapt, ontmaskerd, verkeerd, rijenGehaald;

    public Streng(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "streng";
    }

    @Override
    public int halte() {
        return 5;
    }

    @Override
    protected double basisHp() {
        return 40000;
    }

    @Override
    protected double basisKlap() {
        return 260;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"adem", "brul", "fluit", "scheur", "zacht"};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.8;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return dizzy > 0 ? 1.6 : rijBezig() ? 0.25 : 1.0;
    }

    public boolean rijBezig() {
        return rijT >= 0;
    }

    public boolean duizelig() {
        return dizzy > 0;
    }

    public List<RaidDoel> ridders() {
        List<RaidDoel> l = new ArrayList<>();
        if (level() instanceof ServerLevel sl) {
            for (UUID u : ridders) {
                if (sl.getEntity(u) instanceof RaidDoel d) {
                    l.add(d);
                }
            }
        }
        return l;
    }

    /** Is this knight of the row a Mika (gametests, dev)? */
    public boolean nep(Z3Doel d) {
        return d.nummer >= 0 && d.nummer < nepLijst.size() && nepLijst.get(d.nummer);
    }

    @Override
    protected void opFase(int fase) {
        if (fase == 2) {
            kaartAlle("vadsrijk.z8raid.streng.fase2", PAARS);
            zegGroep("vadsrijk.z8raid.streng.zeg.fase2");
            rijCd = Math.min(rijCd, 60);
        } else if (fase == 3) {
            kaartAlle("vadsrijk.z8raid.streng.fase3", GEEL);
            anim("scheur");
            zegGroep("vadsrijk.z8raid.streng.zeg.fase3");
            if (level() instanceof ServerLevel sl) {
                ridderWeg(sl);
                Vfx.deeltjes(sl, Deeltje.VEER, position().add(0, 2, 0), 30, 0xFFFFFF, 1.0, 0.06);
            }
            rijT = -1;
        }
    }

    // ---- the roar -------------------------------------------------------------------------------------------------------------

    public void brul(ServerLevel sl, int ringen) {
        brullen++;
        boolean zacht = fase() >= 3;
        int w = tg(zacht ? 50 : 44);
        BaasVfx.windup(this, w);
        anim(zacht ? "zacht" : "adem");
        zegGroep(zacht ? "vadsrijk.z8raid.streng.zeg.zacht" : "vadsrijk.z8raid.streng.zeg.aan");
        Vfx.golf(sl, position(), 3, 0xFFFFFF, w);
        for (ServerPlayer p : strijders()) {
            meld(p, "vadsrijk.z8raid.streng.spring", ChatFormatting.GOLD);
        }
        later(w, () -> {
            if (!zacht) {
                zegGroep("vadsrijk.z8raid.streng.zeg.getreden");
                anim("brul");
                Vfx.schud(sl, zMidden(), 24, 0.5f, 10);
            }
            sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, zacht ? 0.4f : 2f, zacht ? 1.8f : 1.2f);
            for (int i = 0; i < ringen; i++) {
                later(i * 22, () -> golven.add(new Golf(new Vec3(getX(), zMidden().y, getZ()), zacht ? 0.10 : 0.22, zacht ? GOLF_V * 0.7 : GOLF_V)));
            }
        });
        rustT = w + 30 + ringen * 22;
    }

    private void golfTick(ServerLevel sl) {
        for (int i = golven.size() - 1; i >= 0; i--) {
            Golf g = golven.get(i);
            g.r += g.v;
            if (g.r > GOLF_MAX) {
                golven.remove(i);
                continue;
            }
            int n = (int) Math.max(14, g.r * 4);
            for (int k = 0; k < n; k++) {
                double a = (k + (tickCount % 2) * 0.5) * Math.PI * 2 / n;
                sl.sendParticles(ParticleTypes.CLOUD, g.m.x + Math.cos(a) * g.r, g.m.y + 0.25, g.m.z + Math.sin(a) * g.r, 1, 0.05, 0.05, 0.05, 0);
            }
            for (ServerPlayer p : strijders()) {
                double d = Math.sqrt((p.getX() - g.m.x) * (p.getX() - g.m.x) + (p.getZ() - g.m.z) * (p.getZ() - g.m.z));
                if (Math.abs(d - g.r) <= Math.max(0.55, g.v) && !g.geraakt.contains(p.getUUID())) {
                    g.geraakt.add(p.getUUID());
                    if (p.getY() - g.m.y < SPRING) {
                        golfGeraakt++;
                        mech(p, g.fractie, "brul");
                        duw(p, g.m, 0.8);
                    }
                }
            }
        }
    }

    // ---- the row of knights ---------------------------------------------------------------------------------------------------

    /** A row in the west: real knights and Mika's, mixed. */
    public void rij(ServerLevel sl) {
        ridderWeg(sl);
        rijen++;
        int n = Z8Schaal.ridders(n()), nep = Z8Schaal.nep(n());
        nepLijst.clear();
        for (int i = 0; i < n; i++) {
            nepLijst.add(i < nep);
        }
        Collections.shuffle(nepLijst, new java.util.Random(getRandom().nextLong()));
        for (int i = 0; i < n; i++) {
            if (Z8RaidRegistry.RIDDER.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof RaidDoel d) {
                Vec3 v = zMidden().add(-12, 0, (i - (n - 1) / 2.0) * 3.6);
                d.bind(this, i, 5200, v);
                d.zetRaakbaar(true);
                d.zetStand(getRandom().nextInt(3));
                d.kijk(-90);
                sl.addFreshEntity(d);
                ridders.add(d.getUUID());
                sl.sendParticles(ParticleTypes.POOF, v.x, v.y + 1, v.z, 10, 0.4, 0.5, 0.4, 0.02);
            }
        }
        rijT = 20 * 26;
        anim("fluit");
        zegGroep("vadsrijk.z8raid.streng.zeg.rij");
        zeg("vadsrijk.z8raid.streng.rij", ChatFormatting.GOLD, nep);
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.HOSTILE, 2f, 2f);
    }

    /** Right-click: a knabbel. */
    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!ridders.contains(d.getUUID()) || d.stand() >= 3 || !(level() instanceof ServerLevel sl)) {
            return;
        }
        if (nep(d)) {
            ontmasker(sl, d);
            meld(p, "vadsrijk.z8raid.streng.geweigerd", ChatFormatting.RED);
        } else {
            gehapt++;
            d.zetStand(d.stand() + 4);
            d.zetRaakbaar(false);
            d.speel("klop");
            meld(p, "vadsrijk.z8raid.streng.njam", ChatFormatting.GREEN);
            sl.sendParticles(ParticleTypes.HEART, d.getX(), d.getY() + 1.8, d.getZ(), 3, 0.3, 0.2, 0.3, 0);
            sl.playSound(null, d.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 1f, 1.1f);
        }
    }

    private void ontmasker(ServerLevel sl, Z3Doel d) {
        if (d.stand() == 3) {
            return;
        }
        ontmaskerd++;
        d.zetStand(3);
        spreek("vadsrijk.z8raid.streng.nep." + getRandom().nextInt(3));
        Vfx.deeltjes(sl, Deeltje.ROOK, d.position().add(0, 1.4, 0), 8, 0x303038, 0.4, 0.04);
    }

    @Override
    public void doelGeraakt(Z3Doel d, double n, @Nullable LivingEntity bron) {
        if (!ridders.contains(d.getUUID()) || !(level() instanceof ServerLevel sl)) {
            return;
        }
        if (nep(d)) {
            ontmasker(sl, d);
        } else if (bron instanceof ServerPlayer p) {
            verkeerd++;
            d.zetRaakbaar(false);   // (one mistake per knight)
            d.zetVads(d.maxVads());
            d.zetStand(d.stand() % 4 + 4);
            spreek("vadsrijk.z8raid.streng.au." + (d.stand() - 4));
            mech(p, 0.16, "verkeerde_ridder");
        }
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (!ridders.remove(d.getUUID()) || !(level() instanceof ServerLevel sl)) {
            return;
        }
        rook(sl, d.position(), 1);
        d.discard();
        kijkRij(sl);
    }

    private boolean nepOver() {
        for (RaidDoel d : ridders()) {
            if (nep(d)) {
                return true;
            }
        }
        return false;
    }

    private void kijkRij(ServerLevel sl) {
        if (rijT >= 0 && !nepOver()) {
            rijT = -1;
            rijenGehaald++;
            dizzy = 20 * 7;
            Statussen.geef(this, Status.VERDOOFD, 140, 1, null);
            kaartAlle("vadsrijk.z8raid.streng.duizelig", GEEL);
            zegGroep("vadsrijk.z8raid.streng.zeg.nietoplijst");
            ridderWeg(sl);
        }
    }

    private void rijTick(ServerLevel sl) {
        if (rijT < 0) {
            return;
        }
        if (--rijT < 0) {   // too late: the Mika's charge
            rijT = -1;
            zeg("vadsrijk.z8raid.streng.telaat", ChatFormatting.RED);
            for (RaidDoel d : ridders()) {
                if (nep(d)) {
                    ServerPlayer p = strijders().isEmpty() ? null : strijders().get(getRandom().nextInt(strijders().size()));
                    if (p != null) {
                        rol(d.position(), voetVan(d.position().add(p.position().subtract(d.position()).normalize().scale(26))), 3, 26, 20, 0.22, "schijnridder", ParticleTypes.POOF, null);
                    }
                }
            }
            later(30, () -> ridderWeg(sl));
        }
    }

    private void ridderWeg(ServerLevel sl) {
        for (RaidDoel d : ridders()) {
            sl.sendParticles(ParticleTypes.POOF, d.getX(), d.getY() + 1, d.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
            d.discard();
        }
        ridders.clear();
    }

    // ---- the rotation ---------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || dizzy > 0) {
            rustT = 10;
            return;
        }
        if (--charge <= 0 || getRandom().nextInt(3) == 0) {
            charge = 3;
            int n = 1 + m() / 2 + (fase() >= 2 ? 1 : 0);
            anim("fluit");
            zegGroep("vadsrijk.z8raid.streng.zeg.exercitie");
            for (int i = 0; i < n; i++) {
                ServerPlayer p = l.get(i % l.size());
                double a = getRandom().nextDouble() * Math.PI * 2;
                Vec3 van = zMidden().add(Math.cos(a) * 16, 0, Math.sin(a) * 16), naar = zMidden().add(p.position().subtract(zMidden()).multiply(1, 0, 1))
                        .subtract(van).normalize().scale(32).add(van);
                later(i * 12, () -> rol(van, naar, 2.6, 34, 22, 0.17, "exercitie", ParticleTypes.CRIT, null));
            }
            laatsteAanval = "exercitie";
            rustT = 70;
        } else {
            brul(sl, fase() == 2 ? 2 : 1);
            laatsteAanval = "brul";
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("fluit");
        zRaak(d, 1.0, "exerceerstok");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        golfTick(sl);
        rijTick(sl);
        if (dizzy > 0) {
            dizzy--;
            return;
        }
        if (inIntro() || l.isEmpty()) {
            return;
        }
        if (--brulCd <= 0) {
            brulCd = fase() >= 3 ? 20 * 6 : 20 * 11;
            brul(sl, fase() == 2 ? 2 : 1);
        }
        if (fase() < 3 && rijT < 0 && --rijCd <= 0) {
            rijCd = 20 * 34;
            rij(sl);
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        return rijT < 0 ? List.of() : List.of(new Object[][] {{"vadsrijk.z8raid.hud.rij", (float) (rijT / (20.0 * 26)), false}});
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            ridderWeg(sl);
        }
        super.remove(reason);
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd()) {
            golven.clear();
            rijT = -1;
            if (level() instanceof ServerLevel sl) {
                ridderWeg(sl);
            }
            anim("zacht");
            zegGroep("vadsrijk.z8raid.streng.zeg.einde1");
            zegGroep("vadsrijk.z8raid.streng.zeg.einde2");
        }
    }
}
