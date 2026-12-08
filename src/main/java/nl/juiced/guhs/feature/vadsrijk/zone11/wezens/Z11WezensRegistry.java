package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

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
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vaardigheden;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.RijkItem;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.bazen.Z11BazenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestjes;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11VoerPayload;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Loot;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Sets;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Mikas;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Uitgeholden;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * Zone 11 "Het Keizerrijk" (lv 92-100), slice wezens (SPELEN11 1, 2, 3, 7; Z11_IDS 8): the seven Uitgeholden (fill meter) and five Mika kinds
 * ({@code guhs:vr_zone11_mob_*}), the non-enemies ({@code guhs:vr_zone11_figuur_*}: holle guh, caged guh, skinny Blub, skinny mouse; Z11Beestjes),
 * spawners per area that only count players who did not free that land ({@link Z11WezensSpawners}), the gear and sets ({@link Z11Loot},
 * {@link Z11Sets}), the Geefmandje ({@link Z11Geefmandje}, action {@code zone11_geefmand:vul}), the five pets ({@link Z11Huisdieren}, action
 * {@code zone11_huisdier:<id>}), the cast's own models ({@link Z11Figuren}), the field bosses ({@link Z11BazenRegistry}) and the dev command
 * {@code /guhs vadsrijk zone11wezens}. Texts: tools/features/vadsrijk_zone11_wezens.py; models: tools/features/zone11_modellen.py.
 */
public final class Z11WezensRegistry {
    public static final String KEY = Z11Wezen.KEY;
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** Kind -> type, in the order of {@code Z11Ids.WEZENS} then {@code Z11Ids.MIKAS}. */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends VadsrijkMob>>> SOORTEN = new LinkedHashMap<>();
    /** The non-enemies, in the order of {@code Z11Ids.MAGER}. */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Z11Beestje>>> FIGUUR_TYPES = new LinkedHashMap<>();

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String naam, EntityType.EntityFactory<T> f, float b, float h) {
        String id = "vr_zone11_mob_" + naam;
        DeferredHolder<EntityType<?>, EntityType<T>> d = ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f)
                .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
        SOORTEN.put(naam, d);
        return d;
    }

    private static DeferredHolder<EntityType<?>, EntityType<Z11Beestje>> figuur(String naam, float b, float h) {
        String id = "vr_zone11_figuur_" + naam;
        DeferredHolder<EntityType<?>, EntityType<Z11Beestje>> d = ENTITIES.register(id, () -> EntityType.Builder.<Z11Beestje>of((t, l) -> new Z11Beestje(t, l, naam),
                MobCategory.MISC).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(8).noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
        FIGUUR_TYPES.put(naam, d);
        return d;
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.Holschaap>> HOLSCHAAP = mob("holschaap", Uitgeholden.Holschaap::new, 1.1f, 1.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.Leegkraai>> LEEGKRAAI = mob("leegkraai", Uitgeholden.Leegkraai::new, 0.8f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.Pijpslang>> PIJPSLANG = mob("pijpslang", Uitgeholden.Pijpslang::new, 1.0f, 0.9f);
    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.Pluisspook>> PLUISSPOOK = mob("pluisspook", Uitgeholden.Pluisspook::new, 1.0f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.Posterschim>> POSTERSCHIM = mob("posterschim", Uitgeholden.Posterschim::new, 0.9f, 1.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.Holhond>> HOLHOND = mob("holhond", Uitgeholden.Holhond::new, 1.0f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Uitgeholden.HolleWachter>> HOLLE_WACHTER = mob("holle_wachter", Uitgeholden.HolleWachter::new, 1.6f, 3.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mikas.Dorpsteller>> DORPSTELLER = mob("dorpsteller", Mikas.Dorpsteller::new, 0.8f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mikas.Pompknecht>> POMPKNECHT = mob("pompknecht", Mikas.Pompknecht::new, 0.8f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mikas.Klerk>> KLERK = mob("klerk", Mikas.Klerk::new, 0.8f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mikas.Stempelaar>> STEMPELAAR = mob("stempelaar", Mikas.Stempelaar::new, 0.8f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Mikas.Grijper>> GRIJPER = mob("grijper", Mikas.Grijper::new, 0.9f, 2.9f);

    public static final DeferredHolder<EntityType<?>, EntityType<Z11Beestje>> HOLLE_GUH = figuur("holle_guh", 0.8f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z11Beestje>> GEGREPEN_GUH = figuur("gegrepen_guh", 0.8f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z11Beestje>> MAGERE_BLUB = figuur("magere_blub", 0.7f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z11Beestje>> MAGER_MUISJE = figuur("mager_muisje", 0.45f, 0.45f);

    public static final DeferredItem<Item> GEEFMANDJE = ITEMS.registerItem("vr_zone11_geefmandje", Z11Geefmandje::new, () -> new Item.Properties().stacksTo(1));
    public static final Map<String, DeferredItem<Item>> ITEMS_PER_TYPE = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> WAPEN_ITEMS = new LinkedHashMap<>();

    static {
        Z11Loot.STUKKEN.forEach((id, slot) -> {
            String pad = Z11Loot.itemPad(id);
            ITEMS_PER_TYPE.put(id, slot.harnas() ? ITEMS.registerItem(pad, RijkItem::new, () -> KernRegistry.harnasEigenschappen(slot, pad))
                    : ITEMS.registerItem(pad, RijkItem::new, () -> new Item.Properties().stacksTo(1)));
        });
        for (String w : Z11Loot.WAPENS) {
            WAPEN_ITEMS.put(w, ITEMS.registerItem(Z11Loot.itemPad(w), RijkItem::new, () -> new Item.Properties().stacksTo(1)
                    .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)));
        }
    }

    private Z11WezensRegistry() {
    }

    private static AttributeSupplier attr(double snelheid, double knock) {
        return VadsrijkMob.basisAttributen().add(Attributes.MOVEMENT_SPEED, snelheid).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.KNOCKBACK_RESISTANCE, knock).add(Attributes.STEP_HEIGHT, 1.1).build();
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        Z11Figuren.register(modBus);
        Z11BazenRegistry.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(HOLSCHAAP.get(), attr(0.26, 0.4));
            e.put(LEEGKRAAI.get(), attr(0.3, 0.1));
            e.put(PIJPSLANG.get(), attr(0.25, 0.5));
            e.put(PLUISSPOOK.get(), attr(0.2, 0.2));
            e.put(POSTERSCHIM.get(), attr(0.26, 0.2));
            e.put(HOLHOND.get(), attr(0.31, 0.3));
            e.put(HOLLE_WACHTER.get(), attr(0.2, 0.9));
            for (var t : java.util.List.of(DORPSTELLER, POMPKNECHT, KLERK, STEMPELAAR)) {
                e.put(t.get(), attr(0.27, 0.3));
            }
            e.put(GRIJPER.get(), attr(0.27, 0.5));
            for (var t : FIGUUR_TYPES.values()) {
                e.put(t.get(), Z11Beestje.attributen());
            }
        });
        Z11Loot.basisTypes();
        Z11Loot.tabellen();
        Z11Loot.haken();
        Spelers.EXTRA_STATS.add(Z11Sets::stats);
        Z11WezensSpawners.registreer();
        Z11Huisdieren.register();
        Z11Beestjes.registreer();
        haken();
        NeoForge.EVENT_BUS.addListener(Z11WezensCommando::register);
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(Z11VoerPayload.TYPE, Z11VoerPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Z11VoerPayload.zet(s)));
    }

    /**
     * The damage hooks (a poster / AFGEKEURD, GOEDGEKEURD, the Holle Wachter's lowered bowl, the surprised Grijper, the sets), dead ground (no
     * skills), a friend's hug takes a poster off, the Pijpslang's squeeze, the Geefmandje for whoever enters, the action
     * {@code zone11_geefmand:vul}.
     */
    private static void haken() {
        Schade.VOOR_KLAP.add((k, n) -> {
            LivingEntity doel = k.doel(), bron = k.bron();
            if (!(doel.level() instanceof ServerLevel sl) || k.soort() == Schade.Soort.WAAR) {
                return n;
            }
            if (doel instanceof Player pd && bron instanceof VadsrijkBaas) {
                n *= Z11Sets.bazenSchutFactor(pd);
            }
            if (!(bron instanceof Player p)) {
                return n;
            }
            if (Z11Effecten.plak(p)) {
                n *= Z11Effecten.PLAK_FACTOR;
            }
            if (Z11Effecten.goed(p)) {
                n *= Z11Effecten.GOED_FACTOR;
            }
            if (doel instanceof Uitgeholden.HolleWachter w && w.zakt()) {
                n *= Uitgeholden.HolleWachter.ZAKT_FACTOR;
                if (sl.getRandom().nextInt(3) == 0) {
                    Getallen.tekst(sl, doel.getX(), doel.getY() + doel.getBbHeight() + 0.4, doel.getZ(), Component.translatable(KEY + "dubbel"), 0.8f);
                }
            }
            if (doel instanceof Mikas.Grijper g && g.verbaasd()) {
                n *= Mikas.Grijper.VERBAASD_FACTOR;
            }
            if (doel instanceof VadsrijkBaas) {
                n *= Z11Sets.bazenFactor(p);
            }
            return n;
        });
        Vaardigheden.ENERGIE_MOD.add((p, v) -> Z11Effecten.stil(p) && !v.ult() ? 1.0e6f : null);   // (dead ground: no skills, the basic attack works)
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer wie && e.getTarget() instanceof ServerPlayer doel
                    && Z11Effecten.knuffel(wie, doel)) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (Z11Effecten.gegrepenNu().isEmpty()) {
                return;
            }
            for (var id : java.util.List.copyOf(Z11Effecten.gegrepenNu().keySet())) {
                if (e.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) {
                    Z11Effecten.knijpTick(p);
                } else {
                    Z11Effecten.gegrepenNu().remove(id);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Z11Effecten.vergeet(e.getEntity().getUUID()));
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_GEEFMAND, (p, arg) -> Z11Geefmandje.vul(p, true));
        Z11Stand.BIJ_VLAG.add((p, vlag) -> {
            if (Z11Ids.VLAG_BINNEN.equals(vlag)) {
                Z11Geefmandje.vul(p, false);   // (whoever enters the Keizerrijk gets a basket)
            }
        });
    }
}
