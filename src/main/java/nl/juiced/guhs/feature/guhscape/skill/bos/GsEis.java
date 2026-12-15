package nl.juiced.guhs.feature.guhscape.skill.bos;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * A level requirement ("Vereist: 20 Vissen"): public data for the tooltip at the mouse (wereldbeeld) and for the actions themselves.
 * See {@link GsBosEisen} for every requirement of the skills-bos package.
 */
public record GsEis(GsSkill skill, int level) {
    /** "Vereist: 20 Vissen" (the tooltip colours it red/green itself). */
    public Component tekst() {
        return Component.translatable("gui.guhs.guhscape.bos.vereist", level, skill.naam());
    }

    /** Does this player have it (current level)? */
    public boolean heeft(ServerPlayer p) {
        return nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, skill) >= level;
    }

    /** The message when you lack it: "Je hebt Vissen-level 20 nodig om dit te doen." */
    public Component nietGenoeg() {
        return Component.translatable("gui.guhs.guhscape.bos.te_laag", skill.naam(), level);
    }

    /**
     * MECHANIEK 4.1: the success chance at level {@code lv} between {@code laag} (level 1) and {@code hoog} (level 99), both in
     * 256ths; the level is capped at 120.
     */
    public static double kans(int laag, int hoog, int lv) {
        int l = Math.max(1, Math.min(120, lv));
        return Math.min(1.0, (1 + Math.floor((laag * (99.0 - l) + hoog * (l - 1.0)) / 98.0 + 0.5)) / 256.0);
    }
}
