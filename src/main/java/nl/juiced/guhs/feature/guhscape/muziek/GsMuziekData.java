package nl.juiced.guhs.feature.guhscape.muziek;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * Guhscape music, per player (own attachment {@code guhs:gs_muziek}, kept on death; saved in player.dat next to kern's
 * {@code gs_speler}): the tracks this player unlocked, by id (so a renamed/removed track never shifts the others). The tracks
 * that are free from the start ({@link GsMuziekNummer#standaardVrij()}) are not stored.
 */
public final class GsMuziekData implements ValueIOSerializable {
    private static final Codec<List<String>> IDS = Codec.STRING.listOf();

    final Set<String> vrij = new LinkedHashSet<>();

    public static GsMuziekData van(Player p) {
        return p.getData(GsMuziekFeature.DATA.get());
    }

    public boolean isVrij(GsMuziekNummer n) {
        return n.standaardVrij() || vrij.contains(n.id());
    }

    @Override
    public void serialize(ValueOutput out) {
        out.store("vrij", IDS, new ArrayList<>(vrij));
    }

    @Override
    public void deserialize(ValueInput in) {
        vrij.clear();
        vrij.addAll(in.read("vrij", IDS).orElse(List.of()));
    }
}
