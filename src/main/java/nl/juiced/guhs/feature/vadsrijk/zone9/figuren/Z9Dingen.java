package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * Zone 9, slice figuren: the loose models the buildings of the tales leave to a model (Z9_ADDENDUM): one block
 * {@code vr_z9_ding_<id>[rotation=0..15,waterlogged]} each, nothing to bump into, nothing to click, no item; the block entity only draws
 * ({@code client.Z9DingRenderer}). rotation as a standing sign: 0 = its front looks south, 8 = north. Where they go:
 * tools/vadsrijk/zone9/dingen9_plek.py (for wereld9). Other slices that move such a thing themselves (the falling balls, the chess pieces)
 * use the same model files.
 */
public final class Z9Dingen {
    /** Reach round the block, bottom and top of the model (blocks), view distance (blocks), moves by itself. */
    public record Maat(float reikt, float onder, float boven, int zicht, boolean beweegt) {
    }

    public static final Map<String, Maat> SOORTEN = new LinkedHashMap<>();
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);
    public static final Map<String, DeferredBlock<Z9Ding>> BLOKKEN = new LinkedHashMap<>();
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Z9DingBlockEntity>> TYPE;

    static {
        Z9DingenMaten.vul();
        TYPE = BLOCK_ENTITIES.register("vr_z9_ding", () -> new BlockEntityType<>(Z9DingBlockEntity::new, BLOKKEN.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));
    }

    private Z9Dingen() {
    }

    static void soort(String id, float reikt, float onder, float boven, int zicht, boolean beweegt) {
        SOORTEN.put(id, new Maat(reikt, onder, boven, zicht, beweegt));
        BLOKKEN.put(id, BLOCKS.registerBlock("vr_z9_ding_" + id, p -> new Z9Ding(p, id), () -> BlockBehaviour.Properties.of().mapColor(MapColor.NONE).noCollision().noOcclusion()
                .instabreak().sound(SoundType.WOOL).noLootTable()));
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
