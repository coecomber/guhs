package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.blub.BlubGeluid;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Kampvuren;
import nl.juiced.guhs.feature.vadsrijk.kern.SpelerData;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.KampvuurReizen;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.quest.GuhAdvancements;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;

/**
 * The hooks of Het Piep Paradijs (slice leven): finding it (the first time: a title card, "sst... lief zijn"), the spots of the little
 * quests, the finds, the quarters and secrets of the book, the picnic blankets (rest + travel like a campfire), resting in the
 * hammocks and the bath (a sweet little buff), the Kraamkamer (rocking, keeping an egg warm), no hostile creatures in the basin, and
 * the way back (faint, log in). Memory in {@code extra("npc")}: {@code pp_gevonden}, {@code pp_plekjes}, {@code pp_geheimen},
 * {@code pp_meld} (every {@code pp:} event ever reported: the book's activities), the find kinds.
 */
public final class PpHaken {
    static final String Z = "vadsrijk.pp_leven.";
    public static final String PLEKJES = "pp_plekjes", GEHEIMEN = "pp_geheimen", MELD = "pp_meld";
    /** The rest buff: 5 minutes of 8 % lighter paws, and you are fully rested. */
    public static final int RUST_TICKS = 20 * 300;
    public static final double RUST_SNELHEID = 0.08;
    static final Identifier RUST_ID = Guhs.id("pp_vakantiegevoel");
    /** Half seconds of lying still before you are rested; the pause before it says so again. */
    static final int RUST_STIL = 6;
    static final long RUST_PAUZE = 20 * 20;
    /** "Sst..." again when you come back after this long. */
    static final long SST_PAUZE = 20 * 60 * 5;

    private static final Map<UUID, Long> RUST_TOT = new ConcurrentHashMap<>(), RUST_LAATST = new ConcurrentHashMap<>(), BINNEN = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> STIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> STOND = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> BUKTE = new ConcurrentHashMap<>();

    private PpHaken() {
    }

    static void registreer() {
        // 1.11.6 "Vindbaar": the finds are objects you click; spots in order and "one of these" for the tracker
        PpLevenPlekken.VONDST.forEach((teller, plekken) -> Vondsten.vondst(teller, plekken, (p, sl, id, b) -> vind(p, sl, teller, id, b)));
        for (int i = 1; i <= 3; i++) {
            eerst("pp_deurtje_" + i);
        }
        eerst("pp_bellendraaknest");
        Vondsten.doelwit("pp:rust_hangmat", p -> {
            BlockPos a = PpLevenPlekken.poi("pp_hangmat_1"), b = PpLevenPlekken.poi("pp_hangmat_2");
            return a.distToCenterSqr(p.position()) <= b.distToCenterSqr(p.position()) ? Map.of("hangmat_1", a) : Map.of("hangmat_2", b);
        });
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("pp_"));
        nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot.PLEK_HAKEN.add(PpHaken::stap);
        QuestStap.ROUTES.add(0, PpHaken::route);   // (before the zones' airship hops: they bring you to the mainland first)
        QuestMotor.KLIK_VOOR.add(PpHaken::klikVoor);
        QuestMotor.ACTIES.put("pp_rust", (p, arg) -> rust(p, arg.isEmpty() ? "hangmat" : arg));
        QuestMotor.ACTIES.put("pp_album", (p, arg) -> PpAlbumBrug.controleer(p));
        NpcApi.MELD.add((p, soort, waarde) -> {
            if (soort.equals("pp")) {
                Questlog.map(p, MELD).putBoolean(waarde, true);
            }
        });
        QuestMotor.EXTRA.computeIfAbsent("pp_badmeester", k -> new ArrayList<>()).add(new QuestMotor.ExtraOptie(Z + "optie.bad", p -> true, p -> rust(p, "bad")));
        QuestMotor.EXTRA.computeIfAbsent("pp_vakantieguh", k -> new ArrayList<>())
                .add(new QuestMotor.ExtraOptie(Z + "optie.hangmat", p -> true, p -> rust(p, "hangmat")));
        QuestMotor.EXTRA.computeIfAbsent("pp_zangmeester", k -> new ArrayList<>())
                .add(new QuestMotor.ExtraOptie(Z + "optie.koortje", p -> !PpKoortje.bezig(p), PpKoortje::begin));
        Kampvuren.KLEEDJES.addAll(PpLevenPlekken.KLEEDJES.values());
        Flauwvallen.CHECKPOINT_KIEZER.add(PpHaken::wakker);
    }

    /** A spot objective: only marked while it is the one to do. */
    private static void eerst(String poi) {
        Vondsten.doelwit("poi:" + poi, p -> wachtOp(p, "poi:" + poi) ? Map.of(poi, PpLevenPlekken.poi(poi)) : Map.of());
    }

    static boolean meldGedaan(ServerPlayer p, String... events) {
        CompoundTag m = Questlog.map(p, MELD);
        for (String e : events) {
            if (m.getBooleanOr(e, false)) {
                return true;
            }
        }
        return false;
    }

    /** Is {@code doel} the first open objective of one of your quests? */
    static boolean wachtOp(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (!Questlog.doelKlaar(p, q, i)) {
                    if (q.doelen().get(i).doel().equals(doel)) {
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        if (PpKijker.klik(p, g)) {
            return true;
        }
        if (PpNpcs.KOOR.contains(g.npcId())) {
            return PpKoortje.klik(p, g);
        }
        if (g.npcId().equals("pp_kaasje") && Questlog.actief(p, "pp_album")) {
            PpAlbumBrug.controleer(p);   // (petted everybody before you took the quest: it counts now)
        }
        return false;
    }

    /** From outside the Paradijs the tracker points at the hidden west tunnel (you found it once), from the islands at the Zijdeland. */
    static QuestStap route(ServerPlayer p, QuestStap s) {
        BlockPos d = s.doel();
        if (d == null || !s.quest().startsWith("pp_") || !QuestStap.inRijk(p) || !PpGebied.kom(d.getX(), d.getZ()) || PpGebied.kom(p.getX(), p.getZ())) {
            return s;
        }
        BlockPos via = PpGebied.vasteland(p.getX(), p.getY(), p.getZ()) ? PpGebied.westmond()
                : nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.AANKOMST;
        return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), Component.translatable(QuestStap.PLEK + "poi.pp_ingang"), via, s.extra());
    }

    // ---- the ticker -------------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        PpKoortje.tick(sl);
        int t = server.getTickCount();
        if (t % 2 != 0) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (t % 20 == 6) {
                rustAf(p, sl.getGameTime());
            }
            if (p.isSpectator() || !PpGebied.in(p) || RijkScenes.bezig(p)) {
                continue;
            }
            wieg(p);
            if (t % 10 == 6) {
                binnen(p, sl);
                stap(p, sl);
                stilliggen(p);
            }
            if (t % 20 == 6) {
                warm(p, sl);
            }
            if (t % 100 == 6) {
                ftb(p);
            }
        }
    }

    /** FTB Quests (hidden advancements): every little quest done, the page at 100 %. */
    static void ftb(ServerPlayer p) {
        boolean alles = true;
        for (Quest q : nl.juiced.guhs.feature.vadsrijk.npc.Quests.alle().values()) {
            if (q.id().startsWith("pp_") && !Questlog.klaar(p, q.id())) {
                alles = false;
                break;
            }
        }
        if (alles) {
            GuhAdvancements.grant(p, "vr_pp_questjes");
        }
        if (Voltooiing.beloond(p, PpBoek.ID)) {
            GuhAdvancements.grant(p, "vr_pp_vriend");
        }
        PpAlbumBrug.ftb(p).forEach(id -> GuhAdvancements.grant(p, id));
    }

    /** You are in the basin: the first time the big moment, later (after a while away) a whispered "sst". */
    static void binnen(ServerPlayer p, ServerLevel sl) {
        long nu = sl.getGameTime();
        Long laatst = BINNEN.put(p.getUUID(), nu);
        if (!PpGebied.gevonden(p)) {
            Questlog.zetVlag(p, PpGebied.GEVONDEN, true);
            RijkScenes.titel(p, Component.translatable(Z + "titel").withStyle(ChatFormatting.LIGHT_PURPLE), Component.translatable(Z + "sst.titel"), 100, 0xFF9AC8);
            p.sendSystemMessage(Component.translatable(Z + "gevonden").withStyle(ChatFormatting.LIGHT_PURPLE));
            p.sendSystemMessage(Component.translatable(Z + "gevonden.boek").withStyle(ChatFormatting.GOLD));
            sl.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1.4f);
            GuhAdvancements.grant(p, "vr_pp_gevonden");
            nl.juiced.guhs.feature.vadsrijk.npc.NpcMarkers.vies(p);
            Spelers.opgeslagen(p);
        } else if (laatst == null || nu - laatst > SST_PAUZE || nu < laatst) {
            p.sendOverlayMessage(Component.translatable(Z + "sst").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** One check of every spot here for this player (also the quest robot and the tests). */
    public static void stap(ServerPlayer p, ServerLevel sl) {
        for (Quest q : Questlog.actieve(p)) {   // spot objectives, in story order
            if (!q.id().startsWith("pp_")) {
                continue;
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:pp_")) {
                    BlockPos b = PpLevenPlekken.poi(d.doel().substring(4));
                    if (b != null && NpcHaken.bij(p, b, PpLevenPlekken.POI_STRAAL, PpLevenPlekken.POI_HOOGTE)) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                        moment(p, d.doel().substring(4));
                    }
                }
                break;
            }
        }
        for (Map.Entry<String, BlockPos> e : PpLevenPlekken.WIJKEN.entrySet()) {
            vindPlek(p, PLEKJES, e.getKey(), e.getValue(), 10, "plekje");
        }
        for (Map.Entry<String, BlockPos> e : PpLevenPlekken.GEHEIMEN.entrySet()) {
            vindPlek(p, GEHEIMEN, e.getKey(), e.getValue(), 5, "geheim");
        }
        for (Map.Entry<String, Map<String, BlockPos>> e : PpLevenPlekken.VONDST.entrySet()) {
            if (Questlog.actief(p, PpLevenPlekken.VONDST_QUEST.get(e.getKey()))) {
                zoek(p, sl, e.getValue(), e.getKey());
            }
        }
    }

    /** A line of text at some quest spots. */
    private static void moment(ServerPlayer p, String poi) {
        String key = Z + "moment." + poi.substring(3);
        if (MOMENTEN.contains(poi)) {
            p.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
    }

    /** The quest spots with their own line (tools/features/vadsrijk_pp_leven.py MOMENTEN). */
    static final List<String> MOMENTEN = List.of("pp_wensboom", "pp_deurtje_1", "pp_deurtje_2", "pp_deurtje_3", "pp_plonsjesrots", "pp_bellendraaknest",
            "pp_kaasfontein");

    private static void vindPlek(ServerPlayer p, String lijst, String id, BlockPos b, double straal, String soort) {
        if (!NpcHaken.bij(p, b, straal, 10)) {
            return;
        }
        CompoundTag m = Questlog.map(p, lijst);
        if (m.getBooleanOr(id, false)) {
            return;
        }
        m.putBoolean(id, true);
        p.level().playSound(null, p.blockPosition(), soort.equals("geheim") ? SoundEvents.PLAYER_LEVELUP : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                0.8f, 1.5f);
        p.sendSystemMessage(Component.translatable(Z + soort + ".gevonden", Component.translatable(Z + "plek." + id)).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (soort.equals("geheim")) {
            p.sendSystemMessage(Component.translatable(Z + "geheim.tekst." + id).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            GuhAdvancements.grant(p, "vr_pp_geheim");
        }
    }

    private static final Map<String, Integer> KLEUR = Map.of("pp_herinnering", 0xFFD24A, "pp_spaken", 0xC8966A, "pp_kopjes", 0x9AD8FF, "pp_bloemspoor", 0xFF9AC8,
            "pp_lampjes", 0xFFF09A);

    private static void zoek(ServerPlayer p, ServerLevel sl, Map<String, BlockPos> plekken, String soort) {
        if (Vondsten.neemtOver(soort)) {
            return;   // (1.11.6: an object you click)
        }
        CompoundTag gevonden = Questlog.map(p, soort);
        ParticleOptions glinster = new DustParticleOptions(KLEUR.getOrDefault(soort, 0xFFFFFF), 1.3f);
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            BlockPos b = e.getValue();
            if (gevonden.getBooleanOr(e.getKey(), false) || !NpcHaken.bij(p, b, 18, 14)) {
                continue;
            }
            double y = p.level() == sl && sl.isLoaded(b) ? Npcs.vloer(sl, b) : b.getY();   // (the glitter lies on the floor of its own column)
            sl.sendParticles(p, glinster, false, false, b.getX() + 0.5, y + 0.7, b.getZ() + 0.5, 3, 0.25, 0.3, 0.25, 0.01);
            if (NpcHaken.bij(p, BlockPos.containing(b.getX(), y, b.getZ()), PpLevenPlekken.VIND_STRAAL, PpLevenPlekken.VIND_HOOGTE)) {
                vind(p, sl, soort, e.getKey(), b);
            }
        }
    }

    /** One of a quest's finds. */
    static void vind(ServerPlayer p, ServerLevel sl, String soort, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, soort);
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
        p.sendSystemMessage(Component.translatable(Z + "vondst." + soort, gevonden.size(), PpLevenPlekken.VONDST.get(soort).size())
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        if (soort.equals("pp_herinnering")) {
            p.sendSystemMessage(Component.translatable(Z + "herinnering." + id).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        } else if (soort.equals("pp_lampjes")) {   // (it burns)
            double y = sl.isLoaded(b) ? Npcs.vloer(sl, b) : b.getY();
            p.level().playSound(null, b, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.8f, 1.3f);
            sl.sendParticles(ParticleTypes.END_ROD, b.getX() + 0.5, y + 0.7, b.getZ() + 0.5, 12, 0.25, 0.3, 0.25, 0.02);
        }
        Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:" + soort), 1);
        Questlog.kijkLive(p);
    }

    // ---- the Kraamkamer ---------------------------------------------------------------------------------------------------------------

    /** Rocking the cradle: every time you bend down next to it (sneak) it rocks once. */
    static void wieg(ServerPlayer p) {
        boolean nu = p.isShiftKeyDown(), was = Boolean.TRUE.equals(BUKTE.put(p.getUUID(), nu));
        if (nu && !was && wachtOp(p, "pp:wieg") && NpcHaken.bij(p, PpLevenPlekken.poi("pp_wiegje"), PpLevenPlekken.POI_STRAAL, 6)) {
            NpcApi.meld(p, "pp", "wieg");
            BlockPos b = PpLevenPlekken.poi("pp_wiegje");
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 0.6f, 0.8f + 0.1f * p.getRandom().nextInt(5));
            p.level().sendParticles(p, ParticleTypes.NOTE, false, false, b.getX() + 0.5, p.getY() + 1.2, b.getZ() + 0.5, 1, 0.3, 0.2, 0.3, 0.5);
        }
    }

    /** Keeping the bubble egg warm: every second you stay close to it. The last second it hatches. */
    static void warm(ServerPlayer p, ServerLevel sl) {
        BlockPos b = PpLevenPlekken.poi("pp_bubbelei");
        if (!wachtOp(p, "pp:warm") || !NpcHaken.bij(p, b, 24, 12)) {
            return;
        }
        // (the bubble egg itself: a little cloud of bubbles on its spot, only you see it)
        double vloer = sl.isLoaded(b) ? Npcs.vloer(sl, b) : b.getY();
        sl.sendParticles(p, ParticleTypes.BUBBLE_POP, false, false, b.getX() + 0.5, vloer + 0.3, b.getZ() + 0.5, 5, 0.15, 0.15, 0.15, 0.005);
        sl.sendParticles(p, new DustParticleOptions(0x9FE0FF, 1.5f), false, false, b.getX() + 0.5, vloer + 0.35, b.getZ() + 0.5, 8, 0.16, 0.18, 0.16, 0);
        if (!NpcHaken.bij(p, b, 3.5, 6)) {
            return;
        }
        NpcApi.meld(p, "pp", "warm");
        sl.sendParticles(p, ParticleTypes.HEART, false, false, p.getX(), p.getY() + 1.8, p.getZ(), 1, 0.2, 0.1, 0.2, 0);
        sl.playSound(null, b, SoundEvents.TURTLE_EGG_CRACK, SoundSource.NEUTRAL, 0.5f, 1.4f);
        if (!wachtOp(p, "pp:warm")) {   // (that was the last second)
            sl.playSound(null, b, SoundEvents.TURTLE_EGG_HATCH, SoundSource.NEUTRAL, 0.9f, 1.3f);
            sl.playSound(null, b, BlubGeluid.BABY.get(), SoundSource.NEUTRAL, 0.9f, BlubGeluid.BABY_TOON);
            sl.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, false, false, b.getX() + 0.5, p.getY() + 0.8, b.getZ() + 0.5, 20, 0.5, 0.5, 0.5, 0.05);
            p.sendSystemMessage(Component.translatable(Z + "ei.uit").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
    }

    // ---- resting ----------------------------------------------------------------------------------------------------------------------

    /** Where a hammock / the bath is, null = not at one. */
    @Nullable
    static String rustplek(ServerPlayer p) {
        if (p.isInWater() && NpcHaken.bij(p, PpLevenPlekken.poi("pp_bad"), 9, 6)) {
            return "bad";
        }
        for (int i = 1; i <= 2; i++) {
            if (NpcHaken.bij(p, PpLevenPlekken.poi("pp_hangmat_" + i), 3, 5)) {
                return "hangmat";
            }
        }
        return null;
    }

    /** Every half second: lying still at a rest spot for 3 s = rested. */
    static void stilliggen(ServerPlayer p) {
        Vec3 nu = p.position(), was = STOND.put(p.getUUID(), nu);
        String waar = rustplek(p);
        if (waar == null || was == null || was.distanceToSqr(nu) > 0.04) {
            STIL.remove(p.getUUID());
            return;
        }
        int n = STIL.merge(p.getUUID(), 1, Integer::sum);
        long t = p.level().getGameTime();
        Long laatst = RUST_LAATST.get(p.getUUID());
        if (n >= RUST_STIL && (laatst == null || t - laatst > RUST_PAUZE || t < laatst)) {
            rust(p, waar);
        }
    }

    /** Rested: full Vads and energy, and 5 minutes of lighter paws. No power creep: a little walking speed, nothing else. */
    public static void rust(ServerPlayer p, String waar) {
        long nu = p.level().getGameTime();
        RUST_LAATST.put(p.getUUID(), nu);
        RUST_TOT.put(p.getUUID(), nu + RUST_TICKS);
        AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null) {
            a.removeModifier(RUST_ID);
            a.addTransientModifier(new AttributeModifier(RUST_ID, RUST_SNELHEID, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        SpelerData d = Spelers.data(p);
        d.vads = Spelers.maxVads(p);
        d.energie = Spelers.maxEnergie(p);
        Spelers.sync(p);
        p.sendOverlayMessage(Component.translatable(Z + "rust." + waar).withStyle(ChatFormatting.LIGHT_PURPLE));
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 5, 0.4, 0.3, 0.4, 0);
            sl.sendParticles(waar.equals("bad") ? ParticleTypes.BUBBLE_POP : ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1, p.getZ(), 20, 0.6, 0.5, 0.6, 0.02);
        }
        NpcApi.meld(p, "pp", "rust_" + waar);
    }

    public static boolean uitgerust(ServerPlayer p) {
        Long t = RUST_TOT.get(p.getUUID());
        return t != null && p.level().getGameTime() < t;
    }

    /** The buff ends after its time (or when the player left the dimension). */
    static void rustAf(ServerPlayer p, long nu) {
        Long t = RUST_TOT.get(p.getUUID());
        if (t != null && nu >= t) {
            stopRust(p);
            p.sendOverlayMessage(Component.translatable(Z + "rust.voorbij").withStyle(ChatFormatting.GRAY));
        }
    }

    static void stopRust(ServerPlayer p) {
        RUST_TOT.remove(p.getUUID());
        AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null) {
            a.removeModifier(RUST_ID);
        }
    }

    static void vergeet(UUID id) {
        RUST_TOT.remove(id);
        RUST_LAATST.remove(id);
        BINNEN.remove(id);
        STIL.remove(id);
        STOND.remove(id);
        BUKTE.remove(id);
        PpKoortje.vergeet(id);
        PpKijker.vergeet(id);
    }

    // ---- the picnic blankets -------------------------------------------------------------------------------------------------------------

    static void opKlik(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND || !Vadsrijk.in(p)) {
            return;
        }
        BlockPos kleed = Kampvuren.kleedje(e.getPos());
        if (kleed == null || !isKleed(BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(e.getPos()).getBlock()).getPath())) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        kleedRust(p, kleed);
    }

    /** The blanket itself or the basket on it. */
    static boolean isKleed(String blok) {
        return blok.contains("picknick");
    }

    /** Sitting down on a picnic blanket: the checkpoint (you wake up here), and the travel screen to the other blankets. */
    public static void kleedRust(ServerPlayer p, BlockPos kleed) {
        Kampvuren.steekAan(p, kleed);
        Voltooiing.kampvuur(p, kleed);   // (also when it already was the checkpoint: the book keeps it)
        p.sendOverlayMessage(Component.translatable(Z + "kleedje").withStyle(ChatFormatting.GOLD));
        Haken.KAMPVUUR_KLIK.forEach(h -> h.accept(p, kleed));
    }

    /** Fainted in the Paradijs: the nearest blanket you sat on, else the one on the Muisjesplein. */
    @Nullable
    static BlockPos wakker(ServerPlayer p) {
        if (!PpGebied.in(p) || !GrauweNevel.paradijsOpen) {
            return null;
        }
        BlockPos beste = null;
        for (BlockPos b : PpLevenPlekken.KLEEDJES.values()) {
            if (Voltooiing.vuurAan(p, b) && (beste == null || b.distToCenterSqr(p.position()) < beste.distToCenterSqr(p.position()))) {
                beste = b;
            }
        }
        if (beste == null) {
            return BlockPos.containing(PpGebied.veilig(p.level()));
        }
        BlockPos plek = KampvuurReizen.veiligePlek(p.level(), beste);
        return plek != null ? plek : beste;
    }

    // ---- no fighting here ----------------------------------------------------------------------------------------------------------------

    /** No hostile creature ever appears in the basin (the residents pp_* do). */
    static void opSpawn(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() && Vadsrijk.in(e.getLevel()) && vijandig(e.getEntity()) && PpGebied.kom(e.getEntity().getX(), e.getEntity().getZ())) {
            e.setCanceled(true);
        }
    }

    static boolean vijandig(Entity e) {
        return (e instanceof Enemy || e instanceof VadsrijkMob) && !BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().startsWith("pp_");
    }

    /** (dev/tests) */
    public static void wis(ServerPlayer p) {
        CompoundTag d = Questlog.data(p);
        for (String k : List.of(PpGebied.GEVONDEN, PLEKJES, GEHEIMEN, MELD)) {
            d.remove(k);
        }
        PpLevenPlekken.VONDST.keySet().forEach(d::remove);
        stopRust(p);
        PpKoortje.stop(p);   // (its longer arm too)
        vergeet(p.getUUID());
    }
}
