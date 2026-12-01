package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.List;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.karakter.KarakterRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8 "Het Ridderrijk", slice raid: the raid De Rijdende Burcht (lv 80 advice, 1-10 players). Entities
 * {@code vr_z8raid_baas_stempel|streng|brie} + {@code vr_z8raid_*}, arenas {@code z8raid:<baas>}, lang {@code vadsrijk.z8raid.*}, the quest
 * action {@code z8_raid:open}, dev command {@code /guhs vadsrijk z8raid} ({@link Z8RaidCommando}). Resources:
 * tools/features/vadsrijk_z8raid.py; the castle: tools/vadsrijk/zone8/raid/burcht_rijdend.py; the models: .../modellen.py.
 */
public final class Z8RaidRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f, float w, float h, float oog) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(w, h).eyeHeight(oog).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> los(String id, EntityType.EntityFactory<T> f, float w, float h, int rate) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MISC).sized(w, h).clientTrackingRange(16).updateInterval(rate)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Stempel>> STEMPEL = type("vr_z8raid_baas_stempel", Stempel::new, 2.6f, 4.6f, 2.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Streng>> STRENG = type("vr_z8raid_baas_streng", Streng::new, 2.4f, 2.3f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Brie>> BRIE = type("vr_z8raid_baas_brie", Brie::new, 1.7f, 4.4f, 3.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<BurchtKnecht>> KNECHT = type("vr_z8raid_knecht", BurchtKnecht::new, 0.9f, 2.4f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDoel>> WIEL = type("vr_z8raid_wiel", RaidDoel::new, 5f, 9f, 4f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDoel>> HENDEL = type("vr_z8raid_hendel", RaidDoel::new, 1f, 2f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDoel>> LOPER = type("vr_z8raid_loper", RaidDoel::new, 0.8f, 2.2f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDoel>> KANON = type("vr_z8raid_kanon", RaidDoel::new, 1.8f, 1.8f, 1f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDoel>> RIDDER = type("vr_z8raid_ridder", RaidDoel::new, 1.2f, 1.9f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDoel>> SPRONG = type("vr_z8raid_sprong", RaidDoel::new, 1.6f, 3f, 2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Raidpaard>> PAARD = ENTITIES.register("vr_z8raid_paard",
            () -> EntityType.Builder.<Raidpaard>of(Raidpaard::new, MobCategory.MISC).sized(1.4f, 2.4f).eyeHeight(1.9f).noSummon().fireImmune().clientTrackingRange(10)
                    .updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_z8raid_paard"))));
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDecor>> DECOR = los("vr_z8raid_decor", RaidDecor::new, 2f, 3f, 200);

    private Z8RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z8RaidLoot.SET_ITEMS.size();   // (the item holders exist before ITEMS is registered)
        StadsLeven.GEEN_LEVEN.add(v -> Z8RaidPlekken.in(v.x, v.y, v.z));   // no town life, no peaceful spawns in the castle
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(Z8RaidRegistry::attributen);
        Z8RaidLoot.typen();
        arenas();
        haken();
        Z8RaidBouw.deuren();
        Z8RaidHeraut.init();
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_RAID, Z8Raid::actie);
        nl.juiced.guhs.world.TikWacht.post("Z8RaidRegistry", e -> Z8Raid.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(Z8RaidCommando::register);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8Raid.in(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8Raid.uit(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z8RaidPayloads.register(registrar);
    }

    private static void attributen(EntityAttributeCreationEvent e) {
        e.put(PAARD.get(), nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity.attributen().build());
        e.put(STEMPEL.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.STEP_HEIGHT, 1.2).build());
        for (var t : List.of(STRENG, BRIE)) {
            e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, t == STRENG ? 0.22 : 0.29).add(Attributes.STEP_HEIGHT, 1.2).build());
        }
        e.put(KNECHT.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.STEP_HEIGHT, 1.2).build());
        for (var t : List.of(WIEL, HENDEL, LOPER, KANON, RIDDER, SPRONG)) {
            e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        }
    }

    private static void arenas() {
        for (int h = 4; h <= Z8RaidPlekken.HALTES; h++) {
            int halte = h;
            Arena a = new Arena(Z8Raid.arenaId(h), Z8RaidPlekken.midden(h), Z8RaidPlekken.ARENA, Z8RaidPlekken.landing(h), 5,
                    Z8RaidPlekken.midden(h).above(8), "vadsrijk.z8raid." + Z8Raid.BAZEN[h], 2, h == Z8RaidPlekken.HALTES ? 18 : 11);
            Arenas.registreer(a, sl -> Z8Raid.magSpawnen(halte) ? maak(sl, halte) : null);
        }
    }

    public static VadsrijkBaas maak(ServerLevel sl, int halte) {
        EntityType<? extends Z8RaidBaas> t = switch (halte) {
            case 4 -> STEMPEL.get();
            case 5 -> STRENG.get();
            default -> BRIE.get();
        };
        Z8RaidBaas b = t.create(sl, EntitySpawnReason.SPAWNER);
        if (b != null) {
            b.stelIn(Z8RaidBaas.LEVEL, Element.GEEN, false, Set.of());
            b.schaal(0);
        }
        return b;
    }

    private static void haken() {
        Flauwvallen.CHECKPOINT_KIEZER.add(Z8Raid::checkpoint);
        Haken.FLAUW.add(Z8Raid::flauw);
        KarakterRegistry.ZACHT_ALS.add(Z8Raid::zacht);
        Spelers.EXTRA_STATS.add(Z8RaidLoot::stats);
        Schade.VOOR_KLAP.add((k, n) -> {
            if (k.soort() != Schade.Soort.WAAR && k.bron() instanceof Player p && k.doel() instanceof VadsrijkBaas && Z8RaidLoot.stukken(p) >= 4) {
                n *= Z8RaidLoot.BAAS_FACTOR;
            }
            return n;
        });
        Titels.registreer(new Titels.Titel("z8raid_blufdoorziener", "gui.guhs.titels.naam.z8raid_blufdoorziener", ChatFormatting.GOLD,
                "guhs:vr_z8raid_stempelreplica", p -> Z8RaidLoot.heeftTitel(p, "blufdoorziener")));
        Titels.registreer(new Titels.Titel("z8raid_ongedeukt", "gui.guhs.titels.naam.z8raid_ongedeukt", ChatFormatting.AQUA,
                "guhs:vr_z8raid_kaasmes", p -> Z8RaidLoot.heeftTitel(p, "ongedeukt")));
    }
}
