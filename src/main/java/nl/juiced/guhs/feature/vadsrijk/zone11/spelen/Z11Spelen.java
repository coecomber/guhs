package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.geef.Geefronde;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.leiding.Leidingpuzzel;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.poster.Aanplakborden;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.poster.Posterplakken;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Stempelspel;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Starts the four games of zone 11 by their word (Z11Ids.SPELEN) and spot: the start blocks ({@link Z11SpelBlok}: dinner bell, panel, counter
 * bell, glue bucket), the quest action {@code zone11_spel:<spel>[:<plek>]} (slice verhaal), the choices at the game's npc when you stand near
 * the game ("Speel", "Doe mee", "Begin nu": Kaarsvet, Pikhouweel, Leerdammer, Moeder Kwast) and the dev command. Alone it starts at once;
 * with other players within 40 blocks (or the party within 200) they get 15 s to join (the same block, choice or action). The core's own
 * sign-up only knows zone 8's games, so the sign-up is here; the match itself is the core's.
 */
public final class Z11Spelen {
    /** The game maker per word, per spot ({@code ""}, a station zuid/oost/noord, a square 1..3). */
    public static final Map<String, Function<String, SpelSoort>> SOORTEN = new LinkedHashMap<>();
    /** Who offers it (npc ids of slice verhaal). */
    public static final Map<String, String> NPC = Map.of("geefronde", "zone11_kaarsvet", "leidingpuzzel", "zone11_pikhouweel", "stempelspel",
            "zone11_leerdammer", "posterplakken", "zone11_kwast");
    public static final double NABIJ = 40, NPC_NABIJ = 48, TE_VER = 64;
    public static final int INSCHRIJF_TICKS = 20 * 15;
    /** (dev, tests) every game open without its quest. */
    public static boolean allesOpen;
    /** (dev, tests) never wait for other players. */
    public static boolean snel;
    /** The panel block somebody clicked per station (the puzzle hangs there even before the anchor is in the data). */
    public static final Map<String, BlockPos> PANEEL = new ConcurrentHashMap<>();
    private static final List<Inschrijving> OPEN = new ArrayList<>();
    private static boolean eenmaal;

    /** A sign-up: who, where, for what. */
    static final class Inschrijving {
        final String spel, plek;
        final SpelSoort soort;
        final ServerLevel level;
        final Vec3 waar;
        final List<UUID> wie = new ArrayList<>();
        boolean verhaal;
        int tik;

        Inschrijving(String spel, String plek, SpelSoort soort, ServerLevel level, Vec3 waar) {
            this.spel = spel;
            this.plek = plek;
            this.soort = soort;
            this.level = level;
            this.waar = waar;
        }
    }

    private Z11Spelen() {
    }

    static synchronized void init() {
        if (eenmaal) {
            return;
        }
        eenmaal = true;
        SOORTEN.put("geefronde", plek -> Geefronde.soort());
        SOORTEN.put("leidingpuzzel", Leidingpuzzel::soort);
        SOORTEN.put("stempelspel", plek -> Stempelspel.soort());
        SOORTEN.put("posterplakken", Posterplakken::soort);
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_SPEL, Z11Spelen::actie);
        NPC.forEach(Z11Spelen::bijNpc);
        nl.juiced.guhs.world.TikWacht.post("Z11Spelen", e -> tik());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            OPEN.clear();
            PANEEL.clear();
        });
        Aanplakborden.init();
        Z11SpelCommando.init();
    }

    // ---- spots -------------------------------------------------------------------------------------------------------------------------

    /** The spot of this game nearest to the player ("" for the games with one spot). */
    public static String plekBij(String spel, Vec3 v) {
        return switch (spel) {
            case "leidingpuzzel" -> Z11SpelPlek.station(v);
            case "posterplakken" -> String.valueOf(Z11SpelPlek.wijk(v));
            default -> "";
        };
    }

    /** Where this game is played at this spot. */
    public static Vec3 waar(String spel, String plek) {
        return switch (spel) {
            case "geefronde" -> Z11SpelPlek.geefronde();
            case "leidingpuzzel" -> {
                BlockPos b = PANEEL.get(plek);
                yield b != null ? Vec3.atBottomCenterOf(b) : Z11SpelPlek.paneel(plek);
            }
            case "stempelspel" -> Z11SpelPlek.loket();
            default -> Z11SpelPlek.plein(wijkVan(plek));
        };
    }

    public static int wijkVan(String plek) {
        try {
            return Math.max(1, Math.min(Z11SpelPlek.WIJKEN, Integer.parseInt(plek)));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** The quest action {@code zone11_spel:<spel>[:<plek>]}: with the story rules; nobody is carried across the land to a game. */
    static void actie(ServerPlayer p, String arg) {
        String[] a = arg.split(":", 2);
        String spel = a[0], plek = a.length > 1 ? a[1] : plekBij(spel, p.position());
        if (!SOORTEN.containsKey(spel)) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "nee.onbekend").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (waar(spel, plek).distanceTo(p.position()) > TE_VER && !Z11SpelPlek.TEST_ALLEEN) {
            p.sendSystemMessage(Component.translatable(Z11Potje.K + "tever." + spel).withStyle(ChatFormatting.GOLD));
            return;
        }
        start(p, spel, plek, true);
    }

    /** A start block was clicked. */
    public static void blokKlik(ServerPlayer p, Z11SpelBlok.Soort soort, BlockPos pos) {
        String plek = plekBij(soort.spel, Vec3.atCenterOf(pos));
        if (soort == Z11SpelBlok.Soort.PANEEL) {
            PANEEL.put(plek, pos.immutable());
        }
        Inschrijving i = inschrijving(p);
        if (i != null && i.spel.equals(soort.spel)) {
            begin(i);   // (the same thing again: "begin nu")
            return;
        }
        if (Z8SpelKern.bezig(p)) {
            return;
        }
        start(p, soort.spel, plek, Z11Potje.vraagtSter(p, soort.spel));
    }

    /** The three choices at a game's npc (only when you stand near the game). */
    static void bijNpc(String spel, String npc) {
        List<QuestMotor.ExtraOptie> l = QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>());
        l.add(new QuestMotor.ExtraOptie(Z11Potje.K + "optie." + spel, p -> !Z8SpelKern.bezig(p) && inschrijving(p) == null && nabij(p, spel)
                && open(p, spel, plekBij(spel, p.position())) == null && openBij(p, spel, plekBij(spel, p.position())) == null,
                p -> start(p, spel, plekBij(spel, p.position()), Z11Potje.vraagtSter(p, spel))));
        l.add(new QuestMotor.ExtraOptie(Z11Potje.K + "optie.meedoen." + spel, p -> !Z8SpelKern.bezig(p) && inschrijving(p) == null
                && openBij(p, spel, plekBij(spel, p.position())) != null, p -> start(p, spel, plekBij(spel, p.position()), false)));
        l.add(new QuestMotor.ExtraOptie(Z11Potje.K + "optie.nu", p -> {
            Inschrijving i = inschrijving(p);
            return i != null && i.spel.equals(spel);
        }, Z11Spelen::nu));
    }

    static boolean nabij(ServerPlayer p, String spel) {
        return waar(spel, plekBij(spel, p.position())).distanceTo(p.position()) < NPC_NABIJ;
    }

    // ---- may it be played ------------------------------------------------------------------------------------------------------------

    private static boolean bezigOfKlaar(ServerPlayer p, String quest) {
        return Questlog.actief(p, quest) || Questlog.klaarLees(p, quest);
    }

    /** Why this player can't play this game here yet (a lang key), or null. */
    @Nullable
    public static String open(ServerPlayer p, String spel, String plek) {
        if (allesOpen) {
            return null;
        }
        boolean ja = switch (spel) {
            case "geefronde" -> bezigOfKlaar(p, "zone11_hq04_deelfeest");
            case "leidingpuzzel" -> bezigOfKlaar(p, "zone11_r2_4_leidingen") || (plek.equals("zuid") ? bezigOfKlaar(p, "zone11_hq06_pluismolen")
                    : Questlog.klaarLees(p, "zone11_hq06_pluismolen"));
            case "stempelspel" -> Questlog.klaarLees(p, "zone11_hq09_wijsvingerpoort") || bezigOfKlaar(p, "zone11_hq10_formulier")
                    || bezigOfKlaar(p, "zone11_r3_1_wachtrij");
            case "posterplakken" -> Questlog.klaarLees(p, "zone11_hq09_wijsvingerpoort") || bezigOfKlaar(p, "zone11_hq12_omroep")
                    || bezigOfKlaar(p, "zone11_r3_2_posters");
            default -> true;
        };
        return ja ? null : Z11Potje.K + "nog." + (spel.equals("leidingpuzzel") && !plek.equals("zuid") ? "leidingpuzzel.ander" : spel);
    }

    // ---- starting ----------------------------------------------------------------------------------------------------------------------

    /** Starts (or joins) a game here. {@code verhaal}: from the quest (three times no star: help). False = not now (he is told why). */
    public static boolean start(ServerPlayer p, String spel, String plek, boolean verhaal) {
        Function<String, SpelSoort> maak = SOORTEN.get(spel);
        if (maak == null) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "nee.onbekend").withStyle(ChatFormatting.GOLD));
            return false;
        }
        String nee = open(p, spel, plek);
        if (nee == null && inschrijving(p) != null) {
            nee = Z11Potje.K + "alingeschreven";
        }
        SpelSoort s = maak.apply(plek);
        if (nee == null) {
            nee = Z8SpelKern.magNiet(p, s);
        }
        if (nee != null) {
            p.sendSystemMessage(Component.translatable(nee).withStyle(ChatFormatting.GOLD));
            return false;
        }
        Inschrijving open = openBij(p, spel, plek);
        if (open != null) {
            open.wie.add(p.getUUID());
            open.verhaal |= verhaal;
            for (ServerPlayer o : spelers(open)) {
                o.sendSystemMessage(Component.translatable(Z11Potje.K + "doetmee", p.getGameProfile().name(), Component.translatable(s.naamKey()))
                        .withStyle(ChatFormatting.GREEN));
            }
            if (open.wie.size() >= s.max()) {
                begin(open);
            }
            return true;
        }
        int vrienden = s.max() > 1 && !snel ? nodigUit(p, s, spel) : 0;
        if (vrienden == 0) {
            return begin(s, (ServerLevel) p.level(), List.of(p), verhaal) != null;
        }
        Inschrijving i = new Inschrijving(spel, plek, s, (ServerLevel) p.level(), p.position());
        i.wie.add(p.getUUID());
        i.verhaal = verhaal;
        OPEN.add(i);
        p.sendSystemMessage(Component.translatable(Z11Potje.K + "wachtop", vrienden).withStyle(ChatFormatting.GOLD));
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

    /** A sign-up of this game at this spot near this player that still has room. */
    @Nullable
    static Inschrijving openBij(ServerPlayer p, String spel, String plek) {
        for (Inschrijving i : OPEN) {
            if (i.spel.equals(spel) && i.plek.equals(plek) && i.level == p.level() && i.wie.size() < i.soort.max()
                    && i.waar.distanceToSqr(p.position()) < 200 * 200) {
                return i;
            }
        }
        return null;
    }

    /** Asks the others nearby (and the party): how many. */
    private static int nodigUit(ServerPlayer p, SpelSoort s, String spel) {
        int n = 0;
        for (ServerPlayer o : ((ServerLevel) p.level()).players()) {
            double d = o.distanceToSqr(p);
            if (o == p || Z8SpelKern.bezig(o) || o.isSpectator() || inschrijving(o) != null
                    || !(d < NABIJ * NABIJ || Partijen.zelfdeParty(o, p) && d < 200 * 200)) {
                continue;
            }
            n++;
            o.sendSystemMessage(Component.translatable(Z11Potje.K + "uitnodiging", p.getGameProfile().name(), Component.translatable(s.naamKey()),
                    Component.translatable(Z11Potje.K + "waar." + spel)).withStyle(ChatFormatting.LIGHT_PURPLE));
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
                    p.sendOverlayMessage(Component.translatable(Z11Potje.K + "wacht", sec, i.wie.size(), i.soort.max()).withStyle(ChatFormatting.GOLD));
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
