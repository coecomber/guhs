package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * Guhscape, skills-bos: every item, block and entity of Vissen, Koken, Vuurmaken, Pijlmaken and Jagen (own DeferredRegisters, ids
 * {@code guhs:gs_*} after SKILLS.md bijlage A). Items of other agents (pijlpunten, afgewerkte bogen/pijlen, boogpees, meel, rauw
 * vlees...) are only looked up by id string ({@link #item(String)}).
 */
public final class GsBosItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    // ---- gereedschap ------------------------------------------------------------------------------------------------------------
    public static final DeferredItem<Item> KLEIN_NET = gewoon("gs_klein_net");
    public static final DeferredItem<Item> HENGEL = gewoon("gs_hengel");
    public static final DeferredItem<Item> VLIEGVISHENGEL = gewoon("gs_vliegvishengel");
    public static final DeferredItem<Item> KREEFTENKOOI = gewoon("gs_kreeftenkooi");
    public static final DeferredItem<Item> AAS = gewoon("gs_aas");
    public static final DeferredItem<Item> TONDELDOOS = gewoon("gs_tondeldoos");
    public static final DeferredItem<Item> MES = gewoon("gs_mes");
    public static final DeferredItem<Item> STRIK = gewoon("gs_strik");
    public static final DeferredItem<Item> KOOIVAL = gewoon("gs_kooival");

    // ---- grondstoffen -----------------------------------------------------------------------------------------------------------
    public static final DeferredItem<Item> VEER = gewoon("gs_veer");
    public static final DeferredItem<Item> AS = gewoon("gs_as");
    public static final DeferredItem<Item> WOLPLUISVACHTJE = gewoon("gs_wolpluisvachtje");
    public static final DeferredItem<Item> PIJLSCHACHT = gewoon("gs_pijlschacht");
    public static final DeferredItem<Item> GEVEDERDE_SCHACHT = gewoon("gs_gevederde_schacht");
    public static final DeferredItem<Item> BROODDEEG = gewoon("gs_brooddeeg");

    /** Unstrung bows: {@code gs_<hout>_<kortboog|langboog>_ongespannen}, hout = gewoon / eiken / wilgen. */
    public static final Map<String, DeferredItem<Item>> ONGESPANNEN = new LinkedHashMap<>();

    /** Raw / cooked / burnt of one dish (raw null: the raw item belongs to another agent or is made by combining). */
    public record Drie(@Nullable DeferredItem<Item> rauw, DeferredItem<Item> gaar, DeferredItem<Item> verbrand) {
    }

    /** Every dish of Koken by its id ({@code garnalen} -> gs_rauwe_garnalen, gs_garnalen, gs_verbrande_garnalen). */
    public static final Map<String, Drie> GERECHTEN = new LinkedHashMap<>();
    /** Levenspunten healed per dish id. */
    public static final Map<String, Integer> HEEL = new LinkedHashMap<>();

    static {
        for (String hout : new String[] {"gewoon", "eiken", "wilgen"}) {
            for (String boog : new String[] {"kortboog", "langboog"}) {
                String id = "gs_" + hout + "_" + boog + "_ongespannen";
                ONGESPANNEN.put(hout + "_" + boog, gewoon(id));
            }
        }
        // fish (Vissen -> Koken); heal = Levenspunten
        drie("garnalen", true, 3);
        drie("grondel", true, 4);
        drie("voorn", true, 5);
        drie("stekelbaars", true, 2);
        drie("forel", true, 7);
        drie("snoek", true, 8);
        drie("zalm", true, 9);
        drie("knijpkreeft", true, 10);
        drie("paling", true, 11);
        // Jagen -> Koken
        drie("patrijs", true, 5);
        // meat of other agents (raw by id string: gs_rauwe_kip / gs_rauw_vlees, or the POC's vanilla chicken / beef)
        drie("kip", false, 3);
        drie("vlees", false, 3);
        // baking (fornuis only): bread from dough, the fish pasty from dough + a cooked river fish
        drie("brood", false, 5);
        drie("vispasteitje", true, 12);
    }

    // ---- blocks + entity ----------------------------------------------------------------------------------------------------------
    public static final DeferredBlock<GsValBlok> VOGELSTRIK_GEZET = BLOCKS.registerBlock("gs_vogelstrik_gezet", GsValBlok::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1f, 3600000f).sound(SoundType.WOOL).noOcclusion().noCollision());
    public static final DeferredBlock<GsValBlok> KOOIVAL_GEZET = BLOCKS.registerBlock("gs_kooival_gezet", GsValBlok::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1f, 3600000f).sound(SoundType.WOOD).noOcclusion().noCollision());

    public static final DeferredHolder<EntityType<?>, EntityType<GsVisplek>> VISPLEK = ENTITY_TYPES.register("gs_visplek",
            () -> EntityType.Builder.<GsVisplek>of(GsVisplek::new, MobCategory.MISC).sized(0.9f, 0.3f).clientTrackingRange(8).updateInterval(4)
                    .noSave().noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_visplek"))));

    private GsBosItems() {
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        ENTITY_TYPES.register(modBus);
    }

    private static DeferredItem<Item> gewoon(String id) {
        return ITEMS.registerSimpleItem(id, Item.Properties::new);
    }

    /** Cooked food: has a FOOD component (the POC's "Eet" heals nutrition / 2, so nutrition = 2 x heal). */
    private static DeferredItem<Item> eten(String id, int heel) {
        return ITEMS.registerSimpleItem(id, () -> new Item.Properties().food(new FoodProperties.Builder().nutrition(heel * 2).saturationModifier(0f).build()));
    }

    private static void drie(String naam, boolean eigenRauw, int heel) {
        String rauwId = naam.equals("vispasteitje") ? "gs_rauwe_vispasteitje" : "gs_rauwe_" + naam;
        DeferredItem<Item> rauw = eigenRauw ? gewoon(rauwId) : null;
        GERECHTEN.put(naam, new Drie(rauw, eten("gs_" + naam, heel), gewoon("gs_verbrande_" + naam)));
        HEEL.put(naam, heel);
    }

    /** How many Levenspunten a dish heals (for {@code GsEten.registreerEten}). */
    public static int heelt(String gerecht) {
        return HEEL.getOrDefault(gerecht, 1);
    }

    /** An item by id string ("guhs:gs_brons_pijlpunt"; no namespace = guhs), or null when nobody registered it (yet). */
    @Nullable
    public static Item item(String id) {
        Identifier rl = id.indexOf(':') < 0 ? Guhs.id(id) : Identifier.parse(id);
        Optional<Item> i = BuiltInRegistries.ITEM.getOptional(rl);
        return i.orElse(null);
    }

    /** The shown name of an item ("Garnalen"). */
    public static net.minecraft.network.chat.Component naam(Item i) {
        return new net.minecraft.world.item.ItemStack(i).getHoverName();
    }

    /** The id path of an item ("gs_garnalen"). */
    public static String pad(Item i) {
        return BuiltInRegistries.ITEM.getKey(i).getPath();
    }

    /** The full id of an item ("guhs:gs_garnalen"). */
    public static String id(Item i) {
        return BuiltInRegistries.ITEM.getKey(i).toString();
    }
}
