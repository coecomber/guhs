package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * What you find in De Holle Berg: the 21 Gelukssteentjes (VERHAAL10 7; a real carved stone you right-click, see {@link Z10Vindbaar}) and
 * De Gelukswand, the finds of quests (Vindbaar: {@link Vondsten#vondst}, only while their quest runs, all right-clicked), the four treasures,
 * the five letters (clicked while ga2 wants them, else a secret you walk up to), the four secrets of the book. All per player.
 */
public final class Z10Vondsten {
    /** find kind -> the item it gives (a collect objective) or null (a counter "teller:zone10_<kind>"). */
    static final Map<String, String> ITEM = Map.of("glimzwam", "glimzwam", "steenwortel", "steenwortel", "glimvis", "glimvis", "erts", "zingend_erts");
    /** The rewards for 7, 14 and 21 steentjes found. */
    static final Map<Integer, String> BELONING = Map.of(7, "steentjeszakje", 14, "kerfmesje", 21, "gelukswandje");

    private Z10Vondsten() {
    }

    static String doel(String soort) {
        String i = ITEM.get(soort);
        return i != null ? "guhs:vr_zone10_npc_" + i : "teller:zone10_" + soort;
    }

    /** Vindbaar: every find kind is an object you right-click (its look: data/guhs/vadsrijk/vondsten/zone10.json); steentjes, letters: Z10Vindbaar. */
    static void registreer() {
        Vondsten.IN_VOLGORDE.add("zone10_");
        Z10VerhaalPlekken.VONDST.forEach((soort, plekken) -> Vondsten.vondst(doel(soort), p -> mist(p, soort, plekken), (p, sl, id, b) -> vind(p, sl, soort, id, b)));
        Z10Vindbaar.registreer();
    }

    private static Map<String, BlockPos> mist(ServerPlayer p, String soort, Map<String, BlockPos> plekken) {
        String map = "zone10_" + soort;
        if (ITEM.containsKey(soort) && Questlog.map(p, map).size() >= plekken.size() && Z10Haken.wil(p, doel(soort))) {
            Questlog.data(p).remove(map);   // (all picked once, still wanted: they grow back)
        }
        return Vondsten.over(p, map, plekken);
    }

    public static void vind(ServerPlayer p, ServerLevel sl, String soort, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, "zone10_" + soort);
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        int n = gevonden.size(), van = Z10VerhaalPlekken.VONDST.getOrDefault(soort, Map.of()).size();
        Vec3 c = Vec3.atCenterOf(b);
        sl.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, true, c.x, c.y + 0.8, c.z, 10, 0.4, 0.4, 0.4, 0.05);
        p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
        String Z = Z10Verhaal.Z;
        String it = ITEM.get(soort);
        if (it != null) {
            Questlog.geef(p, new ItemStack(Z10VerhaalRegistry.item(it)));
            if (n >= van) {
                Questlog.data(p).remove("zone10_" + soort);   // (all of them picked: they grow back, for the next quest that wants them)
            }
            if (soort.equals("glimvis")) {
                Z10Verhaal.zeg(p, "glimvis", ChatFormatting.AQUA);
            }
            return;
        }
        switch (soort) {
            case "opateken" -> Z10Verhaal.zeg(p, "opateken." + Math.min(3, n), ChatFormatting.WHITE);
            case "tablet" -> {
                p.sendSystemMessage(Component.translatable(Z + "tablet.gevonden", n, van).withStyle(ChatFormatting.GOLD));
                int nr = Integer.parseInt(id.substring(id.lastIndexOf('_') + 1));
                p.sendSystemMessage(Component.translatable(Z + "tablet." + nr).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            case "boorgat" -> Z10Verhaal.zeg(p, "boorgat", ChatFormatting.GREEN, n, van);
            case "nest" -> Z10Verhaal.zeg(p, Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) ? "nest.na" : "nest", ChatFormatting.GOLD, n);
            case "spoor" -> Z10Verhaal.zeg(p, "spoor", ChatFormatting.GRAY);
            default -> {
            }
        }
        Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:zone10_" + soort), 1);
        Questlog.kijkLive(p);
    }

    // ---- every check -------------------------------------------------------------------------------------------------------------------

    static void zoekAlles(ServerPlayer p, ServerLevel sl) {
        brievenTellen(p);
        CompoundTag schat = Questlog.map(p, Z10Haken.SCHATTEN);
        for (Map.Entry<String, BlockPos> e : Z10VerhaalPlekken.SCHAT.entrySet()) {
            if (schat.getBooleanOr(e.getKey(), false) || !schatOpen(p, e.getKey())) {
                continue;
            }
            glinster(p, sl, e.getValue(), ParticleTypes.WAX_ON, 14);
            if (NpcHaken.bij(p, e.getValue(), 4, Z10VerhaalPlekken.VIND_HOOGTE)) {
                schat(p, e.getKey(), e.getValue());
            }
        }
        boolean klik = Z10Haken.wil(p, Z10Vindbaar.BRIEF);   // (ga2 runs: the letters are objects you click, Z10Vindbaar)
        for (Map.Entry<String, BlockPos> e : Z10VerhaalPlekken.BRIEF.entrySet()) {
            if (!klik && !Z10Verhaal.heeftBrief(p, e.getKey()) && Z10Verhaal.briefOpen(p, e.getKey())) {
                glinster(p, sl, e.getValue(), new DustParticleOptions(0x8A8A9A, 1.2f), 10);
                if (!Praat.bezig(p) && NpcHaken.bij(p, e.getValue(), 2.5, Z10VerhaalPlekken.VIND_HOOGTE)) {
                    Z10Verhaal.brief(p, e.getKey());
                    return;
                }
            }
        }
    }

    /** ga2: letters found before the quest was taken count too. */
    static void brievenTellen(ServerPlayer p) {
        String doel = Z10Ids.MELD + ":brief";
        if (!Z10Haken.wil(p, doel)) {
            return;
        }
        int n = Questlog.map(p, Z10Haken.BRIEVEN).size();
        for (int i = Z10Haken.stand(p, doel); i < n && Z10Haken.wil(p, doel); i++) {
            Z10Haken.meld(p, "brief");
        }
    }

    /** The treasures that may be found now: the storeroom behind the third gate only once it is open (vr2). */
    static boolean schatOpen(ServerPlayer p, String id) {
        return !id.equals("zone10_schat_voorraadkamer") || Questlog.klaar(p, "zone10_vr2_poorten") || Z10Haken.stand(p, Z10Ids.MELD + ":poort") >= 3;
    }

    private static void schat(ServerPlayer p, String id, BlockPos b) {
        Questlog.map(p, Z10Haken.SCHATTEN).putBoolean(id, true);
        p.level().playSound(null, b, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.3f);
        RijkScenes.titel(p, Component.translatable(Z10Verhaal.Z + "schat.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z10Verhaal.Z + "schat." + id), 60,
                0xFFD24A);
        BasisType bt = stukVoor(p);
        List<ItemStack> buit = bt == null ? List.of() : List.of(Rollen.stack(Rollen.rol(bt, Math.max(1, Spelers.level(p)), Zeldzaamheid.EPISCH, p.getRandom())));
        LootBundel.laatVallen(p, Vec3.atCenterOf(b).add(0, 0.8, 0), new LootTabel.Resultaat(buit, 30000), 2);
        GuhAdvancements.grant(p, "vr_" + id);
        if (id.equals("zone10_schat_voorraadkamer") && Z10Haken.eenmalig(p, "lepel")) {
            Questlog.geef(p, new ItemStack(Z10VerhaalRegistry.item("opscheplepel")));
        }
    }

    /** A random piece the player can use (ZonePools falls back to a lower zone by itself until zone 10 has its own). */
    @Nullable
    static BasisType stukVoor(ServerPlayer p) {
        for (int z = Z10Ids.ZONE; z >= 7; z--) {
            BasisType bt = ZonePools.stuk(z, Spelers.data(p).klasse, p.getRandom());
            if (bt != null) {
                return bt;
            }
        }
        return null;
    }

    private static void glinster(ServerPlayer p, ServerLevel sl, BlockPos b, ParticleOptions soort, double straal) {
        double dx = p.getX() - (b.getX() + 0.5), dz = p.getZ() - (b.getZ() + 0.5);
        if (dx * dx + dz * dz < straal * straal && Math.abs(p.getY() - b.getY()) < 10) {
            sl.sendParticles(p, soort, false, false, b.getX() + 0.5, b.getY() + 0.8, b.getZ() + 0.5, 2, 0.25, 0.3, 0.25, 0.01);
        }
    }

    // ---- the 21 Gelukssteentjes --------------------------------------------------------------------------------------------------------

    /** @param n 1..21 */
    static void vindSteentje(ServerPlayer p, int n) {
        if (Z10Stand.steentje(p, n)) {
            return;
        }
        Z10Stand.zetSteentje(p, n, true);
        int aantal = Z10Stand.steentjes(p);
        String Z = Z10Verhaal.Z;
        Z10Verhaal.geluid(p, SoundEvents.STONE_HIT, 1f, 1.6f);
        p.sendSystemMessage(Component.translatable(Z + "steentje.gevonden", aantal, Z10Ids.STEENTJES).withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.translatable(Z + "steentje.gezicht", Component.translatable(Z + "steentje." + n + ".gezicht")).withStyle(ChatFormatting.YELLOW));
        p.sendSystemMessage(n == 17 ? Component.translatable(Z + "steentje.17.achter").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                : Component.translatable(Z + "steentje.achter", Component.translatable(Z + "steentje." + n + ".achter")).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        Z10Haken.meld(p, "steentje");
        beloning(p);
    }

    /** At 7, 14 and 21 a keepsake (also the net for who logged out at the wrong moment). */
    static void beloning(ServerPlayer p) {
        int aantal = Z10Stand.steentjes(p);
        for (Map.Entry<Integer, String> b : BELONING.entrySet()) {
            if (aantal >= b.getKey() && Z10Haken.eenmalig(p, "steentjes_" + b.getKey())) {
                Z10Verhaal.zeg(p, "steentje.beloning." + b.getKey(), ChatFormatting.GOLD);
                Questlog.geef(p, new ItemStack(Z10VerhaalRegistry.item(b.getValue())));
            }
        }
        if (aantal >= Z10Ids.STEENTJES) {
            GuhAdvancements.grant(p, "vr_zone10_steentjes_alle");
        }
    }

    /** How many steentjes this player carries that are not in the wall yet. */
    static int losseSteentjes(ServerPlayer p) {
        return los(p).size();
    }

    private static List<Integer> los(ServerPlayer p) {
        List<Integer> los = new ArrayList<>();
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            if (Z10Stand.steentje(p, n) && !Z10Stand.inWand(p, n)) {
                los.add(n);
            }
        }
        return los;
    }

    /** De Gelukswand: lay back what you found (a question when there is something to lay); true when it asked. */
    static boolean wand(ServerPlayer p) {
        return !los(p).isEmpty() && Z10Haken.probeer(p, "wand", 400) && wandNu(p);
    }

    /** The question now (a click on the wall's mark: no waiting time). */
    static boolean wandNu(ServerPlayer p) {
        List<Integer> los = los(p);
        if (los.isEmpty()) {
            return false;
        }
        Z10Keuze.vraag(p, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", Z10Verhaal.Z + "gelukswand.vraag", los.size())), 0,
                new Z10Keuze.Keus(Z10Verhaal.Z + "gelukswand.ja", x -> leg(x, los)), new Z10Keuze.Keus(Z10Verhaal.Z + "gelukswand.nee", x -> {
                }));
        return true;
    }

    static void leg(ServerPlayer p, List<Integer> los) {
        for (int n : los) {
            Z10Stand.zetWand(p, n, true);
            p.sendSystemMessage(Component.translatable(Z10Verhaal.Z + "gelukswand.leg", n).withStyle(ChatFormatting.YELLOW));
            if (Z10Haken.wil(p, Z10Ids.MELD + ":gelukswand")) {
                Z10Haken.meld(p, "gelukswand");
            }
        }
        Z10Verhaal.geluid(p, SoundEvents.STONE_PLACE, 1f, 1.2f);
        boolean vol = true;
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            vol &= Z10Stand.inWand(p, n);
        }
        if (vol) {
            Z10Verhaal.zeg(p, "gelukswand.vol", ChatFormatting.GOLD);
            GuhAdvancements.grant(p, "vr_zone10_wand_vol");
        }
    }

    // ---- the secrets of the book, and the little things -------------------------------------------------------------------------------

    /** Found: in our map, or (the map from the oldest books) the kerker slice's own flag {@code zone10_geheim_kaartje}. */
    static boolean geheim(ServerPlayer p, String id) {
        return Questlog.map(p, Z10Haken.GEHEIM).getBooleanOr(id, false) || Questlog.vlag(p, id);
    }

    static void vindGeheim(ServerPlayer p, String id) {
        if (geheim(p, id)) {
            return;
        }
        Questlog.map(p, Z10Haken.GEHEIM).putBoolean(id, true);
        String k = id.equals("zone10_geheim_platte_top") && Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) ? "geheim.tekst." + id + ".na" : "geheim.tekst." + id;
        Z10Verhaal.zeg(p, k, ChatFormatting.AQUA);
        GuhAdvancements.grant(p, "vr_" + id);
        if (id.equals("zone10_geheim_zevende_sokkel")) {
            Z10Haken.meld(p, "zevende_sokkel");
        }
    }

    /** The secret spots (checked with the story's spots). */
    static void plekjes(ServerPlayer p) {
        if (Z10Haken.bij(p, "zone10_platte_top", 14)) {
            vindGeheim(p, "zone10_geheim_platte_top");
        }
        if (Z10Haken.bij(p, "zone10_duimtuintje", 5)) {
            if (!geheim(p, "zone10_geheim_duimtuintje")) {
                Z10Verhaal.zeg(p, "duimtuintje", ChatFormatting.GOLD);
            }
            vindGeheim(p, "zone10_geheim_duimtuintje");
            if (Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) && Z10Haken.eenmalig(p, "duimtuintje_na")) {
                Z10Verhaal.zeg(p, "duimtuintje.na", ChatFormatting.LIGHT_PURPLE);
            }
        }
        if (Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) && Z10Haken.bij(p, "zone10_lege_sokkel", 2)) {
            vindGeheim(p, "zone10_geheim_zevende_sokkel");
        }
        if (Z10Haken.bij(p, "zone10_echokamer", 5) && Z10Haken.eenmalig(p, "echokamer")) {
            Z10Verhaal.zeg(p, "echokamer", ChatFormatting.GRAY);
        }
    }

    /** The nets of every 5 s: the map from the dungeon's first clear (only when the kerker slice did not hand it out itself), the steentjes' keepsakes. */
    static void netten(ServerPlayer p) {
        if (Questlog.vlag(p, Z10Ids.VLAG_KERKER_KLAAR) && !geheim(p, "zone10_geheim_kaartje")) {
            Z10Verhaal.zeg(p, "kaartje", ChatFormatting.GOLD);
            Questlog.geef(p, new ItemStack(Z10VerhaalRegistry.item("kaartje")));
            vindGeheim(p, "zone10_geheim_kaartje");
            Z10Verhaal.zeg(p, "kerker.kiezelbaard", ChatFormatting.GRAY);
        }
        beloning(p);
    }
}
