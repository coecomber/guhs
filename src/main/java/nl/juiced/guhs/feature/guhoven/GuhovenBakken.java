package nl.juiced.guhs.feature.guhoven;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * (1.11 survival) What ONLY the Guhoven bakes, not a normal furnace: no smelting recipe exists for these, the Guhoven itself
 * knows them ({@link GuhOvenBlockEntity#serverTick}). The first one is the Messingmengsel (copper + gold) that becomes a
 * Messingstaaf (feature/vksurvival). Features add theirs while they register.
 */
public final class GuhovenBakken {
    /** One bake: this ingredient becomes that result in so many ticks. */
    public record Bak(Supplier<? extends Item> in, Supplier<ItemStack> uit, int tikken) {
    }

    private static final List<Bak> BAKKEN = new ArrayList<>();

    public static void voegToe(Supplier<? extends Item> in, Supplier<ItemStack> uit, int tikken) {
        BAKKEN.add(new Bak(in, uit, tikken));
    }

    /** The Guhoven-only bake of this stack (null: none, the oven bakes it like a furnace). */
    @Nullable
    public static Bak van(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (Bak b : BAKKEN) {
            if (stack.is(b.in().get())) {
                return b;
            }
        }
        return null;
    }

    private GuhovenBakken() {
    }
}
