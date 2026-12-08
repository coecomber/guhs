package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 raid: the raid explains itself in De Poortkamer behind De Duimpoort (VERHAAL11 4.5; BOUWPLAN11 2.5): Verzetsheraut Fluister (whispers
 * everything), Wachtmeester Hendel with the Geefmandje (cookies, socks, flowers), the cushion basket of Knus by the cushion you stand on, and
 * Maarschalk Drukduim in the doorway (he holds the gate open with his shoulder). The room itself is slice land4's; everything here stands on a
 * place id ({@code zone11_raid_fluister}, {@code _hendel}, {@code _drukduim}, {@code _mand}: land4 may set them in its own json; else next to
 * {@code zone11_raid_ingang} / {@code zone11_poort4}). The three NPCs have the role {@link #ROL} (the story's "praat" goals of hq16 come first:
 * the quest engine asks before the role). A name text over the cushion; the tracker line "Het Hof van Nooitgenoeg (raid)" from "De laatste
 * duim" until your first clear, while you are in zone 11.
 */
public final class Z11RaidHeraut {
    public static final String ROL = "zone11raid_heraut";
    public static final String FLUISTER = "zone11_fluister", HENDEL = "zone11_hendel", DRUKDUIM = "zone11_drukduim";
    private static boolean klaar;

    private Z11RaidHeraut() {
    }

    static BlockPos plek(String id, BlockPos val) {
        BlockPos b = Z11WereldPlekken.plek(id);
        return b != null ? b : val;
    }

    public static BlockPos fluister() {
        return plek("zone11_raid_fluister", Z11RaidPlekken.start().offset(-3, 0, 3));
    }

    public static BlockPos hendel() {
        return plek("zone11_raid_hendel", Z11RaidPlekken.start().offset(-3, 0, -3));
    }

    public static BlockPos drukduim() {
        BlockPos poort = Z11WereldPlekken.plek("zone11_poort4");
        return plek("zone11_raid_drukduim", poort != null ? poort : new BlockPos(6280, 150, -3529));
    }

    public static BlockPos mand() {
        return plek("zone11_raid_mand", Z11RaidPlekken.start().offset(2, 0, -2));
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        BlockPos a = fluister(), b = hendel(), d = drukduim();
        NpcPlekken.NPC.put(FLUISTER, a);
        NpcPlekken.NPC.put(HENDEL, b);
        NpcPlekken.NPC.put(DRUKDUIM, d);
        Npcs.voegToe(new NpcDef(FLUISTER, a, 90, GuhVariant.GROTGUH, List.of(GuhClothes.KNUS_SJAALTJE), NpcDef.Gedrag.STAAN, ROL, 0.95f));
        Npcs.voegToe(new NpcDef(HENDEL, b, 90, GuhVariant.MIJNGUH, List.of(GuhClothes.WINTER_SCARF), NpcDef.Gedrag.STAAN, ROL, 1.05f));
        Npcs.voegToe(new NpcDef(DRUKDUIM, d, 90, GuhVariant.MIJNGUH, List.of(GuhClothes.WINTER_SCARF), NpcDef.Gedrag.STAAN, ROL, 1.6f));
        NpcRollen.koppel(ROL, Z11RaidHeraut::leg);
        NpcVolg.EXTRA.add(Z11RaidHeraut::volgRegel);
    }

    public static void leg(ServerPlayer p) {
        if (!Z11Raid.open(p)) {
            p.sendSystemMessage(Component.translatable(Z11Raid.dichtTekst(p)).withStyle(ChatFormatting.GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.heraut." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        p.sendSystemMessage(Component.translatable("vadsrijk.zone11raid.hendel").withStyle(ChatFormatting.GRAY));
        Z11Raid.Groep g = Z11Raid.groep();
        p.sendSystemMessage(g == null ? Component.translatable("vadsrijk.zone11raid.wacht.vrij").withStyle(ChatFormatting.GREEN)
                : Component.translatable("vadsrijk.zone11raid.wacht.bezet", g.n, Math.min(Z11RaidPlekken.HALTES, g.halte), Z11Raid.RIJ.size())
                        .withStyle(ChatFormatting.GOLD));
    }

    @Nullable
    static NpcPayloads.VolgRegel volgRegel(ServerPlayer p) {
        if (!Vadsrijk.in(p) || Z11Raid.inGroep(p) || VadsrijkZones.zoneVan(p.getX(), p.getZ()) != VadsrijkZones.Zone.Z11 || !Z11Raid.open(p) || p.isCreative()
                || Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false)) {
            return null;
        }
        return volgRegel();
    }

    static NpcPayloads.VolgRegel volgRegel() {
        String k = "vadsrijk.zone11raid.volg.";
        return new NpcPayloads.VolgRegel("zone11raid", false, Component.translatable(k + "titel"), Component.translatable(k + "wat"), Component.translatable(k + "waar"),
                Optional.of(Component.translatable(k + "extra")), Optional.of(Z11RaidPlekken.start()));
    }

    // ---- the name text over the cushion, the cushion basket ----------------------------------------------------------------------

    static void tick(ServerLevel sl, long nu) {
        if (nu % 100 == 0) {
            bord(sl, true);
        }
    }

    static int bord(ServerLevel sl, boolean wacht) {
        Vec3 v = Vec3.atBottomCenterOf(Z11RaidPlekken.start()).add(0, 3.0, 0);
        BlockPos bp = BlockPos.containing(v);
        if (!sl.hasChunkAt(bp) || (wacht && !Dubbel.klaar(sl, bp)) || sl.players().stream().noneMatch(p -> p.position().distanceToSqr(v) < 48 * 48)) {
            return 0;
        }
        Component[] regels = {Component.translatable("vadsrijk.zone11raid.bord.titel").withStyle(s -> s.withBold(true).withColor(0xFFB8D8)),
                Component.translatable("vadsrijk.zone11raid.bord.1").withStyle(ChatFormatting.WHITE)};
        for (int i = 0; i < regels.length; i++) {
            Vec3 p = i == 0 ? v.add(0, DungeonBord.HOOG_ONDER, 0) : v;
            String sleutel = "zone11raidbord:" + i;
            Entity e = Dubbel.zoek(sl, sleutel);
            if (e != null && e.position().distanceToSqr(p) < 0.04) {
                continue;
            }
            if (e != null) {
                e.discard();
            }
            Display.TextDisplay t = DungeonBord.maak(sl, p, regels[i], i == 0 ? DungeonBord.SCHAAL_NAAM : DungeonBord.SCHAAL_ONDER, sleutel);
            if (t != null) {
                t.addTag("guhs_zone11raid_bord");
            }
        }
        // the cushion basket of Knus: a basket with cushions in it (block displays, one of each)
        Vec3 m = Vec3.atBottomCenterOf(mand());
        Object[][] delen = {{Blocks.BARREL.defaultBlockState(), 0.0, 0.9f}, {Blocks.PINK_WOOL.defaultBlockState(), 0.85, 0.7f}, {Blocks.LIME_WOOL.defaultBlockState(), 1.35, 0.55f}};
        for (int i = 0; i < delen.length; i++) {
            String sleutel = "zone11raidmand:" + i;
            Vec3 q = m.add(0, (Double) delen[i][1], 0);
            Entity e = Dubbel.zoek(sl, sleutel);
            if (e != null && e.position().distanceToSqr(q) < 0.04) {
                continue;
            }
            if (e != null) {
                e.discard();
            }
            blok(sl, q, (BlockState) delen[i][0], (Float) delen[i][2], sleutel);
        }
        return 1;
    }

    @Nullable
    private static Display.BlockDisplay blok(ServerLevel sl, Vec3 v, BlockState s, float schaal, String sleutel) {
        Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
        if (d == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        tag.put("block_state", NbtUtils.writeBlockState(s));
        tag.putFloat("view_range", 0.6f);
        CompoundTag tr = new CompoundTag();
        net.minecraft.nbt.ListTag t = new net.minecraft.nbt.ListTag(), l = new net.minecraft.nbt.ListTag(), sc = new net.minecraft.nbt.ListTag(), r = new net.minecraft.nbt.ListTag();
        for (float f : new float[] {-schaal / 2, 0, -schaal / 2}) {
            t.add(net.minecraft.nbt.FloatTag.valueOf(f));
        }
        for (float f : new float[] {0, 0, 0, 1}) {
            l.add(net.minecraft.nbt.FloatTag.valueOf(f));
            r.add(net.minecraft.nbt.FloatTag.valueOf(f));
        }
        for (int i = 0; i < 3; i++) {
            sc.add(net.minecraft.nbt.FloatTag.valueOf(schaal));
        }
        tr.put("translation", t);
        tr.put("left_rotation", l);
        tr.put("scale", sc);
        tr.put("right_rotation", r);
        tag.put("transformation", tr);
        nl.juiced.guhs.storage.Nbt.load(d, tag);
        d.snapTo(v.x, v.y, v.z, 0, 0);
        d.addTag("guhs_zone11raid_bord");
        Dubbel.merk(d, sleutel);
        sl.addFreshEntity(d);
        return d;
    }
}
