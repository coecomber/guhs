package nl.juiced.guhs.feature.guhscape.gevecht;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape combat: the special attacks (ronde 11-14: "speciale aanval, spec-balk bij de minimap"). Energy 0..100 % (kept in tenths),
 * back 10 % every {@link #LAAD_TICKS} game ticks. A weapon with a special has its id in {@link GsItemStats#spec()}; switching the bar
 * on (tab Gevecht or the orb) makes the next attack the special, if there is energy for it. Own specials, OSRS-shaped:
 * <ul>
 *   <li>{@code dubbele_prik} (stalen dolk, 25 %): two quick stabs at once, each +15 % accuracy and +15 % damage.</li>
 *   <li>{@code vahoegzwaai} (stalen langzwaard, 25 %): one big swing, +25 % damage.</li>
 *   <li>{@code bijlbrul} (stalen strijdbijl, 100 %, instant): the guh roars; Aanvallen, Verdediging, Boogschieten and Magie -10 %,
 *   Kracht +10 plus a quarter of what was lost.</li>
 *   <li>{@code dubbelschot} (eiken kortboog, 55 %): two arrows at once, a bit less accurate.</li>
 * </ul>
 */
public final class GsSpec {
    public static final int LAAD_TICKS = 50;

    private GsSpec() {
    }

    /** The energy cost in tenths of a percent, 0 = not a special. */
    public static int kosten(@Nullable String spec) {
        if (spec == null) {
            return 0;
        }
        return switch (spec) {
            case "dubbele_prik", "vahoegzwaai" -> 250;
            case "dubbelschot" -> 550;
            case "bijlbrul" -> 1000;
            default -> 0;
        };
    }

    public static boolean direct(@Nullable String spec) {
        return "bijlbrul".equals(spec);
    }

    @Nullable
    public static String vanWapen(ServerPlayer p) {
        GsItemStats s = GsUitrusting.stats(GsUitrusting.wapenStapel(p));
        return s == null ? null : s.spec();
    }

    /** Phase 4a: energy back. */
    static void tick(GsGevechtData d) {
        if (d.spec >= 1000) {
            d.specTeller = 0;
            return;
        }
        if (++d.specTeller >= LAAD_TICKS) {
            d.specTeller = 0;
            d.spec = Math.min(1000, d.spec + 100);
            d.vuil = true;
        }
    }

    /** A click on the bar / the orb (phase 1): on/off; an instant special happens right away. */
    static void wissel(ServerPlayer p, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        String spec = vanWapen(p);
        if (spec == null) {
            d.specAan = false;
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.spec_geen");
            d.vuil = true;
            return;
        }
        if (d.specAan) {
            d.specAan = false;
            d.vuil = true;
            return;
        }
        if (d.spec < kosten(spec)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.spec_te_weinig");
            return;
        }
        if (direct(spec)) {
            d.spec -= kosten(spec);
            bijlbrul(p);
            d.vuil = true;
            return;
        }
        d.specAan = true;
        d.vuil = true;
    }

    /** The attack of a special: -1 = no special now (no energy / not this weapon): the normal attack goes. */
    static int probeer(ServerPlayer p, Entity doel, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        String spec = vanWapen(p);
        d.specAan = false;
        d.vuil = true;
        if (spec == null || direct(spec) || d.spec < kosten(spec) || !(doel instanceof GsVechter v)) {
            if (spec != null && d.spec < kosten(spec)) {
                GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.spec_te_weinig");
            }
            return -1;
        }
        GsWapenSoort w = GsUitrusting.wapen(p);
        GsWapenSoort.Stijl stijl = GsUitrusting.stijl(p);
        int snelheid = Math.max(1, w.snelheid - (stijl.soort() == GsWapenSoort.StijlSoort.SNEL ? 1 : 0));
        switch (spec) {
            case "dubbele_prik" -> {
                for (int i = 0; i < 2; i++) {
                    GsSpelerAanval.Rol r = GsSpelerAanval.melee(p, v, stijl.type(), 1.15, 1.15);
                    GsSpelerAanval.plan(p, doel, nu, 0, r, stijl.soort(), null);
                }
                GsSpelerAanval.zwaai(p, true);
            }
            case "vahoegzwaai" -> {
                GsSpelerAanval.Rol r = GsSpelerAanval.melee(p, v, stijl.type(), 1.0, 1.25);
                GsSpelerAanval.plan(p, doel, nu, 0, r, stijl.soort(), null);
                GsSpelerAanval.zwaai(p, true);
            }
            case "dubbelschot" -> {
                if (!GsBoog.schiet(p, doel, nu, 0.9, 1.0) || !GsBoog.schiet(p, doel, nu, 0.9, 1.0)) {
                    return -1;
                }
            }
            default -> {
                return -1;
            }
        }
        d.spec -= kosten(spec);
        effect(p, doel);
        return snelheid;
    }

    private static void bijlbrul(ServerPlayer p) {
        int verlies = 0;
        for (GsSkill s : new GsSkill[] {GsSkill.AANVALLEN, GsSkill.VERDEDIGING, GsSkill.BOOGSCHIETEN, GsSkill.MAGIE}) {
            int weg = GsBoosts.effectief(p, s) / 10;
            verlies += weg;
            GsBoosts.boost(p, s, -weg, 0);
        }
        int plus = 10 + verlies / 4;
        GsBoosts.boost(p, GsSkill.KRACHT, plus, plus);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.spec_bijlbrul", GsBoosts.effectief(p, GsSkill.KRACHT),
                GsSkills.level(p, GsSkill.KRACHT)));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.6f, 1.6f);
        effect(p, p);
    }

    private static void effect(ServerPlayer p, Entity doel) {
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANTED_HIT, doel.getX(), doel.getY() + doel.getBbHeight() * 0.6, doel.getZ(), 14, 0.3, 0.3, 0.3, 0.2);
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 1.3f);
        }
    }
}
