package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Appels;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Ritme9;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Z9Potjes;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak.Schaak;

/**
 * The games that are only talk (another line every day: the too honest mirror, Reus Grootspraak, Prins Op-Tijd; guessing the wrong name of
 * Repelguhtje, the wall keeps them), and the choices "play with me" in the conversations of the tales' npc's.
 */
public final class Z9Praatjes {
    public static final int SPIEGEL = 14, GROOTSPRAAK = 10, SMOEZEN = 10, NAMEN = 42, MUUR = 8;
    private static final String GOED = Z9Taak.K + "raad.goede_naam";

    private Z9Praatjes() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.NAAMMUUR, (p, pos, st) -> muur(p));
        bij("z9_vlechtje", "roetsj", p -> true, p -> Z9Ritten.roetsj(p, false));
        bij("z9_doornguhsje", "dutje", p -> Z9Dag.na(p, Z9Ids.LAATSTE.get("doorn")), Z9Heg::dutje);
        bij("z9_wolfbed", "soep", p -> Z9Dag.vanaf(p, "z9_ro2_lepel"), Z9Keuken::soep);
        bij("z9_spiegel", "spiegel", p -> Z9Dag.na(p, Z9Ids.LAATSTE.get("blubs")), p -> dagpraat(p, "z9_spiegel", "spiegel", SPIEGEL, "bedjes"));
        bij("z9_grootspraak", "grootspraak", p -> Z9Dag.na(p, Z9Ids.LAATSTE.get("laars")), p -> dagpraat(p, "z9_grootspraak", "grootspraak", GROOTSPRAAK, null));
        bij("z9_optijd", "smoes", p -> Z9Dag.na(p, Z9Ids.LAATSTE.get("toren")), p -> dagpraat(p, "z9_optijd", "smoes", SMOEZEN, null));
        bij("z9_kikkerblub", "kus", p -> Z9Dag.na(p, Z9Ids.LAATSTE.get("kikker")), Z9Kikker::kus);
        bij("z9_hoedenguh", "thee", p -> true, Z9Alice::thee);
        bij("z9_remise", "schaak", p -> Schaak.open(p), Schaak::menu);
        bij("z9_links", "linksom", p -> Z9Dag.vanaf(p, "z9_la1_linksom"), Z9Linksom::start);
        bij("z9_reiger", "koor", p -> Z9Potjes.open(p, Ritme9.KOOR), p -> Z9Potjes.ritme(p, Ritme9.KOOR));
        bij("z9_guhcinderella", "dans", p -> true, p -> Z9Potjes.ritme(p, Ritme9.DANS));
        bij("z9_vlasje", "spin", p -> Z9Potjes.open(p, Ritme9.SPINNEN), p -> Z9Potjes.ritme(p, Ritme9.SPINNEN));
        bij("z9_guhbin", "appel", p -> Z9Dag.vanaf(p, "z9_gu1_bende"), Appels::start);
        bij("z9_repelguhtje", "vuur", p -> Z9Potjes.open(p, Ritme9.VUURDANS), p -> Z9Potjes.ritme(p, Ritme9.VUURDANS));
        bij("z9_repelguhtje", "raad", p -> Z9Dag.na(p, Z9Ids.LAATSTE.get("repel")), Z9Praatjes::raad);
    }

    private static void bij(String npc, String wat, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new java.util.concurrent.CopyOnWriteArrayList<>())
                .add(new QuestMotor.ExtraOptie(Z9Taak.K + "optie." + wat, p -> !Z9Taak.bezig(p) && zichtbaar.test(p), doe));
    }

    /** Today's line of an npc. */
    static void dagpraat(ServerPlayer p, String npc, String pool, int n, @javax.annotation.Nullable String spel) {
        if (spel != null) {
            Z9Dag.gespeeld(p, spel);
        }
        Z9Vraag.vertel(p, Z9Vraag.npc(npc), List.of(Z9Taak.K + pool + "." + Z9Dag.vandaag(pool, n)));
    }

    // ---- guess the wrong name -----------------------------------------------------------------------------------------------------------------

    /** Today's three wrong names (different ones). */
    static int[] namen() {
        RandomSource r = RandomSource.create(Z9Dag.dag() * 7919 + 13);
        int a = r.nextInt(NAMEN), b, c;
        do {
            b = r.nextInt(NAMEN);
        } while (b == a);
        do {
            c = r.nextInt(NAMEN);
        } while (c == a || c == b);
        return new int[] {a, b, c};
    }

    /** Four names, the right one among them: guess wrong. */
    public static void raad(ServerPlayer p) {
        if (Z9Dag.vandaagGedaan(p, "raad")) {
            Z9Vraag.vertel(p, Z9Vraag.npc("z9_repelguhtje"), List.of(Z9Taak.K + "raad.morgen"));
            return;
        }
        int[] n = namen();
        int plek = (int) Math.floorMod(Z9Dag.dag(), 4L);
        List<String> opties = new ArrayList<>();
        for (int i : n) {
            opties.add(Z9Taak.K + "naam." + i);
        }
        opties.add(plek, GOED);
        Z9Vraag.stel(p, Z9Vraag.npc("z9_repelguhtje"), Z9Taak.K + "raad.vraag", new Object[0], opties, k -> {
            if (k == plek || k >= opties.size()) {
                Z9Vraag.vertel(p, "vadsrijk.npc.verteller", List.of(Z9Taak.K + "raad.oeps"));
                return;
            }
            Z9Dag.zetGedaan(p, "raad");
            String naam = opties.get(k);
            List<String> l = muurNamen(p);
            l.remove(naam);
            l.add(0, naam);
            Z9Dag.data(p).putString("namen", String.join(";", l.subList(0, Math.min(l.size(), NAMEN))));
            Z9Dag.gespeeld(p, "raad");
            Z9Taak.geluid(p, SoundEvents.VILLAGER_CELEBRATE, 0.8f, 1.3f);
            Z9Vraag.vertel(p, Z9Vraag.npc("z9_repelguhtje"), List.of(Z9Taak.K + "raad.mis." + Z9Dag.vandaag("mis", 4)));
        });
    }

    static List<String> muurNamen(ServerPlayer p) {
        List<String> l = new ArrayList<>();
        for (String s : Z9Dag.data(p).getStringOr("namen", "").split(";")) {
            if (!s.isEmpty()) {
                l.add(s);
            }
        }
        return l;
    }

    /** The wall with your wrong names. */
    static void muur(ServerPlayer p) {
        List<String> l = muurNamen(p);
        MutableComponent c = Component.empty();
        for (int i = 0; i < Math.min(MUUR, l.size()); i++) {
            c.append(i == 0 ? "" : ", ").append(Component.translatable(l.get(i)));
        }
        Z9Vraag.vertel(p, "vadsrijk.npc.verteller", List.of(Z9Taak.K + (l.isEmpty() ? "muur.leeg" : "muur")), l.size(), c);
    }
}
