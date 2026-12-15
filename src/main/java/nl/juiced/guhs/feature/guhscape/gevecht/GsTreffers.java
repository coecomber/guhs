package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape combat: the hits on their way (MECHANIEK 1.2 phase 5 and 5.6). Accuracy and damage are rolled at the attack; the hit
 * lands {@code delay} ticks later (melee 0: the same tick, after every player and monster acted). A monster's projectile checks the
 * protection prayer at landing ({@link GsSchade#opSpeler}), so switching prayer while it flies works.
 */
public final class GsTreffers {
    /** A hit that lands at tick {@link #tick}. */
    interface Treffer {
        long tick();

        void land(ServerLevel level, long nu);
    }

    private static final List<Treffer> RIJ = new ArrayList<>();

    private GsTreffers() {
    }

    static void plan(Treffer t) {
        RIJ.add(t);
    }

    /** Phase 5: every hit due lands, in the order they were planned. */
    public static void landen(ServerLevel level, long nu) {
        List<Treffer> nu_ = new ArrayList<>();
        for (Iterator<Treffer> it = RIJ.iterator(); it.hasNext();) {
            Treffer t = it.next();
            if (t.tick() <= nu) {
                nu_.add(t);
                it.remove();
            }
        }
        for (Treffer t : nu_) {
            t.land(level, nu);
        }
    }

    public static int open() {
        return RIJ.size();
    }

    /** A player's hit on a monster. {@code naLanden}: an extra effect after it landed (freeze, arrows on the ground...). */
    record SpelerTreffer(long tick, UUID speler, Entity doel, int schade, boolean raak, GsWapenSoort.StijlSoort soort,
                         @Nullable java.util.function.BiConsumer<ServerPlayer, Integer> naLanden) implements Treffer {
        @Override
        public void land(ServerLevel level, long nu) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(speler);
            if (!(doel instanceof GsVechter v) || doel.isRemoved() || v.gsHp() <= 0) {
                if (p != null && naLanden != null) {
                    naLanden.accept(p, -1);
                }
                return;
            }
            int hp = v.gsHp();
            int echt = Math.max(0, Math.min(v.gsDemp(schade), hp));   // (golf 4: a protected boss lets nothing through)
            v.gsZetHp(hp - echt);
            GsGevecht.splat(doel, echt, raak ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, hp - echt, v.gsStats().maxHp());
            if (p != null) {
                if (echt > 0 && v.gsGeeftXp()) {
                    geefXp(p, soort, echt);
                }
                GsGevechtData.van(p).gevechtTot = nu + 8;
                GsGevechtData.van(p).laatsteVijand = doel.getId();   // (single combat: others leave this player alone)
                v.gsGeraakt(p, echt, soort);
                if (naLanden != null) {
                    naLanden.accept(p, echt);
                }
                if (v.gsHp() <= 0) {
                    v.gsDood(p);
                }
            }
        }
    }

    /** A monster's projectile on a player (rolled already; the protection prayer counts at landing). */
    record NpcTreffer(long tick, Entity bron, UUID speler, int schade, GsAanvalType type) implements Treffer {
        @Override
        public void land(ServerLevel level, long nu) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(speler);
            if (p != null && p.level() == level && !bron.isRemoved()) {
                GsSchade.opSpeler(p, bron, schade, type);
            }
        }
    }

    /** Combat XP for real damage (MECHANIEK 5.2; base XP, GsSkills applies the RATE). Spell base XP is given at the cast. */
    static void geefXp(ServerPlayer p, GsWapenSoort.StijlSoort soort, int schade) {
        boolean afstand = GsUitrusting.wapen(p).afstand();
        switch (soort) {
            case PRECIES -> GsSkills.geefXp(p, afstand ? GsSkill.BOOGSCHIETEN : GsSkill.AANVALLEN, 4.0 * schade);
            case AGRESSIEF -> GsSkills.geefXp(p, GsSkill.KRACHT, 4.0 * schade);
            case VERDEDIGEND -> GsSkills.geefXp(p, GsSkill.VERDEDIGING, 4.0 * schade);
            case GECONTROLEERD -> {
                GsSkills.geefXp(p, GsSkill.AANVALLEN, 1.33 * schade);
                GsSkills.geefXp(p, GsSkill.KRACHT, 1.33 * schade);
                GsSkills.geefXp(p, GsSkill.VERDEDIGING, 1.33 * schade);
            }
            case SNEL -> GsSkills.geefXp(p, GsSkill.BOOGSCHIETEN, 4.0 * schade);
            case LANGEAFSTAND -> {
                GsSkills.geefXp(p, GsSkill.BOOGSCHIETEN, 2.0 * schade);
                GsSkills.geefXp(p, GsSkill.VERDEDIGING, 2.0 * schade);
            }
            case SPREUK -> GsSkills.geefXp(p, GsSkill.MAGIE, 2.0 * schade);
            case SPREUK_VERDEDIGEND -> {
                GsSkills.geefXp(p, GsSkill.MAGIE, 1.33 * schade);
                GsSkills.geefXp(p, GsSkill.VERDEDIGING, 1.0 * schade);
            }
        }
        GsSkills.geefXp(p, GsSkill.LEVENSPUNTEN, 1.33 * schade);
        GsGevechtData.van(p).vuil = true;   // (levels and combat level in the tabs)
    }
}
