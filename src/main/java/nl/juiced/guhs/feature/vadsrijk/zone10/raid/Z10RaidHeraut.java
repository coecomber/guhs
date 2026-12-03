package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.dubbel.Dubbel;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonBord;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPayloads;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcVolg;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10 raid: the raid explains itself on the quay of De Grote Pers (VERHAAL10 4.9): Verzetsheraut Fluister (whispers everything, also
 * "HOERA") and Wachtmeester Hendel (an old Persknecht, cheered up, with the cushion he laid down himself: the waiting room is the quay). Both
 * have the role {@link #ROL}; a name text over the cushion; the tracker line "De Grote Pers (raid)" from "Onder de duim" until your first clear,
 * while you are in zone 10. (These two NPCs are the raid slice's; slice verhaal does not place them.)
 */
public final class Z10RaidHeraut {
    public static final String ROL = "zone10raid_heraut";
    public static final String FLUISTER = "zone10_fluister", HENDEL = "zone10_hendel";
    private static boolean klaar;

    private Z10RaidHeraut() {
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        BlockPos a = Z10RaidPlekken.start().offset(-3, 0, 3), b = Z10RaidPlekken.start().offset(-3, 0, -3);
        NpcPlekken.NPC.put(FLUISTER, a);
        NpcPlekken.NPC.put(HENDEL, b);
        Npcs.voegToe(new NpcDef(FLUISTER, a, 90, GuhVariant.GROTGUH, List.of(GuhClothes.KNUS_SJAALTJE), NpcDef.Gedrag.STAAN, ROL, 0.95f));
        Npcs.voegToe(new NpcDef(HENDEL, b, 90, GuhVariant.MIJNGUH, List.of(GuhClothes.WINTER_SCARF), NpcDef.Gedrag.STAAN, ROL, 1.05f));
        NpcRollen.koppel(ROL, Z10RaidHeraut::leg);
        NpcVolg.EXTRA.add(Z10RaidHeraut::volgRegel);
    }

    public static void leg(ServerPlayer p) {
        if (!Z10Raid.open(p)) {
            p.sendSystemMessage(Component.translatable(Z10Raid.dichtTekst(p)).withStyle(ChatFormatting.GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.heraut." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.hendel").withStyle(ChatFormatting.GRAY));
        Z10Raid.Groep g = Z10Raid.groep();
        p.sendSystemMessage(g == null ? Component.translatable("vadsrijk.zone10raid.wacht.vrij").withStyle(ChatFormatting.GREEN)
                : Component.translatable("vadsrijk.zone10raid.wacht.bezet", g.n, Math.min(Z10RaidPlekken.HALTES, g.halte), Z10Raid.RIJ.size())
                        .withStyle(ChatFormatting.GOLD));
    }

    @Nullable
    static NpcPayloads.VolgRegel volgRegel(ServerPlayer p) {
        if (!Vadsrijk.in(p) || Z10Raid.inGroep(p) || !VadsrijkZones.inZone10(p.getX(), p.getZ()) || !Z10Raid.open(p) || p.isCreative()
                || Spelers.data(p).extra(Z10Ids.RAID_DATA).getBooleanOr("clear", false)) {
            return null;
        }
        return volgRegel();
    }

    static NpcPayloads.VolgRegel volgRegel() {
        String k = "vadsrijk.zone10raid.volg.";
        return new NpcPayloads.VolgRegel("zone10raid", false, Component.translatable(k + "titel"), Component.translatable(k + "wat"), Component.translatable(k + "waar"),
                Optional.of(Component.translatable(k + "extra")), Optional.of(Z10RaidPlekken.start()));
    }

    // ---- the name text over the cushion ------------------------------------------------------------------------------------------

    static void tick(ServerLevel sl, long nu) {
        if (nu % 100 == 0) {
            bord(sl, true);
        }
    }

    static int bord(ServerLevel sl, boolean wacht) {
        Vec3 v = Vec3.atBottomCenterOf(Z10RaidPlekken.start()).add(0, 3.0, 0);
        BlockPos bp = BlockPos.containing(v);
        if (!sl.hasChunkAt(bp) || (wacht && !Dubbel.klaar(sl, bp)) || sl.players().stream().noneMatch(p -> p.position().distanceToSqr(v) < 48 * 48)) {
            return 0;
        }
        Component[] regels = {Component.translatable("vadsrijk.zone10raid.bord.titel").withStyle(s -> s.withBold(true).withColor(0xFFB8D8)),
                Component.translatable("vadsrijk.zone10raid.bord.1").withStyle(ChatFormatting.WHITE)};
        for (int i = 0; i < regels.length; i++) {
            Vec3 p = i == 0 ? v.add(0, DungeonBord.HOOG_ONDER, 0) : v;
            String sleutel = "zone10raidbord:" + i;
            Entity e = Dubbel.zoek(sl, sleutel);
            if (e != null && e.position().distanceToSqr(p) < 0.04) {
                continue;
            }
            if (e != null) {
                e.discard();
            }
            Display.TextDisplay t = DungeonBord.maak(sl, p, regels[i], i == 0 ? DungeonBord.SCHAAL_NAAM : DungeonBord.SCHAAL_ONDER, sleutel);
            if (t != null) {
                t.addTag("guhs_zone10raid_bord");
            }
        }
        return 1;
    }
}
