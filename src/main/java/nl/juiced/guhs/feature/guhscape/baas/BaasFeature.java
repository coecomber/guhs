package nl.juiced.guhs.feature.guhscape.baas;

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
import nl.juiced.guhs.feature.guhscape.gevecht.GsEten;
import nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister;

/**
 * Guhscape golf 4, pakket baas (agent bazenA): Takkenkroon, Spierbal, Mosmoeke (+ her Stekjes) and Baron Bloedworst, each with the
 * user's GeckoLib model, the numbers of gevechtsdata.json and the mechanic of its notitie.md, in a practice arena built by code far
 * away in {@code guhs:guhscape} ({@code /guhs guhscape baas <id>}). One line in Features (register, payloads), FeaturesClient
 * ({@code client.BaasClient}), GsKlikken ({@code baas_*}) and GsInvoer (the menu lines). Resources:
 * {@code tools/features/guhscape_baas.py} (texts, item icons); the models are copies under {@code geckolib/.../entity/guhscape/}.
 */
public final class BaasFeature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    private static <T extends net.minecraft.world.entity.Entity> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f,
            float b, float h) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder.of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(12)
                .updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Takkenkroon>> TAKKENKROON = type("gs_takkenkroon", Takkenkroon::new, 1.95f, 3.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Spierbal>> SPIERBAL = type("gs_spierbal", Spierbal::new, 2.9f, 2.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mosmoeke>> MOSMOEKE = type("gs_mosmoeke", Mosmoeke::new, 2.9f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Stekje>> STEKJE = type("gs_stekje", Stekje::new, 0.6f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<BaronBloedworst>> BARON_BLOEDWORST = type("gs_baron_bloedworst", BaronBloedworst::new, 0.9f,
            1.8f);

    /** The items of the loot and the mechanics (all simple; the icons from guhscape_baas.py). */
    public static final String[] ITEM_IDS = {"gs_kei", "gs_reuzenknots", "gs_takkenkroontje", "gs_vogeltje", "gs_rauwe_biefstuk", "gs_zweetbandje",
            "gs_kampioensriem", "gs_mosbol", "gs_schorsstafknop", "gs_bloemenkransje", "gs_bloedworst", "gs_knoflookteen", "gs_vampiercape",
            "gs_houten_staak"};

    static {
        for (String id : ITEM_IDS) {
            boolean stapel = id.equals("gs_kei") || id.equals("gs_knoflookteen") || id.equals("gs_mosbol");
            ITEMS.registerSimpleItem(id, () -> new Item.Properties().stacksTo(stapel ? 64 : 1));
        }
    }

    private BaasFeature() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(TAKKENKROON.get(), GsBaas.attributen().build());
            e.put(SPIERBAL.get(), GsBaas.attributen().build());
            e.put(MOSMOEKE.get(), GsBaas.attributen().build());
            e.put(BARON_BLOEDWORST.get(), GsBaas.attributen().build());
            e.put(STEKJE.get(), Stekje.attributen().build());
        });
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(BaasFeature::setup));
        nl.juiced.guhs.world.TikWacht.post("GsBazen", e -> Bazen.serverTick(e.getServer()));
        GsSchade.FLAUW_PLEKKEN.add(Bazen::flauw);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> BaasCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getFrom() == GsKern.DIM) {
                BaasPayloads.stuur(p, BaasPayloads.Teller.UIT);
            }
        });
    }

    private static void setup() {
        int[] nul = new int[GsItemStats.AANTAL];
        GsEten.registreerEten("guhs:gs_bloedworst", 8, false);
        GsUitrusting.registreer("guhs:gs_takkenkroontje", GsItemStats.pantser(GsVak.HOOFD, nul, Map.of()));
        GsUitrusting.registreer("guhs:gs_zweetbandje", GsItemStats.pantser(GsVak.HOOFD, nul, Map.of()));
        GsUitrusting.registreer("guhs:gs_bloemenkransje", GsItemStats.pantser(GsVak.HOOFD, nul, Map.of()));
        GsUitrusting.registreer("guhs:gs_kampioensriem", GsItemStats.pantser(GsVak.LIJF, nul, Map.of()));
        GsUitrusting.registreer("guhs:gs_vampiercape", GsItemStats.pantser(GsVak.CAPE, nul, Map.of()));
        // the Reuzenknots: a giant's club (crush), Aanvallen 50
        GsUitrusting.registreer("guhs:gs_reuzenknots", GsItemStats.wapen(GsWapenSoort.KNOTS, GsItemStats.b(0, 0, 38, 0, 0, 0, 0, 0, 0, 0, 35, 0, 0, 0),
                Map.of(GsSkill.AANVALLEN, 50), false, null));
        // golf 4 samenvoeg: in the world these bosses keep their own arena at their csv place (WereldVak); the lader leaves them to us
        nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.ZELF.addAll(Bazen.SOORTEN.keySet());
        // the boss register of plekken.csv (lader): a boss on its own, not in an arena (lader's places take over later)
        for (Bazen.Soort s : Bazen.SOORTEN.values()) {
            GsSpawnRegister.registreer(s.id(), (level, pos) -> {
                GsBaas b = s.type().get().create(level, EntitySpawnReason.EVENT);
                if (b != null) {
                    b.zetOp(pos);
                }
                return b;
            });
        }
    }

    public static void payloads(PayloadRegistrar r) {
        BaasPayloads.register(r);
    }
}
