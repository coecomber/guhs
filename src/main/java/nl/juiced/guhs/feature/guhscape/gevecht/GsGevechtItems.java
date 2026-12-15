package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

import static nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats.b;

/**
 * Guhscape combat: every weapon, piece of armour, bow, arrow, staff, bone and test food of this slice (ids {@code guhs:gs_*}, names
 * SKILLS 24 / bijlage A), with their stats. Smeden (agent berg) and Pijlmaken (agent bos) only refer to these by id string.
 * <ul>
 *   <li>Melee: {@code gs_<brons|ijzer|staal>_<dolk|zwaard|langzwaard|strijdbijl|knots|speer>}; armour
 *   {@code gs_<metaal>_<helm|borstplaat|beenplaten|vierkant_schild>}.</li>
 *   <li>Bows {@code gs_<gewoon|eiken>_<kortboog|langboog>}, arrows {@code gs_<metaal>_pijl}, thrown {@code gs_<metaal>_werppijltje}.</li>
 *   <li>Magic: {@code gs_staf}, {@code gs_<zucht|plens|kruimel|vonk>staf}, {@code gs_leerlingsgewaad_<muts|lijf|rok>}; ranged armour
 *   {@code gs_leren_<kap|lijfje|broek|handschoenen|laarsjes>}.</li>
 *   <li>Bones {@code gs_botten, gs_rattenbotten, gs_grote_botten}; test food {@code gs_proefbrood} (7) and the combo
 *   {@code gs_proefkoekje} (4).</li>
 * </ul>
 * Numbers follow the combat triangle (MECHANIEK 5.7): metal is strong against melee and ranged, weak (negative) to magic; leather
 * the other way round for melee; robes give magic.
 */
public final class GsGevechtItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final List<DeferredItem<Item>> ALLE = new ArrayList<>();
    public static final String[] METALEN = {"brons", "ijzer", "staal"};
    /** Bones: Gebed XP for burying (SKILLS 7). */
    private static final Map<String, Double> BOTTEN = new LinkedHashMap<>();
    /** Items that stack in one Guhscape slot (arrows, darts). */
    private static final List<DeferredItem<Item>> STAPEL = new ArrayList<>();

    private GsGevechtItems() {
    }

    private static DeferredItem<Item> item(String id, int stapel) {
        DeferredItem<Item> d = ITEMS.registerSimpleItem(id, () -> new Item.Properties().stacksTo(stapel));
        ALLE.add(d);
        return d;
    }

    private static Map<GsSkill, Integer> eis(GsSkill s, int lv) {
        return lv <= 1 ? Map.of() : Map.of(s, lv);
    }

    // ---- melee ----------------------------------------------------------------------------------------------------------------
    static {
        for (int m = 0; m < 3; m++) {
            String mt = METALEN[m];
            Map<GsSkill, Integer> wEis = eis(GsSkill.AANVALLEN, m == 2 ? 5 : 1), pEis = eis(GsSkill.VERDEDIGING, m == 2 ? 5 : 1);
            int[] i = {m};
            wapen(mt + "_dolk", GsWapenSoort.DOLK, b(t(i, 4, 6, 8), t(i, 2, 3, 4), -4, 1, 0, 0, t(i, 1, 1, 2), 0, 0, 0, t(i, 3, 5, 7), 0, 0, 0), wEis, false,
                    m == 2 ? "dubbele_prik" : null);
            wapen(mt + "_zwaard", GsWapenSoort.ZWAARD, b(t(i, 4, 6, 11), t(i, 3, 5, 8), -2, 0, 0, 0, t(i, 2, 3, 5), t(i, 1, 2, 2), 0, 0,
                    t(i, 5, 7, 12), 0, 0, 0), wEis, false, null);
            wapen(mt + "_langzwaard", GsWapenSoort.LANGZWAARD, b(t(i, 4, 6, 8), t(i, 8, 10, 15), -2, 0, 0, 0, t(i, 3, 4, 7), t(i, 2, 3, 5), 0, 0,
                    t(i, 7, 10, 16), 0, 0, 0), wEis, false, m == 2 ? "vahoegzwaai" : null);
            wapen(mt + "_strijdbijl", GsWapenSoort.STRIJDBIJL, b(-2, t(i, 8, 11, 16), t(i, 3, 4, 6), 0, 0, -1, t(i, 1, 2, 3), t(i, 1, 2, 3), 0, -1,
                    t(i, 10, 13, 20), 0, 0, 0), wEis, false, m == 2 ? "bijlbrul" : null);
            wapen(mt + "_knots", GsWapenSoort.KNOTS, b(t(i, 1, 2, 4), 0, t(i, 6, 8, 13), 0, 0, 0, 0, 0, 0, 0, t(i, 5, 7, 11), 0, 0, t(i, 1, 1, 2)),
                    wEis, false, null);
            wapen(mt + "_speer", GsWapenSoort.SPEER, b(t(i, 4, 6, 8), t(i, 4, 6, 8), t(i, 4, 6, 8), 0, 0, 1, 1, 1, 0, 0, t(i, 5, 8, 12), 0, 0, 0),
                    wEis, false, null);
            pantser(mt + "_helm", GsVak.HOOFD, b(0, 0, 0, -3, -1, t(i, 3, 4, 6), t(i, 4, 5, 7), t(i, 2, 3, 5), -1, t(i, 3, 4, 6), 0, 0, 0, 0), pEis);
            pantser(mt + "_borstplaat", GsVak.LIJF, b(0, 0, 0, -30, -10, t(i, 15, 21, 32), t(i, 14, 20, 31), t(i, 7, 12, 24), -6, t(i, 14, 20, 31),
                    0, 0, 0, 0), pEis);
            pantser(mt + "_beenplaten", GsVak.BENEN, b(0, 0, 0, -21, -7, t(i, 8, 11, 17), t(i, 7, 10, 16), t(i, 6, 10, 15), -4, t(i, 7, 10, 16),
                    0, 0, 0, 0), pEis);
            pantser(mt + "_vierkant_schild", GsVak.SCHILD, b(0, 0, 0, -6, -2, t(i, 5, 7, 11), t(i, 7, 9, 13), t(i, 6, 8, 12), -1, t(i, 6, 8, 12),
                    0, 0, 0, 0), pEis);
        }
    }

    // ---- golf 3 afronding: the starter kit's axe and wooden shield (the Guhschool hands them out) ----------------------------------
    static {
        // the bronze hand axe: a weapon (hack/crush); Houthakken needs no tool (the kern's trees), so it is not a woodcutting requirement
        wapen("brons_bijl", GsWapenSoort.STRIJDBIJL, b(-2, 4, 2, 0, 0, 0, 1, 0, 0, 0, 5, 0, 0, 0), Map.of(), false, null);
        pantser("houten_schild", GsVak.SCHILD, b(0, 0, 0, 0, 0, 4, 5, 3, -1, 4, 0, 0, 0, 0), Map.of());
    }

    private static int t(int[] m, int brons, int ijzer, int staal) {
        return m[0] == 0 ? brons : m[0] == 1 ? ijzer : staal;
    }

    private static void wapen(String id, GsWapenSoort s, int[] bonus, Map<GsSkill, Integer> eis, boolean tweehandig, String spec) {
        item("gs_" + id, 1);
        GsUitrusting.registreer("guhs:gs_" + id, GsItemStats.wapen(s, bonus, eis, tweehandig, spec));
    }

    private static void pantser(String id, GsVak vak, int[] bonus, Map<GsSkill, Integer> eis) {
        item("gs_" + id, 1);
        GsUitrusting.registreer("guhs:gs_" + id, GsItemStats.pantser(vak, bonus, eis));
    }

    // ---- ranged ---------------------------------------------------------------------------------------------------------------
    static {
        boog("gewoon_kortboog", GsWapenSoort.KORTBOOG, 8, 1, 2, null);
        boog("gewoon_langboog", GsWapenSoort.LANGBOOG, 8, 1, 2, null);
        boog("eiken_kortboog", GsWapenSoort.KORTBOOG, 14, 5, 3, "dubbelschot");
        boog("eiken_langboog", GsWapenSoort.LANGBOOG, 14, 5, 3, null);
        boog("wilgen_kortboog", GsWapenSoort.KORTBOOG, 20, 20, 4, null);   // (golf 3 afronding: Pijlmaken strings willow bows too)
        boog("wilgen_langboog", GsWapenSoort.LANGBOOG, 20, 20, 4, null);
        // (golf 3 afronding) monster drops that Koken and others ask for by id: raw chicken/meat and the wolf's pelt
        for (String id : new String[] {"gs_rauwe_kip", "gs_rauw_vlees", "gs_wolvenvacht"}) {
            item(id, 1);
        }
        int[][] pijl = {{7, 1, 1}, {10, 2, 1}, {16, 3, 5}};   // afstandskracht, tier, eis
        for (int m = 0; m < 3; m++) {
            String id = "gs_" + METALEN[m] + "_pijl";
            stapel(item(id, 99));
            GsUitrusting.registreer("guhs:" + id, new GsItemStats(GsVak.MUNITIE, b(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, pijl[m][0], 0, 0),
                    eis(GsSkill.BOOGSCHIETEN, pijl[m][2]), null, false, null, pijl[m][1]));
            String wid = "gs_" + METALEN[m] + "_werppijltje";
            stapel(item(wid, 99));
            GsUitrusting.registreer("guhs:" + wid, new GsItemStats(GsVak.WAPEN, b(0, 0, 0, 0, m * 2, 0, 0, 0, 0, 0, 0, new int[] {1, 3, 4}[m], 0, 0),
                    eis(GsSkill.BOOGSCHIETEN, pijl[m][2]), GsWapenSoort.WERPPIJLTJE, false, null, 0));
        }
        leer("kap", GsVak.HOOFD, b(0, 0, 0, -1, 1, 1, 1, 1, 2, 2, 0, 0, 0, 0));
        leer("lijfje", GsVak.LIJF, b(0, 0, 0, -2, 4, 6, 7, 8, 8, 9, 0, 0, 0, 0));
        leer("broek", GsVak.BENEN, b(0, 0, 0, -1, 3, 3, 4, 4, 5, 5, 0, 0, 0, 0));
        leer("handschoenen", GsVak.HANDEN, b(0, 0, 0, 0, 2, 1, 1, 1, 1, 1, 0, 0, 0, 0));
        leer("laarsjes", GsVak.VOETEN, b(0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0));
        // the Pijlenpikker (agent quests' item, only its stats here): cape, Boogschieten 10
        GsUitrusting.registreer(GsBoog.PIJLENPIKKER, GsItemStats.pantser(GsVak.CAPE, b(0, 0, 0, 0, 4, 0, 0, 0, 1, 1, 0, 0, 0, 0),
                Map.of(GsSkill.BOOGSCHIETEN, 10)));
    }

    private static void boog(String id, GsWapenSoort s, int afstand, int eis, int tier, String spec) {
        item("gs_" + id, 1);
        GsUitrusting.registreer("guhs:gs_" + id, new GsItemStats(GsVak.WAPEN, b(0, 0, 0, 0, afstand, 0, 0, 0, 0, 0, 0, 0, 0, 0),
                eis(GsSkill.BOOGSCHIETEN, eis), s, true, spec, tier));
    }

    private static void leer(String id, GsVak vak, int[] bonus) {
        item("gs_leren_" + id, 1);
        GsUitrusting.registreer("guhs:gs_leren_" + id, GsItemStats.pantser(vak, bonus, Map.of()));
    }

    // ---- magic ----------------------------------------------------------------------------------------------------------------
    static {
        for (String e : new String[] {"", "zucht", "plens", "kruimel", "vonk"}) {
            String id = "gs_" + e + "staf";
            item(id, 1);
            GsUitrusting.registreer("guhs:" + id, GsItemStats.wapen(GsWapenSoort.STAF, b(2, -1, 7, 10, 0, 2, 3, 1, 10, 0, 7, 0, 0, 0), Map.of(), false, null));
        }
        gewaad("muts", GsVak.HOOFD, b(0, 0, 0, 2, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0));
        gewaad("lijf", GsVak.LIJF, b(0, 0, 0, 6, 0, 0, 0, 0, 6, 0, 0, 0, 0, 0));
        gewaad("rok", GsVak.BENEN, b(0, 0, 0, 4, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0));
    }

    private static void gewaad(String id, GsVak vak, int[] bonus) {
        item("gs_leerlingsgewaad_" + id, 1);
        GsUitrusting.registreer("guhs:gs_leerlingsgewaad_" + id, GsItemStats.pantser(vak, bonus, Map.of()));
    }

    // ---- bones and test food --------------------------------------------------------------------------------------------------
    public static final DeferredItem<Item> BOTTEN_ITEM = item("gs_botten", 1);
    public static final DeferredItem<Item> RATTENBOTTEN = item("gs_rattenbotten", 1);
    public static final DeferredItem<Item> GROTE_BOTTEN = item("gs_grote_botten", 1);
    public static final DeferredItem<Item> PROEFBROOD = item("gs_proefbrood", 1);
    public static final DeferredItem<Item> PROEFKOEKJE = item("gs_proefkoekje", 1);

    static {
        BOTTEN.put("guhs:gs_botten", 4.5);
        BOTTEN.put("guhs:gs_rattenbotten", 10.0);
        BOTTEN.put("guhs:gs_grote_botten", 15.0);
        BOTTEN.put("minecraft:bone", 4.5);   // (the POC chicken's bones)
        GsEten.registreerEten("guhs:gs_proefbrood", 7, false);
        GsEten.registreerEten("guhs:gs_proefkoekje", 4, true);
    }

    /** The item menu (GsItemActie.voor, after Eten): Drinken for a drink, Hanteren for a weapon, Dragen for other gear. */
    public static void acties(ItemStack st, List<nl.juiced.guhs.feature.guhscape.inv.GsItemActie> l) {
        if (GsEten.isDrank(st)) {
            l.add(nl.juiced.guhs.feature.guhscape.inv.GsItemActie.DRINK);
        }
        GsItemStats s = GsUitrusting.stats(st);
        if (s != null) {
            l.add(s.vak() == GsVak.WAPEN ? nl.juiced.guhs.feature.guhscape.inv.GsItemActie.HANTEER : nl.juiced.guhs.feature.guhscape.inv.GsItemActie.DRAAG);
        }
    }

    /** Other slices may add bones (item id string, base XP). */
    public static void registreerBot(String itemId, double xp) {
        BOTTEN.put(itemId, xp);
    }

    public static double botXp(ItemStack st) {
        if (st.isEmpty()) {
            return 0;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(st.getItem());
        return BOTTEN.getOrDefault(id.toString(), 0.0);
    }

    public static boolean isBot(ItemStack st) {
        return botXp(st) > 0;
    }

    private static void stapel(DeferredItem<Item> d) {
        STAPEL.add(d);
    }

    /** After registration: arrows and darts stack in one slot of the Guhscape inventory. */
    static void naRegistratie() {
        for (DeferredItem<Item> d : STAPEL) {
            GsInventaris.STAPELBAAR.add(d.get());
        }
        GsInventaris.STAPELBAAR.add(Items.ARROW);
    }

    public static Item get(String id) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("guhs", id)).orElse(Items.AIR);
    }
}
