package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * The Grote Vierkamp (Uilke starts it): the four tournament games in a row, alone or with up to six. 0-1000 points per game
 * ({@link SpelSoort#vierkamp}); half of the ribbons extra, and the winner's banner an hour on the podium (cosmetic). A player who stops
 * is out, the others go on. Games that do not exist (yet) are skipped.
 */
public final class Vierkamp {
    public static final List<String> ONDERDELEN = List.of("steek", "boog", "taart", "zeepkist");
    public static final int MAX = 6, PAUZE = 80, INSCHRIJF = 300;

    static final class Ronde {
        final ServerLevel level;
        final List<UUID> wie = new ArrayList<>(), bezig = new ArrayList<>();
        final Map<UUID, Integer> punten = new HashMap<>(), lint = new HashMap<>();
        final List<SpelSoort> spelen = new ArrayList<>();
        int i = -1, wacht;

        Ronde(ServerLevel level) {
            this.level = level;
        }
    }

    private static final List<Ronde> RONDES = new ArrayList<>();

    private Vierkamp() {
    }

    public static void init() {
        nl.juiced.guhs.world.TikWacht.post("Z8Vierkamp", e -> tick());
        Z8SpelKern.BEZET.add(p -> van(p) != null);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> RONDES.clear());
    }

    @Nullable
    static Ronde van(ServerPlayer p) {
        for (Ronde r : RONDES) {
            if (r.wie.contains(p.getUUID())) {
                return r;
            }
        }
        return null;
    }

    public static boolean bezig(ServerPlayer p) {
        return van(p) != null;
    }

    static boolean kanMeedoen(ServerPlayer p) {
        return van(p) == null && !Z8SpelKern.bezig(p) && open(p) != null;
    }

    @Nullable
    private static Ronde open(ServerPlayer p) {
        for (Ronde r : RONDES) {
            if (r.i < 0 && r.level == p.level() && r.wie.size() < MAX) {
                return r;
            }
        }
        return null;
    }

    /** Starts one, or joins the one that is waiting. */
    public static boolean begin(ServerPlayer p) {
        if (van(p) != null || Z8SpelKern.bezig(p) || RijkScenes.bezig(p)) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "bezig").withStyle(ChatFormatting.GOLD));
            return false;
        }
        Ronde r = open(p);
        if (r == null) {
            r = new Ronde((ServerLevel) p.level());
            for (String s : ONDERDELEN) {
                SpelSoort x = Z8SpelKern.soort(s);
                if (x != null) {
                    r.spelen.add(x);
                }
            }
            if (r.spelen.isEmpty()) {
                return false;
            }
            int anderen = 0;
            for (ServerPlayer o : r.level.players()) {
                if (o != p && o.distanceToSqr(p) < Z8SpelKern.NABIJ * Z8SpelKern.NABIJ && !Z8SpelKern.bezig(o)) {
                    anderen++;
                    o.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vierkamp.uitnodiging", p.getGameProfile().name()).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
            r.wacht = anderen > 0 && !Z8SpelKern.snel ? INSCHRIJF : 20;
            RONDES.add(r);
        }
        r.wie.add(p.getUUID());
        p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vierkamp.start", r.spelen.size()).withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static void stop(ServerPlayer p) {
        Ronde r = van(p);
        if (r != null) {
            r.wie.remove(p.getUUID());
            r.bezig.remove(p.getUUID());
            Z8SpelKern.stop(p, Stopreden.ZELF);
        }
    }

    public static void tick() {
        for (Ronde r : new ArrayList<>(RONDES)) {
            stap(r);
            if (r.wie.isEmpty()) {
                RONDES.remove(r);
            }
        }
    }

    private static void stap(Ronde r) {
        // whoever is gone (or in another world, or in a scene between two games) is out
        for (UUID id : new ArrayList<>(r.wie)) {
            ServerPlayer p = speler(r, id);
            if (!r.bezig.contains(id) && (p == null || p.level() != r.level || RijkScenes.bezig(p))) {
                r.wie.remove(id);
            }
        }
        if (!r.bezig.isEmpty() || r.wie.isEmpty() || --r.wacht > 0) {
            return;
        }
        r.i++;
        if (r.i >= r.spelen.size()) {
            einde(r);
            return;
        }
        SpelSoort s = r.spelen.get(r.i);
        List<ServerPlayer> groep = new ArrayList<>();
        for (UUID id : new ArrayList<>(r.wie)) {
            ServerPlayer p = speler(r, id);
            if (p != null) {
                groep.add(p);
                p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vierkamp.onderdeel", r.i + 1, r.spelen.size(), Component.translatable(s.naamKey()))
                        .withStyle(ChatFormatting.GOLD));
            }
        }
        for (int a = 0; a < groep.size(); a += s.max()) {
            List<ServerPlayer> deel = new ArrayList<>(groep.subList(a, Math.min(groep.size(), a + s.max())));
            for (ServerPlayer p : deel) {
                r.bezig.add(p.getUUID());
            }
            Potje w = Z8SpelKern.nieuw(s, r.level, deel, false);
            if (w == null) {
                deel.forEach(p -> r.bezig.remove(p.getUUID()));
                continue;
            }
            w.vierkamp = u -> klaar(r, s, u);
            w.begin();
        }
    }

    @Nullable
    private static ServerPlayer speler(Ronde r, UUID id) {
        return r.level.getServer().getPlayerList().getPlayer(id);
    }

    private static void klaar(Ronde r, SpelSoort s, Potje.Uitslag u) {
        UUID id = u.d().id;
        r.bezig.remove(id);
        r.wacht = PAUZE;
        if (u.reden() != Stopreden.KLAAR) {
            r.wie.remove(id);
            ServerPlayer p = speler(r, id);
            if (p != null) {
                p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vierkamp.uit").withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        int n = s.vierkamp(u.score());
        r.punten.merge(id, n, Integer::sum);
        r.lint.merge(id, u.lintjes(), Integer::sum);
        ServerPlayer p = speler(r, id);
        if (p != null) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vierkamp.punten", n, r.punten.get(id)).withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void einde(Ronde r) {
        List<UUID> lijst = new ArrayList<>(r.wie);
        lijst.sort((a, b) -> Integer.compare(r.punten.getOrDefault(b, 0), r.punten.getOrDefault(a, 0)));
        r.wie.clear();
        for (int k = 0; k < lijst.size(); k++) {
            ServerPlayer p = speler(r, lijst.get(k));
            if (p == null) {
                continue;
            }
            int totaal = r.punten.getOrDefault(lijst.get(k), 0), extra = (r.lint.getOrDefault(lijst.get(k), 0) + 1) / 2;
            Lintjes.geef(p, extra);
            Z8SpelData data = Z8SpelData.get(p.level().getServer());
            if (totaal > 0) {
                data.zet(p, "vierkamp", totaal, false);
                if (k == 0) {
                    data.podium(p);
                }
            }
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vierkamp.einde", k + 1, totaal, r.spelen.size() * 1000, extra).withStyle(ChatFormatting.GOLD));
            Potje.geluid(p, Holder.direct(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE), 0.8f, 1f);
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "vierkamp:klaar");
        }
    }
}
