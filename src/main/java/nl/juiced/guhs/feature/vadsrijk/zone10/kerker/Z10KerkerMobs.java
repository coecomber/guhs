package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.EnumSet;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7Mobs;

/**
 * The creatures of the mine are the wezens slice's ({@code guhs:vr_zone10_mob_<id>}: Stofmot, Boorkever, Rotsrol, Kristalkruiper,
 * Lichtmotje, Grauw gruisje), looked up by id (no compile dependency, Z10_CONTRACT 1 rule 2). In a build without them a zone-7 creature
 * stands in, so the runs always work.
 */
public final class Z10KerkerMobs {
    public static final String STOFMOT = "stofmot", BOORKEVER = "boorkever", ROTSROL = "rotsrol", KRISTALKRUIPER = "kristalkruiper", LICHTMOTJE = "lichtmotje",
            GRUISJE = "grauw_gruisje";
    private static final Map<String, String> RESERVE = Map.of(STOFMOT, "vonkje", BOORKEVER, "stoomkever", ROTSROL, "stoomkever", KRISTALKRUIPER, "stoomkever",
            LICHTMOTJE, "vonkje", GRUISJE, "vonkje");

    private Z10KerkerMobs() {
    }

    /** Is the wezens slice's creature of this name in this build? */
    public static boolean echt(String naam) {
        return BuiltInRegistries.ENTITY_TYPE.containsKey(Guhs.id("vr_zone10_mob_" + naam));
    }

    @Nullable
    public static VadsrijkMob maak(ServerLevel sl, String naam) {
        var t = BuiltInRegistries.ENTITY_TYPE.getOptional(Guhs.id("vr_zone10_mob_" + naam));
        if (t.isPresent()) {
            Entity e = t.get().create(sl, EntitySpawnReason.SPAWNER);
            if (e instanceof VadsrijkMob m) {
                return m;
            }
            if (e != null) {
                e.discard();
            }
        }
        String r = RESERVE.get(naam);
        return r == null ? null : Z7Mobs.maak(sl, r);
    }

    /** Makes and adds one at a spot (run tags, spawner id); null when it can't be made or the chunk is not there. */
    @Nullable
    public static VadsrijkMob zet(ServerLevel sl, String naam, BlockPos plek, int lv, String spawner, String... tags) {
        if (!sl.isLoaded(plek)) {
            return null;
        }
        VadsrijkMob m = maak(sl, naam);
        if (m == null) {
            return null;
        }
        m.snapTo(plek.getX() + 0.5, plek.getY(), plek.getZ() + 0.5, sl.getRandom().nextFloat() * 360, 0);
        m.stelIn(lv, null, false, EnumSet.noneOf(Affix.class));
        m.spawner = spawner;
        for (String t : tags) {
            m.addTag(t);
        }
        sl.addFreshEntity(m);
        return m;
    }
}
