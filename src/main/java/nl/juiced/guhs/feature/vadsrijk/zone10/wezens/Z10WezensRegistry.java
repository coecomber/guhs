package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.RijkItem;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Loot;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Sets;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.BergWezens;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Persknechten;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Z10Wezen;

/**
 * Zone 10 "De Holle Berg" (lv 84-92), slice wezens (SPELEN10 1, 6, 11.4; Z10_IDS 9): 15 creatures ({@code guhs:vr_zone10_mob_*}: the eight of
 * the open mountain, the three more Persknecht kinds, and the small ones of the dungeon, the Bergeshart fight and the Rotsbok quest),
 * spawners {@code z10wezens:*} in the halls and galleries ({@code grot(minY, maxY)}), the gear and sets ({@link Z10Loot}, {@link Z10Sets}),
 * the five pets ({@link Z10Huisdieren}, action {@code zone10_huisdier:<id>}), the cast's own models ({@link Z10Figuren}) and the dev command
 * {@code /guhs vadsrijk zone10wezens}. Texts: tools/features/vadsrijk_zone10_wezens.py (lang {@code vadsrijk.zone10wezens.*}); models:
 * tools/features/zone10_modellen.py. The bosses: {@code zone10.bazen}.
 */
public final class Z10WezensRegistry {
    public static final String KEY = Z10Wezen.KEY;
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** Kind -> type (spawners, dev command, tests), in the order of {@code Z10Ids.WEZENS}. */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends VadsrijkMob>>> SOORTEN = new LinkedHashMap<>();

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String naam, EntityType.EntityFactory<T> f, float b, float h) {
        String id = "vr_zone10_mob_" + naam;
        DeferredHolder<EntityType<?>, EntityType<T>> d = ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f)
                .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
        SOORTEN.put(naam, d);
        return d;
    }

    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Grotvleermuis>> GROTVLEERMUIS = mob("grotvleermuis", BergWezens.Grotvleermuis::new, 0.9f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Kristalkruiper>> KRISTALKRUIPER = mob("kristalkruiper", BergWezens.Kristalkruiper::new, 1.2f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Stofmot>> STOFMOT = mob("stofmot", BergWezens.Stofmot::new, 1.2f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Boorkever>> BOORKEVER = mob("boorkever", BergWezens.Boorkever::new, 1.1f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Echootje>> ECHOOTJE = mob("echootje", BergWezens.Echootje::new, 0.8f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Rotsrol>> ROTSROL = mob("rotsrol", BergWezens.Rotsrol::new, 1.1f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Lavasalamander>> LAVASALAMANDER = mob("lavasalamander", BergWezens.Lavasalamander::new, 1.3f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Persknechten.Persknecht>> PERSKNECHT = mob("persknecht", Persknechten.Persknecht::new, 0.8f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Persknechten.Stoker>> STOKER = mob("persknecht_stoker", Persknechten.Stoker::new, 0.8f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Persknechten.Stempelaar>> STEMPELAAR = mob("persknecht_stempelaar", Persknechten.Stempelaar::new, 0.8f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Persknechten.Boorknecht>> BOORKNECHT = mob("boorknecht", Persknechten.Boorknecht::new, 0.8f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.Lichtmotje>> LICHTMOTJE = mob("lichtmotje", BergWezens.Lichtmotje::new, 0.5f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.GrauweDruppel>> GRAUWE_DRUPPEL = mob("grauwe_druppel", BergWezens.GrauweDruppel::new, 0.6f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.GrauwGruisje>> GRAUW_GRUISJE = mob("grauw_gruisje", BergWezens.GrauwGruisje::new, 0.6f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<BergWezens.OudeBok>> OUDE_BOK = mob("oude_bok", BergWezens.OudeBok::new, 1.1f, 2.0f);

    public static final Map<String, DeferredItem<Item>> ITEMS_PER_TYPE = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> WAPEN_ITEMS = new LinkedHashMap<>();

    static {
        Z10Loot.STUKKEN.forEach((id, slot) -> ITEMS_PER_TYPE.put(id, slot.harnas()
                ? ITEMS.registerItem("vr_zone10_mob_" + id, RijkItem::new, () -> KernRegistry.harnasEigenschappen(slot, "vr_zone10_mob_" + id))
                : ITEMS.registerItem("vr_zone10_mob_" + id, RijkItem::new, () -> new Item.Properties().stacksTo(1))));
        for (String w : Z10Loot.WAPENS) {
            WAPEN_ITEMS.put(w, ITEMS.registerItem("vr_zone10_" + w, RijkItem::new, () -> new Item.Properties().stacksTo(1)
                    .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)));
        }
    }

    private Z10WezensRegistry() {
    }

    private static AttributeSupplier attr(double snelheid, double knock) {
        return VadsrijkMob.basisAttributen().add(Attributes.MOVEMENT_SPEED, snelheid).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.KNOCKBACK_RESISTANCE, knock).add(Attributes.STEP_HEIGHT, 1.1).build();
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        Z10Figuren.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(GROTVLEERMUIS.get(), attr(0.3, 0.1));
            e.put(KRISTALKRUIPER.get(), attr(0.24, 0.7));
            e.put(STOFMOT.get(), attr(0.27, 0.1));
            e.put(BOORKEVER.get(), attr(0.26, 0.5));
            e.put(ECHOOTJE.get(), attr(0.27, 0.3));
            e.put(ROTSROL.get(), attr(0.25, 0.8));
            e.put(LAVASALAMANDER.get(), attr(0.23, 0.6));
            for (var t : java.util.List.of(PERSKNECHT, STOKER, STEMPELAAR, BOORKNECHT)) {
                e.put(t.get(), attr(0.27, 0.3));
            }
            e.put(LICHTMOTJE.get(), attr(0.3, 0.0));
            e.put(GRAUWE_DRUPPEL.get(), attr(0.16, 0.2));
            e.put(GRAUW_GRUISJE.get(), attr(0.3, 0.3));
            e.put(OUDE_BOK.get(), attr(0.27, 0.6));
        });
        Z10Loot.basisTypes();
        Z10Loot.tabellen();
        Z10Loot.haken();
        Spelers.EXTRA_STATS.add(Z10Sets::stats);
        Z10WezensSpawners.registreer();
        Z10Huisdieren.register();
        haken();
        NeoForge.EVENT_BUS.addListener(Z10WezensCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(WiebelPayload.TYPE, WiebelPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> WiebelPayload.zet(s)));
    }

    /**
     * Damage hooks: the Kristalkruiper's shield, the dizzy Rotsrol, AFGEKEURD, the set bonuses against bosses, Mijnkoning's "Eén, twee, hak"
     * and Persvilt against bosses; a friend's hug takes the stamp off.
     */
    private static void haken() {
        Schade.VOOR_KLAP.add((k, n) -> {
            LivingEntity doel = k.doel(), bron = k.bron();
            if (!(doel.level() instanceof ServerLevel sl) || k.soort() == Schade.Soort.WAAR) {
                return n;
            }
            if (doel instanceof Player pd && bron instanceof VadsrijkBaas) {
                n *= Z10Sets.bazenSchutFactor(pd);
            }
            if (!(bron instanceof Player p)) {
                return n;
            }
            if (doel instanceof BergWezens.Kristalkruiper kk && kk.voorSchild(bron)) {
                n *= BergWezens.Kristalkruiper.SCHILD;
                if (sl.getRandom().nextInt(3) == 0) {
                    Getallen.tekst(sl, doel.getX(), doel.getY() + doel.getBbHeight() + 0.4, doel.getZ(), Component.translatable(KEY + "schild"), 0.8f);
                }
            }
            if (doel instanceof BergWezens.Rotsrol r && r.duizelig()) {
                n *= BergWezens.Rotsrol.DUBBEL;
            }
            if (Persknechten.afgekeurd(p)) {
                n *= Persknechten.AFGEKEURD_FACTOR;
            }
            if (doel instanceof VadsrijkBaas) {
                n *= Z10Sets.bazenFactor(p);
            }
            if (p instanceof ServerPlayer sp && doel instanceof VadsrijkMob && Z10Sets.hak(sp)) {
                n *= Z10Sets.HAK;
                Getallen.tekst(sl, doel.getX(), doel.getY() + doel.getBbHeight() + 0.5, doel.getZ(), Component.translatable(KEY + "set.hak"), 0.9f);
            }
            return n;
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer wie && e.getTarget() instanceof ServerPlayer doel
                    && Persknechten.knuffel(wie, doel)) {
                e.setCanceled(true);
            }
        });
    }
}
