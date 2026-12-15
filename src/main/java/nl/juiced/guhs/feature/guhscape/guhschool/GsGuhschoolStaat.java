package nl.juiced.guhs.feature.guhscape.guhschool;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * Where one player is with the Guhschool, as its own player attachment ({@code guhs:gs_guhschool}, kept on death; the kern's
 * {@code GsSpelerData} is not touched).
 * <ul>
 *   <li>{@link #staat}: {@link #NIEUW} (never been), {@link #BEZIG} (on the island), {@link #KLAAR} (took the boat),
 *   {@link #OVERGESLAGEN} (chose "Overslaan").</li>
 *   <li>{@link #gevraagd}: the "Rondleiding / Overslaan" choice was shown once.</li>
 *   <li>{@link #afgevinkt}: station steps that are done (ids as in guhscape/verhaal/GUHSCHOOL.md, e.g. {@code bos.hakken}); for
 *   the quest tracker later, nothing sets them yet except "praten" with a guide.</li>
 * </ul>
 */
public final class GsGuhschoolStaat implements ValueIOSerializable {
    public static final int NIEUW = 0, BEZIG = 1, KLAAR = 2, OVERGESLAGEN = 3;
    public int staat = NIEUW;
    public boolean gevraagd;
    public final Set<String> afgevinkt = new LinkedHashSet<>();

    public static GsGuhschoolStaat van(Player p) {
        return p.getData(GsGuhschool.STAAT.get());
    }

    /** Done with the school (boat or skipped): from now on Knabbelstede is home. */
    public boolean voorbij() {
        return staat == KLAAR || staat == OVERGESLAGEN;
    }

    @Override
    public void serialize(ValueOutput out) {
        out.putInt("staat", staat);
        out.putBoolean("gevraagd", gevraagd);
        out.putString("afgevinkt", String.join(",", afgevinkt));
    }

    @Override
    public void deserialize(ValueInput in) {
        staat = in.getIntOr("staat", NIEUW);
        gevraagd = in.getBooleanOr("gevraagd", false);
        afgevinkt.clear();
        for (String s : in.getStringOr("afgevinkt", "").split(",")) {
            if (!s.isBlank()) {
                afgevinkt.add(s);
            }
        }
    }
}
