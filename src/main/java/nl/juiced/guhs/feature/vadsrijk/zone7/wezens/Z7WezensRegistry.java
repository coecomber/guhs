package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.RijkItem;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Kristallen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Stoomwals;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Vonkenkoningin;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7Bazen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7BazenEffecten;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Z7BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Sets;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Automaten;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Dempers;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Vonken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis.SlakjeSleutel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis.SlakjeThuis;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis.Tandwielslakje;

/**
 * Het Vadsrijk zone 7 "Vadswatt" (lv 62-70), the combat slice WEZENS (VASTELAND_REVAMP Ronde 7/12/18; guhs_vw_tools/Z7_IDS.md "wezens"):
 * 14 creatures (4 Dempers, 4 Vonkwezens, 6 unruly automatons) + 5 area leaders, 2 field bosses (De Ontspoorde Stoomwals by day, De
 * Vonkenkoningin at night) with their mechanic objects, the loot (4 sets, 5 jewellery, 6 spec weapons, 2 crystals, 6 named boss items,
 * 2 trophies, Opwindveertjes), 8 pets (4 automatons, 4 town animals; the Tandwielslakje may go home: {@link SlakjeThuis}) and the dev
 * command {@code /guhs vadsrijk z7wezens ...}. Ids guhs:vr_z7_mob_* / vr_z7_baas_* / vr_z7_*, loot tables z7wezens:*, lang
 * vadsrijk.z7wezens.*, arenas z7wezens:*; quest actions {@code z7_huisdier:<id>} and {@code z7_veldbaas:<id>}.
 */
public final class Z7WezensRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> mob(String id, EntityType.EntityFactory<T> f, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(10)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> baas(String id, EntityType.EntityFactory<T> f, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    // De Dempers
    public static final DeferredHolder<EntityType<?>, EntityType<Dempers.DemperGewoon>> DEMPER = mob("vr_z7_mob_demper", Dempers.DemperGewoon::new, 0.7f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dempers.Toeteraar>> DEMPER_TOETERAAR = mob("vr_z7_mob_demper_toeteraar", Dempers.Toeteraar::new,
            0.7f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dempers.Rookguh>> DEMPER_ROOKGUH = mob("vr_z7_mob_demper_rookguh", Dempers.Rookguh::new, 0.7f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dempers.Posterplakker>> DEMPER_POSTERPLAKKER = mob("vr_z7_mob_demper_posterplakker",
            Dempers.Posterplakker::new, 0.7f, 1.7f);
    // De Vonkwezens
    public static final DeferredHolder<EntityType<?>, EntityType<Vonken.Vonkje>> VONKJE = mob("vr_z7_mob_vonkje", Vonken.Vonkje::new, 0.5f, 0.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Vonken.Vonkwezen>> VONKWEZEN = mob("vr_z7_mob_vonkwezen", Vonken.Vonkwezen::new, 0.9f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Vonken.Spoelvonk>> SPOELVONK = mob("vr_z7_mob_spoelvonk", Vonken.Spoelvonk::new, 0.8f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Vonken.Kopervonk>> KOPERVONK = mob("vr_z7_mob_kopervonk", Vonken.Kopervonk::new, 0.8f, 0.7f);
    // the unruly automatons
    public static final DeferredHolder<EntityType<?>, EntityType<Automaten.Poetser>> AUTOMAAT_POETSER = mob("vr_z7_mob_automaat_poetser", Automaten.Poetser::new,
            0.8f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Automaten.Bezorger>> AUTOMAAT_BEZORGER = mob("vr_z7_mob_automaat_bezorger",
            Automaten.Bezorger::new, 0.7f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Automaten.Oogster>> AUTOMAAT_OOGSTER = mob("vr_z7_mob_automaat_oogster", Automaten.Oogster::new,
            1.2f, 1.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Automaten.Boor>> AUTOMAAT_BOOR = mob("vr_z7_mob_automaat_boor", Automaten.Boor::new, 0.9f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Automaten.Wachter>> AUTOMAAT_WACHTER = mob("vr_z7_mob_automaat_wachter", Automaten.Wachter::new,
            0.9f, 2.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Automaten.Stoomkever>> STOOMKEVER = mob("vr_z7_mob_stoomkever", Automaten.Stoomkever::new,
            1.0f, 0.7f);
    // the field bosses + their mechanic objects
    public static final DeferredHolder<EntityType<?>, EntityType<Stoomwals>> STOOMWALS = baas("vr_z7_baas_stoomwals", Stoomwals::new, 3.4f, 3.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Vonkenkoningin>> VONKENKONINGIN = baas("vr_z7_baas_vonkenkoningin", Vonkenkoningin::new,
            1.4f, 3.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> STELKLEP = mob("vr_z7_baas_stelklep", Z3Doel::new, 1.0f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> TESLASPOEL = mob("vr_z7_baas_teslaspoel", Z3Doel::new, 1.2f, 3.0f);
    // the Tandwielslakje at home (survival)
    public static final DeferredHolder<EntityType<?>, EntityType<Tandwielslakje>> SLAKJE_THUIS = ENTITIES.register("tandwielslakje_thuis",
            () -> EntityType.Builder.<Tandwielslakje>of(Tandwielslakje::new, MobCategory.MISC).sized(0.5f, 0.45f).clientTrackingRange(8)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("tandwielslakje_thuis"))));

    /** Command name -> type (dev command, gametests). */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends VadsrijkMob>>> SOORTEN = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends VadsrijkMob>>> BAZEN = new LinkedHashMap<>();

    static {
        SOORTEN.put("demper", DEMPER);
        SOORTEN.put("demper_toeteraar", DEMPER_TOETERAAR);
        SOORTEN.put("demper_rookguh", DEMPER_ROOKGUH);
        SOORTEN.put("demper_posterplakker", DEMPER_POSTERPLAKKER);
        SOORTEN.put("vonkje", VONKJE);
        SOORTEN.put("vonkwezen", VONKWEZEN);
        SOORTEN.put("spoelvonk", SPOELVONK);
        SOORTEN.put("kopervonk", KOPERVONK);
        SOORTEN.put("automaat_poetser", AUTOMAAT_POETSER);
        SOORTEN.put("automaat_bezorger", AUTOMAAT_BEZORGER);
        SOORTEN.put("automaat_oogster", AUTOMAAT_OOGSTER);
        SOORTEN.put("automaat_boor", AUTOMAAT_BOOR);
        SOORTEN.put("automaat_wachter", AUTOMAAT_WACHTER);
        SOORTEN.put("stoomkever", STOOMKEVER);
        BAZEN.put("stoomwals", STOOMWALS);
        BAZEN.put("vonkenkoningin", VONKENKONINGIN);
    }

    public static final Map<String, DeferredItem<Item>> ITEMS_PER_TYPE = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> WAPEN_ITEMS = new LinkedHashMap<>();
    /** Opwindveertje: a wind-up spring from automatons and bosses (a material; the ambacht slice may use it). */
    public static final DeferredItem<Item> OPWINDVEERTJE = ITEMS.registerItem("vr_z7_opwindveertje", Item::new, () -> new Item.Properties().stacksTo(64));
    /** Het Opwindsleuteltje: the survival key of the Tandwielslakje at home. */
    public static final DeferredItem<Item> SLAKJE_SLEUTEL = ITEMS.registerItem("tandwielslakje_sleutel", SlakjeSleutel::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    static {
        Z7Loot.STUKKEN.forEach((id, slot) -> ITEMS_PER_TYPE.put(id, slot.harnas()
                ? ITEMS.registerItem("vr_z7_mob_" + id, RijkItem::new, () -> KernRegistry.harnasEigenschappen(slot, "vr_z7_mob_" + id))
                : ITEMS.registerItem("vr_z7_mob_" + id, RijkItem::new, () -> new Item.Properties().stacksTo(1))));
        for (String w : Z7Loot.WAPENS) {
            WAPEN_ITEMS.put(w, ITEMS.registerItem("vr_z7_" + w, RijkItem::new, () -> new Item.Properties().stacksTo(1)
                    .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)));
        }
        kristal(new Kristallen.Soort("kopergroen", Stat.VERDEDIGING_NEGEREN, 3, 0x6AC8A8, "vr_z7_kristal_kopergroen"));
        kristal(new Kristallen.Soort("vonkkwarts", Stat.AANVALSSNELHEID, 3, 0xFF8AD8, "vr_z7_kristal_vonkkwarts"));
        Z7BazenLoot.TROFEEEN.size();   // (initialises Z7BazenLoot: the named boss items register on ITEMS too)
    }

    private static void kristal(Kristallen.Soort s) {
        Kristallen.SOORTEN.put(s.id(), s);
        Kristallen.ITEM.put(s.id(), ITEMS.registerItem(s.itemId(), p -> new Kristallen.KristalItem(p, s.id()), () -> new Item.Properties().stacksTo(64)));
    }

    /** The 8 pets: 4 wind-up automatons (2 from the field bosses' first kill, 2 rare drops), 4 town animals (the story gives them). */
    public static final List<Huisdier> HUISDIEREN = List.of(
            pet("tandwielslakje", "guhs:vr_z7_baas_stoomwals"),
            pet("koperen_uiltje", "guhs:vr_z7_baas_vonkenkoningin"),
            pet("opwindmuisje", ""),
            pet("stoomkikker", ""),
            pet("dakduif", ""),
            pet("roetkatje", ""),
            pet("kanaaleend", ""),
            pet("schoorsteenrat", ""));

    private static Huisdier pet(String id, String baas) {
        return Huisdieren.registreer(new Huisdier(id, baas.isEmpty() ? "guhs:vr_z7_huisdier_" + id : baas, "vadsrijk/zone7/wezens/huisdier_" + id,
                "textures/vadsrijk/zone7/wezens/huisdier_" + id + ".png", "vadsrijk/zone7/wezens/huisdier", 0.6f,
                "textures/vadsrijk/zone7/wezens/huisdier_" + id + "_glowmask.png"));
    }

    public static boolean isPet(String id) {
        return HUISDIEREN.stream().anyMatch(h -> h.id().equals(id));
    }

    private Z7WezensRegistry() {
    }

    private static AttributeSupplier attr(double snelheid, double knock) {
        return VadsrijkMob.basisAttributen().add(Attributes.MOVEMENT_SPEED, snelheid).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.KNOCKBACK_RESISTANCE, knock).build();
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(DEMPER.get(), attr(0.28, 0.3));
            e.put(DEMPER_TOETERAAR.get(), attr(0.27, 0.2));
            e.put(DEMPER_ROOKGUH.get(), attr(0.29, 0.2));
            e.put(DEMPER_POSTERPLAKKER.get(), attr(0.28, 0.3));
            e.put(VONKJE.get(), attr(0.3, 0.0));
            e.put(VONKWEZEN.get(), attr(0.26, 0.2));
            e.put(SPOELVONK.get(), attr(0.24, 0.4));
            e.put(KOPERVONK.get(), attr(0.25, 0.4));
            e.put(AUTOMAAT_POETSER.get(), attr(0.27, 0.5));
            e.put(AUTOMAAT_BEZORGER.get(), attr(0.31, 0.3));
            e.put(AUTOMAAT_OOGSTER.get(), attr(0.22, 0.8));
            e.put(AUTOMAAT_BOOR.get(), attr(0.24, 0.7));
            e.put(AUTOMAAT_WACHTER.get(), attr(0.21, 0.9));
            e.put(STOOMKEVER.get(), attr(0.28, 0.6));
            for (var t : List.of(STOOMWALS, VONKENKONINGIN)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                        .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.2).build());
            }
            for (var t : List.of(STELKLEP, TESLASPOEL)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
            e.put(SLAKJE_THUIS.get(), Tandwielslakje.attributen());
        });
        Z7Loot.basisTypes();
        Z7BazenLoot.typen();
        Z7Loot.tabellen();
        Z7Loot.haken();
        Spelers.EXTRA_STATS.add(Z7Sets::stats);
        Z7WezensSpawners.registreer();
        Z7Bazen.registreer();
        Z7BazenEffecten.register();
        SlakjeThuis.register();
        nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus.register();   // ronde 19: every pet's always-on bonus
        haken();
        acties();
        // the silent streets: small non-town areas in the town, in front of the world slice's areas (it adds them at the same event)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (ServerAboutToStartEvent e) -> Z7WezensPlekken.straatGebieden());
        NeoForge.EVENT_BUS.addListener(Z7WezensCommando::register);
    }

    /** The quest actions of the contract (guhs_vw_tools/Z7_CONTRACT.md). */
    static void acties() {
        QuestMotor.ACTIES.put("z7_huisdier", (p, id) -> {
            if (!isPet(id)) {
                org.slf4j.LoggerFactory.getLogger("guhs/z7wezens").warn("z7_huisdier: unknown pet {}", id);
                return;
            }
            Huisdieren.geef(p, id);
        });
        QuestMotor.ACTIES.put("z7_veldbaas", (p, id) -> Z7Bazen.start(p, id));
    }

    /** Damage hooks: the set bonuses against bosses and Centralewacht's Stoomdruk. */
    private static void haken() {
        Schade.VOOR_KLAP.add((k, n) -> {
            LivingEntity doel = k.doel(), bron = k.bron();
            if (!(doel.level() instanceof ServerLevel sl) || k.soort() == Schade.Soort.WAAR) {
                return n;
            }
            if (bron instanceof Player p && doel instanceof VadsrijkBaas) {
                n *= Z7Sets.bazenFactor(p);
            }
            if (bron instanceof ServerPlayer p && doel instanceof VadsrijkMob && Z7Sets.stoomdruk(p)) {
                n *= Z7Sets.STOOMDRUK;
                Getallen.tekst(sl, doel.getX(), doel.getY() + doel.getBbHeight() + 0.5, doel.getZ(), Component.translatable("vadsrijk.z7wezens.set.stoomdruk"), 0.9f);
            }
            return n;
        });
    }
}
