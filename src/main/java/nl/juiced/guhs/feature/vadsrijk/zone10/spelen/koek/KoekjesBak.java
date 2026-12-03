package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10Potje;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelenRegistry;

/**
 * A tray of cookies from De Koekjespers ({@code vr_zone10_spel_koekjesbak}). Right-click in De Vluchthoek (Onderdak): the refugees take it with a
 * wave and a word, the meld {@code zone10:koekjes} goes out (quest gp2 counts three), and once a day you get a Duimkoekje for at home.
 */
public class KoekjesBak extends Item {
    /** How near the anchor zone10_vluchthoek counts as "in De Vluchthoek". */
    public static final double BIJ = 16;
    public static final int ZINNEN = 6;

    public KoekjesBak(Properties p) {
        super(p);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> t, TooltipFlag flag) {
        t.accept(Component.translatable(Z10Potje.K + "bak.uitleg").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) {
            if (geef(p)) {
                player.getItemInHand(hand).shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Hands one tray to the refugees (true) or says where they are (false). */
    public static boolean geef(ServerPlayer p) {
        Vec3 hoek = Z10SpelPlek.van("zone10_vluchthoek");
        if (hoek == null || p.position().distanceToSqr(hoek) > BIJ * BIJ) {
            p.sendOverlayMessage(Component.translatable(Z10Potje.K + "bak.nietHier").withStyle(ChatFormatting.GOLD));
            return false;
        }
        int n = Math.floorMod((int) (p.level().getGameTime() / 20) + p.getId(), ZINNEN);
        p.sendSystemMessage(Component.translatable(Z10Potje.K + "bak.dank." + n).withStyle(ChatFormatting.YELLOW));
        Z10Potje.geluid(p, SoundEvents.VILLAGER_CELEBRATE, 0.8f, 1.3f);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 5, 0.8, 0.4, 0.8, 0.02);
        }
        NpcApi.meld(p, Z10Ids.MELD, "koekjes");
        if (Z10SpelData.vandaagEerst(p, "duimkoekje")) {
            Questlog.geef(p, new ItemStack(Z10SpelenRegistry.DUIMKOEKJE.get()));
            p.sendSystemMessage(Component.translatable(Z10Potje.K + "bak.duimkoekje").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return true;
    }
}
