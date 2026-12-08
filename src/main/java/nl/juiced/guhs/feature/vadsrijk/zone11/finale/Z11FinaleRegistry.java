package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Zone 11 "Het Keizerrijk", slice finale: the solo finale (a copy of the Lege Schaal per player far off the map: {@link Z11FinalePlekken},
 * {@link Z11FinaleKom}), De Grauwe Keizer-Mika ({@link Z11FinaleKeizer}), the scenes after the koek and in the world ({@link Z11FinaleScenes}),
 * the Keizer's head at the throne balcony and the kitten on Knuffelkamp ({@link Z11FinaleWereld}); Vahoegje's end form is in
 * {@code rijdier.VahoegjeGroei}. Entities {@code vr_zone11_finale_keizer} (the boss; the quest goal "opvrolijk"), {@code _poot} (a paw on the
 * floor), {@code _ding} (valves, hoses, mirrors, lanterns, warm spots, the Oog, the filling, the basket), {@code _figuur} (the Keizer in the
 * scenes, his head, the kitten, Vahoegje, Vahoegnir). Quest actions {@code zone11_finale:<start|opnieuw|vahoegje|scene:<id>>} and
 * {@code zone11_aftiteling}; lang {@code vadsrijk.zone11finale.*}; resources tools/features/vadsrijk_zone11_finale.py; dev command
 * {@code /guhs vadsrijk zone11finale}.
 */
public final class Z11FinaleRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Z11FinaleKeizer>> KEIZER = ENTITIES.register("vr_zone11_finale_keizer",
            () -> EntityType.Builder.<Z11FinaleKeizer>of(Z11FinaleKeizer::new, MobCategory.MONSTER).sized(13f, 11f).eyeHeight(8f).clientTrackingRange(16)
                    .fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone11_finale_keizer"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> POOT = ENTITIES.register("vr_zone11_finale_poot",
            () -> EntityType.Builder.<Z3Doel>of(Z3Doel::new, MobCategory.MISC).sized(5f, 1.6f).eyeHeight(1f).clientTrackingRange(12).noSummon().fireImmune()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone11_finale_poot"))));
    public static final DeferredHolder<EntityType<?>, EntityType<Z11FinaleDing>> DING = los("vr_zone11_finale_ding", Z11FinaleDing::new, 1f, 1f, 16, 2);
    public static final DeferredHolder<EntityType<?>, EntityType<Z11Figuur>> FIGUUR = los("vr_zone11_finale_figuur", Z11Figuur::new, 1f, 1f, 16, 2);

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> los(String id, EntityType.EntityFactory<T> f, float w, float h, int bereik, int rate) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MISC).sized(w, h).noSummon().fireImmune().clientTrackingRange(bereik)
                .updateInterval(rate).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private Z11FinaleRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(Z11FinaleRegistry::attributen);
        StadsLeven.GEEN_LEVEN.add(v -> Z11FinalePlekken.in(v.x, v.y, v.z));   // no town life, no peaceful spawns in the copies
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_FINALE, Z11Finale::actie);
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_AFTITELING, Z11FinaleScenes::aftiteling);
        Z11FinaleDing.gebruik = Z11Finale::gebruik;
        Flauwvallen.CHECKPOINT_KIEZER.add(Z11Finale::checkpoint);
        Haken.FLAUW.add(Z11Finale::flauw);
        nl.juiced.guhs.world.TikWacht.post("Z11FinaleRegistry", e -> {
            Z11Finale.tick(e.getServer());
            Z11FinaleScenes.tick(e.getServer());
            Z11FinaleWereld.tick(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener(Z11FinaleCommando::register);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Finale.uit(p);
                Z11FinaleScenes.LOOPT.remove(p.getUUID());
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z11FinalePayloads.register(registrar);
    }

    private static void attributen(EntityAttributeCreationEvent e) {
        e.put(KEIZER.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 140)
                .add(Attributes.MOVEMENT_SPEED, 0).build());
        e.put(POOT.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0).build());
    }
}
