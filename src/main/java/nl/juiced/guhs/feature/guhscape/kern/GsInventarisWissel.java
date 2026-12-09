package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.kern.compat.ExtraVakken;

/**
 * Guhscape has its own inventory (the 28 slots of the ui slice live in {@link GsSpelerData#inventarisTag()}, never in the
 * vanilla slots). On the way in the whole survival inventory goes into {@link GsSpelerData#opgeborgen}; on the way out it comes
 * back. Modelled on the Vadsrijk's {@code kern.Inventaris}, with the same rules (never lose an item):
 * <ul>
 *   <li>the cursor item and the 2x2 crafting grid go into the inventory first; what does not fit is stored as a tag, never dropped;</li>
 *   <li>every slot (36 + armour + offhand + body + saddle, plus Curios/Accessories slots) is stored as a raw tag, and a slot is
 *   only cleared once its tag is written;</li>
 *   <li>a stash that is unexpectedly not empty on the way in is never overwritten: it moves to {@link GsSpelerData#gevonden};</li>
 *   <li>on the way out, whatever ended up in the vanilla slots while inside (post from the rest of the mod) stays and the stash
 *   is loaded around it; what can't be read back or doesn't fit goes to {@link GsSpelerData#gevonden}, handed out by
 *   {@link #haalGevonden} as soon as there is room (outside Guhscape).</li>
 * </ul>
 * Called only by {@link GsKern}'s reconciler (dimension change, login, respawn and every second).
 */
public final class GsInventarisWissel {
    private static final Logger LOG = LogUtils.getLogger();
    static final int EXTRA_SLOT = 250;
    static final String EXTRA = "gs_extra", EXTRA_I = "gs_extra_i";

    private GsInventarisWissel() {
    }

    /** The survival inventory into the stash (vanilla slots empty). No-op when already stashed. */
    public static boolean naarBinnen(ServerPlayer p) {
        GsSpelerData d = GsSpelerData.van(p);
        if (d.binnen) {
            return false;
        }
        handenLeeg(p, d);
        if (!d.opgeborgen.isEmpty()) {   // never overwrite
            LOG.warn("Guhscape: {} had a non-empty stash on the way in; {} tags kept as found items", p.getScoreboardName(), d.opgeborgen.size());
            d.gevonden.addAll(d.opgeborgen);
            d.opgeborgen.clear();
        }
        Inventory inv = p.getInventory();
        RegistryOps<Tag> ops = ops(p);
        d.opgeborgenSlot = inv.getSelectedSlot();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack s = inv.getItem(slot);
            if (s.isEmpty()) {
                continue;
            }
            Optional<Tag> t = ItemStackWithSlot.CODEC.encodeStart(ops, new ItemStackWithSlot(slot, s.copy())).result();
            if (t.isPresent() && t.get() instanceof CompoundTag c) {
                d.opgeborgen.add(c);
                inv.setItem(slot, ItemStack.EMPTY);
            } else {
                LOG.error("Guhscape: could not store {} of {}; it stays in the inventory", s, p.getScoreboardName());
            }
        }
        for (ExtraVakken.Bron bron : ExtraVakken.ALLE) {
            List<ExtraVakken.Vak> vakken = bron.vakken(p);
            for (int i = 0; i < vakken.size(); i++) {
                ExtraVakken.Vak v = vakken.get(i);
                ItemStack s = v.get();
                if (s == null || s.isEmpty()) {
                    continue;
                }
                Optional<Tag> t = ItemStackWithSlot.CODEC.encodeStart(ops, new ItemStackWithSlot(EXTRA_SLOT, s.copy())).result();
                if (t.isPresent() && t.get() instanceof CompoundTag c) {
                    c.putString(EXTRA, bron.id());
                    c.putInt(EXTRA_I, i);
                    try {
                        v.set(ItemStack.EMPTY);
                        d.opgeborgen.add(c);
                    } catch (RuntimeException e) {
                        // (the slot refused: the item stays equipped, nothing is duplicated)
                    }
                }
            }
        }
        d.binnen = true;
        klaar(p);
        return true;
    }

    /** The stash back into the inventory. No-op when nothing is stashed. */
    public static boolean naarBuiten(ServerPlayer p) {
        GsSpelerData d = GsSpelerData.van(p);
        if (!d.binnen) {
            return false;
        }
        handenLeeg(p, d);
        List<CompoundTag> terug = new ArrayList<>(d.opgeborgen);
        d.opgeborgen.clear();
        laad(p, d, terug);
        p.getInventory().setSelectedSlot(Math.max(0, Math.min(8, d.opgeborgenSlot)));
        d.binnen = false;
        klaar(p);
        return true;
    }

    /** Puts these tags into the inventory: their own slot when free, else anywhere, else into the found items. */
    static void laad(ServerPlayer p, GsSpelerData d, List<CompoundTag> tags) {
        Inventory inv = p.getInventory();
        RegistryOps<Tag> ops = ops(p);
        List<ItemStack> later = new ArrayList<>();
        Map<String, List<ExtraVakken.Vak>> extra = new HashMap<>();
        for (CompoundTag t : tags) {
            Optional<ItemStackWithSlot> s = ItemStackWithSlot.CODEC.parse(ops, t).result();
            if (s.isEmpty() || s.get().stack().isEmpty()) {
                d.gevonden.add(t);
                continue;
            }
            String bronId = t.getStringOr(EXTRA, "");
            if (!bronId.isEmpty()) {
                ExtraVakken.Bron bron = ExtraVakken.van(bronId);
                List<ExtraVakken.Vak> vakken = bron == null ? List.of() : extra.computeIfAbsent(bronId, k -> bron.vakken(p));
                int i = t.getIntOr(EXTRA_I, -1);
                boolean gezet = false;
                if (i >= 0 && i < vakken.size()) {
                    try {
                        ItemStack nu = vakken.get(i).get();
                        if (nu == null || nu.isEmpty()) {
                            vakken.get(i).set(s.get().stack());
                            gezet = true;
                        }
                    } catch (RuntimeException e) {
                        gezet = false;
                    }
                }
                if (!gezet) {
                    later.add(s.get().stack());
                }
                continue;
            }
            int slot = s.get().slot();
            if (slot >= 0 && slot < inv.getContainerSize() && inv.getItem(slot).isEmpty()) {
                inv.setItem(slot, s.get().stack());
            } else {
                later.add(s.get().stack());
            }
        }
        for (ItemStack s : later) {
            inv.add(s);
            if (!s.isEmpty()) {
                bewaar(p, d, s);
            }
        }
    }

    /** Hands out found items while outside Guhscape, as many stacks as fit. Returns how many came out. */
    public static int haalGevonden(ServerPlayer p) {
        GsSpelerData d = GsSpelerData.van(p);
        if (d.binnen || d.gevonden.isEmpty()) {
            return 0;
        }
        RegistryOps<Tag> ops = ops(p);
        int n = 0;
        ItemStack rest = ItemStack.EMPTY;
        Iterator<CompoundTag> it = d.gevonden.iterator();
        while (it.hasNext()) {
            CompoundTag t = it.next();
            Optional<ItemStackWithSlot> s = ItemStackWithSlot.CODEC.parse(ops, t).result();
            if (s.isEmpty()) {
                continue;   // (still unreadable: it stays)
            }
            ItemStack st = s.get().stack().copy();
            int voor = st.getCount();
            p.getInventory().add(st);
            if (st.getCount() == voor) {
                break;   // full
            }
            it.remove();
            n++;
            if (!st.isEmpty()) {
                rest = st;
                break;
            }
        }
        if (!rest.isEmpty()) {
            bewaar(p, d, rest);
        }
        return n;
    }

    private static void bewaar(ServerPlayer p, GsSpelerData d, ItemStack s) {
        Optional<Tag> t = ItemStackWithSlot.CODEC.encodeStart(ops(p), new ItemStackWithSlot(0, s.copy())).result();
        if (t.isPresent() && t.get() instanceof CompoundTag c) {
            d.gevonden.add(c);
        } else {
            LOG.error("Guhscape: could not keep {} for {} (unwritable)", s, p.getScoreboardName());
        }
    }

    /** The cursor item and the 2x2 crafting grid back into the inventory; what does not fit goes to the found items (never dropped). */
    private static void handenLeeg(ServerPlayer p, GsSpelerData d) {
        if (p.containerMenu != p.inventoryMenu) {
            // (closing a menu may drop its cursor item: take the cursor first)
            ItemStack c = p.containerMenu.getCarried();
            if (!c.isEmpty()) {
                p.containerMenu.setCarried(ItemStack.EMPTY);
                stop(p, d, c);
            }
            p.closeContainer();
        }
        ItemStack cursor = p.inventoryMenu.getCarried();
        if (!cursor.isEmpty()) {
            p.inventoryMenu.setCarried(ItemStack.EMPTY);
            stop(p, d, cursor);
        }
        var grid = p.inventoryMenu.getCraftSlots();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack s = grid.removeItemNoUpdate(i);
            if (!s.isEmpty()) {
                stop(p, d, s);
            }
        }
    }

    private static void stop(ServerPlayer p, GsSpelerData d, ItemStack s) {
        p.getInventory().add(s);
        if (!s.isEmpty()) {
            bewaar(p, d, s);
        }
    }

    private static void klaar(ServerPlayer p) {
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastFullState();
    }

    private static RegistryOps<Tag> ops(ServerPlayer p) {
        return p.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }
}
