package nl.juiced.guhs.feature.guhscape.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Combat in game ticks (the POC version: melee only, no gear yet). A hit rolls accuracy from Aanvallen against the defender's
 * Verdediging, then a damage from 0 to the max hit (from Kracht). Every hit shows a hitsplat ({@link GsPayloads.Splat}: red with
 * the damage, blue for a miss) and the HP bar above the defender. XP per damage: 4 Aanvallen + 1.33 Levenspunten (times the
 * skills' RATE). The player's Levenspunten live in {@link GsSpelerData#hp}; at 0 the guh faints and wakes at the spawn.
 */
public final class GsGevecht {
    /** Unarmed attack speed (game ticks). */
    public static final int SPELER_AANVAL_TICKS = 4;
    /** One Levenspunt back every this many game ticks (one minute). */
    public static final int HERSTEL_TICKS = 100;

    private GsGevecht() {
    }

    public static int maxHp(ServerPlayer p) {
        return Math.max(10, GsSkills.level(p, GsSkill.LEVENSPUNTEN));
    }

    public static int hp(ServerPlayer p) {
        int hp = GsSpelerData.van(p).hp;
        return hp < 0 ? maxHp(p) : Math.min(hp, maxHp(p));
    }

    public static void heel(ServerPlayer p) {
        GsSpelerData.van(p).hp = maxHp(p);
    }

    /** Every game tick: a little health back now and then. */
    public static void tickSpeler(ServerPlayer p, long nu) {
        if (nu % HERSTEL_TICKS == 0) {
            int hp = hp(p);
            if (hp < maxHp(p)) {
                GsSpelerData.van(p).hp = hp + 1;
            }
        }
    }

    /** The hit chance from an attack roll and a defence roll (MECHANIEK.md 5.3). */
    public static double raakKans(double ar, double dr) {
        return ar > dr ? 1 - (dr + 2) / (2 * (ar + 1)) : ar / (2 * (dr + 1));
    }

    /**
     * The player hits this chicken (one attack; unarmed, style "Precies": +3 Aanvallen, XP 4 Aanvallen + 1.33 Levenspunten per
     * damage, no gear yet). Accuracy and max hit as MECHANIEK.md 5.3 / 5.4; a hit is never 0 (a miss is the blue 0).
     */
    public static void spelerRaakt(ServerPlayer p, GsKip kip) {
        ServerLevel level = (ServerLevel) kip.level();
        RandomSource r = p.getRandom();
        int aanval = GsSkills.level(p, GsSkill.AANVALLEN), kracht = GsSkills.level(p, GsSkill.KRACHT);
        double ar = (aanval + 3 + 8) * 64.0, dr = (GsKip.VERDEDIGING + 9) * 64.0;
        int max = (int) Math.floor(0.5 + (kracht + 8) * 64.0 / 640.0);
        boolean raak = r.nextDouble() < raakKans(ar, dr);
        int schade = raak ? Math.max(1, r.nextInt(max + 1)) : 0;
        schade = Math.min(schade, kip.hp);
        kip.hp -= schade;
        p.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), schade > 0 ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK,
                SoundSource.PLAYERS, 0.7f, 1.0f);
        if (kip.doelwit == null) {
            kip.doelwit = p.getUUID();
            kip.aanvalKlaar = Math.max(kip.aanvalKlaar, nl.juiced.guhs.feature.guhscape.kern.GsTick.nu() + 1);
        }
        splat(kip, schade, schade > 0 ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, kip.hp, GsKip.MAX_HP);
        if (schade > 0) {
            GsSkills.geefXp(p, GsSkill.AANVALLEN, 4.0 * schade);
            GsSkills.geefXp(p, GsSkill.LEVENSPUNTEN, 1.33 * schade);
        }
        kip.invulnerableTime = 0;
        if (kip.hp <= 0) {
            kip.doelwit = p.getUUID();
            kip.hurtServer(level, level.damageSources().generic(), Float.MAX_VALUE);   // (dies: vanilla tilt, sound)
        } else if (schade > 0) {
            kip.hurtServer(level, level.damageSources().generic(), 0.01f);   // (only the red flash and the cluck)
        }
    }

    /** The chicken pecks the player (NPC attack roll vs the player's defence roll, max hit {@link GsKip#MAX_HIT}). */
    static void kipPikt(GsKip kip, ServerPlayer p) {
        RandomSource r = kip.getRandom();
        double ar = (GsKip.AANVAL + 9) * 64.0, dr = (GsSkills.level(p, GsSkill.VERDEDIGING) + 8) * 64.0;
        int schade = r.nextDouble() < raakKans(ar, dr) ? Math.max(1, r.nextInt(GsKip.MAX_HIT + 1)) : 0;
        int hp = hp(p);
        schade = Math.min(schade, hp);
        hp -= schade;
        GsSpelerData.van(p).hp = hp;
        kip.level().playSound(null, kip.getX(), kip.getY(), kip.getZ(), SoundEvents.CHICKEN_STEP.value(), SoundSource.NEUTRAL, 0.7f, 1.6f);
        splat(p, schade, schade > 0 ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, hp, maxHp(p));
        if (hp <= 0) {
            kip.doelwit = null;
            GsBericht.stuur(p, "gui.guhs.guhscape.flauw");
            GsKern.naarSpawn(p);
        }
    }

    /** A hitsplat (and the HP bar) on this entity, for everyone who sees it. */
    public static void splat(Entity e, int schade, int soort, int hp, int max) {
        GsPayloads.stuurRond(e, new GsPayloads.Splat(e.getId(), schade, soort, hp, max));
    }
}
