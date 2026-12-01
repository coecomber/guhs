package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * De Roestige Reus (field boss, lv 78, the bare hill; VERHAAL 5.2): Ridder Stilstaan, a statue of a giant knight of 13 blocks who has
 * waited for his turn for three hundred years. Hitting the statue does nothing: he wakes when somebody SITS on his toe (right-click
 * him; two seconds). Slow, heavy, polite, stiff. You cheer him up by GREASING his joints: take an oil can from the ground round him
 * (right-click) and use it on a joint with a floating drop, or hit the joint loose.
 * <ul>
 *   <li><b>Fase 1, the knees</b> - <i>Stamp</i>: a squeak, then the circle under the foot that squeaked (22 %). <i>Zwaardveeg</i>: a
 *       red cone (24 %).</li>
 *   <li><b>Fase 2, the shoulders</b> (66 %) - <i>IK. BUIG. VOOR. U.</i>: a big red circle in front (34 %); then he stays bowed for
 *       {@link #BUIG_TICKS}: now you reach the shoulders. <i>Beurtnummer</i>: one player is called: walk to the pink circle.</li>
 *   <li><b>Fase 3, the neck</b> (33 %) - <i>NA. U. NEE. NA. U.</i>: a long red strip, he falls flat on his face (38 %) and lies there
 *       for {@link #LIG_TICKS}: now you reach the neck; getting up shakes the hill (purple ring, 16 %: jump).</li>
 * </ul>
 * A phase does not pass until its joints are greased (they give way by themselves after {@link #KANSEN} missed chances, so a fight
 * never gets stuck); greased = 5 s stunned, 8 s +50 % damage. While stiff he laughs less (75 % damage). Cheered up he SITS until he
 * rusts again (the arena's respawn): you may sit on his knee, and he asks softly whether it is your turn.
 */
public class RoestigeReus extends Z8Baas {
    public static final int SLAAPT = 0, STAAT = 1, BUIGT = 2, LIGT = 3, ZIT = 4;
    public static final int BUIG_TICKS = 180, LIG_TICKS = 190, KANSEN = 4, KAN_TERUG = 160, ZIT_WAKKER = 40;
    private static final String NA_REUS = "vadsrijk.z8verhaal.na.reus";
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(RoestigeReus.class, EntityDataSerializers.INT);
    /** Bit per greased joint: 0/1 knees l/r, 2/3 shoulders l/r, 4/5/6 neck l/r/back (the client shows the greased screw). */
    private static final EntityDataAccessor<Integer> GESMEERD = SynchedEntityData.defineId(RoestigeReus.class, EntityDataSerializers.INT);
    /** Joint spots per pose (left, up, forward; measured on the model at scale 1.6). */
    private static final double[][][] PLEK = {
            {{1.3, 2.2, 1.3}, {-1.3, 2.2, 1.3}, {3.7, 8.9, 0.9}, {-3.7, 8.9, 0.9}, {1.3, 8.8, -0.2}, {-1.3, 8.8, -0.2}, {0, 8.8, -1.2}},
            {{1.3, 2.2, 1.6}, {-1.3, 2.2, 1.6}, {3.3, 2.3, 2.5}, {-3.6, 3.0, 3.4}, {1.5, 4.2, 2.8}, {-1.5, 4.2, 2.8}, {0, 5.2, 2.0}},
            {{1.5, 0.8, -1.8}, {-1.5, 0.8, -1.8}, {3.6, 2.4, 4.4}, {-3.6, 2.4, 4.4}, {1.8, 1.6, 6.0}, {-1.8, 1.6, 6.0}, {0, 2.8, 5.6}}};

    /** Who carries oil, until when (game time). */
    private final Map<UUID, Long> olie = new HashMap<>();
    /** Empty can spots: number -> ticks until it is back. */
    private final Map<Integer, Integer> kanWacht = new HashMap<>();
    private int houdingT, soepel, stampCd = 60, veegCd = 110, buigCd = 60, valCd = 60, beurtCd = 220, kansen, toenT;
    private boolean gesmeerdFase, stilZitten;
    @Nullable
    private UUID zitter;
    /** Gametests: what happened. */
    public int stampen, vegen, buigingen, vallen, beurten, gesmeerd;

    public RoestigeReus(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, SLAAPT);
        b.define(GESMEERD, 0);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    private void zetHouding(int h) {
        entityData.set(HOUDING, h);
        houdingT = 0;
        refreshDimensions();
    }

    public int gesmeerdBits() {
        return entityData.get(GESMEERD);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (HOUDING.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions d = super.getDefaultDimensions(pose);
        if (entityData == null) {
            return d;   // (the constructor)
        }
        return switch (entityData.get(HOUDING)) {
            case BUIGT -> EntityDimensions.scalable(6.5f, 7f).withEyeHeight(5f);
            case LIGT -> EntityDimensions.scalable(9f, 4.2f).withEyeHeight(2f);
            case ZIT -> EntityDimensions.scalable(5f, 9f).withEyeHeight(7f);
            default -> d;
        };
    }

    // ---- identity ------------------------------------------------------------------------------------------------------------------

    @Override
    public String baasId() {
        return "reus";
    }

    @Override
    protected String melding() {
        return "reus";
    }

    @Override
    protected String standInThema() {
        return "stoomwals";
    }

    @Override
    protected boolean beginSlapend() {
        return true;
    }

    @Override
    protected String slaapKey() {
        return key("reus.slaan");
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "stamp_l", "stamp_r", "veeg", "roep", "op"};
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
        return Element.GEEN;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.45;
    }

    @Override
    protected double bereik() {
        return 5.2;
    }

    @Override
    protected boolean bezig() {
        return houding() != STAAT;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- waking ---------------------------------------------------------------------------------------------------------------------

    /** The toe you sit on (asleep: the left one). */
    public Vec3 teen() {
        return plek(1.3, 0.95, 2.0);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level() instanceof ServerLevel sl)) {
            return InteractionResult.PASS;
        }
        if (geplofd()) {
            Vec3 knie = plek(1.5, 1.95, 1.7);
            if (Z8Zit.zit(sl, p, knie, yBodyRot, plek(1.6, 0.1, 4.2), this) != null) {
                p.sendSystemMessage(Component.translatable(titelKey()).withStyle(ChatFormatting.GOLD).append(": ")
                        .append(Component.translatable(knieZin()).withStyle(ChatFormatting.WHITE)));
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        if (!wakker()) {
            if (p.position().distanceTo(position()) > 8) {
                return InteractionResult.PASS;
            }
            if (Z8Zit.zit(sl, p, teen(), yBodyRot, plek(1.3, 0.1, 4.2), this) != null) {
                zitter = p.getUUID();
                toenT = 0;
                p.sendOverlayMessage(Component.translatable(key("reus.zit")).withStyle(ChatFormatting.GOLD));
                sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.HOSTILE, 1f, 0.5f);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void opWakker(@Nullable ServerPlayer p) {
        zetHouding(STAAT);
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        for (Entity e : sl.getEntitiesOfClass(Z8Zit.class, getBoundingBox().inflate(4))) {
            e.ejectPassengers();
        }
        speel("op");
        praat("reus.wakker.1");
        later(50, () -> praat("reus.wakker.2"));
        sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 3f, 0.4f);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), getX(), getY() + 8, getZ(), 160, 2.5, 4, 2.5, 0.1);
        zetKannen(sl);
        zetPunten(sl);
    }

    /** The story's line for the cheered-up Reus (slice verhaal; he has no npc of his own), or null in a build without it. */
    @Nullable
    private static String verhaalZin() {
        return net.minecraft.locale.Language.getInstance().has(NA_REUS) ? NA_REUS : null;
    }

    /** What he whispers to who sits on his knee. */
    private String knieZin() {
        int i = getRandom().nextInt(4);
        return i == 3 && verhaalZin() != null ? NA_REUS : key("reus.knie." + (1 + i % 3));
    }

    // ---- the joints -------------------------------------------------------------------------------------------------------------------

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return soepel > 0 ? 1.5 : gesmeerdFase ? 1 : 0.75;
    }

    @Override
    protected double vadsVloer() {
        if (gesmeerdFase) {
            return 0;
        }
        return fase() == 1 ? 0.665 : fase() == 2 ? 0.335 : 0.02;
    }

    @Override
    protected String immuunKey() {
        return wakker() ? key("reus.stijf." + Math.min(3, fase())) : slaapKey();
    }

    /** The joints of this phase (the neck: solo two, a group three). */
    public int[] punten() {
        return fase() == 1 ? new int[] {0, 1} : fase() == 2 ? new int[] {2, 3} : strijders().size() > 1 ? new int[] {4, 5, 6} : new int[] {4, 5};
    }

    private int plekHouding() {
        return houding() == BUIGT ? 1 : houding() == LIGT ? 2 : 0;
    }

    public Vec3 puntPlek(int i) {
        double[] q = PLEK[plekHouding()][i];
        return plek(q[0], q[1] - 0.7, q[2]);
    }

    /** Can the joints of this phase be reached in this pose? */
    public boolean bereikbaar() {
        return fase() == 1 ? houding() == STAAT : fase() == 2 ? houding() == BUIGT : houding() == LIGT;
    }

    public boolean isGesmeerd(int i) {
        return (gesmeerdBits() & 1 << i) != 0;
    }

    /** Shows the drops of the joints that still want oil (dev/tests too). */
    public void zetPunten(ServerLevel sl) {
        ruim(Z8BazenRegistry.SMEERPUNT.get());
        if (gesmeerdFase || !bereikbaar()) {
            return;
        }
        for (int i : punten()) {
            if (!isGesmeerd(i)) {
                zetDoel(sl, Z8BazenRegistry.SMEERPUNT.get(), i, maxVadsZonderZone() * 0.05, puntPlek(i));
            }
        }
    }

    private Vec3 kanPlek(int i) {
        return voetVan(ring(zMidden(), 7.5, Math.PI / 4 + i * Math.PI / 2));
    }

    public void zetKannen(ServerLevel sl) {
        ruim(Z8BazenRegistry.OLIEKAN.get());
        kanWacht.clear();
        for (int i = 0; i < 4; i++) {
            zetDoel(sl, Z8BazenRegistry.OLIEKAN.get(), i, 0, opVloer(sl, kanPlek(i)));
        }
    }

    /** The floor at this column, a few blocks up or down (hills). */
    static Vec3 opVloer(ServerLevel sl, Vec3 v) {
        for (int dy = 4; dy >= -5; dy--) {
            BlockPos b = BlockPos.containing(v.x, v.y + dy, v.z);
            if (!sl.getBlockState(b.below()).getCollisionShape(sl, b.below()).isEmpty() && sl.getBlockState(b).getCollisionShape(sl, b).isEmpty()) {
                return new Vec3(v.x, b.getY(), v.z);
            }
        }
        return v;
    }

    public boolean heeftOlie(ServerPlayer p) {
        return olie.getOrDefault(p.getUUID(), 0L) > level().getGameTime();
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z8BazenRegistry.OLIEKAN.get()) {
            olie.put(p.getUUID(), sl.getGameTime() + 20 * 40);
            kanWacht.put(d.nummer, KAN_TERUG);
            doelWeg(d);
            p.sendOverlayMessage(Component.translatable(key("reus.kan")).withStyle(ChatFormatting.GOLD));
            sl.playSound(null, p.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1f, 1.6f);
        } else if (d.getType() == Z8BazenRegistry.SMEERPUNT.get()) {
            if (!heeftOlie(p)) {
                p.sendOverlayMessage(Component.translatable(key("reus.geen_olie")).withStyle(ChatFormatting.GRAY));
                return;
            }
            olie.remove(p.getUUID());
            smeer(sl, d.nummer);
        }
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getType() == Z8BazenRegistry.SMEERPUNT.get() && level() instanceof ServerLevel sl) {
            smeer(sl, d.nummer);
        }
    }

    /** Joint i is greased (dev/tests too). */
    public void smeer(ServerLevel sl, int i) {
        if (gesmeerdFase || isGesmeerd(i)) {
            return;
        }
        entityData.set(GESMEERD, gesmeerdBits() | 1 << i);
        gesmeerd++;
        for (Z3Doel d : doelen(Z8BazenRegistry.SMEERPUNT.get())) {
            if (d.nummer == i) {
                doelWeg(d);
            }
        }
        Vec3 v = puntPlek(i).add(0, 0.7, 0);
        sl.sendParticles(new DustParticleOptions(0x6A5A9A, 2f), v.x, v.y, v.z, 40, 0.5, 0.5, 0.5, 0);
        sl.playSound(null, BlockPos.containing(v), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 2f, 0.8f);
        int over = 0;
        for (int k : punten()) {
            if (!isGesmeerd(k)) {
                over++;
            }
        }
        if (over > 0) {
            zeg(key("reus.gesmeerd"), ChatFormatting.GOLD, over);
            return;
        }
        gesmeerdFase = true;
        soepel = 160;
        Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
        praat("reus.soepel." + Math.min(3, fase()));
        kaart(key("reus.gesmeerd.kaart"), GOUD);
        sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 3f, 1.2f);
    }

    /** Gametests: this many chances already missed. */
    void testKansen(int n) {
        kansen = n;
    }

    public boolean gesmeerdFase() {
        return gesmeerdFase;
    }

    @Override
    protected void opFase(int fase) {
        gesmeerdFase = false;
        kansen = 0;
        kaart(key("reus.fase" + fase), fase == 3 ? ROOD : PAARS);
        buigCd = 50;
        valCd = 50;
        if (level() instanceof ServerLevel sl) {
            zetPunten(sl);
        }
    }

    // ---- the moves --------------------------------------------------------------------------------------------------------------------

    /** A squeak, then the foot that squeaked comes down (dev/tests too). */
    public void stamp(ServerLevel sl, boolean linksVoet) {
        stampen++;
        Vec3 v = plek(linksVoet ? 2.4 : -2.4, 0, 2.6);
        Z7Vfx.cirkel(sl, v, 3.4, tg(32), ROOD);
        speel(linksVoet ? "stamp_l" : "stamp_r");
        sl.playSound(null, BlockPos.containing(v), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.HOSTILE, 3f, 1.9f);
        sl.playSound(null, BlockPos.containing(v), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.HOSTILE, 3f, 1.8f);
        later(tg(32), () -> {
            dreun(sl, v, 3.4);
            mechRond(v, 3.4, 0.22, "reus_stamp");
        });
    }

    private void dreun(ServerLevel sl, Vec3 c, double r) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS_BLOCK.defaultBlockState()), c.x, c.y + 0.3, c.z, (int) (30 * r), r * 0.5, 0.2, r * 0.5, 0.1);
        sl.playSound(null, BlockPos.containing(c), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 3f, 0.4f);
        Z7Vfx.golf(sl, c, r * 1.2, ROEST);
    }

    /** The sword sweeps a wide cone in front (dev/tests too). */
    public void veeg(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        vegen++;
        kijkNaar(d.position());
        Vec3 c = position();
        Vec3 dir = voor();
        Z7Vfx.kegel(sl, c, dir, 10, 110, tg(30), ROOD);
        speel("veeg");
        Z6Vfx.cast(this, "reus_veeg", tg(30));
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.5f, 0.4f);
        later(tg(30), () -> {
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 3f, 0.4f);
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                if (v.lengthSqr() <= 100 && (v.lengthSqr() < 4 || v.normalize().dot(dir) > Math.cos(Math.toRadians(55))) && Math.abs(p.getY() - c.y) < 4) {
                    mech(p, 0.24, "reus_veeg");
                    duw(p, c, 1.1);
                }
            }
        });
    }

    private void staStil(int ticks) {
        getNavigation().stop();
        taak(t -> {
            getNavigation().stop();
            return t >= ticks;
        });
    }

    /** IK. BUIG. VOOR. U. (dev/tests too): a big circle in front, then he stays bowed. */
    public void buig(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d != null) {
            kijkNaar(d.position());
        }
        buigingen++;
        Vec3 c = plek(0, 0, 4.5);
        Z7Vfx.cirkel(sl, c, 6, tg(44), ROOD);
        praat("reus.buig");
        Z6Vfx.cast(this, "reus_buig", tg(44));
        staStil(tg(44));
        later(tg(34), () -> zetHouding(BUIGT));
        later(tg(44), () -> {
            dreun(sl, c, 6);
            mechRond(c, 6, 0.34, "reus_buig");
            zetPunten(sl);
            zeg(key("reus.schouders"), ChatFormatting.GOLD);
        });
    }

    /** NA. U. NEE. NA. U. O. JEE. IK. VAL. (dev/tests too): a strip in front, then he lies there. */
    public void val(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d != null) {
            kijkNaar(d.position());
        }
        vallen++;
        Vec3 van = position(), naar = plek(0, 0, 12);
        Z7Vfx.lijn(sl, van, naar, 7, tg(54), ROOD);
        praat("reus.val");
        Z6Vfx.cast(this, "reus_val", tg(54));
        staStil(tg(54));
        later(tg(46), () -> zetHouding(LIGT));
        later(tg(54), () -> {
            dreun(sl, plek(0, 0, 3), 5);
            dreun(sl, plek(0, 0, 8), 4);
            for (ServerPlayer p : strijders()) {
                if (inStrook(p.position(), van, naar, 3.5)) {
                    mech(p, 0.38, "reus_val");
                    duw(p, van, 0.8);
                }
            }
            zetPunten(sl);
            zeg(key("reus.nek"), ChatFormatting.GOLD);
        });
    }

    /** Getting up after the fall: a purple ring (jump over it). */
    public void schud(ServerLevel sl) {
        Vec3 c = position();
        Z7Vfx.donut(sl, c, 4, 11, tg(26), PAARS);
        later(tg(26), () -> {
            Z7Vfx.golf(sl, c, 11, LILA);
            sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.HOSTILE, 3f, 0.4f);
            for (ServerPlayer p : strijders()) {
                double q = vlak(p, c);
                if (q >= 4 && q <= 11 && p.onGround() && Math.abs(p.getY() - c.y) < 4) {
                    mech(p, 0.16, "reus_schud");
                }
            }
        });
    }

    /** "NUMMER TWEE!": this player's turn: be in the pink circle when the bell goes (dev/tests too). */
    public void beurt(ServerLevel sl, @Nullable ServerPlayer op) {
        List<ServerPlayer> l = strijders();
        ServerPlayer p = op != null ? op : l.isEmpty() ? null : l.get(getRandom().nextInt(l.size()));
        if (p == null) {
            return;
        }
        beurten++;
        double h = getRandom().nextDouble() * Math.PI * 2;
        Vec3 doel = voetVan(p.position().add(Math.cos(h) * 8, 0, Math.sin(h) * 8));
        Vec3 waar = opVloer(sl, new Vec3(doel.x, p.getY(), doel.z));
        Z6Vfx.veilig(sl, waar, 2.4, tg(80));
        Z6Vfx.zuil(sl, waar, 6, ROZE, tg(80));
        speel("roep");
        praat("reus.beurt", 2 + getRandom().nextInt(98), p.getDisplayName());
        p.sendOverlayMessage(Component.translatable(key("reus.beurt.jij")).withStyle(ChatFormatting.LIGHT_PURPLE));
        sl.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.5f, 1.2f);
        later(tg(80), () -> {
            if (!p.isAlive() || !zDoetMee(p)) {
                return;
            }
            sl.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2f, 0.8f);
            if (vlak(p, waar) <= 2.8) {
                p.sendOverlayMessage(Component.translatable(key("reus.beurt.goed")).withStyle(ChatFormatting.GREEN));
                olie.put(p.getUUID(), sl.getGameTime() + 20 * 40);   // (the queue hands out oil)
            } else {
                mech(p, 0.24, "reus_beurt");
                p.sendOverlayMessage(Component.translatable(key("reus.beurt.mis")).withStyle(ChatFormatting.RED));
            }
        });
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || houding() != STAAT) {
            return;
        }
        if (fase() >= 3 && valCd <= 0 && !gesmeerdFase) {
            val(sl, null);
            valCd = LIG_TICKS + 260;
            rustT = tg(54) + 20;
            laatsteAanval = "val";
        } else if (fase() == 2 && buigCd <= 0 && !gesmeerdFase) {
            buig(sl, null);
            buigCd = BUIG_TICKS + 220;
            rustT = tg(44) + 20;
            laatsteAanval = "buig";
        } else if (fase() >= 2 && beurtCd <= 0) {
            beurt(sl, null);
            beurtCd = 320;
            rustT = 30;
            laatsteAanval = "beurt";
        } else if (veegCd <= 0) {
            veeg(sl, null);
            veegCd = fase() >= 3 ? 150 : 190;
            rustT = tg(30) + 20;
            laatsteAanval = "veeg";
        } else if (stampCd <= 0) {
            ServerPlayer d = zDoel();
            boolean li = d == null || d.position().subtract(position()).dot(links()) > 0;
            stamp(sl, li);
            if (fase() >= 3) {   // then the other one
                later(tg(26), () -> {
                    if (houding() == STAAT) {
                        stamp(sl, !li);
                    }
                });
            }
            stampCd = 100;
            rustT = tg(32) + 12;
            laatsteAanval = "stamp";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.9, "reus_tik");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        stampCd--;
        veegCd--;
        buigCd--;
        valCd--;
        beurtCd--;
    }

    /** What must go on every tick while awake, also while he is stunned. */
    private void wakkerTick(ServerLevel sl) {
        houdingT++;
        if (soepel > 0) {
            soepel--;
        }
        List<Z3Doel> p = doelen(Z8BazenRegistry.SMEERPUNT.get());
        for (Z3Doel d : p) {
            d.zetPlek(puntPlek(d.nummer));
            d.kijk(yBodyRot);
        }
        if (fase() == 1 && !gesmeerdFase && p.isEmpty() && tickCount % 20 == 0 && houding() == STAAT) {
            zetPunten(sl);
        }
        for (var e : new ArrayList<>(kanWacht.entrySet())) {
            if (e.getValue() <= 1) {
                kanWacht.remove(e.getKey());
                zetDoel(sl, Z8BazenRegistry.OLIEKAN.get(), e.getKey(), 0, opVloer(sl, kanPlek(e.getKey())));
            } else {
                kanWacht.put(e.getKey(), e.getValue() - 1);
            }
        }
        if (tickCount % 10 == 0) {
            for (ServerPlayer q : strijders()) {
                if (heeftOlie(q)) {
                    sl.sendParticles(new DustParticleOptions(0x6A5A9A, 1f), q.getX(), q.getY() + 2.1, q.getZ(), 3, 0.15, 0.1, 0.15, 0);
                }
            }
        }
        boolean weer = houding() == BUIGT && houdingT >= BUIG_TICKS || houding() == LIGT && houdingT >= LIG_TICKS;
        boolean klaar = gesmeerdFase && soepel <= 40 && houding() != STAAT;
        if (weer || klaar) {
            boolean lag = houding() == LIGT;
            zetHouding(STAAT);
            ruim(Z8BazenRegistry.SMEERPUNT.get());
            speel("op");
            if (lag) {
                schud(sl);
            }
            if (!gesmeerdFase && ++kansen >= KANSEN) {   // (nobody gets stuck: the rust gives way)
                zeg(key("reus.vanzelf"), ChatFormatting.GOLD);
                for (int i : punten()) {
                    smeer(sl, i);
                }
            }
        }
        if (houding() != STAAT) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
    }

    // ---- the tick: the statue, the fight, the sitting Reus ------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {   // (the arena's y is the map's: stand on the ground)
            BlockPos g = Z8BazenPlekken.opDeGrond(sl, arena().centrum());
            setPos(g.getX() + 0.5, g.getY(), g.getZ() + 0.5);
            zetThuis(Vec3.atBottomCenterOf(g));
        }
        if (geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (houding() != ZIT) {
                zetHouding(ZIT);
            }
            long r = arenaId.isEmpty() ? -1 : Arenas.respawnOp(arenaId);
            if (plofTicks() > 200 && r >= 0 && sl.getGameTime() >= r) {
                praat("reus.staat_op");
                discard();   // he rusts: the statue stands there again
            }
            return;
        }
        if (wakker()) {
            wakkerTick(sl);
            return;
        }
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        ServerPlayer p = zitter != null && sl.getEntity(zitter) instanceof ServerPlayer s ? s : null;
        if (p == null || !(p.getVehicle() instanceof Z8Zit) || p.distanceTo(this) > 8) {
            zitter = null;
            toenT = 0;
        } else if (++toenT >= ZIT_WAKKER) {
            zitter = null;
            maakWakker(p);
        } else if (toenT % 10 == 0) {
            sl.playSound(null, blockPosition(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.HOSTILE, 2f, 0.6f + toenT / 60f);
        }
    }

    @Override
    protected int plofDuur() {
        return 20 * 60 * 25;   // he sits until he rusts (the arena's respawn), see tick
    }

    @Override
    public boolean isPickable() {
        return geplofd() ? !isRemoved() : super.isPickable();   // (sitting: you may sit on his knee)
    }

    /** The sitting Reus again after his chunk was away, while the statue's return is still to come. */
    public void zitNeer() {
        stilZitten = true;
        verslagen(null);
        zetHouding(ZIT);
    }

    @Override
    protected void opPlof() {
        zetHouding(ZIT);
        entityData.set(GESMEERD, 127);
        if (stilZitten || !(level() instanceof ServerLevel sl)) {
            return;
        }
        super.opPlof();
        praat("reus.zitten.1");
        dreun(sl, position(), 8);
        Set<UUID> gehad = new HashSet<>();   // the hill sways: every bunny (and everybody) hops a block
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16), e -> e != this && e.isAlive() && !(e instanceof Z3Doel))) {
            if (gehad.add(e.getUUID()) && e.onGround()) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.42, 0));
                e.hurtMarked = true;
            }
        }
        nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 60, () -> {
            if (!isRemoved()) {
                praat("reus.zitten.2");
            }
        });
        nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 160, () -> {
            if (!isRemoved() && verhaalZin() != null) {
                spreek(NA_REUS);
            }
        });
    }

    // ---- GeckoLib: the pose decides ---------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk"), slaap = RawAnimation.begin().thenLoop("slaap"),
                buigt = RawAnimation.begin().thenLoop("buigt"), ligt = RawAnimation.begin().thenLoop("ligt"), zit = RawAnimation.begin().thenLoop("zit");
        controllers.add(new AnimationController<RoestigeReus>("beweeg", 12, state -> state.setAndContinue(switch (houding()) {
            case SLAAPT -> slaap;
            case BUIGT -> buigt;
            case LIGT -> ligt;
            case ZIT -> zit;
            default -> state.isMoving() ? walk : idle;
        })));
        AnimationController<RoestigeReus> actie = new AnimationController<>("actie", 4, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }
}
