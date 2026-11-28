package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * Floor 1, De Posterzaal: De Posterwand, an advertising column of Wijsneus' posters that came alive (copper cap, a stern printed
 * face, arms of rolled-up posters). Nothing is said, nothing is heard: <b>the posters on the wall tell the next rule</b> and the
 * lamps show where.
 * <ul>
 *   <li><b>Regels</b> (one per move; posters change, then the rule is checked after 2.5 s):
 *     <ul><li>VERBODEN TE SPRINGEN: who is in the air when it is checked, 30 %;</li>
 *         <li>VERBODEN TE RENNEN: 3 s of checks, who sprints takes 15 % each time + slowed;</li>
 *         <li>IEDEREEN IN DE RIJ: a pink strip across the hall (the lamps at both ends light): who is NOT in it, 40 %;</li>
 *         <li>AFSTAND HOUDEN: a circle under everyone; who stands within 3 blocks of another, 25 % (alone 10 %);</li>
 *         <li>STILTE IN DE ZAAL: an interrupt (a nameless bar, the lamps blink): 4 % of his Vads in 3 s, else 30 % + sticky.</li></ul></li>
 *   <li><b>De posters komen tot leven</b> (every 35 s, 25 s below 50 %): {@link Z7Schaal#adds} Plakposters peel off the wall and
 *       shuffle to the column; one that reaches it pastes itself back on (+3 % Vads). Stop them on the way.</li>
 *   <li><b>Aangeplakt</b> (below 50 %): a poster is pasted over a player (rooted, the "U BENT AANGEPLAKT" posters): tear it off
 *       (hit the Plakpak, the player can hit it too: solo works) within 10 s, else 40 %.</li>
 * </ul>
 */
public class Posterwand extends Z7RaidBaas {
    public static final String[] REGELS = {"springen", "rennen", "rij", "afstand", "stilte"};
    private final List<UUID> posters = new ArrayList<>();
    @Nullable
    private UUID plakpak, aangeplakt;
    private int plakT = -1, golfCd = 20 * 20, plakCd = 20 * 12;
    private int regelT = -1, regelNr = -1, rennenT;
    private Vec3 rijA = Vec3.ZERO, rijB = Vec3.ZERO;
    /** Gametests. */
    public int geplakt, gestraft, vastgeplakt, losgescheurd;

    public Posterwand(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "posterwand";
    }

    @Override
    public int verdieping() {
        return 1;
    }

    @Override
    protected double basisHp() {
        return 34000;
    }

    @Override
    protected double basisKlap() {
        return 205;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.5};
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"klap", "plak", "schud", "roep"};
    }

    @Override
    protected void opFase(int fase) {
        if (fase == 2) {
            kaartAlle("vadsrijk.z7raid.posterwand.fase2", ROOD);
            golfCd = Math.min(golfCd, 40);
            plakCd = 60;
        }
    }

    public int postersOver() {
        return posters.size();
    }

    public boolean regelBezig() {
        return regelT >= 0;
    }

    // ---- the rules ------------------------------------------------------------------------------------------------------------

    /** Puts rule nr on the posters and starts its check (also for the dev command / gametests). */
    public void startRegel(ServerLevel sl, int nr) {
        regelNr = nr;
        regelT = 0;
        String id = REGELS[nr];
        if (nr == 4) {
            anim("roep");
            giet(tg(60), 0.04, () -> {
                for (ServerPlayer p : strijders()) {
                    mech(p, 0.3, "stilte");
                    Statussen.geef(p, Status.PLAKKERIG, 80, 1, this);
                }
                Vfx.golf(sl, zMidden(), 22, GRAUW, 18);
                gestraft++;
            }, null);
            regelT = -1;
            laatsteAanval = id;
            rustT = tg(60) + 30;
            return;
        }
        regel(id, nr == 2 ? Z7RaidBouw.PAPIER_ROZE : Z7RaidBouw.PAPIER_ROOD);
        anim("schud");
        if (nr == 2) {
            double hoek = getRandom().nextInt(8) * Math.PI / 4;
            Vec3 r = new Vec3(Math.cos(hoek), 0, Math.sin(hoek));
            rijA = zMidden().subtract(r.scale(20));
            rijB = zMidden().add(r.scale(20));
            Telegraaf.lijn(sl, rijA, rijB, 4.0, tg(60), ROZE);
            if (testN == 0) {
                Z7RaidBouw.sector(sl, 1, hoek, 0.25);
                for (int i = 0; i < Z7RaidPlekken.LAMPEN; i++) {   // both ends of the strip
                    double d = Math.abs(Math.atan2(Math.sin(Z7RaidPlekken.lampHoek(i) - hoek - Math.PI), Math.cos(Z7RaidPlekken.lampHoek(i) - hoek - Math.PI)));
                    if (d <= 0.25) {
                        Z7RaidBouw.lamp(sl, 1, i, true);
                    }
                }
            }
        } else if (nr == 3) {
            licht(true);
            for (ServerPlayer p : strijders()) {
                Telegraaf.cirkel(sl, voetVan(p), 3.0, tg(50), ROOD);
            }
        } else {
            licht(true);
        }
        laatsteAanval = id;
        rustT = tg(60) + (nr == 1 ? 60 : 20) + 20;
    }

    private void regelTick(ServerLevel sl) {
        if (regelT < 0) {
            return;
        }
        regelT++;
        int w = tg(nr() == 3 ? 50 : 50);
        switch (regelNr) {
            case 0 -> {
                if (regelT >= w) {
                    for (ServerPlayer p : strijders()) {
                        if (!p.onGround()) {
                            mech(p, 0.3, "verboden_springen");
                            Vfx.flits(sl, p.position().add(0, 1, 0), 1.2, GRAUW);
                            gestraft++;
                        }
                    }
                    klaarRegel();
                }
            }
            case 1 -> {
                if (regelT >= w && (regelT - w) % 20 == 0) {
                    for (ServerPlayer p : strijders()) {
                        if (p.isSprinting() || p.getDeltaMovement().horizontalDistanceSqr() > 0.06) {
                            mech(p, 0.15, "verboden_rennen");
                            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, false, false));
                            gestraft++;
                        }
                    }
                }
                if (regelT >= w + 60) {
                    klaarRegel();
                }
            }
            case 2 -> {
                if (regelT >= w) {
                    Vfx.straal(sl, rijA.add(0, 0.3, 0), rijB.add(0, 0.3, 0), 2.0, STOOM, 10);
                    for (ServerPlayer p : strijders()) {
                        if (!inStrook(p.position(), rijA, rijB, 4.0)) {
                            mech(p, 0.4, "niet_in_de_rij");
                            gestraft++;
                        }
                    }
                    klaarRegel();
                }
            }
            case 3 -> {
                if (regelT >= w) {
                    List<ServerPlayer> l = strijders();
                    for (ServerPlayer p : l) {
                        boolean dicht = false;
                        for (ServerPlayer q : l) {
                            dicht |= q != p && q.distanceToSqr(p) < 9;
                        }
                        mech(p, dicht ? 0.25 : 0.1, "afstand");
                        if (dicht) {
                            gestraft++;
                        }
                        Vfx.golf(sl, voetVan(p), 3.2, dicht ? ROOD : GRAUW, 8);
                    }
                    klaarRegel();
                }
            }
            default -> klaarRegel();
        }
    }

    private int nr() {
        return regelNr;
    }

    private void klaarRegel() {
        regelT = -1;
        licht(false);
        regel("rust", 0);
    }

    // ---- the posters come alive -----------------------------------------------------------------------------------------------

    public void golf(ServerLevel sl) {
        int n = adds(Z7Schaal.adds(n()));
        for (int i = 0; i < n; i++) {
            int bord = getRandom().nextInt(Z7RaidPlekken.POSTERS);
            Vec3 v = testN > 0 ? zMidden().add(Math.cos(i) * 12, 0, Math.sin(i) * 12)
                    : Vec3.atBottomCenterOf(Z7RaidPlekken.midden(1)).add(Math.cos(Z7RaidPlekken.posterHoek(bord)) * 18.5, 0,
                            Math.sin(Z7RaidPlekken.posterHoek(bord)) * 18.5);
            if (Z7RaidRegistry.PLAKPOSTER.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Plakposter p) {
                p.meester = getUUID();
                p.testN = testN;
                p.testFilter = testFilter;
                p.stelIn(mobLevel(), element(), false, java.util.Set.of());
                p.schaal(0);
                p.snapTo(v.x, v.y, v.z, 0, 0);
                p.zetThuis(zMidden());
                sl.addFreshEntity(p);
                posters.add(p.getUUID());
                Vfx.deeltjes(sl, Deeltje.CONFETTI, v.add(0, 1.2, 0), 12, 0xF0E8DC, 0.6, 0.1);
                if (testN == 0) {
                    Z7RaidBouw.lamp(sl, 1, bord * 2, true);
                }
            }
        }
        anim("roep");
        zeg("vadsrijk.z7raid.posterwand.golf", ChatFormatting.GOLD, n);
        golfCd = fase() >= 2 ? 20 * 25 : 20 * 35;
    }

    /** A Plakposter reached the column: it pastes itself back on. */
    void plakTerug(ServerLevel sl, Plakposter p) {
        posters.remove(p.getUUID());
        geplakt++;
        heal((float) (maxVads() * 0.03));
        Vfx.straal(sl, p.position().add(0, 1, 0), position().add(0, 2, 0), 0.5, 0xF0E8DC, 8);
        zeg("vadsrijk.z7raid.posterwand.terug", ChatFormatting.RED);
        p.discard();
    }

    void posterWeg(UUID u) {
        posters.remove(u);
    }

    // ---- pasted over -------------------------------------------------------------------------------------------------------

    public void plak(ServerLevel sl, ServerPlayer p) {
        if (Z7RaidRegistry.PLAKPAK.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Z3Doel d) {
            d.koppel(this, 0, maxVadsZonderZone() * 0.02, p.position());
            sl.addFreshEntity(d);
            plakpak = d.getUUID();
            aangeplakt = p.getUUID();
            plakT = 20 * 10;
            vastgeplakt++;
            regel("aangeplakt", Z7RaidBouw.PAPIER_ROOD);
            sector(p.position(), 0.4);
            meld(p, "vadsrijk.z7raid.posterwand.jij_geplakt", ChatFormatting.RED);
            anim("plak");
        }
    }

    public boolean plakt() {
        return plakT >= 0;
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getUUID().equals(plakpak) && level() instanceof ServerLevel sl) {
            losgescheurd++;
            d.discard();
            sl.sendParticles(ParticleTypes.WHITE_ASH, d.getX(), d.getY() + 1, d.getZ(), 40, 0.5, 0.8, 0.5, 0.1);
            plakEinde(sl);
            zeg("vadsrijk.z7raid.posterwand.los", ChatFormatting.GREEN);
        }
    }

    private void plakEinde(ServerLevel sl) {
        plakT = -1;
        plakpak = null;
        aangeplakt = null;
        licht(false);
        regel("rust", 0);
    }

    private void plakTick(ServerLevel sl) {
        if (plakT < 0) {
            return;
        }
        ServerPlayer p = aangeplakt == null ? null : (sl.getEntity(aangeplakt) instanceof ServerPlayer sp ? sp : null);
        Z3Doel d = plakpak == null ? null : (sl.getEntity(plakpak) instanceof Z3Doel z ? z : null);
        if (p == null || d == null || !p.isAlive()) {
            if (d != null) {
                d.discard();
            }
            plakEinde(sl);
            return;
        }
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 6, false, false));
        d.zetPlek(p.position());
        if (--plakT == 0) {
            mech(p, 0.4, "aangeplakt");
            d.discard();
            plakEinde(sl);
        }
    }

    // ---- the rotation ----------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || regelBezig() || giet()) {
            rustT = 10;
            return;
        }
        int nr = getRandom().nextInt(REGELS.length);
        if (nr == regelNr && getRandom().nextBoolean()) {
            nr = (nr + 1) % REGELS.length;
        }
        startRegel(sl, nr);
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        regelTick(sl);
        plakTick(sl);
        posters.removeIf(u -> !(sl.getEntity(u) instanceof Plakposter p) || p.isRemoved());
        if (gietTick() || inIntro() || l.isEmpty()) {
            return;
        }
        if (--golfCd <= 0) {
            golf(sl);
        }
        if (fase() >= 2 && plakT < 0 && --plakCd <= 0) {
            plakCd = 20 * 22;
            plak(sl, l.get(getRandom().nextInt(l.size())));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : posters) {
                if (sl.getEntity(u) instanceof Plakposter p) {
                    p.discard();
                }
            }
            if (plakpak != null && sl.getEntity(plakpak) instanceof Z3Doel d) {
                d.discard();
            }
        }
        super.remove(reason);
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            zegGroep("vadsrijk.z7raid.posterwand.zeg.einde");
        }
        super.verslagen(laatste);
    }
}
