package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.EnumSet;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;

/**
 * The enchanted little armours of the dungeon are the wezens slice's ({@code guhs:vr_z8_mob_harnasje}): looked up by id (no compile
 * dependency). In a build without them a zone-7 guard automaton stands in.
 */
public final class Z8Mobs {
    public static final String HARNASJE = "harnasje";

    private Z8Mobs() {
    }

    @SuppressWarnings("unchecked")
    public static Supplier<? extends EntityType<? extends VadsrijkMob>> type(String naam) {
        return () -> {
            var t = BuiltInRegistries.ENTITY_TYPE.getOptional(Guhs.id("vr_z8_mob_" + naam));
            return t.isPresent() ? (EntityType<? extends VadsrijkMob>) t.get() : Z7WezensRegistry.AUTOMAAT_WACHTER.get();
        };
    }

    @Nullable
    public static VadsrijkMob zet(ServerLevel sl, String naam, BlockPos plek, int lv, String spawner) {
        Entity e = type(naam).get().create(sl, EntitySpawnReason.SPAWNER);
        if (!(e instanceof VadsrijkMob m)) {
            return null;
        }
        m.snapTo(plek.getX() + 0.5, plek.getY(), plek.getZ() + 0.5, sl.getRandom().nextFloat() * 360, 0);
        m.stelIn(lv, null, false, EnumSet.noneOf(Affix.class));
        m.spawner = spawner;
        m.addTag("guhs_z8kerker");
        sl.addFreshEntity(m);
        return m;
    }
}
