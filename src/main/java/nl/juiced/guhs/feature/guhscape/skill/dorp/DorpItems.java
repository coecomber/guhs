package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;

/**
 * The items of skills-dorp (Landbouw, Kruidenkunde, Dieverij, Behendigheid), all {@code guhs:gs_*} (SKILLS.md bijlage A), plain
 * items without vanilla behaviour: what they do happens in Guhscape's own inventory. Items of other agents (coins, bread, fish...)
 * are only looked up by id at runtime ({@link #item}), with a vanilla stand-in while that agent's item does not exist.
 * Textures, models and names: tools/features/guhscape_dorp.py.
 */
public final class DorpItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    /** Every item of this package by id (without "guhs:"), in registration order. */
    public static final Map<String, DeferredItem<Item>> ALLE = new LinkedHashMap<>();
    /** The ids that stack in one inventory slot (seeds, golden feathers). */
    static final List<String> STAPEL = new ArrayList<>();

    /** The one coin of Guhscape: the Guhlden (golf 4 samenvoeg: registered here, stacks in one slot). */
    public static final String MUNTEN = "guhs:gs_guhlden";

    static {
        for (String t : new String[] {"gs_hark", "gs_plantschepje", "gs_gieter", "gs_snoeischaar", "gs_compost", "gs_supercompost", "gs_onkruid"}) {
            maak(t, false);
        }
        for (Landbouw.Gewas g : Landbouw.Gewas.values()) {
            maak(g.zaadId(), true);
            if (g.vak != Landbouw.VakSoort.KRUID) {
                maak(g.oogstId(), false);
            }
        }
        for (Kruidenkunde.Kruid k : Kruidenkunde.Kruid.values()) {
            maak(k.vuilId(), false);
            maak(k.schoonId(), false);
        }
        for (Kruidenkunde.Drank d : Kruidenkunde.Drank.values()) {
            if (!ALLE.containsKey(d.kruid.ongemengdId())) {
                maak(d.kruid.ongemengdId(), false);
            }
        }
        for (String t : new String[] {"gs_flesje", "gs_flesje_water", "gs_kikkerdril", "gs_brandnetel"}) {
            maak(t, false);
        }
        for (Kruidenkunde.Drank d : Kruidenkunde.Drank.values()) {
            for (int n = 4; n >= 1; n--) {
                maak(d.id(n), false);
            }
        }
        maak("gs_gouden_veertje", true);
        maak("gs_guhlden", true);   // (golf 4 samenvoeg: the one coin item)
    }

    private DorpItems() {
    }

    private static void maak(String id, boolean stapel) {
        ALLE.put(id, ITEMS.registerSimpleItem(id, () -> new Item.Properties()));
        if (stapel) {
            STAPEL.add(id);
        }
    }

    /** Our own item by id (without "guhs:"). */
    public static Item eigen(String id) {
        DeferredItem<Item> d = ALLE.get(id);
        if (d == null) {
            throw new IllegalArgumentException("skills-dorp: no item " + id);
        }
        return d.get();
    }

    public static ItemStack stapel(String id, int n) {
        return new ItemStack(eigen(id), n);
    }

    /** Any item by full id ("guhs:gs_munten"), or null when nobody registered it (yet). */
    @Nullable
    public static Item item(String volId) {
        Identifier rl = Identifier.tryParse(volId);
        if (rl == null) {
            return null;
        }
        return BuiltInRegistries.ITEM.getOptional(rl).filter(i -> i != Items.AIR).orElse(null);
    }

    /** An item by full id, or the vanilla stand-in. */
    public static Item itemOf(String volId, Item anders) {
        Item i = item(volId);
        return i != null ? i : anders;
    }

    /** The coins item, the Guhlden (see {@link #MUNTEN}). */
    public static Item munten() {
        return eigen("gs_guhlden");
    }

    /** Seeds and feathers stack in the Guhscape inventory (kern's list is open for content). */
    static void stapelbaar() {
        for (String id : STAPEL) {
            GsInventaris.STAPELBAAR.add(eigen(id));
        }
    }

    /** The id path of an item ("gs_hark"), for messages and checks. */
    public static String pad(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
    }

    public static boolean is(ItemStack s, String id) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(id.contains(":") ? id : "guhs:" + id);
    }
}
