package nl.juiced.guhs.feature.guhscape.guhschool;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * The Guhschool's guides (one per station, names and tone from guhscape/verhaal/VERHAAL.md and GUHSCHOOL.md): what they wear, keeping
 * them at their spots ({@link #onderhoud}), and talking: "Praten-met" walks you up next to the guide, and each time you talk it says
 * its next line ({@link #ZINNEN} per guide, lang {@code gui.guhs.guhscape.guhschool.gids.<id>.zin<n>}), starting over after the last.
 * The real tutorial dialogues (chathead, choices, the tracker) come with the quest system; the script is in GUHSCHOOL.md.
 */
public final class GsGidsen {
    /** The clothes per guide (all existing GuhClothes; the real Guhscape NPC looks come later). */
    static final Map<String, List<GuhClothes>> KLEREN = Map.ofEntries(
            Map.entry("juf_wijsvinger", List.of(GuhClothes.BIEB_LEESBRIL, GuhClothes.BIEB_VEST, GuhClothes.OORSTRIKJE_ROZE)),
            Map.entry("opa_zakkenvol", List.of(GuhClothes.GUH_BACKPACK, GuhClothes.BOERDERIJ_HOEDJE)),
            Map.entry("houthakker_splinter", List.of(GuhClothes.BOSWACHTERSHOED, GuhClothes.BOSWACHTERSJAS)),
            Map.entry("visvrouw_aanbrand", List.of(GuhClothes.VISSERSHOEDJE, GuhClothes.VISVEST, GuhClothes.REGENLAARSJES)),
            Map.entry("smid_bonk", List.of(GuhClothes.GRILL_SCHORT, GuhClothes.MIJNLAMPJE)),
            Map.entry("juffrouw_priegel", List.of(GuhClothes.SMUL_SCHORT, GuhClothes.OORSTRIKJE_GEEL)),
            Map.entry("sergeant_stoerpoot", List.of(GuhClothes.KNIGHT_HELMET, GuhClothes.KNIGHT_ARMOUR)),
            Map.entry("schutter_mikmis", List.of(GuhClothes.BESTAAND_WACHTERSMANTEL, GuhClothes.EYEPATCH)),
            Map.entry("tovenaar_sputter", List.of(GuhClothes.WIZARD_HAT, GuhClothes.WIZARD_ROBE)),
            Map.entry("rattenvanger_piepschuw", List.of(GuhClothes.DETECTIVE_PET, GuhClothes.DETECTIVE_VERGROOTGLAS)),
            Map.entry("broeder_mompel", List.of(GuhClothes.SLAAPMUTSJE, GuhClothes.STERRENCAPE)),
            Map.entry("meester_kribbel", List.of(GuhClothes.STERRENKIJKERSMUTS, GuhClothes.BIEB_LEESBRIL)),
            Map.entry("coach_hupsakee", List.of(GuhClothes.SPELEN_ZWEETBANDJE, GuhClothes.SPELEN_SPORTSHIRTJE, GuhClothes.SPELEN_FLUITJE)),
            Map.entry("tuinvrouw_onkruid", List.of(GuhClothes.TUINHOEDJE, GuhClothes.TUINSCHORTJE)),
            Map.entry("kramer_achterdocht", List.of(GuhClothes.KERMIS_HOED, GuhClothes.KERMIS_STRIK)),
            Map.entry("jager_stilletjes", List.of(GuhClothes.MIKAJAGER_HOED, GuhClothes.MIKAJAGER_VEST)),
            Map.entry("juffrouw_kluis", List.of(GuhClothes.MONOCLE, GuhClothes.BLACK_BOWTIE)),
            Map.entry("timmerguh_morgen", List.of(GuhClothes.TIMMER_HELMPJE, GuhClothes.TIMMER_GEREEDSCHAPSRIEM)),
            Map.entry("schipper_roeisnor", List.of(GuhClothes.RAIN_HAT, GuhClothes.RAINCOAT)));
    /** Lines per guide (lang ...gids.&lt;id&gt;.zin1..N). */
    static final int ZINNEN = 3;
    /** Which line each player hears next from each guide (not saved: after a restart they start at the welcome again). */
    private static final Map<UUID, Map<String, Integer>> VOLGENDE = new HashMap<>();

    private GsGidsen() {
    }

    public static String naamSleutel(String id) {
        return "gui.guhs.guhscape.guhschool.gids." + id;
    }

    /** Every guide whose chunk is loaded stands at its spot (spawns a missing one, removes a double). */
    static void onderhoud(ServerLevel level, BlockPos o) {
        for (int i = 0; i < GsGuhschoolData.GIDS_ID.length; i++) {
            int[] p = GsGuhschoolData.GIDS_PLEK[i];
            String id = GsGuhschoolData.GIDS_ID[i];
            BlockPos plek = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.npcPlek(id, o.offset(p[0], p[1], p[2]));   // (golf 4 lader)
            if (GsGuhschool.doorWereld() && nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.metId("npc", id) == null) {
                continue;   // (golf 4 lader: a guide without a place on the new island)
            }
            if (!level.isPositionEntityTicking(plek)) {
                continue;
            }
            List<GsGids> daar = level.getEntitiesOfClass(GsGids.class, new AABB(plek).inflate(12), g -> id.equals(g.gidsId()) && !g.isRemoved());
            if (GsGuhschool.doorWereld()) {   // (golf 4 lader: this guide still standing on the old island of an existing world goes)
                AABB oud = new AABB(o.getX(), o.getY() - 8, o.getZ(), o.getX() + GsGuhschoolData.BREED, o.getY() + GsGuhschoolData.HOOG, o.getZ() + GsGuhschoolData.DIEP);
                for (GsGids g : level.getEntitiesOfClass(GsGids.class, oud, g -> id.equals(g.gidsId()) && !g.isRemoved() && !daar.contains(g))) {
                    g.discard();
                }
            }
            if (daar.isEmpty()) {
                spawn(level, id, plek, nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.npcYaw(id, GsGuhschoolData.GIDS_YAW[i]));
            } else {
                for (int k = 1; k < daar.size(); k++) {
                    daar.get(k).discard();
                }
            }
        }
    }

    @Nullable
    static GsGids spawn(ServerLevel level, String id, BlockPos plek, float yaw) {
        GsGids g = GsGuhschool.GIDS.get().create(level, EntitySpawnReason.EVENT);
        if (g == null) {
            return null;
        }
        g.zetGids(id);
        g.thuis = plek.immutable();
        g.snapTo(plek.getX() + 0.5, plek.getY(), plek.getZ() + 0.5, yaw, 0f);
        g.setYHeadRot(yaw);
        g.setYBodyRot(yaw);
        for (GuhClothes c : KLEREN.getOrDefault(id, List.of())) {
            g.wear(c);
        }
        g.setCustomName(Component.translatable(naamSleutel(id)));
        g.setCustomNameVisible(true);
        level.addFreshEntity(g);
        return g;
    }

    /** A guide's line (a lang key) to this player, with the guide's name in front. */
    static void zegRegel(ServerPlayer p, String gidsId, String sleutel) {
        zegRegel(p, gidsId, Component.translatable(sleutel));
    }

    /** A guide's line (any text) to this player, with the guide's name in front. */
    static void zegRegel(ServerPlayer p, String gidsId, Component tekst) {
        Component regel = Component.translatable(naamSleutel(gidsId)).withStyle(ChatFormatting.YELLOW).append(Component.literal(": ").withStyle(ChatFormatting.YELLOW))
                .append(tekst.copy().withStyle(ChatFormatting.WHITE));
        if (GsKern.isInGuhscape(p)) {
            GsBericht.stuur(p, regel);
        } else {
            p.sendSystemMessage(regel);
        }
    }

    /** The guide's next line to this player, and the guide looks at the player. Talking ticks "praten.&lt;id&gt;" off. */
    static void zeg(ServerPlayer p, GsGids g) {
        String id = g.gidsId();
        if (id.isEmpty()) {
            return;
        }
        if (GsTutorialGesprekken.wil(p)) {
            // golf 3 tutorial: the conversation box with the script of GUHSCHOOL.md
            g.getLookControl().setLookAt(p);
            if ("juf_wijsvinger".equals(id) || "coach_hupsakee".equals(id)) {
                g.emotes.start(Emote.ZWAAIEN, false, GuhEmotes.Source.SELF);
            }
            GsGuhschoolStaat.van(p).afgevinkt.add("praten." + id);
            GsTutorialGesprekken.praat(p, g);
            return;
        }
        Map<String, Integer> m = VOLGENDE.computeIfAbsent(p.getUUID(), u -> new HashMap<>());
        int n = m.getOrDefault(id, 0);
        m.put(id, (n + 1) % ZINNEN);
        g.getLookControl().setLookAt(p);
        if ("juf_wijsvinger".equals(id) || "coach_hupsakee".equals(id)) {
            g.emotes.start(Emote.ZWAAIEN, false, GuhEmotes.Source.SELF);   // (Juf wijst, de coach zwaait)
        }
        zegRegel(p, id, naamSleutel(id) + ".zin" + (n + 1));
        GsGuhschoolStaat.van(p).afgevinkt.add("praten." + id);
        if ("schipper_roeisnor".equals(id) && n == ZINNEN - 1) {
            GsBericht.stuur(p, "gui.guhs.guhscape.guhschool.tip_instappen");
        }
    }

    /** "Praten-met": walk up next to the guide (not diagonal), turn to it, and it says its next line. */
    public record Praat(GsGids gids) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (gids.isRemoved() || gids.level() != p.level()) {
                return Stand.KLAAR;
            }
            BlockPos plek = gids.blockPosition();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, plek), plek, plek);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(plek));
            zeg(p, gids);
            return Stand.KLAAR;
        }
    }
}
