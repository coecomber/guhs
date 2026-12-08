package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11 "Het Keizerrijk", slice raid: the raid Het Hof van Nooitgenoeg (lv 99 advice, 1-10 players, 4 parts: De Wachtrij, De Loketzaal, De
 * Kale Kerker, De Troondeur; a copy far outside the map: {@link Z11RaidPlekken}). Entities {@code vr_zone11_raid_baas_camembert|mascarpone|
 * pecorino}, {@code vr_zone11_raid_grijper} and the things ({@code _ding}, {@code _vinger}); items: the Geefmandje's three gifts
 * ({@code vr_zone11_raid_koekje|sok|bloem}) and the Welgenoeg set; arenas {@code zone11raid:<baas>}; lang {@code vadsrijk.zone11raid.*}; the
 * quest action {@code zone11_raid:open}; dev command {@code /guhs vadsrijk zone11raid} ({@link Z11RaidCommando}). Called from VadsrijkFeature
 * ({@code register}, {@code payloads}) and {@code client.Z11RaidClient} from VadsrijkClient. Resources: tools/features/vadsrijk_zone11_raid.py;
 * the court: tools/vadsrijk/zone11/raid/hof_bouw.py; the models: .../modellen.py.
 */
public final class Z11RaidRegistry {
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

    public static final DeferredHolder<EntityType<?>, EntityType<Camembert>> CAMEMBERT = type("vr_zone11_raid_baas_camembert", Camembert::new, 1.2f, 2.1f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mascarpone>> MASCARPONE = type("vr_zone11_raid_baas_mascarpone", Mascarpone::new, 1.2f, 2.1f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Pecorino>> PECORINO = type("vr_zone11_raid_baas_pecorino", Pecorino::new, 1.3f, 5.2f, 4.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Grijper>> GRIJPER = type("vr_zone11_raid_grijper", Grijper::new, 0.9f, 3.6f, 3.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<HofDing>> DING = los("vr_zone11_raid_ding", HofDing::new, 1f, 1f, 8, 2);
    public static final DeferredHolder<EntityType<?>, EntityType<Vinger>> VINGER = los("vr_zone11_raid_vinger", Vinger::new, 0.9f, 2.4f, 10, 3);

    public static final List<DeferredItem<Item>> GAVEN = List.of(
            ITEMS.registerItem("vr_zone11_raid_koekje", p -> new Gaven.Item(p, Gaven.KOEKJE), () -> new Item.Properties().stacksTo(16)),
            ITEMS.registerItem("vr_zone11_raid_sok", p -> new Gaven.Item(p, Gaven.SOK), () -> new Item.Properties().stacksTo(16)),
            ITEMS.registerItem("vr_zone11_raid_bloem", p -> new Gaven.Item(p, Gaven.BLOEM), () -> new Item.Properties().stacksTo(16)));

    private Z11RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z11RaidLoot.SET_ITEMS.size();   // (the item holders exist before ITEMS is registered)
        StadsLeven.GEEN_LEVEN.add(v -> Z11RaidPlekken.in(v.x, v.y, v.z));   // no town life, no peaceful spawns in the court
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(Z11RaidRegistry::attributen);
        Z11RaidLoot.typen();
        arenas();
        haken();
        Z11RaidHeraut.init();
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_RAID, Z11Raid::actie);
        HofDing.gebruik = Z11Raid::gebruik;
        nl.juiced.guhs.world.TikWacht.post("Z11RaidRegistry", e -> Z11Raid.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(Z11RaidCommando::register);
        NeoForge.EVENT_BUS.addListener(Z11RaidRegistry::klik);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Raid.in(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z11Raid.uit(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z11RaidPayloads.register(registrar);
    }

    /** Giving: right mouse button with a gift (or a form, for Camembert) on a creature of the court or a teammate on a hook. */
    static void klik(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        Entity doel = e.getTarget();
        if (!(doel instanceof Z11RaidBaas) && !(doel instanceof ServerPlayer)) {
            return;
        }
        int gave = Gaven.inHand(p);
        boolean gedaan;
        if (doel instanceof Camembert) {
            gedaan = Z11Raid.geefAan(sl, p, gave, doel);
        } else {
            gedaan = gave >= 0 && Z11Raid.geefAan(sl, p, gave, doel);
        }
        if (gedaan) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static void attributen(EntityAttributeCreationEvent e) {
        for (var t : List.of(CAMEMBERT, MASCARPONE, PECORINO)) {
            e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1.2).build());
        }
        e.put(GRIJPER.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.STEP_HEIGHT, 1.2).build());
    }

    private static void arenas() {
        for (int h = 2; h <= Z11RaidPlekken.HALTES; h++) {
            int halte = h;
            int straal = h == 2 ? 21 : h == 3 ? 16 : 42, boven = h == 2 ? 16 : h == 3 ? 10 : 28;
            BlockPos deur = h == 3 ? Z11RaidPlekken.lokaal(new int[] {128, 0, 0}) : Z11RaidPlekken.landing(h);
            Arena a = new Arena(Z11Raid.arenaId(h), Z11RaidPlekken.midden(h), straal, deur, 5, Z11RaidPlekken.midden(h).above(boven - 3),
                    "vadsrijk.zone11raid." + Z11Raid.BAZEN[h], 3, boven);
            Arenas.registreer(a, sl -> Z11Raid.magSpawnen(halte) ? maak(sl, halte) : null);
        }
    }

    public static VadsrijkBaas maak(ServerLevel sl, int halte) {
        EntityType<? extends Z11RaidBaas> t = switch (halte) {
            case 2 -> CAMEMBERT.get();
            case 3 -> MASCARPONE.get();
            default -> PECORINO.get();
        };
        Z11RaidBaas b = t.create(sl, EntitySpawnReason.SPAWNER);
        if (b != null) {
            b.stelIn(Z11RaidBaas.LEVEL, Element.GEEN, false, Set.of());
            b.schaal(0);
        }
        return b;
    }

    private static void haken() {
        Flauwvallen.CHECKPOINT_KIEZER.add(Z11Raid::checkpoint);
        Haken.FLAUW.add(Z11Raid::flauw);
        KarakterRegistry.ZACHT_ALS.add(Z11Raid::zacht);
        Spelers.EXTRA_STATS.add(Z11RaidLoot::stats);
        Schade.VOOR_KLAP.add((k, n) -> {
            if (k.soort() != Schade.Soort.WAAR && k.bron() instanceof Player p && k.doel() instanceof VadsrijkBaas && Z11RaidLoot.stukken(p) >= 4) {
                n *= Z11RaidLoot.BAAS_FACTOR;
            }
            return n;
        });
        // the title Deurenopener (first clear): slice verhaal registers the zone's titles; this only when it is not there yet
        if (nl.juiced.guhs.feature.titels.Titels.van(Z11RaidLoot.TITEL) == null) {
            nl.juiced.guhs.feature.titels.Titels.registreer(new nl.juiced.guhs.feature.titels.Titels.Titel(Z11RaidLoot.TITEL, "gui.guhs.titels.naam." + Z11RaidLoot.TITEL,
                    net.minecraft.ChatFormatting.GOLD, "guhs:vr_zone11_raid_welgenoeg_helm", p -> Z11RaidLoot.heeftTitel(p)));
        }
    }
}
