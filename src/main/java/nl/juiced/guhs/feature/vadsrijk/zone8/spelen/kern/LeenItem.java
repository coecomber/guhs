package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * A loaned thing for one game (bow, pie, glove, lance): in your hand while the game runs. It vanishes by itself as soon as no game
 * that uses it runs, so also after a crash, a dimension change (Inventaris keeps the whole bag) or a character switch. It can't be
 * dropped or worn out and is never worth anything. Nobody ever loses an item for it: with a full bag the game refuses to start.
 */
public class LeenItem extends Item {
    /** What a game lent one player: which hotbar slot, what was selected and what had to move over. */
    static final class Uitgeleend {
        int slot = -1, vorigSlot = -1, verhuisd = -1;
    }

    /** The games that hand it out. */
    public final Set<String> spelen;
    /** Hold to aim ({@link Potje#losgelaten}) instead of one click ({@link Potje#gebruik}). */
    public final boolean houden;
    private final ItemUseAnimation houding;

    public LeenItem(Properties p, boolean houden, ItemUseAnimation houding, String... spelen) {
        super(p);
        this.houden = houden;
        this.houding = houding;
        this.spelen = Set.of(spelen);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (houden) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer p) {
            Potje w = Z8SpelKern.potje(p);
            Deelnemer d = w == null ? null : w.deelnemer(p);
            if (d != null && w.fase() == Potje.Fase.BEZIG && !d.klaar) {
                d.invoer = true;
                w.gebruik(d, p, this);
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (houden && entity instanceof ServerPlayer p) {
            Potje w = Z8SpelKern.potje(p);
            Deelnemer d = w == null ? null : w.deelnemer(p);
            if (d != null && w.fase() == Potje.Fase.BEZIG && !d.klaar) {
                d.invoer = true;
                w.losgelaten(d, p, this, getUseDuration(stack, entity) - timeLeft);
            }
        }
        return false;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return houden ? 72000 : 0;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return houding;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (entity instanceof ServerPlayer p && !magHebben(p)) {
            stack.setCount(0);
        }
    }

    boolean magHebben(ServerPlayer p) {
        String s = Z8SpelKern.spel(p);
        return s != null && spelen.contains(s);
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        return false;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        entity.discard();
        return true;
    }

    // ---- lending -------------------------------------------------------------------------------------------------------------------

    /** Free slots in the bag (36). */
    public static int vrij(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (p.getInventory().getItem(i).isEmpty()) {
                n++;
            }
        }
        return n;
    }

    /** Puts it in the player's hand. False (nothing changed) when there is no room at all. */
    static boolean geef(ServerPlayer p, Deelnemer d, ItemStack stack) {
        Inventory inv = p.getInventory();
        int nu = inv.getSelectedSlot(), slot = inv.getItem(nu).isEmpty() ? nu : -1;
        for (int i = 0; i < 9 && slot < 0; i++) {
            if (inv.getItem(i).isEmpty()) {
                slot = i;
            }
        }
        int verhuisd = -1;
        if (slot < 0) {
            for (int i = 9; i < Inventory.INVENTORY_SIZE && verhuisd < 0; i++) {
                if (inv.getItem(i).isEmpty()) {
                    verhuisd = i;
                }
            }
            if (verhuisd < 0) {
                return false;
            }
            inv.setItem(verhuisd, inv.getItem(nu));
            slot = nu;
        }
        inv.setItem(slot, stack);
        if (d.leen.slot < 0) {
            d.leen.slot = slot;
            d.leen.vorigSlot = nu;
            d.leen.verhuisd = verhuisd;
        }
        kies(p, slot);
        return true;
    }

    private static void kies(ServerPlayer p, int slot) {
        p.getInventory().setSelectedSlot(slot);
        if (p.connection != null) {
            try {
                p.connection.send(new ClientboundSetHeldSlotPacket(slot));
            } catch (RuntimeException ex) {
                // (a test player without a real connection)
            }
        }
    }

    /** Has the player one of these anywhere in the bag? */
    public static boolean heeft(ServerPlayer p, Item item) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                return true;
            }
        }
        return p.containerMenu.getCarried().is(item);
    }

    /** Takes every loan item back and puts what moved over back in its place. */
    static void terug(ServerPlayer p, @Nullable Deelnemer d) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof LeenItem) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (p.containerMenu.getCarried().getItem() instanceof LeenItem) {
            p.containerMenu.setCarried(ItemStack.EMPTY);
        }
        if (d == null || d.leen.slot < 0) {
            return;
        }
        Uitgeleend u = d.leen;
        d.leen = new Uitgeleend();
        if (u.verhuisd >= 0 && inv.getItem(u.slot).isEmpty() && !inv.getItem(u.verhuisd).isEmpty()) {
            inv.setItem(u.slot, inv.getItem(u.verhuisd));
            inv.setItem(u.verhuisd, ItemStack.EMPTY);
        }
        kies(p, u.vorigSlot);
    }
}
