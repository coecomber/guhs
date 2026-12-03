package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.koek;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10Potje;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;

/**
 * Zone 10, De Koekjespers (SPELEN10 8.4; quest {@code zone10_gp2_koekjespers} of Maarschalk Drukduim, after the raid): a belt brings dough to the
 * smallest press. Click at the right moment (the bar on your screen: the green bit; the dough under the press): perfect = a heart-shaped cookie,
 * too early = a pancake ("Plat. Ook. Lekker."), too late = a cookie with a thumb print ("Mijn. Handtekening."). It gets faster. 60 seconds; stars
 * on the perfect cookies. Afterwards a tray (or three) of cookies for De Vluchthoek ({@link KoekjesBak}). Together: two belts, two players,
 * Drukduim presses in turn ("Jij. Nu. Jij. Nu.").
 */
public final class Koekjespers extends Z10Potje {
    public static final int MAX = 2, DUUR = 20 * 60;
    /** Ticks off the moment: perfect within, early or late within {@link #RAAK}, else the click hits nothing. */
    public static final double PERFECT = 2.0, RAAK = 9;
    /** Where the dough starts and leaves (blocks along the belt from the press). */
    public static final double BEGIN = -8, EIND = 4;

    public enum Soort {
        DEEG, HART, PANNENKOEK, DUIM
    }

    static final class Deeg {
        @Nullable
        SpelProp prop;
        double x;
        final double v;
        Soort soort = Soort.DEEG;

        Deeg(double v) {
            this.v = v;
            this.x = BEGIN;
        }
    }

    /** One belt and its baker. */
    public static final class Band {
        Vec3 pers = Vec3.ZERO;
        @Nullable
        SpelProp persProp, bandProp;
        final List<Deeg> deeg = new ArrayList<>();
        int volgende, geteld, hart, plat, duim, mis, druk;
        long laatsteKlik = -10;
    }

    Koekjespers(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
    }

    public static SpelSoort soort() {
        return new SpelSoort(VOOR + "koekjespers", Koekjespers::new, MAX, Koekjespers::pers, 14, Koekjespers::naast, new int[] {7, 13, 20}, false, 100, 40, 0);
    }

    /** The middle of the first press (anchor zone10_koekjespers, on the kade). */
    public static Vec3 pers() {
        return Z10SpelPlek.eerste("zone10_koekjespers", "zone10_pers_kade");
    }

    static Vec3 naast() {
        return pers().add(0, 0, 3.5);
    }

    public Band band(Deelnemer d) {
        if (!(d.staat instanceof Band)) {
            d.staat = new Band();
        }
        return (Band) d.staat;
    }

    /** The speed of dough number n (blocks per tick) and the gap before the next one (ticks). */
    static double snelheid(int n) {
        return Math.min(0.30, 0.11 + n * 0.008);
    }

    static int tussen(int n) {
        return Math.max(26, 64 - n * 2);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Band b = band(d);
        b.pers = pers().add(0, 0, -4.0 * d.baan);
        b.volgende = 20 + (d.baan == 1 ? tussen(0) / 2 : 0);
        b.persProp = maak(SpelProp.nieuw(level, b.pers.add(0, 0.9, 0), 0, "vr_zone10_spel_pers", "textures/vadsrijk/zone10spelen/pers.png", "", 1f));
        if (b.persProp != null) {
            b.persProp.maat(1.4f);
            b.persProp.naam = "pers";
        }
        b.bandProp = maak(SpelProp.nieuw(level, b.pers.add(-2, 0.7, 0), 90, "vr_zone10_spel_band", "textures/vadsrijk/zone10spelen/band.png", "", 1f));
        naar(d, p, b.pers.add(0, 0, 2.5), 180, 25);
        p.sendSystemMessage(tekst("koek.uitleg").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected void tik(int t) {
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p != null) {
                tik(d, p, band(d));
            }
        }
    }

    private void tik(Deelnemer d, ServerPlayer p, Band b) {
        if (--b.volgende <= 0) {
            Deeg g = new Deeg(snelheid(b.geteld));
            b.volgende = tussen(b.geteld);
            b.geteld++;
            g.prop = maak(SpelProp.nieuw(level, plek(b, g), 0, "vr_zone10_spel_deeg", "textures/vadsrijk/zone10spelen/deeg.png", "", 1f));
            b.deeg.add(g);
            if (deelnemers().size() > 1) {
                balk(d, tekst("koek.jijnu").withStyle(ChatFormatting.GOLD));
            }
        }
        for (Deeg g : new ArrayList<>(b.deeg)) {
            g.x += g.v;
            if (g.prop != null) {
                g.prop.zet(plek(b, g), false);
            }
            if (g.soort == Soort.DEEG && g.x / g.v > RAAK + 1) {
                g.soort = Soort.PANNENKOEK;   // (it slides past: no cookie, it falls off at the end)
                b.mis++;
                balk(d, tekst("koek.mis").withStyle(ChatFormatting.GRAY));
                if (g.prop != null) {
                    g.prop.textuur("textures/vadsrijk/zone10spelen/deeg_grauw.png");
                }
            }
            if (g.x >= EIND) {
                weg(g.prop);
                b.deeg.remove(g);
            }
        }
        if (b.druk > 0) {
            b.druk--;
        }
        if (level.getGameTime() % 2 == 0) {
            balk(d, balkje(b));
        }
    }

    private static Vec3 plek(Band b, Deeg g) {
        return b.pers.add(g.x, 0.75, 0);
    }

    /** The dough nearest the press that is still dough, and its time off the moment (ticks: - early, + late). */
    @Nullable
    Deeg dichtst(Band b) {
        Deeg best = null;
        for (Deeg g : b.deeg) {
            if (g.soort == Soort.DEEG && (best == null || Math.abs(g.x) < Math.abs(best.x))) {
                best = g;
            }
        }
        return best;
    }

    /** The timing bar: 15 cells of 2 ticks, the green middle, the dough as a marker. */
    Component balkje(Band b) {
        Deeg g = dichtst(b);
        int plek = g == null ? 99 : (int) Math.round(g.x / g.v / 2);
        MutableComponent c = Component.literal("");
        for (int i = -7; i <= 7; i++) {
            boolean groen = Math.abs(i) <= 1;
            c.append(Component.literal(i == plek ? "▼" : "▬").withStyle(i == plek ? ChatFormatting.YELLOW : groen ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        return c;
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        druk(d, p, latentie(p));
    }

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        druk(d, p, latentie(p));
    }

    static double latentie(ServerPlayer p) {
        try {
            return p.connection == null ? 0 : Math.min(4, p.connection.latency() / 50.0);
        } catch (RuntimeException ex) {
            return 0;
        }
    }

    /** The press comes down now ({@code laat}: ticks the click is older than now, the ping). Tests call it too. */
    @Nullable
    public Soort druk(Deelnemer d, ServerPlayer p, double laat) {
        Band b = band(d);
        if (tikken() - b.laatsteKlik < 3) {
            return null;   // (one press, not two from one click)
        }
        b.laatsteKlik = tikken();
        d.invoer = true;
        b.druk = 6;
        if (b.persProp != null) {
            b.persProp.anim(b.persProp.anim().equals("1:druk") ? "1:druk2" : "1:druk");
        }
        geluid(p, SoundEvents.PISTON_EXTEND, 0.7f, 1.3f);
        Deeg g = dichtst(b);
        double dt = g == null ? 99 : g.x / g.v - laat;
        if (g == null || Math.abs(dt) > RAAK) {
            balk(d, tekst("koek.lucht").withStyle(ChatFormatting.GRAY));
            return null;
        }
        if (Math.abs(dt) <= PERFECT) {
            g.soort = Soort.HART;
            b.hart++;
            d.score = b.hart;
            geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
            vonk(p, ParticleTypes.HEART, plek(b, g).add(0, 0.4, 0), 1, 0.1, 0);
            balk(d, tekst(b.hart % 5 == 0 ? "koek.hart5" : "koek.hart").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (dt < 0) {
            g.soort = Soort.PANNENKOEK;
            b.plat++;
            geluid(p, SoundEvents.SLIME_SQUISH, 0.7f, 1.1f);
            balk(d, tekst("koek.plat").withStyle(ChatFormatting.GOLD));
        } else {
            g.soort = Soort.DUIM;
            b.duim++;
            geluid(p, SoundEvents.WOOL_PLACE, 0.8f, 0.8f);
            balk(d, tekst("koek.duim").withStyle(ChatFormatting.GOLD));
        }
        if (g.prop != null) {
            String m = switch (g.soort) {
                case HART -> "koekje";
                case PANNENKOEK -> "pannenkoek";
                default -> "duimkoekje";
            };
            weg(g.prop);
            g.prop = maak(SpelProp.nieuw(level, plek(b, g), 0, "vr_zone10_spel_" + m, "textures/vadsrijk/zone10spelen/" + m + ".png", "", 1f));
        }
        return g.soort;
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Band b = band(d);
        regel(tag, tekst("koek.hud", b.hart, b.plat, b.duim).withStyle(ChatFormatting.WHITE));
    }

    @Override
    protected Component uitslag(Deelnemer d) {
        Band b = band(d);
        return tekst("koek.uitslag", b.hart, b.plat, b.duim);
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden r) {
        Band b = band(d);
        for (Deeg g : b.deeg) {
            weg(g.prop);
        }
        b.deeg.clear();
        weg(b.persProp);
        weg(b.bandProp);
    }

    /** How many trays a match gives: one per eight hearts, at least one with any heart, at most three. */
    public static int bakken(int hart) {
        return hart <= 0 ? 0 : Math.min(3, 1 + hart / 8);
    }

    @Override
    protected void naAf(Deelnemer d, ServerPlayer p, int sterren) {
        int n = bakken(band(d).hart);
        if (n > 0) {
            Questlog.geef(p, new ItemStack(Z10SpelenRegistry.KOEKJESBAK.get(), n));
            p.sendSystemMessage(tekst("koek.bakken", n).withStyle(ChatFormatting.YELLOW));
        } else {
            p.sendSystemMessage(tekst("koek.geenbak").withStyle(ChatFormatting.GRAY));
        }
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    /** (tests) ticks until the nearest dough is under the press (negative: it went by), or 99. */
    public double moment(Deelnemer d) {
        Deeg g = dichtst(band(d));
        return g == null ? 99 : -g.x / g.v;
    }

    public int harten(Deelnemer d) {
        return band(d).hart;
    }
}
