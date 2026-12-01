package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten;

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
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Bow: 3 x 5 arrows with a loan bow, so every class shoots alike. Hold = draw (1 s is full), let go = shoot; held longer than 3 s at full
 * it trembles. Everyone has a lane. The hit is worked out exactly ({@link Schijf}): the server knows the draw and the arrow.
 */
public class BoogPotje extends Potje {
    public static final int DUUR = 150 * 20, VOL = 20, TRIL = 80, HERLAAD = 20;
    static final double SNEL = 3.2, ZWAARTE = 0.04;

    static final class Baan {
        Vec3 plek = Vec3.ZERO;
        int pijl, punten, wacht;
        boolean vliegt;
        @Nullable
        SpelProp schijf;
        @Nullable
        Schoten.Schot schot;
    }

    public BoogPotje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
    }

    static Baan baan(Deelnemer d) {
        if (!(d.staat instanceof Baan)) {
            d.staat = new Baan();
        }
        return (Baan) d.staat;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Baan b = baan(d);
        b.plek = SpelPlekken.baan(d.baan);
        naar(d, p, b.plek, 180, 0);
        toonDoel(b);
        return leen(d, p, Z8SpelenRegistry.BOOG.get());
    }

    @Override
    protected void start() {
        elk((d, p) -> p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "boog.uitleg").withStyle(ChatFormatting.YELLOW)));
    }

    /** Relative (right, up, north) to world and back. */
    static Vec3 wereld(Vec3 plek, Vec3 r) {
        return new Vec3(plek.x + r.x, plek.y + r.y, plek.z - r.z);
    }

    static Vec3 eigen(Vec3 plek, Vec3 w) {
        return new Vec3(w.x - plek.x, w.y - plek.y, plek.z - w.z);
    }

    private static String model(Schijf.Vorm v) {
        return switch (v) {
            case SCHIJF, DRAAIBORD -> "schijf";
            case GUH -> "houtguh";
            case APPEL -> "appel";
        };
    }

    private void toonDoel(Baan b) {
        weg(b.schijf);
        b.schijf = null;
        if (b.pijl >= Schijf.PIJLEN) {
            return;
        }
        String m = model(Schijf.doel(b.pijl).vorm());
        b.schijf = maak(SpelProp.nieuw(level, b.plek, 180, "vr_z8_spel_" + m, "textures/vadsrijk/z8spelen/" + m + ".png", "", 1f));
        volg(b);
    }

    /** Puts the target where it is now. The props' origin: the disc and the apple their middle, the guh its feet. */
    private void volg(Baan b) {
        if (b.schijf == null) {
            return;
        }
        Vec3 m = Schijf.midden(b.pijl, tikken(), seed);
        if (Schijf.doel(b.pijl).vorm() == Schijf.Vorm.GUH) {
            m = new Vec3(0, 0, m.z);
        }
        Vec3 w = wereld(b.plek, m);
        b.schijf.setPos(w.x, w.y, w.z);
        if (Schijf.doel(b.pijl).vorm() == Schijf.Vorm.DRAAIBORD) {
            b.schijf.rol((tikken() * 6) % 360);
        }
    }

    @Override
    protected void tik(int t) {
        for (Deelnemer d : actief()) {
            Baan b = baan(d);
            volg(b);
            if (b.wacht > 0 && --b.wacht == 0) {
                b.pijl++;
                if (b.pijl >= Schijf.PIJLEN) {
                    d.score = Math.max(0, b.punten);
                    klaar(d);
                    continue;
                }
                toonDoel(b);
                if (b.pijl % Schijf.RONDE == 0) {
                    ServerPlayer p = speler(d);
                    if (p != null) {
                        p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "boog.ronde." + (b.pijl / Schijf.RONDE + 1)).withStyle(ChatFormatting.GOLD));
                    }
                }
            }
            ServerPlayer p = speler(d);
            if (p != null && t % 20 == 0 && !d.klaar) {
                leen(d, p, Z8SpelenRegistry.BOOG.get());
            }
        }
    }

    @Override
    protected void losgelaten(Deelnemer d, ServerPlayer p, LeenItem item, int ticks) {
        Baan b = baan(d);
        if (b.vliegt || b.wacht > 0 || b.pijl >= Schijf.PIJLEN || ticks < 4) {
            return;
        }
        Vec3 oog = eigen(b.plek, p.getEyePosition());
        if (oog.z > 1.5 || Math.abs(oog.x) > 2.6) {
            p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "boog.streep").withStyle(ChatFormatting.RED));
            return;
        }
        Vec3 richting = p.getLookAngle();
        if (ticks > TRIL) {   // (held too long: it trembles)
            double e = 0.05;
            richting = richting.add((p.getRandom().nextDouble() - 0.5) * e, (p.getRandom().nextDouble() - 0.5) * e, (p.getRandom().nextDouble() - 0.5) * e).normalize();
        }
        schiet(d, b, p, p.getEyePosition().add(0, -0.1, 0), richting, Math.min(1, ticks / (double) VOL));
    }

    void schiet(Deelnemer d, Baan b, ServerPlayer p, Vec3 van, Vec3 richting, double kracht) {
        b.vliegt = true;
        int pijl = b.pijl;
        double wind = Schijf.wind(pijl, seed);
        Schoten.Schot s = Schoten.vuur(level, p.getUUID(), van, richting.scale(0.8 + (SNEL - 0.8) * kracht));
        b.schot = s;
        s.spel = true;
        s.zwaartekracht = ZWAARTE;
        s.maxLeeftijd = 70;
        s.doelen = java.util.List::of;
        boolean[] geteld = {false};
        s.spoor = (sl, a, c, leeftijd) -> {
            if (!geteld[0]) {
                Integer n = Schijf.raak(pijl, eigen(b.plek, a), eigen(b.plek, c), tikken(), seed);
                if (n != null) {
                    geteld[0] = true;
                    tel(d, b, n, c);
                    if (n != 0) {
                        s.stop();
                    }
                }
            }
            s.snelheid = s.snelheid.add(wind, 0, 0);
            sl.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        };
        s.opEinde = (x, waar, blok) -> {
            if (!geteld[0]) {
                geteld[0] = true;
                tel(d, b, 0, waar);
            }
        };
        Schoten.metBeeld(s, "minecraft:arrow", 0.7f, true);
        level.playSound(null, van.x, van.y, van.z, SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.7f, 0.9f + 0.3f * (float) kracht);
    }

    private void tel(Deelnemer d, Baan b, int n, Vec3 waar) {
        if (fase() != Fase.BEZIG || d.weg) {
            return;
        }
        b.vliegt = false;
        b.schot = null;
        b.punten += n;
        b.wacht = HERLAAD;
        d.score = Math.max(0, b.punten);
        ServerPlayer p = speler(d);
        if (p == null) {
            return;
        }
        String sleutel = n < 0 ? "boog.guh" : n == 0 ? "boog.mis" : n == 10 ? "boog.roos" : "boog.raak";
        p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + sleutel, n).withStyle(n < 0 ? ChatFormatting.RED : n == 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD));
        geluid(p, n <= 0 ? SoundEvents.NOTE_BLOCK_BASS : SoundEvents.NOTE_BLOCK_BELL, 0.9f, n <= 0 ? 0.6f : 0.8f + n * 0.06f);
        if (n > 0) {
            level.sendParticles(p, n == 10 ? ParticleTypes.FIREWORK : ParticleTypes.HAPPY_VILLAGER, true, true, waar.x, waar.y, waar.z, n, 0.3, 0.3, 0.3, 0.05);
        }
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Baan b = baan(d);
        regel(tag, Component.translatable(Z8SpelKern.K + "boog.hud", Math.min(Schijf.PIJLEN, b.pijl + 1), Schijf.PIJLEN,
                b.pijl < Schijf.PIJLEN ? (int) Schijf.doel(b.pijl).ver() : 0));
        double w = b.pijl < Schijf.PIJLEN ? Schijf.wind(b.pijl, seed) : 0;
        if (w != 0) {
            int n = Math.abs(w) > 0.005 ? 2 : 1;
            regel(tag, Component.translatable(Z8SpelKern.K + "boog.wind", (w > 0 ? "→" : "←").repeat(n)).withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden r) {
        Baan b = baan(d);
        weg(b.schijf);
        b.schijf = null;
        if (b.schot != null) {
            b.schot.opEinde = null;
            b.schot.spoor = null;
            b.schot.stop();
        }
    }
}
