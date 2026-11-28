package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * VW-CONTRA: the anchor's block entity. Saved: whether the frame was built ({@code Gebouwd}) and, for the Bubbelbatterijen,
 * the fill level of the 5 towers ({@code Vulling}, 0..4 each, default all full). Synced to the client (vanilla update packet).
 * No ticking at all: the frame is built through a server queue ({@link Contrapties#teBouwen}), the animation is client-side.
 */
public class ContraBlokEntity extends BlockEntity {
    public static final int TORENS = 5, VOL = 4;
    /** Client: the loaded anchors (for the client tick: particles + sounds near the player). */
    public static final Set<ContraBlokEntity> CLIENT = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    private boolean gebouwd;
    private final int[] vulling = {VOL, VOL, VOL, VOL, VOL};

    /** Client-only animation memory (e.g. where the Poortwachter's head looks), never saved. */
    public float kijkYaw, kijkPitch;
    public long kijkTijd = Long.MIN_VALUE;
    public int geluidFase = Integer.MIN_VALUE;
    /**
     * Z7-STAD client memory (never saved): which Vadswatt spot this is ("" = none), whether it is silent for this player, the
     * time its parts were frozen at, since when it runs again (seconds on the world clock; NaN = not known yet), the time the
     * models draw ({@link #tZicht}) and the battery towers' shown fill (0..4, rising slowly).
     */
    public String ankerId;
    public boolean stil, wasAan, bekend;
    public float bevroren, tZicht;
    public double aanSinds = Double.NaN;
    public final float[] vulZicht = new float[TORENS];

    public ContraBlokEntity(BlockPos pos, BlockState state) {
        super(Contrapties.BE.get(), pos, state);
    }

    public ContraSoort soort() {
        BlockState s = getBlockState();
        return s.hasProperty(ContraBlok.SOORT) ? s.getValue(ContraBlok.SOORT) : ContraSoort.RADERKADE;
    }

    public Direction facing() {
        BlockState s = getBlockState();
        return s.hasProperty(ContraBlok.FACING) ? s.getValue(ContraBlok.FACING) : Direction.SOUTH;
    }

    public boolean gebouwd() {
        return gebouwd;
    }

    void zetGebouwd(boolean b) {
        gebouwd = b;
        setChanged();
    }

    public int vulling(int toren) {
        return toren < 0 || toren >= TORENS ? VOL : vulling[toren];
    }

    void zetVulling(int toren, int v) {
        vulling[toren] = Math.max(0, Math.min(VOL, v));
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null) {
            return;
        }
        if (level.isClientSide()) {
            CLIENT.add(this);
        } else if (!gebouwd) {
            Contrapties.teBouwen(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        CLIENT.remove(this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("Gebouwd", gebouwd);
        out.putIntArray("Vulling", vulling.clone());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        gebouwd = in.getBooleanOr("Gebouwd", false);
        int[] v = in.getIntArray("Vulling").orElse(null);
        for (int i = 0; i < TORENS; i++) {
            vulling[i] = v != null && i < v.length ? Math.max(0, Math.min(VOL, v[i])) : VOL;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
