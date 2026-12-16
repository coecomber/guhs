package nl.juiced.guhs.feature.guhscape.gevecht;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape combat (contract golf 3): damage on a player.
 * <ul>
 *   <li>{@link #opSpeler}: the real damage. A monster's hit of a kind the player prays against is 0 (100 %, MECHANIEK 5.10), except
 *   ONWEERBAAR. Then the HP drops, the hitsplat shows, "in combat" for 8 ticks, Opkikker (below 10 %: heal 25 % of the Gebed level,
 *   prayer to 0), auto retaliate, and at 0 the guh faints (Laatste Pruttel hits back around it first).</li>
 *   <li>{@link #npcValtAan}: a monster's attack roll against the player's defence roll + gear (MECHANIEK 5.3), on a hit 1..max,
 *   then {@link #opSpeler}.</li>
 * </ul>
 */
public final class GsSchade {
    /** Places that catch their own faints (a dungeon's entrance...): true = it put the player somewhere itself (with full HP). */
    public static final java.util.List<java.util.function.Predicate<ServerPlayer>> FLAUW_PLEKKEN = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** The dice of combat (game tests may swap it for a seeded one). */
    public static RandomSource rnd = RandomSource.create();

    private GsSchade() {
    }

    /** Contract: the real damage on a player. Returns the damage really done. */
    public static int opSpeler(ServerPlayer p, @Nullable Entity bron, int schade, GsAanvalType type) {
        long nu = GsTick.nu();
        boolean vanMonster = bron != null && !(bron instanceof Player);
        if (vanMonster && type != GsAanvalType.ONWEERBAAR && GsGebeden.beschermt(p, type)) {
            schade = 0;
        }
        int max = GsGevecht.maxHp(p);
        int hp = GsGevecht.hp(p);
        int echt = Math.max(0, Math.min(schade, hp));
        hp -= echt;
        GsSpelerData.van(p).hp = hp;
        GsGevechtData d = GsGevechtData.van(p);
        d.gevechtTot = nu + 8;
        if (bron != null) {
            d.laatsteVijand = bron.getId();
        }
        GsGevecht.splat(p, echt, echt > 0 ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, hp, max);
        if (echt > 0) {
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.5f, 1.2f);
        }
        if (hp > 0 && hp * 10 < max && GsGebeden.actief(p, GsGebeden.Gebed.OPKIKKER)) {
            int heel = Math.max(1, GsGebeden.max(p) / 4);
            hp = Math.min(max, hp + heel);
            GsSpelerData.van(p).hp = hp;
            d.gebedPunten = 0;
            GsGebeden.allesUit(p);
            GsGevecht.splat(p, heel, GsPayloads.SPLAT_HEEL, hp, max);
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.opkikker");
        }
        if (hp <= 0) {
            flauw(p);
            return echt;
        }
        if (bron instanceof GsVechter && d.terugslaan) {
            terugslaan(p, bron);
        }
        return echt;
    }

    /** Contract: a monster attacks a player: accuracy against the player's defence + gear, then 1..max on a hit. */
    public static int npcValtAan(Entity bron, GsMonsterStats s, ServerPlayer p, GsAanvalType type, int maxHit) {
        return opSpeler(p, bron, rol(s, p, type, maxHit), type);
    }

    /** Only the roll (for projectiles: rolled at the attack, landed later). */
    public static int rol(GsMonsterStats s, ServerPlayer p, GsAanvalType type, int maxHit) {
        int npcLevel = type == GsAanvalType.BOOG ? s.boog() : type == GsAanvalType.MAGIE ? s.magie() : s.aanval();
        long ar = GsFormules.npcWorp(npcLevel, 0);
        long dr = verdedigingsWorp(p, type);
        boolean raak = rnd.nextDouble() < GsFormules.raakKans(ar, dr);
        return raak && maxHit > 0 ? Math.max(1, rnd.nextInt(maxHit + 1)) : 0;
    }

    /** The player's defence roll against this kind of attack (MECHANIEK 5.3). */
    public static long verdedigingsWorp(ServerPlayer p, GsAanvalType type) {
        int stijlD = GsUitrusting.stijl(p).soort().verdPlus();
        double gD = GsGebeden.factor(p, 2), gM = GsGebeden.factor(p, 5);
        int verd = GsBoosts.effectief(p, GsSkill.VERDEDIGING);
        int[] bonus = GsUitrusting.bonussen(p);
        if (type == GsAanvalType.MAGIE) {
            int eff = GsFormules.magieVerdEffectief(GsBoosts.effectief(p, GsSkill.MAGIE), gM, verd, gD, stijlD);
            return GsFormules.worp(eff, bonus[GsItemStats.V_MAGIE]);
        }
        return GsFormules.worp(GsFormules.effectief(verd, gD, stijlD), bonus[GsItemStats.V_STEEK + type.bonusIndex()]);
    }

    /** Auto retaliate: only when the player is idle or skilling (not while walking under a click). */
    static void terugslaan(ServerPlayer p, Entity bron) {
        GsActie eerste = GsTick.loper(p).rij.peekFirst();
        if (eerste == null || eerste instanceof GsActies.Hak) {
            GsTick.vervang(p, new GsSpelerAanval.Vecht(bron));
        }
    }

    /** At 0 HP: Laatste Pruttel, then the guh faints and wakes in Knabbelstede (prayers off, boosts gone). */
    public static void flauw(ServerPlayer p) {
        if (GsGebeden.actief(p, GsGebeden.Gebed.LAATSTE_PRUTTEL) && p.level() instanceof ServerLevel sl) {
            int max = Math.max(1, GsGebeden.max(p) / 4);
            for (Entity e : sl.getEntities((Entity) null, new AABB(p.blockPosition()).inflate(1.5, 1, 1.5), e -> e instanceof GsVechter)) {
                GsVechter v = (GsVechter) e;
                if (v.gsHp() > 0) {
                    int s = Math.min(v.gsHp(), rnd.nextInt(max + 1));
                    v.gsZetHp(v.gsHp() - s);
                    GsGevecht.splat(e, s, s > 0 ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, v.gsHp(), v.gsStats().maxHp());
                    v.gsGeraakt(p, s);
                    if (v.gsHp() <= 0) {
                        v.gsDood(p);
                    }
                }
            }
        }
        GsGebeden.allesUit(p);
        GsBoosts.wis(p);
        GsGevechtData d = GsGevechtData.van(p);
        d.specAan = false;
        d.gevechtTot = 0;
        // (golf 4 samenvoeg: one message only: a place of its own (riool, practice arena, Guhschool) tells where you wake, else the general one)
        if (GsKern.isInGuhscape(p)) {
            if (FLAUW_PLEKKEN.stream().noneMatch(f -> f.test(p))) {   // (e.g. the riool: back at its entrance)
                if (!GsKern.naarSpawn(p)) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.flauw");
                }
            }
        } else {
            GsBericht.stuur(p, "gui.guhs.guhscape.flauw");
            GsGevecht.heel(p);
        }
        d.gebedPunten = -1;
        d.vuil = true;
    }
}
