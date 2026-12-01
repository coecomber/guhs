package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** (STUB in branch 120-z8-rijden only, so the copied core compiles; slice spelen has the real one: take theirs.) */
public abstract class SpelProp extends Entity {
    Potje potje;

    protected SpelProp(EntityType<?> type, Level level) {
        super(type, level);
    }
}
