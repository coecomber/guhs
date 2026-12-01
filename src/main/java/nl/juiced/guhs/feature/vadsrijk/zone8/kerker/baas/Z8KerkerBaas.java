package nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas;

import java.util.Set;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Kroonruine;

/** The base of the three bosses of De Kroonruine: texts under {@code vadsrijk.z8kerker.*}, and the door behind it remembers who helped. */
public abstract class Z8KerkerBaas extends Z8Baas {
    protected Z8KerkerBaas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected String taal() {
        return "z8kerker";
    }

    /** Its arena id (also without one: tests). */
    protected abstract String arenaNaam();

    @Override
    protected double xpDeel() {
        return 0.2;
    }

    @Override
    protected int plofDuur() {
        return 160;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        Kroonruine.verslagen(sl, arenaNaam(), wie);
    }

    @Override
    public void tick() {
        super.tick();
        if (geplofd() && !level().isClientSide()) {
            setDeltaMovement(0, Math.min(0.3, getDeltaMovement().y), 0);   // (happy hops on the spot)
        }
    }
}
