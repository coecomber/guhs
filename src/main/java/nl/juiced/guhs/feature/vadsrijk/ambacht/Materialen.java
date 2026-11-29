package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;

/**
 * The gathered materials (items {@code guhs:vr_amb_<id>}, stack 64, so they sell as stacks on the market) with a quality
 * (component {@code guhs:vr_amb_kwaliteit}: 0 gewoon, 1 vadsig, 2 extra vadsig; only equal qualities stack), the boss cores
 * ({@code vr_amb_kern_<zone>} + the kernsplinter) and the weekly Ambachtskist. Tiers follow the zones (T1 zone 1 ... T6 zone 6,
 * 1.10.4: {@link Zone6Haken}); tier 0 = a rare one from a glittering spot. 1.10.4: every material has a spot kind
 * ({@link NodeSoort}); its ambacht follows from that. Fish "wanneer": "" always, "nacht", "regen",
 * "duik" (coral diving spots only, not a fish), "paradijs" (Het Piep Paradijs only, any kind). Names/flavour: {@code item.guhs.vr_amb_<id>(.uitleg)}.
 */
public final class Materialen {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Guhs.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> KWALITEIT = COMPONENTS.registerComponentType("vr_amb_kwaliteit",
            b -> b.persistent(Codec.intRange(0, 2)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final String[] KWALITEITEN = {"gewoon", "vadsig", "extra_vadsig"};

    /**
     * One material: its spot kind ({@link NodeSoort}: which ambacht gathers it), tier (0 = rare), its colour (icon), and for fish:
     * when it bites ("" always, "nacht", "regen"; "duik" = a coral find); "top" = a top material (1.11, any kind).
     */
    public record Materiaal(String id, NodeSoort soort, int tier, int kleur, String wanneer) {
        /** The ambacht that gathers it (1.10.4: Verzamelen or Vissen). */
        public Ambacht ambacht() {
            return soort.ambacht;
        }

        public String itemId() {
            return "vr_amb_" + id;
        }

        public String naamKey() {
            return "item.guhs." + itemId();
        }

        public boolean zeldzaam() {
            return tier == 0;
        }

        /** A coral-diving find (not a fish: not in the fish collection). */
        public boolean duik() {
            return soort == NodeSoort.DUIK;
        }

        /** 1.11: a top material (only from continent spots of level {@link Verzamelen#TOP_NIVEAU} and up, next to the normal find). */
        public boolean top() {
            return TOP.equals(wanneer);
        }

        /** Grows only in Het Piep Paradijs ({@link PiepHaken}): never from another spot, never ordered. */
        public boolean paradijs() {
            return PARADIJS.equals(wanneer);
        }

        /** A real fish (the fish collection). */
        public boolean vis() {
            return soort == NodeSoort.VIS && tier > 0;
        }
    }

    /** 1.11: {@link Materiaal#wanneer} of the top materials. */
    public static final String TOP = "top";
    /** {@link Materiaal#wanneer} of the materials of Het Piep Paradijs. */
    public static final String PARADIJS = "paradijs";
    public static final Map<String, Materiaal> ALLE = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<MateriaalItem>> ITEM = new LinkedHashMap<>();

    static {
        // Mijnen
        m("pluisijzer", NodeSoort.ERTS, 1, 0xC8B0C0);
        m("kandijzilver", NodeSoort.ERTS, 2, 0xD8E8F8);
        m("amberkoper", NodeSoort.ERTS, 3, 0xE8904A);
        m("glinstergruis", NodeSoort.ERTS, 0, 0xFFE070);
        // Houthakken
        m("zwamsteel", NodeSoort.HOUT, 1, 0xE8D8C0);
        m("kristalden", NodeSoort.HOUT, 2, 0x8AC8D8);
        m("schemerhout", NodeSoort.HOUT, 3, 0x6A4A7A);
        m("roze_hars", NodeSoort.HOUT, 3, 0xFF8AB0);
        m("oerbast", NodeSoort.HOUT, 0, 0x8A6A3A);
        // Plukken (a herb for the kitchen/brewery + a fibre for the naaiatelier per tier)
        m("klodderklaver", NodeSoort.KRUID, 1, 0x6AD86A);
        m("pluiskatoen", NodeSoort.KRUID, 1, 0xFFF0F8);
        m("ijsbloem", NodeSoort.KRUID, 2, 0xA8E8FF);
        m("kristalvlas", NodeSoort.KRUID, 2, 0xC8D8FF);
        m("lichtkeverkruid", NodeSoort.KRUID, 3, 0xD8FF6A);
        m("schemerzijde", NodeSoort.KRUID, 3, 0xB89AE8);
        m("gouden_klaver", NodeSoort.KRUID, 0, 0xFFD84A);
        // Vissen: per tier a common fish, a night fish and a rain fish (FF14/Animal Crossing)
        v("kloddervisje", 1, 0x7AB8FF, "");
        v("maanbaarsje", 1, 0xC8C8FF, "nacht");
        v("plonsguppie", 1, 0xFF9AC8, "regen");
        v("spiegelforel", 2, 0xE0F0FF, "");
        v("sterrenzalm", 2, 0xFFB89A, "nacht");
        v("sneeuwsnoek", 2, 0xF0FAFF, "regen");
        v("wortelpaling", 3, 0x8A6A4A, "");
        v("lantaarnvis", 3, 0xFFD06A, "nacht");
        v("honingkarper", 3, 0xFFB830, "regen");
        m("parelschelp", NodeSoort.VIS, 0, 0xFFF0FF);
        // Imkeren (A3: a honey kind per zone; zone 3 has three meadows: one per area)
        m("bloesemhoning", NodeSoort.KORF, 3, 0xFFB8D8);
        m("schemerhoning", NodeSoort.KORF, 3, 0xE8A040);
        m("wortelhoning", NodeSoort.KORF, 3, 0xA86A2A);
        m("bijenwas", NodeSoort.KORF, 3, 0xFFE8A0);
        m("koninginnengelei", NodeSoort.KORF, 0, 0xFFF8E0);
        // ---- U-AMBACHT2: zone 4 (T4, De Lampionkust) and zone 5 (T5, Hoogvads); the professions grow with every zone ----------
        m("lampionbrons", NodeSoort.ERTS, 4, 0xF0A050);
        m("hemelzilver", NodeSoort.ERTS, 5, 0xE8F0FF);
        m("drijfhout", NodeSoort.HOUT, 4, 0xC8B49A);
        m("vliegerbamboe", NodeSoort.HOUT, 4, 0xB8D86A);
        m("wolkenhout", NodeSoort.HOUT, 5, 0xF0EAF8);
        m("zeekraal", NodeSoort.KRUID, 4, 0x5AB87A);
        m("zeegaren", NodeSoort.KRUID, 4, 0x9AE0E0);
        m("wolkbes", NodeSoort.KRUID, 5, 0xB8C8FF);
        m("wolkenwol", NodeSoort.KRUID, 5, 0xFAFAFF);
        v("koraalbaars", 4, 0xFF7A8A, "");
        v("maanrog", 4, 0x8A8AE0, "nacht");
        v("regenboogmakreel", 4, 0x7AE0C8, "regen");
        v("roze_koraal", 4, 0xFF6FA8, "duik");     // (coral diving only)
        v("zeesponsje", 4, 0xFFD87A, "duik");      // (coral diving only)
        v("wolkenvis", 5, 0xE8F4FF, "");
        v("sterrenspiering", 5, 0xFFF0A0, "nacht");
        v("donderforel", 5, 0x8AA0D8, "regen");
        m("lampionhoning", NodeSoort.KORF, 4, 0xFF9A3A);
        m("duinhoning", NodeSoort.KORF, 4, 0xF0D8A0);
        m("wolkenhoning", NodeSoort.KORF, 5, 0xFFF8F0);
        m("hemelhoning", NodeSoort.KORF, 5, 0xFFE070);
        // ---- 1.10.4: zone 6 (T6, Het Zijdeland; spots: Zone6Haken) and the islet's T1 honey (EilandRegistratie: the Bijenhofje) -------
        m("sterrengoud", NodeSoort.ERTS, 6, 0xFFD870);
        m("dadelpalmhout", NodeSoort.HOUT, 6, 0xC89A6A);
        m("wierookhars", NodeSoort.HOUT, 6, 0xE8C8A0);
        m("saffraan", NodeSoort.KRUID, 6, 0xFF8A2A);
        m("zijdedraad", NodeSoort.KRUID, 6, 0xFFE8F4);
        v("oasekarper", 6, 0x4AC8B8, "");
        v("sterrenschubvis", 6, 0x3A3A8A, "nacht");
        v("zandaal", 6, 0xD8B888, "regen");
        m("saffraanhoning", NodeSoort.KORF, 6, 0xFF9A2A);
        m("klaverhoning", NodeSoort.KORF, 1, 0xFFE89A);
        // ---- Z7-ambacht: zone 7 (T7, Vadswatt; spots: Zone7Haken): copper from the Kopermijn, steam-oak + its grease resin, the roof
        // gardens' mint + polishing cotton of the hoeves, the canal fish, the roof-garden and windmill honey ----------------------------
        m("vadskoper", NodeSoort.ERTS, 7, 0xE8885A);
        m("stoomeikhout", NodeSoort.HOUT, 7, 0x8A6A4A);
        m("smeerhars", NodeSoort.HOUT, 7, 0xC8963A);
        m("dakmunt", NodeSoort.KRUID, 7, 0x6AD8A8);
        m("poetskatoen", NodeSoort.KRUID, 7, 0xF4ECE0);
        v("koperbaars", 7, 0xD8844A, "");
        v("gloeipaling", 7, 0xFF6FC8, "nacht");
        v("stoommeerval", 7, 0x8A9AA8, "regen");
        m("dakhoning", NodeSoort.KORF, 7, 0xF0B060);
        m("molenhoning", NodeSoort.KORF, 7, 0xE8C878);
        // ---- 1.11: the top materials of the continent (only from spots of level 70 and up, as an extra): glow bronze from the deepest
        // veins, boiler-hard wood, the spark flower and the cogwheel carp; recipes of level 70-80 ----------------------------------
        top("gloeibrons", NodeSoort.ERTS, 0xFF8AB8);
        top("ketelhout", NodeSoort.HOUT, 0x6A3A2A);
        top("vonkenbloem", NodeSoort.KRUID, 0xFFB84A);
        top("tandwielkarper", NodeSoort.VIS, 0xE8B850);
        // ---- Het Piep Paradijs (PiepHaken): sweet extras, a fruit, its own honey, the cheese of the Muisjesmolen. Only found there;
        // the tier is the recipes' -----------------------------------------------------------------------------------------------
        paradijs("paradijsbloesem", NodeSoort.KRUID, 6, 0xFFB0D8);
        paradijs("piepkers", NodeSoort.KRUID, 6, 0xFF4A7A);
        paradijs("piepkaasje", NodeSoort.KRUID, 6, 0xFFD860);
        paradijs("paradijshoning", NodeSoort.KORF, 6, 0xFFC8A0);
        paradijs("parelkoi", NodeSoort.VIS, 6, 0xFFF0F4);
    }

    /**
     * The boss cores (Meesterwerk, index = tier - 1) and their splinter (5 = 1 core at the smidse). U-AMBACHT2: Lampionkern (zone-4
     * bosses), Wolkkern (zone-5 bosses); 1.10.4: Sterrenkern (zone-6 bosses); Z7-ambacht: Raderkern (zone-7 bosses).
     */
    public static final List<String> KERNEN = List.of("zwamkern", "splinterkern", "wortelkern", "lampionkern", "wolkkern", "sterrenkern",
            "raderkern");
    public static final Map<String, DeferredItem<Item>> KERN = new LinkedHashMap<>();
    public static final DeferredItem<Item> KERNSPLINTER;
    public static final DeferredItem<Ambachtskist> AMBACHTSKIST;
    /** U-AMBACHT2: the guh-kite (Naaien, zone 4): decoration for home (A2), comes by the Post. */
    public static final DeferredItem<Item> VLIEGER;

    static {
        for (String k : KERNEN) {
            KERN.put(k, ITEMS.registerItem("vr_amb_kern_" + k, Uitleg::new, () -> new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
        }
        KERNSPLINTER = ITEMS.registerItem("vr_amb_kernsplinter", Uitleg::new, () -> new Item.Properties().stacksTo(64).rarity(Rarity.RARE));
        AMBACHTSKIST = ITEMS.registerItem("vr_amb_ambachtskist", Ambachtskist::new, () -> new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
        VLIEGER = ITEMS.registerItem("vr_amb_vlieger", Uitleg::new, () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    }

    private Materialen() {
    }

    private static void m(String id, NodeSoort s, int tier, int kleur) {
        voeg(new Materiaal(id, s, tier, kleur, ""));
    }

    private static void top(String id, NodeSoort s, int kleur) {
        voeg(new Materiaal(id, s, 7, kleur, TOP));
    }

    private static void paradijs(String id, NodeSoort s, int tier, int kleur) {
        voeg(new Materiaal(id, s, tier, kleur, PARADIJS));
    }

    private static void v(String id, int tier, int kleur, String wanneer) {
        voeg(new Materiaal(id, "duik".equals(wanneer) ? NodeSoort.DUIK : NodeSoort.VIS, tier, kleur, wanneer));
    }

    private static void voeg(Materiaal m) {
        ALLE.put(m.id(), m);
        ITEM.put(m.id(), ITEMS.registerItem(m.itemId(), p -> new MateriaalItem(p, m), () -> new Item.Properties().stacksTo(64)
                .rarity(m.zeldzaam() || m.top() ? Rarity.RARE : Rarity.COMMON)));
    }

    // ---- helpers -----------------------------------------------------------------------------------------------------------------

    public static ItemStack stack(String id, int kwaliteit, int n) {
        DeferredItem<MateriaalItem> i = ITEM.get(id);
        if (i == null) {
            DeferredItem<Item> k = KERN.get(id);
            return k == null ? (id.equals("kernsplinter") ? new ItemStack(KERNSPLINTER.get(), n) : ItemStack.EMPTY) : new ItemStack(k.get(), n);
        }
        ItemStack s = new ItemStack(i.get(), n);
        if (kwaliteit > 0) {
            s.set(KWALITEIT.get(), Math.min(2, kwaliteit));
        }
        return s;
    }

    public static int kwaliteit(ItemStack s) {
        Integer q = s.get(KWALITEIT.get());
        return q == null ? 0 : q;
    }

    @Nullable
    public static Materiaal van(ItemStack s) {
        return s.getItem() instanceof MateriaalItem m ? m.materiaal : null;
    }

    /** 1.11: the top material of a spot kind (null: none). */
    @Nullable
    public static Materiaal top(NodeSoort s) {
        for (Materiaal m : ALLE.values()) {
            if (m.soort() == s && m.top()) {
                return m;
            }
        }
        return null;
    }

    /** The materials of one spot kind and tier (rare ones: tier 0; 1.11: the top materials are not in it). */
    public static List<Materiaal> van(NodeSoort s, int tier) {
        List<Materiaal> l = new ArrayList<>();
        for (Materiaal m : ALLE.values()) {
            if (m.soort() == s && m.tier() == tier && !m.top() && !m.paradijs()) {
                l.add(m);
            }
        }
        return l;
    }

    /** The materials an ambacht gathers on a tier (every kind of it; not the top materials). */
    public static List<Materiaal> van(Ambacht a, int tier) {
        List<Materiaal> l = new ArrayList<>();
        for (Materiaal m : ALLE.values()) {
            if (m.ambacht() == a && m.tier() == tier && !m.top() && !m.paradijs()) {
                l.add(m);
            }
        }
        return l;
    }

    /** The rare material of a spot kind (null: none; coral dives share the fishers' parelschelp). */
    @Nullable
    public static Materiaal zeldzaam(NodeSoort s) {
        List<Materiaal> l = van(s == NodeSoort.DUIK ? NodeSoort.VIS : s, 0);
        return l.isEmpty() ? null : l.get(0);
    }

    /** A material item: "Vadsig Kandijzilver" with its ambacht/tier and quality in the tooltip. */
    public static class MateriaalItem extends Item {
        public final Materiaal materiaal;

        public MateriaalItem(Properties p, Materiaal m) {
            super(p);
            this.materiaal = m;
        }

        @Override
        public Component getName(ItemStack stack) {
            int q = kwaliteit(stack);
            Component basis = super.getName(stack);
            return q <= 0 ? basis : Component.translatable("vadsrijk.ambacht.kwaliteit.naam." + KWALITEITEN[q], basis)
                    .withStyle(q == 2 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> t, TooltipFlag flag) {
            t.accept(Component.translatable(materiaal.tier() == 0 ? "vadsrijk.ambacht.item.zeldzaam" : "vadsrijk.ambacht.item.tier",
                    Component.translatable(materiaal.ambacht().naamKey()), materiaal.tier()).withStyle(ChatFormatting.GRAY));
            int q = kwaliteit(stack);
            t.accept(Component.translatable("vadsrijk.ambacht.kwaliteit." + KWALITEITEN[q]).withStyle(q == 0 ? ChatFormatting.DARK_GRAY
                    : q == 1 ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE));
            if (!materiaal.wanneer().isEmpty()) {
                t.accept(Component.translatable("vadsrijk.ambacht.vis." + materiaal.wanneer()).withStyle(ChatFormatting.BLUE));
            }
            t.accept(Component.translatable(getDescriptionId() + ".uitleg").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /** An item with a grey explanation line ({@code <description id>.uitleg}). */
    public static class Uitleg extends Item {
        public Uitleg(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> t, TooltipFlag flag) {
            t.accept(Component.translatable(getDescriptionId() + ".uitleg").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The weekly order chest: right-click = open ({@link Bestelbord#openKist}). */
    public static class Ambachtskist extends Uitleg {
        public Ambachtskist(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer sp) {
                player.getItemInHand(hand).shrink(1);
                Bestelbord.openKist(sp);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
