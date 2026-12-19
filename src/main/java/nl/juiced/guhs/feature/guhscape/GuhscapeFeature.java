package nl.juiced.guhs.feature.guhscape;

import java.util.function.Consumer;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.kern.GsCommando;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.RetroGuhpcBlock;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;

/**
 * Guhs 1.14 "Guhscape" (proof of concept, kern slice; see guhscape/CONTRACT_POC.md): an old-school point-and-click world in its own
 * dimension {@code guhs:guhscape}, reached through the retro guh-pc. Kern: the dimension and its rules, in/out with its own inventory,
 * the 0.6 s game tick with an action queue, click-to-walk on the tile grid, the camera, chopping trees, fighting chickens. The ui slice
 * registers its own parts through {@code GsUiFeature} (one line below this one in Features/FeaturesClient).
 * Resources: tools/features/guhscape_kern.py. Client: {@code client.GsKernClient}.
 */
public final class GuhscapeFeature {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);

    public static final DeferredBlock<RetroGuhpcBlock> RETRO_GUHPC = BLOCKS.registerBlock("retro_guhpc", RetroGuhpcBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.5f, 3f).sound(SoundType.STONE).noOcclusion());
    public static final DeferredItem<BlockItem> RETRO_GUHPC_ITEM = ITEMS.registerSimpleBlockItem(RETRO_GUHPC);

    public static final DeferredHolder<EntityType<?>, EntityType<GsKip>> KIP = ENTITY_TYPES.register("gs_kip",
            () -> EntityType.Builder.of(GsKip::new, MobCategory.CREATURE).sized(0.4f, 0.7f).eyeHeight(0.644f).clientTrackingRange(10)
                    .updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_kip"))));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GsSpelerData>> SPELER = ATTACHMENTS.register("gs_speler",
            () -> AttachmentType.serializable(GsSpelerData::new).copyOnDeath().build());

    /** The retro guh-pc in the Guhpixel shop (the price of a first speelkast). */
    public static final String WINKEL_ID = "retro_guhpc";
    public static final int PRIJS_PC = 250;

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(KIP.get(), GsKip.attributen().build()));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> GsCommando.register(event));
        GsKern.register();
        GsKoppeling.server();   // (integration: the hooks between kern and ui)
        nl.juiced.guhs.feature.guhscape.wereld.lader.GsWereldLader.register();   // (golf 4 lader: the world package, plekken register)
        // the way in for survival players: the retro guh-pc from the Guhpixel shop (user, design round 8)
        nl.juiced.guhs.feature.guhpixel.Winkel.aanbod(WINKEL_ID).groep("guhkade").icoon(() -> new ItemStack(RETRO_GUHPC_ITEM.get()))
                .naam(net.minecraft.network.chat.Component.translatable("block.guhs.retro_guhpc"))
                .uitleg(net.minecraft.network.chat.Component.translatable("gui.guhs.guhscape.winkel.uitleg"))
                .prijs(PRIJS_PC)
                .lever((speler, aanbod) -> nl.juiced.guhs.feature.guhpixel.Winkel.geef(speler, new ItemStack(RETRO_GUHPC_ITEM.get())))
                .registreer();
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsPayloads.register(registrar);
    }

    public static void creative(Consumer<ItemStack> output) {
        output.accept(new ItemStack(RETRO_GUHPC_ITEM.get()));
    }

    private GuhscapeFeature() {
    }
}
