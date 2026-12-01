package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only draws: which model it is says its block ({@link Z9Ding}). Saves nothing. */
public class Z9DingBlockEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public Z9DingBlockEntity(BlockPos pos, BlockState state) {
        super(Z9Dingen.TYPE.get(), pos, state);
    }

    public String soort() {
        return getBlockState().getBlock() instanceof Z9Ding d ? d.soort() : "gouden_bal";
    }

    /** Where its front looks (degrees, as a player's yaw: 0 = south). */
    public float draai() {
        BlockState s = getBlockState();
        return s.hasProperty(Z9Ding.DRAAI) ? s.getValue(Z9Ding.DRAAI) * 22.5f : 0f;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        Z9Dingen.Maat m = Z9Dingen.SOORTEN.get(soort());
        if (m != null && m.beweegt()) {
            controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE)));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
