package nl.juiced.guhs.feature.guhscape.poppetje;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * The poppetje of one player, as its own player attachment ({@code guhs:gs_poppetje}, kept on death; kern's
 * {@code GsSpelerData} is not touched). {@link #gemaakt}: the player went through the creator once (after that, logging in goes
 * straight in). Saved by id: see {@link GsUiterlijk}.
 */
public final class GsPoppetjeData implements ValueIOSerializable {
    public GsUiterlijk uiterlijk = GsUiterlijk.STANDAARD;
    public boolean gemaakt;

    public static GsPoppetjeData van(Player p) {
        return p.getData(GsPoppetjeFeature.POPPETJE.get());
    }

    @Override
    public void serialize(ValueOutput out) {
        GsUiterlijk u = uiterlijk.geldig();
        out.putString("vacht", u.vachtSoort().id());
        out.putString("oren", u.orenId());
        out.putString("outfit", u.outfitSoort().id());
        out.putBoolean("gemaakt", gemaakt);
    }

    @Override
    public void deserialize(ValueInput in) {
        uiterlijk = new GsUiterlijk(GsUiterlijk.vachtIndex(in.getStringOr("vacht", "")), GsUiterlijk.orenIndex(in.getStringOr("oren", "")),
                GsUiterlijk.outfitIndex(in.getStringOr("outfit", "")));
        gemaakt = in.getBooleanOr("gemaakt", false);
    }
}
