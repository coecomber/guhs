package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * A game of zone 11 on zone 8's game core ({@link Potje}: countdown, HUD, stopping for any reason, cleaning up), the way zone 10 does it: each
 * player ends with this zone's own result ({@link #af}) and then leaves the core as KLAAR (no ribbons, no xp, no tournament boards; SPELEN11 8:
 * games give no fighting power). Stars 1-3; three times no star on a quest that wants one and somebody of the Keizerrijk helps; the melds
 * {@code zone11spel:<spel>:gespeeld} and {@code :ster}; the story melds of the game ({@link #verhaal(Deelnemer, ServerPlayer, int)}); the
 * reward for three stars once. Every thing of a match is seen only by its players (per-player world).
 */
public abstract class Z11Potje extends Potje {
    public static final String K = "vadsrijk.zone11spelen.";
    /** The soort ids are {@code zone11_<spel>}: the core reads the name at {@code vadsrijk.z8spelen.spel.zone11_<spel>}. */
    public static final String VOOR = "zone11_";
    /** The story meld a quest waits for per game (VERHAAL11 hq04, hq06, hq10, hq12). */
    public static final Map<String, String> VERHAALMELD = Map.of("geefronde", "geefronde", "leidingpuzzel", "leidingpuzzel", "stempelspel", "loket",
            "posterplakken", "posters");

    /** Which station / square ("" for the games with one spot). */
    public final String plek;

    protected Z11Potje(SpelSoort soort, ServerLevel level, long seed, String plek) {
        super(soort, level, seed);
        this.plek = plek;
    }

    /** The game's word: geefronde, leidingpuzzel, stempelspel, posterplakken (Z11Ids.SPELEN). */
    public final String spel() {
        return soort.id().substring(VOOR.length());
    }

    /** Started from the quest action (three times no star: help). */
    public boolean verhaal() {
        return verhaal;
    }

    // ---- what a game says about its result -------------------------------------------------------------------------------------------

    /** The result line's argument (points by default, a time for a lower-is-better game). */
    protected Component uitslag(Deelnemer d) {
        return soort.lagerIsBeter() ? Component.literal(Z8SpelKern.tijd(d.score)) : Component.literal(String.valueOf(d.score));
    }

    /** Is there a score at all (a puzzle never solved, a square never finished has none)? */
    protected boolean heeftScore(Deelnemer d) {
        return d.score > 0;
    }

    /** After the result (stars known, once): the story melds of this game and its own things. */
    protected void verhaal(Deelnemer d, ServerPlayer p, int sterren) {
    }

    // ---- the end of one player -------------------------------------------------------------------------------------------------------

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
            org.slf4j.LoggerFactory.getLogger("guhs").error("zone11 spelen: result of {} failed", soort.id(), ex);
        }
        Z8SpelKern.stop(p, Stopreden.KLAAR);
    }

    private void uitslag(Deelnemer d, ServerPlayer p) {
        String spel = spel();
        boolean score = heeftScore(d) && d.invoer;
        int st = score ? sterren(d) : 0;
        if (st == 0 && d.invoer && (verhaal || vraagtSter(p, spel))) {
            if (Z11SpelData.mislukt(p, spel)) {
                st = 1;   // (nobody gets stuck: somebody of the Keizerrijk helps the last bit)
                p.sendSystemMessage(Component.translatable(K + "hulp." + spel).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            }
        }
        if (st > 0) {
            Z11SpelData.gelukt(p, spel);
        }
        boolean best = score && Z11SpelData.record(p, spel, d.score, soort.lagerIsBeter());
        Component uit = score ? uitslag(d) : Component.translatable(K + "geenuitslag");
        p.sendSystemMessage(Component.translatable(K + (best ? "uitslag.best" : "uitslag"), Component.translatable(soort.naamKey()), uit, Z8SpelKern.sterren(st))
                .withStyle(st > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        geluid(p, st > 0 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, 0.7f, 1.3f);
        Z11SpelData.zetSterren(p, spel, st);
        NpcApi.meld(p, Z11Ids.MELD_SPEL, spel + ":gespeeld");
        if (st >= 1) {
            NpcApi.meld(p, Z11Ids.MELD_SPEL, spel + ":ster");
        }
        if (st >= 3) {
            Z11Beloning.drieSterren(p, spel);
        }
        verhaal(d, p, st);
    }

    /** Is the player on a quest that waits for this game (a star, or the game's story meld)? */
    public static boolean vraagtSter(ServerPlayer p, String spel) {
        String ster = Z11Ids.MELD_SPEL + ":" + spel + ":ster", meld = Z11Ids.MELD + ":" + VERHAALMELD.getOrDefault(spel, spel);
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                String doel = q.doelen().get(i).doel();
                if ((doel.equals(ster) || doel.equals(meld)) && !Questlog.doelKlaar(p, q, i)) {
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

    /** Everyone still in gets his result now. */
    protected void allesAf() {
        for (Deelnemer d : java.util.List.copyOf(actief())) {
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

    // ---- things of the match: only its players see them ------------------------------------------------------------------------------

    /** Is this player in this match? */
    public boolean doetMee(ServerPlayer p) {
        return deelnemer(p) != null;
    }

    /** A prop of this match that only its players see (null when the world refused it). */
    @Nullable
    protected SpelProp prop(Vec3 waar, float yaw, String model, String textuur, float maat) {
        SpelProp s = SpelProp.nieuw(level, waar, yaw, model, "textures/vadsrijk/zone11spelen/" + textuur + ".png", "", 1f);
        if (s == null) {
            return null;
        }
        s.ziet = this::doetMee;
        s = maak(s);
        if (s != null) {
            s.maat(maat);
        }
        return s;
    }

    public static void textuur(@Nullable SpelProp s, String textuur) {
        if (s != null) {
            String t = "textures/vadsrijk/zone11spelen/" + textuur + ".png";
            if (!t.equals(s.textuur())) {
                s.textuur(t);
            }
        }
    }

    /** A name over a prop (its label: what a table wants, what a stamp says, what a form says). */
    public static void label(@Nullable SpelProp s, @Nullable Component c) {
        if (s == null) {
            return;
        }
        if (c == null) {
            s.setCustomNameVisible(false);
            s.setCustomName(null);
        } else {
            s.setCustomName(c);
            s.setCustomNameVisible(true);
        }
    }

    // ---- small helpers -----------------------------------------------------------------------------------------------------------------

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

    public static MutableComponent tekst(String sleutel, Object... args) {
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

    /** The yaw (degrees) of something at {@code van} that faces {@code naar}. */
    public static float yaw(Vec3 van, Vec3 naar) {
        return (float) Math.toDegrees(Math.atan2(-(naar.x - van.x), naar.z - van.z));
    }
}
