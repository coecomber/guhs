// STUB golf3: de lead verwijdert dit bij het samenvoegen
package nl.juiced.guhs.feature.guhscape.gevecht;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * STUB (contract golf 3, owner: gevecht): just enough for the ritme arena. No prayers yet (nothing protects), no gear: the
 * damage lands as given, with a hitsplat, and at 0 the guh faints (kern: back to Knabbelstede).
 */
public final class GsSchade {
    private GsSchade() {
    }

    /** Real damage on a player: prayers (none in this stub), hitsplat, fainting. Returns the damage dealt. */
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

    /** NPC roll: hit chance against the player's defence (no gear in this stub), then 0..max; then {@link #opSpeler}. */
    public static int npcValtAan(Entity bron, GsMonsterStats s, ServerPlayer p, GsAanvalType type, int maxHit) {
        double ar = (s.aanval() + 9) * 64.0, dr = (GsSkills.level(p, GsSkill.VERDEDIGING) + 8) * 64.0;
        int schade = type == GsAanvalType.ONWEERBAAR || p.getRandom().nextDouble() < GsGevecht.raakKans(ar, dr)
                ? p.getRandom().nextInt(maxHit + 1) : 0;
        return opSpeler(p, bron, schade, type);
    }
}
