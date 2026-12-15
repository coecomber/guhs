package nl.juiced.guhs.feature.guhscape.inv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;

import com.mojang.serialization.DynamicOps;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * Guhscape: the 28-slot inventory, a SEPARATE container (never the vanilla inventory slots), stored in
 * {@code GsSpelerData.inventarisTag()} and synced whole after every change.
 * <p>Rules (OSRS-like): a normal item takes one slot per piece (a stack of 3 logs = 3 slots); a stackable item ({@link #STAPELBAAR}:
 * feathers, coins, arrows...) takes one slot with any count. In a slot the count of a stackable may go above 99 (saved as the
 * item with count 1 plus its own number).
 * <p>Stateless: every call reads the tag and writes it back, so kern's attachment copies (death, inventory swap) never get out
 * of step with a cache.
 */
public final class GsInventaris {
    public static final int VAKKEN = 28;
    /** Items that stack in one slot. Kern/content may add to this. */
    public static final Set<Item> STAPELBAAR = new HashSet<>(Set.of(Items.FEATHER, Items.GOLD_NUGGET, Items.ARROW, Items.WHEAT_SEEDS,
            Items.STRING, Items.FLINT));

    /** Kern sets this: drop an item on the ground (its own clickable ground items). Default: a vanilla item that can't be picked up. */
    public static volatile BiConsumer<ServerPlayer, ItemStack> vallenHaak = (p, st) -> {
        ItemEntity e = new ItemEntity(p.level(), p.getX(), p.getY() + 0.2, p.getZ(), st);
        e.setPickUpDelay(32767);
        e.setDeltaMovement(0, 0.1, 0);
        p.level().addFreshEntity(e);
    };
    /** Kern sets this: an item was eaten (heal). */
    public static volatile BiConsumer<ServerPlayer, ItemStack> eetHaak = (p, st) -> {
    };
    /** Kern/content: use item a on item b; true = handled. Default: nothing happens (a message). */
    public static volatile GebruikOp gebruikOpHaak = (p, a, b) -> false;

    @FunctionalInterface
    public interface GebruikOp {
        boolean probeer(ServerPlayer p, int vakA, int vakB);
    }

    private GsInventaris() {
    }

    // ---- reading --------------------------------------------------------------------------------------------------------------

    public static boolean stapelbaar(ItemStack st) {
        return !st.isEmpty() && STAPELBAAR.contains(st.getItem());
    }

    /** The 28 slots (copies; EMPTY = free). */
    public static List<ItemStack> vakken(ServerPlayer p) {
        return lees(p);
    }

    public static ItemStack vak(ServerPlayer p, int i) {
        return i >= 0 && i < VAKKEN ? lees(p).get(i) : ItemStack.EMPTY;
    }

    public static int vrijeVakken(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : lees(p)) {
            if (s.isEmpty()) {
                n++;
            }
        }
        return n;
    }

    /** At least one free slot. */
    public static boolean heeftRuimte(ServerPlayer p) {
        return vrijeVakken(p) > 0;
    }

    /** Would the whole stack fit? */
    public static boolean pastErin(ServerPlayer p, ItemStack st) {
        return past(lees(p), st);
    }

    private static boolean past(List<ItemStack> l, ItemStack st) {
        if (st.isEmpty()) {
            return true;
        }
        int vrij = 0;
        for (ItemStack s : l) {
            if (s.isEmpty()) {
                vrij++;
            } else if (stapelbaar(st) && ItemStack.isSameItemSameComponents(s, st)) {
                return true;
            }
        }
        return stapelbaar(st) ? vrij > 0 : vrij >= st.getCount();
    }

    /** How many of this item (all slots together). */
    public static int aantal(ServerPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : lees(p)) {
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    // ---- writing --------------------------------------------------------------------------------------------------------------

    /**
     * Adds the whole stack (the caller's stack is not changed) or nothing: false = it does not fit, and the player gets the game
     * message "Je inventaris is vol.".
     */
    public static boolean voegToe(ServerPlayer p, ItemStack st) {
        if (st.isEmpty()) {
            return true;
        }
        List<ItemStack> l = lees(p);
        if (!past(l, st)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return false;
        }
        if (stapelbaar(st)) {
            for (int i = 0; i < VAKKEN; i++) {
                if (!l.get(i).isEmpty() && ItemStack.isSameItemSameComponents(l.get(i), st)) {
                    l.get(i).setCount((int) Math.min(Integer.MAX_VALUE, (long) l.get(i).getCount() + st.getCount()));
                    schrijf(p, l);
                    return true;
                }
            }
            l.set(eersteVrij(l), st.copy());
        } else {
            for (int n = 0; n < st.getCount(); n++) {
                l.set(eersteVrij(l), st.copyWithCount(1));
            }
        }
        schrijf(p, l);
        return true;
    }

    private static int eersteVrij(List<ItemStack> l) {
        for (int i = 0; i < VAKKEN; i++) {
            if (l.get(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /** Takes up to {@code n} out of one slot; returns what was taken (EMPTY if nothing). */
    public static ItemStack neemUit(ServerPlayer p, int vak, int n) {
        if (vak < 0 || vak >= VAKKEN || n <= 0) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> l = lees(p);
        ItemStack s = l.get(vak);
        if (s.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack uit = s.copyWithCount(Math.min(n, s.getCount()));
        s.shrink(uit.getCount());
        if (s.isEmpty()) {
            l.set(vak, ItemStack.EMPTY);
        }
        schrijf(p, l);
        return uit;
    }

    /** Removes {@code n} of an item over any slots (last slots first, as OSRS); false (and nothing removed) if there are fewer. */
    public static boolean verwijder(ServerPlayer p, Item item, int n) {
        List<ItemStack> l = lees(p);
        int heb = 0;
        for (ItemStack s : l) {
            if (s.is(item)) {
                heb += s.getCount();
            }
        }
        if (heb < n) {
            return false;
        }
        for (int i = VAKKEN - 1; i >= 0 && n > 0; i--) {
            ItemStack s = l.get(i);
            if (s.is(item)) {
                int weg = Math.min(n, s.getCount());
                s.shrink(weg);
                n -= weg;
                if (s.isEmpty()) {
                    l.set(i, ItemStack.EMPTY);
                }
            }
        }
        schrijf(p, l);
        return true;
    }

    /** Puts this stack in exactly this slot (replacing what was there; gevecht: the next potion dose stays in its slot). */
    public static void zet(ServerPlayer p, int vak, ItemStack st) {
        if (vak < 0 || vak >= VAKKEN) {
            return;
        }
        List<ItemStack> l = lees(p);
        l.set(vak, st == null ? ItemStack.EMPTY : st.copy());
        schrijf(p, l);
    }

    /** Swaps two slots (dragging in the interface). */
    public static void wissel(ServerPlayer p, int a, int b) {
        if (a < 0 || b < 0 || a >= VAKKEN || b >= VAKKEN || a == b) {
            return;
        }
        List<ItemStack> l = lees(p);
        ItemStack t = l.get(a);
        l.set(a, l.get(b));
        l.set(b, t);
        schrijf(p, l);
    }

    public static void leeg(ServerPlayer p) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < VAKKEN; i++) {
            l.add(ItemStack.EMPTY);
        }
        schrijf(p, l);
    }

    public static void sync(ServerPlayer p) {
        GsUiPayloads.stuur(p, new GsUiPayloads.Inventaris(lees(p)));
    }

    // ---- the item actions (from the interface) --------------------------------------------------------------------------------

    /** A click from the interface: action {@code actieId} on slot {@code vak} (only actions the item really has). */
    public static void klik(ServerPlayer p, int vak, String actieId) {
        ItemStack s = vak(p, vak);
        GsItemActie a = GsItemActie.van(actieId);
        if (s.isEmpty() || a == null || !GsItemActie.voor(s).contains(a)) {
            return;
        }
        switch (a) {
            case EET, DRINK, HANTEER, DRAAG, BEGRAAF -> nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick.itemActie(p, vak, a.id);   // (gevecht: in game ticks)
            case SCHOONMAKEN -> nl.juiced.guhs.feature.guhscape.skill.dorp.Kruidenkunde.schoonmaken(p, vak);   // (golf 3, skills-dorp)
            case GEBRUIK -> {
                // (the client selects the item; a use on something else comes as gebruikOp or, later, through kern's actions)
            }
            case LAAT_VALLEN -> {
                ItemStack weg = neemUit(p, vak, Integer.MAX_VALUE);
                if (!weg.isEmpty()) {
                    vallenHaak.accept(p, weg);
                }
            }
            case ONDERZOEK -> GsBericht.stuur(p, onderzoek(s));
            case ZETTEN -> nl.juiced.guhs.feature.guhscape.skill.bos.GsJagen.zetVanuit(p, vak);   // (golf 3 skills-bos)
        }
    }

    /** Use the item in slot a on the item in slot b. */
    public static void gebruikOp(ServerPlayer p, int a, int b) {
        if (vak(p, a).isEmpty() || vak(p, b).isEmpty() || a == b) {
            return;
        }
        if (!gebruikOpHaak.probeer(p, a, b)) {
            GsBericht.stuur(p, "guhscape.bericht.gebruik_niks");
        }
    }

    /** The examine text: {@code guhscape.onderzoek.<namespace>.<path>}, else a general line with the name. */
    public static Component onderzoek(ItemStack s) {
        Identifier id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return Component.translatableWithFallback("guhscape.onderzoek." + id.getNamespace() + "." + id.getPath(),
                "Een %s. Ziet er best vahoeg uit.", s.getHoverName());
    }

    // ---- storage --------------------------------------------------------------------------------------------------------------

    private static DynamicOps<Tag> ops(ServerPlayer p) {
        return p.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }

    static List<ItemStack> lees(ServerPlayer p) {
        List<ItemStack> l = new ArrayList<>(VAKKEN);
        for (int i = 0; i < VAKKEN; i++) {
            l.add(ItemStack.EMPTY);
        }
        CompoundTag t = GsSpelerData.van(p).inventarisTag();
        DynamicOps<Tag> ops = ops(p);
        for (Tag x : t.getListOrEmpty("vakken")) {
            if (!(x instanceof CompoundTag c)) {
                continue;
            }
            int s = c.getIntOr("s", -1);
            Tag item = c.get("item");
            if (s < 0 || s >= VAKKEN || item == null) {
                continue;
            }
            Optional<ItemStack> st = ItemStack.CODEC.parse(ops, item).result();
            if (st.isPresent() && !st.get().isEmpty()) {
                ItemStack v = st.get();
                v.setCount(Math.max(1, c.getIntOr("n", 1)));
                l.set(s, v);
            }
        }
        return l;
    }

    static void schrijf(ServerPlayer p, List<ItemStack> l) {
        DynamicOps<Tag> ops = ops(p);
        ListTag lijst = new ListTag();
        for (int i = 0; i < Math.min(VAKKEN, l.size()); i++) {
            ItemStack s = l.get(i);
            if (s.isEmpty()) {
                continue;
            }
            Optional<Tag> item = ItemStack.CODEC.encodeStart(ops, s.copyWithCount(1)).result();
            if (item.isEmpty()) {
                continue;
            }
            CompoundTag c = new CompoundTag();
            c.putInt("s", i);
            c.put("item", item.get());
            c.putInt("n", s.getCount());
            lijst.add(c);
        }
        GsSpelerData.van(p).inventarisTag().put("vakken", lijst);
        sync(p);
    }
}
