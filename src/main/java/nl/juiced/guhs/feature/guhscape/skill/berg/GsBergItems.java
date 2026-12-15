package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * The items of skills-berg (Mijnbouw, Smeden, Runenmaken, Ambacht): ores, gems, bars, pickaxes, arrow and dart tips, runes,
 * tools, pottery and (plain) jewellery. Ids follow guhscape/skills/SKILLS.md appendix A, prefix {@code gs_}. All plain items:
 * what they do lives in the recipes ({@link GsSmeden}, {@link GsAmbacht}, {@link GsRunen}) and in the rocks ({@link GsRots}).
 * <p>Items of OTHER agents (weapons, armour, axes, enchanted jewellery) are only named by id string and looked up at runtime
 * ({@link #item(String)}); a missing one is simply "not there yet".
 */
public final class GsBergItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    /** Metals in tier order (SKILLS.md "Rangorde van materialen"). */
    public static final String[] METALEN = {"brons", "ijzer", "staal", "kobalt", "roosstaal", "sterrijzer", "vadsiet"};
    /** Gems, cheapest first. */
    public static final String[] EDELSTENEN = {"saffier", "smaragd", "robijn", "diamant", "roosjuweel"};
    /** Runes (Runenmaken), in level order; item id {@code gs_<soort>_rune}. */
    public static final String[] RUNEN = {"zucht", "plens", "kruimel", "vonk", "pruttel", "ster", "groei", "reis", "nacht", "hart", "vads"};

    /** All own items by id (without namespace), in registration order. */
    public static final Map<String, DeferredItem<Item>> ALLE = new LinkedHashMap<>();
    /** The own items that stack in one inventory slot (runes, tips). */
    public static final List<String> STAPELBAAR = new ArrayList<>();

    static {
        // ores and the like (Mijnbouw)
        for (String s : new String[] {"gs_erts_koper", "gs_erts_tin", "gs_erts_ijzer", "gs_erts_zilver", "gs_steenkool", "gs_erts_goud",
                "gs_erts_kobalt", "gs_erts_roosiet", "gs_erts_sterren", "gs_klei", "gs_zachte_klei", "gs_krabbelsteen", "gs_vadsietbrok",
                "gs_vadsietsplinter"}) {
            maak(s);
        }
        for (String g : EDELSTENEN) {
            maak("gs_ruw_" + g);
            maak("gs_" + g);
        }
        // bars (Smeden): every metal
        for (String m : METALEN) {
            maak("gs_staaf_" + m);
        }
        maak("gs_staaf_zilver");
        maak("gs_staaf_goud");
        // pickaxes (no vadsiet one; the wormtand one from the Mijnworm)
        for (String m : METALEN) {
            if (!m.equals("vadsiet")) {
                maak("gs_" + m + "_houweel");
            }
        }
        maak("gs_wormtand_houweel");
        // tips for Pijlmaken (smithed, 15 / 10 per bar)
        for (String m : METALEN) {
            los("gs_" + m + "_pijlpunt");
            los("gs_" + m + "_werppijlpunt");
        }
        // runes (Runenmaken)
        for (String r : RUNEN) {
            los("gs_" + r + "_rune");
        }
        // tools
        for (String s : new String[] {"gs_hamer", "gs_beitel", "gs_mal_ring", "gs_mal_ketting", "gs_mal_amulet", "gs_mal_symbool"}) {
            maak(s);
        }
        // pottery (Ambacht)
        for (String s : new String[] {"gs_ongebakken_pot", "gs_ongebakken_kom", "gs_kom"}) {   // (gs_pot is registered by quests; lead golf 3)
            maak(s);
        }
        // jewellery (Ambacht; enchanting is Magie's)
        for (String s : new String[] {"goud", "saffier", "smaragd", "robijn", "diamant", "roosjuweel"}) {
            maak("gs_" + s + "_ring");
            maak("gs_" + s + "_ketting");
            maak("gs_" + s + "_amulet");
        }
        maak("gs_guhsymbool");
    }

    private GsBergItems() {
    }

    private static void maak(String id) {
        if (!ALLE.containsKey(id)) {
            ALLE.put(id, ITEMS.registerSimpleItem(id, () -> new Item.Properties()));
        }
    }

    private static void los(String id) {
        maak(id);
        STAPELBAAR.add(id);
    }

    /** One of our own items (id without namespace). */
    public static Item eigen(String id) {
        DeferredItem<Item> d = ALLE.get(id);
        if (d == null) {   // (another agent's item, e.g. gs_pot from quests)
            return item(id).orElseThrow(() -> new IllegalArgumentException("geen berg-item: " + id));
        }
        return d.get();
    }

    /** Any guhs item by id (without namespace), own or another agent's; empty when nobody registered it (yet). */
    public static Optional<Item> item(String id) {
        return BuiltInRegistries.ITEM.getOptional(Guhs.id(id));
    }

    /** A stack of that item, or EMPTY when it does not exist (yet). */
    public static ItemStack stapel(String id, int n) {
        return item(id).map(i -> new ItemStack(i, n)).orElse(ItemStack.EMPTY);
    }

    /** The id (without namespace) of a guhs item, or null for others. */
    @Nullable
    public static String id(ItemStack st) {
        if (st.isEmpty()) {
            return null;
        }
        var k = BuiltInRegistries.ITEM.getKey(st.getItem());
        return k.getNamespace().equals(Guhs.MODID) ? k.getPath() : null;
    }

    /** "brons" -> "Bronzen" etc.: the adjective of a metal (for names in the screen and messages). */
    public static String bijvoeglijk(String metaal) {
        return switch (metaal) {
            case "brons" -> "Bronzen";
            case "ijzer" -> "IJzeren";
            case "staal" -> "Stalen";
            case "kobalt" -> "Kobalten";
            case "roosstaal" -> "Roosstalen";
            case "sterrijzer" -> "Sterrijzeren";
            case "vadsiet" -> "Vadsieten";
            case "zilver" -> "Zilveren";
            case "goud" -> "Gouden";
            default -> metaal;
        };
    }
}
