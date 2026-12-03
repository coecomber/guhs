package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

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
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 10 raid, stop 1: De Gracht ("over een brug die een pers is"; SPELEN10 5.1). The bridge over the lava ditch is the underside of the first
 * Duim: every 8 s (solo 12 s) it comes down, BOEM, its shadow grows 2 s before; you cross between two blows. On the other side three pressure
 * valves, guarded by waves of Persknechten: hold one (right mouse button) for 3 s to close it, but a blow shakes the platform and a half-turned
 * valve springs back. Put a cushion under the press: PFOEF, it hangs 12 s on the cushion, and in that time the rest can close the valves.
 * All three closed: the first Duim stays up, Knarsbeen through a hooter: "KNARS. Pardon. Ze zijn binnen. KNARS."
 */
final class Gracht extends RaidStuk {
    static final int OMHOOG = 9, VAL = 6, OP = 30, SCHADUW = 40;
    @Nullable
    private UUID pers;
    private final UUID[] ventielen = new UUID[3];
    private final int[] voortgang = new int[3];
    private final boolean[] dicht = new boolean[3];
    /** Ticks to the next blow; while hanging: ticks left on the cushion. */
    int tot, hangt;
    @Nullable
    private UUID hangKussen;
    private int golfT;
    /** Gametests. */
    int slagen, gehangen, teruggesprongen;

    Gracht() {
        super(1);
    }

    static Vec3 persMidden() {
        return Z10RaidPlekken.punt(new int[] {0, 0, 0}).add((Z10RaidPlekken.PERS1_X1 + Z10RaidPlekken.PERS1_X2 + 1) / 2.0 - 0.5, 0, 0);
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        Vec3 m = persMidden();
        Pers p = houd(Pers.zet(sl, m.add(0, OMHOOG, 0), Z10RaidPlekken.PERS1_X2 - Z10RaidPlekken.PERS1_X1 + 1, 5.6f, 5f, Pers.DUIM));
        pers = p == null ? null : p.getUUID();
        for (int i = 0; i < 3; i++) {
            RaidDing d = houd(RaidDing.zet(sl, RaidDing.VENTIEL, i, Z10RaidPlekken.ventiel(i), 0));
            ventielen[i] = d == null ? null : d.getUUID();
            voortgang[i] = 0;
            dicht[i] = false;
        }
        for (int[] mand : Z10RaidPlekken.MANDEN[1]) {
            houd(RaidDing.zet(sl, RaidDing.MAND, 0, Z10RaidPlekken.punt(mand), 0));
        }
        tot = Z10Schaal.persTicks(n());
        hangt = 0;
        hangKussen = null;
        golfT = 20 * 6;
    }

    @Override
    protected void start(ServerLevel sl) {
        zeg(sl, "fluister", "vadsrijk.zone10raid.gracht.start");
    }

    @Nullable
    Pers pers(ServerLevel sl) {
        return pers != null && sl.getEntity(pers) instanceof Pers p ? p : null;
    }

    int dicht() {
        int n = 0;
        for (boolean b : dicht) {
            n += b ? 1 : 0;
        }
        return n;
    }

    boolean dicht(int i) {
        return dicht[i];
    }

    int voortgang(int i) {
        return voortgang[i];
    }

    boolean hangt() {
        return hangt > 0;
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        long nu = sl.getGameTime();
        Pers p = pers(sl);
        double vloer = Z10RaidPlekken.anker().getY();
        // the valves: held = turning, let go = it slowly springs back
        for (int i = 0; i < 3; i++) {
            if (dicht[i] || !(ventielen[i] != null && sl.getEntity(ventielen[i]) instanceof RaidDing d)) {
                continue;
            }
            if (d.houders(sl, nu) == 0 && voortgang[i] > 0) {
                voortgang[i] = Math.max(0, voortgang[i] - 1);
            }
            d.zetStand(voortgang[i] / (float) Z10Schaal.VENTIEL_TICKS);
        }
        // the press
        if (hangt > 0) {
            if (--hangt == 0) {
                if (hangKussen != null && sl.getEntity(hangKussen) instanceof Kussen k) {
                    Kussens.plet(sl, k);
                }
                hangKussen = null;
                if (p != null) {
                    p.naar(vloer + OMHOOG, 0.3);
                }
                tot = Z10Schaal.persTicks(n());
            }
        } else if (dicht() < 3) {
            tot--;
            if (tot == SCHADUW) {
                Vec3 m = persMidden();
                Telegraaf.lijn(sl, m.add(-(Z10RaidPlekken.PERS1_X2 - Z10RaidPlekken.PERS1_X1 + 1) / 2.0, 0, 0),
                        m.add((Z10RaidPlekken.PERS1_X2 - Z10RaidPlekken.PERS1_X1 + 1) / 2.0, 0, 0), 5.4, SCHADUW, 0xFF2A2A);
            }
            if (tot == VAL && p != null) {
                Kussen k = kussenOnder(sl);
                p.naar(vloer + (k != null ? 0.5 : 0), (OMHOOG + 0.5) / VAL);
            }
            if (tot <= 0) {
                slag(sl, l);
            }
        }
        // waves of Persknechten from the two side doors
        if (--golfT <= 0) {
            golfT = Z10Schaal.golfTicks(n());
            knechten(sl, Z10Schaal.adds(n()), List.of(Z10RaidPlekken.punt(new int[] {-94, 0, -16}), Z10RaidPlekken.punt(new int[] {-94, 0, 16})));
        }
    }

    @Nullable
    Kussen kussenOnder(ServerLevel sl) {
        for (Kussen k : Kussens.alle(sl)) {
            if (Z10RaidPlekken.onderPers1(k.getX(), k.getY(), k.getZ())) {
                return k;
            }
        }
        return null;
    }

    /** BOEM (or PFOEF on a cushion). */
    void slag(ServerLevel sl, List<ServerPlayer> l) {
        slagen++;
        Pers p = pers(sl);
        Vec3 m = persMidden();
        Kussen k = kussenOnder(sl);
        if (k != null) {
            hang(sl, k);
            return;
        }
        sl.playSound(null, m.x, m.y, m.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2f, 0.5f);
        sl.sendParticles(ParticleTypes.EXPLOSION, m.x, m.y + 0.5, m.z, 3, 4, 0.3, 1, 0);
        Vfx.schud(sl, m, 40, 0.6f, 10);
        for (ServerPlayer q : l) {
            if (Z10RaidPlekken.onderPers1(q.getX(), q.getY(), q.getZ())) {
                raak(q, 0.32, "duim_brug");
                duw(q, m.add(6, 0, 0), 1.1);
                Z10RaidBaas.meld(q, "vadsrijk.zone10raid.gracht.boem", ChatFormatting.RED);
            }
        }
        // the platform shakes: a half-turned valve springs back
        for (int i = 0; i < 3; i++) {
            if (!dicht[i] && voortgang[i] > 0) {
                voortgang[i] = 0;
                teruggesprongen++;
                for (ServerPlayer q : l) {
                    if (q.position().distanceToSqr(Z10RaidPlekken.ventiel(i)) < 25) {
                        Z10RaidBaas.meld(q, "vadsrijk.zone10raid.gracht.terug", ChatFormatting.GOLD);
                    }
                }
            }
        }
        if (p != null) {
            later(4, () -> p.naar(Z10RaidPlekken.anker().getY() + OMHOOG, (double) OMHOOG / OP));
        }
        tot = Z10Schaal.persTicks(n());
    }

    void hang(ServerLevel sl, Kussen k) {
        gehangen++;
        hangKussen = k.getUUID();
        hangt = Z10Schaal.PERS_HANGT;
        Pers p = pers(sl);
        if (p != null) {
            p.naar(Z10RaidPlekken.anker().getY() + 0.5, 0.8);
        }
        Vec3 v = k.position();
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.WOOL_FALL, SoundSource.BLOCKS, 2.5f, 0.5f);
        Vfx.deeltjes(sl, Deeltje.PLUIS, v.add(0, 0.6, 0), 30, 0xFFE8F4, 1.6, 0.05);
        Z10Raid.titelAlle(sl, "vadsrijk.zone10raid.gracht.pfoef", "vadsrijk.zone10raid.gracht.pfoef.onder");
    }

    /** Somebody put a cushion down: under the press while it comes down = it lands on it. */
    void gelegd(ServerLevel sl, Kussen k) {
        if (actief && hangt == 0 && Z10RaidPlekken.onderPers1(k.getX(), k.getY(), k.getZ()) && tot <= VAL) {
            hang(sl, k);
        }
    }

    /** Holding a valve (every click while held: 4 ticks of turning). */
    void draai(ServerLevel sl, int i, ServerPlayer p) {
        if (!actief || i < 0 || i > 2) {
            return;
        }
        if (!begonnen) {
            begonnen = true;
            start(sl);
        }
        if (dicht[i]) {
            Z10RaidBaas.meld(p, "vadsrijk.zone10raid.gracht.al", ChatFormatting.GRAY);
            return;
        }
        voortgang[i] = Math.min(Z10Schaal.VENTIEL_TICKS, voortgang[i] + 4);
        Vec3 v = Z10RaidPlekken.ventiel(i);
        if (voortgang[i] % 12 == 0) {
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 0.6f + voortgang[i] / 100f);
        }
        Z10RaidBaas.meld(p, "vadsrijk.zone10raid.gracht.draait", ChatFormatting.GOLD, voortgang[i] * 100 / Z10Schaal.VENTIEL_TICKS);
        if (voortgang[i] >= Z10Schaal.VENTIEL_TICKS) {
            dicht[i] = true;
            if (sl.getEntity(ventielen[i]) instanceof RaidDing d) {
                d.zetStand(1f);
            }
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.6f, 0.6f);
            sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 1.4, v.z, 20, 0.3, 0.6, 0.3, 0.05);
            for (ServerPlayer q : Z10Raid.leden(sl)) {
                Z10RaidBaas.meld(q, "vadsrijk.zone10raid.gracht.dicht", ChatFormatting.GREEN, dicht(), 3);
            }
            if (dicht() >= 3) {
                klaar(sl);
            }
        }
    }

    private void klaar(ServerLevel sl) {
        Pers p = pers(sl);
        if (p != null) {
            p.naar(Z10RaidPlekken.anker().getY() + OMHOOG + 3, 0.2);
        }
        hangt = 0;
        zeg(sl, "knarsbeen", "vadsrijk.zone10raid.gracht.klaar");
        Z10Raid.halteKlaar(sl, 1);
    }

    @Override
    List<Object[]> hud() {
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[] {"vadsrijk.zone10raid.hud.ventielen", dicht() / 3f, dicht() >= 3});
        if (hangt > 0) {
            l.add(new Object[] {"vadsrijk.zone10raid.hud.hangt", hangt / (float) Z10Schaal.PERS_HANGT, false});
        } else {
            l.add(new Object[] {"vadsrijk.zone10raid.hud.pers", 1f - Math.max(0, tot) / (float) Z10Schaal.persTicks(n()), false});
        }
        return l;
    }
}
