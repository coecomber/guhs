package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Floor 2, De Omroepzaal: De Omroep, the Keizerlijke Omroep itself (a brass gramophone automaton on three legs, a giant horn for
 * a head, pressure gauges for cheeks). Eight horns hang round the hall.
 * <ul>
 *   <li><b>Uitzending</b> (every 25 s, 18 s from fase 2): m() horns turn on, each points at a player: that player is
 *       <b>gedempt</b> (hears nothing at all, hits for 25 %, loses 3 % Vads a second, slowed). ANOTHER player switches the horn
 *       off with one right-click. Alone you can do it yourself: right-click it and stay next to it for 3 s. Not off in 20 s =
 *       "Oorverdovende stilte": 45 % on the muted player.</li>
 *   <li><b>Volle uitzending</b> (at 66 % and 33 %): he shields himself and the pressure rises. m() steam valves (Kleppen) stand
 *       round the hall: stand next to one to turn it shut ({@link Z7Schaal#klepTicks}: 5 s, solo 8 s; two players at a valve
 *       = twice as fast). Dempertjes ({@link Z7Schaal#adds} every 12 s) try to stop you. All shut in 35 s = he overheats
 *       (stunned 10 s, x1.5 for 15 s); too late = 50 % on everyone and everyone gedempt 8 s.</li>
 *   <li>Moves (told by the lamps on that side + the posters): Geluidsgolf (a cone to his target, 35 %), Ruis (a circle under
 *       everyone, 15 %), Ontvanger (STACK on his target), Volume Nul (INTERRUPT: 4 % in 2.5 s, else 30 % + everyone gedempt 5 s).</li>
 * </ul>
 */
public class Omroep extends Z7RaidBaas {
    public static final int DEMP_TICKS = 20 * 20, ZELF_TICKS = 60;
    private final List<UUID> toeters = new ArrayList<>(), kleppen = new ArrayList<>(), dempers = new ArrayList<>();
    /** horn -> the player it mutes. */
    private final Map<UUID, UUID> zendtNaar = new HashMap<>();
    private final Map<UUID, Integer> zendT = new HashMap<>(), zelfT = new HashMap<>(), klepT = new HashMap<>();
    private int uitzendCd = 20 * 15, volT = -1, demperCd, heetT;
    /** Gametests. */
    public int gedempt, uitgezet, verdovend, oververhit, mislukt;

    public Omroep(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "omroep";
    }

    @Override
    public int verdieping() {
        return 2;
    }

    @Override
    protected double basisHp() {
        return 38000;
    }

    @Override
    protected double basisKlap() {
        return 210;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"toeter", "golf", "stamp", "kook"};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.7;
    }

    @Override
    protected boolean immuun() {
        return volT >= 0;
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.z7raid.omroep.immuun";
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return heetT > 0 ? 1.5 : 1.0;
    }

    @Override
    protected void opFase(int fase) {
        if (level() instanceof ServerLevel sl && fase >= 2) {
            volleUitzending(sl);
        }
    }

    public List<Z3Doel> toeters() {
        return doelen(toeters);
    }

    public List<Z3Doel> kleppen() {
        return doelen(kleppen);
    }

    public boolean vol() {
        return volT >= 0;
    }

    private List<Z3Doel> doelen(List<UUID> ids) {
        List<Z3Doel> l = new ArrayList<>();
        if (level() instanceof ServerLevel sl) {
            for (UUID u : ids) {
                if (sl.getEntity(u) instanceof Z3Doel d) {
                    l.add(d);
                }
            }
        }
        return l;
    }

    private Vec3 toeterPlek(int i) {
        if (testN > 0) {
            double a = Z7RaidPlekken.toeterHoek(i);
            return zMidden().add(Math.cos(a) * 12, 1, Math.sin(a) * 12);
        }
        return Z7RaidPlekken.toeter(i);
    }

    /** The eight horns on the wall (made on the first tick of a fight; they belong to this boss). */
    public void hangToeters(ServerLevel sl) {
        if (!toeters.isEmpty()) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            if (Z7RaidRegistry.TOETER.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Z3Doel d) {
                Vec3 v = toeterPlek(i);
                d.koppel(this, i, 1000, v);
                d.zetRaakbaar(false);
                d.zetStand(0);
                d.setNoGravity(true);
                d.kijk((float) Math.toDegrees(Math.atan2(zMidden().z - v.z, zMidden().x - v.x)) - 90f);
                sl.addFreshEntity(d);
                toeters.add(d.getUUID());
            }
        }
    }

    // ---- the broadcast: horns mute players ------------------------------------------------------------------------------------

    public void uitzending(ServerLevel sl, List<ServerPlayer> l) {
        hangToeters(sl);
        List<ServerPlayer> vrij = new ArrayList<>(l);
        vrij.removeIf(Z7Raid::gedempt);
        java.util.Collections.shuffle(vrij, new java.util.Random(getRandom().nextLong()));
        List<Z3Doel> stil = new ArrayList<>(toeters());
        stil.removeIf(d -> d.stand() != 0);
        java.util.Collections.shuffle(stil, new java.util.Random(getRandom().nextLong()));
        int k = Math.min(m(), Math.min(vrij.size(), stil.size()));
        for (int i = 0; i < k; i++) {
            Z3Doel t = stil.get(i);
            ServerPlayer p = vrij.get(i);
            t.zetStand(1);
            t.speel("schiet");
            zendtNaar.put(t.getUUID(), p.getUUID());
            zendT.put(t.getUUID(), 0);
            Z7Raid.demp(p, DEMP_TICKS + 20);
            gedempt++;
            meld(p, "vadsrijk.z7raid.omroep.jij_gedempt", ChatFormatting.DARK_PURPLE);
            if (testN == 0) {
                Z7RaidBouw.lamp(sl, 2, (t.nummer * 2) % Z7RaidPlekken.LAMPEN, true);
                Z7RaidBouw.lamp(sl, 2, (t.nummer * 2 + 1) % Z7RaidPlekken.LAMPEN, true);
            }
        }
        if (k > 0) {
            anim("toeter");
            regel("uitzending", Z7RaidBouw.PAPIER_GRIJS);
            zeg("vadsrijk.z7raid.omroep.uitzending", ChatFormatting.GRAY, k);
        }
        uitzendCd = fase() >= 2 ? 20 * 18 : 20 * 25;
    }

    /** Right-click on a horn: someone else = off at once; the muted player himself = stay 3 s next to it. */
    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (toeters.contains(d.getUUID())) {
            UUID doel = zendtNaar.get(d.getUUID());
            if (doel == null) {
                meld(p, "vadsrijk.z7raid.omroep.toeter_al_uit", ChatFormatting.GRAY);
                return;
            }
            if (!doel.equals(p.getUUID())) {
                toeterUit(sl, d, p);
            } else if (!zelfT.containsKey(d.getUUID())) {
                zelfT.put(d.getUUID(), 0);
                meld(p, "vadsrijk.z7raid.omroep.zelf", ChatFormatting.LIGHT_PURPLE);
            }
        } else if (kleppen.contains(d.getUUID())) {
            meld(p, "vadsrijk.z7raid.omroep.klep_blijf", ChatFormatting.AQUA);
        }
    }

    public void toeterUit(ServerLevel sl, Z3Doel t, @Nullable ServerPlayer wie) {
        UUID doel = zendtNaar.remove(t.getUUID());
        zendT.remove(t.getUUID());
        zelfT.remove(t.getUUID());
        t.zetStand(0);
        uitgezet++;
        sl.sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 0.8, t.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        if (testN == 0) {
            Z7RaidBouw.lamp(sl, 2, (t.nummer * 2) % Z7RaidPlekken.LAMPEN, false);
            Z7RaidBouw.lamp(sl, 2, (t.nummer * 2 + 1) % Z7RaidPlekken.LAMPEN, false);
        }
        if (doel != null && sl.getEntity(doel) instanceof ServerPlayer p) {
            Z7Raid.ontdemp(p);
            meld(p, "vadsrijk.z7raid.omroep.weer_horen", ChatFormatting.GREEN);
        }
        if (wie != null) {
            meld(wie, "vadsrijk.z7raid.omroep.uitgezet", ChatFormatting.GREEN);
        }
        if (zendtNaar.isEmpty() && volT < 0) {
            regel("rust", 0);
        }
    }

    private void zendTick(ServerLevel sl) {
        for (Z3Doel t : toeters()) {
            UUID doel = zendtNaar.get(t.getUUID());
            if (doel == null) {
                continue;
            }
            ServerPlayer p = sl.getEntity(doel) instanceof ServerPlayer sp ? sp : null;
            if (p == null || !p.isAlive() || nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen.beschermd(p)) {
                toeterUit(sl, t, null);
                continue;
            }
            int z = zendT.merge(t.getUUID(), 1, Integer::sum);
            if (z % 10 == 0) {
                Vfx.straal(sl, t.position().add(0, 0.6, 0), p.position().add(0, 1.2, 0), 0.35, STIL, 10);
            }
            if (z % 20 == 0) {
                mech(p, 0.03, "gedempt");
                Z7Raid.demp(p, 30);
            }
            Integer zelf = zelfT.get(t.getUUID());
            if (zelf != null) {
                if (p.distanceToSqr(t) < 3.2 * 3.2) {
                    zelfT.put(t.getUUID(), zelf + 1);
                    if (zelf % 10 == 0) {
                        sl.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + 0.6, t.getZ(), 4, 0.3, 0.3, 0.3, 0.05);
                    }
                    if (zelf + 1 >= ZELF_TICKS) {
                        toeterUit(sl, t, p);
                        continue;
                    }
                } else {
                    zelfT.remove(t.getUUID());
                }
            }
            if (z >= DEMP_TICKS) {
                verdovend++;
                mech(p, 0.45, "oorverdovende_stilte");
                Vfx.flits(sl, p.position().add(0, 1, 0), 2, STIL);
                toeterUit(sl, t, null);
            }
        }
    }

    // ---- full broadcast: the valves ----------------------------------------------------------------------------------------

    public void volleUitzending(ServerLevel sl) {
        volT = 0;
        klepT.clear();
        for (Z3Doel d : kleppen()) {
            d.discard();
        }
        kleppen.clear();
        int m = m();
        double start = getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < m; i++) {
            if (Z7RaidRegistry.KLEP.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Z3Doel d) {
                double a = start + i * Math.PI * 2 / m;
                Vec3 v = zMidden().add(Math.cos(a) * (testN > 0 ? 10 : 14), 0, Math.sin(a) * (testN > 0 ? 10 : 14));
                d.koppel(this, i, 1000, v);
                d.zetRaakbaar(false);
                d.zetStand(0);
                sl.addFreshEntity(d);
                kleppen.add(d.getUUID());
                klepT.put(d.getUUID(), 0);
                Vfx.zuil(sl, v, 5, STOOM, 40);
            }
        }
        demperCd = 40;
        anim("kook");
        licht(true);
        regel("volle_uitzending", Z7RaidBouw.PAPIER_ROOD);
        kaartAlle("vadsrijk.z7raid.omroep.vol", PAARS);
        zegGroep("vadsrijk.z7raid.omroep.zeg.vol");
    }

    /** How far valve d is shut (0..1). */
    public double klepStand(Z3Doel d) {
        return Math.min(1, klepT.getOrDefault(d.getUUID(), 0) / (double) Z7Schaal.klepTicks(n()));
    }

    /** Dev/gametests: valve d shut at once. */
    public void sluit(ServerLevel sl, Z3Doel d) {
        klepT.put(d.getUUID(), Z7Schaal.klepTicks(n()));
        klepDicht(sl, d);
    }

    private void klepDicht(ServerLevel sl, Z3Doel d) {
        if (d.stand() == 1) {
            return;
        }
        d.zetStand(1);
        d.speel("klop");
        sl.playSound(null, d.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.5f, 0.7f);
        Vfx.deeltjes(sl, Deeltje.ROOK, d.position().add(0, 1, 0), 10, 0xDDDDDD, 0.4, 0.05);
        long dicht = kleppen().stream().filter(k -> k.stand() == 1).count();
        zeg("vadsrijk.z7raid.omroep.klep_dicht", ChatFormatting.AQUA, dicht, kleppen.size());
        if (dicht >= kleppen.size()) {
            oververhit(sl);
        }
    }

    private void oververhit(ServerLevel sl) {
        volT = -1;
        oververhit++;
        heetT = 20 * 15;
        Statussen.geef(this, Status.VERDOOFD, 200, 1, null);
        for (Z3Doel d : kleppen()) {
            d.discard();
        }
        kleppen.clear();
        Vfx.zuil(sl, position(), 8, 0xFFFFFF, 60);
        sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight(), getZ(), 60, 1.2, 1, 1.2, 0.1);
        licht(false);
        regel("rust", 0);
        kaartAlle("vadsrijk.z7raid.omroep.heet", GEEL);
        zegGroep("vadsrijk.z7raid.omroep.zeg.heet");
    }

    private void volTick(ServerLevel sl) {
        if (volT < 0) {
            return;
        }
        volT++;
        int nodig = Z7Schaal.klepTicks(n());
        for (Z3Doel d : kleppen()) {
            if (d.stand() == 1) {
                continue;
            }
            int bij = Math.min(2, inCirkel(d.position(), 2.6).size());
            if (bij > 0) {
                int t = klepT.merge(d.getUUID(), bij, Integer::sum);
                if (volT % 10 == 0) {
                    sl.sendParticles(ParticleTypes.CLOUD, d.getX(), d.getY() + 1.2, d.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
                }
                if (t >= nodig) {
                    klepDicht(sl, d);
                    if (volT < 0) {
                        return;
                    }
                }
            } else if (volT % 10 == 0) {
                sl.sendParticles(ParticleTypes.POOF, d.getX(), d.getY() + 1.4, d.getZ(), 2, 0.1, 0.3, 0.1, 0.05);
            }
        }
        if (--demperCd <= 0) {
            demperCd = 20 * 12;
            dempers(sl);
        }
        if (volT >= 20 * 35) {
            mislukt++;
            volT = -1;
            for (ServerPlayer p : strijders()) {
                mech(p, 0.5, "volle_uitzending");
                Z7Raid.demp(p, 20 * 8);
            }
            for (Z3Doel d : kleppen()) {
                d.discard();
            }
            kleppen.clear();
            Vfx.golf(sl, zMidden(), 22, STIL, 20);
            licht(false);
            regel("rust", 0);
            kaartAlle("vadsrijk.z7raid.omroep.te_laat", ROOD);
        }
    }

    public void dempers(ServerLevel sl) {
        int n = adds(Z7Schaal.adds(n()));
        for (int i = 0; i < n; i++) {
            double a = getRandom().nextDouble() * Math.PI * 2;
            Vec3 v = zMidden().add(Math.cos(a) * 16, 0, Math.sin(a) * 16);
            if (Z7RaidRegistry.DEMPERTJE.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Dempertje d) {
                d.testN = testN;
                d.testFilter = testFilter;
                d.stelIn(mobLevel(), element(), false, java.util.Set.of());
                d.schaal(0);
                d.snapTo(v.x, v.y, v.z, 0, 0);
                d.zetThuis(zMidden());
                sl.addFreshEntity(d);
                dempers.add(d.getUUID());
                Vfx.deeltjes(sl, Deeltje.ROOK, v.add(0, 1, 0), 14, GRAUW, 0.5, 0.05);
            }
        }
    }

    public int dempersOver() {
        return dempers.size();
    }

    // ---- the rotation ---------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || giet() || volT >= 0) {
            rustT = 10;
            return;
        }
        Vec3 m = position();
        ServerPlayer d = zDoel() != null ? zDoel() : l.get(0);
        switch (getRandom().nextInt(4)) {
            case 0 -> {   // Geluidsgolf: a cone at the target
                double richting = Math.atan2(d.getZ() - m.z, d.getX() - m.x);
                int w = tg(40);
                Telegraaf.kegel(sl, m, richting, 16, 70, w, ROOD);
                sector(d.position(), 0.6);
                regel("golf", Z7RaidBouw.PAPIER_ROOD);
                anim("golf");
                later(w, () -> {
                    Vfx.golf(sl, m, 16, MESSING, 10);
                    for (ServerPlayer p : strijders()) {
                        double a = Math.atan2(p.getZ() - m.z, p.getX() - m.x);
                        double verschil = Math.abs(Math.atan2(Math.sin(a - richting), Math.cos(a - richting)));
                        if (verschil <= Math.toRadians(35) && p.distanceToSqr(m) <= 16 * 16) {
                            mech(p, 0.35, "geluidsgolf");
                            duw(p, m, 1.2);
                        }
                    }
                    licht(false);
                    regel("rust", 0);
                });
                laatsteAanval = "geluidsgolf";
                rustT = w + 30;
            }
            case 1 -> {   // Ruis: a circle under everyone
                for (ServerPlayer p : l) {
                    inslag(voetVan(p), 2.6, 40, 0.15, "ruis", null, ParticleTypes.ASH);
                }
                licht(true);
                regel("afstand", Z7RaidBouw.PAPIER_ROOD);
                later(tg(40) + 2, () -> {
                    licht(false);
                    regel("rust", 0);
                });
                laatsteAanval = "ruis";
                rustT = 70;
            }
            case 2 -> {   // Ontvanger: a stack on the target
                Vec3 v = voetVan(d);
                sector(d.position(), 0.4);
                regel("rij", Z7RaidBouw.PAPIER_ROZE);
                stapel(v, 3.2, 60, 0.9, 0.35, Math.min(3, n()), "ontvanger", ok -> {
                    licht(false);
                    regel("rust", 0);
                });
                laatsteAanval = "ontvanger";
                rustT = 90;
            }
            default -> {   // Volume Nul: an interrupt
                anim("kook");
                giet(tg(50), 0.04, () -> {
                    for (ServerPlayer p : strijders()) {
                        mech(p, 0.3, "volume_nul");
                        Z7Raid.demp(p, 100);
                    }
                    Vfx.golf(sl, zMidden(), 22, STIL, 18);
                }, null);
                laatsteAanval = "volume_nul";
                rustT = 90;
            }
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        hangToeters(sl);
        zendTick(sl);
        volTick(sl);
        dempers.removeIf(u -> !(sl.getEntity(u) instanceof Dempertje d) || d.isRemoved() || d.geplofd());
        if (heetT > 0) {
            heetT--;
            if (heetT % 10 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight(), getZ(), 4, 0.6, 0.3, 0.6, 0.05);
            }
        }
        if (gietTick() || inIntro() || l.isEmpty()) {
            return;
        }
        if (volT < 0 && --uitzendCd <= 0) {
            uitzending(sl, l);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : zendtNaar.values()) {
                if (sl.getEntity(u) instanceof ServerPlayer p) {
                    Z7Raid.ontdemp(p);
                }
            }
            for (List<UUID> l : List.of(toeters, kleppen, dempers)) {
                for (UUID u : l) {
                    if (sl.getEntity(u) instanceof LivingEntity e) {
                        e.discard();
                    }
                }
            }
        }
        super.remove(reason);
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was && level() instanceof ServerLevel sl) {
            for (Z3Doel t : toeters()) {
                if (zendtNaar.containsKey(t.getUUID())) {
                    toeterUit(sl, t, null);
                }
            }
            zegGroep("vadsrijk.z7raid.omroep.zeg.einde");
        }
        super.verslagen(laatste);
    }
}
