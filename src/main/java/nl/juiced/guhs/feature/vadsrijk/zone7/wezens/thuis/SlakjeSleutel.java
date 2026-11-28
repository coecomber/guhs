package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;

/**
 * Het Opwindsleuteltje (survival item, never used up): right-click on the ground at home = your Tandwielslakje sits there (moves it when
 * it was somewhere else). Only for whoever owns the pet; not in the Vadsrijk (pets there walk along with you, P).
 */
public class SlakjeSleutel extends Item {
    public SlakjeSleutel(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        }
        if (!(context.getPlayer() instanceof ServerPlayer p)) {
            return InteractionResult.PASS;
        }
        if (Vadsrijk.in(sl)) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.niet_rijk").withStyle(ChatFormatting.LIGHT_PURPLE));
            return InteractionResult.FAIL;
        }
        if (!Huisdieren.heeft(p, SlakjeThuis.PET)) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.niet_van_jou").withStyle(ChatFormatting.GRAY));
            return InteractionResult.FAIL;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Tandwielslakje s = Z7WezensRegistry.SLAKJE_THUIS.get().create(sl, EntitySpawnReason.TRIGGERED);
        if (s == null) {
            return InteractionResult.FAIL;
        }
        s.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot() + 180, 0);
        if (!sl.noCollision(s)) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.geen_plek").withStyle(ChatFormatting.GRAY));
            return InteractionResult.FAIL;
        }
        int gen = SlakjeThuis.nieuw(p, sl);
        s.zet(p.getUUID(), gen);
        sl.addFreshEntity(s);
        SlakjeThuis.zetUuid(p, s.getUUID());
        s.poef();
        sl.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.NEUTRAL, 0.8f, 1.6f);
        p.sendOverlayMessage(Component.translatable("vadsrijk.z7wezens.slakje.gezet").withStyle(ChatFormatting.LIGHT_PURPLE));
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.guhs.tandwielslakje_sleutel.lore").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.accept(Component.translatable("item.guhs.tandwielslakje_sleutel.lore2").withStyle(ChatFormatting.GRAY));
    }
}
