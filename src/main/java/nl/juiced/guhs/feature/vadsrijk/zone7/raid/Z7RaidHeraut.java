package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.dubbel.Dubbel;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonBord;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPayloads;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcVolg;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * Z7-RAID: the raid explains itself (like zone 6's Z6RaidHeraut).
 * <ul>
 *   <li><b>Two whisperers</b> (role {@link #ROL}): Omroeper Fluisterfluit on the tower plinth next to the south door, and
 *       Suppoost Sssst in De Stille Wachtzaal next to the copper start circle. A click explains the raid and says whether the tower
 *       is free (and whether it is open for you yet).</li>
 *   <li><b>Name texts</b> over the door, the start circle and the exit (DungeonBord style).</li>
 *   <li><b>The tracker</b>: from {@code z7_raid:open} until your first clear, while you are in zone 7: "De Wijstoren (raid)".</li>
 * </ul>
 */
public final class Z7RaidHeraut {
    public static final String ROL = "z7raid_heraut";
    public static final String BUITEN = "z7raid_heraut", ZAAL = "z7raid_zaalwachter";
    static final String TAG = "guhs_z7raid_bord";
    private static boolean klaar;

    private Z7RaidHeraut() {
    }

    public static BlockPos herautBuiten() {
        return Z7RaidPlekken.poort().offset(5, 2, -2);
    }

    public static BlockPos zaalwachter() {
        return Z7RaidPlekken.midden(0).offset(1, 0, 4);
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        BlockPos b = herautBuiten(), z = zaalwachter();
        NpcPlekken.NPC.put(BUITEN, b);
        NpcPlekken.NPC.put(ZAAL, z);
        Npcs.voegToe(new NpcDef(BUITEN, b, 180, GuhVariant.NORMAL, List.of(GuhClothes.KERMIS_HOED, GuhClothes.MONOCLE, GuhClothes.KERMIS_JASJE), NpcDef.Gedrag.STAAN,
                ROL, 1.05f));
        Npcs.voegToe(new NpcDef(ZAAL, z, 180, GuhVariant.SNOW, List.of(GuhClothes.POLICE_CAP, GuhClothes.BLACK_BOWTIE), NpcDef.Gedrag.STAAN, ROL, 1f));
        NpcRollen.koppel(ROL, Z7RaidHeraut::leg);
        NpcVolg.EXTRA.add(Z7RaidHeraut::volgRegel);
    }

    public static void leg(ServerPlayer p) {
        for (int i = 1; i <= 4; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.heraut." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        if (!Z7Raid.open(p)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z7raid.heraut.dicht").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        Z7Raid.Groep g = Z7Raid.groep();
        p.sendSystemMessage(g == null ? Component.translatable("vadsrijk.z7raid.wachtzaal.vrij").withStyle(ChatFormatting.GREEN)
                : Component.translatable("vadsrijk.z7raid.wachtzaal.bezet", g.n, Math.min(Z7RaidPlekken.VERDIEPINGEN, g.verdieping), Z7Raid.RIJ.size())
                        .withStyle(ChatFormatting.GOLD));
    }

    @Nullable
    static NpcPayloads.VolgRegel volgRegel(ServerPlayer p) {
        if (!Vadsrijk.in(p) || !Spelers.data(p).gezien.contains(Z7Raid.OPEN_VLAG) || Spelers.data(p).extra("z7raid").getBooleanOr("clear", false)
                || Z7Raid.inGroep(p)) {
            return null;
        }
        boolean zaal = Z7RaidPlekken.verdieping(p.getX(), p.getY(), p.getZ()) == 0;
        if (!zaal && !Z7WereldPlekken.inTegels(p.getX(), p.getZ())) {
            return null;
        }
        return volgRegel(zaal);
    }

    static NpcPayloads.VolgRegel volgRegel(boolean zaal) {
        String k = "vadsrijk.z7raid.volg.";
        BlockPos doel = zaal ? BlockPos.containing(Z7RaidPlekken.start()) : Z7RaidPlekken.poort().north(3);
        return new NpcPayloads.VolgRegel("z7raid", false, Component.translatable(k + "titel"), Component.translatable(k + (zaal ? "wat.zaal" : "wat.poort")),
                Component.translatable(k + (zaal ? "waar.zaal" : "waar.poort")), Optional.of(Component.translatable(k + "extra")), Optional.of(doel));
    }

    // ---- name texts ------------------------------------------------------------------------------------------------------------

    private record Bord(String id, Vec3 plek, Component naam, @Nullable Component onder) {
    }

    static final int KLEUR_TOREN = 0xC8C8D8, KLEUR_CIRKEL = 0xF2A65A, KLEUR_UITGANG = 0xFF9AD8;

    private static List<Bord> borden() {
        BlockPos d = Z7RaidPlekken.poort();
        Vec3 c = Z7RaidPlekken.start();
        BlockPos u = Z7RaidPlekken.uitgang();
        String k = "vadsrijk.z7raid.bord.";
        return List.of(
                new Bord("poort", new Vec3(d.getX() + 0.5, d.getY() + 7.3, d.getZ() - 3.5), naam(k + "poort.titel", KLEUR_TOREN),
                        Component.translatable(k + "poort.1").append(" · ").append(Component.translatable(k + "poort.2")).withStyle(ChatFormatting.WHITE)),
                new Bord("cirkel", c.add(0, 3.0, 0), naam(k + "cirkel.titel", KLEUR_CIRKEL), Component.translatable(k + "cirkel.1").withStyle(ChatFormatting.WHITE)),
                new Bord("uitgang", Vec3.atBottomCenterOf(u).add(0, 3.0, 0), naam(k + "uitgang.titel", KLEUR_UITGANG), null));
    }

    private static Component naam(String key, int kleur) {
        return Component.translatable(key).withStyle(s -> s.withBold(true).withColor(kleur));
    }

    static void tick(ServerLevel sl, long nu) {
        if (nu % 100 != 0) {
            return;
        }
        for (Bord b : borden()) {
            houd(sl, b, true);
        }
    }

    static int houd(ServerLevel sl, Bord b, boolean wacht) {
        BlockPos bp = BlockPos.containing(b.plek());
        if (!sl.hasChunkAt(bp) || (wacht && !Dubbel.klaar(sl, bp))
                || sl.players().stream().noneMatch(p -> p.position().distanceToSqr(b.plek()) < 48 * 48)) {
            return 0;
        }
        Component[] regels = b.onder() == null ? new Component[] {b.naam()} : new Component[] {b.naam(), b.onder()};
        for (int i = 0; i < regels.length; i++) {
            Vec3 p = b.onder() != null && i == 0 ? b.plek().add(0, DungeonBord.HOOG_ONDER, 0) : b.plek();
            String sleutel = "z7raidbord:" + b.id() + ":" + i;
            Entity e = Dubbel.zoek(sl, sleutel);
            if (e != null && e.position().distanceToSqr(p) < 0.04) {
                continue;
            }
            if (e != null) {
                e.discard();
            }
            Display.TextDisplay t = DungeonBord.maak(sl, p, regels[i], i == 0 ? DungeonBord.SCHAAL_NAAM : DungeonBord.SCHAAL_ONDER, sleutel);
            if (t != null) {
                t.addTag(TAG);
            }
        }
        return 1;
    }

    static int houdAlles(ServerLevel sl) {
        int n = 0;
        for (Bord b : borden()) {
            n += houd(sl, b, false);
        }
        return n;
    }

    static int telBorden(ServerLevel sl) {
        int n = 0;
        for (Bord b : borden()) {
            n += sl.getEntitiesOfClass(Display.TextDisplay.class, new AABB(BlockPos.containing(b.plek())).inflate(2),
                    e -> e.entityTags().contains(TAG) && e.entityTags().contains(DungeonBord.TAG)).isEmpty() ? 0 : 1;
        }
        return n;
    }
}
