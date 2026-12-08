package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;

/**
 * Zone 11 raid: the Geefmandje of the court (SPELEN11 5, "de kern": the court can only take; what it is given, it can't place). Everybody carries
 * five cookies, five socks and five flowers through the raid: three loan stacks ({@link Item}, a {@link LeenItem}: never dropped, never worth
 * anything, gone as soon as you are out of the raid). Giving = right mouse button with the gift in your hand on a hook, a hatch, a jailer, a
 * player or a spot ({@code Z11Raid.geefAan} / {@code geefLos}). A basket of Hendel's in every room fills you up again (after 20 s).
 * <p>(The open-world Geefmandje {@code vr_zone11_geefmandje} is slice wezens'; the raid may not read its insides, so its gifts are its own
 * stacks with the same names: Besloten zonder vraag, NOTITIES_Z11_RAID.)
 */
public final class Gaven {
    public static final int KOEKJE = 0, SOK = 1, BLOEM = 2;
    public static final String[] NAMEN = {"koekje", "sok", "bloem"};
    /** Next game time a player may refill at a basket. */
    private static final Map<UUID, Long> KLAAR = new HashMap<>();
    /** Gametests: gifts given. */
    public static int gegeven;

    private Gaven() {
    }

    /** One gift kind: a loan stack of up to five. Right-click on a thing or a creature: given there; in the air: the raid decides. */
    public static class Item extends LeenItem {
        public final int soort;

        public Item(Properties p, int soort) {
            super(p, false, ItemUseAnimation.NONE);
            this.soort = soort;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer p && level instanceof ServerLevel sl && hand == InteractionHand.MAIN_HAND) {
                Z11Raid.geefLos(sl, p, soort);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
            if (entity instanceof ServerPlayer p && !magHebben(p)) {
                stack.setCount(0);
            }
        }
    }

    static boolean magHebben(ServerPlayer p) {
        return (Z11Raid.inGroep(p) && Z11Raid.inHof(p)) || Z11Raid.DEV_MEE.contains(p.getUUID());
    }

    static net.minecraft.world.item.Item item(int soort) {
        return Z11RaidRegistry.GAVEN.get(soort).get();
    }

    /** The gift kind in this player's main hand (-1 = none). */
    public static int inHand(ServerPlayer p) {
        return p.getMainHandItem().getItem() instanceof Item g ? g.soort : -1;
    }

    public static int aantal(ServerPlayer p, int soort) {
        Inventory inv = p.getInventory();
        net.minecraft.world.item.Item it = item(soort);
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(it)) {
                n += inv.getItem(i).getCount();
            }
        }
        return n;
    }

    /** Takes one gift of this kind (the one in the hand first). False = none left. */
    static boolean neemEen(ServerPlayer p, int soort) {
        ItemStack h = p.getMainHandItem();
        if (h.getItem() instanceof Item g && g.soort == soort) {
            h.shrink(1);
            gegeven++;
            return true;
        }
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item(soort))) {
                inv.getItem(i).shrink(1);
                gegeven++;
                return true;
            }
        }
        return false;
    }

    /** Fills up to five of each (false = the bag is too full for a new stack). */
    static boolean vul(ServerPlayer p) {
        boolean ok = true;
        for (int s = 0; s < 3; s++) {
            int mist = Z11Schaal.GAVEN - aantal(p, s);
            if (mist <= 0) {
                continue;
            }
            Inventory inv = p.getInventory();
            boolean gedaan = false;
            for (int i = 0; i < inv.getContainerSize() && !gedaan; i++) {
                if (inv.getItem(i).is(item(s))) {
                    inv.getItem(i).grow(mist);
                    gedaan = true;
                }
            }
            if (!gedaan) {
                ok &= p.getInventory().add(new ItemStack(item(s), mist));
            }
        }
        return ok;
    }

    /** Takes every gift out of the bag (out of the raid, a new start). */
    static void neem(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof Item) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** A basket: fills you up, if your wait is over. */
    static boolean mand(ServerLevel sl, ServerPlayer p) {
        long nu = sl.getGameTime();
        if (aantal(p, KOEKJE) >= Z11Schaal.GAVEN && aantal(p, SOK) >= Z11Schaal.GAVEN && aantal(p, BLOEM) >= Z11Schaal.GAVEN) {
            Z11RaidBaas.meld(p, "vadsrijk.zone11raid.mand.vol", ChatFormatting.GRAY);
            return false;
        }
        long k = KLAAR.getOrDefault(p.getUUID(), 0L);
        if (nu < k) {
            Z11RaidBaas.meld(p, "vadsrijk.zone11raid.mand.wacht", ChatFormatting.GRAY, (k - nu + 19) / 20);
            return false;
        }
        if (!vul(p)) {
            Z11RaidBaas.meld(p, "vadsrijk.zone11raid.mand.tas", ChatFormatting.RED);
        }
        KLAAR.put(p.getUUID(), nu + Z11Schaal.MAND_TICKS);
        sl.playSound(null, p.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1f, 1.1f);
        Z11RaidBaas.meld(p, "vadsrijk.zone11raid.mand.gevuld", ChatFormatting.LIGHT_PURPLE);
        return true;
    }

    static void vergeet() {
        KLAAR.clear();
    }

    /** Gametests: no waiting at the basket. */
    static void klaarNu(ServerPlayer p) {
        KLAAR.remove(p.getUUID());
    }
}
