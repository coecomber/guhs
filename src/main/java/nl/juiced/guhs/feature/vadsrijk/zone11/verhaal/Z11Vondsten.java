package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * What you find in Het Keizerrijk: the finds of quests (Vindbaar: {@link Vondsten#vondst}, only while their quest runs, all right-clicked),
 * the 28 Kinderbriefjes (VERHAAL11 7, BESLOTEN V6: a folded note you right-click, visible only after hq11, per player; with or without a quest),
 * the offering bowls of the stair for r4_2, the five letters "Uit Nooitgenoeg" (clicked while na_4 wants them, else a secret you walk up to),
 * the five treasures (a per-player chest of npc.SchatKistjes, found by standing next to it), the four secrets of the book. All per player.
 */
public final class Z11Vondsten {
    /** The keepsakes for 7, 14 and 21 briefjes found. */
    static final Map<Integer, String> BELONING = Map.of(7, "kleurpotloodje", 14, "brievenbusje", 21, "stapeltje_briefjes");
    public static final String BRIEFJE = Z11Ids.MELD + ":briefje", BRIEFJE_TELLER = "teller:zone11_briefje", BRIEF_TELLER = "teller:zone11_brieven",
            SCHAAL_TELLER = "teller:zone11_offerschaal";

    private Z11Vondsten() {
    }

    static void registreer() {
        Z11VerhaalPlekken.VONDSTEN.forEach((soort, v) -> Vondsten.vondst(v.doel(), p -> mist(p, v), (p, sl, id, b) -> vind(p, sl, v, id, b)));
        // the briefjes: marks without a quest after hq11; the objective of r3_10 and na_1
        Vondsten.altijd(BRIEFJE, p -> Z11Haken.wil(p, BRIEFJE_TELLER) ? Map.of() : briefjes(p), (p, sl, id, b) -> vindBriefje(p, nummer(id)));
        Vondsten.vondst(BRIEFJE_TELLER, Z11Vondsten::briefjes, (p, sl, id, b) -> vindBriefje(p, nummer(id)));
        // the letters while na_4 wants them
        Vondsten.vondst(BRIEF_TELLER, p -> Z11Haken.wil(p, BRIEF_TELLER) ? brieven(p) : Map.of(), (p, sl, id, b) -> brief(p, id));
        // r4_2: every offering bowl (the bowls laid in during hq14 count already)
        Vondsten.vondst(SCHAAL_TELLER, Z11Vondsten::schalen, (p, sl, id, b) -> schaal(p, id));
    }

    static int nummer(String id) {
        return Integer.parseInt(id.substring(id.lastIndexOf('_') + 1));
    }

    private static String map(Z11VerhaalPlekken.Vondst v) {
        return v.doel().startsWith("teller:") ? v.doel().substring(7) : "zone11_v_" + v.soort();
    }

    private static Map<String, BlockPos> mist(ServerPlayer p, Z11VerhaalPlekken.Vondst v) {
        if (!v.open().isEmpty() && !Questlog.klaar(p, v.open())) {
            return Map.of();
        }
        String map = map(v);
        if (!v.geef().isEmpty() && Questlog.map(p, map).size() >= v.plekken().size() && Z11Haken.wil(p, v.doel())) {
            Questlog.data(p).remove(map);   // (all picked once, still wanted: they come back)
        }
        return Vondsten.over(p, map, v.plekken());
    }

    static void vind(ServerPlayer p, ServerLevel sl, Z11VerhaalPlekken.Vondst v, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, map(v));
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        Vec3 c = Vec3.atCenterOf(b);
        sl.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, true, c.x, c.y + 0.8, c.z, 10, 0.4, 0.4, 0.4, 0.05);
        p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
        List<String> ids = new ArrayList<>(v.plekken().keySet());
        String zin = v.zin(Math.max(0, ids.indexOf(id)));
        if (zin != null) {
            Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", zin)));
        }
        if (!v.geef().isEmpty()) {
            Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.item(v.geef())));
        } else {
            Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals(v.doel()), 1);
        }
        Questlog.kijkLive(p);
    }

    // ---- the 28 Kinderbriefjes ---------------------------------------------------------------------------------------------------------

    /** The briefjes this player may see and has not picked up yet: "zone11_briefje_n" -> spot (none before hq11). */
    static Map<String, BlockPos> briefjes(ServerPlayer p) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        if (!Questlog.klaar(p, Z11Ids.HOOFD.get(10))) {
            return m;
        }
        Z11VerhaalPlekken.BRIEFJE.forEach((n, b) -> {
            if (!Z11Stand.briefje(p, n)) {
                m.put(Z11Ids.briefjeVlag(n), b);
            }
        });
        return m;
    }

    /** @param n 1..28 */
    static void vindBriefje(ServerPlayer p, int n) {
        if (n < 1 || n > Z11Ids.BRIEFJES || Z11Stand.briefje(p, n)) {
            return;
        }
        Z11Stand.zetBriefje(p, n, true);
        Questlog.map(p, Z11Haken.BRIEFJES).putBoolean(Z11Ids.briefjeVlag(n), true);   // (the teller of r3_10 and na_1 counts this map)
        int aantal = Z11Stand.briefjes(p);
        String Z = Z11Verhaal.Z;
        Z11Verhaal.geluid(p, SoundEvents.BOOK_PAGE_TURN, 1f, 1.3f);
        p.sendSystemMessage(Component.translatable(Z + "briefje.gevonden", aantal, Z11Ids.BRIEFJES).withStyle(ChatFormatting.LIGHT_PURPLE));
        Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(null, Z + "briefje.naam", Z + "briefje." + n)));
        Questlog.kijkLive(p);
        beloning(p);
    }

    /** At 7, 14 and 21 a keepsake, at 28 the advancement (also the net for who logged out at the wrong moment). */
    static void beloning(ServerPlayer p) {
        int aantal = Z11Stand.briefjes(p);
        for (Map.Entry<Integer, String> b : BELONING.entrySet()) {
            if (aantal >= b.getKey() && Z11Haken.eenmalig(p, "briefjes_" + b.getKey())) {
                Z11Verhaal.zeg(p, "briefje.beloning." + b.getKey(), ChatFormatting.GOLD);
                Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.item(b.getValue())));
            }
        }
        if (aantal >= Z11Ids.BRIEFJES && Z11Haken.eenmalig(p, "briefjes_alle")) {
            Z11Verhaal.zeg(p, "briefje.alle", ChatFormatting.LIGHT_PURPLE);
            GuhAdvancements.grant(p, "vr_zone11_briefjes_alle");
        }
    }

    // ---- the offering bowls (r4_2) -----------------------------------------------------------------------------------------------------

    static Map<String, BlockPos> schalen(ServerPlayer p) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        CompoundTag g = Questlog.map(p, "zone11_offerschaal");
        for (int i = 1; i <= 10; i++) {
            BlockPos b = Z11VerhaalPlekken.poi("zone11_offerschaal_" + i);
            if (b != null && !g.getBooleanOr("zone11_offerschaal_" + i, false)) {
                m.put("zone11_offerschaal_" + i, b);
            }
        }
        return m;
    }

    static void schaal(ServerPlayer p, String id) {
        CompoundTag g = Questlog.map(p, "zone11_offerschaal");
        if (g.getBooleanOr(id, false)) {
            return;
        }
        g.putBoolean(id, true);
        Z11Stand.zetSchakelaar(p, id, true);
        Z11Verhaal.zegKey(p, Z11Verhaal.Z + "m.hq14_hongertrappen.offerschaal.0", ChatFormatting.YELLOW);
        Z11Verhaal.geluid(p, SoundEvents.FLOWERING_AZALEA_PLACE, 1f, 1.1f);
        Questlog.kijkLive(p);
    }

    // ---- the letters "Uit Nooitgenoeg" ------------------------------------------------------------------------------------------------

    /** May this letter be found now? (VERHAAL11 10) */
    static boolean briefOpen(ServerPlayer p, String id) {
        return switch (id) {
            case "dubbel" -> Z11Haken.gedaanIn(p, Z11Ids.HOOFD.get(2), Z11Ids.MELD + ":boekwissel");
            case "ketel" -> Questlog.klaar(p, Z11Ids.HOOFD.get(5));
            case "loket" -> Questlog.klaar(p, Z11Ids.HOOFD.get(9));
            case "grijp" -> Questlog.klaar(p, Z11Ids.HOOFD.get(13));
            case "verlanglijstje" -> Questlog.klaar(p, Z11Ids.HOOFD.get(16));
            default -> false;
        };
    }

    static boolean heeftBrief(ServerPlayer p, String id) {
        return Questlog.map(p, Z11Haken.BRIEVEN).getBooleanOr(id, false);
    }

    /** na_4: the letters that lie there now and that you do not have yet. */
    static Map<String, BlockPos> brieven(ServerPlayer p) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        Z11VerhaalPlekken.BRIEF.forEach((id, b) -> {
            if (!heeftBrief(p, id) && briefOpen(p, id)) {
                m.put(id, b);
            }
        });
        return m;
    }

    static void brief(ServerPlayer p, String id) {
        if (!Z11Ids.BRIEVEN.contains(id) || !briefOpen(p, id) || heeftBrief(p, id)) {
            return;
        }
        Questlog.map(p, Z11Haken.BRIEVEN).putBoolean(id, true);   // (also the teller of na_4)
        GuhAdvancements.grant(p, "vr_zone11_brief_" + id);
        Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.item("grauwe_brief")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
        List<Praat.Regel> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            l.add(new Praat.Regel(null, i == 0 ? "vadsrijk.npc.verteller" : Z11Verhaal.Z + "brief.naam", Z11Verhaal.Z + "brief." + id + "." + i));
        }
        Praat.scene(p, Z11Verhaal.SLEUTEL, l);
        Questlog.kijkLive(p);
    }

    // ---- every check -------------------------------------------------------------------------------------------------------------------

    static void zoekAlles(ServerPlayer p, ServerLevel sl) {
        CompoundTag schat = Questlog.map(p, Z11Haken.SCHATTEN);
        for (Map.Entry<String, BlockPos> e : Z11VerhaalPlekken.SCHAT.entrySet()) {
            if (schat.getBooleanOr(e.getKey(), false) || !schatOpen(p, e.getKey())) {
                continue;
            }
            glinster(p, sl, e.getValue(), ParticleTypes.WAX_ON, 14);
            if (NpcHaken.bij(p, e.getValue(), 4, 6)) {
                schat(p, e.getKey(), e.getValue());
            }
        }
        boolean klik = Z11Haken.wil(p, BRIEF_TELLER);   // (na_4 runs: the letters are objects you click)
        for (Map.Entry<String, BlockPos> e : Z11VerhaalPlekken.BRIEF.entrySet()) {
            if (!klik && !heeftBrief(p, e.getKey()) && briefOpen(p, e.getKey())) {
                glinster(p, sl, e.getValue(), new DustParticleOptions(0x8A8A9A, 1.2f), 10);
                if (!Praat.bezig(p) && NpcHaken.bij(p, e.getValue(), 2.5, 6)) {
                    brief(p, e.getKey());
                    return;
                }
            }
        }
    }

    /** The treasures that may be found now (VERHAAL11 9.4). */
    static boolean schatOpen(ServerPlayer p, String id) {
        return switch (id) {
            case "zone11_schat_pomp" -> Questlog.klaar(p, Z11Ids.HOOFD.get(3));
            case "zone11_schat_schoorsteen" -> Questlog.status(p, "zone11_r2_9_schoorsteen") != 0;
            case "zone11_schat_dossier" -> Questlog.klaar(p, Z11Ids.HOOFD.get(9));
            case "zone11_schat_grijphaak" -> Questlog.klaar(p, Z11Ids.HOOFD.get(14));
            case "zone11_schat_troonkussen" -> Questlog.klaar(p, Z11Ids.HOOFD.get(16));
            default -> false;
        };
    }

    private static void schat(ServerPlayer p, String id, BlockPos b) {
        Questlog.map(p, Z11Haken.SCHATTEN).putBoolean(id, true);
        p.level().playSound(null, b, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.3f);
        RijkScenes.titel(p, Component.translatable(Z11Verhaal.Z + "schat.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z11Verhaal.Z + "schat." + id),
                60, 0xFFD24A);
        BasisType bt = stukVoor(p);
        List<ItemStack> buit = bt == null ? List.of() : List.of(Rollen.stack(Rollen.rol(bt, Math.max(1, Spelers.level(p)), Zeldzaamheid.EPISCH, p.getRandom())));
        LootBundel.laatVallen(p, Vec3.atCenterOf(b).add(0, 0.8, 0), new LootTabel.Resultaat(buit, 40000), 2);
        GuhAdvancements.grant(p, "vr_" + id);
        if (id.equals("zone11_schat_troonkussen") && Z11Haken.eenmalig(p, "kroontje")) {
            Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.item("precies_kroontje")));
        }
    }

    /** A random piece the player can use (ZonePools falls back to a lower zone by itself until zone 11 has its own). */
    @Nullable
    static BasisType stukVoor(ServerPlayer p) {
        for (int z = Z11Ids.ZONE; z >= 7; z--) {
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

    // ---- the secrets of the book -------------------------------------------------------------------------------------------------------

    static boolean geheim(ServerPlayer p, String id) {
        return Questlog.map(p, Z11Haken.GEHEIM).getBooleanOr(id, false);
    }

    static void vindGeheim(ServerPlayer p, String id) {
        if (!Z11Ids.GEHEIMEN.contains(id) || geheim(p, id)) {
            return;
        }
        Questlog.map(p, Z11Haken.GEHEIM).putBoolean(id, true);
        String k = Questlog.vlag(p, Z11Ids.VLAG_KEIZER) && net.minecraft.locale.Language.getInstance().has(Z11Verhaal.Z + "geheim.na." + id)
                ? "geheim.na." + id : "geheim.tekst." + id;
        Z11Verhaal.zeg(p, k, ChatFormatting.AQUA);
        GuhAdvancements.grant(p, "vr_" + id);
    }

    /** The secret spots (checked with the story's spots): the hollow under the bottom tread (also without r4_6), the purr hole (lie down). */
    static void plekjes(ServerPlayer p) {
        if (Z11Haken.bij(p, "zone11_eerste_kom", 2.5) && !Z11Haken.wil(p, Z11Ids.MELD + ":eerste_kom")) {
            vindGeheim(p, "zone11_geheim_eerste_kom");
        }
        if (p.isCrouching() && Z11Haken.bij(p, "zone11_spinhol", 3)) {
            if (!geheim(p, "zone11_geheim_spinhol")) {
                vindGeheim(p, "zone11_geheim_spinhol");
            } else if (Questlog.vlag(p, Z11Ids.VLAG_KEIZER) && Z11Haken.probeer(p, "spinhol", 20 * 600)) {
                Z11Verhaal.zeg(p, "spinhol.na", ChatFormatting.LIGHT_PURPLE);
            }
        }
    }

    /** The nets of every 5 s: the letter in the Afgifteboek, Aanvraag Nummer Een, the briefjes' map and keepsakes. */
    static void netten(ServerPlayer p) {
        if (briefOpen(p, "dubbel") && !heeftBrief(p, "dubbel")) {
            brief(p, "dubbel");
            return;
        }
        if (Questlog.klaar(p, Z11Ids.HOOFD.get(9)) && !geheim(p, "zone11_geheim_aanvraag_een")) {
            vindGeheim(p, "zone11_geheim_aanvraag_een");
        }
        CompoundTag m = Questlog.map(p, Z11Haken.BRIEFJES);
        for (int n = 1; n <= Z11Ids.BRIEFJES; n++) {
            if (Z11Stand.briefje(p, n) && !m.getBooleanOr(Z11Ids.briefjeVlag(n), false)) {
                m.putBoolean(Z11Ids.briefjeVlag(n), true);
            }
        }
        beloning(p);
    }
}
