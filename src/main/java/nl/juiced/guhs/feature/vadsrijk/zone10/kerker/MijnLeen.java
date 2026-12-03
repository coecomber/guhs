package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What the mine lends you for a moment (like zone 8's LeenItem, but for the run instead of a game): the lamp from De Lampenkamer (you
 * carry it to Knipperlicht and hang it on his hook), a prop from the pile in De Steunzaal, a bowl of soup for Kiezelbaard. It vanishes by
 * itself as soon as you are not in the run (left, a reset, another dimension, a character switch), can't be dropped and is never worth
 * anything. Nobody loses an item for it: with a full bag you get nothing (and a line).
 */
public class MijnLeen extends Item {
    public final String soort;

    public MijnLeen(Properties p, String soort) {
        super(p);
        this.soort = soort;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (entity instanceof ServerPlayer p && !DiepeMijn.magHouden(p, soort)) {
            stack.setCount(0);
        }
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

    /** Has the player one of this kind anywhere in the bag? */
    public static boolean heeft(ServerPlayer p, Item item) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                return true;
            }
        }
        return p.containerMenu.getCarried().is(item);
    }

    /** In the main hand? */
    public static boolean inHand(ServerPlayer p, Item item) {
        return p.getMainHandItem().is(item);
    }

    /** Gives one (in the hand when the selected slot is empty, else the first free slot). False: already has one, or no room. */
    public static boolean geef(ServerPlayer p, Item item) {
        if (heeft(p, item)) {
            return false;
        }
        Inventory inv = p.getInventory();
        int nu = inv.getSelectedSlot();
        int slot = inv.getItem(nu).isEmpty() ? nu : -1;
        for (int i = 0; i < Inventory.INVENTORY_SIZE && slot < 0; i++) {
            if (inv.getItem(i).isEmpty()) {
                slot = i;
            }
        }
        if (slot < 0) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.leen.vol").withStyle(ChatFormatting.GRAY));
            return false;
        }
        inv.setItem(slot, new ItemStack(item));
        return true;
    }

    /** Takes one away (hung on a hook, given to Kiezelbaard, put under a crack). */
    public static boolean neem(ServerPlayer p, Item item) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                inv.setItem(i, ItemStack.EMPTY);
                return true;
            }
        }
        return false;
    }

    /** Every loan item of the mine away (the run ended for him). */
    public static void allesTerug(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof MijnLeen) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }
}
