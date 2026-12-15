package nl.juiced.guhs.feature.guhscape.gevecht;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

// STUB golf3: de lead verwijdert dit bij het samenvoegen
/**
 * STUB (skills-dorp) of the gevecht agent's damage API, exactly the shape of CONTRACT_GOLF3.md: no prayers, no gear. Only so the
 * skills-dorp branch compiles and its agility falls / thieving slaps can be tested on their own.
 */
public final class GsSchade {
    private GsSchade() {
    }

    /** Real damage on a player: hitsplat, Levenspunten down, fainting at 0. Returns the damage really done. */
    public static int opSpeler(ServerPlayer p, @Nullable Entity bron, int schade, GsAanvalType type) {
        int hp = GsGevecht.hp(p);
        int echt = Math.max(0, Math.min(schade, hp));
        hp -= echt;
        GsSpelerData.van(p).hp = hp;
        GsGevecht.splat(p, echt, echt > 0 ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, hp, GsGevecht.maxHp(p));
        if (hp <= 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.flauw");
            GsKern.naarSpawn(p);
        }
        return echt;
    }

    /** NPC roll (STUB: always a hit of 0..max), then {@link #opSpeler}. */
    public static int npcValtAan(Entity bron, GsMonsterStats s, ServerPlayer p, GsAanvalType type, int maxHit) {
        return opSpeler(p, bron, p.getRandom().nextInt(Math.max(0, maxHit) + 1), type);
    }
}
