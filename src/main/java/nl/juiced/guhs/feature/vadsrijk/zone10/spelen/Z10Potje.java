package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * A game of zone 10 on zone 8's game core ({@link Potje}: countdown, HUD, stopping for any reason, cleaning up). What the core does with a
 * result belongs to the tournament (ribbons, the cup, Uilke), so a game here ends each player with its own result ({@link #af}) and then leaves
 * the core as KLAAR: no ribbons, no xp, no boards of the tournament (SPELEN10 8). Stars 1-3; three times no star on a quest that wants one and
 * somebody of the mountain helps; the melds {@code zone10spel:<spel>:gespeeld} and {@code :ster}; the reward for three stars once.
 */
public abstract class Z10Potje extends Potje {
    public static final String K = "vadsrijk.zone10spelen.";
    /** The soort ids are {@code zone10_<spel>}: the core reads the name at {@code vadsrijk.z8spelen.spel.zone10_<spel>}. */
    public static final String VOOR = "zone10_";

    protected Z10Potje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
    }

    /** The game's word: lorrierace, echospel, kristalstemmen, koekjespers (Z10Ids.SPELEN). */
    public final String spel() {
        return soort.id().substring(VOOR.length());
    }

    /** Started from the quest action (three times no star: help). */
    public boolean verhaal() {
        return verhaal;
    }

    // ---- what a game says about its result ---------------------------------------------------------------------------------------

    /** The result line's argument (points by default, a time for a lower-is-better game). */
    protected Component uitslag(Deelnemer d) {
        return soort.lagerIsBeter() ? Component.literal(Z8SpelKern.tijd(d.score)) : Component.literal(String.valueOf(d.score));
    }

    /** Is there a score at all (a race that never got to the finish has none)? */
    protected boolean heeftScore(Deelnemer d) {
        return d.score > 0;
    }

    /** After the result (stars known, once): the game's own things (cookies, a word from somebody). */
    protected void naAf(Deelnemer d, ServerPlayer p, int sterren) {
    }

    // ---- the end of one player ---------------------------------------------------------------------------------------------------

    /** This player is done: his result (once), then he is out of the core. */
    protected final void af(Deelnemer d) {
        ServerPlayer p = speler(d);
        if (p == null || d.weg || d.klaar) {
            return;
        }
        d.klaar = true;
        try {
            uitslag(d, p);
        } catch (RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger("guhs").error("zone10 spelen: result of {} failed", soort.id(), ex);
        }
        Z8SpelKern.stop(p, Stopreden.KLAAR);
    }

    private void uitslag(Deelnemer d, ServerPlayer p) {
        String spel = spel();
        boolean score = heeftScore(d) && d.invoer;
        int st = score ? sterren(d) : 0;
        if (st == 0 && (verhaal || vraagtSter(p, spel))) {
            if (Z10SpelData.mislukt(p, spel)) {
                st = 1;   // (nobody gets stuck: somebody of the mountain helps the last bit)
                p.sendSystemMessage(Component.translatable(K + "hulp." + spel).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            }
        }
        if (st > 0) {
            Z10SpelData.gelukt(p, spel);
        }
        boolean best = score && Z10SpelData.record(p, spel, d.score, soort.lagerIsBeter());
        Component uit = score ? uitslag(d) : Component.translatable(K + "geenuitslag");
        p.sendSystemMessage(Component.translatable(K + (best ? "uitslag.best" : "uitslag"), Component.translatable(soort.naamKey()), uit, Z8SpelKern.sterren(st))
                .withStyle(st > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        geluid(p, st > 0 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, 0.7f, 1.3f);
        Z10SpelData.zetSterren(p, spel, st);
        NpcApi.meld(p, Z10Ids.MELD_SPEL, spel + ":gespeeld");
        if (st >= 1) {
            NpcApi.meld(p, Z10Ids.MELD_SPEL, spel + ":ster");
        }
        if (st >= 3) {
            Z10Beloning.drieSterren(p, spel);
        }
        naAf(d, p, st);
    }

    /** Is the player on a quest that waits for a star in this game? */
    public static boolean vraagtSter(ServerPlayer p, String spel) {
        String doel = Z10Ids.MELD_SPEL + ":" + spel + ":ster";
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals(doel) && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void eind() {
        for (Deelnemer d : actief()) {
            af(d);
        }
    }

    // (only for the core's own ending, e.g. winVoorTest: never ribbons or tournament boards; our own result first)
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

    // ---- small helpers -------------------------------------------------------------------------------------------------------------

    public static void geluid(ServerPlayer p, SoundEvent s, float volume, float toon) {
        Potje.geluid(p, Holder.direct(s), volume, toon);
    }

    public static void geluid(ServerPlayer p, Holder<SoundEvent> s, float volume, float toon) {
        Potje.geluid(p, s, volume, toon);
    }

    /** Particles only this player sees. */
    public static void vonk(ServerPlayer p, ParticleOptions o, Vec3 v, int n, double spreiding, double snel) {
        try {
            ((ServerLevel) p.level()).sendParticles(p, o, true, true, v.x, v.y, v.z, n, spreiding, spreiding, spreiding, snel);
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }

    public static net.minecraft.network.chat.MutableComponent tekst(String sleutel, Object... args) {
        return Component.translatable(K + sleutel, args);
    }

    /** A line on the action bar of this player. */
    public void zegBalk(Deelnemer d, String sleutel, Object... args) {
        balk(d, tekst(sleutel, args));
    }

    @Nullable
    public ServerPlayer spelerVan(Deelnemer d) {
        return speler(d);
    }
}
