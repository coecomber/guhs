package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;

/**
 * De Grote Boorworm (field boss, lv 87, De Put in Dieptal; SPELEN10 2.1): a Mika drilling machine shaped like a giant worm, with Machinist
 * Gorgonzola in the cabin. A machine is not cheered up: it is STOPPED, and Gorgonzola flees in a puff of smoke. He lies under the ground
 * until somebody steps into the middle of De Put (walking along the edge pulls nobody in).
 * <ul>
 *   <li><b>Fase 1, Woelen:</b> he dives; where he comes up the ground cracks (a red circle, 2 s). While he is up the couplings between his
 *       rings glow: hit them (every broken one makes him slower, and he takes more).</li>
 *   <li><b>Fase 2, Boren</b> (below 60 %): he drills a line through the hall (red strip). Lure him into one of the three support beams: he
 *       gets stuck (6 s, double damage). Without a beam he drills into the terrace wall and stones fall (circles).</li>
 *   <li><b>Fase 3, Oververhit</b> (below 25 %): the cabin opens to cool. Steam (red cones). Take candy from Pikhouweel's crates at the edge
 *       and throw it into his exhaust (walk to him or click him): he sputters, Gorgonzola has to climb out and look (stunned, +40 %).</li>
 * </ul>
 * No mechanic is needed to go on; a phase is never skipped.
 */
public class GroteBoorworm extends Z10Baas {
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(GroteBoorworm.class, EntityDataSerializers.INT);
    public static final int WACHT = 0, STAAT = 1, ONDER = 2, VAST = 3, OPEN = 4, STIL = 5;
    public static final int DUIK_ONDER = 20, BARST = 40, VAST_TICKS = 120, KOPPELINGEN = 3, KOPPEL_TICKS = 170, SPUTTER = 100;
    public static final double BALK = 2.4, GOOI = 5.5;

    private final Map<UUID, Integer> kandij = new HashMap<>();
    private final Set<UUID> geraakt = new HashSet<>();
    private int duikCd = 80, boorCd = 120, steenCd = 160, stoomCd = 90, onderT, barstT, koppelT, vastT, boorWacht, boorT, blij, zinT;
    private Vec3 boven = Vec3.ZERO, boorRichting = Vec3.ZERO, boorEind = Vec3.ZERO;
    /** Broken couplings (0..3): slower and softer. */
    public int koppelingenStuk;
    /** Gametests. */
    public int gedoken, geboord, vastgelopen, gesputterd, gestoomd;

    public GroteBoorworm(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, WACHT);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    private void zet(int h) {
        entityData.set(HOUDING, h);
        setInvisible(h == WACHT || h == ONDER);
    }

    @Override
    public String baasId() {
        return "boorworm";
    }

    @Override
    protected boolean beginSlapend() {
        return true;
    }

    @Override
    protected boolean isMika() {
        return true;
    }

    @Override
    protected String standInThema() {
        return "stoomwals";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "duik", "boven", "boor", "sputter"};
    }

    @Override
    protected double hp(int level) {
        return 14000 + 430 * level;
    }

    @Override
    protected double klap(int level) {
        return 26 + 2.8 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.VUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected double vadsVloer() {
        return fase() == 1 ? 0.59 : fase() == 2 ? 0.24 : 0;
    }

    @Override
    protected double jaagSnelheid() {
        return 0.62 * (1 - 0.12 * koppelingenStuk);
    }

    @Override
    protected double bereik() {
        return 4.2;
    }

    @Override
    protected boolean bezig() {
        return houding() != STAAT && houding() != OPEN || onderT > 0 || barstT > 0 || boorWacht > 0 || boorT > 0;
    }

    @Override
    protected boolean immuun() {
        return houding() == ONDER || super.immuun();
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return (vastT > 0 ? 2.0 : 1) * (blij > 0 ? 1.4 : 1) * (1 + 0.1 * koppelingenStuk);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- waking up -------------------------------------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level() instanceof ServerLevel sl) || geplofd()) {
            return InteractionResult.PASS;
        }
        if (kandij.containsKey(p.getUUID())) {
            gooi(sl, p);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void opWakker(@Nullable ServerPlayer p) {
        zet(STAAT);
        speel("boven");
        praat("boorworm.op");
        if (level() instanceof ServerLevel sl) {
            Z10Vfx.stof(sl, position(), 4, 40);
            sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3f, 0.5f);
            balken(sl);
        }
    }

    /** The three support beams of De Put (they stay until the worm goes). */
    private void balken(ServerLevel sl) {
        ruim(Z10BazenRegistry.STEUNBALK.get());
        for (int i = 0; i < 3; i++) {
            Vec3 v = Z10BazenPlekken.opVloer(sl, Z10BazenPlekken.rond(midden(), 30 + 120 * i, Math.min(11, zStraal() - 4)));
            zetDoel(sl, Z10BazenRegistry.STEUNBALK.get(), i, 0, v);
        }
    }

    /** The middle of the fight (the arena's centre = the anchor of De Put). */
    private BlockPos midden() {
        return BlockPos.containing(zMidden());
    }

    public List<Vec3> balkPlekken() {
        List<Vec3> l = new ArrayList<>();
        for (Z3Doel d : doelen(Z10BazenRegistry.STEUNBALK.get())) {
            l.add(d.position());
        }
        return l;
    }

    // ---- phase 1: Woelen -------------------------------------------------------------------------------------------------------

    /** He dives and comes up at that player (dev/tests too). */
    public void duik(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : afstandsDoel();
        if (d == null) {
            return;
        }
        ontwaak();
        gedoken++;
        duikCd = fase() == 1 ? 260 : 420;
        getNavigation().stop();
        speel("duik");
        Z10Vfx.stof(sl, position(), 3, 24);
        sl.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 2.5f, 0.5f);
        ruim(Z10BazenRegistry.KOPPELING.get());
        onderT = DUIK_ONDER;
        boven = Z10BazenPlekken.opVloer(sl, voetVan(d));
    }

    private void komBoven(ServerLevel sl) {
        snapTo(boven.x, boven.y, boven.z, getYRot(), 0);
        zet(fase() == 3 ? OPEN : STAAT);
        speel("boven");
        Z7Vfx.golf(sl, boven, 4.2, ROOD);
        Z10Vfx.stof(sl, boven, 4, 40);
        sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.6f);
        for (ServerPlayer p : mechRond(boven, 3.5, 0.18, "boorworm_woel")) {
            duw(p, boven, 1.0);
        }
        if (koppelingenStuk < KOPPELINGEN) {
            koppelT = KOPPEL_TICKS;
            for (int i = koppelingenStuk; i < KOPPELINGEN; i++) {
                zetDoel(sl, Z10BazenRegistry.KOPPELING.get(), i, maxVads() * 0.035, koppelPlek(i));
            }
            zegAlle(key("boorworm.koppeling"), ChatFormatting.GOLD);
        }
    }

    private Vec3 koppelPlek(int i) {
        return plek(0, 2.2, -1.2 - i * 1.5);
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getType() == Z10BazenRegistry.KOPPELING.get() && level() instanceof ServerLevel sl) {
            koppelingenStuk = Math.min(KOPPELINGEN, koppelingenStuk + 1);
            doelWeg(d);
            sl.sendParticles(ParticleTypes.LAVA, d.getX(), d.getY() + 0.5, d.getZ(), 8, 0.3, 0.3, 0.3, 0);
            sl.playSound(null, d.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.HOSTILE, 1.4f, 1.2f);
            kaart(key("boorworm.koppeling.stuk"), GEEL);
            praat("boorworm.au." + Math.min(3, koppelingenStuk));
        }
    }

    private void stenen(List<ServerPlayer> l) {
        for (ServerPlayer p : l) {
            inslag(voetVan(p), 2.4, 30, 0.13, "boorworm_steen", null, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()));
        }
    }

    // ---- phase 2: Boren --------------------------------------------------------------------------------------------------------

    /** A drilling run at that player, right through to the edge of De Put (dev/tests too). */
    public void boor(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel() != null ? zDoel() : afstandsDoel();
        if (d == null) {
            return;
        }
        ontwaak();
        geboord++;
        boorCd = 300;
        Vec3 c = zMidden(), van = position();
        Vec3 r = d.position().subtract(van).multiply(1, 0, 1);
        boorRichting = r.lengthSqr() < 0.01 ? voor() : r.normalize();
        double t = 0;   // how far along the line until the edge of the fight
        for (double s = 1; s < 60; s += 0.5) {
            Vec3 q = van.add(boorRichting.scale(s));
            if (Math.hypot(q.x - c.x, q.z - c.z) > zStraal() - 1) {
                break;
            }
            t = s;
        }
        boorEind = van.add(boorRichting.scale(Math.max(4, t)));
        kijkNaar(boorEind);
        getNavigation().stop();
        speel("boor");
        int w = tg(30);
        Z7Vfx.lijn(sl, van, boorEind, 3.0, w, ROOD);
        praat("boorworm.boor");
        sl.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 3f, 0.4f);
        geraakt.clear();
        boorWacht = w;
        boorT = (int) Math.ceil(van.distanceTo(boorEind) / 0.9) + 1;
    }

    private void boorTick(ServerLevel sl) {
        boorT--;
        Vec3 stap = boorRichting.scale(0.9);
        setDeltaMovement(Vec3.ZERO);
        setPos(getX() + stap.x, getY(), getZ() + stap.z);
        if (tickCount % 2 == 0) {
            Z10Vfx.stof(sl, position(), 2.4, 6);
        }
        for (ServerPlayer p : inCirkel(position(), 2.2)) {
            if (geraakt.add(p.getUUID())) {
                mech(p, 0.2, "boorworm_boor");
                duw(p, position(), 1.2);
            }
        }
        for (Vec3 b : balkPlekken()) {
            if (Math.hypot(b.x - getX(), b.z - getZ()) < BALK) {
                vastgelopen++;
                boorT = 0;
                vastT = VAST_TICKS;
                zet(VAST);
                praat("boorworm.balk");
                kaart(key("boorworm.vast.kaart"), GEEL);
                sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.5f, 0.5f);
                Z10Vfx.stof(sl, b, 2, 20);
                return;
            }
        }
        if (position().distanceTo(boorEind) < 1.0 || boorT <= 0) {
            boorT = 0;
            praat("boorworm.wand");
            stenen(strijders());
            Z10Vfx.stof(sl, position(), 3, 30);
        }
    }

    // ---- phase 3: Oververhit ---------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            kaart(key("boorworm.fase2"), PAARS);
            boorCd = 40;
        } else if (fase == 3) {
            boorT = 0;
            boorWacht = 0;
            vastT = 0;
            if (houding() != ONDER) {
                zet(OPEN);
            }
            kaart(key("boorworm.fase3"), PAARS);
            praat("boorworm.heet");
            ruim(Z10BazenRegistry.KANDIJKIST.get());
            for (int i = 0; i < 2; i++) {
                Vec3 v = Z10BazenPlekken.opVloer(sl, Z10BazenPlekken.rond(midden(), 90 + 180 * i, Math.max(6, zStraal() - 3)));
                zetDoel(sl, Z10BazenRegistry.KANDIJKIST.get(), i, 0, v);
            }
            zetDoel(sl, Z10BazenRegistry.UITLAAT.get(), 0, 0, plek(0, 2.6, -4.5));
            stoomCd = 60;
        }
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z10BazenRegistry.KANDIJKIST.get()) {
            if (kandij.containsKey(p.getUUID())) {
                p.sendOverlayMessage(Component.translatable(key("boorworm.kandij.al")).withStyle(ChatFormatting.GRAY));
                return;
            }
            kandij.put(p.getUUID(), tickCount);
            p.sendOverlayMessage(Component.translatable(key("boorworm.kandij")).withStyle(ChatFormatting.GOLD));
            sl.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 1.2f);
        } else if (d.getType() == Z10BazenRegistry.UITLAAT.get() && kandij.containsKey(p.getUUID())) {
            gooi(sl, p);
        }
    }

    public boolean draagtKandij(ServerPlayer p) {
        return kandij.containsKey(p.getUUID());
    }

    /** Candy into the exhaust (tests too): only while the cabin is open; else it bounces off. */
    public void gooi(ServerLevel sl, ServerPlayer p) {
        if (!kandij.containsKey(p.getUUID()) || geplofd()) {
            return;
        }
        if (houding() != OPEN) {
            p.sendOverlayMessage(Component.translatable(key("boorworm.kandij.dicht")).withStyle(ChatFormatting.GRAY));
            return;
        }
        kandij.remove(p.getUUID());
        gesputterd++;
        Vec3 uit = plek(0, 2.6, -4.5), van = p.position().add(0, 1.3, 0);
        for (int i = 0; i <= 10; i++) {
            Vec3 v = van.lerp(uit, i / 10.0).add(0, 1.4 * Math.sin(Math.PI * i / 10.0), 0);
            sl.sendParticles(new DustParticleOptions(0xFF9AC8, 1.3f), v.x, v.y, v.z, 2, 0.05, 0.05, 0.05, 0);
        }
        speel("sputter");
        praat("boorworm.sputter");
        kaart(key("boorworm.sputter.kaart"), GEEL);
        Statussen.geef(this, Status.VERDOOFD, SPUTTER, 1, null);
        blij = Math.max(blij, SPUTTER + 30);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, uit.x, uit.y, uit.z, 20, 0.4, 0.5, 0.4, 0.05);
        sl.sendParticles(new DustParticleOptions(0xFF5A8C, 1.6f), uit.x, uit.y + 0.5, uit.z, 20, 0.6, 0.4, 0.6, 0);
        sl.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2f, 0.6f);
        later(40, () -> praat("boorworm.gorgonzola.kijk"));
    }

    private void stoom(ServerLevel sl) {
        gestoomd++;
        stoomCd = 160;
        ServerPlayer d = zDoel() != null ? zDoel() : afstandsDoel();
        Vec3 dir = d == null ? voor() : d.position().subtract(position()).multiply(1, 0, 1).normalize();
        int w = tg(30);
        Z7Vfx.kegel(sl, position(), dir, 9, 70, w, ROOD);
        later(w, () -> {
            for (int i = 1; i <= 9; i++) {
                Vec3 q = position().add(dir.scale(i)).add(0, 1.2, 0);
                sl.sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 4, 0.18 * i, 0.4, 0.18 * i, 0.04);
            }
            sl.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.5f, 0.5f);
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(position()).multiply(1, 0, 1);
                if (v.lengthSqr() <= 81 && (v.lengthSqr() < 3 || v.normalize().dot(dir) > Math.cos(Math.toRadians(35))) && Math.abs(p.getY() - getY()) < 4) {
                    mech(p, 0.15, "boorworm_stoom");
                }
            }
        });
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || bezig()) {
            return;
        }
        rustT = 10;
        if (fase() >= 2 && boorCd <= 0 && fase() < 3) {
            boor(sl, null);
            na("boor", 60);
        } else if (duikCd <= 0 && fase() < 3) {
            duik(sl, null);
            na("duik", DUIK_ONDER + BARST + 30);
        } else if (fase() == 3 && stoomCd <= 0) {
            stoom(sl);
            na("stoom", 50);
        } else if (steenCd <= 0) {
            stenen(l.size() > 3 ? l.subList(0, 3) : l);
            steenCd = 220;
            na("stenen", 40);
        }
    }

    private void na(String wat, int rust) {
        laatsteAanval = wat;
        rustT = rust;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.9, "boorworm_boorkop");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        duikCd--;
        boorCd--;
        steenCd--;
        stoomCd--;
        for (ServerPlayer p : new ArrayList<>(l)) {   // a carried candy goes in when you are near enough
            Integer sinds = kandij.get(p.getUUID());
            if (sinds != null && tickCount - sinds > 10 && vlak(p, position()) <= GOOI && houding() == OPEN) {
                gooi(sl, p);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            Vec3 g = Z10BazenPlekken.opVloer(sl, Vec3.atBottomCenterOf(arena().centrum()));
            setPos(g.x, g.y, g.z);
            zetThuis(g);
            zet(WACHT);
        }
        if (blij > 0) {
            blij--;
        }
        if (geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            return;
        }
        if (!wakker()) {
            if (!isInvisible()) {
                zet(WACHT);
            }
            if (tickCount % 30 == 0) {
                Z10Vfx.stof(sl, position(), 2, 4);
            }
            if (tickCount % 10 == 0) {
                for (ServerPlayer p : sl.players()) {
                    if (zDoetMee(p) && testFilter.test(p) && !p.isCreative() && !p.isSpectator() && vlak(p, position()) <= Z10BazenPlekken.PUT_WEK) {
                        maakWakker(p);
                        break;
                    }
                }
            }
            if (tickCount % 60 == 0 && ++zinT % 3 == 0) {
                for (ServerPlayer p : sl.players()) {
                    if (zDoetMee(p)) {
                        p.sendOverlayMessage(Component.translatable(key("boorworm.tril")).withStyle(ChatFormatting.GOLD));
                    }
                }
            }
            return;
        }
        if (onderT > 0) {
            getNavigation().stop();
            if (--onderT == 0) {
                zet(ONDER);
                barstT = tg(BARST);
                Z7Vfx.cirkel(sl, boven, 3.5, barstT, ROOD);
            }
        } else if (barstT > 0) {
            getNavigation().stop();
            if (barstT % 6 == 0) {
                Z10Vfx.stof(sl, boven, 3, 8);
                sl.playSound(null, BlockPos.containing(boven), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.4f, 0.5f);
            }
            if (--barstT == 0) {
                komBoven(sl);
            }
        }
        if (boorWacht > 0) {
            boorWacht--;
            getNavigation().stop();
        } else if (boorT > 0) {
            boorTick(sl);
        }
        if (vastT > 0) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (tickCount % 8 == 0) {
                sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 3, getZ(), 6, 1, 0.4, 1, 0.1);
            }
            if (--vastT == 0) {
                zet(fase() == 3 ? OPEN : STAAT);
                praat("boorworm.los");
            }
        }
        if (koppelT > 0) {
            koppelT--;
            List<Z3Doel> k = doelen(Z10BazenRegistry.KOPPELING.get());
            for (Z3Doel d : k) {
                d.zetPlek(koppelPlek(d.nummer));
            }
            if (koppelT == 0) {
                ruim(Z10BazenRegistry.KOPPELING.get());
            }
        }
        for (Z3Doel d : doelen(Z10BazenRegistry.UITLAAT.get())) {
            d.zetPlek(plek(0, 2.6, -4.5));
        }
    }

    /** De Put stayed empty: back under the ground, after lunch. */
    @Override
    protected void zLeeg() {
        if (wakker()) {
            praat("boorworm.weg");
        }
        super.zLeeg();
    }

    // ---- stopped ----------------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 260;
    }

    @Override
    protected void opPlof() {
        onderT = 0;
        barstT = 0;
        boorT = 0;
        boorWacht = 0;
        vastT = 0;
        kandij.clear();
        zet(STIL);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(new DustParticleOptions(0xFF6A90, 1.8f), getX(), getY() + 2, getZ(), 40, 1.6, 1, 1.6, 0);   // (a sigh of strawberry)
            sl.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2f, 0.6f);
            praat("boorworm.zucht");
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 50, () -> {
                if (!isRemoved()) {
                    Vec3 cabine = plek(0, 3, 2);
                    rook(sl, cabine, 1.2);
                    praat("boorworm.gorgonzola.poef");
                }
            });
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("boorworm.klaar"), ChatFormatting.GOLD);
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk"), vast = RawAnimation.begin().thenLoop("vast"),
                open = RawAnimation.begin().thenLoop("open"), stil = RawAnimation.begin().thenLoop("blij");
        controllers.add(new AnimationController<GroteBoorworm>("beweeg", 6, state -> state.setAndContinue(switch (houding()) {
            case VAST -> vast;
            case OPEN -> state.isMoving() ? walk : open;
            case STIL -> stil;
            default -> state.isMoving() ? walk : idle;
        })));
        AnimationController<GroteBoorworm> actie = new AnimationController<>("actie", 3, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }
}
