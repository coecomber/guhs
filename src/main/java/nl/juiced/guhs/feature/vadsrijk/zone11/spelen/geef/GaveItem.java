package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.geef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * A gift of De Geefronde (soup, socks, a lamp, a cookie): zone 8's loan item, so it is only in your hands while the round runs. At most two
 * gifts at a time. Right-click a team mate with one and you throw it to him: a passed gift counts double at the table (SPELEN11 8.1).
 */
public class GaveItem extends LeenItem {
    public final int soort;

    public GaveItem(Properties p, int soort) {
        super(p, false, ItemUseAnimation.NONE, "zone11_geefronde");
        this.soort = soort;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer p && target instanceof ServerPlayer o) {
            Potje w = Z8SpelKern.potje(p);
            if (w instanceof Geefronde g && Z8SpelKern.potje(o) == g) {
                g.gooi(p, o, soort);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }
}
