package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.world.TikWacht;

/**
 * Zone 11 "Het Keizerrijk", slice rijden: Ploegos, Pompdraisine (+ the draisine net: {@link Draisinenet}, {@link DraisineWagen},
 * {@link Z11Draisines}), Formulierenvlieger (A and B looks: {@link Z11Rijdieren}), Vahoegje 0.37 and the wing rule ({@link Vleugels},
 * {@code rijdier.Vahoegje#magVliegen}). Called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11RijdierenClient}
 * from VadsrijkClient. The mounts' entities and saddle items come from economie.EcoSpul's loop over the species. Lang prefix
 * {@code vadsrijk.zone11rijden.*}, TF module {@code tools/features/vadsrijk_zone11_rijden.py}, dev command {@code /guhs vadsrijk zone11rijden}.
 */
public final class Z11RijdierenRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<DraisineWagen>> WAGEN = ENTITY_TYPES.register("vr_zone11_draisinewagen",
            () -> EntityType.Builder.<DraisineWagen>of(DraisineWagen::new, MobCategory.MISC).sized(0.8f, 0.4f).noSummon().noSave().fireImmune()
                    .clientTrackingRange(10).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone11_draisinewagen"))));

    private Z11RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        Z11Rijdieren.registreer();
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_RIJDIER, Z11Rijdieren::actie);
        NpcRollen.koppelMet(Z11Ids.ACTIE_RIJDIER, Z11Rijdieren::actie);
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_DRAISINE, Z11Draisines::actie);
        NpcRollen.koppelMet(Z11Ids.ACTIE_DRAISINE, Z11Draisines::actie);
        NpcApi.MELD.add(Z11Rijdieren::meld);
        RijdierEntity.KLIK.add(Z11Draisines::klik);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Z11RijdierCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Draisines.uitgelogd(p);
                Z11Rijdieren.vergeet(p.getUUID());
                Z11Draisines.UIT.remove(p.getUUID());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Vleugels.bereken(p);
            }
        });
        TikWacht.post("Z11Rijden", e -> {
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl == null) {
                return;
            }
            for (ServerPlayer p : sl.players()) {
                Z11Rijdieren.tik(p);
            }
            if (e.getServer().getTickCount() % 40 == 23) {
                Z11Draisines.parkeer(sl);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
