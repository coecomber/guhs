package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Effecten;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;

/**
 * De Stempelkolos (field boss, lv 97, the stamp hall of the Stempelpaleis; SPELEN11 2.3, quest {@code zone11_r3_3_stempelkolos}): the giant
 * stamp with which the court stamped AFGEWEZEN for nine hundred years, on an iron arm from the ceiling. It started stamping by itself. A
 * machine; no Mika in it (Hoofdarchivaris Stilton watches from the gallery).
 * <ul>
 *   <li><b>Fase 1, Afwijzen:</b> it stamps the floor (a rectangle, 1.5 s shadow). Where AFGEWEZEN stands you cannot use skills for 4 s; where
 *       GOEDGEKEURD stands (rare, one in five) you do 4 s more damage. Stand on the right letters;</li>
 *   <li><b>Fase 2, Inkt</b> (below 60 %): ink puddles on the floor (slow). Three INK PADS of the clerks stand about: push one under the stamp
 *       (right-click: it rolls 4 blocks away from you) and it stamps itself stuck (6 s, double damage);</li>
 *   <li><b>Fase 3, Formulier Nul</b> (below 25 %): faster and faster on random spots. Lay a KOEKJE from your Geefmandje on one of the three
 *       desks: the stamp hesitates. It does not know how to reject a biscuit. 8 s still.</li>
 * </ul>
 * The end: it stamps a heart. On the floor. On the wall. On Stilton. It hangs still on its arm and wobbles.
 */
public class Stempelkolos extends Z11Baas {
    public static final double HOOG = 2.0, VAST_FACTOR = 2.0;
    public static final int AFDRUK_TICKS = 80, VAST_TICKS = 120, AARZEL_TICKS = 160, INKT_TICKS = 160;
    private int stempelCd = 70, stempelT = -1, vastT, aarzelT;
    private Vec3 doel = Vec3.ZERO, van = Vec3.ZERO;
    private double vloerY;

    private record Afdruk(Vec3 a, Vec3 b, boolean goed, long tot) {
    }

    private record Plas(Vec3 v, long tot) {
    }

    private final List<Afdruk> afdrukken = new ArrayList<>();
    private final List<Plas> plassen = new ArrayList<>();
    /** Gametests. */
    public int gestempeld, goedgekeurd, vastgezet, gearzeld;

    public Stempelkolos(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public String baasId() {
        return "stempelkolos";
    }

    @Override
    protected String melding() {
        return "kolos_vol";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"stempel", "inkt"};
    }

    @Override
    protected double hp(int level) {
        return 14600 + 450 * level;
    }

    @Override
    protected double klap(int level) {
        return 30 + 3.1 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.GEEN;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected double bereik() {
        return 3.5;
    }

    @Override
    protected boolean bezig() {
        return stempelT >= 0 || vastT > 0 || aarzelT > 0;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Nullable
    @Override
    protected String houdingLoop() {
        return vastT > 0 ? "vast" : aarzelT > 0 ? "aarzel" : null;
    }

    public boolean vast() {
        return vastT > 0;
    }

    public boolean aarzelt() {
        return aarzelT > 0;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return vastT > 0 ? VAST_FACTOR : 1;
    }

    private void spullen(ServerLevel sl) {
        if (tickCount < 5) {
            return;
        }
        if (fase() >= 2 && doelen(Z11BazenRegistry.INKTKUSSEN.get()).isEmpty()) {
            for (int i = 0; i < 3; i++) {
                zetDoel(sl, Z11BazenRegistry.INKTKUSSEN.get(), i, 0, Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(zMidden(), 30 + i * 120, zStraal() * 0.55)));
            }
        }
        if (fase() >= 3 && doelen(Z11BazenRegistry.LESSENAAR.get()).isEmpty()) {
            for (int i = 0; i < 3; i++) {
                zetDoel(sl, Z11BazenRegistry.LESSENAAR.get(), i, 0, Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(zMidden(), 90 + i * 120, zStraal() - 2)));
            }
        }
    }

    // ---- the stamp ----------------------------------------------------------------------------------------------------------------

    /** It moves over a spot and stamps it (dev/tests too). */
    public void stempel(ServerLevel sl, Vec3 waar) {
        ontwaak();
        doel = Z11BazenPlekken.opVloer(sl, waar);
        van = position();
        stempelT = 0;
        int w = tg(fase() >= 3 ? 22 : 30);
        Vec3 r = new Vec3(1, 0, 0).yRot((float) Math.toRadians(getRandom().nextInt(4) * 45));
        Telegraaf.lijn(sl, doel.subtract(r.scale(2.6)), doel.add(r.scale(2.6)), 4.2, w, ROOD);
    }

    private void stempelTick(ServerLevel sl) {
        int w = tg(fase() >= 3 ? 22 : 30);
        stempelT++;
        if (stempelT <= w) {   // (it moves over the spot, high)
            Vec3 v = van.lerp(new Vec3(doel.x, doel.y + HOOG + 1.5, doel.z), Math.min(1, stempelT / (double) Math.max(1, w - 4)));
            setPos(v.x, v.y, v.z);
            return;
        }
        if (stempelT == w + 1) {   // (BONK)
            gestempeld++;
            setPos(doel.x, doel.y, doel.z);
            speel("stempel");
            sl.playSound(null, doel.x, doel.y, doel.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.4f, 0.4f);
            sl.sendParticles(ParticleTypes.CLOUD, doel.x, doel.y + 0.2, doel.z, 30, 2, 0.1, 2, 0.05);
            for (ServerPlayer p : inCirkel(doel, 2.8)) {
                mech(p, 0.16, "kolos_stempel");
            }
            boolean goed = getRandom().nextInt(5) == 0;
            goedgekeurd += goed ? 1 : 0;
            afdrukken.add(new Afdruk(doel.add(-2.6, 0, -2.1), doel.add(2.6, 0, 2.1), goed, sl.getGameTime() + AFDRUK_TICKS));
            Getallen.tekst(sl, doel.x, doel.y + 0.4, doel.z, Component.translatable(key(goed ? "kolos.goedgekeurd" : "kolos.afgewezen"))
                    .withStyle(goed ? ChatFormatting.GREEN : ChatFormatting.RED), 2.2f);
            if (fase() >= 2) {
                plassen.add(new Plas(doel, sl.getGameTime() + INKT_TICKS));
            }
            for (Z3Doel k : doelen(Z11BazenRegistry.INKTKUSSEN.get())) {   // (an ink pad under the stamp: it stamps itself stuck)
                if (k.position().distanceToSqr(doel.x, k.getY(), doel.z) < 2.4 * 2.4) {
                    vastgezet++;
                    vastT = tg(VAST_TICKS);
                    zegAlle(key("kolos.vast"), ChatFormatting.LIGHT_PURPLE);
                    doelWeg(k);
                    break;
                }
            }
            return;
        }
        if (vastT > 0) {
            return;
        }
        double f = Math.min(1, (stempelT - w - 1) / 16.0);   // (back up)
        setPos(doel.x, doel.y + f * HOOG, doel.z);
        if (f >= 1) {
            stempelT = -1;
        }
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z11BazenRegistry.INKTKUSSEN.get()) {
            rolKussen(sl, d, p.position());
        } else if (d.getType() == Z11BazenRegistry.LESSENAAR.get() && d.stand() == 0) {
            if (!Z11Geefmandje.neem(p, "koekje")) {
                p.sendOverlayMessage(Component.translatable(key("kolos.geen_koekje")).withStyle(ChatFormatting.GRAY));
                return;
            }
            koekje(sl, d);
        }
    }

    /** An ink pad rolls 4 blocks away from whoever pushed it (tests too). */
    public void rolKussen(ServerLevel sl, Z3Doel d, Vec3 van) {
        Vec3 r = d.position().subtract(van).multiply(1, 0, 1);
        r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 start = d.position(), eind = Z11BazenPlekken.opVloer(sl, start.add(r.scale(4)));
        if (eind.distanceTo(zMidden()) > zStraal() - 1) {
            return;
        }
        sl.playSound(null, d.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1.2f, 0.8f);
        taak(t -> {
            if (d.isRemoved()) {
                return true;
            }
            d.zetPlek(start.lerp(eind, Math.min(1, t / 10.0)));
            return t >= 10;
        });
    }

    /** A biscuit on a desk (tests too): the stamp hesitates 8 s. */
    public void koekje(ServerLevel sl, Z3Doel d) {
        d.zetStand(1);
        gearzeld++;
        aarzelT = tg(AARZEL_TICKS);
        stempelT = -1;
        zegAlle(key("kolos.aarzel"), ChatFormatting.LIGHT_PURPLE);
        sl.sendParticles(ParticleTypes.HEART, d.getX(), d.getY() + 1.2, d.getZ(), 3, 0.3, 0.2, 0.3, 0);
    }

    private void afdrukTick(ServerLevel sl) {
        long nu = sl.getGameTime();
        afdrukken.removeIf(a -> a.tot() < nu);
        plassen.removeIf(p -> p.tot() < nu);
        if (tickCount % 10 != 0) {
            return;
        }
        for (Afdruk a : afdrukken) {
            sl.sendParticles(new DustParticleOptions(a.goed() ? 0x40E060 : 0xC02030, 1.4f), (a.a().x + a.b().x) / 2, a.a().y + 0.1, (a.a().z + a.b().z) / 2,
                    10, 2.2, 0, 1.8, 0);
            for (ServerPlayer p : strijders()) {
                if (p.getX() >= a.a().x && p.getX() <= a.b().x && p.getZ() >= a.a().z && p.getZ() <= a.b().z && Math.abs(p.getY() - a.a().y) < 2) {
                    if (a.goed()) {
                        Z11Effecten.goed(p, 20);
                    } else {
                        Z11Effecten.stil(p, 20);
                    }
                }
            }
        }
        for (Plas pl : plassen) {
            sl.sendParticles(new DustParticleOptions(INKT, 1.6f), pl.v().x, pl.v().y + 0.05, pl.v().z, 6, 1.4, 0, 1.4, 0);
            for (ServerPlayer p : inCirkel(pl.v(), 2.4)) {
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2, false, false));
            }
        }
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            kaart(key("kolos.fase2"), PAARS);
            praat("kolos.inkt");
            speel("inkt");
        } else if (fase == 3) {
            kaart(key("kolos.fase3"), PAARS);
            praat("kolos.formulier_nul");
        }
        spullen(sl);
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || bezig()) {
            return;
        }
        rustT = 10;
        if (stempelCd <= 0) {
            Vec3 waar = fase() >= 3 && getRandom().nextBoolean()
                    ? Z11BazenPlekken.rond(zMidden(), getRandom().nextDouble() * 360, getRandom().nextDouble() * (zStraal() - 3))
                    : l.get(getRandom().nextInt(l.size())).position();
            stempel(sl, waar);
            stempelCd = fase() >= 3 ? 30 : fase() == 2 ? 70 : 90;
            laatsteAanval = "stempel";
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        zRaak(d, 0.85, "kolos_tik");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        stempelCd--;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            Vec3 g = Z11BazenPlekken.opVloer(sl, Vec3.atBottomCenterOf(arena().centrum()));
            vloerY = g.y;
            setPos(g.x, g.y + HOOG, g.z);
            zetThuis(g);
        }
        setDeltaMovement(Vec3.ZERO);
        if (geplofd()) {
            if (tickCount % 20 == 0) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.5, getZ(), 2, 1.2, 0.2, 1.2, 0);
            }
            return;
        }
        spullen(sl);
        if (stempelT >= 0) {
            stempelTick(sl);
        }
        if (vastT > 0 && --vastT == 0) {
            stempelT = 1000;   // (it pulls itself loose and goes back up)
        }
        if (aarzelT > 0) {
            aarzelT--;
            if (aarzelT % 10 == 0) {
                sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight(), getZ(), 1, 0.3, 0.1, 0.3, 0.5);
            }
            if (aarzelT == 0) {
                ruim(Z11BazenRegistry.LESSENAAR.get());
            }
        }
        afdrukTick(sl);
    }

    @Override
    protected void zLeeg() {
        praat("kolos.weg");
        super.zLeeg();
    }

    // ---- the heart --------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 360;
    }

    @Override
    protected void opPlof() {
        stempelT = -1;
        vastT = 0;
        aarzelT = 0;
        afdrukken.clear();
        plassen.clear();
        super.opPlof();
        if (level() instanceof ServerLevel sl) {
            Getallen.tekst(sl, getX(), getY() + 0.4, getZ(), Component.translatable(key("kolos.hartje")).withStyle(ChatFormatting.LIGHT_PURPLE), 2.4f);
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.3, getZ(), 20, 3, 0.2, 3, 0);
            praat("kolos.stilton");
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("kolos.klaar"), ChatFormatting.LIGHT_PURPLE);
    }
}
