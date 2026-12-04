package nl.juiced.guhs.feature.vadsrijk.zone10.decor.client;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor;

/**
 * Zone 10 decor, client: the laid-back Gelukssteentjes in De Gelukswand with the SAME look as the real find in the world (z10-steentjes: items
 * {@code guhs:vr_zone10_vd_steentje_<n>}, a block-style model of the carved stone; looked up by id, null-safe, never by calling that slice). As the
 * Vindbaar objects do it (vondst.VondstClient): a client-only item display per niche, "ground" style at double scale, only within 40 blocks of the
 * wall, at most 21. When the item is not registered (that branch not merged yet) {@link DecorTekenaar} draws a plain pebble instead.
 */
final class NisSteentjes {
    static final double ZICHT = 40;
    private static final Map<Integer, Display.ItemDisplay> NU = new HashMap<>();
    private static int volgnummer = -7_310_000;
    @Nullable
    private static ClientLevel van;

    private NisSteentjes() {
    }

    /** The model item of steentje n, or null when nobody registered it. */
    @Nullable
    static Identifier item(int n) {
        Identifier id = Guhs.id("vr_zone10_vd_steentje_" + n);
        return BuiltInRegistries.ITEM.containsKey(id) ? id : null;
    }

    /** True when the real stone's model exists (then the pebble is not drawn). */
    static boolean echt() {
        return item(1) != null;
    }

    /** Twice a second: what should lie in the wall for this viewer. */
    static void werk(@Nullable ClientLevel l, @Nullable Vec3 oog, boolean in, Z10StandPayload s) {
        if (l != van) {
            NU.clear();   // (the old level's entities went with it)
            van = l;
        }
        boolean bij = l != null && oog != null && in && echt() && Vec3.atCenterOf(Z10Decor.nis(11)).closerThan(oog, ZICHT);
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            boolean wil = bij && (s.gelegd() >> (n - 1) & 1) != 0;
            Display.ItemDisplay d = NU.get(n);
            if (d != null && (!wil || d.isRemoved())) {
                d.discard();
                NU.remove(n);
                d = null;
            }
            if (wil && d == null) {
                Display.ItemDisplay neu = maak(l, n);
                if (neu != null) {
                    NU.put(n, neu);
                }
            }
        }
    }

    @Nullable
    private static Display.ItemDisplay maak(ClientLevel l, int n) {
        Identifier item = item(n);
        if (item == null) {
            return null;
        }
        Display.ItemDisplay d = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, l);
        CompoundTag c = new CompoundTag();
        c.store("item", ItemStack.CODEC, l.registryAccess().createSerializationContext(NbtOps.INSTANCE), new ItemStack(BuiltInRegistries.ITEM.getValue(item)));
        c.putString("item_display", "ground");
        // ("ground" item models are half size: twice the scale is as big as the real stone; a bit smaller so it fits the niche)
        float s = 1.6f;
        CompoundTag tr = new CompoundTag();
        tr.put("scale", lijst(s, s, s));
        tr.put("translation", lijst(0, 0.25f * s / 2, 0));
        tr.put("left_rotation", lijst(0, 0, 0, 1));
        tr.put("right_rotation", lijst(0, 0, 0, 1));
        c.put("transformation", tr);
        d.load(TagValueInput.create(ProblemReporter.DISCARDING, l.registryAccess(), c));
        BlockPos b = Z10Decor.nis(n);
        d.setId(volgnummer--);
        d.snapTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 90f + n * 13 % 40 - 20, 0f);   // (faces west, out of the niche, a little askew)
        d.setOldPosAndRot();
        l.addEntity(d);
        return d;
    }

    private static ListTag lijst(float... f) {
        ListTag l = new ListTag();
        for (float x : f) {
            l.add(FloatTag.valueOf(x));
        }
        return l;
    }
}
