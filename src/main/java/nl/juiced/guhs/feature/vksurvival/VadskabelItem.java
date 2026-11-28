package nl.juiced.guhs.feature.vksurvival;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * 1.11 survival T2: the Vadskabel, a spool of copper cable. Click a Vadsmast, then another one at most
 * {@link VkGetallen#KABEL_MAX} blocks away: a cable hangs between them (one spool per cable) and both masts are one net.
 * Click two masts that already have a cable between them and it comes off again (the spool back). Which mast you clicked
 * first is remembered per player (not on the item, so the spools keep stacking).
 */
public class VadskabelItem extends Item {
    private record Begin(ResourceKey<Level> wereld, BlockPos pos) {
    }

    private static final Map<UUID, Begin> BEGIN = new ConcurrentHashMap<>();

    public VadskabelItem(Properties p) {
        super(p);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.guhs.vadskabel.lore", VkGetallen.KABEL_MAX).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player p = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof MastBlock.Kern)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server) || p == null) {
            return InteractionResult.SUCCESS;
        }
        String uitkomst = klik(server, p.getUUID(), pos, context.getItemInHand(), p.getAbilities().instabuild, p);
        p.sendOverlayMessage(Component.translatable("guhs.vk.kabel." + uitkomst, VkGetallen.KABEL_MAX, VkGetallen.KABELS_PER_MAST));
        return InteractionResult.SUCCESS;
    }

    /**
     * One click with a spool on the mast at pos (code and tests). Returns what happened: begin, zelfde (the same mast: the
     * first click is forgotten), ver (too far or another world), vol (a mast has no room), vast (hung), los (taken off).
     */
    public static String klik(ServerLevel level, UUID speler, BlockPos pos, ItemStack spoel, boolean creatief, Player p) {
        Begin b = BEGIN.get(speler);
        if (b == null || b.wereld() != level.dimension() || !(level.isLoaded(b.pos()) && level.getBlockEntity(b.pos()) instanceof MastBlock.Kern)) {
            BEGIN.put(speler, new Begin(level.dimension(), pos.immutable()));
            return "begin";
        }
        BEGIN.remove(speler);
        if (b.pos().equals(pos)) {
            return "zelfde";
        }
        MastBlock.Kern a = (MastBlock.Kern) level.getBlockEntity(b.pos()), c = (MastBlock.Kern) level.getBlockEntity(pos);
        if (a == null || c == null) {
            return "zelfde";
        }
        if (a.heeft(pos) || c.heeft(b.pos())) {
            a.haalWeg(pos);
            c.haalWeg(b.pos());
            if (!creatief && p != null && !p.getInventory().add(new ItemStack(VkFeature.VADSKABEL.get()))) {
                p.drop(new ItemStack(VkFeature.VADSKABEL.get()), false);
            }
            level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.8f, 1.2f);
            return "los";
        }
        if (b.pos().distSqr(pos) > (double) VkGetallen.KABEL_MAX * VkGetallen.KABEL_MAX) {
            return "ver";
        }
        if (a.vol() || c.vol()) {
            return "vol";
        }
        a.voegToe(pos);
        c.voegToe(b.pos());
        if (!creatief) {
            spoel.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.9f, 0.8f);
        return "vast";
    }

    /** Forgets every first click (server stop; tests). */
    public static void vergeet() {
        BEGIN.clear();
    }
}
