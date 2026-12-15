package nl.juiced.guhs.feature.guhscape.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * Guhscape quests, per player (own attachment {@code guhs:gs_quests}, kept on death, saved in player.dat): per quest id a small
 * tag {@code {s: status 0/1/2, st: step, t: {counter: n}}}, the quest being followed, and {@code boer}: the player's own farm
 * state (grain in the hopper, flour in the bin...). Quests that were never touched are not stored.
 */
public final class GsQuestData implements ValueIOSerializable {
    CompoundTag quests = new CompoundTag();
    String gevolgd = "";
    CompoundTag boer = new CompoundTag();

    public static GsQuestData van(Player p) {
        return p.getData(GsQuestFeature.DATA.get());
    }

    /** The live tag of one quest (created when missing). */
    CompoundTag quest(String id) {
        CompoundTag t = quests.getCompoundOrEmpty(id);
        if (!quests.contains(id)) {
            quests.put(id, t);
        }
        return t;
    }

    boolean heeft(String id) {
        return quests.contains(id);
    }

    /** The player's own farm state (live tag). */
    public CompoundTag boer() {
        return boer;
    }

    @Override
    public void serialize(ValueOutput out) {
        out.store("q", CompoundTag.CODEC, quests);
        out.putString("volg", gevolgd);
        out.store("boer", CompoundTag.CODEC, boer);
    }

    @Override
    public void deserialize(ValueInput in) {
        quests = in.read("q", CompoundTag.CODEC).orElse(new CompoundTag());
        gevolgd = in.getStringOr("volg", "");
        boer = in.read("boer", CompoundTag.CODEC).orElse(new CompoundTag());
    }
}
