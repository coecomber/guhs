package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.RijkItem;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.loot.Z9Loot;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.BoekWezens;

/**
 * Zone 9 "Het Opengeslagen Boek" (lv 79-86), slice wezens (VERHAAL9 6.2, Z9_IDS 7): 7 creatures ({@code guhs:vr_z9_mob_*}) + 6 named
 * leaders, spawners {@code z9wezens:*}, the gear (no sets, no craft core), 2 pets (action {@code z9_huisdier:<id>}; the always-on bonus
 * is a row in {@link AltijdBonus#TABEL}) and the dev command {@code /guhs vadsrijk z9wezens}. The field boss: {@code zone9.bazen}.
 */
public final class Z9WezensRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** Kind -> type (spawners, dev command, tests), in the order of {@link Z9Ids#WEZENS}. */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends VadsrijkMob>>> SOORTEN = new LinkedHashMap<>();

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String naam, EntityType.EntityFactory<T> f, float b, float h) {
        String id = "vr_z9_mob_" + naam;
        DeferredHolder<EntityType<?>, EntityType<T>> d = ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f)
                .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
        SOORTEN.put(naam, d);
        return d;
    }

    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Doornrank>> DOORNRANK = mob("doornrank", BoekWezens.Doornrank::new, 1.0f, 2.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Kabouter>> KABOUTER = mob("kabouter", BoekWezens.Kabouter::new, 1.0f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Slaapmutswolf>> SLAAPMUTSWOLF = mob("slaapmutswolf", BoekWezens.Slaapmutswolf::new, 1.0f, 1.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Inktvlek>> INKTVLEK = mob("inktvlek", BoekWezens.Inktvlek::new, 1.3f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Ezelsoor>> EZELSOOR = mob("ezelsoor", BoekWezens.Ezelsoor::new, 1.0f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Zetfoutje>> ZETFOUTJE = mob("zetfoutje", BoekWezens.Zetfoutje::new, 1.0f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<BoekWezens.Vouwvogel>> VOUWVOGEL = mob("vouwvogel", BoekWezens.Vouwvogel::new, 0.9f, 1.6f);

    public static final Map<String, DeferredItem<Item>> ITEMS_PER_TYPE = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> WAPEN_ITEMS = new LinkedHashMap<>();

    static {
        Z9Loot.STUKKEN.forEach((id, slot) -> ITEMS_PER_TYPE.put(id, slot.harnas()
                ? ITEMS.registerItem("vr_z9_mob_" + id, RijkItem::new, () -> KernRegistry.harnasEigenschappen(slot, "vr_z9_mob_" + id))
                : ITEMS.registerItem("vr_z9_mob_" + id, RijkItem::new, () -> new Item.Properties().stacksTo(1))));
        for (String w : Z9Loot.WAPENS) {
            WAPEN_ITEMS.put(w, ITEMS.registerItem("vr_z9_" + w, RijkItem::new, () -> new Item.Properties().stacksTo(1)
                    .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)));
        }
    }

    /** The 2 pets, both from quests/strips (the story slice calls the action). */
    public static final List<Huisdier> HUISDIEREN = List.of(pet("boekenwurmpje", 0.46f), pet("schaakpionnetje", 0.55f));

    private static Huisdier pet(String id, float schaal) {
        String pad = "vadsrijk/zone9/wezens/huisdier_" + id;
        return Huisdieren.registreer(new Huisdier(id, "guhs:vr_z9_huisdier_" + id, pad, "textures/" + pad + ".png", pad, schaal, null));
    }

    private Z9WezensRegistry() {
    }

    private static AttributeSupplier attr(double snelheid, double knock) {
        return VadsrijkMob.basisAttributen().add(Attributes.MOVEMENT_SPEED, snelheid).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.KNOCKBACK_RESISTANCE, knock).add(Attributes.STEP_HEIGHT, 1.1).build();
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(DOORNRANK.get(), attr(0.21, 0.8));
            e.put(KABOUTER.get(), attr(0.26, 0.3));
            e.put(SLAAPMUTSWOLF.get(), attr(0.25, 0.3));
            e.put(INKTVLEK.get(), attr(0.23, 0.7));
            e.put(EZELSOOR.get(), attr(0.28, 0.5));
            e.put(ZETFOUTJE.get(), attr(0.26, 0.2));
            e.put(VOUWVOGEL.get(), attr(0.29, 0.0));
        });
        Z9Loot.basisTypes();
        Z9Loot.tabellen();
        Z9Loot.haken();
        Z9WezensSpawners.registreer();
        // (rows of the one always-on table; part B may move them into AltijdBonus itself)
        AltijdBonus.TABEL.put("boekenwurmpje", new AltijdBonus.Bonus(AltijdBonus.Soort.STAT, 4, Stat.WIJSHEID));
        AltijdBonus.TABEL.put("schaakpionnetje", new AltijdBonus.Bonus(AltijdBonus.Soort.STAT, 7, Stat.VERDEDIGING));
        QuestMotor.ACTIES.put(Z9Ids.ACTIE_HUISDIER, (p, id) -> {
            if (HUISDIEREN.stream().noneMatch(h -> h.id().equals(id))) {
                org.slf4j.LoggerFactory.getLogger("guhs/z9wezens").warn("z9_huisdier: unknown pet {}", id);
                return;
            }
            Huisdieren.geef(p, id);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Voorlezen.vergeet(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(Z9WezensCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(VlekPayload.TYPE, VlekPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> VlekPayload.zet(s)));
        registrar.playToServer(AaiPayload.TYPE, AaiPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer p) {
                Voorlezen.klik(p);
            }
        }));
    }
}
