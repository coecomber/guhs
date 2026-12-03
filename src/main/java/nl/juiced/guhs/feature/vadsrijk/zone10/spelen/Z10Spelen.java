package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.echo.Echospel;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek.Koekjespers;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.kristal.Kristalstemmen;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie.Lorrierace;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Starts the four games of zone 10 by their word (Z10Ids.SPELEN): the quest action {@code zone10_spel:<spel>} (slice verhaal), the choices at
 * the game's npc ("Speel", "Doe mee", "Begin nu": Remmeloos, Galmvijf, Zoemtoon, Drukduim) and the dev command. Alone it starts at once; with
 * other players within 40 blocks (or the party within 200) they get 15 s to join (the same choice at the npc, or the same quest action).
 * The tournament's sign-up of the core only knows zone 8's games, so the sign-up is here; the match itself is the core's.
 */
public final class Z10Spelen {
    /** The game maker per word (a new soort every time: the spots may come from data). */
    public static final Map<String, Supplier<SpelSoort>> SOORTEN = new LinkedHashMap<>();
    /** Who starts it (npc ids of slice verhaal). */
    public static final Map<String, String> NPC = Map.of("lorrierace", "zone10_remmeloos", "echospel", "zone10_galmvijf", "kristalstemmen", "zone10_zoemtoon",
            "koekjespers", "zone10_drukduim");
    public static final double NABIJ = 40;
    public static final int INSCHRIJF_TICKS = 20 * 15;
    /** (dev, tests) every game open without its quest. */
    public static boolean allesOpen;
    /** (dev, tests) never wait for other players. */
    public static boolean snel;
    private static final List<Inschrijving> OPEN = new ArrayList<>();
    private static boolean eenmaal;

    /** A sign-up: who, where, for what. */
    static final class Inschrijving {
        final String spel;
        final SpelSoort soort;
        final ServerLevel level;
        final Vec3 waar;
        final List<UUID> wie = new ArrayList<>();
        boolean verhaal;
        int tik;

        Inschrijving(String spel, SpelSoort soort, ServerLevel level, Vec3 waar) {
            this.spel = spel;
            this.soort = soort;
            this.level = level;
            this.waar = waar;
        }
    }

    private Z10Spelen() {
    }

    static synchronized void init() {
        if (eenmaal) {
            return;
        }
        eenmaal = true;
        SOORTEN.put("lorrierace", Lorrierace::soort);
        SOORTEN.put("echospel", Echospel::soort);
        SOORTEN.put("kristalstemmen", Kristalstemmen::soort);
        SOORTEN.put("koekjespers", Koekjespers::soort);
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_SPEL, (p, arg) -> start(p, arg, true));
        NPC.forEach(Z10Spelen::bijNpc);
        nl.juiced.guhs.world.TikWacht.post("Z10Spelen", e -> tik());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> OPEN.clear());
        Z10SpelCommando.init();
    }

    /** The three choices at a game's npc. */
    static void bijNpc(String spel, String npc) {
        List<QuestMotor.ExtraOptie> l = QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>());
        l.add(new QuestMotor.ExtraOptie(Z10Potje.K + "optie." + spel, p -> !Z8SpelKern.bezig(p) && inschrijving(p) == null && open(p, spel) == null
                && openBij(p, spel) == null, p -> start(p, spel, false)));
        l.add(new QuestMotor.ExtraOptie(Z10Potje.K + "optie.meedoen." + spel, p -> !Z8SpelKern.bezig(p) && inschrijving(p) == null && openBij(p, spel) != null,
                p -> start(p, spel, false)));
        l.add(new QuestMotor.ExtraOptie(Z10Potje.K + "optie.nu", p -> {
            Inschrijving i = inschrijving(p);
            return i != null && i.spel.equals(spel);
        }, Z10Spelen::nu));
    }

    // ---- may it be played ------------------------------------------------------------------------------------------------------------

    /** Why this player can't play this game yet (a lang key), or null. */
    @Nullable
    public static String open(ServerPlayer p, String spel) {
        if (allesOpen) {
            return null;
        }
        return switch (spel) {
            case "kristalstemmen" -> Questlog.vlag(p, Z10Ids.VLAG_HART) || Questlog.klaarLees(p, "zone10_hq06_bergeshart") || Questlog.actief(p, "zone10_kk1_stemmen")
                    || Questlog.klaarLees(p, "zone10_kk1_stemmen") ? null : Z10Potje.K + "nog.kristalstemmen";
            case "koekjespers" -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) || Questlog.actief(p, "zone10_gp2_koekjespers")
                    || Questlog.klaarLees(p, "zone10_gp2_koekjespers") ? null : Z10Potje.K + "nog.koekjespers";
            default -> null;
        };
    }

    // ---- starting ----------------------------------------------------------------------------------------------------------------------

    /** Starts (or joins) a game. {@code verhaal}: from the quest (three times no star: help). False = not now (he is told why). */
    public static boolean start(ServerPlayer p, String spel, boolean verhaal) {
        Supplier<SpelSoort> maak = SOORTEN.get(spel);
        if (maak == null) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "nee.onbekend").withStyle(ChatFormatting.GOLD));
            return false;
        }
        String nee = open(p, spel);
        if (nee == null && inschrijving(p) != null) {
            nee = Z10Potje.K + "alingeschreven";
        }
        SpelSoort s = maak.get();
        if (nee == null) {
            nee = Z8SpelKern.magNiet(p, s);
        }
        if (nee != null) {
            p.sendSystemMessage(Component.translatable(nee).withStyle(ChatFormatting.GOLD));
            return false;
        }
        Inschrijving open = openBij(p, spel);
        if (open != null) {
            open.wie.add(p.getUUID());
            open.verhaal |= verhaal;
            for (ServerPlayer o : spelers(open)) {
                o.sendSystemMessage(Component.translatable(Z10Potje.K + "doetmee", p.getGameProfile().name(), Component.translatable(s.naamKey()))
                        .withStyle(ChatFormatting.GREEN));
            }
            if (open.wie.size() >= s.max()) {
                begin(open);
            }
            return true;
        }
        int vrienden = s.max() > 1 && !snel ? nodigUit(p, s) : 0;
        if (vrienden == 0) {
            return begin(s, (ServerLevel) p.level(), List.of(p), verhaal) != null;
        }
        Inschrijving i = new Inschrijving(spel, s, (ServerLevel) p.level(), p.position());
        i.wie.add(p.getUUID());
        i.verhaal = verhaal;
        OPEN.add(i);
        p.sendSystemMessage(Component.translatable(Z10Potje.K + "wachtop", vrienden).withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** A match with these players at once (no sign-up); null when nobody could. */
    @Nullable
    public static Potje begin(SpelSoort s, ServerLevel level, List<ServerPlayer> wie, boolean verhaal) {
        Potje w = Z8SpelKern.nieuw(s, level, wie, verhaal);
        if (w == null) {
            return null;
        }
        w.begin();
        return Z8SpelKern.lopend().contains(w) ? w : null;
    }

    private static void begin(Inschrijving i) {
        OPEN.remove(i);
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : spelers(i)) {
            if (!Z8SpelKern.bezig(p) && p.level() == i.level && p.isAlive() && l.size() < i.soort.max()) {
                l.add(p);
            }
        }
        if (!l.isEmpty()) {
            begin(i.soort, i.level, l, i.verhaal);
        }
    }

    /** "Begin nu" (the one in a sign-up). */
    public static void nu(ServerPlayer p) {
        Inschrijving i = inschrijving(p);
        if (i != null) {
            begin(i);
        }
    }

    private static List<ServerPlayer> spelers(Inschrijving i) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID u : i.wie) {
            ServerPlayer p = i.level.getServer().getPlayerList().getPlayer(u);
            if (p != null) {
                l.add(p);
            }
        }
        return l;
    }

    @Nullable
    static Inschrijving inschrijving(ServerPlayer p) {
        for (Inschrijving i : OPEN) {
            if (i.wie.contains(p.getUUID())) {
                return i;
            }
        }
        return null;
    }

    /** A sign-up of this game near this player that still has room. */
    @Nullable
    static Inschrijving openBij(ServerPlayer p, String spel) {
        for (Inschrijving i : OPEN) {
            if (i.spel.equals(spel) && i.level == p.level() && i.wie.size() < i.soort.max() && i.waar.distanceToSqr(p.position()) < 200 * 200) {
                return i;
            }
        }
        return null;
    }

    /** Asks the others nearby (and the party): how many. */
    private static int nodigUit(ServerPlayer p, SpelSoort s) {
        int n = 0;
        for (ServerPlayer o : ((ServerLevel) p.level()).players()) {
            double d = o.distanceToSqr(p);
            if (o == p || Z8SpelKern.bezig(o) || o.isSpectator() || inschrijving(o) != null
                    || !(d < NABIJ * NABIJ || Partijen.zelfdeParty(o, p) && d < 200 * 200)) {
                continue;
            }
            n++;
            o.sendSystemMessage(Component.translatable(Z10Potje.K + "uitnodiging", p.getGameProfile().name(), Component.translatable(s.naamKey()),
                    Component.translatable(Z10Potje.K + "npc." + s.id().substring(Z10Potje.VOOR.length()))).withStyle(ChatFormatting.LIGHT_PURPLE));
            Potje.geluid(o, SoundEvents.NOTE_BLOCK_BELL, 0.7f, 1f);
        }
        return n;
    }

    private static void tik() {
        if (OPEN.isEmpty()) {
            return;
        }
        for (Inschrijving i : new ArrayList<>(OPEN)) {
            i.tik++;
            i.wie.removeIf(u -> {
                ServerPlayer p = i.level.getServer().getPlayerList().getPlayer(u);
                return p == null || p.level() != i.level || Z8SpelKern.bezig(p);
            });
            if (i.wie.isEmpty()) {
                OPEN.remove(i);
                continue;
            }
            if (i.tik % 20 == 0) {
                int sec = (INSCHRIJF_TICKS - i.tik) / 20;
                for (ServerPlayer p : spelers(i)) {
                    p.sendOverlayMessage(Component.translatable(Z10Potje.K + "wacht", sec, i.wie.size(), i.soort.max()).withStyle(ChatFormatting.GOLD));
                }
            }
            if (i.tik >= INSCHRIJF_TICKS) {
                begin(i);
            }
        }
    }

    /** (tests, dev) the sign-ups now. */
    public static int inschrijvingen() {
        return OPEN.size();
    }

    /** (dev, tests) drops every sign-up. */
    public static void wisInschrijvingen() {
        OPEN.clear();
    }
}
