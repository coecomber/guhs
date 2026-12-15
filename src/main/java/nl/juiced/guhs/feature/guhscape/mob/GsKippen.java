package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The old entry points of the POC chickens, kept for kern's callers: {@link #tick} (GsTick's NPC phase) now runs the whole monster
 * framework ({@link GsMonsters}: chickens, rats, spiders, wolves, then the hits and deaths of this tick), and {@link #leg} puts an
 * item on a tile.
 */
public final class GsKippen {
    private GsKippen() {
    }

    /** GsTick, once per game tick after the players: the monsters, the hits that land, the deaths. */
    public static void tick(ServerLevel level, long nu) {
        GsMonsters.tick(level, nu);
    }

    /** An item lying still on a tile (only clicking "Pakken" picks it up). */
    public static ItemEntity leg(ServerLevel level, Vec3 p, ItemStack s) {
        ItemEntity e = new ItemEntity(level, p.x, p.y + 0.05, p.z, s, 0, 0, 0);
        e.setPickUpDelay(40);
        level.addFreshEntity(e);
        return e;
    }
}
