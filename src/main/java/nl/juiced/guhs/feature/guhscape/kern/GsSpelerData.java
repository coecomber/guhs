package nl.juiced.guhs.feature.guhscape.kern;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;

/**
 * Guhscape: everything the game keeps per player, as one player attachment ({@code guhs:gs_speler}, kept on death). It lives in
 * the same player.dat as the live inventory, so the stashed survival inventory and the live one can never get out of step.
 * <ul>
 *   <li>{@link #binnen}: is the survival inventory stashed right now ({@link GsInventarisWissel})</li>
 *   <li>{@link #opgeborgen}: the stashed survival inventory (raw item tags with their slot), {@link #gevonden}: items that did
 *   not fit back (handed out as soon as there is room outside Guhscape)</li>
 *   <li>{@link #terug}: where the player came from (dimension + position), {@link #plek}: where they were in Guhscape</li>
 *   <li>{@link #skillsTag()} / {@link #inventarisTag()}: reserved for the ui slice (skills XP and the 28-slot inventory)</li>
 *   <li>{@link #hp}, {@link #rennen}: the Levenspunten right now and the run toggle</li>
 * </ul>
 */
public final class GsSpelerData implements ValueIOSerializable {
    private static final Codec<List<CompoundTag>> TAGS = CompoundTag.CODEC.listOf();

    public boolean binnen;
    public final List<CompoundTag> opgeborgen = new ArrayList<>();
    public final List<CompoundTag> gevonden = new ArrayList<>();
    public int opgeborgenSlot;
    public CompoundTag terug = new CompoundTag();
    public CompoundTag plek = new CompoundTag();
    private CompoundTag skills = new CompoundTag();
    private CompoundTag inventaris = new CompoundTag();
    /** Current Levenspunten (-1 = not set yet: full). */
    public int hp = -1;
    public boolean rennen;
    public boolean ooitIngelogd;

    public static GsSpelerData van(ServerPlayer p) {
        return p.getData(GuhscapeFeature.SPELER.get());
    }

    /** The same for any player (client side: only the defaults, nothing is synced). */
    public static GsSpelerData van(Player p) {
        return p.getData(GuhscapeFeature.SPELER.get());
    }

    // --- reserved for the ui slice ------------------------------------------------------------------------------------------

    /** The skills' XP (ui: GsSkills). Live tag: change it in place or replace it with {@link #skillsTag(CompoundTag)}. */
    public CompoundTag skillsTag() {
        return skills;
    }

    public void skillsTag(CompoundTag t) {
        skills = t == null ? new CompoundTag() : t;
    }

    /** The 28-slot Guhscape inventory (ui: GsInventaris). Live tag, as {@link #skillsTag()}. */
    public CompoundTag inventarisTag() {
        return inventaris;
    }

    public void inventarisTag(CompoundTag t) {
        inventaris = t == null ? new CompoundTag() : t;
    }

    // --- saving -------------------------------------------------------------------------------------------------------------

    @Override
    public void serialize(ValueOutput out) {
        out.putBoolean("binnen", binnen);
        out.store("opgeborgen", TAGS, new ArrayList<>(opgeborgen));
        out.store("gevonden", TAGS, new ArrayList<>(gevonden));
        out.putInt("opgeborgen_slot", opgeborgenSlot);
        out.store("terug", CompoundTag.CODEC, terug);
        out.store("plek", CompoundTag.CODEC, plek);
        out.store("skills", CompoundTag.CODEC, skills);
        out.store("inventaris", CompoundTag.CODEC, inventaris);
        out.putInt("hp", hp);
        out.putBoolean("rennen", rennen);
        out.putBoolean("ooit", ooitIngelogd);
    }

    @Override
    public void deserialize(ValueInput in) {
        binnen = in.getBooleanOr("binnen", false);
        opgeborgen.clear();
        opgeborgen.addAll(in.read("opgeborgen", TAGS).orElse(List.of()));
        gevonden.clear();
        gevonden.addAll(in.read("gevonden", TAGS).orElse(List.of()));
        opgeborgenSlot = in.getIntOr("opgeborgen_slot", 0);
        terug = in.read("terug", CompoundTag.CODEC).orElse(new CompoundTag());
        plek = in.read("plek", CompoundTag.CODEC).orElse(new CompoundTag());
        skills = in.read("skills", CompoundTag.CODEC).orElse(new CompoundTag());
        inventaris = in.read("inventaris", CompoundTag.CODEC).orElse(new CompoundTag());
        hp = in.getIntOr("hp", -1);
        rennen = in.getBooleanOr("rennen", false);
        ooitIngelogd = in.getBooleanOr("ooit", false);
    }
}
