package nl.juiced.guhs.feature.guhscape.quest;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * One quest (MECHANIEK 13). A quest is code: it says what its journal reads and what the tracker shows for a player right now,
 * from the player's progress ({@link GsQuests#stap}, {@link GsQuests#teller}) and whatever it likes to look at (the 28 slots...).
 * Register it once with {@link GsQuests#registreer}. For a plain list of steps (the Guhschool) use {@link GsStappenQuest}.
 */
public abstract class GsQuest {
    public final String id;
    public final int questPunten;

    protected GsQuest(String id, int questPunten) {
        this.id = id;
        this.questPunten = questPunten;
    }

    public abstract Component naam();

    /** Requirements to start (and to follow it in the tracker). */
    public List<GsQuestEis> eisen() {
        return List.of();
    }

    /** What finishing gives (the quest points are added by {@link GsQuests#klaar} itself). */
    public List<GsQuestBeloning> beloningen() {
        return List.of();
    }

    /** The heading in the quest list it sits under ("Knabbelstede", "Guhschool"). */
    public Component groep() {
        return GsQT.T("groep.knabbelstede", "Knabbelstede");
    }

    /** Shown in the quest list at all? (The Guhschool hides itself once done, e.g.) */
    public boolean inLijst(ServerPlayer p) {
        return true;
    }

    /** The journal, top to bottom; done lines are struck through. */
    public abstract List<Regel> dagboek(ServerPlayer p);

    /** What the tracker shows for this player now (null: nothing, e.g. done). */
    @Nullable
    public abstract Tracker tracker(ServerPlayer p);

    // ---- what the client draws ------------------------------------------------------------------------------------------------

    /** A journal line; {@code klaar} = struck through. */
    public record Regel(Component tekst, boolean klaar) {
        public static Regel van(Component c) {
            return new Regel(c, false);
        }
    }

    /** A tick-list line of the tracker ("Eieren: 1/1"); {@code klaar} = green with a tick. */
    public record Vink(Component tekst, boolean klaar) {
    }

    /** Where the arrows point: a spot in the world, and the entity there if it moves (-1: none). */
    public record Doel(Vec3 pos, int entity) {
        public static Doel op(Vec3 pos) {
            return new Doel(pos, -1);
        }
    }

    /** The tracker box: the current step, the tick list, and the target (null: no arrow). */
    public record Tracker(Component stap, List<Vink> lijst, @Nullable Doel doel) {
    }
}
