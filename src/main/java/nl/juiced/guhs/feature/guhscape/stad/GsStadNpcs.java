package nl.juiced.guhs.feature.guhscape.stad;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.feature.emotes.Emote;
import nl.juiced.guhs.feature.emotes.GuhEmotes;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * The placeholder NPCs of Knabbelstede (NAMEN.md): who wears what, keeping them at their spots ({@link #onderhoud}), and talking: the
 * menu line "Praten-met" (client: {@code client.GsStadClient}) arrives as a kern click {@code "praat"}, the player walks up next to the
 * guh (the kern's tile walking) and gets one of its sample lines from verhaal/VERHAAL.md. No quests yet.
 */
public final class GsStadNpcs {
    /** The clothes per NPC id (all existing GuhClothes; the real Guhscape NPC models come later). */
    static final Map<String, List<GuhClothes>> KLEREN = Map.of(
            "hertog_goedhart", List.of(GuhClothes.ROYAL_CROWN, GuhClothes.ROYAL_CAPE),
            "kok_puddingbeen", List.of(GuhClothes.CHEF_HAT, GuhClothes.CHEF_JACKET),
            "pastoor_prevel", List.of(GuhClothes.HEMEL_AUREOOLTJE, GuhClothes.BIEB_LEESBRIL, GuhClothes.BLACK_BOWTIE),
            "koopman_allesheb", List.of(GuhClothes.CAMPINGMARKT_HOEDJE, GuhClothes.TUINSCHORTJE),
            "juf_snuitje", List.of(GuhClothes.SAFARI_HOEDJE, GuhClothes.SAFARI_VESTJE, GuhClothes.SAFARI_VERREKIJKER),
            "oma_opraap", List.of(GuhClothes.KNUS_SJAALTJE, GuhClothes.BIEB_LEESBRIL),
            "boerin_kluwen", List.of(GuhClothes.STRAW_HAT, GuhClothes.OVERALLS));
    /** How many sample lines each NPC has (lang ...stad.npc.&lt;id&gt;.zin1..N). */
    static final int ZINNEN = 2;

    /** An extra townsguh placed by another slice (golf 3 quests: Molenaar Wiekewaai, the inventor, the proefveld copies). */
    public record Extra(String id, BlockPos plek, float yaw, List<GuhClothes> kleren, String naamSleutel) {
    }

    /** Extra townsguhs, kept at their spots like the town's own ({@link #onderhoud}); world positions. */
    public static final List<Extra> EXTRA = new CopyOnWriteArrayList<>();
    /** golf 3 quests: "Praten-met" opens the conversation box instead of a chat line (true = handled). */
    public static volatile BiPredicate<ServerPlayer, GsStadGuh> praatHaak = (p, g) -> false;

    private GsStadNpcs() {
    }

    public static String naamSleutel(String id) {
        for (Extra x : EXTRA) {
            if (x.id().equals(id)) {
                return x.naamSleutel();
            }
        }
        return "gui.guhs.guhscape.stad.npc." + id;
    }

    /** Every NPC whose chunk is loaded stands at its spot (the town at {@code o}; spawns a missing one, removes a double). */
    static void onderhoud(ServerLevel level, BlockPos o) {
        for (int i = 0; i < GsKnabbelstedeData.NPC_ID.length; i++) {
            int[] p = GsKnabbelstedeData.NPC_PLEK[i];
            String id = GsKnabbelstedeData.NPC_ID[i];
            BlockPos plek = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.npcPlek(id, o.offset(p[0], p[1], p[2]));   // (golf 4 lader)
            if (!level.isPositionEntityTicking(plek)) {
                continue;
            }
            List<GsStadGuh> daar = level.getEntitiesOfClass(GsStadGuh.class, new AABB(plek).inflate(12), g -> id.equals(g.npcId) && !g.isRemoved());
            if (daar.isEmpty()) {
                spawn(level, id, plek, nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.npcYaw(id, GsKnabbelstedeData.NPC_YAW[i]));
            } else {
                for (int k = 1; k < daar.size(); k++) {
                    daar.get(k).discard();   // (never two of the same)
                }
            }
        }
        for (Extra x0 : EXTRA) {
            Extra x = new Extra(x0.id(), nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.npcPlek(x0.id(), x0.plek()),   // (golf 4 lader)
                    nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.npcYaw(x0.id(), x0.yaw()), x0.kleren(), x0.naamSleutel());
            if (!level.isPositionEntityTicking(x.plek())) {
                continue;
            }
            // (golf 3 afronding: a wider look, as for the town guhs, and doubles removed: an extra guh that had wandered more than 3
            // tiles from its spot got a twin, which showed as two name tags)
            List<GsStadGuh> daar = level.getEntitiesOfClass(GsStadGuh.class, new AABB(x.plek()).inflate(12), g -> x.id().equals(g.npcId) && !g.isRemoved());
            if (daar.isEmpty()) {
                spawn(level, x.id(), x.plek(), x.yaw());
            } else {
                for (int k = 1; k < daar.size(); k++) {
                    daar.get(k).discard();
                }
            }
        }
    }

    @Nullable
    static GsStadGuh spawn(ServerLevel level, String id, BlockPos plek, float yaw) {
        GsStadGuh g = GsStad.STAD_GUH.get().create(level, EntitySpawnReason.EVENT);
        if (g == null) {
            return null;
        }
        g.npcId = id;
        g.thuis = plek.immutable();
        g.snapTo(plek.getX() + 0.5, plek.getY(), plek.getZ() + 0.5, yaw, 0f);
        g.setYHeadRot(yaw);
        g.setYBodyRot(yaw);
        List<GuhClothes> kleren = KLEREN.get(id);
        for (Extra x : EXTRA) {
            if (kleren == null && x.id().equals(id)) {
                kleren = x.kleren();
            }
        }
        for (GuhClothes c : kleren == null ? List.<GuhClothes>of() : kleren) {
            g.wear(c);
        }
        g.setCustomName(Component.translatable(naamSleutel(id)));
        g.setCustomNameVisible(true);
        level.addFreshEntity(g);
        return g;
    }

    /** The kern's click actions for the town ("praat", "stad_onderzoek"): one line in GsKlikken.klik. */
    public static void klik(ServerPlayer p, String actie, @Nullable Entity e) {
        if (!(e instanceof GsStadGuh g) || g.npcId.isEmpty()) {
            return;
        }
        if ("praat".equals(actie)) {
            GsTick.vervang(p, new Praat(g));
        } else {
            GsBericht.stuur(p, naamSleutel(g.npcId) + ".onderzoek");
        }
    }

    /** One sample line of this guh, to this player (with its name in front), and the guh looks at the player. */
    static void zeg(ServerPlayer p, GsStadGuh g) {
        if (g.npcId.isEmpty()) {
            return;
        }
        int n = 1 + p.getRandom().nextInt(ZINNEN);
        Component regel = Component.translatable(naamSleutel(g.npcId)).withStyle(ChatFormatting.YELLOW).append(Component.literal(": ").withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable(naamSleutel(g.npcId) + ".zin" + n).withStyle(ChatFormatting.WHITE));
        g.getLookControl().setLookAt(p);
        if ("hertog_goedhart".equals(g.npcId)) {
            g.emotes.start(Emote.ZWAAIEN, false, GuhEmotes.Source.SELF);   // (hertog zijn is vooral zwaaien)
        }
        if (GsKern.isInGuhscape(p)) {
            GsBericht.stuur(p, regel);
        } else {
            p.sendSystemMessage(regel);
        }
    }

    /** "Praten-met": walk up next to the guh (not diagonal), turn to it, and it says a line. */
    public record Praat(GsStadGuh guh) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (guh.isRemoved() || guh.level() != p.level()) {
                return Stand.KLAAR;
            }
            BlockPos plek = guh.blockPosition();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, plek), plek, plek);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(plek));
            if (!praatHaak.test(p, guh)) {
                zeg(p, guh);
            }
            return Stand.KLAAR;
        }
    }
}
