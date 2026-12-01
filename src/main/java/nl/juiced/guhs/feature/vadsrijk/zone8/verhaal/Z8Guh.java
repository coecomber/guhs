package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/** An NPC guh of zone 8 that only some players see ({@link Z8Zicht}); for the rest exactly a {@link RijkGuh}. */
public class Z8Guh extends RijkGuh {
    public Z8Guh(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return super.broadcastToPlayer(player) && Z8Zicht.ziet(player, npcId());
    }
}
