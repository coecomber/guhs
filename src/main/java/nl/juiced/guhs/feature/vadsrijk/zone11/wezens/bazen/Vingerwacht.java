package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Effecten;

/**
 * De Vingerwacht (field boss, lv 98, its own terrace in land IV; SPELEN11 2.4, quest {@code zone11_r4_1_vingerwacht}): five grey statues of
 * the Fingers, cut on the Keizer's orders "because the real ones went soft". They come alive one after the other, each with one known move
 * (the Vingerecho's, BESLOTEN S3). Filled, not broken. Each statue is about a fifth of the bar; the Thumb last and biggest.
 * <ul>
 *   <li>De Pink (Piepvel): CAPEZWIER, a turning circle of stone capes (1.5 s);</li>
 *   <li>De Ringvinger (Ringeling): RINGSCHOP, rings roll in lines over the terrace;</li>
 *   <li>De Lange Vinger (Brie): KAASTOETER, a cone that pushes back; then little stone soldiers march in a row (jump over them);</li>
 *   <li>De Wijsvinger (Wijsneus): STILTE, he points at a spot: 4 s dead ground (no skills);</li>
 *   <li>De Duim (Drukduim): PLET, a big circle ("Ik. Plet. Jou." on the floor, a word a count).</li>
 * </ul>
 * What makes them softer: the FIRST move of every statue is its soft one (Piepvel hesitates, the rings are stars that show the way, only four
 * soldiers march, the finger points at the sky, the thumb holds a stone flower). With 3+ players the next statue helps along now and then.
 * The end: all five stand still; out of each a flower grows from a crack. Out of the Thumb the biggest.
 */
public class Vingerwacht extends Z11Baas {
    private static final EntityDataAccessor<Integer> BEELD = SynchedEntityData.defineId(Vingerwacht.class, EntityDataSerializers.INT);
    public static final int BEELDEN = 5;
    /** Height and width of every statue (Pink, Ringvinger, Lange Vinger, Wijsvinger, Duim) in blocks. */
    public static final float[] HOOG = {3.0f, 4.0f, 4.4f, 4.4f, 7.0f}, BREED = {1.6f, 1.8f, 1.8f, 1.8f, 3.0f};
    public static final String[] NAMEN = {"pink", "ringvinger", "lange_vinger", "wijsvinger", "duim"};
    private int aanvalCd = 60, aanvallen;
    /** The middle of the terrace (fixed when the plinths are set; the boss moves from plinth to plinth). */
    private Vec3 terras;
    private final boolean[] zacht = new boolean[BEELDEN];
    /** Gametests. */
    public final int[] gedaan = new int[BEELDEN];
    public int zachtGedaan;

    public Vingerwacht(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BEELD, 0);
    }

    /** The statue that is alive now (0 Pink .. 4 Duim). */
    public int beeld() {
        return entityData.get(BEELD);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (BEELD.equals(data)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        int b = entityData == null ? 0 : Math.max(0, Math.min(4, beeld()));
        return EntityDimensions.scalable(BREED[b], HOOG[b]).withEyeHeight(HOOG[b] * 0.85f);
    }

    @Override
    public String baasId() {
        return "vingerwacht";
    }

    @Override
    protected String melding() {
        return "vingerwacht_vol";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"beweeg"};
    }

    @Override
    protected double hp(int level) {
        return 15200 + 460 * level;
    }

    @Override
    protected double klap(int level) {
        return 30 + 3.2 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.8, 0.6, 0.4, 0.2};
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected double bereik() {
        return 3 + BREED[beeld()];
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** Where plinth i stands: an arc on the terrace. */
    public Vec3 sokkel(int i) {
        if (terras == null) {
            terras = zMidden();
        }
        return Z11BazenPlekken.rond(terras, 200 + i * 35, Math.min(13, zStraal() * 0.55));
    }

    private void beelden(ServerLevel sl) {
        if (!doelen(Z11BazenRegistry.BEELD.get()).isEmpty() || tickCount < 5) {
            return;
        }
        for (int i = 0; i < BEELDEN; i++) {
            Vec3 v = Z11BazenPlekken.opVloer(sl, sokkel(i));
            zetDoel(sl, Z11BazenRegistry.SOKKEL.get(), i, 0, v);
            Z3Doel b = zetDoel(sl, Z11BazenRegistry.BEELD.get(), i, 0, v.add(0, 0.5, 0));
            if (b != null) {
                b.zetStand(i == 0 ? 2 : 0);   // (0 = waiting stone, 1 = blooming, 2 = the boss is it now)
            }
        }
        zetOp(sl, 0);
    }

    private void zetOp(ServerLevel sl, int i) {
        Vec3 v = Z11BazenPlekken.opVloer(sl, sokkel(i)).add(0, 0.5, 0);
        setPos(v.x, v.y, v.z);
        kijkNaar(terras);
    }

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        int nieuw = Math.max(0, Math.min(4, fase - 1)), oud = beeld();
        if (nieuw == oud) {
            return;
        }
        for (Z3Doel d : doelen(Z11BazenRegistry.BEELD.get())) {
            if (d.nummer == oud) {
                d.zetStand(1);   // (the statue before: still, a flower from a crack)
            } else if (d.nummer == nieuw) {
                d.zetStand(2);
            }
        }
        for (Z3Doel d : doelen(Z11BazenRegistry.SOKKEL.get())) {
            if (d.nummer == oud) {
                d.zetStand(1);
            }
        }
        Vec3 o = Z11BazenPlekken.opVloer(sl, sokkel(oud));
        sl.sendParticles(new DustParticleOptions(ROZE_K, 1.4f), o.x, o.y + 1.5, o.z, 20, 0.6, 1.2, 0.6, 0);
        entityData.set(BEELD, nieuw);
        zetOp(sl, nieuw);
        kaart(key("vingerwacht.beeld." + NAMEN[nieuw]), PAARS);
        praat("vingerwacht.op." + NAMEN[nieuw]);
        sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
        aanvalCd = 40;
    }

    // ---- the five moves -------------------------------------------------------------------------------------------------------------

    /** The move of statue i from its place (dev/tests too); the first one of each statue is its soft one. */
    public void beweeg(ServerLevel sl, int i, @Nullable ServerPlayer d) {
        ontwaak();
        gedaan[i]++;
        boolean zachtNu = !zacht[i];
        zacht[i] = true;
        if (zachtNu) {
            zachtGedaan++;
            zegAlle(key("vingerwacht.zacht." + NAMEN[i]), ChatFormatting.LIGHT_PURPLE);
        }
        Vec3 van = i == beeld() ? position() : Z11BazenPlekken.opVloer(sl, sokkel(i));
        speel("beweeg");
        switch (i) {
            case 0 -> capezwier(sl, van, zachtNu);
            case 1 -> ringschop(sl, van, zachtNu);
            case 2 -> kaastoeter(sl, van, d, zachtNu);
            case 3 -> stilte(sl, d, zachtNu);
            default -> plet(sl, van, zachtNu);
        }
    }

    private void capezwier(ServerLevel sl, Vec3 van, boolean zachtNu) {
        int w = tg(30);
        Telegraaf.donut(sl, van, 1.5, 5, w, ROOD);
        later(w, () -> {
            sl.sendParticles(new DustParticleOptions(GRIJS, 1.8f), van.x, van.y + 0.8, van.z, 40, 3, 0.3, 3, 0);
            sl.playSound(null, van.x, van.y, van.z, SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
            if (zachtNu) {
                praat("vingerwacht.cape");
                return;
            }
            for (ServerPlayer p : inCirkel(van, 5)) {
                if (vlak(p, van) > 1.5) {
                    mech(p, 0.15, "vinger_cape");
                }
            }
        });
    }

    private void ringschop(ServerLevel sl, Vec3 van, boolean zachtNu) {
        double basis = Math.toDegrees(Math.atan2(zMidden().z - van.z, zMidden().x - van.x));
        for (int k = 0; k < 5; k++) {
            Vec3 tot = Z11BazenPlekken.rond(van, basis - 50 + k * 25, zStraal() * 1.3);
            if (zachtNu) {
                Vec3 t2 = tot;
                later(tg(20), () -> sl.sendParticles(ParticleTypes.END_ROD, t2.x, t2.y + 0.5, t2.z, 6, 0.3, 0.3, 0.3, 0.02));   // (stars that show the way)
                continue;
            }
            rol(van, Z11BazenPlekken.opVloer(sl, tot), 1.6, 26 + k * 4, 20, 0.1, "vinger_ring", ParticleTypes.WAX_ON, null);
        }
    }

    private void kaastoeter(ServerLevel sl, Vec3 van, @Nullable ServerPlayer d, boolean zachtNu) {
        Vec3 r = (d != null ? d.position() : zMidden()).subtract(van).multiply(1, 0, 1);
        r = r.lengthSqr() < 0.01 ? voor() : r.normalize();
        Vec3 richting = r;
        int w = tg(24);
        Telegraaf.kegel(sl, van, Math.toDegrees(Math.atan2(-r.x, r.z)), 7, 60, w, PAARS);
        later(w, () -> {
            sl.playSound(null, van.x, van.y, van.z, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 3f, 0.6f);
            for (ServerPlayer p : strijders()) {
                Vec3 q = p.position().subtract(van).multiply(1, 0, 1);
                if (q.length() < 7 && (q.lengthSqr() < 0.5 || q.normalize().dot(richting) > 0.5)) {
                    mech(p, 0.08, "vinger_toeter");
                    duw(p, van, 1.2);
                }
            }
            mars(sl, van, richting, zachtNu ? 4 : 10);
        });
    }

    /** Little stone soldiers march in a row across the terrace; only who stands on the floor is hit (jump over them). */
    private void mars(ServerLevel sl, Vec3 van, Vec3 richting, int aantal) {
        Vec3 dwars = new Vec3(-richting.z, 0, richting.x);
        Vec3 start = van.add(richting.scale(2)).subtract(dwars.scale(aantal * 0.5)), eind = start.add(dwars.scale(aantal));
        Set<UUID> geraakt = new HashSet<>();
        int duur = 50;
        Telegraaf.lijn(sl, start, eind, 1.2, 16, ROOD);
        taak(t -> {
            if (t < 16) {
                return false;
            }
            double f = (t - 16.0) / duur;
            Vec3 a = start.add(richting.scale(f * zStraal())), b = eind.add(richting.scale(f * zStraal()));
            for (int k = 0; k <= aantal; k++) {
                Vec3 s = a.lerp(b, k / (double) Math.max(1, aantal));
                sl.sendParticles(new DustParticleOptions(GRIJS, 1.0f), s.x, s.y + 0.3, s.z, 1, 0.05, 0.15, 0.05, 0);
            }
            for (ServerPlayer p : strijders()) {
                if (!geraakt.contains(p.getUUID()) && p.onGround() && Z11Baas.inStrook(p.position(), a, b, 1.2) && Math.abs(p.getY() - a.y) < 1.5) {
                    geraakt.add(p.getUUID());
                    mech(p, 0.08, "vinger_mars");
                }
            }
            return f >= 1;
        });
    }

    private void stilte(ServerLevel sl, @Nullable ServerPlayer d, boolean zachtNu) {
        if (zachtNu || d == null) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() + 1, getZ(), 12, 0.2, 2, 0.2, 0.05);   // (it points at the sky)
            return;
        }
        Vec3 v = voetVan(d);
        int w = tg(30);
        Telegraaf.cirkel(sl, v, 3, w, PAARS);
        later(w, () -> {
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4f, 0.6f);
            taak(t -> {
                if (t % 10 == 0) {
                    sl.sendParticles(new DustParticleOptions(0x404050, 1.6f), v.x, v.y + 0.1, v.z, 14, 1.8, 0, 1.8, 0);
                    for (ServerPlayer p : inCirkel(v, 3)) {
                        Z11Effecten.stil(p, 20);
                    }
                }
                return t >= 80;
            });
        });
    }

    private void plet(ServerLevel sl, Vec3 van, boolean zachtNu) {
        Vec3 v = van.add(voor().scale(4));
        int w = tg(60);
        Telegraaf.cirkel(sl, v, 7, w, ROOD);
        String[] woorden = {"ik", "plet", "jou"};
        for (int k = 0; k < 3; k++) {
            int kk = k;
            later(tg(k * 20), () -> Getallen.tekst(sl, v.x + (kk - 1) * 2.4, v.y + 0.3, v.z, Component.translatable(key("vingerwacht.woord." + woorden[kk]))
                    .withStyle(ChatFormatting.DARK_RED), 2.0f));
        }
        later(w, () -> {
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3f, 0.3f);
            sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 0.3, v.z, 40, 3.5, 0.2, 3.5, 0.05);
            if (zachtNu) {
                praat("vingerwacht.bloem");   // (he holds something once instead of flattening: a stone flower)
                sl.sendParticles(ParticleTypes.HEART, v.x, v.y + 1, v.z, 6, 1, 0.4, 1, 0);
                return;
            }
            for (ServerPlayer p : inCirkel(v, 7)) {
                mech(p, 0.3, "vinger_plet");
            }
        });
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || aanvalCd > 0) {
            return;
        }
        rustT = 20;
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        beweeg(sl, beeld(), d);
        aanvallen++;
        if (l.size() >= 3 && beeld() < 4 && aanvallen % 2 == 0) {   // (with 3+ players two at once)
            beweeg(sl, beeld() + 1, l.get(getRandom().nextInt(l.size())));
        }
        aanvalCd = beeld() == 4 ? 110 : 90;
        laatsteAanval = NAMEN[beeld()];
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        zRaak(d, 0.9, "vinger_tik");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        aanvalCd--;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (geplofd()) {
            if (tickCount % 30 == 0) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 1, 0.4, 0.2, 0.4, 0);
            }
            return;
        }
        beelden(sl);
    }

    @Override
    protected void zLeeg() {
        praat("vingerwacht.weg");
        super.zLeeg();
    }

    // ---- filled -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 360;
    }

    @Override
    protected void opPlof() {
        for (Z3Doel d : doelen(Z11BazenRegistry.BEELD.get())) {
            d.zetStand(d.nummer == beeld() ? 2 : 1);
        }
        for (Z3Doel d : doelen(Z11BazenRegistry.SOKKEL.get())) {
            d.zetStand(1);
        }
        super.opPlof();
        praat("vingerwacht.vol");
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("vingerwacht.klaar"), ChatFormatting.LIGHT_PURPLE);
    }
}
