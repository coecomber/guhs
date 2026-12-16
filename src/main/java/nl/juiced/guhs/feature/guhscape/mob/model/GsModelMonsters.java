package nl.juiced.guhs.feature.guhscape.mob.model;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsters;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister;

/**
 * Guhscape golf 4, agent monsters (package {@code mob/model/}): every non-boss model of gevechtsdata.json as a monster. One line in
 * Features ({@link #register}) and FeaturesClient ({@code client.GsModelClient.init}). Resources: tools/features/guhscape_monsters.py.
 * <ul>
 *   <li>Entity types {@code guhs:gs_<model>} (all {@link GsModelMonster}; kip and wolf reuse golf 3's {@code gs_kip} / {@code gs_wolf}),
 *   plus {@code gs_stad_koe} / {@code gs_stad_schaap} ({@link GsStadDieren}).</li>
 *   <li>Every spawn id in {@link GsSpawnRegister} ({@link #maak}: one monster on that tile, home there).</li>
 *   <li>Monsters without a spawn point think in the game tick here ({@link #tickLos}); {@link #spawnpunt} makes a respawning spawn
 *   point of the framework ({@link GsMonsters#EXTRA}).</li>
 *   <li>{@code /guhs guhscape monster ...} ({@link GsModelCommando}) and the zoo ({@link GsDierentuin}).</li>
 * </ul>
 */
public final class GsModelMonsters {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    /** model -> its entity type (not kip / wolf: {@link GsModelData#EIGEN_TYPE}). */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<GsModelMonster>>> TYPES = new LinkedHashMap<>();

    public static final DeferredHolder<EntityType<?>, EntityType<GsStadDieren.Koe>> STAD_KOE = ENTITY_TYPES.register("gs_stad_koe",
            () -> EntityType.Builder.<GsStadDieren.Koe>of(GsStadDieren.Koe::new, MobCategory.CREATURE).sized(0.9f, 1.4f).eyeHeight(1.3f)
                    .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_stad_koe"))));
    public static final DeferredHolder<EntityType<?>, EntityType<GsStadDieren.Schaap>> STAD_SCHAAP = ENTITY_TYPES.register("gs_stad_schaap",
            () -> EntityType.Builder.<GsStadDieren.Schaap>of(GsStadDieren.Schaap::new, MobCategory.CREATURE).sized(0.9f, 1.3f).eyeHeight(1.1f)
                    .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_stad_schaap"))));

    static {
        for (GsModelData.Model m : GsModelData.modellen().values()) {
            if (GsModelData.EIGEN_TYPE.contains(m.id)) {
                continue;
            }
            String naam = "gs_" + m.id;
            TYPES.put(m.id, ENTITY_TYPES.register(naam, () -> EntityType.Builder.<GsModelMonster>of(GsModelMonster::new, MobCategory.MONSTER)
                    .sized(m.breedte, m.hoogte).eyeHeight(m.hoogte * 0.8f).clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(naam)))));
        }
    }

    private static final Set<GsModelMonster> LOS = ConcurrentHashMap.newKeySet();

    private GsModelMonsters() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            for (var t : TYPES.values()) {
                e.put(t.get(), GsModelMonster.attributen().build());
            }
            e.put(STAD_KOE.get(), Cow.createAttributes().build());
            e.put(STAD_SCHAAP.get(), Sheep.createAttributes().build());
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GsModelCommando.register(e));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> GsDierentuin.tick(e.getServer()));
        for (String id : GsModelData.spawnIds()) {
            GsSpawnRegister.registreer(id, (level, pos) -> maak(id, level, pos));
        }
    }

    // ---- types ------------------------------------------------------------------------------------------------------------------

    /** The entity type that wears this model. */
    @SuppressWarnings("unchecked")
    public static Supplier<? extends EntityType<? extends GsModelMonster>> typeVan(String model) {
        if (model.equals("kip")) {
            return GuhscapeFeature.KIP;
        }
        if (model.equals("wolf")) {
            return GsGevechtFeature.WOLF;
        }
        return TYPES.get(model);
    }

    /** GsMonsters.type hook: a data kind -> its entity type (null: an old golf 3 kind). */
    @Nullable
    public static Supplier<? extends EntityType<? extends Mob>> type(GsMonsterSoort s) {
        GsModelData.Variant v = GsModelData.vanSoort(s);
        return v == null ? null : typeVan(v.model.id);
    }

    /** GsMonsters.maak hook: a freshly made monster of a data kind gets its variant. */
    public static void naMaak(Mob m, GsMonsterSoort s) {
        GsModelData.Variant v = GsModelData.vanSoort(s);
        if (v != null && m instanceof GsModelMonster mm) {
            mm.zetVariant(v.opslagKey());
        }
    }

    // ---- making them ------------------------------------------------------------------------------------------------------------

    /** The spawn register's factory: one monster of this spawn id on (the ground of) this tile, its home. Null: unknown id. */
    @Nullable
    public static GsModelMonster maak(String spawnId, ServerLevel level, BlockPos pos) {
        GsModelData.Variant v = GsModelData.spawn(spawnId);
        return v == null ? null : maak(v, level, pos, false);
    }

    /** One monster of this variant; {@code tentoon}: the zoo's (stands still, faces south, never thinks). */
    public static GsModelMonster maak(GsModelData.Variant v, ServerLevel level, BlockPos pos, boolean tentoon) {
        GsModelMonster m = typeVan(v.model.id).get().create(level, EntitySpawnReason.EVENT);
        if (m == null) {
            return null;
        }
        m.zetVariant(v.opslagKey());
        m.tentoon = tentoon;
        zet(m, level, pos, tentoon);
        return m;
    }

    /** Puts a made monster on its tile (home there) and into the world. */
    public static void zet(GsModelMonster m, ServerLevel level, BlockPos pos, boolean tentoon) {
        BlockPos g = GsPad.grond(level, pos.getX(), pos.getY(), pos.getZ());
        BlockPos tile = g != null ? g : pos;
        Vec3 p = GsBeweging.stand(level, tile);
        float yaw = tentoon ? 0f : level.getRandom().nextFloat() * 360f;   // (the zoo: facing its walkway and the camera, south)
        m.snapTo(p.x, p.y, p.z, yaw, 0f);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
        m.gsBrein().thuis = tile;
        m.gsBrein().straal = m.gsBrein().soort.dwaalStraal();
        level.addFreshEntity(m);
        m.gsBrein().zetOp(tile);
    }

    /**
     * For the lader: a spawn point of the framework for this spawn id ({@code plekken.csv}: {@code monster,<id>,x,y,z,aantal;straal}):
     * it keeps {@code aantal} alive and brings one back {@code respawn} ticks after a death. False: unknown id.
     */
    public static boolean spawnpunt(String spawnId, BlockPos midden, int straal, int aantal) {
        GsModelData.Variant v = GsModelData.spawn(spawnId);
        if (v == null) {
            return false;
        }
        String id = "plek_" + v.spawnId + "@" + midden.toShortString();
        GsMonsters.EXTRA.removeIf(s -> s.id().equals(id));
        GsMonsters.EXTRA.add(new GsMonsters.Spawn(id, v.soort, midden, Math.max(0, straal), Math.max(1, aantal)));
        return true;
    }

    // ---- monsters without a spawn point ------------------------------------------------------------------------------------------

    /** From the entity's tick: a living monster without a spawn point (and not in the zoo) thinks in {@link #tickLos}. */
    static void meldLos(GsModelMonster m) {
        if (!m.tentoon && m.gsBrein().spawnId.isEmpty() && m.gsBrein().levend()) {
            LOS.add(m);
        }
    }

    /** GsMonsters.tick hook, once per game tick (phase 3): the loose monsters of this level think. */
    public static void tickLos(ServerLevel level, long nu) {
        for (Iterator<GsModelMonster> it = LOS.iterator(); it.hasNext();) {
            GsModelMonster m = it.next();
            if (m.isRemoved() || m.tentoon || !m.gsBrein().spawnId.isEmpty() || !m.gsBrein().levend()) {
                it.remove();
                continue;
            }
            if (m.level() == level) {
                m.gsBrein().tick(level, nu);
            }
        }
    }
}
