package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * A game of zone 9 on zone 8's game core ({@link Potje}: countdown, HUD, stopping, cleaning up, loan items). What the core does with a result
 * belongs to the tournament (ribbons, the cup, Uilke), so a game here ends with its own result ({@link #af}) and then leaves the core as KLAAR:
 * no ribbons, no xp, no daily cap. Alone, always at once: one player per match, as many matches side by side as you like.
 */
public abstract class Z9Potje extends Potje {
    protected Z9Potje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
    }

    /** Starts one for this player. Null = not now (he is told why). */
    @Nullable
    public static Z9Potje start(ServerPlayer p, SpelSoort s) {
        String nee = Z9Taak.magNiet(p);
        if (nee == null) {
            nee = Z8SpelKern.magNiet(p, s);
        }
        if (nee != null) {
            p.sendOverlayMessage(Component.translatable(nee).withStyle(ChatFormatting.GOLD));
            return null;
        }
        Potje w = Z8SpelKern.nieuw(s, (ServerLevel) p.level(), List.of(p), false);
        if (!(w instanceof Z9Potje z)) {
            return null;
        }
        z.begin();
        return z;
    }

    /** The thirteen-things key ({@code z9spel:<key>:gespeeld}), the story meld ("" = none) and the quest that waits for it. */
    protected abstract String gespeeld();

    protected String verhaal() {
        return "";
    }

    protected String quest() {
        return "";
    }

    /** Good enough for the story? */
    protected boolean gelukt(Deelnemer d) {
        return sterren(d) >= 1;
    }

    /** The story meld already went out during the game. */
    protected boolean alGemeld(Deelnemer d) {
        return false;
    }

    /** The most you can get. */
    protected abstract int maximum();

    /** This player is done: his result (once), then he is out of the core. */
    protected final void af(Deelnemer d) {
        ServerPlayer p = speler(d);
        if (p == null || d.weg || d.klaar) {
            return;
        }
        d.klaar = true;
        boolean ok = gelukt(d);
        if (!ok && !quest().isEmpty() && Questlog.actief(p, quest()) && Z9Dag.mislukt(p, soort.id())) {
            ok = true;
            Z9Taak.zeg(p, "hulp." + soort.id());
        }
        int st = Math.max(sterren(d), ok ? 1 : 0);
        boolean best = d.score > 0 && Z9Dag.record(p, soort.id(), d.score, false);
        Z9Taak.zeg(p, best ? "uitslag.best" : "uitslag", Component.translatable(soort.naamKey()), d.score, maximum(), Z8SpelKern.sterren(st));
        Z9Taak.geluid(p, st > 0 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, 0.7f, 1.3f);
        Z9Dag.gespeeld(p, gespeeld());
        if (ok) {
            Z9Dag.gelukt(p, soort.id());
            if (!verhaal().isEmpty() && !alGemeld(d)) {
                Z9Dag.verhaal(p, verhaal());
            }
        }
        Z8SpelKern.stop(p, Stopreden.KLAAR);
    }

    @Override
    protected void eind() {
        for (Deelnemer d : actief()) {
            af(d);
        }
    }

    // (only for the core's own ending, e.g. a dev command: never ribbons or tournament boards)
    @Override
    protected int lintjes(Deelnemer d, ServerPlayer p, int sterren) {
        return 0;
    }

    @Override
    protected boolean opBord() {
        return false;
    }

    @Override
    protected void meld(Deelnemer d, ServerPlayer p, int sterren) {
    }
}
