package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * One requirement of a quest (MECHANIEK 13): a skill level, another quest done, a total of quest points or a combat level.
 * {@code boostbaar} is kept for the gevecht slice's boosts (read as the plain level for now).
 */
public sealed interface GsQuestEis {
    boolean voldaan(ServerPlayer p);

    /** "Boogschieten 10" / "Klaar: De Vlaaibelasting" (the list colours it red / green). */
    Component tekst();

    static GsQuestEis skill(GsSkill s, int level) {
        return new Skill(s, level, false);
    }

    static GsQuestEis quest(String id) {
        return new Quest(id);
    }

    static GsQuestEis punten(int qp) {
        return new Punten(qp);
    }

    static GsQuestEis gevecht(int level) {
        return new Gevecht(level);
    }

    record Skill(GsSkill skill, int level, boolean boostbaar) implements GsQuestEis {
        @Override
        public boolean voldaan(ServerPlayer p) {
            return GsSkills.level(p, skill) >= level;
        }

        @Override
        public Component tekst() {
            return T("eis.skill", "%s %s", level, skill.naam());
        }
    }

    record Quest(String id) implements GsQuestEis {
        @Override
        public boolean voldaan(ServerPlayer p) {
            return GsQuests.status(p, id) == GsQuestStatus.KLAAR;
        }

        @Override
        public Component tekst() {
            GsQuest q = GsQuests.quest(id);
            return T("eis.quest", "Klaar: %s", q == null ? Component.literal(id) : q.naam());
        }
    }

    record Punten(int qp) implements GsQuestEis {
        @Override
        public boolean voldaan(ServerPlayer p) {
            return GsQuests.questPunten(p) >= qp;
        }

        @Override
        public Component tekst() {
            return T("eis.punten", "%s questpunten", qp);
        }
    }

    record Gevecht(int level) implements GsQuestEis {
        @Override
        public boolean voldaan(ServerPlayer p) {
            return GsSkills.gevechtsLevel(GsSkills.alle(p)) >= level;
        }

        @Override
        public Component tekst() {
            return T("eis.gevecht", "Gevechtslevel %s", level);
        }
    }
}
