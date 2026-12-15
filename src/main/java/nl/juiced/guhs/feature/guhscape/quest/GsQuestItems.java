package nl.juiced.guhs.feature.guhscape.quest;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * The quests' own Guhscape items ({@code guhs:gs_*}; names, examine texts and textures: tools/features/guhscape_quests.py).
 * Farm: empty bucket / bucket of milk, empty pot / pot of flour, an egg, grain, the sheep shears, a tuft of wool, a ball of wool.
 * Quest bits: iron wire, a little button. Rewards: the Pijlenpikker (cape slot; the picking-up itself is the gevecht slice's,
 * by this id), the Koksmuts, Oefenvlaai (food), the Roze oortjesmuts and the Kraaienknoopje.
 */
public final class GsQuestItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);

    public static final DeferredItem<Item> EMMER = los("gs_emmer");
    public static final DeferredItem<Item> EMMER_MELK = los("gs_emmer_melk");
    public static final DeferredItem<Item> POT = los("gs_pot");
    public static final DeferredItem<Item> POT_MEEL = los("gs_pot_meel");
    public static final DeferredItem<Item> EI = los("gs_ei");
    public static final DeferredItem<Item> GRAAN = los("gs_graan");
    public static final DeferredItem<Item> SCHAAR = los("gs_schapenschaar");
    public static final DeferredItem<Item> WOLPLUK = los("gs_wolpluk");
    public static final DeferredItem<Item> BOL_WOL = los("gs_bol_wol");
    public static final DeferredItem<Item> IJZERDRAAD = los("gs_ijzerdraad");
    public static final DeferredItem<Item> KNOOPJE = los("gs_knoopje");
    public static final DeferredItem<Item> PIJLENPIKKER = los("gs_pijlenpikker");
    public static final DeferredItem<Item> KOKSMUTS = los("gs_koksmuts");
    public static final DeferredItem<Item> OEFENVLAAI = ITEMS.registerSimpleItem("gs_oefenvlaai",
            () -> new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.4f).build()));
    public static final DeferredItem<Item> OORTJESMUTS = los("gs_roze_oortjesmuts");
    public static final DeferredItem<Item> KRAAIENKNOOPJE = los("gs_kraaienknoopje");
    /** Golf 3 afronding: the farm items Koken and Pijlmaken (skills-bos) ask for by id. */
    public static final DeferredItem<Item> EMMER_WATER = los("gs_emmer_water");
    public static final DeferredItem<Item> BOOGPEES = los("gs_boogpees");

    /** The ids (for the resource tool's check and the creative tab). */
    public static final List<DeferredItem<Item>> ALLE = List.of(EMMER, EMMER_MELK, POT, POT_MEEL, EI, GRAAN, SCHAAR, WOLPLUK, BOL_WOL, IJZERDRAAD, KNOOPJE,
            PIJLENPIKKER, KOKSMUTS, OEFENVLAAI, OORTJESMUTS, KRAAIENKNOOPJE, EMMER_WATER, BOOGPEES);

    private GsQuestItems() {
    }

    private static DeferredItem<Item> los(String id) {
        return ITEMS.registerSimpleItem(id, () -> new Item.Properties().stacksTo(1));
    }

    static void creative(Consumer<ItemStack> output) {
        for (DeferredItem<Item> i : ALLE) {
            output.accept(new ItemStack(i.get()));
        }
    }
}
