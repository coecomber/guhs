package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/** An NPC guh of zone 10 that only some players see ({@link Z10Zicht}); for the rest exactly a {@link RijkGuh}. */
public class Z10Guh extends RijkGuh {
    public Z10Guh(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return super.broadcastToPlayer(player) && Z10Zicht.ziet(player, npcId());
    }
}
