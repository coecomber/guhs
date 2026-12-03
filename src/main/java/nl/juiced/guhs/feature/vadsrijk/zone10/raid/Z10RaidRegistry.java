package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.List;
import java.util.Set;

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
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10 "De Holle Berg", slice raid: the raid De Grote Pers (lv 90 advice, 1-10 players, 4 parts, Knus' cushions, a copy far outside the map:
 * {@link Z10RaidPlekken}). Entities {@code vr_zone10_raid_baas_knarsbeen|kwark|drukduim} (the raid forms; the NPC forms in the world are slice
 * verhaal's), {@code vr_zone10_raid_persknecht} and the things ({@code _ding}, {@code _pers}, {@code _kussen}, {@code _koker}); arenas
 * {@code zone10raid:<baas>}; lang {@code vadsrijk.zone10raid.*}; the quest action {@code zone10_raid:open}; dev command
 * {@code /guhs vadsrijk zone10raid} ({@link Z10RaidCommando}). Resources: tools/features/vadsrijk_zone10_raid.py; the Pers:
 * tools/vadsrijk/zone10/raid/pers_bouw.py; the models: .../modellen.py.
 */
public final class Z10RaidRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f, float w, float h, float oog) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(w, h).eyeHeight(oog).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> los(String id, EntityType.EntityFactory<T> f, float w, float h, int bereik, int rate) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MISC).sized(w, h).noSummon().fireImmune().clientTrackingRange(bereik).updateInterval(rate)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Knarsbeen>> KNARSBEEN = type("vr_zone10_raid_baas_knarsbeen", Knarsbeen::new, 1.1f, 3.4f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Kwark>> KWARK = type("vr_zone10_raid_baas_kwark", Kwark::new, 0.7f, 1.2f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Drukduim>> DRUKDUIM = type("vr_zone10_raid_baas_drukduim", Drukduim::new, 3.4f, 6.6f, 5.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Persknecht>> KNECHT = type("vr_zone10_raid_persknecht", Persknecht::new, 0.9f, 2.6f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<RaidDing>> DING = los("vr_zone10_raid_ding", RaidDing::new, 1f, 1f, 8, 2);
    public static final DeferredHolder<EntityType<?>, EntityType<Pers>> PERS = los("vr_zone10_raid_pers", Pers::new, 1f, 1f, 10, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<Kussen>> KUSSEN = los("vr_zone10_raid_kussen", Kussen::new, 1.5f, 0.5f, 8, 3);
    public static final DeferredHolder<EntityType<?>, EntityType<Buiskoker>> KOKER = los("vr_zone10_raid_koker", Buiskoker::new, 1f, 1f, 8, 1);

    public static final DeferredItem<Item> KUSSEN_ITEM = ITEMS.registerItem("vr_zone10_raid_kussen", Kussens.Item::new, () -> new Item.Properties().stacksTo(1));

    private Z10RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z10RaidLoot.SET_ITEMS.size();   // (the item holders exist before ITEMS is registered)
        StadsLeven.GEEN_LEVEN.add(v -> Z10RaidPlekken.in(v.x, v.y, v.z));   // no town life, no peaceful spawns in the Pers
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(Z10RaidRegistry::attributen);
        Z10RaidLoot.typen();
        arenas();
        haken();
        Z10RaidHeraut.init();
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_RAID, Z10Raid::actie);
        RaidDing.gebruik = Z10Raid::gebruik;
        Kussens.GELEGD.add(Z10Raid::gelegd);
        nl.juiced.guhs.world.TikWacht.post("Z10RaidRegistry", e -> Z10Raid.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(Z10RaidCommando::register);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z10Raid.in(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z10Raid.uit(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z10RaidPayloads.register(registrar);
    }

    private static void attributen(EntityAttributeCreationEvent e) {
        e.put(DRUKDUIM.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1.2).build());
        for (var t : List.of(KNARSBEEN, KWARK)) {
            e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.STEP_HEIGHT, 1.2).build());
        }
        e.put(KNECHT.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.STEP_HEIGHT, 1.2).build());
    }

    private static void arenas() {
        for (int h = 2; h <= Z10RaidPlekken.HALTES; h++) {
            int halte = h;
            int straal = h == 2 ? 36 : h == 3 ? 24 : 26, boven = h == 3 ? 18 : 17;
            Arena a = new Arena(Z10Raid.arenaId(h), Z10RaidPlekken.midden(h), straal, Z10RaidPlekken.landing(h), 5, Z10RaidPlekken.midden(h).above(9),
                    "vadsrijk.zone10raid." + Z10Raid.BAZEN[h], 3, boven);
            Arenas.registreer(a, sl -> Z10Raid.magSpawnen(halte) ? maak(sl, halte) : null);
        }
    }

    public static VadsrijkBaas maak(ServerLevel sl, int halte) {
        EntityType<? extends Z10RaidBaas> t = switch (halte) {
            case 2 -> KNARSBEEN.get();
            case 3 -> KWARK.get();
            default -> DRUKDUIM.get();
        };
        Z10RaidBaas b = t.create(sl, EntitySpawnReason.SPAWNER);
        if (b != null) {
            b.stelIn(Z10RaidBaas.LEVEL, Element.GEEN, false, Set.of());
            b.schaal(0);
        }
        return b;
    }

    private static void haken() {
        Flauwvallen.CHECKPOINT_KIEZER.add(Z10Raid::checkpoint);
        Haken.FLAUW.add(Z10Raid::flauw);
        KarakterRegistry.ZACHT_ALS.add(Z10Raid::zacht);
        Spelers.EXTRA_STATS.add(Z10RaidLoot::stats);
        Schade.VOOR_KLAP.add((k, n) -> {
            if (k.soort() != Schade.Soort.WAAR && k.bron() instanceof Player p && k.doel() instanceof VadsrijkBaas && Z10RaidLoot.stukken(p) >= 4) {
                n *= Z10RaidLoot.BAAS_FACTOR;
            }
            return n;
        });
        // the title Duimbreed (first clear): slice verhaal registers the zone's titles; this only when it is not there yet
        if (nl.juiced.guhs.feature.titels.Titels.van(Z10RaidLoot.TITEL) == null) {
            nl.juiced.guhs.feature.titels.Titels.registreer(new nl.juiced.guhs.feature.titels.Titels.Titel(Z10RaidLoot.TITEL, "gui.guhs.titels.naam." + Z10RaidLoot.TITEL,
                    net.minecraft.ChatFormatting.GOLD, "guhs:vr_zone10_raid_keizersring", p -> Z10RaidLoot.heeftTitel(p)));
        }
    }
}
