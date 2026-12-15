package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape Pijlmaken, level 1-40 (SKILLS.md §15). All by using one item on another:
 * <ul>
 *   <li>mes on a log: a choice (pijlschachten / kortboog / langboog, unstrung): 3 ticks per log;</li>
 *   <li>veer on pijlschacht: gevederde schachten, up to 15 per 2 ticks;</li>
 *   <li>pijlpunt ({@code guhs:gs_<metaal>_pijlpunt}, agent berg) on gevederde schacht: {@code guhs:gs_<metaal>_pijl} (agent gevecht),
 *   up to 15 per 2 ticks;</li>
 *   <li>boogpees ({@code guhs:gs_boogpees}, agent quests) on an unstrung bow: {@code guhs:gs_<hout>_<kortboog|langboog>} (agent gevecht),
 *   3 ticks each, the same XP as carving it again.</li>
 * </ul>
 * Every line keeps going ("make all", a ZWAK action) until the material runs out or you click elsewhere.
 */
public final class GsPijlmaken {
    public static final int SNIJ_TICKS = 3, BUNDEL_TICKS = 2, SPAN_TICKS = 3, BUNDEL = 15;
    public static final String PEES = "guhs:gs_boogpees";

    /** What a knife makes from a log: product, wood, Pijlmaken level, base XP (per log), how many. */
    public enum Snij {
        SCHACHTEN_GEWOON("schachten", GsHout.GEWOON, 1, 5, 15),
        KORTBOOG_GEWOON("kortboog", GsHout.GEWOON, 5, 5, 1),
        LANGBOOG_GEWOON("langboog", GsHout.GEWOON, 10, 10, 1),
        SCHACHTEN_EIKEN("schachten", GsHout.EIKEN, 15, 10, 30),
        KORTBOOG_EIKEN("kortboog", GsHout.EIKEN, 20, 16.5, 1),
        LANGBOOG_EIKEN("langboog", GsHout.EIKEN, 25, 25, 1),
        SCHACHTEN_WILGEN("schachten", GsHout.WILGEN, 30, 15, 45),
        KORTBOOG_WILGEN("kortboog", GsHout.WILGEN, 35, 33.3, 1),
        LANGBOOG_WILGEN("langboog", GsHout.WILGEN, 40, 41.5, 1);

        public final String wat;
        public final GsHout hout;
        public final int level, aantal;
        public final double xp;

        Snij(String wat, GsHout hout, int level, double xp, int aantal) {
            this.wat = wat;
            this.hout = hout;
            this.level = level;
            this.xp = xp;
            this.aantal = aantal;
        }

        public GsEis eis() {
            return new GsEis(GsSkill.PIJLMAKEN, level);
        }

        public Item product() {
            return wat.equals("schachten") ? GsBosItems.PIJLSCHACHT.get() : GsBosItems.ONGESPANNEN.get(hout.id + "_" + wat).get();
        }

        /** The strung bow of agent gevecht ({@code guhs:gs_<hout>_<kortboog|langboog>}); null for shafts. */
        @Nullable
        public String gespannenId() {
            return wat.equals("schachten") ? null : "guhs:gs_" + hout.id + "_" + wat;
        }

        /** The carving that makes this unstrung bow, or null. */
        @Nullable
        public static Snij vanOngespannen(Item i) {
            for (Snij s : values()) {
                if (!s.wat.equals("schachten") && s.product() == i) {
                    return s;
                }
            }
            return null;
        }
    }

    /** Arrows: metal, Pijlmaken level, base XP per 15. */
    public enum Pijl {
        BRONS("brons", 1, 19.5),
        IJZER("ijzer", 15, 37.5),
        STAAL("staal", 30, 75);

        public final String metaal;
        public final int level;
        public final double xpPer15;

        Pijl(String metaal, int level, double xpPer15) {
            this.metaal = metaal;
            this.level = level;
            this.xpPer15 = xpPer15;
        }

        public GsEis eis() {
            return new GsEis(GsSkill.PIJLMAKEN, level);
        }

        public String puntId() {
            return "guhs:gs_" + metaal + "_pijlpunt";
        }

        public String pijlId() {
            return "guhs:gs_" + metaal + "_pijl";
        }

        @Nullable
        public static Pijl vanPunt(Item i) {
            for (Pijl p : values()) {
                Item punt = GsBosItems.item(p.puntId());
                if (punt != null && punt == i) {
                    return p;
                }
            }
            return null;
        }
    }

    /** Feathering: Pijlmaken level and base XP per 15 shafts. */
    public static final int VEER_LEVEL = 1;
    public static final double VEER_XP_PER_15 = 15;

    private GsPijlmaken() {
    }

    /** One batch of a "make all" line: false = nothing could be made (out of material). */
    @FunctionalInterface
    public interface Stap {
        boolean maak(ServerPlayer p);
    }

    /** A "make all" line: a batch every {@code ticks} ticks while {@link Stap#maak} works. */
    public static final class Maak implements GsActie {
        private final GsEis eis;
        private final int ticks;
        private final Stap stap;
        private final String naam;
        private boolean begonnen;

        public Maak(String naam, GsEis eis, int ticks, Stap stap) {
            this.naam = naam;
            this.eis = eis;
            this.ticks = ticks;
            this.stap = stap;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsLoper l = GsTick.loper(p);
            if (!begonnen) {
                if (!eis.heeft(p)) {
                    GsBericht.stuur(p, eis.nietGenoeg());
                    return Stand.KLAAR;
                }
                begonnen = true;
                l.actieBegin = tick;
                l.rolTimer = Math.max(tick + 1, l.rolTimer);
            }
            if (tick < l.rolTimer) {
                return Stand.BEZIG;
            }
            l.rolTimer = tick + ticks;
            p.swing(InteractionHand.MAIN_HAND, true);
            if (!stap.maak(p)) {
                return Stand.KLAAR;
            }
            p.level().playSound(null, p.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.25f, 1.6f);
            return Stand.BEZIG;
        }

        @Override
        public String naam() {
            return "Maak:" + naam;
        }
    }

    /** Use a on b (either order): a Pijlmaken combination? True = handled (an action started, a choice asked, or a message). */
    static boolean combineer(ServerPlayer p, Item a, Item b) {
        Item mes = GsBosItems.MES.get();
        // mes + log: what to carve?
        Item log = a == mes ? b : b == mes ? a : null;
        if (log != null) {
            GsHout h = GsHout.van(log);
            if (h == null) {
                return false;
            }
            List<Component> teksten = new ArrayList<>();
            List<Runnable> keuzes = new ArrayList<>();
            for (Snij s : Snij.values()) {
                if (s.hout != h) {
                    continue;
                }
                teksten.add(Component.translatable("gui.guhs.guhscape.bos.pijl.keuze." + s.wat, s.aantal, s.level));
                keuzes.add(() -> GsTick.vervang(p, snij(s, log)));
            }
            GsBosKlik.vraag(p, teksten, keuzes);
            return true;
        }
        // veer + pijlschacht
        Item veer = GsBosItems.VEER.get(), schacht = GsBosItems.PIJLSCHACHT.get();
        if (GsKoken.paar(a, b, schacht, veer) || GsKoken.paar(a, b, schacht, net.minecraft.world.item.Items.FEATHER)) {
            Item v = a == schacht ? b : a;
            GsTick.vervang(p, new Maak("veren", new GsEis(GsSkill.PIJLMAKEN, VEER_LEVEL), BUNDEL_TICKS, sp -> bundel(sp, schacht, v,
                    GsBosItems.GEVEDERDE_SCHACHT.get(), VEER_XP_PER_15, "gui.guhs.guhscape.bos.pijl.veren")));
            return true;
        }
        // pijlpunt + gevederde schacht
        Item gevederd = GsBosItems.GEVEDERDE_SCHACHT.get();
        Item punt = a == gevederd ? b : b == gevederd ? a : null;
        Pijl soort = punt == null ? null : Pijl.vanPunt(punt);
        if (soort != null) {
            Item pijl = GsBosItems.item(soort.pijlId());
            if (pijl == null) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.later");
                return true;
            }
            GsTick.vervang(p, new Maak("pijl_" + soort.metaal, soort.eis(), BUNDEL_TICKS,
                    sp -> bundel(sp, gevederd, punt, pijl, soort.xpPer15, "gui.guhs.guhscape.bos.pijl.punten")));
            return true;
        }
        // boogpees + ongespannen boog
        Item pees = GsBosItems.item(PEES);
        Item ongespannen = pees == null ? null : a == pees ? b : b == pees ? a : null;
        Snij boog = ongespannen == null ? null : Snij.vanOngespannen(ongespannen);
        if (boog != null) {
            Item af = GsBosItems.item(boog.gespannenId());
            if (af == null) {
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.later");
                return true;
            }
            GsTick.vervang(p, new Maak("span_" + boog.name().toLowerCase(), boog.eis(), SPAN_TICKS, sp -> {
                if (GsInventaris.aantal(sp, pees) <= 0 || GsInventaris.aantal(sp, ongespannen) <= 0) {
                    return false;
                }
                GsInventaris.verwijder(sp, pees, 1);
                GsInventaris.verwijder(sp, ongespannen, 1);
                GsInventaris.voegToe(sp, new ItemStack(af));
                GsBericht.stuur(sp, Component.translatable("gui.guhs.guhscape.bos.pijl.gespannen", GsBosItems.naam(af)));
                GsSkills.geefXp(sp, GsSkill.PIJLMAKEN, boog.xp);
                return true;
            }));
            return true;
        }
        return false;
    }

    /** Carving one kind from logs of one kind until the logs are gone. */
    static Maak snij(Snij s, Item log) {
        return new Maak("snij_" + s.name().toLowerCase(), s.eis(), SNIJ_TICKS, sp -> {
            if (GsInventaris.aantal(sp, GsBosItems.MES.get()) <= 0 || GsInventaris.aantal(sp, log) <= 0) {
                return false;
            }
            ItemStack uit = new ItemStack(s.product(), s.aantal);
            GsInventaris.verwijder(sp, log, 1);
            if (!GsInventaris.voegToe(sp, uit)) {
                GsInventaris.voegToe(sp, new ItemStack(log));
                return false;
            }
            GsBericht.stuur(sp, Component.translatable("gui.guhs.guhscape.bos.pijl.gesneden." + s.wat, s.aantal));
            GsSkills.geefXp(sp, GsSkill.PIJLMAKEN, s.xp);
            return true;
        });
    }

    /** Up to 15 of a + 15 of b into 15 of uit (both stackable); XP per 15, pro rata. */
    static boolean bundel(ServerPlayer p, Item a, Item b, Item uit, double xpPer15, String bericht) {
        int n = Math.min(BUNDEL, Math.min(GsInventaris.aantal(p, a), GsInventaris.aantal(p, b)));
        if (n <= 0) {
            return false;
        }
        ItemStack st = new ItemStack(uit, n);
        if (!GsInventaris.pastErin(p, st)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.inventaris_vol");
            return false;
        }
        GsInventaris.verwijder(p, a, n);
        GsInventaris.verwijder(p, b, n);
        GsInventaris.voegToe(p, st);
        GsBericht.stuur(p, Component.translatable(bericht, n));
        GsSkills.geefXp(p, GsSkill.PIJLMAKEN, xpPer15 * n / BUNDEL);
        return true;
    }
}
