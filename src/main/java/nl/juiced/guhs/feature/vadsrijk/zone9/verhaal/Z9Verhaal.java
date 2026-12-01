package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * The story moments of zone 9: the calls into the other zone-9 slices (by string through {@link QuestMotor#ACTIES}, null-safe), the
 * scenes ({@code z9_scene:<id>}: a text panel, a camera only for ezelsoor and optocht; the slice decor hangs its picture on
 * {@link Z9Stand#BIJ_SLOT}), the closing lines, the rewards, the three letters. Scenes wait for each other and for an open
 * conversation, one after the other, per player.
 */
public final class Z9Verhaal {
    public static final String SLEUTEL = "vr_z9_verhaal", SCENE = "vr_z9_scene";
    public static final String Z = "vadsrijk.z9verhaal.";
    private static final int REGEL_TICKS = 70;

    /** Number of text lines, the meld at the end ("" = none), the poi a camera looks at ("" = only the text panel). */
    record Def(int regels, String meld, String camera) {
    }

    static final Map<String, Def> SCENES = new HashMap<>();

    static {
        SCENES.put("doornguhsje", new Def(4, "pannenkoek", ""));
        SCENES.put("spiegel", new Def(3, "", ""));
        SCENES.put("kikkerblub", new Def(4, "", ""));
        SCENES.put("lelijk", new Def(4, "", ""));
        SCENES.put("optocht", new Def(5, "sleep", "z9_sleep_eind"));
        SCENES.put("ezelsoor", new Def(4, "", "z9_ezelsoor"));
        for (String s : Z9Ids.SPROOKJES) {
            SCENES.put("slot_" + s, new Def(2, "", ""));
        }
    }

    /** Rewards whose id in the slice spullen is another one than ours: our id -> clothing name or item id. */
    static final Map<String, String> BELONING = new HashMap<>();

    private record Loopt(String soort, long begin) {
    }

    private static final Map<UUID, Loopt> LOOPT = new HashMap<>();
    private static final Map<UUID, Deque<String>> RIJ = new HashMap<>();

    private Z9Verhaal() {
    }

    // ---- the calls into the other zone-9 slices -------------------------------------------------------------------------------------

    /** Does another zone-9 slice's action exist ("z9_spel", "z9_rijdier", "z9_huisdier")? */
    public static boolean heeft(String actie) {
        return QuestMotor.ACTIES.containsKey(actie);
    }

    /** Runs "name:arg" through the quest actions (nothing when that slice is absent). */
    public static void doe(ServerPlayer p, String actie) {
        String naam = actie.contains(":") ? actie.substring(0, actie.indexOf(':')) : actie;
        if (heeft(naam)) {
            QuestMotor.doeActie(p, actie, null);
        }
    }

    /** "z9_doe:a:x+b:y": several actions in a row. */
    static void doeAlle(ServerPlayer p, String lijst) {
        for (String a : lijst.split("\\+")) {
            if (!a.isBlank()) {
                doe(p, a.trim());
            }
        }
    }

    static void registreerActies() {
        QuestMotor.ACTIES.put("z9_doe", Z9Verhaal::doeAlle);
        QuestMotor.ACTIES.put(Z9Ids.ACTIE_SCENE, Z9Verhaal::speel);
        QuestMotor.ACTIES.put("z9_slot", (p, s) -> speel(p, "slot_" + s));
        QuestMotor.ACTIES.put("z9_beloon", Z9Verhaal::beloon);
        QuestMotor.ACTIES.put("z9_titel", (p, a) -> {
            if (Z9VerhaalRegistry.TITELS.contains(a)) {
                Cosmetica.geefTitel(p, a);
            }
        });
        QuestMotor.ACTIES.put(Z9Ids.ACTIE_REIS, Z9Reizen::reis);
        Praat.luister(SCENE, (p, spreker, optie) -> {
            if (optie < 0) {
                klaar(p);   // (read to the end, or closed)
            }
        });
    }

    /** A reward of the slice spullen by name: a piece of clothing, else an item; nothing when that slice is absent. */
    static void beloon(ServerPlayer p, String id) {
        ItemStack s = beloning(id);
        if (s != null && !s.isEmpty()) {
            Questlog.geef(p, s);
        }
    }

    @Nullable
    static ItemStack beloning(String id) {
        String naam = BELONING.getOrDefault(id, id);
        for (String k : List.of(naam, "z9_" + naam, "vr_z9_" + naam)) {
            for (GuhClothes c : GuhClothes.values()) {
                if (c.name().equals(k.toUpperCase(Locale.ROOT))) {
                    return Cosmetica.kledingItem(c);
                }
            }
        }
        for (String k : List.of("vr_z9_" + naam, "vr_z9_sier_" + naam, naam)) {
            Identifier i = Identifier.fromNamespaceAndPath("guhs", k);
            if (BuiltInRegistries.ITEM.containsKey(i)) {
                return new ItemStack(BuiltInRegistries.ITEM.getValue(i));
            }
        }
        return null;
    }

    // ---- the closing lines ------------------------------------------------------------------------------------------------------------

    /** The closing line of this tale is back: the flag (decor's picture hangs on it), the sound; once. */
    static void zetSlot(ServerPlayer p, String sleutel) {
        if (Z9Stand.slot(p, sleutel)) {
            return;
        }
        Z9Stand.zetSlot(p, sleutel, true);
        RijkScenes.titel(p, Component.translatable(Z + "slot.titel", Z9Stand.aantal(p), Z9Ids.AANTAL).withStyle(ChatFormatting.GOLD),
                Component.translatable(Z + "slotregel." + sleutel).withStyle(ChatFormatting.YELLOW), 90, 0xFFD24A);
        geluid(p, SoundEvents.BOOK_PAGE_TURN, 1f, 0.6f);
        geluid(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.3f);
        p.sendSystemMessage(Component.translatable(Z + "slot.chat", Component.translatable(Z + "sprookje." + sleutel), Component.translatable(Z + "slotregel." + sleutel))
                .withStyle(ChatFormatting.GOLD));
        GuhAdvancements.grant(p, "vr_z9_slot_" + sleutel);
    }

    /** All thirteen: the dog-ear opens (once; also the net for who logged out in between). */
    static void ezelsoorNet(ServerPlayer p) {
        if (Z9Stand.alle(p) && !Z9Stand.ezelsoor(p) && !staatInRij(p, "ezelsoor")) {
            speel(p, "ezelsoor");
        }
    }

    // ---- the letters "Uit Nooitgenoeg" ------------------------------------------------------------------------------------------------

    static boolean briefOpen(ServerPlayer p, String id) {
        return !id.equals("lezer") || Z9Stand.alle(p);
    }

    static boolean heeftBrief(ServerPlayer p, String id) {
        return Questlog.map(p, Z9Haken.BRIEVEN).getBooleanOr(id, false);
    }

    static void brief(ServerPlayer p, String id) {
        if (!briefOpen(p, id) || heeftBrief(p, id)) {
            return;
        }
        Questlog.map(p, Z9Haken.BRIEVEN).putBoolean(id, true);
        GuhAdvancements.grant(p, "vr_z9_brief_" + id);
        Questlog.geef(p, new ItemStack(Z9VerhaalRegistry.item("grauwe_brief")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.7f);
        List<Praat.Regel> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            boolean voetnoot = id.equals("lezer") && i == 2;
            l.add(new Praat.Regel(null, i == 0 ? "vadsrijk.npc.verteller" : voetnoot ? "vadsrijk.npc.naam.z9_voetnoot" : Z + "brief.naam", Z + "brief." + id + "." + i));
        }
        Praat.scene(p, SLEUTEL, l);
    }

    // ---- scenes -----------------------------------------------------------------------------------------------------------------------

    /** Plays this scene now, or after the one that runs (and after the conversation that is open). */
    static void speel(ServerPlayer p, String id) {
        if (!SCENES.containsKey(id)) {
            return;
        }
        if (bezig(p) || Praat.bezig(p)) {
            if (!staatInRij(p, id)) {
                RIJ.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()).add(id);
            }
            return;
        }
        begin(p, id);
    }

    static boolean staatInRij(ServerPlayer p, String id) {
        Loopt l = LOOPT.get(p.getUUID());
        Deque<String> r = RIJ.get(p.getUUID());
        return l != null && l.soort().equals(id) || r != null && r.contains(id);
    }

    private static void begin(ServerPlayer p, String id) {
        Def d = SCENES.get(id);
        LOOPT.put(p.getUUID(), new Loopt(id, p.level().getGameTime()));
        if (id.startsWith("slot_")) {
            zetSlot(p, id.substring(5));
        }
        if (d.camera().isEmpty()) {
            List<Praat.Regel> l = new ArrayList<>();
            for (int i = 0; i < d.regels(); i++) {
                l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", regelKey(id, i)));
            }
            Praat.scene(p, SCENE, l);
            return;
        }
        BlockPos b = Z9VerhaalPlekken.poiOf(d.camera(), p.blockPosition());
        boolean dichtbij = b.distSqr(p.blockPosition()) < 110 * 110;   // (else the picture would be unloaded land: look round here)
        Vec3[] k = Z9VerhaalPlekken.camera(dichtbij ? b : p.blockPosition());
        BlockPos c1 = Z9VerhaalPlekken.poi("z9_cam_1"), c2 = Z9VerhaalPlekken.poi("z9_cam_2"), kijk = Z9VerhaalPlekken.poi("z9_sleep_start");
        if (id.equals("optocht") && dichtbij && c1 != null && c2 != null && kijk != null) {
            k = new Vec3[] {Vec3.atCenterOf(c1), Vec3.atCenterOf(kijk), Vec3.atCenterOf(c2), Vec3.atCenterOf(Z9VerhaalPlekken.NPC.get("z9_zegthet")).add(0, 1, 0)};
        }
        if (id.equals("ezelsoor") && dichtbij) {
            Vec3 v = Vec3.atCenterOf(b);
            k = new Vec3[] {v.add(-30, 26, -34), v, v.add(-52, 60, -58), v};
        }
        int duur = d.regels() * REGEL_TICKS + 40;
        RijkScenes.speel(p, RijkScene.maak("npc:z9_" + id, duur).camera(0, k[0], k[1]).camera(duur, k[2], k[3])
                .titel(Z + "scene." + id + ".titel", Z + "scene." + id + ".onder", 15, 70, 0xFFD24A).bouw());
    }

    /** The key of line i: the closing scene shares one first line and ends with the tale's own closing line. */
    static String regelKey(String id, int i) {
        return !id.startsWith("slot_") ? Z + "scene." + id + "." + i : i == 0 ? Z + "scene.slot.0" : Z + "slotregel." + id.substring(5);
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || LOOPT.isEmpty() && RIJ.isEmpty()) {
            return;
        }
        long nu = sl.getGameTime();
        List<ServerPlayer> af = new ArrayList<>();
        Iterator<Map.Entry<UUID, Loopt>> it = LOOPT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Loopt> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Loopt l = e.getValue();
            if (p == null || p.level() != sl) {
                it.remove();   // (logged out or left: the spot asks again, the nets in Z9Haken.langzaam do the rest)
                continue;
            }
            Def d = SCENES.get(l.soort());
            int t = (int) (nu - l.begin());
            if (d.camera().isEmpty()) {
                if (t >= 20 && !SCENE.equals(Praat.lopend(p)) || t > 20 * 120) {
                    af.add(p);   // (another screen took its place, or it was never answered)
                }
                continue;
            }
            if (t >= 20 && (t - 20) % REGEL_TICKS == 0 && (t - 20) / REGEL_TICKS < d.regels()) {
                p.sendSystemMessage(Component.translatable(regelKey(l.soort(), (t - 20) / REGEL_TICKS)).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }
            if (t >= d.regels() * REGEL_TICKS + 40) {
                af.add(p);
            }
        }
        af.forEach(Z9Verhaal::klaar);
        for (UUID u : List.copyOf(RIJ.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null || p.level() != sl) {
                RIJ.remove(u);
            } else if (!bezig(p) && !Praat.bezig(p) && !RijkScenes.bezig(p)) {
                volgende(p);
            }
        }
    }

    private static boolean volgende(ServerPlayer p) {
        Deque<String> r = RIJ.get(p.getUUID());
        String id = r == null ? null : r.poll();
        if (r == null || r.isEmpty()) {
            RIJ.remove(p.getUUID());
        }
        if (id == null) {
            return false;
        }
        begin(p, id);
        return true;
    }

    /** The running scene of this player ends (read, or its camera is done). */
    static void klaar(ServerPlayer p) {
        Loopt l = LOOPT.remove(p.getUUID());
        if (l != null) {
            einde(p, l.soort());
        }
    }

    private static void einde(ServerPlayer p, String id) {
        Def d = SCENES.get(id);
        if (!d.meld().isEmpty()) {
            NpcApi.meld(p, Z9Ids.MELD, d.meld());
        }
        if (id.equals("ezelsoor") && !Z9Stand.ezelsoor(p)) {
            Z9Stand.zetEzelsoor(p, true);
            Cosmetica.geefTitel(p, "vr_verteller");
            GuhAdvancements.grant(p, "vr_z9_ezelsoor");
        }
        if (id.startsWith("slot_")) {
            ezelsoorNet(p);
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    static void zeg(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendSystemMessage(Component.translatable(Z + key, args).withStyle(kleur, ChatFormatting.ITALIC));
    }

    static void hint(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendOverlayMessage(Component.translatable(Z + key, args).withStyle(kleur));
    }

    /** One line of an NPC in chat ("Name: ..."). */
    static void zegt(ServerPlayer p, String npc, String key) {
        NpcDef d = Npcs.van(npc);
        p.sendSystemMessage(Component.translatable(Z + "zegt", Component.translatable(d == null ? "vadsrijk.npc.verteller" : d.naamKey()).withStyle(ChatFormatting.GOLD),
                Component.translatable(Z + key)));
    }

    static void zet(ServerPlayer p, @Nullable BlockPos b, float yaw) {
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

    /** Does a scene of ours run for this player? */
    static boolean bezig(ServerPlayer p) {
        return LOOPT.containsKey(p.getUUID());
    }

    /** (tests/dev/logging out) */
    static void vergeet(ServerPlayer p) {
        LOOPT.remove(p.getUUID());
        RIJ.remove(p.getUUID());
    }

    /** (tests, the quest robot) Run the running scene and everything that waits to their ends at once. */
    static void spoel(ServerPlayer p) {
        for (int i = 0; i < 24; i++) {
            if (bezig(p)) {
                if (SCENE.equals(Praat.lopend(p))) {
                    Praat.vergeet(p);
                }
                klaar(p);
            } else if (!volgende(p)) {
                return;
            }
        }
    }
}
