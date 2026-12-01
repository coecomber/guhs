package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import nl.juiced.guhs.feature.vadsrijk.karakter.Karakter;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8: the core of the tournament games (SPELEN 1). One game at a time per player. {@link #bezig} is the ONE question that keeps
 * attacks (Spelers.voorAanval), the Knuffelsprong, gliding (Zweven) and the mount key (Rijdieren.toets) quiet during a game.
 * <p><b>For another game (rijden: steek, zeepkist):</b> {@link #registreer} a {@link SpelSoort} with your {@link Potje} subclass from your
 * Registry, {@link #bijNpc} for its game leader, and you are done: the quest action {@code z8_spel:<id>}, sign-up, countdown, stopping,
 * cleaning up, stars, ribbons, boards, the Knabbelbeker, the melds and the Grote Vierkamp all come from here.
 */
public final class Z8SpelKern {
    static final Logger LOG = LogUtils.getLogger();
    public static final String K = "vadsrijk.z8spelen.";
    /** Other players within this many blocks of the one who starts are asked to join (then a 15 s sign-up; alone it starts at once). */
    public static final double NABIJ = 40;

    private static final Map<UUID, String> BEZIG = new ConcurrentHashMap<>();
    private static final Map<UUID, Potje> POTJE = new ConcurrentHashMap<>();
    private static final List<Potje> LOPEND = new ArrayList<>();
    private static final Map<String, SpelSoort> SOORTEN = new LinkedHashMap<>();
    /** (other parts of slice spelen) a longer thing this player is in (the Grote Vierkamp): no other game now. */
    public static final List<java.util.function.Predicate<ServerPlayer>> BEZET = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static boolean eenmaal;
    /** (dev) never wait for other players. */
    public static boolean snel;

    private Z8SpelKern() {
    }

    // ---- the one question ----------------------------------------------------------------------------------------------------------

    /** Is this player in a game (or counting down for one)? */
    public static boolean bezig(ServerPlayer p) {
        return !BEZIG.isEmpty() && BEZIG.containsKey(p.getUUID());
    }

    /** The game this player is in ("steek", "taart", ...: Z8Ids.SPELEN), or null. */
    @Nullable
    public static String spel(ServerPlayer p) {
        return BEZIG.get(p.getUUID());
    }

    /** False when he is already in one. Every stop (walking off, log-out, faint, teleport, dimension, scene, character switch) calls {@link #einde}. */
    public static boolean begin(ServerPlayer p, String spel) {
        return BEZIG.putIfAbsent(p.getUUID(), spel) == null;
    }

    public static void einde(UUID p) {
        BEZIG.remove(p);
        POTJE.remove(p);
    }

    @Nullable
    public static Potje potje(ServerPlayer p) {
        return POTJE.get(p.getUUID());
    }

    // ---- registry ------------------------------------------------------------------------------------------------------------------

    public static synchronized void registreer(SpelSoort s) {
        if (!Z8Ids.SPELEN.contains(s.id())) {
            throw new IllegalArgumentException("not in Z8Ids.SPELEN: " + s.id());
        }
        SOORTEN.put(s.id(), s);
    }

    @Nullable
    public static SpelSoort soort(String id) {
        return SOORTEN.get(id);
    }

    public static List<SpelSoort> soorten() {
        return List.copyOf(SOORTEN.values());
    }

    /** The choices "play", "join" and "start now" at an NPC of slice verhaal. */
    public static void bijNpc(String npc, String spel) {
        List<QuestMotor.ExtraOptie> l = QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>());
        l.add(new QuestMotor.ExtraOptie(K + "optie." + spel, p -> SOORTEN.containsKey(spel) && !bezig(p) && open(p, spel) == null, p -> start(p, spel, false)));
        l.add(new QuestMotor.ExtraOptie(K + "optie.meedoen." + spel, p -> !bezig(p) && open(p, spel) != null, p -> start(p, spel, false)));
        l.add(new QuestMotor.ExtraOptie(K + "optie.nu", p -> wacht(p, spel), p -> {
            Potje w = potje(p);
            if (w != null) {
                w.begin();
            }
        }));
    }

    private static boolean wacht(ServerPlayer p, String spel) {
        Potje w = potje(p);
        return w != null && w.fase() == Potje.Fase.INSCHRIJVEN && w.soort.id().equals(spel);
    }

    /** A match of this game a player may still join here. */
    @Nullable
    private static Potje open(ServerPlayer p, String spel) {
        for (Potje w : LOPEND) {
            if (w.soort.id().equals(spel) && w.fase() == Potje.Fase.INSCHRIJVEN && w.level == p.level() && w.vierkamp == null
                    && w.actief().size() < w.soort.max()) {
                return w;
            }
        }
        return null;
    }

    // ---- starting ------------------------------------------------------------------------------------------------------------------

    /** Why this player can't start now (a lang key), or null. */
    @Nullable
    public static String magNiet(ServerPlayer p, @Nullable SpelSoort s) {
        if (s == null) {
            return K + "nee.onbekend";
        }
        if (bezig(p) || BEZET.stream().anyMatch(b -> b.test(p))) {
            return K + "bezig";
        }
        if (RijkScenes.bezig(p) || !p.isAlive() || p.isSpectator()) {
            return K + "nee.nu";
        }
        if (LeenItem.vrij(p) < s.vrijeHanden()) {
            return K + "vol";
        }
        return null;
    }

    /** Starts (or joins) a game. {@code verhaal}: with the story rules (three times no star = Uilke helps). */
    public static boolean start(ServerPlayer p, String spel, boolean verhaal) {
        SpelSoort s = SOORTEN.get(spel);
        String nee = magNiet(p, s);
        if (nee != null) {
            p.sendSystemMessage(Component.translatable(nee).withStyle(ChatFormatting.GOLD));
            return false;
        }
        Potje w = open(p, spel);
        if (w != null) {
            if (!doeMee(w, p)) {
                return false;
            }
            w.verhaal |= verhaal;
            for (Deelnemer d : w.actief()) {
                w.balk(d, Component.translatable(K + "doetmee", p.getGameProfile().name()).withStyle(ChatFormatting.GREEN));
            }
            return true;
        }
        w = nieuw(s, (ServerLevel) p.level(), List.of(p), verhaal);
        if (w == null) {
            return false;
        }
        int vrienden = s.max() > 1 && !snel ? nodigUit(p, w) : 0;
        if (vrienden == 0) {
            w.begin();
        } else {
            p.sendSystemMessage(Component.translatable(K + "wachtop", vrienden).withStyle(ChatFormatting.GOLD));
        }
        return true;
    }

    /** A new match with these players (still to {@link Potje#begin}); null when nobody could join. */
    @Nullable
    public static Potje nieuw(SpelSoort s, ServerLevel level, List<ServerPlayer> wie, boolean verhaal) {
        Potje w = s.maak().maak(s, level, level.getRandom().nextLong());
        w.verhaal = verhaal;
        for (ServerPlayer p : wie) {
            doeMee(w, p);
        }
        if (w.actief().isEmpty()) {
            return null;
        }
        LOPEND.add(w);
        return w;
    }

    private static boolean doeMee(Potje w, ServerPlayer p) {
        if (!begin(p, w.soort.id())) {
            return false;
        }
        if (!w.voegToe(p)) {
            einde(p.getUUID());
            return false;
        }
        POTJE.put(p.getUUID(), w);
        return true;
    }

    /** Asks the others nearby (and the party) to join: how many were asked. */
    private static int nodigUit(ServerPlayer p, Potje w) {
        int n = 0;
        for (ServerPlayer o : ((ServerLevel) p.level()).players()) {
            double d = o.distanceToSqr(p);
            if (o == p || bezig(o) || o.isSpectator() || !(d < NABIJ * NABIJ || Partijen.zelfdeParty(o, p) && d < 200 * 200)) {
                continue;
            }
            n++;
            o.sendSystemMessage(Component.translatable(K + "uitnodiging", p.getGameProfile().name(), Component.translatable(w.soort.naamKey()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            Potje.geluid(o, SoundEvents.NOTE_BLOCK_BELL, 0.7f, 1f);
        }
        return n;
    }

    /** Stops whatever this player is doing. */
    public static void stop(ServerPlayer p, Stopreden r) {
        Potje w = potje(p);
        Deelnemer d = w == null ? null : w.deelnemer(p);
        if (d != null) {
            w.stop(d, r, null);
        } else {
            einde(p.getUUID());
        }
    }

    static void klik(ServerPlayer p, int knop) {
        Potje w = potje(p);
        Deelnemer d = w == null ? null : w.deelnemer(p);
        if (d != null && w.fase() == Potje.Fase.BEZIG && !d.klaar) {
            d.invoer = true;
            w.klik(d, p, knop);
        }
    }

    // ---- results -------------------------------------------------------------------------------------------------------------------

    /** (a played match) stars, ribbons, boards, the cup, the melds. */
    static Potje.Uitslag uitslag(Potje w, Deelnemer d, ServerPlayer p, int duur) {
        SpelSoort s = w.soort;
        if (!s.geloofwaardig(d.score, duur)) {
            LOG.warn("z8 spelen: {} of {} not counted: score {} in {} ticks", s.id(), d.naam, d.score, duur);
            p.sendSystemMessage(Component.translatable(K + "geloofniet").withStyle(ChatFormatting.GRAY));
            return new Potje.Uitslag(d, Stopreden.KLAAR, -1, 0, 0);
        }
        if (!d.invoer) {
            p.sendSystemMessage(Component.translatable(K + "nietsgedaan").withStyle(ChatFormatting.GRAY));
            return new Potje.Uitslag(d, Stopreden.KLAAR, -1, 0, 0);
        }
        int sterren = w.sterren(d);
        boolean hulp = false;
        if (sterren == 0 && (w.verhaal || vraagtSter(p, s.id())) && Lintjes.mislukt(p, s.id()) >= 3) {
            hulp = true;   // (nobody gets stuck on a game: Uilke nods off and writes down that you won)
            sterren = 1;
            p.sendSystemMessage(Component.translatable(K + "uilke.hulp").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
        if (sterren > 0) {
            Lintjes.gelukt(p, s.id());
        }
        int lint = 0;
        if (d.score > 0 || hulp) {
            lint = w.lintjes(d, p, sterren);
            Z8SpelData data = Z8SpelData.get(p.level().getServer());
            if (d.score > 0 && w.opBord() && data.zet(p, s.id(), d.score, s.lagerIsBeter())) {
                p.sendSystemMessage(Component.translatable(K + "record").withStyle(ChatFormatting.AQUA));
            }
            data.beker(1 + sterren);
            data.ster(p.getUUID(), s.id(), sterren);
        }
        p.sendSystemMessage(Component.translatable(K + "uitslag", Component.translatable(s.naamKey()), w.uitslagTekst(d), sterren(sterren), lint)
                .withStyle(sterren > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        Potje.geluid(p, net.minecraft.core.Holder.direct(sterren > 0 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO), 0.7f, 1.3f);
        w.meld(d, p, sterren);
        return new Potje.Uitslag(d, Stopreden.KLAAR, d.score, sterren, lint);
    }

    /** The standard melds of a game: gespeeld, ster1, ster3 (only those that exist). */
    public static void meld(ServerPlayer p, String spel, int sterren) {
        for (String m : new String[] {"gespeeld", sterren >= 1 ? "ster1" : "", sterren >= 3 ? "ster3" : ""}) {
            if (!m.isEmpty() && Z8Ids.SPELMELDINGEN.contains(spel + ":" + m)) {
                NpcApi.meld(p, Z8Ids.MELD_SPEL, spel + ":" + m);
            }
        }
    }

    /** Is the player on a quest that wants a star in this game? */
    static boolean vraagtSter(ServerPlayer p, String spel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals(Z8Ids.MELD_SPEL + ":" + spel + ":ster1") && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Component sterren(int n) {
        return Component.literal("★".repeat(Math.max(0, n)) + "☆".repeat(Math.max(0, 3 - n))).withStyle(ChatFormatting.YELLOW);
    }

    /** Ticks as "1:02,45" (or "12,30"). */
    public static String tijd(int ticks) {
        if (ticks < 0) {
            return "-";
        }
        int h = ticks * 5, m = h / 6000;
        return m > 0 ? String.format("%d:%02d,%02d", m, h / 100 % 60, h % 100) : String.format("%d,%02d", h / 100, h % 100);
    }

    // ---- hooks ---------------------------------------------------------------------------------------------------------------------

    /** (Z8SpelenRegistry, once) */
    public static synchronized void init() {
        if (eenmaal) {
            return;
        }
        eenmaal = true;
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_SPEL, (p, arg) -> {
            if (arg.equals("vierkamp")) {
                nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Vierkamp.begin(p);
            } else {
                start(p, arg, true);
            }
        });
        nl.juiced.guhs.world.TikWacht.post("Z8SpelKern", e -> tick());
        Haken.FLAUW.add(p -> alsBezig(p, Stopreden.FLAUW));
        Haken.BINNEN.add((p, in) -> {
            if (!in) {
                alsBezig(p, Stopreden.DIMENSIE);
            }
        });
        Karakter.VOOR_WISSEL.add(p -> alsBezig(p, Stopreden.PERSONAGE));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                alsBezig(p, Stopreden.UITGELOGD);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            for (Potje w : new ArrayList<>(LOPEND)) {
                w.stopAlles(Stopreden.SERVER);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            LOPEND.clear();
            BEZIG.clear();
            POTJE.clear();
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            if (e.getLevel().isClientSide() || !(e.getEntityMounting() instanceof ServerPlayer p)) {
                return;
            }
            Potje w = potje(p);
            if (w == null || w.fase() == Potje.Fase.INSCHRIJVEN || w.deelnemer(p) == null) {
                return;
            }
            boolean hoort = w.magOp(e.getEntityBeingMounted());
            if (e.isDismounting() ? hoort && !e.getEntityBeingMounted().isRemoved() : !hoort) {
                e.setCanceled(true);
            }
        });
    }

    private static void alsBezig(ServerPlayer p, Stopreden r) {
        if (bezig(p)) {
            stop(p, r);
        }
    }

    static void tick() {
        for (Potje w : new ArrayList<>(LOPEND)) {
            if (!w.stap()) {
                LOPEND.remove(w);
            }
        }
    }

    static void vergeet(Potje w) {
        LOPEND.remove(w);
    }

    /** Matches running now (tests, dev command). */
    public static List<Potje> lopend() {
        return List.copyOf(LOPEND);
    }
}
