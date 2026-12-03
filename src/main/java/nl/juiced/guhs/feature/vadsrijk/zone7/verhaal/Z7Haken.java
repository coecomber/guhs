package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.wereld.Uitkijken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * Zone 7 on top of zone 1's quest hooks (NpcHaken already counts talk, cheer-up, campfire and boss objectives):
 * <ul>
 *   <li>NPC clicks before the normal quest dialogue ({@code QuestMotor.KLIK_VOOR}): Monteur Moer builds the Stoomstapper, the empty
 *       bench where Fluisterpoot sat (after step 5), the loud lines after step 4 (the town stops whispering);</li>
 *   <li>the spots, counted IN STORY ORDER (every earlier objective of that quest done) with their own radius, plus what happens there
 *       (the Stiltebevel poster, the Vadsleiding, the Wijstoren, the Grauwe brieven, ...);</li>
 *   <li>fallbacks when another zone-7 slice is not in the tree: the drawbridge, the tram ride, the dungeon, the ward puzzles, the cave
 *       run, the field bosses: the quest meld still comes, so nothing soft-locks (and a cut-short drawbridge scene is asked again);</li>
 *   <li>secrets: 8 knuffels, 3 treasures, 4 lookouts; side-quest finds only while their quest runs; the epilogue after the raid;</li>
 *   <li>the tracker hop to Vadswatt from far away (QuestStap.ROUTES): via the airship to the Zijdeland, then north over the bridge.</li>
 * </ul>
 * Per-player memory in {@code extra("npc")}: maps z7_knuffels, z7_schatten, z7_brieven, the find kinds (z7_schroot ...),
 * z7_gegeven (one-off moments).
 */
public final class Z7Haken {
    public static final String KNUFFELS = "z7_knuffels", SCHATTEN = "z7_schatten", GEGEVEN = "z7_gegeven", BRIEVEN = "z7_brieven";
    public static final String HQ01 = "z7_hq01_ophaalbrug", HQ02 = "z7_hq02_stille_bevel", HQ03 = "z7_hq03_raderstation", HQ04 = "z7_hq04_hart",
            HQ05 = "z7_hq05_wijstoren";
    public static final List<String> HOOFD = List.of(HQ01, HQ02, HQ03, HQ04, HQ05);
    public static final String EERSTE = HQ01;
    /** Zone 6's last main quest (zone 7's step 1 follows it). */
    public static final String Z6_LAATSTE = "z6_hq10_moederoase";
    /** The ward chains: wijk -> its quests in order (the last one holds the puzzle). */
    public static final Map<String, List<String>> KETENS = Map.of(
            "ambacht", List.of("z7_amb1_koude_oven", "z7_amb2_messing", "z7_amb3_laatste_klok"),
            "haven", List.of("z7_hav1_sluis", "z7_hav2_kranen", "z7_hav3_ronkie"),
            "uitvinder", List.of("z7_uit1_vonken", "z7_uit2_zeppelinwrak", "z7_uit3_prototype", "z7_uit4_spoelen"),
            "station", List.of("z7_sta1_brieven", "z7_sta2_grauwe_brief", "z7_sta3_wissels"),
            "platteland", List.of("z7_pla1_molens", "z7_pla2_oogsters", "z7_pla3_schuur", "z7_pla4_draden"));
    /** Field-boss / cave melds and the entity that has to exist for the real fight (else our fallback counts at the spot). */
    static final Map<String, String> BAAS_MELD = Map.of("z7:stoomwals", "guhs:vr_z7_baas_stoomwals", "z7:vonkenkoningin", "guhs:vr_z7_baas_vonkenkoningin");

    /** Players for whom a fallback/retry was tried this visit, with the game time (no spam). */
    private static final Map<UUID, Long> GEPROBEERD = new HashMap<>();
    private static final Set<UUID> BIJ_PUZZEL = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private Z7Haken() {
    }

    static void registreer() {
        Haken.GEBIED_BETREDEN.add(Z7Haken::gebied);
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("z7_"));   // (our spots are counted here, in story order, with their moment)
        QuestMotor.KLIK_VOOR.add(Z7Haken::klikVoor);
        nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot.PLEK_HAKEN.add((p, sl) -> {   // the quest robot: the spot triggers
            vergeetBij(p);
            stap(p, sl);
        });
        nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot.SPOEL.add(Z7Verhaal::spoel);
        QuestMotor.ACTIES.put("z7_klaar", (p, a) -> Z7Verhaal.zone7Klaar(p));
        QuestMotor.ACTIES.put("z7_doe", Z7Verhaal::doeAlle);
        QuestMotor.ACTIES.put("z7_vlieg", (p, a) -> Z7Verhaal.vlieg(p));
        QuestMotor.ACTIES.put("z7_zeppelin", (p, a) -> Z7Verhaal.zeppelin(p, !a.equals("stad")));
        QuestMotor.ACTIES.put("z7_scene", (p, a) -> Z7Verhaal.speel(p, a, null));
        QuestStap.ROUTES.add(Z7Haken::route);
        QuestStap.PLEK_KIEZER.add(Z7Haken::straat);
    }

    /** 1.11.4: "gebied:z7_automaten" and the like: the silent street nearest to the player (outside the zone: the group itself). */
    static String straat(ServerPlayer p, String plek) {
        List<String> l = plek.startsWith("gebied:") ? Z7VerhaalPlekken.GEBIED_KEUZE.get(plek.substring(7)) : null;
        if (l == null || !Z7VerhaalPlekken.zone7(p.getX(), p.getY(), p.getZ())) {
            return plek;
        }
        String best = null;
        double bd = Double.MAX_VALUE;
        for (String g : l) {
            BlockPos b = Z7VerhaalPlekken.GEBIED_DOEL.get(g);
            double dx = b.getX() + 0.5 - p.getX(), dz = b.getZ() + 0.5 - p.getZ(), d = dx * dx + dz * dz;
            if (d < bd) {
                bd = d;
                best = g;
            }
        }
        return "gebied:" + best;
    }

    // ---- quest helpers -------------------------------------------------------------------------------------------------------------

    static boolean actief(ServerPlayer p, String quest) {
        return Questlog.actief(p, quest);
    }

    /** Does an active quest wait for this objective ("soort:waarde" or "poi:x") now, i.e. every EARLIER objective of it is done? */
    static boolean wachtOp(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            if (volgende(p, q, doel) >= 0) {
                return true;
            }
        }
        return false;
    }

    /** The index of the open objective {@code doel} of q when every earlier one is done, else -1. */
    static int volgende(ServerPlayer p, Quest q, String doel) {
        for (int i = 0; i < q.doelen().size(); i++) {
            Quest.Doel d = q.doelen().get(i);
            boolean klaar = Questlog.doelKlaar(p, q, i);
            if (!klaar && d.doel().equals(doel)) {
                return i;
            }
            if (!klaar) {
                return -1;
            }
        }
        return -1;
    }

    static boolean eenmaligNog(ServerPlayer p, String id) {
        return !Questlog.map(p, GEGEVEN).getBooleanOr(id, false);
    }

    /** A one-off story moment, remembered so it never comes twice. */
    static boolean eenmalig(ServerPlayer p, String id) {
        CompoundTag m = Questlog.map(p, GEGEVEN);
        if (m.getBooleanOr(id, false)) {
            return false;
        }
        m.putBoolean(id, true);
        return true;
    }

    // ---- NPC clicks -----------------------------------------------------------------------------------------------------------------

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        String id = g.npcId();
        if (!id.startsWith("z7_")) {
            return false;
        }
        if (id.equals("z7_moer") && wachtOp(p, "z7:stoomstapper")) {   // the mount quest: Moer builds it
            Quest q = Quests.van("z7_rq_stoomstapper");
            List<String> sprekers = q == null ? null : q.praat().get(id);
            if (sprekers != null) {
                Praat.scene(p, Z7Verhaal.SLEUTEL, QuestMotor.regels(p, g, sprekers, q.sleutel() + ".praat." + id + "."));
            }
            Z7Verhaal.doe(p, "z7_rijdier:stoomstapper");
            NpcApi.meld(p, "z7", "stoomstapper");
            return true;
        }
        if (id.equals("z7_fluisterpoot") && Questlog.klaar(p, HQ05)) {   // he fled into the tower with Wijsneus
            Praat.scene(p, Z7Verhaal.SLEUTEL, List.of(new Praat.Regel(null, Z7Verhaal.Z + "fluisterpoot.weg.naam", Z7Verhaal.Z + "fluisterpoot.weg")));
            return true;
        }
        if (Z7Verhaal.luid(p) && niksTeDoen(p, id)) {   // after step 4: the town talks out loud
            String key = Z7Verhaal.Z + "luid." + id;
            if (!net.minecraft.locale.Language.getInstance().has(key)) {
                key = Z7Verhaal.Z + "luid.algemeen." + p.getRandom().nextInt(4);
            }
            Praat.scene(p, Z7Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", key)));
            return true;
        }
        return false;
    }

    /** Only chatter left at this NPC (no quest to give, hand in or talk about, no shop/travel/teacher role)? */
    static boolean niksTeDoen(ServerPlayer p, String id) {
        NpcDef d = Npcs.van(id);
        if (d == null || d.rol() != null && !d.rol().equals("kampwacht") || QuestMotor.EXTRA.containsKey(id) || QuestMotor.reisNpc(id)) {
            return false;
        }
        for (Quest q : Questlog.actieve(p)) {
            if (q.gever().equals(id) || q.inleveren().equals(id)) {
                return false;
            }
            for (Quest.Doel x : q.doelen()) {
                if (x.doel().equals(id)) {
                    return false;
                }
            }
        }
        for (Quest q : Quests.alle().values()) {
            if (q.gever().equals(id) && Questlog.status(p, q.id()) == 0) {
                return false;   // (an offer may still come: let the normal dialogue decide)
            }
        }
        return true;
    }

    // ---- areas --------------------------------------------------------------------------------------------------------------------

    static void gebied(ServerPlayer p, String gebied) {
        if (Z7VerhaalPlekken.STEDEN.contains(gebied)) {
            Tips.toon(p, "vadsrijk.npc.tip.z7_veilig");
            if (!Z7Verhaal.luid(p)) {
                Tips.toon(p, "vadsrijk.npc.tip.z7_fluister");
            }
        }
    }

    /**
     * The tracker: a zone-7 target while you are not in zone 7 (and not in the Zijdeland): first to the Zijdeland (zone 6's own hop
     * takes it from there; Vadswatt lies north of it over the bridge). In the Zijdeland the target itself is shown (walk north).
     */
    static QuestStap route(ServerPlayer p, QuestStap s) {
        BlockPos d = s.doel();
        if (d == null || !QuestStap.inRijk(p) || !Z7VerhaalPlekken.zone7(d.getX(), d.getY(), d.getZ())
                || Z7VerhaalPlekken.zone7(p.getX(), p.getY(), p.getZ()) || nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8Haken.teVoet(p, d)) {   // z8-verhaal VERZOEK
            return s;
        }
        if (nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.zone6(p.getX(), p.getY(), p.getZ()) || p.getX() > 3200 && p.getZ() < -1000) {
            return s;   // (on the mainland: walk north over the bridge)
        }
        BlockPos rozenkloof = nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.AANKOMST;
        return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), Component.translatable(QuestStap.PLEK + "poi.z6_luchthaven"), rozenkloof, s.extra());
    }

    // ---- the ticker ----------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        if (t % 10 != 3) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator()) {
                continue;
            }
            if (t % 100 == 3) {
                langzaam(p);
            }
            if (!Z7VerhaalPlekken.zone7(p.getX(), p.getY(), p.getZ())) {
                continue;   // (everyone outside zone 7 skips the rest)
            }
            if (RijkScenes.bezig(p) || Z7Verhaal.bezig(p)) {
                continue;
            }
            stap(p, sl);
        }
    }

    /** Every 5 s: the loud flag, the epilogue after the raid. */
    static void langzaam(ServerPlayer p) {
        // the lead-in: zone 6's story done and zone 7 open for this player -> one hint north (the tracker shows Klinkhamer's offer)
        if (Questlog.vlag(p, "zone6_klaar") && Questlog.status(p, EERSTE) == 0 && !nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.dicht(p, 7)
                && !RijkScenes.bezig(p) && !Praat.bezig(p) && eenmalig(p, "teaser")) {
            Z7Verhaal.zeg(p, "aankomst.zijdeland", ChatFormatting.LIGHT_PURPLE);
        }
        if (Z7Verhaal.luid(p) && !Questlog.vlag(p, Z7Verhaal.VLAG_LUID)) {
            Questlog.zetVlag(p, Z7Verhaal.VLAG_LUID, true);
        }
        if (Questlog.vlag(p, Z7Verhaal.VLAG_ZONE7) && !Questlog.vlag(p, Z7Verhaal.VLAG_WIJSNEUS) && raidGeklaard(p)
                && !RijkScenes.bezig(p) && !Z7Verhaal.bezig(p) && !Praat.bezig(p) && Vadsrijk.in(p)) {
            Z7Verhaal.wijsneus(p);
        }
    }

    /** The raid slice's clear (its own data, read by string: extra("z7raid").clear). */
    static boolean raidGeklaard(ServerPlayer p) {
        return Spelers.data(p).extra("z7raid").getBooleanOr("clear", false);
    }

    /** One check of everything zone 7 does for this player (also called by the gametest). */
    static void stap(ServerPlayer p, ServerLevel sl) {
        plekken(p, sl);
        verhaal(p, sl);
        geheimen(p, sl);
    }

    /** Zone-7 poi objectives (GEBIED "poi:z7_*"), in story order, with their own radius and height, plus what happens there. */
    static void plekken(ServerPlayer p, ServerLevel sl) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:z7_")) {
                    String poi = d.doel().substring(4);
                    BlockPos b = Z7VerhaalPlekken.poi(poi);
                    if (b != null && NpcHaken.bij(p, b, Z7VerhaalPlekken.POI_STRAAL, Z7VerhaalPlekken.POI_HOOGTE)) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                        bijPlek(p, sl, q, poi, b);
                    }
                }
                break;   // (only the first open objective of each quest: story order)
            }
        }
    }

    /** A poi objective was just reached. */
    static void bijPlek(ServerPlayer p, ServerLevel sl, Quest q, String poi, BlockPos b) {
        Vec3 c = Vec3.atCenterOf(b);
        switch (poi) {
            case "z7_bevelposter" -> Z7Verhaal.speel(p, "bevel", null);
            case "z7_centrale_plein" -> {
                if (q.id().equals(HQ04)) {
                    Z7Verhaal.speel(p, "leiding", null);
                }
            }
            case "z7_wijstoren" -> Z7Verhaal.speel(p, "verzegeld", null);
            case "z7_oven" -> Z7Verhaal.zeg(p, "oven", ChatFormatting.GRAY);
            case "z7_gietersplein" -> {
                Z7Verhaal.zeg(p, "mengketel", ChatFormatting.GOLD);
                sl.sendParticles(p, ParticleTypes.LAVA, true, true, c.x, c.y + 1, c.z, 12, 0.6, 0.3, 0.6, 0.05);
            }
            case "z7_sluis" -> Z7Verhaal.zeg(p, "sluis", ChatFormatting.AQUA);
            case "z7_kraan_1", "z7_kraan_2", "z7_kraan_3" -> {
                Z7Verhaal.zeg(p, "kraan", ChatFormatting.AQUA);
                p.level().playSound(null, b, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.6f, 0.6f);
            }
            case "z7_proeftuin" -> {
                Z7Verhaal.zeg(p, "proeftuin", ChatFormatting.YELLOW);
                sl.sendParticles(p, ParticleTypes.ELECTRIC_SPARK, true, true, c.x, c.y + 1, c.z, 30, 2, 1, 2, 0.1);
            }
            case "z7_zeppelinwrak" -> Z7Verhaal.zeg(p, "zeppelinwrak", ChatFormatting.GRAY);
            case "z7_wrak_brief" -> Z7Verhaal.brief(p, "piepklep");
            case "z7_dak_1" -> {
                Z7Verhaal.zeg(p, "dak", ChatFormatting.LIGHT_PURPLE);
                if (q.id().equals("z7_sta2_grauwe_brief")) {
                    Z7Verhaal.brief(p, "buispost");
                }
            }
            case "z7_dak_2", "z7_dak_3" -> Z7Verhaal.zeg(p, "dak", ChatFormatting.LIGHT_PURPLE);
            case "z7_prototype" -> Z7Verhaal.zeg(p, "prototype", ChatFormatting.AQUA);
            case "z7_molen_1", "z7_molen_2", "z7_molen_3" -> {
                Z7Verhaal.zeg(p, "windvlieger", ChatFormatting.GREEN);
                sl.sendParticles(p, ParticleTypes.CLOUD, true, true, c.x, c.y + 4, c.z, 20, 2, 2, 2, 0.02);
            }
            case "z7_schuur" -> Z7Verhaal.zeg(p, "schuur", ChatFormatting.YELLOW);
            case "z7_koek_1", "z7_koek_2", "z7_koek_3" -> {
                Z7Verhaal.zeg(p, "koekjes", ChatFormatting.LIGHT_PURPLE);
                sl.sendParticles(p, ParticleTypes.HEART, true, true, c.x, c.y + 1.5, c.z, 6, 1, 0.5, 1, 0.02);
            }
            case "z7_noordhaven" -> Z7Verhaal.zeg(p, "noordhaven", ChatFormatting.AQUA);
            case "z7_vadsschip" -> {
                Z7Verhaal.zeg(p, "vadsschip", ChatFormatting.AQUA);
                p.level().playSound(null, b, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.5f, 0.5f);
            }
            case "z7_kopermijn" -> Z7Verhaal.zeg(p, "mijn", ChatFormatting.GOLD);
            case "z7_uitkijk_centrale" -> {
                if (Spelers.data(p).gezien.add("vr_w_uitkijk_" + poi)) {
                    Uitkijken.panorama(p, new WereldPlekken.Uitkijk(poi, b));
                }
            }
            default -> {
            }
        }
    }

    /** Story moments that are not a plain GEBIED objective: melds at spots, the fallbacks for absent slices, the lookouts. */
    static void verhaal(ServerPlayer p, ServerLevel sl) {
        long nu = sl.getGameTime();
        // hq01: the drawbridge (stad's scene; ours when that slice is absent; asked again after 30 s when it was cut short)
        if (wachtOp(p, "z7:brug_omlaag") && NpcHaken.bij(p, Z7VerhaalPlekken.BRUGHOOFD, 12, 10)
                && (!Z7Verhaal.heeft("z7_stad") ? probeer(p, nu, 600) : later(p, nu, 600))) {
            Z7Verhaal.doe(p, "z7_stad:brug");   // (stad's scene was started by accepting the quest: ask again only when its meld never came)
            return;
        }
        // hq03: the first tram ride (stad: z7_stad:tram + meld z7:tramrit); without it our ride scene at the Raderstation
        if (wachtOp(p, "z7:tramrit") && !Z7Verhaal.heeft("z7_stad") && NpcHaken.bij(p, Z7VerhaalPlekken.RADERSTATION, 8, 50)) {
            Z7Verhaal.speel(p, "tram", null);
            return;
        }
        // hq04: the dungeon (kerker: z7_kerker:open + meld z7:kerker_klaar); without it our scene at the entrance
        if (wachtOp(p, "z7:kerker_klaar") && !Z7Verhaal.heeft("z7_kerker") && NpcHaken.bij(p, Z7VerhaalPlekken.KERKER, 6, 8)) {
            Z7Verhaal.speel(p, "kerker", null);
            return;
        }
        // a cut-short scene again at its spot
        if (wachtOp(p, "z7:bevel") && NpcHaken.bij(p, Z7VerhaalPlekken.poi("z7_bevelposter"), 6, 6)) {
            Z7Verhaal.speel(p, "bevel", null);
            return;
        }
        if (wachtOp(p, "z7:leiding") && NpcHaken.bij(p, Z7VerhaalPlekken.CENTRALE_PLEIN, 10, 8)) {
            Z7Verhaal.speel(p, "leiding", null);
            return;
        }
        if (wachtOp(p, "z7:verzegeld") && NpcHaken.bij(p, Z7VerhaalPlekken.WIJSTOREN, 10, 10)) {
            Z7Verhaal.speel(p, "verzegeld", null);
            return;
        }
        if (wachtOp(p, "z7:omroep") && NpcHaken.bij(p, Z7VerhaalPlekken.WIJSTOREN, 14, 12)) {
            Z7Verhaal.speel(p, "omroep", null);
            return;
        }
        // the ward puzzles (stad's); without the stad slice our stand-in counts the puzzle at its spot
        boolean bijPuzzel = false;
        for (Map.Entry<String, String> e : Z7VerhaalPlekken.PUZZEL_POI.entrySet()) {
            String meld = "z7:puzzel_" + e.getKey();
            if (wachtOp(p, meld) && !Z7Verhaal.heeft("z7_licht") && NpcHaken.bij(p, Z7VerhaalPlekken.poi(e.getValue()), 6, 8)) {
                bijPuzzel = true;
                if (BIJ_PUZZEL.add(p.getUUID())) {
                    Z7Verhaal.zeg(p, "puzzel.fallback", ChatFormatting.GRAY);
                    NpcApi.meld(p, "z7", "puzzel_" + e.getKey());
                }
            }
        }
        if (!bijPuzzel) {
            BIJ_PUZZEL.remove(p.getUUID());
        }
        // the cave run and the secret shaft (kerker's); field bosses (wezens'): stand-ins when the slice is absent
        if (wachtOp(p, "z7:grot_klaar") && !Z7Verhaal.heeft("z7_grot") && NpcHaken.bij(p, Z7VerhaalPlekken.KOPERMIJN, 6, 8)) {
            Z7Verhaal.zeg(p, "mijn", ChatFormatting.GOLD);
            NpcApi.meld(p, "z7", "grot_klaar");
        }
        if (wachtOp(p, "z7:eerste_guhrad") && !Z7Verhaal.heeft("z7_grot") && NpcHaken.bij(p, Z7VerhaalPlekken.KOPERMIJN, 6, 8)) {
            NpcApi.meld(p, "z7", "eerste_guhrad");
        }
        // 1.12.1: the secret room was found before the quest was taken (kerker's once-only seen key): the quest melds right away
        if (wachtOp(p, "z7:eerste_guhrad") && Spelers.data(p).gezien.contains("z7grot:eerste_guhrad")) {
            NpcApi.meld(p, "z7", "eerste_guhrad");
        }
        for (Map.Entry<String, String> e : BAAS_MELD.entrySet()) {
            if (wachtOp(p, e.getKey()) && !BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(e.getValue()))) {
                String poi = e.getKey().endsWith("stoomwals") ? "z7_stoomwals" : "z7_teslatoren";
                if (NpcHaken.bij(p, Z7VerhaalPlekken.poi(poi), 12, 12)) {
                    NpcApi.meld(p, "z7", e.getKey().substring(3));
                }
            }
        }
        // the lookouts (kern panorama + the book)
        for (String id : Z7VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z7VerhaalPlekken.poi(id);
            if (b != null && NpcHaken.bij(p, b, 4, 4) && Spelers.data(p).gezien.add("vr_w_uitkijk_" + id)) {
                Uitkijken.panorama(p, new WereldPlekken.Uitkijk(id, b));
                if (Z7VerhaalPlekken.UITKIJK_IDS.stream().allMatch(u -> Spelers.data(p).gezien.contains("vr_w_uitkijk_" + u))) {
                    GuhAdvancements.grant(p, "vr_z7_uitkijken_alle");
                }
                return;
            }
        }
    }

    /** Like {@link #probeer}, but the first call only starts the clock (true only after {@code ticks} of waiting). */
    static boolean later(ServerPlayer p, long nu, int ticks) {
        if (!GEPROBEERD.containsKey(p.getUUID())) {
            GEPROBEERD.put(p.getUUID(), nu);
            return false;
        }
        return probeer(p, nu, ticks);
    }

    /** True at most once per {@code ticks} for this player (retries, no spam). */
    static boolean probeer(ServerPlayer p, long nu, int ticks) {
        Long was = GEPROBEERD.get(p.getUUID());
        if (was != null && nu - was < ticks && nu >= was) {
            return false;
        }
        GEPROBEERD.put(p.getUUID(), nu);
        return true;
    }

    // ---- secrets + finds ------------------------------------------------------------------------------------------------------------

    static void geheimen(ServerPlayer p, ServerLevel sl) {
        zoek(p, sl, Z7VerhaalPlekken.KNUFFEL, KNUFFELS, ParticleTypes.HEART);
        zoek(p, sl, Z7VerhaalPlekken.SCHAT, SCHATTEN, ParticleTypes.WAX_ON);
        for (Map.Entry<String, Map<String, BlockPos>> e : Z7VerhaalPlekken.VONDST.entrySet()) {
            String quest = Z7VerhaalPlekken.VONDST_QUEST.get(e.getKey());
            if (quest != null && actief(p, quest) && !Vondsten.neemtOver(e.getKey())) {   // 1.11.6: objects you click (Z7Vondsten)
                zoek(p, sl, e.getValue(), e.getKey(), glinster(e.getKey()));
            }
        }
    }

    static ParticleOptions glinster(String soort) {
        return switch (soort) {
            case "z7_schroot" -> new DustParticleOptions(0xFF8A3A, 1.2f);
            case "z7_brieven" -> new DustParticleOptions(0xFFFFFF, 1.2f);
            case "z7_wrakdelen" -> ParticleTypes.ELECTRIC_SPARK;
            case "z7_hoeden" -> new DustParticleOptions(0x8A8A9A, 1.2f);
            case "z7_posters" -> new DustParticleOptions(0x6A6A7A, 1.2f);
            case "z7_noten" -> ParticleTypes.NOTE;
            default -> ParticleTypes.END_ROD;
        };
    }

    private static void zoek(ServerPlayer p, ServerLevel sl, Map<String, BlockPos> plekken, String soort, ParticleOptions glinster) {
        CompoundTag gevonden = Questlog.map(p, soort);
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            if (gevonden.getBooleanOr(e.getKey(), false)) {
                continue;
            }
            BlockPos b = e.getValue();
            double dx = p.getX() - (b.getX() + 0.5), dz = p.getZ() - (b.getZ() + 0.5);
            if (dx * dx + dz * dz < 14 * 14 && Math.abs(p.getY() - b.getY()) < 12) {
                sl.sendParticles(p, glinster, false, false, b.getX() + 0.5, b.getY() + 0.8, b.getZ() + 0.5, 2, 0.25, 0.3, 0.25, 0.01);
            }
            if (NpcHaken.bij(p, b, Z7VerhaalPlekken.VIND_STRAAL, Z7VerhaalPlekken.VIND_HOOGTE)) {
                vind(p, sl, soort, e.getKey(), b);
            }
        }
    }

    public static void vind(ServerPlayer p, ServerLevel sl, String soort, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, soort);
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        int n = gevonden.size();
        Vec3 c = Vec3.atCenterOf(b);
        String Z = Z7Verhaal.Z;
        switch (soort) {
            case KNUFFELS -> {
                sl.sendParticles(p, ParticleTypes.HEART, false, false, c.x, c.y + 0.8, c.z, 8, 0.4, 0.4, 0.4, 0.05);
                p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
                p.sendSystemMessage(Component.translatable(Z + "knuffel.gevonden", Component.translatable(Z + "knuffel." + id), n,
                        Z7VerhaalPlekken.KNUFFEL.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
                if (n >= Z7VerhaalPlekken.KNUFFEL.size()) {
                    GuhAdvancements.grant(p, "vr_z7_knuffels_alle");
                }
            }
            case SCHATTEN -> {
                p.level().playSound(null, b, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.3f);
                RijkScenes.titel(p, Component.translatable(Z + "schat.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z + "schat." + id), 60,
                        0xFFD24A);
                nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType bt = stukVoor(p);
                List<ItemStack> buit = bt == null ? List.of()
                        : List.of(nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen.stack(nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen.rol(bt,
                                Math.max(1, Spelers.level(p)), id.equals("vuurtoren") ? nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid.EPISCH
                                        : nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid.ZELDZAAM, p.getRandom())));
                nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel.laatVallen(p, c.add(0, 0.8, 0),
                        new nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel.Resultaat(buit, 22000), 2);
                GuhAdvancements.grant(p, "vr_z7_schat_" + id);
            }
            default -> {   // a side-quest find
                sl.sendParticles(p, glinster(soort), false, false, c.x, c.y + 0.8, c.z, 14, 0.4, 0.4, 0.4, 0.05);
                p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
                String item = switch (soort) {
                    case "z7_schroot" -> "schroot";
                    case "z7_brieven" -> "brief";
                    case "z7_wrakdelen" -> "wrakdeel";
                    case "z7_hoeden" -> "hoed";
                    case "z7_posters" -> "poster";
                    case "z7_noten" -> "noot";
                    default -> null;
                };
                if (item != null) {
                    Questlog.geef(p, new ItemStack(Z7VerhaalRegistry.item(item)));
                }
                Map<String, BlockPos> soortPlekken = Z7VerhaalPlekken.VONDST.get(soort);
                p.sendSystemMessage(Component.translatable(Z + "vondst." + soort, n, soortPlekken == null ? n : soortPlekken.size())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                if (soort.equals("z7_wrakdelen")) {
                    p.sendSystemMessage(Component.translatable(Z + "wrak.gevonden", Component.translatable(Z + "wrak." + id)).withStyle(ChatFormatting.GRAY));
                } else if (soort.equals("z7_noten")) {
                    Praat.scene(p, Z7Verhaal.SLEUTEL, List.of(new Praat.Regel(null, Z + "noot.naam", Z + "noot." + id)));
                }
            }
        }
        Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:" + soort), 1);
        Questlog.kijkLive(p);
    }

    /** A random piece the player can use: zone 7's pool (wezens' ZonePools), as the other zones' treasures. */
    @Nullable
    static nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType stukVoor(ServerPlayer p) {
        nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType bt = nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools.stuk(7, Spelers.data(p).klasse, p.getRandom());
        return bt != null ? bt : nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools.stuk(6, Spelers.data(p).klasse, p.getRandom());
    }

    /** (dev/tests) */
    static void vergeet(ServerPlayer p) {
        for (String m : new String[] {KNUFFELS, SCHATTEN, GEGEVEN, BRIEVEN}) {
            Questlog.data(p).remove(m);
        }
        for (String m : Z7VerhaalPlekken.VONDST.keySet()) {
            Questlog.data(p).remove(m);
        }
        for (String id : Z7VerhaalPlekken.UITKIJK_IDS) {
            Spelers.data(p).gezien.remove("vr_w_uitkijk_" + id);
        }
        vergeetBij(p);
    }

    /** (tests) Forget the retry timer and the puzzle spot. */
    static void vergeetBij(ServerPlayer p) {
        GEPROBEERD.remove(p.getUUID());
        BIJ_PUZZEL.remove(p.getUUID());
    }
}
