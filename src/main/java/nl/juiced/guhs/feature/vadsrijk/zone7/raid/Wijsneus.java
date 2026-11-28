package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.ArrayList;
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
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vorm;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Floor 3, Het Wijsplatform: <b>Kanselier Wijsneus, de Wijsvinger</b> (a Mika chancellor: long know-it-all nose, monocle, a grey
 * coat with a chain of office, and a giant white glove with one pointing finger).
 * <ul>
 *   <li><b>Fase 1 "Hij wijst"</b> (100-60 %): he points at a spot (the lamps on that side go OUT, a grey circle): 2.5 s later the
 *       floor there is <b>dead terrain</b> (grey): standing in it mutes you and costs 6 % a second. The platform slowly fills
 *       up; the oldest zone fades after 90 s. Vingerprik: a strip from his finger to his target (30 %). Stiltebevel: the posters
 *       say STA STIL: 3 s of checks, who moves takes 15 %.</li>
 *   <li><b>Fase 2 "Jij! Stil!"</b> (60-25 %): he points at a PLAYER: for 8 s that player is the silence (a walking dead zone,
 *       r 3.5: whoever is near is muted and takes 5 % a second); where he stands at the end turns dead (walk to the edge!).
 *       De Stiltewet: an interrupt (4 % in 3 s) or everyone is muted 6 s + 25 %.</li>
 *   <li><b>Fase 3 "Lawaai!"</b> (25-0 %): the horns crackle (a voice nobody heard before speaks through them), then m() Lawaaitoeters
 *       stand on the platform. Right-click one: a blast of noise clears the dead terrain round it (r 7). All of them within 4 s of
 *       each other = he jumps out of his skin: stunned 10 s, x2 damage. Dempertjes try to stop you.</li>
 *   <li>The end: he sneezes from all the noise, and laughs, for the first time in years. The Keizersring van de Wijsvinger
 *       falls from his glove; the horns play Muzikant Mo's song.</li>
 * </ul>
 */
public class Wijsneus extends Z7RaidBaas {
    public static final double DOOD_R = 4.0, MENS_R = 3.5, LAWAAI_R = 7.0;
    public static final int MAX_ZONES = 7;

    /** A dead-terrain circle. */
    public record Stil(Vec3 midden, double r, long sinds) {
    }

    private final List<Stil> stil = new ArrayList<>();
    private final List<UUID> lawaai = new ArrayList<>(), dempers = new ArrayList<>();
    private final List<Long> geblazen = new ArrayList<>();
    private int wijsCd = 20 * 8, mensCd = 20 * 10, lawaaiCd, demperCd, schrikT, bevelT = -1;
    @Nullable
    private UUID mens;
    private int mensT = -1;
    /** Gametests. */
    public int gewezen, doodGeraakt, mensen, schrikken, blazen;

    public Wijsneus(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "wijsneus";
    }

    @Override
    public int verdieping() {
        return 3;
    }

    @Override
    protected double basisHp() {
        return 46000;
    }

    @Override
    protected double basisKlap() {
        return 225;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected int enrageTicks() {
        return (int) (20 * 60 * 10 * Z7Schaal.enrageFactor(n()));
    }

    @Override
    protected boolean isMika() {
        return true;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"wijs", "prik", "bevel", "schrik", "nies", "lach"};
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return schrikT > 0 ? 2.0 : 1.0;
    }

    public List<Stil> stillePlekken() {
        return stil;
    }

    public List<Z3Doel> lawaaitoeters() {
        List<Z3Doel> l = new ArrayList<>();
        if (level() instanceof ServerLevel sl) {
            for (UUID u : lawaai) {
                if (sl.getEntity(u) instanceof Z3Doel d) {
                    l.add(d);
                }
            }
        }
        return l;
    }

    public boolean geschrokken() {
        return schrikT > 0;
    }

    /** Is this point in dead terrain? */
    public boolean inStilte(Vec3 v) {
        for (Stil s : stil) {
            double dx = v.x - s.midden().x, dz = v.z - s.midden().z;
            if (dx * dx + dz * dz <= s.r() * s.r() && Math.abs(v.y - s.midden().y) < 2.5) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            kaartAlle("vadsrijk.z7raid.wijsneus.fase2", PAARS);
            zegGroep("vadsrijk.z7raid.wijsneus.zeg.fase2");
            mensCd = 40;
        } else if (fase == 3) {
            kaartAlle("vadsrijk.z7raid.wijsneus.fase3", GEEL);
            zegGroep("vadsrijk.z7raid.wijsneus.zeg.fase3");
            later(40, () -> spreek("vadsrijk.z7raid.wijsneus.keizer.1"));
            later(100, () -> spreek("vadsrijk.z7raid.wijsneus.keizer.2"));
            later(150, () -> zegGroep("vadsrijk.z7raid.wijsneus.zeg.keizer"));
            lawaaiCd = 160;
            demperCd = 200;
        }
    }

    // ---- he points: dead terrain --------------------------------------------------------------------------------------------

    public void wijs(ServerLevel sl, Vec3 naar) {
        gewezen++;
        Vec3 v = voetVan(naar);
        int w = tg(50);
        anim("wijs");
        Vfx.decal(sl, Vorm.cirkel(DOOD_R), v, 0, w, GRAUW, Vfx.nieuweGroep());
        Vfx.straal(sl, position().add(0, 1.6, 0), v.add(0, 0.3, 0), 0.25, 0xFFFFFF, w);
        if (testN == 0) {   // the lamps on that side go OUT, the rest stay on: "that side goes silent"
            Vec3 m = zMidden();
            double h = Math.atan2(v.z - m.z, v.x - m.x);
            for (int i = 0; i < Z7RaidPlekken.LAMPEN; i++) {
                double d = Math.abs(Math.atan2(Math.sin(Z7RaidPlekken.lampHoek(i) - h), Math.cos(Z7RaidPlekken.lampHoek(i) - h)));
                Z7RaidBouw.lamp(sl, 3, i, d > 0.5);
            }
        }
        later(w, () -> maakStil(sl, v, DOOD_R));
    }

    public void maakStil(ServerLevel sl, Vec3 v, double r) {
        if (stil.size() >= MAX_ZONES + m()) {
            Stil oud = stil.remove(0);
            herstel(sl, oud.midden(), oud.r());
        }
        stil.add(new Stil(v, r, sl.getGameTime()));
        if (testN == 0) {
            Z7RaidBouw.dood(sl, v, r);
        }
        sl.sendParticles(ParticleTypes.ASH, v.x, v.y + 0.5, v.z, 40, r * 0.4, 0.3, r * 0.4, 0.01);
        Vfx.golf(sl, v, r, STIL, 10);
    }

    private void herstel(ServerLevel sl, Vec3 v, double r) {
        int y = (int) Math.floor(v.y) - 1;
        for (var e : List.copyOf(Z7RaidBouw.DOOD_OUD.entrySet())) {
            var b = e.getKey();
            double dx = b.getX() + 0.5 - v.x, dz = b.getZ() + 0.5 - v.z;
            if (b.getY() == y && dx * dx + dz * dz <= r * r + 0.5 && !stilOp(b.getX() + 0.5, b.getZ() + 0.5)) {
                if (sl.getBlockState(b).equals(Z7RaidBouw.DOOD)) {
                    sl.setBlock(b, e.getValue(), 2);
                }
                Z7RaidBouw.DOOD_OUD.remove(b);
            }
        }
    }

    private boolean stilOp(double x, double z) {
        for (Stil s : stil) {
            double dx = x - s.midden().x, dz = z - s.midden().z;
            if (dx * dx + dz * dz <= s.r() * s.r()) {
                return true;
            }
        }
        return false;
    }

    private void stilTick(ServerLevel sl) {
        long nu = sl.getGameTime();
        for (int i = stil.size() - 1; i >= 0; i--) {
            if (nu - stil.get(i).sinds() > 20 * 90) {
                Stil s = stil.remove(i);
                herstel(sl, s.midden(), s.r());
            }
        }
        if (tickCount % 20 != 0) {
            return;
        }
        for (Stil s : stil) {
            sl.sendParticles(ParticleTypes.WHITE_ASH, s.midden().x, s.midden().y + 0.3, s.midden().z, 6, s.r() * 0.5, 0.1, s.r() * 0.5, 0);
        }
        for (ServerPlayer p : strijders()) {
            if (inStilte(p.position())) {
                doodGeraakt++;
                mech(p, 0.06, "dood_terrein");
                Z7Raid.demp(p, 30);
            }
        }
    }

    // ---- "Jij! Stil!" -------------------------------------------------------------------------------------------------------

    public void wijsMens(ServerLevel sl, ServerPlayer p) {
        mens = p.getUUID();
        mensT = 20 * 8;
        mensen++;
        anim("wijs");
        regel("jij_stil", Z7RaidBouw.PAPIER_GRIJS);
        sector(p.position(), 0.4);
        meld(p, "vadsrijk.z7raid.wijsneus.jij", ChatFormatting.DARK_PURPLE);
        zeg("vadsrijk.z7raid.wijsneus.mens", ChatFormatting.GRAY, p.getDisplayName());
    }

    private void mensTick(ServerLevel sl) {
        if (mensT < 0) {
            return;
        }
        ServerPlayer p = mens != null && sl.getEntity(mens) instanceof ServerPlayer sp ? sp : null;
        if (p == null || !p.isAlive()) {
            mensT = -1;
            return;
        }
        Z7Raid.demp(p, 30);
        if (mensT % 5 == 0) {
            Vfx.decal(sl, Vorm.cirkel(MENS_R), voetVan(p), 0, 6, GRAUW, Vfx.nieuweGroep());
        }
        if (mensT % 20 == 0) {
            for (ServerPlayer q : strijders()) {
                if (q != p && q.distanceToSqr(p) < MENS_R * MENS_R) {
                    mech(q, 0.05, "jij_stil");
                    Z7Raid.demp(q, 30);
                }
            }
        }
        if (--mensT < 0) {
            maakStil(sl, voetVan(p), MENS_R);
            licht(true);
            regel("rust", 0);
        }
    }

    // ---- "Lawaai!": noise horns ----------------------------------------------------------------------------------------------

    public void zetLawaai(ServerLevel sl) {
        for (Z3Doel d : lawaaitoeters()) {
            d.discard();
        }
        lawaai.clear();
        geblazen.clear();
        int m = m();
        double start = getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < m; i++) {
            if (Z7RaidRegistry.TOETER.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Z3Doel d) {
                double a = start + i * Math.PI * 2 / m;
                Vec3 v = zMidden().add(Math.cos(a) * 9, 0, Math.sin(a) * 9);
                d.koppel(this, i, 1000, v);
                d.zetRaakbaar(false);
                d.zetStand(2);
                d.kijk((float) Math.toDegrees(a) + 90f);
                sl.addFreshEntity(d);
                lawaai.add(d.getUUID());
                Vfx.zuil(sl, v, 6, STOOM, 40);
            }
        }
        regel("lawaai", Z7RaidBouw.PAPIER_ROZE);
        zeg("vadsrijk.z7raid.wijsneus.lawaai", ChatFormatting.LIGHT_PURPLE, m);
        lawaaiCd = 20 * 24;
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl) || !lawaai.contains(d.getUUID()) || d.stand() != 2) {
            return;
        }
        blaas(sl, d, p);
    }

    public void blaas(ServerLevel sl, Z3Doel d, @Nullable ServerPlayer wie) {
        blazen++;
        d.zetStand(0);
        d.speel("schiet");
        Vec3 v = d.position();
        Vfx.golf(sl, v, LAWAAI_R, STOOM, 14);
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v.add(0, 1.5, 0), 30, 0xFF8AD0, 1.5, 0.2);
        sl.sendParticles(ParticleTypes.NOTE, v.x, v.y + 1.8, v.z, 12, 1.2, 0.6, 1.2, 1);
        sl.playSound(null, d.blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.PLAYERS, 3f, 0.8f);
        for (int i = stil.size() - 1; i >= 0; i--) {
            Stil s = stil.get(i);
            if (s.midden().distanceToSqr(v.x, s.midden().y, v.z) <= (LAWAAI_R + s.r()) * (LAWAAI_R + s.r()) * 0.6) {
                stil.remove(i);
                herstel(sl, s.midden(), s.r());
            }
        }
        long nu = sl.getGameTime();
        geblazen.add(nu);
        geblazen.removeIf(t -> nu - t > 80);
        if (wie != null) {
            meld(wie, "vadsrijk.z7raid.wijsneus.geblazen", ChatFormatting.LIGHT_PURPLE, geblazen.size(), lawaai.size());
        }
        if (geblazen.size() >= lawaai.size()) {
            schrik(sl);
        }
    }

    public void schrik(ServerLevel sl) {
        schrikken++;
        schrikT = 20 * 10;
        geblazen.clear();
        Statussen.geef(this, Status.VERDOOFD, 200, 1, null);
        anim("schrik");
        Vfx.schud(sl, zMidden(), 24, 0.6f, 15);
        kaartAlle("vadsrijk.z7raid.wijsneus.schrik", GEEL);
        zegGroep("vadsrijk.z7raid.wijsneus.zeg.schrik");
        licht(true);
        regel("rust", 0);
    }

    // ---- the rotation ---------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || giet() || bevelT >= 0) {
            rustT = 10;
            return;
        }
        ServerPlayer d = zDoel() != null ? zDoel() : l.get(0);
        int keuze = getRandom().nextInt(fase() >= 2 ? 3 : 2);
        if (keuze == 0) {   // Vingerprik: a strip from his finger
            Vec3 a = position(), b = a.add(d.position().subtract(a).multiply(1, 0, 1).normalize().scale(22));
            int w = tg(35);
            Telegraaf.lijn(sl, a, b, 3.0, w, ROOD);
            sector(d.position(), 0.35);
            anim("prik");
            later(w, () -> {
                Vfx.straal(sl, a.add(0, 1, 0), b.add(0, 1, 0), 1.2, 0xFFFFFF, 8);
                for (ServerPlayer p : strijders()) {
                    if (inStrook(p.position(), a, b, 3.0)) {
                        mech(p, 0.3, "vingerprik");
                        duw(p, a, 1.0);
                    }
                }
                licht(true);
            });
            laatsteAanval = "vingerprik";
            rustT = w + 30;
        } else if (keuze == 1) {   // Stiltebevel: STA STIL
            regel("sta_stil", Z7RaidBouw.PAPIER_ROOD);
            anim("bevel");
            bevelT = 0;
            laatsteAanval = "stiltebevel";
            rustT = 140;
        } else {   // De Stiltewet: interrupt
            anim("bevel");
            giet(tg(60), 0.04, () -> {
                for (ServerPlayer p : strijders()) {
                    mech(p, 0.25, "stiltewet");
                    Z7Raid.demp(p, 120);
                }
                Vfx.golf(sl, zMidden(), 22, STIL, 18);
                licht(true);
            }, null);
            laatsteAanval = "stiltewet";
            rustT = 100;
        }
    }

    private void bevelTick(ServerLevel sl) {
        if (bevelT < 0) {
            return;
        }
        bevelT++;
        int w = tg(50);
        if (bevelT >= w && (bevelT - w) % 20 == 0) {
            for (ServerPlayer p : strijders()) {
                if (p.getDeltaMovement().horizontalDistanceSqr() > 0.004 || p.isSprinting()) {
                    mech(p, 0.15, "sta_stil");
                    Vfx.flits(sl, p.position().add(0, 1, 0), 1.0, GRAUW);
                }
            }
        }
        if (bevelT >= w + 60) {
            bevelT = -1;
            regel("rust", 0);
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        stilTick(sl);
        mensTick(sl);
        bevelTick(sl);
        dempers.removeIf(u -> !(sl.getEntity(u) instanceof Dempertje d) || d.isRemoved() || d.geplofd());
        if (schrikT > 0 && --schrikT == 0) {
            zeg("vadsrijk.z7raid.wijsneus.herstelt", ChatFormatting.GRAY);
        }
        if (gietTick() || inIntro() || l.isEmpty()) {
            return;
        }
        if (tickCount % 100 == 0 && schrikT == 0 && mensT < 0) {
            licht(true);   // the platform is lit; only pointing puts a side out
        }
        if (--wijsCd <= 0) {
            wijsCd = fase() >= 2 ? 20 * 9 : 20 * 12;
            ServerPlayer p = l.get(getRandom().nextInt(l.size()));
            wijs(sl, getRandom().nextBoolean() ? p.position() : zMidden().add(getRandom().nextGaussian() * 8, 0, getRandom().nextGaussian() * 8));
        }
        if (fase() >= 2 && mensT < 0 && --mensCd <= 0) {
            mensCd = 20 * 20;
            wijsMens(sl, l.get(getRandom().nextInt(l.size())));
        }
        if (fase() >= 3) {
            if (--lawaaiCd <= 0) {
                zetLawaai(sl);
            }
            if (--demperCd <= 0) {
                demperCd = 20 * 20;
                int n = adds(Z7Schaal.adds(n()));
                for (int i = 0; i < n; i++) {
                    double a = getRandom().nextDouble() * Math.PI * 2;
                    Vec3 v = zMidden().add(Math.cos(a) * 12, 0, Math.sin(a) * 12);
                    if (Z7RaidRegistry.DEMPERTJE.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Dempertje dm) {
                        dm.vloer = 3;
                        dm.testN = testN;
                        dm.testFilter = testFilter;
                        dm.stelIn(mobLevel(), element(), false, java.util.Set.of());
                        dm.schaal(0);
                        dm.snapTo(v.x, v.y, v.z, 0, 0);
                        dm.zetThuis(zMidden());
                        sl.addFreshEntity(dm);
                        dempers.add(dm.getUUID());
                    }
                }
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (List<UUID> l : List.of(lawaai, dempers)) {
                for (UUID u : l) {
                    if (sl.getEntity(u) instanceof LivingEntity e) {
                        e.discard();
                    }
                }
            }
            if (testN == 0) {
                Z7RaidBouw.herstelDood(sl);
            }
        }
        super.remove(reason);
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was && level() instanceof ServerLevel sl) {
            anim("nies");
            zegGroep("vadsrijk.z7raid.wijsneus.zeg.einde1");
            for (Stil s : List.copyOf(stil)) {
                herstel(sl, s.midden(), s.r());
            }
            stil.clear();
            if (testN == 0) {
                Z7RaidBouw.herstelDood(sl);
            }
            Vfx.zuil(sl, position(), 20, STOOM, 120);
        }
        super.verslagen(laatste);
        if (!was && geplofd()) {
            anim("lach");
            zegGroep("vadsrijk.z7raid.wijsneus.zeg.einde2");
            zegGroep("vadsrijk.z7raid.wijsneus.zeg.einde3");
        }
    }
}
