package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;

/**
 * An NPC guh of zone 11. Two things more than a {@link RijkGuh}: who sees it ({@link Z11Zicht}, per player: the story is not shared) and the
 * two-set rule of BOUWPLAN11 4.2 C: a person that changes once a ring is freed stands there twice, as {@code <id>} and {@code <id>_na}, each with
 * the entity tag {@code zone11_set:<ring>:voor|na} (the kleur slice shows each set to the right viewers). Both answer as the same person: a
 * click on the "_na" figure counts as {@code <id>} ({@link #npcId}), so quests, markers and talk steps never notice the swap.
 */
public class Z11Guh extends RijkGuh {
    /** The NpcDef id (with "_na" for the second figure). */
    private String defId = "";

    public Z11Guh(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    public void stelIn(NpcDef d) {
        super.stelIn(d);
        this.defId = d.id();
        String tag = Z11Zicht.setTag(d.id());
        if (tag != null) {
            addTag(tag);
        }
    }

    /** The person this figure is ("zone11_opa_zucht" for "zone11_opa_zucht_na"). */
    @Override
    public String npcId() {
        return Z11Zicht.persoon(super.npcId());
    }

    public String defId() {
        return defId.isEmpty() ? super.npcId() : defId;
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return super.broadcastToPlayer(player) && Z11Zicht.ziet(player, defId());
    }
}
