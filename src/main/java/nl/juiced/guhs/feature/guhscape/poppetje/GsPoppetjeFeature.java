package nl.juiced.guhs.feature.guhscape.poppetje;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;

/**
 * Guhscape (1.14), slice poppetje: inside {@code guhs:guhscape} every player is drawn as a guh (fur colour, ears, starter outfit;
 * cosmetic only), chosen in the "Maak je guh!" creator the first time you log in (and again with {@code /guhs guhscape poppetje}).
 * Called from Features / FeaturesClient (one line each). Texts: tools/features/guhscape_poppetje.py. See
 * guhscape/rapporten/RAPPORT_poppetje.md.
 */
public final class GsPoppetjeFeature {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GsPoppetjeData>> POPPETJE = ATTACHMENTS.register("gs_poppetje",
            () -> AttachmentType.serializable(GsPoppetjeData::new).copyOnDeath().build());

    private GsPoppetjeFeature() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        GsPoppetje.register();
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsPoppetjePayloads.register(registrar);
    }

    /** Client only (FeaturesClient). */
    public static void client(IEventBus modBus) {
        nl.juiced.guhs.feature.guhscape.poppetje.client.GsPoppetjeClient.init(modBus);
    }
}
