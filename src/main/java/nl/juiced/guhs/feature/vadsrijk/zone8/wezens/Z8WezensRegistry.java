package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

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
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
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
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.RijkItem;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot.Z8Loot;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot.Z8Sets;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Dieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Knechten;

/**
 * Zone 8 "Het Ridderrijk" (lv 74-82), slice wezens (VERHAAL 13b, Z8_IDS 7): 10 creatures ({@code guhs:vr_z8_mob_*}) + 8 named area leaders,
 * spawners {@code z8wezens:*}, the gear (3 class sets, the Toernooi and Kroonwacht sets, 5 jewellery, 6 weapons), 5 pets (the quests give
 * them: action {@code z8_huisdier:<id>}) and the dev command {@code /guhs vadsrijk z8wezens}. The looks of the leaders and the Orde van
 * de Mol are client only ({@code client.Z8NpcRenderer}).
 */
public final class Z8WezensRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** Kind -> type (spawners, dev command, tests), in the order of VERHAAL 13b. */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends VadsrijkMob>>> SOORTEN = new LinkedHashMap<>();

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String naam, EntityType.EntityFactory<T> f, float b, float h) {
        String id = "vr_z8_mob_" + naam;
        DeferredHolder<EntityType<?>, EntityType<T>> d = ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f)
                .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
        SOORTEN.put(naam, d);
        return d;
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Dieren.Bokje>> BOKJE = mob("bokje", Dieren.Bokje::new, 0.9f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dieren.Stekelvark>> STEKELVARK = mob("stekelvark", Dieren.Stekelvark::new, 0.9f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dieren.Everzwijn>> EVERZWIJN = mob("everzwijn", Dieren.Everzwijn::new, 1.1f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dieren.Meeuw>> MEEUW = mob("meeuw", Dieren.Meeuw::new, 0.8f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dieren.Mol>> MOL = mob("mol", Dieren.Mol::new, 1.0f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Knechten.Piekenier>> PIEKENIER = mob("piekenier", Knechten.Piekenier::new, 0.9f, 2.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Knechten.Schilddrager>> SCHILDDRAGER = mob("schilddrager", Knechten.Schilddrager::new, 1.1f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Knechten.Plopschutter>> PLOPSCHUTTER = mob("plopschutter", Knechten.Plopschutter::new, 0.9f, 2.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Knechten.Trommelaar>> TROMMELAAR = mob("trommelaar", Knechten.Trommelaar::new, 0.9f, 2.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dieren.Harnasje>> HARNASJE = mob("harnasje", Dieren.Harnasje::new, 0.9f, 2.1f);

    public static final Map<String, DeferredItem<Item>> ITEMS_PER_TYPE = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> WAPEN_ITEMS = new LinkedHashMap<>();

    static {
        Z8Loot.STUKKEN.forEach((id, slot) -> ITEMS_PER_TYPE.put(id, slot.harnas()
                ? ITEMS.registerItem("vr_z8_mob_" + id, RijkItem::new, () -> KernRegistry.harnasEigenschappen(slot, "vr_z8_mob_" + id))
                : ITEMS.registerItem("vr_z8_mob_" + id, RijkItem::new, () -> new Item.Properties().stacksTo(1))));
        for (String w : Z8Loot.WAPENS) {
            WAPEN_ITEMS.put(w, ITEMS.registerItem("vr_z8_" + w, RijkItem::new, () -> new Item.Properties().stacksTo(1)
                    .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)));
        }
    }

    /** The 5 pets, all from quests (nl_schild2, he3, zn3, be3, da4). */
    public static final List<Huisdier> HUISDIEREN = List.of(pet("schildknaapje", 0.62f, false), pet("zwaankuiken", 0.62f, false), pet("berenwelpje", 0.62f, false),
            pet("hertenkalfje", 0.58f, true), pet("dassenjong", 0.6f, false));

    private static Huisdier pet(String id, float schaal, boolean gloed) {
        String pad = "vadsrijk/zone8/wezens/huisdier_" + id;
        return Huisdieren.registreer(new Huisdier(id, "guhs:vr_z8_huisdier_" + id, pad, "textures/" + pad + ".png", pad, schaal,
                gloed ? "textures/" + pad + "_glowmask.png" : null));
    }

    public static boolean isPet(String id) {
        return HUISDIEREN.stream().anyMatch(h -> h.id().equals(id));
    }

    private Z8WezensRegistry() {
    }

    private static AttributeSupplier attr(double snelheid, double knock) {
        return VadsrijkMob.basisAttributen().add(Attributes.MOVEMENT_SPEED, snelheid).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.KNOCKBACK_RESISTANCE, knock).build();
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(BOKJE.get(), attr(0.29, 0.2));
            e.put(STEKELVARK.get(), attr(0.25, 0.5));
            e.put(EVERZWIJN.get(), attr(0.26, 0.6));
            e.put(MEEUW.get(), attr(0.3, 0.1));
            e.put(MOL.get(), attr(0.24, 0.4));
            e.put(PIEKENIER.get(), attr(0.27, 0.3));
            e.put(SCHILDDRAGER.get(), attr(0.24, 0.7));
            e.put(PLOPSCHUTTER.get(), attr(0.27, 0.2));
            e.put(TROMMELAAR.get(), attr(0.25, 0.3));
            e.put(HARNASJE.get(), attr(0.26, 0.5));
        });
        Z8Loot.basisTypes();
        Z8Loot.tabellen();
        Z8Loot.haken();
        Spelers.EXTRA_STATS.add(Z8Sets::stats);
        Z8WezensSpawners.registreer();
        haken();
        QuestMotor.ACTIES.put("z8_huisdier", (p, id) -> {
            if (!isPet(id)) {
                org.slf4j.LoggerFactory.getLogger("guhs/z8wezens").warn("z8_huisdier: unknown pet {}", id);
                return;
            }
            Huisdieren.geef(p, id);
        });
        NeoForge.EVENT_BUS.addListener(Z8WezensCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    /** Damage hooks: the Schilddrager's shield, the set bonuses against bosses and Kroonwacht's "Na u". */
    private static void haken() {
        Schade.VOOR_KLAP.add((k, n) -> {
            LivingEntity doel = k.doel(), bron = k.bron();
            if (!(doel.level() instanceof ServerLevel sl) || k.soort() == Schade.Soort.WAAR || !(bron instanceof Player p)) {
                return n;
            }
            if (doel instanceof Knechten.Schilddrager s && s.achterSchild(bron)) {
                n *= Knechten.Schilddrager.SCHILD;
                s.geblokt(sl);
            }
            if (doel instanceof VadsrijkBaas) {
                n *= Z8Sets.bazenFactor(p);
            }
            if (p instanceof ServerPlayer sp && doel instanceof VadsrijkMob && Z8Sets.naU(sp)) {
                n *= Z8Sets.NA_U;
                Getallen.tekst(sl, doel.getX(), doel.getY() + doel.getBbHeight() + 0.5, doel.getZ(), Component.translatable("vadsrijk.z8wezens.set.na_u"), 0.9f);
            }
            return n;
        });
    }
}
