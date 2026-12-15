package nl.juiced.guhs.feature.guhscape.quest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * A quest that is just a row of steps (for the Guhschool tutorial and other simple quests): step n has a journal/tracker text and
 * a target. The journal shows every step up to the current one (earlier ones struck through); the tracker shows the current one.
 * Drive it with {@link GsQuests#start}, {@link GsQuests#zetStap} and {@link GsQuests#klaar}.
 * <pre>
 * GsQuests.registreer(new GsStappenQuest("guhschool", 0, naam)
 *         .voorStart(T("guhschool.start", "Praat met Juf Wijsvinger."))
 *         .stap(T("guhschool.1", "Loop naar het hekje."), p -> GsQuest.Doel.op(hekje))
 *         .stap(T("guhschool.2", "Praat met Opa Zakkenvol."), p -> GsQuest.Doel.op(opa))
 *         .klaarTekst(T("guhschool.klaar", "Je bent van school af!")));
 * </pre>
 */
public class GsStappenQuest extends GsQuest {
    private final Component naam;
    private final List<Component> stappen = new ArrayList<>();
    private final List<Function<ServerPlayer, Doel>> doelen = new ArrayList<>();
    private final List<GsQuestEis> eisen = new ArrayList<>();
    private final List<GsQuestBeloning> beloningen = new ArrayList<>();
    private Component voorStart = Component.empty();
    private Component klaarTekst = Component.empty();
    @Nullable
    private Function<ServerPlayer, Doel> startDoel;
    private Component groep = GsQT.T("groep.knabbelstede", "Knabbelstede");

    public GsStappenQuest(String id, int questPunten, Component naam) {
        super(id, questPunten);
        this.naam = naam;
    }

    /** Step 1, 2, ... in the order added; {@code doel} may return null (no arrow). */
    public GsStappenQuest stap(Component tekst, @Nullable Function<ServerPlayer, Doel> doel) {
        stappen.add(tekst);
        doelen.add(doel == null ? p -> null : doel);
        return this;
    }

    public GsStappenQuest voorStart(Component tekst) {
        this.voorStart = tekst;
        return this;
    }

    public GsStappenQuest voorStart(Component tekst, Function<ServerPlayer, Doel> doel) {
        this.voorStart = tekst;
        this.startDoel = doel;
        return this;
    }

    public GsStappenQuest klaarTekst(Component tekst) {
        this.klaarTekst = tekst;
        return this;
    }

    public GsStappenQuest eis(GsQuestEis e) {
        eisen.add(e);
        return this;
    }

    public GsStappenQuest beloning(GsQuestBeloning b) {
        beloningen.add(b);
        return this;
    }

    public GsStappenQuest groep(Component g) {
        this.groep = g;
        return this;
    }

    @Override
    public Component naam() {
        return naam;
    }

    @Override
    public Component groep() {
        return groep;
    }

    @Override
    public List<GsQuestEis> eisen() {
        return eisen;
    }

    @Override
    public List<GsQuestBeloning> beloningen() {
        return beloningen;
    }

    @Override
    public List<Regel> dagboek(ServerPlayer p) {
        List<Regel> uit = new ArrayList<>();
        GsQuestStatus s = GsQuests.status(p, id);
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            uit.add(Regel.van(voorStart));
            return uit;
        }
        int nu = GsQuests.stap(p, id);
        for (int i = 1; i <= stappen.size() && (s == GsQuestStatus.KLAAR || i <= nu); i++) {
            uit.add(new Regel(stappen.get(i - 1), s == GsQuestStatus.KLAAR || i < nu));
        }
        if (s == GsQuestStatus.KLAAR) {
            uit.add(Regel.van(klaarTekst));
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
            return new Tracker(voorStart, List.of(), startDoel == null ? null : startDoel.apply(p));
        }
        int nu = Math.max(1, Math.min(stappen.size(), GsQuests.stap(p, id)));
        if (stappen.isEmpty()) {
            return null;
        }
        return new Tracker(stappen.get(nu - 1), List.of(), doelen.get(nu - 1).apply(p));
    }
}
