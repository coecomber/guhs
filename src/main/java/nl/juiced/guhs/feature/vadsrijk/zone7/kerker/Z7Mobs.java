package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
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
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6WezensRegistry;

/**
 * The zone-7 creatures the kerker slice spawns (dungeon trash, the cave's waves, the bosses' helpers) are the wezens slice's
 * ({@code guhs:vr_z7_mob_<naam>}, Z7_IDS.md): looked up by id at runtime (no compile dependency). In a build without them a
 * zone-6 creature of the same kind stands in (a Mika in mining gear for a Demper, a ruin construct for an automaton, a spark of
 * sand for a spark), so the runs always work.
 */
public final class Z7Mobs {
    private Z7Mobs() {
    }

    private static final Map<String, Supplier<? extends EntityType<? extends VadsrijkMob>>> RESERVE = Map.of(
            "demper", Z6WezensRegistry.MIKA_LAMPENDOVER, "demper_toeteraar", Z6WezensRegistry.MIKA_RINGDRAGER,
            "demper_rookguh", Z6WezensRegistry.MIKA_LAMPENDOVER, "automaat_wachter", Z6WezensRegistry.RUINEWACHTER,
            "automaat_boor", Z6WezensRegistry.RUINEWACHTER, "stoomkever", Z6WezensRegistry.ZOUTKREEFT,
            "spoelvonk", Z6WezensRegistry.GEDOOFD_STERRETJE, "kopervonk", Z6WezensRegistry.ZANDGEESTJE, "vonkje", Z6WezensRegistry.GEDOOFD_STERRETJE);

    /** Is the wezens slice's creature of this name registered in this build? */
    public static boolean echt(String naam) {
        return BuiltInRegistries.ENTITY_TYPE.containsKey(Guhs.id("vr_z7_mob_" + naam));
    }

    /** Makes (not adds) a creature of this name; null when neither it nor its stand-in can be made. */
    @Nullable
    public static VadsrijkMob maak(ServerLevel sl, String naam) {
        var t = BuiltInRegistries.ENTITY_TYPE.getOptional(Guhs.id("vr_z7_mob_" + naam));
        if (t.isPresent()) {
            Entity e = t.get().create(sl, EntitySpawnReason.SPAWNER);
            if (e instanceof VadsrijkMob m) {
                return m;
            }
            if (e != null) {
                e.discard();
            }
        }
        var r = RESERVE.get(naam);
        return r == null ? null : r.get().create(sl, EntitySpawnReason.SPAWNER);
    }

    /** Makes and adds one at a spot: level, elite, affixes, spawner tag. */
    @Nullable
    public static VadsrijkMob zet(ServerLevel sl, String naam, BlockPos plek, int lv, boolean elite, Set<Affix> af, String spawner, String... tags) {
        VadsrijkMob m = maak(sl, naam);
        if (m == null) {
            return null;
        }
        m.snapTo(plek.getX() + 0.5, plek.getY(), plek.getZ() + 0.5, sl.getRandom().nextFloat() * 360, 0);
        m.stelIn(lv, null, elite, af == null ? EnumSet.noneOf(Affix.class) : af);
        m.spawner = spawner;
        for (String t : tags) {
            m.addTag(t);
        }
        sl.addFreshEntity(m);
        return m;
    }

    /** For a kern spawner: the creature's type (the wezens slice's, else the stand-in). */
    @SuppressWarnings("unchecked")
    public static Supplier<? extends EntityType<? extends VadsrijkMob>> type(String naam) {
        return () -> {
            var t = BuiltInRegistries.ENTITY_TYPE.getOptional(Guhs.id("vr_z7_mob_" + naam));
            if (t.isPresent()) {
                return (EntityType<? extends VadsrijkMob>) t.get();
            }
            return RESERVE.get(naam).get();
        };
    }
}
