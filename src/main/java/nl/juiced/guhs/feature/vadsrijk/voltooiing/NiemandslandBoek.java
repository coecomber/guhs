package nl.juiced.guhs.feature.vadsrijk.voltooiing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.ZoneBoek;

/**
 * No-man's-land in the Verkenningsboek (user 2026-11-28): every thing in no-man's-land belongs to the NEAREST main zone, on that
 * zone's sub-page "Niemandsland" ({@code zone6_niemandsland}: an indented row under Het Zijdeland, with its own categories and
 * percentage). The sub-pages never count for the zone itself, the zone gate or campfire travel; 100 % = some Vadsmunten, no title.
 *
 * <p><b>Adding no-man's-land round another zone</b> (during mod construction): {@link #pagina} for the zone (+ lang
 * {@code vadsrijk.voltooiing.zone.zone<N>_niemandsland}), and the things with their spots through {@link #quests}, {@link #bron} and
 * {@link #plekjes}. Nothing says which zone a thing belongs to: the split comes from the spots ({@link #dichtsteZone}). A thing that
 * lies in the Grauwe nevel (not reachable yet) is left out until the nevel opens there.
 */
public final class NiemandslandBoek {
    /** A source of things for one category (sources with the same category id are merged, the first one names it). */
    private record Bron(String categorie, String naamKey, String icoon, Supplier<List<Ding>> dingen) {
    }

    private record QuestBron(Predicate<String> ids, Function<Quest, BlockPos> plek) {
    }

    /** A spot that counts once you have walked up to it. */
    private record Plekje(String id, String naamKey, BlockPos plek) {
    }

    private static final List<Bron> BRONNEN = new CopyOnWriteArrayList<>();
    private static final List<QuestBron> QUESTS = new CopyOnWriteArrayList<>();
    private static final List<Plekje> PLEKJES = new CopyOnWriteArrayList<>();
    private static final TreeSet<Integer> PAGINAS = new TreeSet<>();
    public static final int STRAAL = 6, HOOGTE = 8;

    private NiemandslandBoek() {
    }

    // ---- registry ------------------------------------------------------------------------------------------------------------------

    /** The book id of the no-man's-land round this zone. */
    public static String id(int zone) {
        return "zone" + zone + BoekIndeling.NIEMANDSLAND;
    }

    /** Adds the sub-page of this zone. */
    public static void pagina(int zone, long beloning) {
        PAGINAS.add(zone);
        Voltooiing.registreer(new ZoneBoek(id(zone), ZoneBoeken.T + "zone." + id(zone), "", beloning, () -> bouw(zone)));
    }

    /** The zones with a sub-page. */
    public static List<Integer> paginas() {
        return List.copyOf(PAGINAS);
    }

    /** Quests of no-man's-land (they leave their zone's own page): which ids, and where a quest is (its giver). */
    public static void quests(Predicate<String> ids, Function<Quest, BlockPos> plek) {
        QUESTS.add(new QuestBron(ids, plek));
    }

    public static boolean isQuest(String id) {
        return QUESTS.stream().anyMatch(b -> b.ids().test(id));
    }

    /** Things with their own spot ({@link Ding#plek}). */
    public static void bron(String categorie, String naamKey, String icoon, Supplier<List<Ding>> dingen) {
        BRONNEN.add(new Bron(categorie, naamKey, icoon, dingen));
    }

    /** Spots that count once you walk up to them (within {@link #STRAAL}); name = naamPrefix + id. Ids are unique over all sources. */
    public static void plekjes(String categorie, String naamKey, String icoon, String naamPrefix, Map<String, BlockPos> plekken) {
        List<Plekje> l = plekken.entrySet().stream().map(e -> new Plekje(e.getKey(), naamPrefix + e.getKey(), e.getValue())).toList();
        PLEKJES.addAll(l);
        bron(categorie, naamKey, icoon, () -> l.stream().map(x -> new Ding(x.id(), x.naamKey(), "", ZoneBoeken.T + "hint.plekje", "", false,
                p -> gezien(p, x.id()) ? Staat.KLAAR : Staat.NIETS, x.plek())).toList());
    }

    // ---- the split -----------------------------------------------------------------------------------------------------------------

    /** The zone (with a sub-page, open on this server) whose tile box is nearest to this spot; 0 = there are no sub-pages. */
    public static int dichtsteZone(double x, double z) {
        int beste = 0;
        double best = Double.MAX_VALUE;
        for (int n : PAGINAS) {
            if (GrauweNevel.dicht("z" + n)) {
                continue;   // z8: a later zone takes nothing from the others before it opens
            }
            VadsrijkZones.Zone zo = VadsrijkZones.Zone.valueOf("Z" + n);
            double dx = Math.max(Math.max(zo.minX - x, x - (zo.maxX + 1)), 0), dz = Math.max(Math.max(zo.minZ - z, z - (zo.maxZ + 1)), 0);
            double d = Math.hypot(dx, dz);
            if (d < best) {
                best = d;
                beste = n;
            }
        }
        return beste;
    }

    private static boolean hoort(int zone, @Nullable BlockPos b) {
        return b != null && dichtsteZone(b.getX(), b.getZ()) == zone && GrauweNevel.diepte(b.getX(), b.getZ()) >= 0;
    }

    static List<Categorie> bouw(int zone) {
        List<Categorie> l = new ArrayList<>();
        List<Ding> zij = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            for (QuestBron b : QUESTS) {
                if (b.ids().test(q.id()) && hoort(zone, b.plek().apply(q))) {
                    zij.add(ZoneBoeken.quest(q));
                    break;
                }
            }
        }
        if (!zij.isEmpty()) {
            l.add(new Categorie("zij", ZoneBoeken.T + "cat.zij", "minecraft:paper", List.copyOf(zij)));
        }
        Map<String, Bron> eerste = new LinkedHashMap<>();
        Map<String, List<Ding>> per = new LinkedHashMap<>();
        for (Bron b : BRONNEN) {
            for (Ding d : b.dingen().get()) {
                if (hoort(zone, d.plek())) {
                    eerste.putIfAbsent(b.categorie(), b);
                    per.computeIfAbsent(b.categorie(), k -> new ArrayList<>()).add(d);
                }
            }
        }
        eerste.forEach((id, b) -> l.add(new Categorie(id, b.naamKey(), b.icoon(), List.copyOf(per.get(id)))));
        return l;
    }

    // ---- the spots you walk up to --------------------------------------------------------------------------------------------------

    static boolean gezien(ServerPlayer p, String id) {
        return Voltooiing.map(p, "plekjes").getBooleanOr(id, false);
    }

    /** Every second per player in the dimension: the spots next to them. */
    static void stap(ServerPlayer p) {
        if (p.isSpectator()) {
            return;
        }
        for (Plekje x : PLEKJES) {
            double dx = p.getX() - (x.plek().getX() + 0.5), dz = p.getZ() - (x.plek().getZ() + 0.5);
            if (dx * dx + dz * dz <= STRAAL * STRAAL && Math.abs(p.getY() - x.plek().getY()) <= HOOGTE && !gezien(p, x.id())) {
                Voltooiing.map(p, "plekjes").putBoolean(x.id(), true);
                p.sendSystemMessage(Component.translatable(ZoneBoeken.T + "plekje.gevonden", Component.translatable(x.naamKey()))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.5f);
                Spelers.opgeslagen(p);
            }
        }
    }
}
