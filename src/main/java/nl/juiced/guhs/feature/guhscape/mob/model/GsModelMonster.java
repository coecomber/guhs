package nl.juiced.guhs.feature.guhscape.mob.model;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;

/**
 * Guhscape golf 4: THE data-driven monster. One class for every non-boss model: the entity type names the model
 * ({@code guhs:gs_<model>}), a synced key names the variant ({@link GsModelData.Variant}: texture, scale, hidden bones, stats,
 * attacks, aggression, leash, loot). The rules are the monster framework's ({@link GsMonsterBrein}); the look is
 * {@code client/GsModelRenderer}.
 * <ul>
 *   <li>Its body is an N x N square ({@link #gsGrootte} from the data, also even sizes): its tile is the square's west / north
 *   middle, the body stands in the middle of the square ({@link GsMonsterBrein#midden}).</li>
 *   <li>Animations: idle / loop / dood by state, every other animation of the model (attacks, geraakt, opstaan, ...) is triggered
 *   ({@link GsModelAnim}).</li>
 *   <li>Peaceful animals ({@link GsModelData#VREDIG}): not attackable, never hit back.</li>
 *   <li>{@link #tentoon}: the zoo's specimens stand still and never think.</li>
 *   <li>Subclasses (the golf 3 test monsters, the chicken) keep their own {@link GsMonsterSoort} (stats the game tests lean on) and
 *   only borrow a model's look ({@link #eigenUiterlijk}), until {@link #zetVariant} gives them a data variant.</li>
 * </ul>
 */
public class GsModelMonster extends PathfinderMob implements GsMonsterEntity, GeoEntity {
    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(GsModelMonster.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private String model;
    @Nullable
    private GsMonsterSoort eigen;
    @Nullable
    private GsMonsterBrein brein;
    /** The zoo: stands still, never thinks. */
    public boolean tentoon;

    public GsModelMonster(EntityType<? extends GsModelMonster> type, Level level) {
        this(type, level, modelVan(type), null);
    }

    protected GsModelMonster(EntityType<? extends GsModelMonster> type, Level level, String model, @Nullable GsMonsterSoort eigen) {
        super(type, level);
        this.model = model;
        this.eigen = eigen;
        this.brein = new GsMonsterBrein(this, soort());
        brein.midden = midden();
        setPersistenceRequired();
        refreshDimensions();
    }

    /** {@code guhs:gs_koe} -> {@code koe}. */
    static String modelVan(EntityType<?> type) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        String p = id == null ? "" : id.getPath();
        return p.startsWith("gs_") ? p.substring(3) : p;
    }

    public static AttributeSupplier.Builder attributen() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, "");
    }

    // ---- model and variant ----------------------------------------------------------------------------------------------------

    public String gsModel() {
        return model == null ? "" : model;
    }

    /** "" = its own (the class's soort, or the model's base), "basis" = the data's base, else a variant key. */
    public String gsVariantKey() {
        return entityData.get(VARIANT);
    }

    /** The look (and, unless it keeps its own soort, the fight) of this monster. */
    public GsModelData.Variant uiterlijk() {
        GsModelData.Model m = GsModelData.model(gsModel());
        if (m == null) {
            throw new IllegalStateException("Guhscape: unknown model " + model);
        }
        String k = gsVariantKey();
        if (k.isEmpty()) {
            return eigenUiterlijk(m);
        }
        GsModelData.Variant v = m.variant(k);
        return v != null ? v : m.standaard();
    }

    /** The look while it keeps its own soort (subclasses: the test monsters' chosen variant). */
    protected GsModelData.Variant eigenUiterlijk(GsModelData.Model m) {
        return m.standaard();
    }

    /** Bones hidden on top of the variant's (a subclass's own touch). */
    public java.util.Set<String> extraVerborgen() {
        return java.util.Set.of();
    }

    /** Its kind for the framework now. */
    public GsMonsterSoort soort() {
        if (gsVariantKey().isEmpty() && eigen != null) {
            return eigen;
        }
        return uiterlijk().soort;
    }

    /** A peaceful animal (no "Aanvallen", never hits back)? */
    public boolean vredig() {
        return !(gsVariantKey().isEmpty() && eigen != null) && uiterlijk().vredig;
    }

    /** Server: give it this data variant ("basis" = the base); also changes its fight to the data's. */
    public void zetVariant(String key) {
        entityData.set(VARIANT, key == null || key.isEmpty() ? "basis" : key);
        herlaad();
    }

    /** After a variant change: a new brain for the new soort (the old one's home kept), the size. */
    private void herlaad() {
        if (brein == null || model == null) {
            return;
        }
        GsMonsterSoort s = soort();
        if (brein.soort != s) {
            GsMonsterBrein oud = brein;
            brein = new GsMonsterBrein(this, s);
            brein.thuis = oud.thuis;
            brein.spawnId = oud.spawnId;
            brein.straal = oud.thuis != null ? oud.straal : s.dwaalStraal();
        }
        brein.midden = midden();
        refreshDimensions();
    }

    private double midden() {
        return gsGrootte() % 2 == 0 ? 0.5 : 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (VARIANT.equals(accessor)) {
            herlaad();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        GsModelData.Model m = model == null ? null : GsModelData.model(model);
        if (m == null || brein == null) {
            return super.getDefaultDimensions(pose);
        }
        return m.maat().scale(uiterlijk().schaal);
    }

    // ---- the framework ----------------------------------------------------------------------------------------------------------

    @Override
    public GsMonsterBrein gsBrein() {
        return brein;
    }

    @Override
    public int gsGrootte() {
        GsModelData.Model m = model == null ? null : GsModelData.model(model);
        return m == null ? 1 : m.grootte;
    }

    /** Melee spots: straight next to its N x N square (tiles {@code tile - (n-1)/2 .. tile + n/2}), never from a corner. */
    @Override
    public boolean gsMeleePlek(BlockPos t, BlockPos tile) {
        int n = gsGrootte(), lo = (n - 1) / 2, hi = n / 2;
        int x0 = tile.getX() - lo, x1 = tile.getX() + hi, z0 = tile.getZ() - lo, z1 = tile.getZ() + hi;
        boolean inX = t.getX() >= x0 && t.getX() <= x1, inZ = t.getZ() >= z0 && t.getZ() <= z1;
        return Math.abs(t.getY() - tile.getY()) <= 1 && (inX && (t.getZ() == z0 - 1 || t.getZ() == z1 + 1) || inZ && (t.getX() == x0 - 1 || t.getX() == x1 + 1));
    }

    /** Tiles to the nearest tile of its square (0 = on it). */
    @Override
    public int gsAfstand(BlockPos t, BlockPos tile) {
        int n = gsGrootte(), lo = (n - 1) / 2, hi = n / 2;
        int dx = Math.max(Math.max(tile.getX() - lo - t.getX(), t.getX() - tile.getX() - hi), 0);
        int dz = Math.max(Math.max(tile.getZ() - lo - t.getZ(), t.getZ() - tile.getZ() - hi), 0);
        return Math.max(dx, dz);
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return !vredig() && GsMonsterEntity.super.gsAanvalbaar(p);
    }

    @Override
    public boolean gsVechtTerug() {
        return !vredig();
    }

    @Override
    public void gsAanvalStart(GsMonsterSoort.Aanval a) {
        gsAanvalGeluid();
        if (uiterlijk().heeftAnim(a.anim())) {
            triggerAnim(GsModelAnim.ACTIE, a.anim());
        }
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int schade) {
        GsMonsterEntity.super.gsGeraakt(door, schade);
        if (schade > 0 && brein.levend() && uiterlijk().heeftAnim("geraakt")) {
            triggerAnim(GsModelAnim.ACTIE, "geraakt");
        }
    }

    @Override
    public SoundEvent gsAanvalSound() {
        return GsModelGeluid.aanval(gsModel());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return GsModelGeluid.geraakt(gsModel());
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GsModelGeluid.dood(gsModel());
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    // ---- vanilla switched off -----------------------------------------------------------------------------------------------------

    @Override
    protected void registerGoals() {
    }

    @Override
    public void tick() {
        super.tick();
        brein.serverTick();
        if (!level().isClientSide()) {
            if (tickCount == 3 && !tentoon && uiterlijk().heeftAnim("opstaan")) {
                triggerAnim(GsModelAnim.ACTIE, "opstaan");   // (skeletons and zombies crawl out of the ground)
            }
            GsModelMonsters.meldLos(this);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return 0;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    protected void tickDeath() {
        brein.tickDood();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("gs_variant", gsVariantKey());
        out.putBoolean("gs_tentoon", tentoon);
        brein.schrijf(out);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        String k = in.getStringOr("gs_variant", "");
        if (!k.isEmpty()) {
            zetVariant(k);
        }
        tentoon = in.getBooleanOr("gs_tentoon", false);
        brein.lees(in);
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        GsModelAnim.standaard(this, controllers, GsModelData.model(gsModel()));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
