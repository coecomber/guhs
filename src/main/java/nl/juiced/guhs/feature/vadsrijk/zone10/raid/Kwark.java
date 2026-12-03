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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 10 raid, stop 3, De Postkamer: Klerk Kwark (SPELEN10 5.3). He hides behind the sorting cabinets and can't be hit ("Ik ben klerk!").
 * The third Duim comes down slowly over the room (90 s, solo 120 s); waves of Persknecht-Stempelaars. Hold the three emergency brakes (right
 * mouse button, 3 s each, spread through the room) to stop the Duim: every brake is a third of his nerve. The last one: a white flag. "Ik geef
 * me over! Schriftelijk! Wilt u een doorslag?" The letter flies out of his hands into the tube, down. The Duim reaching the floor = a wipe.
 */
public class Kwark extends Z10RaidBaas {
    static final int PLAAT_OP = 14, PLAAT_ONDER = 2;
    @Nullable
    private UUID plaat;
    private final UUID[] remmen = new UUID[3];
    private final int[] voortgang = new int[3];
    private final boolean[] getrokken = new boolean[3];
    private final List<UUID> spul = new ArrayList<>();
    private boolean opgezet, remSchade;
    /** Ticks of De Postkamer's fight (the Duim's clock). */
    int klok;
    private int golfT = 20 * 8, zegT = 20 * 6;
    /** Gametests: the Duim reached the floor. */
    public boolean plat;

    public Kwark(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "kwark";
    }

    @Override
    public int halte() {
        return 3;
    }

    @Override
    protected double basisHp() {
        return 24000;
    }

    @Override
    protected double basisKlap() {
        return 160;
    }

    @Override
    protected double[] fases() {
        return new double[] {};
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"schrijf", "vlag", "schrik"};
    }

    @Override
    protected boolean immuun() {
        return !remSchade;
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.zone10raid.kwark.immuun";
    }

    int klokTicks() {
        return Z10Schaal.postkamerSeconden(n()) * 20;
    }

    int getrokken() {
        int n = 0;
        for (boolean b : getrokken) {
            n += b ? 1 : 0;
        }
        return n;
    }

    private void zetOp(ServerLevel sl) {
        opgezet = true;
        Vec3 m = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(3));
        Pers p = Pers.zet(sl, m.add(0, PLAAT_OP, 0), Z10RaidPlekken.POST_X2 - Z10RaidPlekken.POST_X1 + 1, 33, 3, Pers.PLAAT);
        if (p != null) {
            plaat = p.getUUID();
            spul.add(plaat);
        }
        for (int i = 0; i < 3; i++) {
            RaidDing d = RaidDing.zet(sl, RaidDing.REM, i, Z10RaidPlekken.rem(i), 0);
            if (d != null) {
                remmen[i] = d.getUUID();
                spul.add(d.getUUID());
            }
        }
        for (int[] mand : Z10RaidPlekken.MANDEN[3]) {
            RaidDing d = RaidDing.zet(sl, RaidDing.MAND, 0, Z10RaidPlekken.punt(mand), 0);
            if (d != null) {
                spul.add(d.getUUID());
            }
        }
        if (testN == 0) {
            Vec3 k = Z10RaidPlekken.punt(Z10RaidPlekken.KWARK);
            snapTo(k.x, k.y, k.z, 90, 0);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : spul) {
                var e = sl.getEntity(u);
                if (e != null) {
                    e.discard();
                }
            }
        }
        spul.clear();
        super.remove(reason);
    }

    /** Holding a brake (every click while held: 4 ticks of pulling). */
    void trek(ServerLevel sl, int i, ServerPlayer p) {
        if (i < 0 || i > 2 || geplofd()) {
            return;
        }
        if (getrokken[i]) {
            meld(p, "vadsrijk.zone10raid.kwark.al", ChatFormatting.GRAY);
            return;
        }
        voortgang[i] = Math.min(Z10Schaal.REM_TICKS, voortgang[i] + 4);
        meld(p, "vadsrijk.zone10raid.kwark.trekt", ChatFormatting.GOLD, voortgang[i] * 100 / Z10Schaal.REM_TICKS);
        if (voortgang[i] >= Z10Schaal.REM_TICKS) {
            getrokken[i] = true;
            if (remmen[i] != null && sl.getEntity(remmen[i]) instanceof RaidDing d) {
                d.zetStand(1f);
            }
            Vec3 v = Z10RaidPlekken.rem(i);
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 2f, 0.5f);
            sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 2, v.z, 14, 0.3, 0.4, 0.3, 0.04);
            int g = getrokken();
            for (ServerPlayer q : strijders()) {
                meld(q, "vadsrijk.zone10raid.kwark.rem", ChatFormatting.GREEN, g, 3);
            }
            anim("schrik");
            zegGroep("vadsrijk.zone10raid.kwark.zeg.rem." + Math.min(2, g - 1));
            remSchade = true;
            try {
                krijgSchade(g >= 3 ? vads() + 1 : Math.max(1, vads() - maxVads() * (3 - g) / 3.0), zDoetMee(p) ? p : null);
            } finally {
                remSchade = false;
            }
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        rustT = 40;
        if (!l.isEmpty() && getRandom().nextInt(3) == 0) {
            anim("schrijf");
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (!opgezet) {
            zetOp(sl);
        }
        long nu = sl.getGameTime();
        for (int i = 0; i < 3; i++) {
            if (!getrokken[i] && remmen[i] != null && sl.getEntity(remmen[i]) instanceof RaidDing d) {
                if (d.houders(sl, nu) == 0 && voortgang[i] > 0) {
                    voortgang[i] = Math.max(0, voortgang[i] - 1);
                }
                d.zetStand(voortgang[i] / (float) Z10Schaal.REM_TICKS * 0.9f);
            }
        }
        if (l.isEmpty() || plat) {
            return;
        }
        klok++;
        Pers p = plaat != null && sl.getEntity(plaat) instanceof Pers q ? q : null;
        double y0 = Z10RaidPlekken.anker().getY() + Z10RaidPlekken.POST_Y;
        double f = Math.min(1, klok / (double) klokTicks());
        if (p != null) {
            p.naar(y0 + PLAAT_OP - (PLAAT_OP - PLAAT_ONDER) * f, 0.2);
        }
        if (klok == klokTicks() * 2 / 3) {
            kaartAlle("vadsrijk.zone10raid.kwark.haast", GEEL);
        }
        if (klok >= klokTicks()) {
            plat = true;
            for (ServerPlayer q : l) {
                mech(q, 0.6, "derde_duim");
            }
            Vfx.schud(sl, position(), 40, 0.8f, 20);
            if (testN == 0) {
                Z10Raid.plat(sl, 3);
            }
            return;
        }
        if (--golfT <= 0) {
            golfT = Z10Schaal.golfTicks(n());
            roepKnechten(sl, adds(Z10Schaal.adds(n())), List.of(Z10RaidPlekken.punt(new int[] {64, 30, -15}), Z10RaidPlekken.punt(new int[] {64, 30, 15}),
                    Z10RaidPlekken.punt(new int[] {96, 30, -15})));
        }
        if (--zegT <= 0) {
            zegT = 20 * 14;
            zegGroep("vadsrijk.zone10raid.kwark.zeg." + getRandom().nextInt(5));
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        return List.of(new Object[] {"vadsrijk.zone10raid.hud.remmen", getrokken() / 3f, getrokken() >= 3},
                new Object[] {"vadsrijk.zone10raid.hud.duim3", (float) Math.min(1, klok / (double) klokTicks()), false});
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            anim("vlag");
            zegGroep("vadsrijk.zone10raid.kwark.zeg.over");
            if (level() instanceof ServerLevel sl) {
                Vfx.deeltjes(sl, Deeltje.STER, position().add(0, 1.4, 0), 14, 0xFFFFFF, 0.6, 0.05);
                if (plaat != null && sl.getEntity(plaat) instanceof Pers p) {
                    p.naar(Z10RaidPlekken.anker().getY() + Z10RaidPlekken.POST_Y + PLAAT_OP + 2, 0.4);
                }
                for (ServerPlayer q : strijders()) {
                    q.sendSystemMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.zone10raid.kwark.brief").withStyle(ChatFormatting.GRAY,
                            ChatFormatting.ITALIC));
                }
            }
        }
        super.verslagen(laatste);
    }
}
