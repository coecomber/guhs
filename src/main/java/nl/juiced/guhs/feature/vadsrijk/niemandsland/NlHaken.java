package nl.juiced.guhs.feature.vadsrijk.niemandsland;

import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.wereld.Uitkijken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;

/**
 * The hooks of no-man's-land (round 3, slice leven): the bridge keeper's joke toll (meld {@code z7_nl:tol}), the spots of the
 * little quests (in story order, with their moment: the chest under the bridge, the lookout tower), the finds (the red float, the
 * picnic flowers), the knuffel at the overturned cart and the lookout. Memory in {@code extra("npc")}: nl_knuffels, the find kinds.
 */
public final class NlHaken {
    public static final String KNUFFELS = "nl_knuffels";
    static final String SLEUTEL = "vr_nl_leven", Z = "vadsrijk.nlleven.";

    private NlHaken() {
    }

    static void registreer() {
        QuestMotor.KLIK_VOOR.add(NlHaken::klikVoor);
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("z7_nl_"));
        nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot.PLEK_HAKEN.add((p, sl) -> {   // (the robots: the spots + a click on the chest)
            stap(p, sl);
            BlockPos b = NlPlekken.poi("z7_nl_kist");
            if (wachtOp(p, KIST) && NpcHaken.bij(p, b, NlPlekken.POI_STRAAL, NlPlekken.POI_HOOGTE)) {
                kist(p, sl, "kist", b);
            }
        });
        // 1.11.6 "Vindbaar": the finds and the chest are objects you click; the track's posts in order
        NlPlekken.VONDST.forEach((teller, plekken) -> Vondsten.vondst(teller, plekken, (p, sl, id, b) -> vind(p, sl, teller, id, b)));
        Vondsten.vondst(KIST, "z7_nl_kist", Map.of("kist", NlPlekken.poi("z7_nl_kist")), NlHaken::kist);
        for (int i = 1; i <= 4; i++) {
            String poi = "z7_nl_baan_" + i;
            Vondsten.doelwit("poi:" + poi, p -> wachtOp(p, "poi:" + poi) ? Map.of(poi, NlPlekken.poi(poi)) : Map.of());
        }
    }

    static final String KIST = "poi:z7_nl_kist";

    /** The caravan's chest on the bank: picked up. */
    static void kist(ServerPlayer p, ServerLevel sl, String id, BlockPos b) {
        if (Questlog.tel(p, Quest.Doel.Type.GEBIED, d -> d.doel().equals(KIST), 1) > 0) {
            p.level().playSound(null, b, SoundEvents.CHEST_LOCKED, SoundSource.PLAYERS, 0.8f, 1.2f);
            p.sendSystemMessage(Component.translatable(Z + "kist").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
    }

    static boolean wachtOp(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                boolean klaar = Questlog.doelKlaar(p, q, i);
                if (!klaar && q.doelen().get(i).doel().equals(doel)) {
                    return true;
                }
                if (!klaar) {
                    break;
                }
            }
        }
        return false;
    }

    /** Does this player own a Pluimguh (the zone-3 mount; the stable's training track needs one)? */
    public static boolean heeftPluimguh(ServerPlayer p) {
        return nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren.heeft(p, nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort.PLUIMGUH);
    }

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        if (g.npcId().equals("nl_pluimmeester")) {
            if (wachtOp(p, "z7_nl:keuring")) {   // step 3: the feather inspection, at the stable master
                if (!heeftPluimguh(p) && !TEST_RIJDT.contains(p.getUUID())) {
                    Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(g, "", Z + "pluim.geen")));
                    return true;
                }
                Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(g, "", Z + "pluim.keuring")));
                p.level().playSound(null, g.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
                NpcApi.meld(p, "z7_nl", "keuring");
                return true;
            }
            if (Questlog.actief(p, "z7_nl_pluim2") && !heeftPluimguh(p) && !TEST_RIJDT.contains(p.getUUID())) {
                Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(g, "", Z + "pluim.geen")));
                return true;
            }
            return false;
        }
        if (!g.npcId().equals("nl_brugwachter") || !wachtOp(p, "z7_nl:tol")) {
            return false;
        }
        Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(g, "", Z + "tol.betaal")));
        p.level().playSound(null, g.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        NpcApi.meld(p, "z7_nl", "tol");
        return true;
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 5) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (server.getTickCount() % 100 == 5) {
                beloning(p);
            }
            if (!p.isSpectator() && NlPlekken.tussen67(p.getX(), p.getY(), p.getZ()) && !RijkScenes.bezig(p)) {
                stap(p, sl);
            }
        }
    }

    /** One check of everything here for this player (also the quest robot and the tests). */
    public static void stap(ServerPlayer p, ServerLevel sl) {
        // spot objectives, in story order
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:z7_nl_")) {
                    if (d.doel().equals(KIST)) {
                        break;   // (clicked: Vondsten)
                    }
                    String poi = d.doel().substring(4);
                    BlockPos b = NlPlekken.poi(poi);
                    if (b != null && poi.startsWith("z7_nl_baan_") && NpcHaken.bij(p, b, NlPlekken.POI_STRAAL, NlPlekken.POI_HOOGTE) && !opPluimguh(p)) {
                        p.sendOverlayMessage(Component.translatable(heeftPluimguh(p) ? Z + "pluim.rijden" : Z + "pluim.geen").withStyle(ChatFormatting.GOLD));
                        break;   // (the training track counts on your own Pluimguh only)
                    }
                    if (b != null && NpcHaken.bij(p, b, NlPlekken.POI_STRAAL, NlPlekken.POI_HOOGTE)) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                    }
                }
                break;
            }
        }
        // the lookout tower
        for (String id : NlPlekken.UITKIJK_IDS) {
            BlockPos b = NlPlekken.poi(id);
            if (b != null && NpcHaken.bij(p, b, 4, 6) && Spelers.data(p).gezien.add("vr_w_uitkijk_" + id)) {
                Uitkijken.panorama(p, new WereldPlekken.Uitkijk(id, b));
                p.sendSystemMessage(Component.translatable(Z + "uitkijk").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }
        }
        // the knuffel at the overturned cart, the finds of the running quests
        zoek(p, sl, NlPlekken.KNUFFEL, KNUFFELS, ParticleTypes.HEART);
        for (Map.Entry<String, Map<String, BlockPos>> e : NlPlekken.VONDST.entrySet()) {
            if (Questlog.actief(p, NlPlekken.VONDST_QUEST.get(e.getKey()))) {
                zoek(p, sl, e.getValue(), e.getKey(), e.getKey().endsWith("dobber") ? new DustParticleOptions(0xE03030, 1.2f)
                        : new DustParticleOptions(0xFF9AC8, 1.2f));
            }
        }
    }

    private static void zoek(ServerPlayer p, ServerLevel sl, Map<String, BlockPos> plekken, String soort, ParticleOptions glinster) {
        if (Vondsten.neemtOver(soort)) {
            return;   // (1.11.6: an object you click)
        }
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
            if (NpcHaken.bij(p, b, NlPlekken.VIND_STRAAL, NlPlekken.VIND_HOOGTE)) {
                vind(p, sl, soort, e.getKey(), b);
            }
        }
    }

    /** Found: the knuffel, or one of a quest's finds. */
    static void vind(ServerPlayer p, ServerLevel sl, String soort, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, soort);
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
        if (soort.equals(KNUFFELS)) {
            p.sendSystemMessage(Component.translatable(Z + "knuffel.gevonden", Component.translatable(Z + "knuffel." + id)).withStyle(ChatFormatting.LIGHT_PURPLE));
            GuhAdvancements.grant(p, "vr_nl_knuffel");
        } else {
            p.sendSystemMessage(Component.translatable(Z + "vondst." + soort, gevonden.size(), NlPlekken.VONDST.get(soort).size())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:" + soort), 1);
            Questlog.kijkLive(p);
        }
    }

    /** (tests) players who count as riding their Pluimguh (the gametest has no mount entity). */
    public static final java.util.Set<java.util.UUID> TEST_RIJDT = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Riding a mount while owning a Pluimguh (the summoned mount is a vr_eco_* entity; its kind is the mounts slice's business). */
    static boolean opPluimguh(ServerPlayer p) {
        if (TEST_RIJDT.contains(p.getUUID())) {
            return true;
        }
        net.minecraft.world.entity.Entity v = p.getVehicle();
        if (v == null || !heeftPluimguh(p)) {
            return false;
        }
        String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).getPath();
        return id.contains("pluim") || id.startsWith("vr_eco_") && !id.contains("vadsfiets");
    }

    /** Every 5 s: the stable's reward waits for the mounts slice when its action is not in the tree yet. */
    static void beloning(ServerPlayer p) {
        if (Questlog.vlag(p, "nl_pluimguh_wacht") && QuestMotor.ACTIES.containsKey("nl_pluimguh")) {
            Questlog.zetVlag(p, "nl_pluimguh_wacht", false);
            QuestMotor.doeActie(p, "nl_pluimguh:training", null);
        }
    }

    /** (dev/tests) */
    static void vergeet(ServerPlayer p) {
        Questlog.data(p).remove(KNUFFELS);
        for (String m : NlPlekken.VONDST.keySet()) {
            Questlog.data(p).remove(m);
        }
        for (String id : NlPlekken.UITKIJK_IDS) {
            Spelers.data(p).gezien.remove("vr_w_uitkijk_" + id);
        }
    }
}
