package nl.juiced.guhs.feature.guhscape.quest;

import java.util.Comparator;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.stad.GsKnabbelstedeData;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.feature.guhscape.stad.GsStadGuh;
import nl.juiced.guhs.feature.guhscape.stad.GsStadNpcs;

/** Where the tracker's arrows point: a townsguh, a block (the town's or the proefveld's, whichever is nearer), an animal. */
public final class GsQuestDoelen {
    private GsQuestDoelen() {
    }

    /** A townsguh by id: the nearest loaded one (it follows the entity), else its spot (town or extra). */
    @Nullable
    public static GsQuest.Doel npc(ServerPlayer p, String id) {
        GsStadGuh g = p.level().getEntitiesOfClass(GsStadGuh.class, p.getBoundingBox().inflate(160), x -> id.equals(x.npcId()) && !x.isRemoved())
                .stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
        if (g != null) {
            return new GsQuest.Doel(g.position().add(0, g.getBbHeight(), 0), g.getId());
        }
        BlockPos plek = null;
        for (int i = 0; i < GsKnabbelstedeData.NPC_ID.length; i++) {
            if (GsKnabbelstedeData.NPC_ID[i].equals(id)) {
                int[] s = GsKnabbelstedeData.NPC_PLEK[i];
                plek = GsStad.oorsprong().offset(s[0], s[1], s[2]);
            }
        }
        for (GsStadNpcs.Extra x : GsStadNpcs.EXTRA) {
            if (x.id().equals(id) && (plek == null || x.plek().distSqr(p.blockPosition()) < plek.distSqr(p.blockPosition()))) {
                plek = x.plek();
            }
        }
        return plek == null ? null : GsQuest.Doel.op(Vec3.atBottomCenterOf(plek).add(0, 0.8, 0));
    }

    /** A block thing: the town's or the proefveld's copy, whichever is nearer to the player. */
    public static GsQuest.Doel blok(ServerPlayer p, int[] stad, int[] proef) {
        BlockPos b = GsQuestPlekken.dichtste(p.blockPosition(), GsQuestPlekken.stad(stad), GsQuestPlekken.proef(proef));
        return GsQuest.Doel.op(Vec3.atCenterOf(b).add(0, 0.6, 0));
    }

    /** The nearest of our animals (tagged as the town's) that passes the test, within 96 blocks; else {@code anders}. */
    @Nullable
    public static GsQuest.Doel dier(ServerPlayer p, Class<? extends Entity> soort, Predicate<Entity> test, @Nullable GsQuest.Doel anders) {
        Entity e = p.level().getEntitiesOfClass(soort, p.getBoundingBox().inflate(96), x -> GsQuestActies.isOnze(x) && !x.isRemoved() && test.test(x))
                .stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
        return e == null ? anders : new GsQuest.Doel(e.position().add(0, e.getBbHeight(), 0), e.getId());
    }

    /** A spot in the town (scene) or on the proefveld (local), whichever is nearer. */
    public static GsQuest.Doel plek(ServerPlayer p, int[] stad, int[] proef) {
        return blok(p, stad, proef);
    }
}
