package nl.juiced.guhs.feature.guhscape.ritme;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import nl.juiced.guhs.storage.Nbt;

/** The scoreboard's text display (a vanilla text display, turning to whoever looks, like the Vredesballon's board). */
final class RitmeBord {
    private RitmeBord() {
    }

    @Nullable
    static Display.TextDisplay maak(ServerLevel level, Component tekst) {
        Display.TextDisplay d = EntityType.TEXT_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (d == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        tag.put("text", ComponentSerialization.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), tekst).getOrThrow());
        tag.putString("billboard", "center");
        tag.putInt("background", 0xB0241A12);
        tag.putInt("line_width", 240);
        CompoundTag transform = new CompoundTag();
        transform.put("translation", floats(0, 0, 0));
        transform.put("left_rotation", floats(0, 0, 0, 1));
        transform.put("scale", floats(0.9f, 0.9f, 0.9f));
        transform.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", transform);
        Nbt.load(d, tag);
        return d;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) {
            list.add(FloatTag.valueOf(v));
        }
        return list;
    }
}
