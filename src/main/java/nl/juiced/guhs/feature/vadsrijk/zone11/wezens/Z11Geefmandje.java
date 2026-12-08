package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Het Geefmandje ({@code guhs:vr_zone11_geefmandje}, SPELEN11 0 "geven"): a little basket with three kinds of gifts, koekje, sok and bloem,
 * at most {@link #MAX} of each. Right-click a holle guh, a skinny critter, a Grijper's hook, a Holle Wachter's bowl, a leak of De Grote Pomp
 * or a desk of De Stempelkolos to give one. Right-click in the air: shows what is in it; sneak + right-click: picks the gift you give first.
 * Filled up at every camp and campfire of zone 11 (stand by it), and by the action {@code zone11_geefmand:vul} (which also hands out a
 * basket to whoever has none; the story calls it, and entering the Keizerrijk does it once).
 * <p><b>For other slices (by id, never by calling this class):</b> the counts live in the stack's {@code minecraft:custom_data} as the ints
 * {@code zone11_koekje}, {@code zone11_sok}, {@code zone11_bloem} and the string {@code zone11_keuze}; take one by lowering the int.
 */
public class Z11Geefmandje extends Item {
    public static final int MAX = 5;
    public static final String KEUZE = "zone11_keuze";
    /** How near a camp or campfire anchor fills it up. */
    public static final double BIJ_KAMP = 9;

    public Z11Geefmandje(Properties p) {
        super(p);
    }

    public static boolean isMandje(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof Z11Geefmandje;
    }

    private static String sleutel(String gave) {
        return "zone11_" + gave;
    }

    private static CompoundTag tag(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    public static int aantal(ItemStack s, String gave) {
        return tag(s).getIntOr(sleutel(gave), 0);
    }

    public static String keuze(ItemStack s) {
        String k = tag(s).getStringOr(KEUZE, Z11Ids.GAVEN.get(0));
        return Z11Ids.GAVEN.contains(k) ? k : Z11Ids.GAVEN.get(0);
    }

    static void zet(ItemStack s, String gave, int n) {
        CompoundTag t = tag(s);
        t.putInt(sleutel(gave), Math.max(0, Math.min(MAX, n)));
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    static void zetKeuze(ItemStack s, String gave) {
        CompoundTag t = tag(s);
        t.putString(KEUZE, gave);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    /** The basket in the main hand, else the off hand, else the first in the bag; EMPTY without one. */
    public static ItemStack mandje(Player p) {
        if (isMandje(p.getMainHandItem())) {
            return p.getMainHandItem();
        }
        if (isMandje(p.getOffhandItem())) {
            return p.getOffhandItem();
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (isMandje(s)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Takes one of this gift from the player's basket; false = none left (or no basket). */
    public static boolean neem(ServerPlayer p, String gave) {
        ItemStack s = mandje(p);
        if (s.isEmpty() || aantal(s, gave) <= 0) {
            return false;
        }
        zet(s, gave, aantal(s, gave) - 1);
        Z11Huisdieren.gaf(p);
        return true;
    }

    /** Takes a gift: the one asked for, else the basket's choice, else any. Null = nothing to give. */
    @Nullable
    public static String neemIets(ServerPlayer p, @Nullable String voorkeur) {
        ItemStack s = mandje(p);
        if (s.isEmpty()) {
            return null;
        }
        if (voorkeur != null && neem(p, voorkeur)) {
            return voorkeur;
        }
        String k = keuze(s);
        if (neem(p, k)) {
            return k;
        }
        for (String g : Z11Ids.GAVEN) {
            if (neem(p, g)) {
                return g;
            }
        }
        return null;
    }

    /** Gives a basket when the player has none and fills it up (the action {@code zone11_geefmand:vul}). */
    public static void vul(ServerPlayer p, boolean zeg) {
        ItemStack s = mandje(p);
        if (s.isEmpty()) {
            s = new ItemStack(Z11WezensRegistry.GEEFMANDJE.get());
            for (String g : Z11Ids.GAVEN) {
                zet(s, g, MAX);
            }
            if (!p.getInventory().add(s)) {
                p.drop(s, false);
            }
            p.sendSystemMessage(Component.translatable(Z11WezensRegistry.KEY + "geefmand.nieuw").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        ItemStack m = s;
        boolean was = Z11Ids.GAVEN.stream().allMatch(g -> aantal(m, g) >= MAX);
        for (String g : Z11Ids.GAVEN) {
            zet(s, g, MAX);
        }
        if (zeg && !was) {
            p.sendOverlayMessage(Component.translatable(Z11WezensRegistry.KEY + "geefmand.vol").withStyle(ChatFormatting.LIGHT_PURPLE));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8f, 1.2f);
        }
    }

    /** Is this player at a camp or campfire of zone 11 (where the basket fills up)? */
    public static boolean bijKamp(ServerPlayer p) {
        for (String k : Z11Ids.KAMPVUREN) {
            if (dichtbij(p, Z11WereldPlekken.plek("zone11_kampvuur_" + k.substring("zone11_".length())))) {
                return true;
            }
        }
        for (String k : Z11Ids.KAMPEN) {
            if (dichtbij(p, Z11WereldPlekken.plek(k))) {
                return true;
            }
        }
        return false;
    }

    private static boolean dichtbij(ServerPlayer p, @Nullable BlockPos b) {
        return b != null && Math.abs(b.getY() - p.getY()) < 8 && p.distanceToSqr(b.getX() + 0.5, p.getY(), b.getZ() + 0.5) <= BIJ_KAMP * BIJ_KAMP;
    }

    /** One line: what is in it (and which gift goes first). */
    public static Component inhoud(ItemStack s) {
        String k = keuze(s);
        return Component.translatable(Z11WezensRegistry.KEY + "geefmand.inhoud", aantal(s, "koekje"), aantal(s, "sok"), aantal(s, "bloem"),
                Component.translatable(Z11WezensRegistry.KEY + "gave." + k));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer p)) {
            return InteractionResult.SUCCESS;
        }
        if (p.isShiftKeyDown()) {
            List<String> g = Z11Ids.GAVEN;
            String volgende = g.get((g.indexOf(keuze(s)) + 1) % g.size());
            zetKeuze(s, volgende);
            p.sendOverlayMessage(Component.translatable(Z11WezensRegistry.KEY + "geefmand.keuze", Component.translatable(Z11WezensRegistry.KEY + "gave." + volgende))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (bijKamp(p)) {
            vul(p, true);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 2, 0.3, 0.2, 0.3, 0);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        p.sendOverlayMessage(inhoud(s).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        return InteractionResult.SUCCESS_SERVER;
    }
}
