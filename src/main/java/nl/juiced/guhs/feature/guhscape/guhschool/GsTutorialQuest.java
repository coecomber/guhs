package nl.juiced.guhs.feature.guhscape.guhschool;

import static nl.juiced.guhs.feature.guhscape.guhschool.GsTT.T;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.quest.GsQuest;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestBeloning;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestStatus;
import nl.juiced.guhs.feature.guhscape.quest.GsQuests;

/**
 * "De Guhschool" in the quest system: 0 quest points, its own group "Guhschool" at the top of the list while you are on the island
 * (and green once you took the boat; a skipped school is hidden). The journal lists the stations (done ones struck through) and the
 * steps of the current one; the tracker shows "Station n/19: name", the current station's tick list, and points at the guide until
 * you talked to it, then at the first open step's target.
 */
final class GsTutorialQuest extends GsQuest {
    GsTutorialQuest() {
        super(GsTutorial.ID, 0);
    }

    @Override
    public Component naam() {
        return T("naam", "De Guhschool");
    }

    @Override
    public Component groep() {
        return T("groep", "Guhschool");
    }

    @Override
    public List<GsQuestBeloning> beloningen() {
        return List.of(GsQuestBeloning.regel(T("beloning", "Je startspullen (Schipper Roeisnor vult aan wat je mist)")),
                GsQuestBeloning.regel(T("beloning2", "Een bootreis naar Knabbelstede")));
    }

    @Override
    public boolean inLijst(ServerPlayer p) {
        GsQuestStatus s = GsQuests.status(p, id);
        if (s == GsQuestStatus.KLAAR) {
            return true;
        }
        return GsGuhschoolStaat.van(p).staat == GsGuhschoolStaat.BEZIG && !GsTutorial.overgeslagen(p);
    }

    @Override
    public List<Regel> dagboek(ServerPlayer p) {
        List<Regel> uit = new ArrayList<>();
        GsQuestStatus s = GsQuests.status(p, id);
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            uit.add(Regel.van(T("dagboek.start", "Welkom op de Guhschool! Praat met Juf Wijsvinger op het schoolplein om de rondleiding te beginnen.")));
            return uit;
        }
        int nu = s == GsQuestStatus.KLAAR ? Integer.MAX_VALUE : GsTutorial.nu(p);
        List<GsTutorial.Station> st = GsTutorial.stations();
        for (int i = 0; i < st.size() && i + 1 <= nu; i++) {
            GsTutorial.Station x = st.get(i);
            boolean af = i + 1 < nu;
            uit.add(new Regel(T("dagboek.station", "%s: %s", x.naam(), Component.translatable(GsGidsen.naamSleutel(x.gids()))), af));
            if (!af) {
                for (GsTutorial.Stap stap : x.stappen()) {
                    uit.add(new Regel(Component.literal("  ").append(stap.tekst()), GsTutorial.gedaan(p, stap)));
                }
            }
        }
        if (s == GsQuestStatus.KLAAR) {
            uit.add(Regel.van(T("dagboek.klaar", "Je bent van school af! Schipper Roeisnor heeft je naar Knabbelstede geroeid.")));
            uit.add(Regel.van(GsQuests.VOLTOOID));
        }
        return uit;
    }

    @Override
    public Tracker tracker(ServerPlayer p) {
        GsQuestStatus s = GsQuests.status(p, id);
        if (s == GsQuestStatus.KLAAR) {
            return null;
        }
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            return new Tracker(T("trk.start", "Praat met Juf Wijsvinger."), List.of(), GsTutorial.gids(p, "juf_wijsvinger"));
        }
        int n = GsTutorial.nu(p);
        GsTutorial.Station x = GsTutorial.station(n);
        if (x == null) {
            return null;
        }
        List<Vink> lijst = new ArrayList<>();
        GsTutorial.Stap open = null;
        for (GsTutorial.Stap stap : x.stappen()) {
            boolean af = GsTutorial.gedaan(p, stap);
            lijst.add(new Vink(stap.tekst(), af));
            if (!af && open == null) {
                open = stap;
            }
        }
        Doel doel;
        if (open == null || open == x.stappen().get(0) || open.doel() == null) {
            doel = GsTutorial.gids(p, x.gids());
        } else {
            doel = open.doel().apply(p);
        }
        Component kop = T("trk.station", "Station %s/%s: %s", n, GsTutorial.stations().size(), x.naam());
        return new Tracker(kop, lijst, doel);
    }
}
