package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.klassen.schot.Schoten;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * Shooting apples with the band's loan bow: six arrows, six apples. The first two are the one on Broeder Tukje's head (he sleeps, he notices
 * nothing; hitting it is {@code z9:appelschot}), the other four swing in front of the targets. Hold = draw, let go = shoot.
 */
public final class Appels extends Z9Potje {
    public static final int PIJLEN = 6, VOL = 20, HERLAAD = 18;
    /** The apple on his head: this high above his feet; how near an arrow has to pass. */
    public static final double APPEL_HOOG = 2.05, RAAK_TUKJE = 0.55, RAAK = 0.6;
    private static final double SNEL = 3.0, ZWAARTE = 0.035;

    static final class Baan {
        int pijl, raak, wacht;
        boolean vliegt, gemeld;
        @Nullable
        SpelProp appel;
        @Nullable
        Schoten.Schot schot;
    }

    private Appels(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
    }

    public static SpelSoort soort() {
        return new SpelSoort("z9_appel", Appels::new, 1, () -> Z9Plek.nodig("z9_04_appelschot"), 9, () -> Z9Plek.nodig("z9_04_appelschot"), new int[] {1, 3, 5}, false,
                20, PIJLEN, 1);
    }

    public static boolean start(ServerPlayer p) {
        if (!Z9Dag.vanaf(p, "z9_gu1_bende")) {
            Z9Taak.balk(p, "appel.nog");
            return false;
        }
        return Z9Potje.start(p, soort()) != null;
    }

    static Baan baan(Deelnemer d) {
        if (!(d.staat instanceof Baan)) {
            d.staat = new Baan();
        }
        return (Baan) d.staat;
    }

    /** Where the apple of this arrow is at a time (ticks). */
    public static Vec3 appel(int pijl, double t) {
        if (pijl < 2) {
            return Z9Plek.nodig("z9_04_tukje").add(0, APPEL_HOOG, 0);
        }
        return Z9Plek.nodig("z9_04_schijf_" + (pijl - 1)).add(0.7 * Math.sin(t / 15.0 + pijl), 1.5, -1.2);
    }

    /** How near a flight from a to b passes a point. */
    static double langs(Vec3 a, Vec3 b, Vec3 m) {
        Vec3 d = b.subtract(a);
        double l = d.lengthSqr(), f = l < 1e-9 ? 0 : Math.max(0, Math.min(1, m.subtract(a).dot(d) / l));
        return a.add(d.scale(f)).distanceTo(m);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        naar(d, p, Z9Plek.nodig("z9_04_appelschot"), 180, 0);
        Z9Taak.zeg(p, "appel.uitleg", PIJLEN);
        return leen(d, p, Z9SpelenRegistry.BOOG.get());
    }

    @Override
    protected int duur() {
        return 20 * 90;
    }

    @Override
    protected void tik(int t) {
        for (Deelnemer d : actief()) {
            Baan b = baan(d);
            ServerPlayer p = speler(d);
            if (b.wacht > 0 && --b.wacht == 0) {
                b.pijl++;
                weg(b.appel);
                b.appel = null;
                if (b.pijl >= PIJLEN) {
                    af(d);
                    continue;
                }
            }
            if (p == null) {
                continue;
            }
            if (b.pijl >= 2 && b.appel == null && b.wacht == 0) {
                SpelProp x = SpelProp.nieuw(level, appel(b.pijl, t), 0, "vr_z8_spel_appel", "textures/vadsrijk/z8spelen/appel.png", "", 0.7f);
                if (x != null) {
                    x.ziet = y -> y == p;
                }
                b.appel = maak(x);
            }
            if (b.appel != null) {
                Vec3 w = appel(b.pijl, t);
                b.appel.setPos(w.x, w.y, w.z);
            }
            if (t % 5 == 0 && b.wacht == 0) {
                Z9Taak.vonk(p, ParticleTypes.HAPPY_VILLAGER, appel(b.pijl, t).add(0, 0.5, 0), 1, 0.15, 0);
            }
            if (t % 20 == 0) {
                leen(d, p, Z9SpelenRegistry.BOOG.get());
            }
        }
    }

    @Override
    protected void losgelaten(Deelnemer d, ServerPlayer p, LeenItem item, int ticks) {
        Baan b = baan(d);
        if (b.vliegt || b.wacht > 0 || b.pijl >= PIJLEN || ticks < 4) {
            return;
        }
        if (p.position().distanceTo(Z9Plek.nodig("z9_04_appelschot")) > 3.5) {
            Z9Taak.balk(p, "appel.streep");
            return;
        }
        schiet(d, p, p.getEyePosition().add(0, -0.1, 0), p.getLookAngle(), Math.min(1, ticks / (double) VOL));
    }

    private void schiet(Deelnemer d, ServerPlayer p, Vec3 van, Vec3 richting, double kracht) {
        Baan b = baan(d);
        b.vliegt = true;
        Schoten.Schot s = Schoten.vuur(level, p.getUUID(), van, richting.scale(0.8 + (SNEL - 0.8) * kracht));
        b.schot = s;
        s.spel = true;
        s.zwaartekracht = ZWAARTE;
        s.maxLeeftijd = 50;
        s.doelen = java.util.List::of;
        boolean[] geteld = {false};
        s.spoor = (sl, a, c, leeftijd) -> {
            if (!geteld[0] && raak(d, a, c)) {
                geteld[0] = true;
                tel(d, true);
                s.stop();
            }
            Z9Taak.vonk(p, ParticleTypes.CRIT, c, 1, 0, 0);
        };
        s.opEinde = (x, waar, blok) -> {
            if (!geteld[0]) {
                geteld[0] = true;
                tel(d, false);
            }
        };
        Schoten.metBeeld(s, "minecraft:arrow", 0.7f, true);
        level.playSound(null, van.x, van.y, van.z, SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.6f, 1f);
    }

    /** Does a flight from a to c hit the apple of this moment? */
    boolean raak(Deelnemer d, Vec3 a, Vec3 c) {
        int k = baan(d).pijl;
        return k < PIJLEN && langs(a, c, appel(k, tikken())) <= (k < 2 ? RAAK_TUKJE : RAAK);
    }

    void tel(Deelnemer d, boolean raak) {
        if (fase() != Fase.BEZIG || d.weg) {
            return;
        }
        Baan b = baan(d);
        ServerPlayer p = speler(d);
        boolean tukje = b.pijl < 2;
        b.vliegt = false;
        b.schot = null;
        b.wacht = HERLAAD;
        if (raak) {
            b.raak++;
            d.score = b.raak;
        }
        if (p == null) {
            return;
        }
        Z9Taak.balk(p, raak ? tukje ? "appel.tukje" : "appel.raak" : "appel.mis");
        geluid(p, raak ? SoundEvents.NOTE_BLOCK_BELL : SoundEvents.NOTE_BLOCK_BASS, 0.9f, raak ? 1.4f : 0.6f);
        if (raak) {
            Z9Taak.vonk(p, ParticleTypes.CHERRY_LEAVES, appel(b.pijl, tikken()), 12, 0.3, 0.05);
            if (tukje && !b.gemeld) {
                b.gemeld = true;
                Z9Dag.verhaal(p, "appelschot");
            }
        }
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Baan b = baan(d);
        regel(tag, Component.translatable(Z9Taak.K + (b.pijl < 2 ? "appel.hud.tukje" : "appel.hud"), Math.min(PIJLEN, b.pijl + 1), PIJLEN).withStyle(ChatFormatting.WHITE));
    }

    /** The story only wants Tukje's apple. */
    @Override
    protected boolean gelukt(Deelnemer d) {
        return baan(d).gemeld;
    }

    @Override
    protected boolean alGemeld(Deelnemer d) {
        return baan(d).gemeld;
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden r) {
        Baan b = baan(d);
        weg(b.appel);
        b.appel = null;
        if (b.schot != null) {
            b.schot.opEinde = null;
            b.schot.spoor = null;
            b.schot.stop();
        }
    }

    @Override
    protected int maximum() {
        return PIJLEN;
    }

    @Override
    protected String gespeeld() {
        return "appelschieten";
    }

    @Override
    protected String verhaal() {
        return "appelschot";
    }

    @Override
    protected String quest() {
        return "z9_gu1_bende";
    }
}
