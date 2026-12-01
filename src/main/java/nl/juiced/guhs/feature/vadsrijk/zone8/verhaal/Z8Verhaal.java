package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * The story moments of zone 8: the calls into the other zone-8 slices (by string through {@link QuestMotor#ACTIES}, null-safe), the
 * knightings, the reveal, the end of the story, the letters, and a text fallback for every scene of VERHAAL (the beweging slice's
 * {@code z8_scene:<id>} plays the real one, with its own texts; ours: {@code vadsrijk.z8verhaal.na.scene.<id>.*}). When a slice is not in the
 * tree the quest meld still comes, so no quest ever soft-locks.
 */
public final class Z8Verhaal {
    public static final String SLEUTEL = "vr_z8_verhaal";
    public static final String Z = "vadsrijk.z8verhaal.";
    private static final int REGEL_TICKS = 60;

    /** Scene id -> its number of text lines, the poi it looks at, the meld at its end ("" = none), the scene that follows ("" = none). */
    record Def(int regels, String poi, String meld, String daarna) {
    }

    static final Map<String, Def> SCENES = new HashMap<>();

    static {
        SCENES.put("poort", new Def(4, "z8_poortboog", "", ""));
        SCENES.put("vier_tenten", new Def(6, "z8_taart_midden", "vier_tenten", ""));
        SCENES.put("burcht_schuift", new Def(4, "z8_das_poort", "burcht_schuift", ""));
        SCENES.put("finale", new Def(6, "z8_lijst", "", "onthulling"));
        SCENES.put("onthulling", new Def(5, "z8_scorebord", "", "wielen"));
        SCENES.put("wielen", new Def(4, "z8_das_poort", "finale", ""));
        SCENES.put("tafel", new Def(6, "z8_ronde_tafel", "tafel", ""));
        SCENES.put("broodmes", new Def(3, "z8_zwaard", "", ""));
        SCENES.put("mol_boven", new Def(4, "z8_mol_boven", "mol_boven", ""));
        SCENES.put("medaille", new Def(7, "z8_veld", "", ""));
        SCENES.put("brief", new Def(5, "z8_scorebord", "", ""));
        SCENES.put("knabbel", new Def(5, "z8_ronde_tafel", "", ""));
        SCENES.put("troonzaal8", new Def(6, "z8_grensheuvel", "", ""));
    }

    private record Loopt(String soort, long begin) {
    }

    private static final Map<UUID, Loopt> LOOPT = new HashMap<>();

    private Z8Verhaal() {
    }

    // ---- the calls into the other zone-8 slices -------------------------------------------------------------------------------------

    /** Does another zone-8 slice's action exist ("z8_scene", "z8_baan", "z8_kerker", ...)? */
    public static boolean heeft(String actie) {
        return QuestMotor.ACTIES.containsKey(actie);
    }

    /** Runs "name:arg" through the quest actions (nothing when that slice is absent: the stand-ins in Z8Haken carry on). */
    public static void doe(ServerPlayer p, String actie) {
        String naam = actie.contains(":") ? actie.substring(0, actie.indexOf(':')) : actie;
        if (heeft(naam)) {
            QuestMotor.doeActie(p, actie, null);
        }
    }

    /** "z8_doe:a:x+b:y": several actions in a row. */
    static void doeAlle(ServerPlayer p, String lijst) {
        for (String a : lijst.split("\\+")) {
            if (!a.isBlank()) {
                doe(p, a.trim());
            }
        }
    }

    static void registreerActies() {
        QuestMotor.ACTIES.put("z8_doe", Z8Verhaal::doeAlle);
        QuestMotor.ACTIES.put("z8_slag", Z8Verhaal::slag);
        QuestMotor.ACTIES.put("z8_onthuld", (p, a) -> onthuld(p));
        QuestMotor.ACTIES.put("z8_klaar", (p, a) -> zone8Klaar(p));
        QuestMotor.ACTIES.put("z8_titel", (p, a) -> {
            if (Z8VerhaalRegistry.TITELS.contains(a)) {
                Cosmetica.geefTitel(p, a);
            }
        });
        QuestMotor.ACTIES.put("z8_vlag", (p, a) -> {
            if (a.equals(Z8Ids.VLAG_ELF)) {   // (only what a quest reward may set)
                Questlog.zetVlag(p, a, true);
            }
        });
        QuestMotor.ACTIES.put("z8_mol", (p, a) -> molGevonden(p));
        QuestMotor.ACTIES.put("z8_molboven", (p, a) -> Questlog.zetVlag(p, Z8Ids.VLAG_MOL_BOVEN, true));
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_REIS, Z8Reizen::reis);
    }

    // ---- the main moments -----------------------------------------------------------------------------------------------------------

    /** hq02a/b/c handed in: knighted by that orde. */
    static void slag(ServerPlayer p, String orde) {
        String vlag = switch (orde) {
            case "hert" -> Z8Ids.VLAG_HERT;
            case "zwaan" -> Z8Ids.VLAG_ZWAAN;
            case "beer" -> Z8Ids.VLAG_BEER;
            default -> null;
        };
        if (vlag == null || Questlog.vlag(p, vlag)) {
            return;
        }
        Questlog.zetVlag(p, vlag, true);
        RijkScenes.titel(p, Component.translatable(Z + "slag." + orde + ".titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z + "slag." + orde + ".onder"), 70,
                0xFFD24A);
        nl.juiced.guhs.feature.vadsrijk.geluid.GeluidRegistry.stinger(p, "ridderslag");   // z8-leven (was the toast sound)
    }

    /** The helmet is off (the finale was seen; hq04's hand-in is the safety net). */
    static void onthuld(ServerPlayer p) {
        if (Questlog.vlag(p, Z8Ids.VLAG_ONTHULD)) {
            return;
        }
        Questlog.zetVlag(p, Z8Ids.VLAG_ONTHULD, true);
        GuhAdvancements.grant(p, "vr_z8_onthuld");
    }

    /** z8_hq05 handed in: the flag (once), the title card, the title; the raid is open from now on. */
    static void zone8Klaar(ServerPlayer p) {
        if (Questlog.vlag(p, Z8Ids.VLAG_KLAAR)) {
            return;
        }
        Questlog.zetVlag(p, Z8Ids.VLAG_KLAAR, true);
        onthuld(p);
        zeg(p, Questlog.vlag(p, Z8Ids.VLAG_MOL_BOVEN) ? "tafel.mol" : "tafel.klop", ChatFormatting.GRAY);
        RijkScenes.titel(p, Component.translatable(Z + "zone8.klaar.titel").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.translatable(Z + "zone8.klaar.onder"), 80, 0xFFD24A);
        zeg(p, "zone8.klaar", ChatFormatting.GOLD);
        Cosmetica.geefTitel(p, "vr_ridder_van_drie_ordes");
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1.2f);
        if (heeft(Z8Ids.ACTIE_RAID)) {
            doe(p, Z8Ids.ACTIE_RAID + ":open");
        }
    }

    /** You found the Vergeten Vijfde Burcht (been inside). */
    static void molGevonden(ServerPlayer p) {
        if (!Questlog.vlag(p, Z8Ids.VLAG_MOL)) {
            Questlog.zetVlag(p, Z8Ids.VLAG_MOL, true);
            GuhAdvancements.grant(p, "vr_z8_mol");
        }
    }

    // ---- the Grauwe brieven ---------------------------------------------------------------------------------------------------------

    /** The letters and whether this player can find them now (no name before the reveal). */
    static boolean briefOpen(ServerPlayer p, String id) {
        return switch (id) {
            case "duim" -> Questlog.vlag(p, Z8Ids.VLAG_ONTHULD);
            case "bluf", "goed" -> Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM);
            default -> true;
        };
    }

    static void brief(ServerPlayer p, String id) {
        if (!briefOpen(p, id) || Questlog.map(p, Z8Haken.BRIEVEN).getBooleanOr(id, false)) {
            return;
        }
        Questlog.map(p, Z8Haken.BRIEVEN).putBoolean(id, true);
        GuhAdvancements.grant(p, "vr_z8_brief_" + id);
        Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("grauwe_brief")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
        List<Praat.Regel> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            l.add(new Praat.Regel(null, i == 0 ? "vadsrijk.npc.verteller" : Z + "brief.naam", briefKey(p, id, i)));
        }
        Praat.scene(p, SLEUTEL, l);
    }

    /** The page's key: the full one after the reveal, else the one with the name scratched out. */
    static String briefKey(ServerPlayer p, String id, int i) {
        String na = Z + "na.brief." + id + "." + i, voor = Z + "brief." + id + "." + i;
        return Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) && net.minecraft.locale.Language.getInstance().has(na) || !net.minecraft.locale.Language.getInstance().has(voor) ? na
                : voor;
    }

    // ---- scenes: the beweging slice's, else our text ----------------------------------------------------------------------------------

    static void speel(ServerPlayer p, String id) {
        if (heeft(Z8Ids.ACTIE_SCENE) && Z8Ids.SCENES.contains(id)) {
            QuestMotor.doeActie(p, Z8Ids.ACTIE_SCENE + ":" + id, null);
            return;
        }
        speelTekst(p, id);
    }

    /** The text version: a title card, a slow camera at the spot, the lines in chat. */
    static void speelTekst(ServerPlayer p, String id) {
        Def d = SCENES.get(id);
        if (d == null || bezig(p)) {
            return;
        }
        BlockPos b = Z8VerhaalPlekken.poiOf(d.poi(), p.blockPosition());
        Vec3[] k = Z8VerhaalPlekken.camera(b.distSqr(p.blockPosition()) < 200 * 200 ? b : p.blockPosition());
        int duur = d.regels() * REGEL_TICKS + 40;
        RijkScenes.speel(p, RijkScene.maak("npc:z8_" + id, duur).camera(0, k[0], k[1]).camera(duur, k[2], k[3])
                .titel(Z + "na.scene." + id + ".titel", Z + "na.scene." + id + ".onder", 15, 70, 0xFFD24A).bouw());
        LOOPT.put(p.getUUID(), new Loopt(id, p.level().getGameTime()));
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || LOOPT.isEmpty()) {
            return;
        }
        long nu = sl.getGameTime();
        List<Runnable> daarna = new ArrayList<>();
        Iterator<Map.Entry<UUID, Loopt>> it = LOOPT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Loopt> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Loopt l = e.getValue();
            if (p == null || p.level() != sl) {
                it.remove();   // (logged out or left: the spot asks again)
                continue;
            }
            Def d = SCENES.get(l.soort());
            int t = (int) (nu - l.begin());
            if (t >= 20 && (t - 20) % REGEL_TICKS == 0 && (t - 20) / REGEL_TICKS < d.regels()) {
                regel(p, l.soort(), (t - 20) / REGEL_TICKS);
            }
            if (t >= d.regels() * REGEL_TICKS + 40) {
                it.remove();
                daarna.add(() -> einde(p, l.soort()));
            }
        }
        daarna.forEach(Runnable::run);
    }

    private static void regel(ServerPlayer p, String id, int i) {
        if (id.equals("knabbel") && i == 4) {   // (the moles' stool, or only their knocking)
            zeg(p, "na.scene.knabbel." + (Questlog.vlag(p, Z8Ids.VLAG_MOL_BOVEN) ? "mol" : "klop"), ChatFormatting.GRAY);
        }
        zeg(p, "na.scene." + id + "." + i, ChatFormatting.GOLD);
    }

    /** What happens when a text scene ends (also called at once by {@link #spoel} in tests). */
    static void einde(ServerPlayer p, String id) {
        Def d = SCENES.get(id);
        if (!d.daarna().isEmpty()) {
            speelTekst(p, d.daarna());
        } else if (!d.meld().isEmpty()) {
            NpcApi.meld(p, Z8Ids.MELD, d.meld());
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    static void zeg(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendSystemMessage(Component.translatable(Z + key, args).withStyle(kleur, ChatFormatting.ITALIC));
    }

    /** One line of an NPC in chat ("Name: ..."). */
    static void zegt(ServerPlayer p, String npc, String key) {
        NpcDef d = Npcs.van(npc);
        p.sendSystemMessage(Component.translatable(Z + "zegt", Component.translatable(d == null ? "vadsrijk.npc.verteller" : d.naamKey()).withStyle(ChatFormatting.GOLD),
                Component.translatable(Z + key)));
    }

    static void zet(ServerPlayer p, BlockPos b, float yaw) {
        if (b == null || !(p.level() instanceof ServerLevel sl && Vadsrijk.in(sl))) {
            return;   // (only inside the Vadsrijk; tests stay put)
        }
        double y = Npcs.vloer(sl, b);
        p.teleport(new TeleportTransition(sl, new Vec3(b.getX() + 0.5, y, b.getZ() + 0.5), Vec3.ZERO, yaw, 0f, TeleportTransition.DO_NOTHING));
        p.resetFallDistance();
    }

    static void deeltjes(ServerPlayer p, ServerLevel sl, ParticleOptions soort, Vec3 v, int n, double spreid, double snel) {
        sl.sendParticles(p, soort, true, true, v.x, v.y, v.z, n, spreid, spreid, spreid, snel);
    }

    static void geluid(ServerPlayer p, SoundEvent s, float volume, float toon) {
        Holder<SoundEvent> h = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s);
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.AMBIENT, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }

    static boolean bezig(ServerPlayer p) {
        return LOOPT.containsKey(p.getUUID());
    }

    /** (tests/dev) */
    static void vergeet(ServerPlayer p) {
        LOOPT.remove(p.getUUID());
    }

    /** (tests, the quest robot) Run a running text scene to its end at once (the end may start the next one: that one too). */
    static void spoel(ServerPlayer p) {
        for (int i = 0; i < 4; i++) {
            Loopt l = LOOPT.remove(p.getUUID());
            if (l == null) {
                return;
            }
            einde(p, l.soort());
        }
    }
}
