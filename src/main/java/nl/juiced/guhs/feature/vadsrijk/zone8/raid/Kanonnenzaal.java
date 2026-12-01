package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Z8-RAID stop 3, De Kanonnenzaal ("kaas kan ook ontploffen"): {@link Z8Schaal#kanonnen} cheese guns point into the hall. Stand next to a
 * gun and it turns round (progress in your overlay; more hands = faster; it slips back when nobody pushes). Guns that still aim at you fire
 * stinkkazen (circles), now and then the ripest one (a big circle: everybody runs, the crew too). All turned: they fire at their own decor,
 * and you see that it is all cardboard.
 */
final class Kanonnenzaal extends RaidDeel {
    static final double BIJ = 3.2;
    private final Map<Integer, Integer> gedraaid = new HashMap<>();
    private int kaasCd, rijpCd, knechtCd, salvo = -1;
    /** Gametests. */
    int schoten;

    Kanonnenzaal() {
        super(3);
    }

    int nodig() {
        return Z8Schaal.kanonnen(n());
    }

    int klaar() {
        int k = 0;
        for (int v : gedraaid.values()) {
            k += v >= Z8Schaal.draaiTicks(n()) ? 1 : 0;
        }
        return k;
    }

    boolean om(int i) {
        return gedraaid.getOrDefault(i, 0) >= Z8Schaal.draaiTicks(n());
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        gedraaid.clear();
        kaasCd = 100;
        rijpCd = 20 * 18;
        knechtCd = 20 * 12;
        salvo = -1;
        if (Z8RaidPlekken.testAnker == null) {
            Z8RaidBouw.karton(sl, true);
        }
        for (int i = 0; i < Z8RaidPlekken.KANONNEN.length; i++) {
            Vec3 v = Z8RaidPlekken.kanon(i);
            zet(sl, Z8RaidRegistry.KANON.get(), i, 100, v, naar(v) + (i < nodig() ? 0 : 180));
        }
    }

    /** The yaw towards the middle of the hall. */
    private float naar(Vec3 v) {
        Vec3 m = Vec3.atBottomCenterOf(Z8RaidPlekken.midden(3));
        return (float) Math.toDegrees(Math.atan2(-(m.x - v.x), m.z - v.z));
    }

    @Override
    protected void start(ServerLevel sl) {
        zeg(sl, "knecht", "vadsrijk.z8raid.kanon.start.0");
        later(30, () -> zeg(sl, "knecht", "vadsrijk.z8raid.kanon.start.1"));
        later(60, () -> zeg(sl, "knecht", "vadsrijk.z8raid.kanon.start.2"));
    }

    @Override
    public void gebruikt(Z3Doel d, ServerPlayer p) {
        Z8RaidBaas.meld(p, "vadsrijk.z8raid.kanon.blijf", ChatFormatting.GOLD);
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        if (salvo >= 0) {
            salvoTick(sl);
            return;
        }
        int duur = Z8Schaal.draaiTicks(n());
        for (RaidDoel d : alle(sl, Z8RaidRegistry.KANON.get())) {
            int i = d.nummer;
            if (i >= nodig() || om(i)) {
                continue;
            }
            int handen = 0;
            for (ServerPlayer p : l) {
                if (p.distanceToSqr(d) <= BIJ * BIJ) {
                    handen++;
                    if (t % 5 == 0) {
                        Z8RaidBaas.meld(p, "vadsrijk.z8raid.kanon.draait", ChatFormatting.GOLD, Math.min(100, 100 * gedraaid.getOrDefault(i, 0) / duur));
                    }
                }
            }
            int v = gedraaid.getOrDefault(i, 0);
            v = handen > 0 ? Math.min(duur, v + Math.min(3, handen)) : Math.max(0, v - (t % 2));
            gedraaid.put(i, v);
            d.kijk(naar(d.position()) + 180f * v / duur);
            if (handen > 0 && t % 8 == 0) {
                sl.playSound(null, d.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.5f, 0.7f);
            }
            if (v >= duur) {
                d.zetStand(1);
                Vfx.golf(sl, d.position(), 3, 0x5AC070, 12);
                zeg(sl, "knecht", "vadsrijk.z8raid.kanon.om." + klaar() % 3);
            }
        }
        if (klaar() >= nodig()) {
            salvo = 0;
            zeg(sl, "knecht", "vadsrijk.z8raid.kanon.salvo");
            return;
        }
        if (--kaasCd <= 0 && !l.isEmpty()) {
            kaasCd = 70;
            int m = Math.max(1, Math.min(nodig() - klaar(), Z8Schaal.mech(n())));
            for (int i = 0; i < m; i++) {
                ServerPlayer p = l.get(sl.getRandom().nextInt(l.size()));
                schoten++;
                inslag(sl, new Vec3(p.getX(), Z8RaidPlekken.voet(3), p.getZ()), 2.8, 36, 0.14, "stinkkaas", ParticleTypes.ITEM_SLIME);
            }
            for (RaidDoel d : alle(sl, Z8RaidRegistry.KANON.get())) {
                if (d.nummer < nodig() && !om(d.nummer)) {
                    d.speel("schiet");
                }
            }
        }
        if (--rijpCd <= 0 && !l.isEmpty()) {
            rijpCd = 20 * 24;
            zeg(sl, "knecht", "vadsrijk.z8raid.kanon.rijpste");
            ServerPlayer p = l.get(sl.getRandom().nextInt(l.size()));
            inslag(sl, new Vec3(p.getX(), Z8RaidPlekken.voet(3), p.getZ()), 6.5, 60, 0.28, "rijpste", ParticleTypes.EXPLOSION);
        }
        if (--knechtCd <= 0) {
            knechtCd = 20 * 24;
            knechten(sl, Z8Schaal.adds(n()));
        }
    }

    private void salvoTick(ServerLevel sl) {
        salvo++;
        if (salvo == 20 || salvo == 32 || salvo == 44) {
            for (RaidDoel d : alle(sl, Z8RaidRegistry.KANON.get())) {
                d.speel("schiet");
                sl.sendParticles(ParticleTypes.EXPLOSION, d.getX(), d.getY() + 1.4, d.getZ(), 2, 0.4, 0.2, 0.4, 0);
            }
            sl.playSound(null, Z8RaidPlekken.midden(3), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2f, 1.1f);
        }
        if (salvo == 52) {
            if (Z8RaidPlekken.testAnker == null) {
                Z8RaidBouw.karton(sl, false);
            }
            Vfx.schud(sl, Vec3.atBottomCenterOf(Z8RaidPlekken.midden(3)), 40, 0.6f, 14);
            zeg(sl, "knecht", "vadsrijk.z8raid.kanon.karton");
        }
        if (salvo >= 90) {
            Z8Raid.halteKlaar(sl, 3);
        }
    }

    @Override
    List<Object[]> hud() {
        double som = 0;
        for (int i = 0; i < nodig(); i++) {
            som += Math.min(1.0, gedraaid.getOrDefault(i, 0) / (double) Z8Schaal.draaiTicks(n()));
        }
        return List.of(new Object[][] {{"vadsrijk.z8raid.hud.kanonnen", (float) (som / nodig()), salvo >= 0}});
    }
}
