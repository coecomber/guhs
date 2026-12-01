package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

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

/**
 * Z8-RAID: the raid explains itself: Raidheraut Toeter (cousin of Trompetje; says everything right, but very boring) and Wachtmeester
 * Stijgbeugel at De Opstelplaats (role {@link #ROL}), a name text over the horseshoe, and the tracker line "De Rijdende Burcht (raid)" from
 * the Round Table until your first clear, while you are in zone 8.
 * <p>Nothing here may tell who lives in the Dassenburcht before the raid is open for somebody: until then both only say the closed line.
 */
public final class Z8RaidHeraut {
    public static final String ROL = "z8raid_heraut";
    public static final String TOETER = "z8raid_toeter", STIJGBEUGEL = "z8raid_stijgbeugel";
    private static boolean klaar;

    private Z8RaidHeraut() {
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        BlockPos a = Z8RaidPlekken.start().offset(-5, 0, 4), b = Z8RaidPlekken.start().offset(-5, 0, -4);
        NpcPlekken.NPC.put(TOETER, a);
        NpcPlekken.NPC.put(STIJGBEUGEL, b);
        Npcs.voegToe(new NpcDef(TOETER, a, 180, GuhVariant.SNOW, List.of(GuhClothes.KERMIS_HOED, GuhClothes.KERMIS_JASJE), NpcDef.Gedrag.STAAN, ROL, 1.05f));
        Npcs.voegToe(new NpcDef(STIJGBEUGEL, b, 0, GuhVariant.NORMAL, List.of(GuhClothes.POLICE_CAP, GuhClothes.BLACK_BOWTIE), NpcDef.Gedrag.STAAN, ROL, 1f));
        NpcRollen.koppel(ROL, Z8RaidHeraut::leg);
        NpcVolg.EXTRA.add(Z8RaidHeraut::volgRegel);
    }

    public static void leg(ServerPlayer p) {
        if (!Z8Raid.open(p)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.toegang.dicht").withStyle(ChatFormatting.GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z8raid.heraut." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        Z8Raid.Groep g = Z8Raid.groep();
        p.sendSystemMessage(g == null ? Component.translatable("vadsrijk.z8raid.wacht.vrij").withStyle(ChatFormatting.GREEN)
                : Component.translatable("vadsrijk.z8raid.wacht.bezet", g.n, Z8RaidPlekken.deel(Math.min(Z8RaidPlekken.HALTES, g.halte)), Z8Raid.RIJ.size())
                        .withStyle(ChatFormatting.GOLD));
    }

    @Nullable
    static NpcPayloads.VolgRegel volgRegel(ServerPlayer p) {
        if (!Vadsrijk.in(p) || Z8Raid.inGroep(p) || VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) != VadsrijkZones.Zone.Z8
                || !nl.juiced.guhs.feature.vadsrijk.npc.Questlog.vlag(p, nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids.VLAG_KLAAR)
                || Spelers.data(p).extra("z8raid").getBooleanOr("clear", false)) {
            return null;
        }
        return volgRegel();
    }

    static NpcPayloads.VolgRegel volgRegel() {
        String k = "vadsrijk.z8raid.volg.";
        return new NpcPayloads.VolgRegel("z8raid", false, Component.translatable(k + "titel"), Component.translatable(k + "wat"), Component.translatable(k + "waar"),
                Optional.of(Component.translatable(k + "extra")), Optional.of(Z8RaidPlekken.start()));
    }

    // ---- the name text over the horseshoe ----------------------------------------------------------------------------------------

    static void tick(ServerLevel sl, long nu) {
        if (nu % 100 == 0) {
            bord(sl, true);
        }
    }

    static int bord(ServerLevel sl, boolean wacht) {
        Vec3 v = Vec3.atBottomCenterOf(Z8RaidPlekken.start()).add(0, 3.0, 0);
        BlockPos bp = BlockPos.containing(v);
        if (!sl.hasChunkAt(bp) || (wacht && !Dubbel.klaar(sl, bp)) || sl.players().stream().noneMatch(p -> p.position().distanceToSqr(v) < 48 * 48)) {
            return 0;
        }
        Component[] regels = {Component.translatable("vadsrijk.z8raid.bord.titel").withStyle(s -> s.withBold(true).withColor(0xF2C25A)),
                Component.translatable("vadsrijk.z8raid.bord.1").withStyle(ChatFormatting.WHITE)};
        for (int i = 0; i < regels.length; i++) {
            Vec3 p = i == 0 ? v.add(0, DungeonBord.HOOG_ONDER, 0) : v;
            String sleutel = "z8raidbord:" + i;
            Entity e = Dubbel.zoek(sl, sleutel);
            if (e != null && e.position().distanceToSqr(p) < 0.04) {
                continue;
            }
            if (e != null) {
                e.discard();
            }
            Display.TextDisplay t = DungeonBord.maak(sl, p, regels[i], i == 0 ? DungeonBord.SCHAAL_NAAM : DungeonBord.SCHAAL_ONDER, sleutel);
            if (t != null) {
                t.addTag("guhs_z8raid_bord");
            }
        }
        return 1;
    }
}
