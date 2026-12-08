package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid, stop 4: De Troondeur, Opper-Grijper Pecorino ("de langste arm"; SPELEN11 5.4; helper Maarschalk Drukduim). The hall before the
 * troondeur, long and high. The door slowly shuts (that is the enrage); Drukduim stands in it and holds it open with his shoulder. Pecorino is
 * the longest, thinnest Mika there is, with two grab hooks as long as himself; he grabbed Piepvel in F1. Piepvel squeaks 1 s before every big
 * attack ("!" over his head, also for who plays without sound).
 * <ul>
 *   <li><b>Lange arm</b>: a long thin shadow over the whole hall (1.5 s): step aside.</li>
 *   <li><b>Grijp</b>: he looks at a player (the hook glows, 2 s): whoever puts a gift in his hook first makes the grab fail, and he is open 4 s
 *       (double damage).</li>
 *   <li><b>Naar de deur</b>: he turns and stretches his arm to Drukduim (3 s, a line to the door): somebody must stand between the hook and the
 *       Duim with a gift in hand (a gift is a shield). Else the door shuts a bit more (the enrage meter).</li>
 *   <li><b>"De Keizer heeft lange armen"</b> (phase 3, below 30 %): hooks out of every wall; the safe spots are where the flowers of hq15 lie, or
 *       a flower you put down yourself (a new safe spot, 6 s).</li>
 * </ul>
 * Phase 2 (below 60 %): both hooks at once (a grab and a long arm together). The door shut = a wipe ("Ik. Hield. Hem. Niet. Sorry."). End: both
 * his hooks full of socks, flowers and cookies; he can't do anything any more. He sits down. "Ik heb altijd gegrepen. Ik heb nog nooit iets
 * vastgehouden. Het is anders. Het is warmer." The door opens all the way.
 */
public class Pecorino extends Z11RaidBaas {
    public static final int LANGE_ARM = 0, GRIJP = 1, DEUR = 2, ARMEN = 3;
    int grijpT, deurT = 20 * 22, armenT, openT, gevechtT, fouten;
    /** The grab now: target, until when it can be stopped (game time); the door attack until when. */
    @Nullable
    UUID grijpDoel;
    long grijpTot = -1, deurTot = -1, armenTot = -1;
    private boolean plat;
    /** Gametests. */
    public int grijpen, mislukt, gegrepen, schilden, deurDichter, armen;

    public Pecorino(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "pecorino";
    }

    @Override
    public int halte() {
        return 4;
    }

    @Override
    protected boolean raidEindbaas() {
        return true;
    }

    @Override
    protected double basisHp() {
        return 70000;
    }

    @Override
    protected double basisKlap() {
        return 330;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.60, 0.30};
    }

    @Override
    protected double jaagSnelheid() {
        return grijpTot >= 0 || deurTot >= 0 ? 0 : 0.5;
    }

    @Override
    public double zStraal() {
        return 44;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"lange_arm", "grijp", "deur", "armen", "mis"};
    }

    @Override
    protected int enrageTicks() {
        return 20 * 60 * 30;   // (the real enrage is the door)
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return openT > 0 ? 2.0 : 1.0;
    }

    /** How far the troondeur is shut (0..1; at 1 = a wipe). */
    public double deur() {
        return Math.min(1, gevechtT / (double) Z11Schaal.deurTicks(n()) + fouten * Z11Schaal.deurStap(n()));
    }

    public boolean open() {
        return openT > 0;
    }

    private void piep(ServerLevel sl) {
        Vinger v = Z11Raid.vinger(sl, Vinger.PIEPVEL);
        if (v != null) {
            v.alarm(Z11Schaal.piepVoor(n()) + 20);
            sl.playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.BAT_AMBIENT, SoundSource.NEUTRAL, 1.6f, 1.8f);
        }
        for (ServerPlayer p : strijders()) {
            Z11RaidPayloads.noot(p, "vadsrijk.zone11raid.piepvel.piep", 0xFFB8D8, 20);
        }
    }

    // ---- the attacks ---------------------------------------------------------------------------------------------------------

    /** Lange arm: a long shadow across the hall (1.5 s). */
    void langeArm(ServerLevel sl, ServerPlayer d) {
        anim("lange_arm");
        Vec3 r0 = d.position().subtract(position()).multiply(1, 0, 1);
        final Vec3 r = r0.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r0.normalize();
        Vec3 a = position().subtract(r.scale(2)), b = position().add(r.scale(40));
        int w = tg(30);
        Telegraaf.lijn(sl, a, b, 2.4, w, ROOD);
        taak(i -> {
            if (i < w) {
                return false;
            }
            for (ServerPlayer p : strijders()) {
                if (inStrook(p.position(), a, b, 1.3)) {
                    mech(p, 0.3, "lange_arm");
                    duw(p, p.position().add(-r.z, 0, r.x), 0.9);
                }
            }
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, b.x, b.y + 1, b.z, 4, 1, 0.2, 1, 0);
            return true;
        });
    }

    /** Grijp: he looks at a player, the hook glows 2 s; a gift in his hook in time = it fails. */
    void grijp(ServerLevel sl, ServerPlayer d) {
        grijpen++;
        anim("grijp");
        grijpDoel = d.getUUID();
        int w = tg(40);
        grijpTot = sl.getGameTime() + w;
        Telegraaf.cirkel(sl, voetVan(d), 1.6, w, GEEL);
        meld(d, "vadsrijk.zone11raid.pecorino.kijkt", ChatFormatting.RED);
        piep(sl);
    }

    /** A gift in his hook (anyone, the first). True = he took it (a grab failed, a door push blocked, or at the end: just taken). */
    boolean gave(ServerLevel sl, ServerPlayer p, int soort) {
        if (grijpTot >= 0 && Gaven.neemEen(p, soort)) {
            mislukt++;
            grijpTot = -1;
            grijpDoel = null;
            openT = Z11Schaal.OPEN_TICKS;
            anim("mis");
            zegGroep("vadsrijk.zone11raid.pecorino.zeg.mis");
            kaartAlle("vadsrijk.zone11raid.pecorino.open", GOUD);
            Vfx.deeltjes(sl, Deeltje.HART, position().add(0, getBbHeight() * 0.7, 0), 8, 0xFF8AC0, 0.6, 0.04);
            return true;
        }
        meld(p, "vadsrijk.zone11raid.pecorino.nu_niet", ChatFormatting.GRAY);
        return false;
    }

    private void grijpKlaar(ServerLevel sl) {
        ServerPlayer d = grijpDoel == null ? null : sl.getServer().getPlayerList().getPlayer(grijpDoel);
        grijpTot = -1;
        grijpDoel = null;
        if (d != null && strijders().contains(d)) {
            gegrepen++;
            mech(d, 0.35, "grijp");
            Vec3 r = position().subtract(d.position()).multiply(1, 0, 1);
            if (r.lengthSqr() > 0.01) {
                r = r.normalize();
                d.setDeltaMovement(r.x * 1.4, 0.45, r.z * 1.4);
                d.hurtMarked = true;
            }
            zegGroep("vadsrijk.zone11raid.pecorino.zeg.grijp");
        }
    }

    /** Naar de deur: a line from him to Drukduim (3 s); somebody between with a gift in hand blocks it. */
    void naarDeur(ServerLevel sl) {
        anim("deur");
        int w = tg(60);
        deurTot = sl.getGameTime() + w;
        Telegraaf.lijn(sl, position(), drukduim(), 2.0, w, PAARS);
        zegGroep("vadsrijk.zone11raid.pecorino.zeg.deur");
        kaartAlle("vadsrijk.zone11raid.pecorino.deur", PAARS);
        piep(sl);
    }

    Vec3 drukduim() {
        Vinger v = level() instanceof ServerLevel sl ? Z11Raid.vinger(sl, Vinger.DRUKDUIM) : null;
        return v != null ? v.position() : Z11RaidPlekken.punt(Z11RaidPlekken.DRUKDUIM);
    }

    void deurKlaar(ServerLevel sl) {
        deurTot = -1;
        Vec3 a = position(), b = drukduim();
        for (ServerPlayer p : strijders()) {
            int g = Gaven.inHand(p);
            if (g >= 0 && inStrook(p.position(), a, b, 1.8) && Gaven.neemEen(p, g)) {
                schilden++;
                zegGroep("vadsrijk.zone11raid.pecorino.zeg.schild");
                for (ServerPlayer q : strijders()) {
                    meld(q, "vadsrijk.zone11raid.pecorino.schild", ChatFormatting.GREEN, p.getDisplayName());
                }
                Vfx.deeltjes(sl, Deeltje.HART, p.position().add(0, 1.6, 0), 6, 0xFF8AC0, 0.5, 0.04);
                return;
            }
        }
        deurDichter++;
        fouten++;
        Vinger d = Z11Raid.vinger(sl, Vinger.DRUKDUIM);
        if (d != null) {
            d.doe("druk", 40);
        }
        Z11Raid.zeg(sl, "drukduim", "vadsrijk.zone11raid.drukduim.dichter");
        kaartAlle("vadsrijk.zone11raid.pecorino.dichter", ROOD);
        sl.playSound(null, b.x, b.y, b.z, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 2f, 0.5f);
    }

    /** "De Keizer heeft lange armen": hooks out of every wall; safe at a flower (those of hq15, or one you put down). */
    void armen(ServerLevel sl) {
        armen++;
        anim("armen");
        int w = tg(Z11Schaal.ARMEN_VOOR);
        armenTot = sl.getGameTime() + w;
        Telegraaf.cirkel(sl, zMidden(), 40, w, ROOD);
        for (Vec3 v : Z11Raid.bloemen(sl)) {
            Telegraaf.veilig(sl, v, 2.2, w);
        }
        zegGroep("vadsrijk.zone11raid.pecorino.zeg.armen");
        kaartAlle("vadsrijk.zone11raid.pecorino.armen", ROOD);
        piep(sl);
    }

    void armenKlaar(ServerLevel sl) {
        armenTot = -1;
        List<Vec3> veilig = Z11Raid.bloemen(sl);
        for (ServerPlayer p : strijders()) {
            boolean ok = false;
            for (Vec3 v : veilig) {
                double dx = p.getX() - v.x, dz = p.getZ() - v.z;
                ok |= dx * dx + dz * dz <= 2.3 * 2.3;
            }
            if (!ok) {
                mech(p, 0.45, "lange_armen");
            }
        }
        Vfx.schud(sl, zMidden(), 50, 0.6f, 12);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 3f, 0.4f);
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || grijpTot >= 0 || deurTot >= 0 || armenTot >= 0) {
            rustT = 10;
            return;
        }
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        langeArm(sl, d);
        rustT = fase() >= 2 ? 60 : 80;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        if (grijpTot < 0 && deurTot < 0) {
            anim("lange_arm");
            zRaak(d, 1.0, "haakklap");
        }
    }

    @Override
    protected boolean bezig() {
        return grijpTot >= 0 || deurTot >= 0;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        long nu = sl.getGameTime();
        if (openT > 0) {
            openT--;
        }
        if (grijpTot >= 0 && nu >= grijpTot) {
            grijpKlaar(sl);
        }
        if (deurTot >= 0 && nu >= deurTot) {
            deurKlaar(sl);
        }
        if (armenTot >= 0 && nu >= armenTot) {
            armenKlaar(sl);
        }
        if (l.isEmpty() || plat) {
            return;
        }
        gevechtT++;
        if (deur() >= 1) {
            plat = true;
            kaartAlle("vadsrijk.zone11raid.pecorino.dicht", ROOD);
            Z11Raid.zeg(sl, "drukduim", "vadsrijk.zone11raid.drukduim.wipe");
            if (testN == 0) {
                Z11Raid.plat(sl, 4);
            }
            return;
        }
        if (--grijpT <= 0 && grijpTot < 0 && deurTot < 0) {
            grijpT = Z11Schaal.grijpTicks(n());
            ServerPlayer d = l.get(getRandom().nextInt(l.size()));
            grijp(sl, d);
            if (fase() >= 2 && !solo()) {   // both hooks: a long arm at the same time
                langeArm(sl, l.get(getRandom().nextInt(l.size())));
            }
        }
        if (--deurT <= 0 && grijpTot < 0 && deurTot < 0) {
            deurT = 20 * (solo() ? 26 : 20);
            naarDeur(sl);
        }
        if (fase() >= 3 && --armenT <= 0 && armenTot < 0) {
            armenT = Z11Schaal.ARMEN_TICKS;
            armen(sl);
        }
    }

    @Override
    protected void opFase(int f) {
        if (f == 2) {
            zegGroep("vadsrijk.zone11raid.pecorino.zeg.fase2");
            kaartAlle("vadsrijk.zone11raid.pecorino.fase2", GEEL);
        } else if (f >= 3) {
            armenT = 40;
            zegGroep("vadsrijk.zone11raid.pecorino.zeg.fase3");
            kaartAlle("vadsrijk.zone11raid.pecorino.fase3", ROOD);
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[] {"vadsrijk.zone11raid.hud.deur", (float) deur(), false});
        if (openT > 0) {
            l.add(new Object[] {"vadsrijk.zone11raid.hud.open", openT / (float) Z11Schaal.OPEN_TICKS, true});
        }
        return l;
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            grijpTot = deurTot = armenTot = -1;
            zegGroep("vadsrijk.zone11raid.pecorino.zeg.einde");
            if (level() instanceof ServerLevel sl) {
                Vinger d = Z11Raid.vinger(sl, Vinger.DRUKDUIM);
                if (d != null) {
                    d.doe("druk", 60);
                }
                Vfx.deeltjes(sl, Deeltje.HART, position().add(0, getBbHeight() * 0.6, 0), 16, 0xFF8AC0, 1.0, 0.05);
            }
        }
        super.verslagen(laatste);
    }
}
