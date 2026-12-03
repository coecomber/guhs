package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.echo;

import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10Potje;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;

/**
 * Zone 10, Het Echospel (SPELEN10 8.2; quest {@code zone10_vr5_echolied} of Echootje Galmvijf, and always to play): five crystal bells in a half
 * circle at the feet of the kings. The echo sings a row (a bell lights up and rings); you strike them after it in the same order (click the
 * bell, or look at it and click). Every round one note longer, from 3 to 12. Wrong = the echo laughs and you go back to the length before; the
 * third laugh and the echo falls asleep. Every bell has its own colour and shape, so it works without sound too. Together: everyone gets one or
 * two bells and must strike his own in time. Stars: 7, 9 and 12 notes.
 */
public final class Echospel extends Z10Potje {
    public static final int BELLEN = 5, MIN = 3, LANGST = 12, LEVENS = 3, MAX = 4, DUUR = 20 * 360;
    /** Ticks a bell stays lit, ticks to strike the next one, the pause between rounds. */
    public static final int AAN = 9, WACHT = 100, PAUZE = 30;
    /** The bells' notes (semitones from the middle: a pentatonic, nothing clashes). */
    static final int[] TONEN = {-5, -2, 0, 3, 5};
    static final float STRAAL = 3.2f;

    enum Fase {
        PAUZE, LUISTER, NASPELEN
    }

    private final int[] reeks = new int[LANGST];
    private final SpelProp[] bellen = new SpelProp[BELLEN];
    private final long[] aanTot = new long[BELLEN];
    private Fase fase = Fase.PAUZE;
    private int faseTik, lengte = MIN, stap, wachtTot, beste, levens = LEVENS, pauze = 40;
    private Vec3 midden = Vec3.ZERO;
    private float voor;

    Echospel(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
        Random r = new Random(seed);
        for (int i = 0; i < LANGST; i++) {
            int b;
            do {
                b = r.nextInt(BELLEN);
            } while (i >= 2 && b == reeks[i - 1] && b == reeks[i - 2]);   // (never three the same in a row)
            reeks[i] = b;
        }
    }

    public static SpelSoort soort() {
        return new SpelSoort(VOOR + "echospel", Echospel::new, MAX, Echospel::plek, 24, Echospel::plek, new int[] {7, 9, 12}, false, 40, LANGST, 0);
    }

    /** Where you stand: the anchor zone10_echospel (hall 4 may set it), else the Koningslaan. */
    public static Vec3 plek() {
        return Z10SpelPlek.eerste("zone10_echospel", "zone10_koningslaan");
    }

    /** The bells face the nearest king's foot (else north). */
    static float richting(Vec3 m) {
        Vec3 best = null;
        for (int i = 1; i <= 6; i++) {
            Vec3 v = Z10SpelPlek.van("zone10_koningsvoet_" + i);
            if (v != null && v.distanceTo(m) < 90 && v.distanceTo(m) > 4 && (best == null || v.distanceTo(m) < best.distanceTo(m))) {
                best = v;
            }
        }
        if (best == null) {
            return 180;
        }
        return (float) Math.toDegrees(Math.atan2(-(best.x - m.x), best.z - m.z));
    }

    static Vec3 kijk(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** Where bell i stands. */
    public Vec3 bel(int i) {
        double a = Math.toRadians(voor + (i - 2) * 32);
        return midden.add(-Math.sin(a) * STRAAL, 0, Math.cos(a) * STRAAL);
    }

    /** Who strikes bell i (alone: you; together: one or two bells each). */
    public int eigenaar(int bel) {
        int n = Math.max(1, deelnemers().size());
        return bel % n;
    }

    @Override
    protected void klaarzetten() {
        midden = plek();
        voor = richting(midden);
        for (int i = 0; i < BELLEN; i++) {
            Vec3 v = bel(i);
            float yaw = (float) Math.toDegrees(Math.atan2(-(midden.x - v.x), midden.z - v.z));
            bellen[i] = maak(SpelProp.nieuw(level, v, yaw, "vr_zone10_spel_bel_" + (i + 1), tex(i, false), "", 1f));
            if (bellen[i] != null) {
                bellen[i].maat(1.0f);
                bellen[i].naam = "bel" + i;
            }
        }
    }

    static String tex(int i, boolean aan) {
        return "textures/vadsrijk/zone10spelen/bel_" + (i + 1) + (aan ? "_aan" : "") + ".png";
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        int n = deelnemers().size();
        Vec3 k = kijk(voor), rechts = new Vec3(-k.z, 0, k.x);
        Vec3 v = midden.subtract(k.scale(1.2)).add(rechts.scale((d.baan - (n - 1) / 2.0) * 1.4));
        naar(d, p, v, voor, 20);
        p.sendSystemMessage(tekst(n > 1 ? "echo.uitleg.samen" : "echo.uitleg").withStyle(ChatFormatting.YELLOW));
        if (n > 1) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < BELLEN; i++) {
                if (eigenaar(i) == d.baan) {
                    s.append(s.isEmpty() ? "" : ", ").append(i + 1);
                }
            }
            p.sendSystemMessage(tekst("echo.jouwbellen", s.toString()).withStyle(ChatFormatting.AQUA));
        }
        return true;
    }

    @Override
    protected void start() {
        naar(Fase.PAUZE, 30);
    }

    private void naar(Fase f, int p) {
        fase = f;
        faseTik = 0;
        pauze = p;
        stap = 0;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    /** Ticks between two notes of the echo (a little faster as the row grows). */
    int maat() {
        return Math.max(9, 16 - lengte / 2);
    }

    @Override
    protected void tik(int t) {
        faseTik++;
        klok++;
        for (int i = 0; i < BELLEN; i++) {
            if (aanTot[i] != 0 && klok >= aanTot[i] && bellen[i] != null) {
                bellen[i].textuur(tex(i, false));
                aanTot[i] = 0;
            }
        }
        switch (fase) {
            case PAUZE -> {
                if (faseTik >= pauze) {
                    naar(Fase.LUISTER, 0);
                    elk((d, p) -> balk(d, tekst("echo.luister").withStyle(ChatFormatting.LIGHT_PURPLE)));
                }
            }
            case LUISTER -> {
                if (faseTik % maat() == 1) {
                    if (stap < lengte) {
                        klink(reeks[stap], true);
                        stap++;
                    } else {
                        naar(Fase.NASPELEN, 0);
                        wachtTot = WACHT;
                        elk((d, p) -> balk(d, tekst("echo.jij").withStyle(ChatFormatting.GREEN)));
                    }
                }
            }
            case NASPELEN -> {
                if (faseTik > wachtTot) {
                    fout(null);
                }
            }
        }
    }

    /** A bell rings for everyone (the echo, or a strike). */
    private void klink(int bel, boolean echo) {
        aanTot[bel] = klok + AAN;
        if (bellen[bel] != null) {
            bellen[bel].textuur(tex(bel, true));
        }
        float toon = (float) Math.pow(2, TONEN[bel] / 12.0);
        Vec3 v = bel(bel).add(0, 1.4, 0);
        elk((d, p) -> {
            geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, toon);
            geluid(p, SoundEvents.NOTE_BLOCK_CHIME, echo ? 0.5f : 0.8f, toon);
            vonk(p, ParticleTypes.NOTE, v, 1, 0.1, 0);
            if (echo) {
                vonk(p, ParticleTypes.END_ROD, v, 3, 0.25, 0.01);
            }
        });
    }

    /** The bell this player looks at (within 14 degrees), or -1. */
    public int gekeken(ServerPlayer p) {
        Vec3 oog = p.getEyePosition(), kijk = p.getLookAngle();
        int best = -1;
        double bestHoek = Math.toRadians(14);
        for (int i = 0; i < BELLEN; i++) {
            Vec3 naar = bel(i).add(0, 0.7, 0).subtract(oog);
            double hoek = Math.acos(Math.max(-1, Math.min(1, naar.normalize().dot(kijk))));
            if (hoek < bestHoek) {
                bestHoek = hoek;
                best = i;
            }
        }
        return best;
    }

    private long laatsteSlag = -10, klok;

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        int b = gekeken(p);
        if (b >= 0) {
            sla(d, b);
        }
    }

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        if (ding.naam.startsWith("bel")) {
            sla(d, Integer.parseInt(ding.naam.substring(3)));
        }
    }

    /** A strike on a bell (from a click; tests call it too). */
    public void sla(Deelnemer d, int bel) {
        if (fase != Fase.NASPELEN || klok == laatsteSlag && d.staat instanceof Integer i && i == bel) {
            return;   // (one strike, not two from one click: the click and the entity hit come in the same tick)
        }
        laatsteSlag = klok;
        d.staat = bel;
        if (deelnemers().size() > 1 && eigenaar(bel) != d.baan) {
            balk(d, tekst("echo.nietjouw").withStyle(ChatFormatting.GRAY));
            return;
        }
        d.invoer = true;
        klink(bel, false);
        if (reeks[stap] != bel) {
            fout(d);
            return;
        }
        stap++;
        wachtTot = faseTik + WACHT;
        if (stap < lengte) {
            return;
        }
        beste = Math.max(beste, lengte);
        for (Deelnemer x : deelnemers()) {
            x.score = beste;
        }
        if (lengte >= LANGST) {
            elk((x, p) -> balk(x, tekst("echo.alles").withStyle(ChatFormatting.GOLD)));
            klaarAlles();
            return;
        }
        int was = lengte++;
        elk((x, p) -> {
            balk(x, tekst("echo.goed", was).withStyle(ChatFormatting.GREEN));
            geluid(p, SoundEvents.ALLAY_ITEM_GIVEN, 0.7f, 1.4f);
        });
        naar(Fase.PAUZE, PAUZE);
    }

    private void fout(@Nullable Deelnemer wie) {
        levens--;
        elk((d, p) -> {
            geluid(p, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1f, 1.6f);
            geluid(p, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.7f, 1.9f);
            vonk(p, ParticleTypes.CLOUD, midden.add(0, 1.6, 0), 8, 1.4, 0.01);
            balk(d, tekst(levens <= 0 ? "echo.slaapt" : wie == null ? "echo.telaat" : "echo.fout", levens).withStyle(ChatFormatting.GOLD));
        });
        if (levens <= 0) {
            klaarAlles();
            return;
        }
        lengte = Math.max(MIN, lengte - 1);
        naar(Fase.PAUZE, 40);
    }

    private void klaarAlles() {
        for (Deelnemer d : List.copyOf(actief())) {
            af(d);
        }
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        regel(tag, tekst("echo.hud", lengte, beste, "♥".repeat(Math.max(0, levens))).withStyle(ChatFormatting.WHITE));
        if (fase == Fase.NASPELEN) {
            regel(tag, tekst("echo.hud.jij", stap, lengte).withStyle(ChatFormatting.GREEN));
        }
    }

    @Override
    protected Component uitslag(Deelnemer d) {
        return tekst("echo.uitslag", d.score);
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    /** (tests) is it the player's turn now, and which bell is next? */
    public boolean naspelen() {
        return fase == Fase.NASPELEN;
    }

    public int volgende() {
        return reeks[Math.min(stap, LANGST - 1)];
    }

    public int lengte() {
        return lengte;
    }

    public int levens() {
        return levens;
    }
}
