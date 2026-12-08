package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * De Grote Pomp (field boss, lv 95, land II; SPELEN11 2.2, quest {@code zone11_r2_2_grote_pomp}): the biggest nodding pump of the Keizerrijk
 * comes alive, an iron head that nods up and down with a pipe for a trunk. In the cabin Pompmeester Gruyere (the Mika with holes in everything).
 * A machine: it is stopped, not filled, and Gruyere flees.
 * <ul>
 *   <li><b>Fase 1, Knikken:</b> the head slams the ground in a rhythm (ja... ja... ja; a shadow 1 s where it lands). Between the slams the
 *       FOUR TAPS round its foot can be closed (right-click and stay by it, 2 s): every closed tap makes it slower and softer;</li>
 *   <li><b>Fase 2, Zuigen</b> (below 60 %): the trunk sucks (a pull to the middle) and Grauwe Druppels crawl out of the ground towards it
 *       (one that reaches the trunk heals the pump a little). Cheer them up before they get there;</li>
 *   <li><b>Fase 3, Overdruk</b> (below 25 %): steam leaks everywhere (cones). Put a FLOWER from your Geefmandje in each glowing leak
 *       (right-click it): it smells of spring, the pressure drops, Gruyere has to come out and look: the pump stands still for a while.</li>
 * </ul>
 * The end: the head stops at the top. It nods once more. No. Gruyere jumps out. Then the pump stands still, with a bird's nest on its head.
 */
public class GrotePomp extends Z11Baas {
    public static final int KRANEN = 4, LEKKEN = 3, DICHT_TICKS = 40, STIL_TICKS = 160;
    public static final double DRUPPEL_HEAL = 0.02, STIL_FACTOR = 2.0;
    private int knikCd = 60, zuigCd = 80, druppelCd = 60, stoomCd = 60, zuigT, stilT, kranenDicht;
    private final Map<UUID, int[]> draait = new HashMap<>();
    /** Gametests. */
    public int knikken, gezogen, druppels, geheeld, gestopt, stoom;

    public GrotePomp(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(false);
    }

    @Override
    public String baasId() {
        return "grote_pomp";
    }

    @Override
    protected String melding() {
        return "pomp_vol";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"klap", "zuig", "stoom"};
    }

    @Override
    protected double hp(int level) {
        return 14000 + 440 * level;
    }

    @Override
    protected double klap(int level) {
        return 29 + 3.0 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.WATER;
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
        return 5;
    }

    @Override
    protected boolean bezig() {
        return stilT > 0;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Nullable
    @Override
    protected String houdingLoop() {
        return stilT > 0 ? "stil" : zuigT > 0 ? "zuig" : null;
    }

    public int kranenDicht() {
        return kranenDicht;
    }

    public boolean stilgezet() {
        return stilT > 0;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return (1 + 0.08 * kranenDicht) * (stilT > 0 ? STIL_FACTOR : 1);
    }

    /** The slam rhythm: slower with every closed tap. */
    public int ritme() {
        return 50 + 14 * kranenDicht;
    }

    private Vec3 slurf() {
        return position().add(voor().scale(3.5));
    }

    private void kranen(ServerLevel sl) {
        if (!doelen(Z11BazenRegistry.KRAAN.get()).isEmpty() || tickCount < 5) {
            return;
        }
        for (int i = 0; i < KRANEN; i++) {
            zetDoel(sl, Z11BazenRegistry.KRAAN.get(), i, 0, Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(position(), 45 + i * 90, 3.8)));
        }
    }

    // ---- phase 1: nodding --------------------------------------------------------------------------------------------------------

    /** The head slams down on a fighter's spot (dev/tests too). */
    public void knik(ServerLevel sl, @Nullable ServerPlayer d) {
        ontwaak();
        knikken++;
        Vec3 v = d != null ? voetVan(d) : slurf();
        kijkNaar(v);
        speel("klap");
        zegAlle(key("pomp.ja"), ChatFormatting.GRAY);
        inslag(v, 3.0, 20, 0.15 - 0.02 * kranenDicht, "pomp_knik", null, ParticleTypes.CLOUD);
        later(tg(20), () -> sl.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f));
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z11BazenRegistry.KRAAN.get() && d.stand() == 0) {
            draait.put(d.getUUID(), new int[] {tickCount, p.getId()});
            p.sendOverlayMessage(Component.translatable(key("pomp.kraan")).withStyle(ChatFormatting.GOLD));
            sl.playSound(null, d.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1f, 1.2f);
        } else if (d.getType() == Z11BazenRegistry.LEK.get() && d.stand() == 0) {
            if (!Z11Geefmandje.neem(p, "bloem")) {
                p.sendOverlayMessage(Component.translatable(key("pomp.geen_bloem")).withStyle(ChatFormatting.GRAY));
                return;
            }
            dichtLek(sl, d);
        }
    }

    private void kraanTick(ServerLevel sl) {
        for (Z3Doel d : doelen(Z11BazenRegistry.KRAAN.get())) {
            int[] t = draait.get(d.getUUID());
            if (t == null) {
                continue;
            }
            if (!(sl.getEntity(t[1]) instanceof ServerPlayer p) || p.distanceTo(d) > 3.4 || d.stand() != 0) {
                draait.remove(d.getUUID());
                continue;
            }
            int n = tickCount - t[0];
            if (n % 10 == 0) {
                p.sendOverlayMessage(Component.translatable(key("pomp.kraan.bezig"), Math.min(100, n * 100 / DICHT_TICKS)).withStyle(ChatFormatting.GOLD));
            }
            if (n >= DICHT_TICKS) {
                draait.remove(d.getUUID());
                dichtKraan(sl, d);
            }
        }
    }

    /** A tap closed (tests too). */
    public void dichtKraan(ServerLevel sl, Z3Doel d) {
        if (d.stand() != 0) {
            return;
        }
        d.zetStand(1);
        kranenDicht++;
        sl.playSound(null, d.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 1.2f, 0.8f);
        sl.sendParticles(ParticleTypes.HEART, d.getX(), d.getY() + 1, d.getZ(), 2, 0.2, 0.2, 0.2, 0);
        zegAlle(key("pomp.kraan.dicht"), ChatFormatting.GREEN, kranenDicht, KRANEN);
    }

    public List<Z3Doel> kranenLijst() {
        return doelen(Z11BazenRegistry.KRAAN.get());
    }

    // ---- phase 2: sucking ---------------------------------------------------------------------------------------------------------

    /** The trunk sucks: a pull towards the pump (dev/tests too). */
    public void zuig(ServerLevel sl) {
        ontwaak();
        gezogen++;
        zuigT = tg(40);
        speel("zuig");
        sl.playSound(null, blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.HOSTILE, 2f, 0.5f);
        Telegraaf.donut(sl, position(), 3, zStraal(), 20, PAARS);
    }

    /** A grey drop crawls out of the ground at the edge (dev/tests too). */
    @Nullable
    public Z3Doel druppel(ServerLevel sl) {
        druppels++;
        Vec3 v = Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(zMidden(), getRandom().nextDouble() * 360, zStraal() - 2));
        Z3Doel d = zetDoel(sl, Z11BazenRegistry.DRUPPEL.get(), druppels, maxVads() * 0.012, v);
        if (d != null) {
            Vec3 van = v;
            int duur = 240;
            taak(t -> {
                if (d.isRemoved() || !d.raakbaar()) {
                    return true;
                }
                Vec3 nu = van.lerp(slurf(), Math.min(1, (double) t / duur));
                d.zetPlek(new Vec3(nu.x, Z11BazenPlekken.opVloer(sl, nu).y, nu.z));
                if (t >= duur) {
                    geheeld++;
                    heal(maxVads() * DRUPPEL_HEAL);
                    sl.sendParticles(new DustParticleOptions(GRIJS, 1.6f), d.getX(), d.getY() + 0.5, d.getZ(), 12, 0.3, 0.3, 0.3, 0);
                    zegAlle(key("pomp.druppel_binnen"), ChatFormatting.GRAY);
                    doelWeg(d);
                    return true;
                }
                return false;
            });
        }
        return d;
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getType() == Z11BazenRegistry.DRUPPEL.get() && level() instanceof ServerLevel sl) {
            Z11Wezen.vullen(sl, d.position(), 0.6, 0.4);
            doelWeg(d);
        }
    }

    // ---- phase 3: overpressure -----------------------------------------------------------------------------------------------------

    private void lekken(ServerLevel sl) {
        if (doelen(Z11BazenRegistry.LEK.get()).stream().anyMatch(d -> d.stand() == 0)) {
            return;
        }
        ruim(Z11BazenRegistry.LEK.get());
        for (int i = 0; i < LEKKEN; i++) {
            zetDoel(sl, Z11BazenRegistry.LEK.get(), i, 0, Z11BazenPlekken.opVloer(sl, Z11BazenPlekken.rond(position(), 20 + i * 120 + getRandom().nextInt(40), 4.4)));
        }
    }

    public List<Z3Doel> lekLijst() {
        return doelen(Z11BazenRegistry.LEK.get());
    }

    /** A flower in a leak (tests too): all three closed = the pressure drops and Gruyere comes out to look. */
    public void dichtLek(ServerLevel sl, Z3Doel d) {
        if (d.stand() != 0) {
            return;
        }
        d.zetStand(1);
        sl.sendParticles(new DustParticleOptions(0xFFB0D8, 1.2f), d.getX(), d.getY() + 0.8, d.getZ(), 12, 0.3, 0.3, 0.3, 0);
        sl.playSound(null, d.blockPosition(), SoundEvents.FLOWERING_AZALEA_PLACE, SoundSource.NEUTRAL, 1.4f, 1.2f);
        if (lekLijst().stream().allMatch(x -> x.stand() != 0)) {
            gestopt++;
            stilT = tg(STIL_TICKS);
            zegAlle(key("pomp.druk_weg"), ChatFormatting.LIGHT_PURPLE);
            praat("pomp.gruyere_kijkt");
            getNavigation().stop();
        }
    }

    /** Steam cones from the leaks (dev/tests too). */
    public void stoom(ServerLevel sl) {
        stoom++;
        speel("stoom");
        for (Z3Doel d : lekLijst()) {
            if (d.stand() != 0) {
                continue;
            }
            Vec3 r = d.position().subtract(position()).multiply(1, 0, 1).normalize();
            double richting = Math.toDegrees(Math.atan2(-r.x, r.z));
            int w = tg(24);
            Telegraaf.kegel(sl, d.position(), richting, 6, 50, w, ROOD);
            later(w, () -> {
                sl.sendParticles(ParticleTypes.CLOUD, d.getX(), d.getY() + 0.6, d.getZ(), 20, 1.2, 0.4, 1.2, 0.05);
                for (ServerPlayer p : strijders()) {
                    Vec3 w2 = p.position().subtract(d.position()).multiply(1, 0, 1);
                    if (w2.length() < 6 && (w2.lengthSqr() < 0.5 || w2.normalize().dot(r) > 0.6)) {
                        mech(p, 0.12, "pomp_stoom");
                    }
                }
            });
        }
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            kaart(key("pomp.fase2"), PAARS);
            praat("pomp.zuigen");
        } else if (fase == 3) {
            kaart(key("pomp.fase3"), PAARS);
            praat("pomp.overdruk");
            lekken(sl);
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || bezig()) {
            return;
        }
        rustT = 10;
        if (fase() >= 2 && zuigCd <= 0) {
            zuig(sl);
            zuigCd = 180;
            laatsteAanval = "zuig";
            rustT = 40;
        } else if (fase() >= 3 && stoomCd <= 0) {
            lekken(sl);
            stoom(sl);
            stoomCd = 110;
            laatsteAanval = "stoom";
            rustT = 30;
        } else if (knikCd <= 0) {
            knik(sl, l.get(getRandom().nextInt(l.size())));
            knikCd = ritme();
            laatsteAanval = "knik";
            rustT = 20;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("klap");
        zRaak(d, 0.9, "pomp_kop");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        knikCd--;
        zuigCd--;
        stoomCd--;
        if (fase() >= 2 && --druppelCd <= 0) {
            druppel(sl);
            druppelCd = 110 + getRandom().nextInt(40);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            Vec3 g = Z11BazenPlekken.opVloer(sl, Vec3.atBottomCenterOf(arena().centrum()));
            setPos(g.x, g.y, g.z);
            zetThuis(g);
        }
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (geplofd()) {
            if (tickCount % 50 == 0) {
                sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 1, 0.4, 0.2, 0.4, 0.2);   // (a bird on the nest)
            }
            return;
        }
        kranen(sl);
        if (!draait.isEmpty()) {
            kraanTick(sl);
        }
        if (stilT > 0) {
            getNavigation().stop();
            if (--stilT == 0) {
                ruim(Z11BazenRegistry.LEK.get());
            }
        }
        if (zuigT > 0) {
            zuigT--;
            Vec3 c = position();
            for (ServerPlayer p : strijders()) {
                Vec3 r = c.subtract(p.position()).multiply(1, 0, 1);
                if (r.lengthSqr() > 4) {
                    r = r.normalize().scale(0.09);
                    p.push(r.x, 0, r.z);
                    p.hurtMarked = true;
                }
            }
            if (zuigT % 4 == 0) {
                Vec3 s = slurf();
                sl.sendParticles(ParticleTypes.SPLASH, s.x, s.y + 1.2, s.z, 6, 0.6, 0.4, 0.6, 0.05);
            }
        }
    }

    @Override
    protected void zLeeg() {
        praat("pomp.weg");
        super.zLeeg();
    }

    // ---- stopped ----------------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 360;
    }

    @Override
    protected void opPlof() {
        zuigT = 0;
        stilT = 0;
        super.opPlof();
        praat("pomp.nee");
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 2f, 0.6f);
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 40, () -> {
                if (!isRemoved()) {
                    praat("pomp.gruyere");
                    nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx.rookpluim(sl, position().add(voor().scale(-1.5)).add(0, 3, 0), 1.2);
                }
            });
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("pomp.klaar"), ChatFormatting.LIGHT_PURPLE);
    }
}
