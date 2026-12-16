package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister;

/**
 * Guhscape golf 4, pakket baas3 (agent bazenC): de Mijnworm, Roetsnoet (the draak model, texture {@code draak_roetsnoet}) and Prutsel
 * (the demon model, texture {@code demon_prutsel}), each with the user's GeckoLib model, the numbers of gevechtsdata.json and the
 * mechanic of its notitie.md, in a practice arena built by code far away in {@code guhs:guhscape} ({@code /guhs guhscape baas <id>}).
 * The framework is a copy of bazenA's {@code baas} under own names ({@link GsBaas3}, {@link Bazen3}, ...) with its own payload
 * {@code gs_baas3_teller}. One line in Features (register, payloads), FeaturesClient ({@code client.Baas3Client}), GsKlikken
 * ({@code baas3_verban}) and GsInvoer (the menu line). Resources: {@code tools/features/guhscape_baas3.py} (texts, item icons); the
 * models are unchanged copies under {@code geckolib/.../entity/guhscape/}.
 */
public final class Baas3Feature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    private static <T extends net.minecraft.world.entity.Entity> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f,
            float b, float h) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(12)
                .updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Mijnworm>> MIJNWORM = type("gs_mijnworm", Mijnworm::new, 3.9f, 5.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Roetsnoet>> ROETSNOET = type("gs_roetsnoet", Roetsnoet::new, 3.9f, 3.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Prutsel>> PRUTSEL = type("gs_prutsel", Prutsel::new, 1.9f, 2.4f);

    /** The items of the loot and the mechanics (all simple; the icons from guhscape_baas3.py). */
    public static final String[] ITEM_IDS = {"gs_gloeisteen", "gs_mijnhelm", "gs_wormpje", "gs_geblakerde_schub", "gs_prutsels_hoorntje",
            "gs_zilveren_zwaard"};

    static {
        for (String id : ITEM_IDS) {
            ITEMS.registerSimpleItem(id, () -> new Item.Properties().stacksTo(id.equals("gs_gloeisteen") ? 64 : 1));
        }
    }

    private Baas3Feature() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(MIJNWORM.get(), GsBaas3.attributen().build());
            e.put(ROETSNOET.get(), GsBaas3.attributen().build());
            e.put(PRUTSEL.get(), GsBaas3.attributen().build());
        });
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Baas3Feature::setup));
        nl.juiced.guhs.world.TikWacht.post("GsBazen3", e -> Bazen3.serverTick(e.getServer()));
        GsSchade.FLAUW_PLEKKEN.add(Bazen3::flauw);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Baas3Commando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getFrom() == GsKern.DIM) {
                Baas3Payloads.stuur(p, Baas3Payloads.Teller.UIT);
            }
        });
    }

    private static void setup() {
        int[] nul = new int[GsItemStats.AANTAL];
        GsUitrusting.registreer("guhs:gs_mijnhelm", GsItemStats.pantser(GsVak.HOOFD, nul, Map.of()));
        GsUitrusting.registreer("guhs:gs_prutsels_hoorntje", GsItemStats.pantser(GsVak.HOOFD, nul, Map.of()));
        // the silver sword: an iron-like sword without requirements; on Prutsel every hit counts twice (Prutsel.gsGeraakt)
        GsUitrusting.registreer("guhs:gs_zilveren_zwaard", GsItemStats.wapen(GsWapenSoort.ZWAARD, GsItemStats.b(6, 5, -2, 0, 0, 0, 3, 2, 0, 0, 7, 0, 0, 0),
                Map.of(), false, null));
        // golf 4 samenvoeg: in the world these bosses keep their own arena at their csv place (WereldVak); the lader leaves them to us
        nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.ZELF.addAll(Bazen3.PLEK_IDS.keySet());
        // the boss register of plekken.csv (lader): a boss on its own at that place, not in an arena (lader's places take over later)
        for (Map.Entry<String, String> e : Bazen3.PLEK_IDS.entrySet()) {
            Bazen3.Soort s = Bazen3.SOORTEN.get(e.getValue());
            GsSpawnRegister.registreer(e.getKey(), (level, pos) -> {
                GsBaas3 b = s.type().get().create(level, EntitySpawnReason.EVENT);
                if (b != null) {
                    b.zetOp(pos);
                }
                return b;
            });
        }
    }

    public static void payloads(PayloadRegistrar r) {
        Baas3Payloads.register(r);
    }
}
