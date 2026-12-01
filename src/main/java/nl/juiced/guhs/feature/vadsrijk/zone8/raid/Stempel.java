package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Z8-RAID stop 4, the sub-boss of part 2: De Grote Stempel, the stamping machine of De Medaillefabriek. It stands in the middle.
 * <ul>
 *   <li><b>KLANG!</b>: m + 2 of the eight stamping plates light up one after the other; whoever stands on one is hit and gets a
 *       medal: <b>Nog Eentje</b> ({@link #geefMedaille}): for 9 s you walk by yourself to the next plate (you can walk against it). A
 *       friend pulls the medal off with a cuddle (stand next to you for a second); alone: duck for two seconds;</li>
 *   <li><b>Voor iedereen</b> (interrupt): else everybody gets a medal;</li>
 *   <li>a ribbon roll (a strip across the hall); phase 2 (50 %): two rows of plates at once and Das-knechten.</li>
 * </ul>
 */
public class Stempel extends Z8RaidBaas {
    static final int MEDAILLE_TICKS = 180;
    private final Map<UUID, int[]> medailles = new HashMap<>();   // player -> {ticks left, plate, cuddle ticks, duck ticks}
    private int klangCd = 60, allenCd = 20 * 22, knechtCd = 20 * 16;
    private final List<Integer> rij = new ArrayList<>();
    /** Gametests. */
    public int klangen, gegeven, afgetrokken;

    public Stempel(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "stempel";
    }

    @Override
    public int halte() {
        return 4;
    }

    @Override
    protected boolean isMika() {
        return false;
    }

    @Override
    protected double basisHp() {
        return 30000;
    }

    @Override
    protected double basisKlap() {
        return 250;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.5};
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"klang", "schud", "hartje"};
    }

    /** The plate k round this boss's middle. */
    public Vec3 plaat(int k) {
        double t = Math.floorMod(k, Z8RaidPlekken.STEMPELS) * Math.PI * 2 / Z8RaidPlekken.STEMPELS;
        return zMidden().add(Math.cos(t) * Z8RaidPlekken.STEMPEL_R, 0, Math.sin(t) * Z8RaidPlekken.STEMPEL_R);
    }

    public boolean heeftMedaille(ServerPlayer p) {
        return medailles.containsKey(p.getUUID());
    }

    @Override
    protected void opFase(int fase) {
        kaartAlle("vadsrijk.z8raid.stempel.fase2", GEEL);
        zegGroep("vadsrijk.z8raid.stempel.zeg.fase2");
        klangCd = 30;
    }

    // ---- KLANG! ---------------------------------------------------------------------------------------------------------------

    /** Lights the plates of {@code l} one after the other; every one stamps after its warning. */
    public void klang(ServerLevel sl, List<Integer> l) {
        klangen++;
        rij.clear();
        rij.addAll(l);
        zegGroep("vadsrijk.z8raid.stempel.klang." + getRandom().nextInt(6));
        int w = tg(fase() >= 2 ? 34 : 42), tussen = fase() >= 2 ? 10 : 14;
        for (int i = 0; i < l.size(); i++) {
            int k = l.get(i);
            later(i * tussen, () -> {
                Telegraaf.cirkel(sl, plaat(k), Z8RaidPlekken.STEMPEL_MAAT + 0.9, w, ROOD);
                anim("klang");
            });
            later(i * tussen + w, () -> stamp(sl, k));
        }
        rustT = w + l.size() * tussen;
    }

    void stamp(ServerLevel sl, int k) {
        Vec3 v = plaat(k);
        rij.remove(Integer.valueOf(k));
        sl.sendParticles(ParticleTypes.CRIT, v.x, v.y + 0.5, v.z, 24, 0.9, 0.3, 0.9, 0.1);
        Vfx.golf(sl, v, 3.4, GOUD, 8);
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8f, 1.3f);
        for (ServerPlayer p : inCirkel(v, Z8RaidPlekken.STEMPEL_MAAT + 0.9)) {
            boolean had = heeftMedaille(p);
            mech(p, had ? 0.30 : 0.18, "stempel");
            geefMedaille(sl, p);
        }
    }

    /** Nog Eentje: this player wants one more. */
    public void geefMedaille(ServerLevel sl, ServerPlayer p) {
        gegeven++;
        medailles.put(p.getUUID(), new int[] {MEDAILLE_TICKS, volgendePlaat(p), 0, 0});
        meld(p, n() == 1 ? "vadsrijk.z8raid.stempel.nogeentje.solo" : "vadsrijk.z8raid.stempel.nogeentje", ChatFormatting.GOLD);
        Vfx.deeltjes(sl, Deeltje.STER, p.position().add(0, 1.6, 0), 8, GOUD, 0.4, 0.04);
    }

    private int volgendePlaat(ServerPlayer p) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        for (int k = 0; k < Z8RaidPlekken.STEMPELS; k++) {
            double d = plaat(k).distanceToSqr(p.position());
            if (d > 9 && d < bd) {
                bd = d;
                best = k;
            }
        }
        return best;
    }

    private void medailleTick(ServerLevel sl) {
        if (medailles.isEmpty()) {
            return;
        }
        List<ServerPlayer> l = strijders();
        for (UUID u : List.copyOf(medailles.keySet())) {
            int[] m = medailles.get(u);
            ServerPlayer p = null;
            for (ServerPlayer q : l) {
                if (q.getUUID().equals(u)) {
                    p = q;
                }
            }
            if (p == null || --m[0] <= 0) {
                medailles.remove(u);
                continue;
            }
            // the feet walk by themselves (a gentle pull: you can walk against it)
            Vec3 d = plaat(m[1]).subtract(p.position()).multiply(1, 0, 1);
            if (d.length() < 1.2) {
                m[1] = volgendePlaat(p);
            } else if (tickCount % 4 == 0 && p.onGround()) {
                Vec3 s = d.normalize().scale(0.17);
                p.setDeltaMovement(p.getDeltaMovement().add(s.x, 0, s.z));
                p.hurtMarked = true;
            }
            if (tickCount % 10 == 0) {
                sl.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1.3, p.getZ(), 4, 0.3, 0.2, 0.3, 0);
            }
            boolean vriend = false;
            for (ServerPlayer q : l) {
                vriend |= q != p && q.distanceToSqr(p) < 1.9 * 1.9 && !heeftMedaille(q);
            }
            m[2] = vriend ? m[2] + 1 : 0;
            m[3] = p.isShiftKeyDown() ? m[3] + 1 : 0;
            if (m[2] >= 20 || m[3] >= 40) {
                trekAf(sl, p, m[2] >= 20);
            }
        }
    }

    void trekAf(ServerLevel sl, ServerPlayer p, boolean knuffel) {
        medailles.remove(p.getUUID());
        afgetrokken++;
        Vfx.deeltjes(sl, knuffel ? Deeltje.HART : Deeltje.PLUIS, p.position().add(0, 1.4, 0), 8, 0xFF8AC0, 0.5, 0.05);
        meld(p, knuffel ? "vadsrijk.z8raid.stempel.knuffel" : "vadsrijk.z8raid.stempel.bukken", ChatFormatting.LIGHT_PURPLE);
    }

    // ---- the rotation ---------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || giet()) {
            rustT = 10;
            return;
        }
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        Vec3 r = d.position().subtract(zMidden()).multiply(1, 0, 1);
        r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 a = zMidden().subtract(r.scale(15)), b = zMidden().add(r.scale(15));
        anim("schud");
        rol(a, b, 3.2, 34, 26, 0.18, "lintrol", ParticleTypes.CHERRY_LEAVES, null);
        laatsteAanval = "lintrol";
        rustT = 80;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("klang");
        zRaak(d, 1.0, "stempelklap");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        medailleTick(sl);
        if (gietTick() || inIntro() || l.isEmpty()) {
            return;
        }
        if (--klangCd <= 0) {
            int aantal = Math.min(Z8RaidPlekken.STEMPELS - 2, m() + 2 + (fase() >= 2 ? 1 : 0));
            List<Integer> k = new ArrayList<>();
            int start = getRandom().nextInt(Z8RaidPlekken.STEMPELS), stap = getRandom().nextBoolean() ? 1 : 3;
            for (int i = 0; i < aantal; i++) {
                k.add((start + i * stap) % Z8RaidPlekken.STEMPELS);
            }
            klang(sl, k);
            klangCd = fase() >= 2 ? 20 * 7 : 20 * 10;
        }
        if (--allenCd <= 0) {
            allenCd = 20 * 30;
            zegGroep("vadsrijk.z8raid.stempel.zeg.allen");
            anim("schud");
            giet("iedereen", tg(70), 0.035, () -> {
                for (ServerPlayer p : strijders()) {
                    mech(p, 0.14, "voor_iedereen");
                    geefMedaille(sl, p);
                }
            }, null);
        }
        if (fase() >= 2 && --knechtCd <= 0) {
            knechtCd = 20 * 26;
            roepKnechten(sl, adds(Z8Schaal.adds(n())));
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        return medailles.isEmpty() ? List.of() : List.of(new Object[][] {{"vadsrijk.z8raid.hud.nogeentje", (float) Math.min(1.0, medailles.size() / (double) n()), false}});
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd()) {
            medailles.clear();
            anim("hartje");
            zegGroep("vadsrijk.z8raid.stempel.zeg.einde");
            if (level() instanceof ServerLevel sl) {
                Vfx.deeltjes(sl, Deeltje.HART, position().add(0, 2, 0), 20, 0xFF6AB0, 1.5, 0.06);
            }
        }
    }
}
