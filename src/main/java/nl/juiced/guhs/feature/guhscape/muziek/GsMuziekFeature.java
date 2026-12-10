package nl.juiced.guhs.feature.guhscape.muziek;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;

/**
 * Guhs 1.14 Guhscape, slice muziek: the area music of Oud-Guhland (guhscape/muziek/MUZIEK.md, MECHANIEK 15).
 * <ul>
 *   <li>{@link GsMuziekNummer}: the 7 tracks, streamed sound events {@code guhs:guhscape.muziek.<id>};</li>
 *   <li>{@link GsMuziekGebieden}: the music areas (rectangles, configurable);</li>
 *   <li>{@link GsMuziekServer} + {@link GsMuziekData}: unlocking per player (saved, synced, chat line);</li>
 *   <li>client ({@code client.GsMuziekClient}): plays with a crossfade, mutes the vanilla music in Guhscape, the login tune on the
 *   retro guh-pc's login screen, and the music list (a sub-panel of the Instellingen tab, through ui's {@code GsZijpaneelHaak}).</li>
 * </ul>
 * Resources: tools/features/guhscape_muziek.py (copies the OGGs, sounds.json, texts). Called from Features / FeaturesClient (one
 * line each, below ui's GsUiFeature lines).
 */
public final class GsMuziekFeature {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Guhs.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);

    public static final Map<GsMuziekNummer, DeferredHolder<SoundEvent, SoundEvent>> GELUID = new EnumMap<>(GsMuziekNummer.class);

    static {
        for (GsMuziekNummer n : GsMuziekNummer.values()) {
            GELUID.put(n, SOUNDS.register(n.geluid(), () -> SoundEvent.createVariableRangeEvent(Guhs.id(n.geluid()))));
        }
    }

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GsMuziekData>> DATA = ATTACHMENTS.register("gs_muziek",
            () -> AttachmentType.serializable(GsMuziekData::new).copyOnDeath().build());

    private GsMuziekFeature() {
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        ATTACHMENTS.register(modBus);
        GsMuziekServer.register();
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsMuziekPayloads.register(registrar);
    }

    /** Client only (FeaturesClient). */
    public static void client(IEventBus modBus) {
        nl.juiced.guhs.feature.guhscape.muziek.client.GsMuziekClient.init(modBus);
    }

    public static SoundEvent geluid(GsMuziekNummer n) {
        return GELUID.get(n).get();
    }
}
