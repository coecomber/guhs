package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;

/**
 * De Vonkenkoningin (field boss, lv 69, only at NIGHT, at the Grote Teslatoren on the proefveld; Ronde 18): the queen of the loose
 * vadskracht, a tall crowned spark-guh in a dress of crackling pink light. Four tesla coils (teslaspoelen) stand round the tower;
 * lightning arcs between every two charged neighbours. Right-click a coil to GROUND it (dark for 20 s: no arcs from it). Beaten she
 * calms down: a soft pink glow, and the coils hum a little tune.
 * <ul>
 *   <li><b>Fase 1</b> - <i>Spoelbogen</i>: red lines between the charged neighbouring coils (1.2 s), then the arcs (20 %).
 *       <i>Vonkenregen</i>: red circles under everyone.</li>
 *   <li><b>Fase 2</b> (60 %) - <i>Kroonlading</i>: she floats up over the tower and is untouchable while two or more coils are charged.
 *       Ground the coils: she falls, 5 s stunned, 8 s +50 % damage.</li>
 *   <li><b>Fase 3</b> (30 %) - another Kroonlading, faster recharging coils and <i>Kettingbliksem</i>: a purple mark on a player
 *       (1.5 s), then the bolt jumps to everyone within 6 of them: spread out!</li>
 * </ul>
 */
public class Vonkenkoningin extends Z7Baas {
    private static final EntityDataAccessor<Boolean> KROON = SynchedEntityData.defineId(Vonkenkoningin.class, EntityDataSerializers.BOOLEAN);
    public static final int SPOELEN = 4, SPOEL_STRAAL = 11, AARDING = 400;
    private final List<UUID> spoelen = new ArrayList<>();
    /** coil uuid -> game time it is charged again. */
    private final Map<UUID, Long> geaard = new HashMap<>();
    private int boogCd = 80, regenCd = 120, kettingCd = 160, gevallen;
    /** Gametests. */
    public int bogen, kettingen, keerGevallen;

    public Vonkenkoningin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KROON, false);
    }

    public boolean kroon() {
        return entityData.get(KROON);
    }

    @Override
    public String baasId() {
        return "vonkenkoningin";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "boog", "kroon", "ketting", "val"};
    }

    @Override
    protected double hp(int level) {
        return 19000 + 600 * level;
    }

    @Override
    protected double klap(int level) {
        return 27 + 2.9 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.ROZE;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.3};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.9;
    }

    @Override
    protected boolean bezig() {
        return kroon() || super.bezig();
    }

    @Override
    protected boolean immuun() {
        return kroon();
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.z7wezens.vk.immuun";
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return gevallen > 0 ? 1.5 : 1;
    }

    // ---- the coils -----------------------------------------------------------------------------------------------------------------

    public List<Z3Doel> spoelen(ServerLevel sl) {
        List<Z3Doel> l = new ArrayList<>();
        for (UUID u : spoelen) {
            if (sl.getEntity(u) instanceof Z3Doel d) {
                l.add(d);
            }
        }
        return l;
    }

    /** Is this coil charged now? */
    public boolean geladen(ServerLevel sl, Z3Doel d) {
        Long t = geaard.get(d.getUUID());
        return t == null || sl.getGameTime() >= t;
    }

    public int geladen(ServerLevel sl) {
        int n = 0;
        for (Z3Doel d : spoelen(sl)) {
            if (geladen(sl, d)) {
                n++;
            }
        }
        return n;
    }

    /** The four coils round the tower (once per fight; dev/tests too). */
    public void zetSpoelen(ServerLevel sl) {
        spoelen.removeIf(u -> !(sl.getEntity(u) instanceof Z3Doel d) || !d.isAlive());
        if (spoelen.size() >= SPOELEN) {
            return;
        }
        for (UUID u : spoelen) {
            if (sl.getEntity(u) instanceof Z3Doel d) {
                d.discard();
            }
        }
        spoelen.clear();
        geaard.clear();
        for (int i = 0; i < SPOELEN; i++) {
            Vec3 v = voetVan(ring(zMidden(), SPOEL_STRAAL, Math.PI / 4 + i * Math.PI / 2));
            if (Z7WezensRegistry.TESLASPOEL.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Z3Doel d) {
                d.koppel(this, i, 1000, v);
                d.zetRaakbaar(false);
                sl.addFreshEntity(d);
                spoelen.add(d.getUUID());
            }
        }
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl) || !spoelen.contains(d.getUUID())) {
            return;
        }
        if (!geladen(sl, d)) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.vk.al_geaard").withStyle(ChatFormatting.GRAY));
            return;
        }
        int duur = fase() >= 3 ? AARDING * 3 / 4 : AARDING;
        geaard.put(d.getUUID(), sl.getGameTime() + duur);
        d.zetStand(1);
        d.speel("aard");
        sl.playSound(null, d.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, 1.2f);
        sl.sendParticles(ParticleTypes.SMOKE, d.getX(), d.getY() + 2, d.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
        zeg("vadsrijk.z7wezens.vk.geaard", ChatFormatting.LIGHT_PURPLE, geladen(sl));
        if (kroon() && geladen(sl) <= 1) {
            val(sl);
        }
    }

    /** Spoelbogen: arcs between charged neighbours (dev/tests too). */
    public void bogen(ServerLevel sl) {
        List<Z3Doel> s = spoelen(sl);
        if (s.size() < 2) {
            return;
        }
        List<Vec3[]> lijnen = new ArrayList<>();
        for (int i = 0; i < s.size(); i++) {
            Z3Doel a = s.get(i), b = s.get((i + 1) % s.size());
            if (geladen(sl, a) && geladen(sl, b)) {
                lijnen.add(new Vec3[] {a.position(), b.position()});
                lijn(sl, a.position(), b.position());
            }
        }
        if (lijnen.isEmpty()) {
            return;
        }
        bogen++;
        speel("boog");
        sl.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2f, 1.8f);
        later(tg(24), () -> {
            for (Vec3[] l : lijnen) {
                Z7Vfx.boog(sl, l[0].add(0, 2.4, 0), l[1].add(0, 2.4, 0), 8);
                for (ServerPlayer p : strijders()) {
                    if (inStrook(p.position(), l[0], l[1], 2) && Math.abs(p.getY() - l[0].y) < 4) {
                        mech(p, 0.2, "spoelboog");
                    }
                }
            }
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 0.5f, 1.6f);
        });
    }

    private void lijn(ServerLevel sl, Vec3 a, Vec3 b) {
        Z7Vfx.lijn(sl, a, b, 2, tg(24), ROOD);
    }

    /** Kroonlading: up over the tower, untouchable while 2+ coils are charged (dev/tests too). */
    public void kroonOp(ServerLevel sl) {
        zetSpoelen(sl);
        geaard.clear();
        for (Z3Doel d : spoelen(sl)) {
            d.zetStand(0);
        }
        entityData.set(KROON, true);
        setNoGravity(true);
        Vec3 m = zMidden();
        setPos(m.x, m.y + 7, m.z);
        speel("kroon");
        kaart("vadsrijk.z7wezens.vk.kroon", PAARS);
        sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3f, 1.4f);
    }

    private void val(ServerLevel sl) {
        entityData.set(KROON, false);
        setNoGravity(false);
        Vec3 m = zMidden();
        setPos(m.x, m.y, m.z);
        keerGevallen++;
        gevallen = 160;
        Statussen.geef(this, Status.VERDOOFD, 100, 1, this);
        speel("val");
        Z7Vfx.vonken(sl, position().add(0, 1.5, 0), 3);
        zeg("vadsrijk.z7wezens.vk.gevallen", ChatFormatting.GOLD);
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2f, 1.6f);
    }

    /** Kettingbliksem: a purple mark, then the bolt jumps (dev/tests too). */
    public void ketting(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer p = op != null ? op : zDoel();
        if (p == null) {
            return;
        }
        kettingen++;
        speel("ketting");
        Z7Vfx.cirkel(sl, voetVan(p), 1.4, tg(30), PAARS);
        zeg("vadsrijk.z7wezens.vk.ketting", ChatFormatting.LIGHT_PURPLE, p.getDisplayName());
        later(tg(30), () -> {
            if (!p.isAlive()) {
                return;
            }
            Z7Vfx.boog(sl, position().add(0, getBbHeight() * 0.8, 0), p.position().add(0, 1, 0), 6);
            mech(p, 0.2, "kettingbliksem");
            for (ServerPlayer q : strijders()) {
                if (q != p && q.distanceTo(p) < 6) {
                    Z7Vfx.boog(sl, p.position().add(0, 1, 0), q.position().add(0, 1, 0), 6);
                    mech(q, 0.15, "kettingbliksem");
                }
            }
        });
    }

    // ---- the fight ------------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        kaart("vadsrijk.z7wezens.vk.fase" + fase, fase == 3 ? ROOD : PAARS);
        if (level() instanceof ServerLevel sl) {
            kroonOp(sl);
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        if (fase() >= 3 && kettingCd <= 0 && !kroon()) {
            ketting(sl, null);
            kettingCd = 260;
            rustT = tg(30) + 20;
            laatsteAanval = "kettingbliksem";
            return;
        }
        if (regenCd <= 0) {
            for (ServerPlayer p : l) {
                inslag(voetVan(p), 2.2, tg(24), 0.14, "vonkenregen", null, ParticleTypes.ELECTRIC_SPARK);
            }
            regenCd = kroon() ? 70 : 200;
            rustT = 25;
            laatsteAanval = "vonkenregen";
            return;
        }
        rustT = 10;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        zetSpoelen(sl);
        regenCd--;
        kettingCd--;
        if (gevallen > 0) {
            gevallen--;
        }
        if (--boogCd <= 0) {
            boogCd = fase() >= 3 ? 70 : 100;
            bogen(sl);
        }
        for (Z3Doel d : spoelen(sl)) {
            boolean aan = geladen(sl, d);
            if (aan && d.stand() != 0) {
                d.zetStand(0);   // charged again
                sl.playSound(null, d.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.8f, 1.6f);
            }
            if (aan && tickCount % 10 == 0) {
                Z7Vfx.vonken(sl, d.position().add(0, 2.6, 0), 0.3);
            }
        }
        if (kroon()) {
            Vec3 m = zMidden();
            setPos(m.x, m.y + 7, m.z);
            setDeltaMovement(Vec3.ZERO);
            if (tickCount % 6 == 0) {
                for (Z3Doel d : spoelen(sl)) {
                    if (geladen(sl, d)) {
                        Z7Vfx.boog(sl, d.position().add(0, 2.6, 0), position().add(0, 1, 0), 4);
                    }
                }
            }
            if (geladen(sl) <= 1) {
                val(sl);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : spoelen) {
                if (sl.getEntity(u) instanceof Z3Doel d) {
                    d.discard();
                }
            }
        }
        super.remove(reason);
    }

    @Override
    protected void opPlof() {
        entityData.set(KROON, false);
        setNoGravity(false);
        super.opPlof();
        zegAlle("vadsrijk.z7wezens.vk.blij", ChatFormatting.LIGHT_PURPLE);
    }

    public boolean blij() {
        return geplofd();
    }
}
