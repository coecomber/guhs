package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.poster;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Potje;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Spelen;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;

/**
 * Zone 11, Posterplakken (SPELEN11 8.4; hq12 on the way to De Omroeptoren, r3_2 in three quarters, always to play): on a square of Grauwhoven
 * ten posters MAGER IS MOOI stand round a hooter pole. On the pole turns het Oogje, a lamp with an eye, and its light sweeps the square.
 * Where the light falls you must not paste. Outside it: hold right-click on a poster for a second and a child's drawing goes over it. Seen
 * in the light while you paste: the drawing tears off and het Oogje turns two seconds faster. Together: one player sings (the whistle you get)
 * and het Oogje turns to him; the rest paste. Stars: time for all ten (70 s, 2 min, 4 min). A finished square stays drawn for you
 * ({@link Aanplakborden}).
 */
public final class Posterplakken extends Z11Potje {
    public static final int MAX = 4, DUUR = 20 * 300, POSTERS = 10, PLAK = 20, LOS = 7, ZING = 60, ZING_PAUZE = 160;
    /** The poster ring, het Oogje's reach and half width (degrees), its first and quickest turn (ticks). */
    public static final double STRAAL = 9, BEREIK = 13.5, HALF = 26, SCHADUW = 1.3, BIJ = 3.4;
    public static final int PERIODE = 20 * 14, SNELST = 20 * 6, SNELLER = 40;
    public static final String R3_2 = "zone11_r3_2_posters";
    /** (tests) het Oogje only turns when told. */
    public static boolean TEST_STIL;

    /** What a player is pasting now. */
    static final class Plak {
        int bord = -1, start, laatst;
    }

    public final int wijk;
    private final SpelProp[] borden = new SpelProp[POSTERS];
    private final boolean[] klaar = new boolean[POSTERS];
    private SpelProp oogje, licht;
    private Vec3 c = Vec3.ZERO;
    private double hoek;
    private int periode = PERIODE, klok, geplakt, zingtTot = -1, zingPauzeTot = -1;
    @Nullable
    private UUID zanger;
    private final Map<UUID, Plak> plak = new HashMap<>();

    Posterplakken(SpelSoort soort, ServerLevel level, long seed, String plek) {
        super(soort, level, seed, plek);
        this.wijk = Z11Spelen.wijkVan(plek);
        this.hoek = new java.util.Random(seed).nextInt(360);
    }

    public static SpelSoort soort(String plek) {
        int w = Z11Spelen.wijkVan(plek);
        return new SpelSoort(VOOR + "posterplakken", (so, l, seed) -> new Posterplakken(so, l, seed, String.valueOf(w)), MAX, () -> Z11SpelPlek.plein(w),
                STRAAL + 9, () -> Z11SpelPlek.plein(w).add(0, 0, 4), new int[] {20 * 240, 20 * 120, 20 * 70}, true, 200, 20 * 20, 1);
    }

    // ---- the square --------------------------------------------------------------------------------------------------------------------

    /** Poster i on the ring round the middle. */
    public static Vec3 bordPlek(Vec3 midden, int i) {
        double a = Math.toRadians(i * 360.0 / POSTERS + 18);
        return midden.add(-Math.sin(a) * STRAAL, 0, Math.cos(a) * STRAAL);
    }

    /** Is a spot in the light of het Oogje at this angle (degrees, yaw)? Not right under the pole, not beyond its reach. */
    public static boolean inLicht(Vec3 midden, double hoek, Vec3 v) {
        double dx = v.x - midden.x, dz = v.z - midden.z, af = Math.sqrt(dx * dx + dz * dz);
        if (af < SCHADUW || af > BEREIK) {
            return false;
        }
        double richting = Math.toDegrees(Math.atan2(-dx, dz));
        double verschil = Math.abs(((richting - hoek) % 360 + 540) % 360 - 180);
        return verschil <= HALF;
    }

    public boolean inLicht(Vec3 v) {
        return inLicht(c, hoek, v);
    }

    @Override
    protected void klaarzetten() {
        c = Z11SpelPlek.plein(wijk);
        for (int i = 0; i < POSTERS; i++) {
            Vec3 v = bordPlek(c, i);
            borden[i] = prop(v, Z11Potje.yaw(v, c), "vr_zone11_spel_bord", "bord_mager", 1.6f);
            if (borden[i] != null) {
                borden[i].naam = "b" + i;
            }
        }
        prop(c, 0, "vr_zone11_spel_paal", "paal", 0.6f);
        oogje = prop(c.add(0, 4.1, 0), (float) hoek, "vr_zone11_spel_oogje", "oogje", 0.8f);
        licht = prop(c.add(0, 0.04, 0), (float) hoek, "vr_zone11_spel_licht", "licht", 0.4f);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        int n = deelnemers().size();
        double a = Math.toRadians(hoek + 180 + (d.baan - (n - 1) / 2.0) * 20);
        Vec3 v = c.add(-Math.sin(a) * 5, 0, Math.cos(a) * 5);
        naar(d, p, v, Z11Potje.yaw(v, c), 0);
        if (!LeenItem.heeft(p, Z11SpelenRegistry.FLUITJE.get())) {
            leen(d, p, Z11SpelenRegistry.FLUITJE.get());
        }
        p.sendSystemMessage(tekst(n > 1 ? "poster.uitleg.samen" : "poster.uitleg").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected void tik(int t) {
        klok++;
        draaiOogje();
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p == null) {
                continue;
            }
            Plak pl = plak.get(d.id);
            boolean licht = inLicht(p.position());
            if (pl != null && pl.bord >= 0) {
                if (licht) {
                    betrapt(d, p, pl);
                } else if (klok - pl.laatst > LOS) {
                    pl.bord = -1;
                    balk(d, tekst("poster.los").withStyle(ChatFormatting.GRAY));
                } else if (klok - pl.start >= PLAK) {
                    geplakt(d, p, pl);
                } else {
                    int deel = (klok - pl.start) * 10 / PLAK;
                    balk(d, tekst("poster.plakt", "▮".repeat(deel) + "▯".repeat(10 - deel)).withStyle(ChatFormatting.YELLOW));
                }
            } else if (licht && klok % 10 == 0) {
                balk(d, tekst("poster.inlicht").withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private void draaiOogje() {
        ServerPlayer z = zanger == null || klok >= zingtTot ? null : level.getServer().getPlayerList().getPlayer(zanger);
        if (z != null) {
            double doel = Z11Potje.yaw(c, z.position());
            double verschil = ((doel - hoek) % 360 + 540) % 360 - 180;
            hoek += Math.max(-9, Math.min(9, verschil));
            if (klok % 5 == 0) {
                Vec3 v = z.position().add(0, 2.1, 0);
                elk((d, p) -> vonk(p, ParticleTypes.NOTE, v, 1, 0.3, 0));
            }
        } else if (!TEST_STIL) {
            hoek += 360.0 / periode;
        }
        hoek = (hoek % 360 + 360) % 360;
        if (oogje != null) {
            oogje.setYRot((float) hoek);
        }
        if (licht != null) {
            licht.setYRot((float) hoek);
        }
    }

    // ---- pasting -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        if (ding.naam.startsWith("b")) {
            plak(d, p, Integer.parseInt(ding.naam.substring(1)));
        }
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        if (knop != 1) {
            return;
        }
        int b = gekeken(p);
        if (b >= 0) {
            plak(d, p, b);
        }
    }

    /** The poster this player looks at (within 16 degrees, near), or -1. */
    public int gekeken(ServerPlayer p) {
        Vec3 oog = p.getEyePosition(), kijk = p.getLookAngle();
        int best = -1;
        double bestHoek = Math.toRadians(16);
        for (int i = 0; i < POSTERS; i++) {
            Vec3 naar = bordPlek(c, i).add(0, 1.1, 0).subtract(oog);
            if (naar.length() > 5) {
                continue;
            }
            double h = Math.acos(Math.max(-1, Math.min(1, naar.normalize().dot(kijk))));
            if (h < bestHoek) {
                bestHoek = h;
                best = i;
            }
        }
        return best;
    }

    /** One more moment of holding right-click on poster i (tests call it too, every few ticks). */
    public void plak(Deelnemer d, ServerPlayer p, int i) {
        if (i < 0 || i >= POSTERS || fase() != Fase.BEZIG) {
            return;
        }
        d.invoer = true;
        if (klaar[i]) {
            balk(d, tekst("poster.alklaar").withStyle(ChatFormatting.GRAY));
            return;
        }
        Vec3 b = bordPlek(c, i);
        if (Math.hypot(p.getX() - b.x, p.getZ() - b.z) > BIJ) {
            balk(d, tekst("poster.dichterbij").withStyle(ChatFormatting.GRAY));
            return;
        }
        Plak pl = plak.computeIfAbsent(d.id, k -> new Plak());
        boolean nieuw = pl.bord != i || klok - pl.laatst > LOS;
        if (nieuw && inLicht(p.position())) {
            pl.bord = -1;   // (in the light you simply can't start; only being seen WHILE you paste tears it off)
            balk(d, tekst("poster.inlicht").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (nieuw) {
            pl.bord = i;
            pl.start = klok;
        }
        pl.laatst = klok;
    }

    private void betrapt(Deelnemer d, ServerPlayer p, Plak pl) {
        pl.bord = -1;
        periode = Math.max(SNELST, periode - SNELLER);
        Vec3 v = p.position().add(0, 1.2, 0);
        elk((x, q) -> {
            geluid(q, SoundEvents.BOOK_PAGE_TURN, 1f, 0.5f);
            geluid(q, SoundEvents.VILLAGER_NO, 0.6f, 1.6f);
            vonk(q, ParticleTypes.POOF, v, 6, 0.3, 0.01);
        });
        balk(d, tekst("poster.betrapt").withStyle(ChatFormatting.RED));
    }

    private void geplakt(Deelnemer d, ServerPlayer p, Plak pl) {
        int i = pl.bord;
        pl.bord = -1;
        klaar[i] = true;
        geplakt++;
        textuur(borden[i], "bord_tekening_" + (i + 1));
        Vec3 v = bordPlek(c, i).add(0, 1.4, 0);
        elk((x, q) -> {
            geluid(q, SoundEvents.SLIME_BLOCK_PLACE, 0.8f, 1.3f);
            vonk(q, ParticleTypes.HAPPY_VILLAGER, v, 8, 0.5, 0);
        });
        balk(d, tekst("poster.geplakt", geplakt).withStyle(ChatFormatting.GREEN));
        if (geplakt >= POSTERS) {
            for (Deelnemer x : deelnemers()) {
                x.score = Math.max(1, klok);
            }
            elk((x, q) -> geluid(q, SoundEvents.NOTE_BLOCK_CHIME, 1f, 1.5f));
            allesAf();
        }
    }

    /** The whistle: het Oogje turns to the singer for three seconds. */
    @Override
    protected void gebruik(Deelnemer d, ServerPlayer p, LeenItem item) {
        zing(d, p);
    }

    public void zing(Deelnemer d, ServerPlayer p) {
        if (klok < zingPauzeTot) {
            balk(d, tekst("poster.hees", (zingPauzeTot - klok) / 20 + 1).withStyle(ChatFormatting.GRAY));
            return;
        }
        d.invoer = true;
        zanger = d.id;
        zingtTot = klok + ZING;
        zingPauzeTot = klok + ZING_PAUZE;
        elk((x, q) -> {
            geluid(q, SoundEvents.NOTE_BLOCK_FLUTE, 1f, 1.2f);
            balk(x, tekst(x == d ? "poster.zing" : "poster.zingt", d.naam).withStyle(ChatFormatting.LIGHT_PURPLE));
        });
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        regel(tag, tekst("poster.hud", geplakt, POSTERS).withStyle(ChatFormatting.WHITE));
        regel(tag, tekst("poster.hud.oogje", periode / 20).withStyle(ChatFormatting.GRAY));
    }

    @Override
    protected boolean heeftScore(Deelnemer d) {
        return d.score > 0 && geplakt >= POSTERS;
    }

    @Override
    protected void verhaal(Deelnemer d, ServerPlayer p, int sterren) {
        if (sterren <= 0) {
            return;
        }
        Aanplakborden.zetKlaar(p, wijk);
        NpcApi.meld(p, Z11Ids.MELD, "posters");
        if (Questlog.actief(p, R3_2) && Z11SpelData.telVoorQuest(p, R3_2, "wijk" + wijk)) {
            NpcApi.meld(p, Z11Ids.MELD, "posters_wijk");
        }
        p.sendSystemMessage(tekst("poster.klaar." + wijk).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    public double hoek() {
        return hoek;
    }

    /** (tests) het Oogje looks this way now. */
    public void zetHoek(double h) {
        hoek = h;
    }

    public int periode() {
        return periode;
    }

    public int geplakt() {
        return geplakt;
    }

    public Vec3 midden() {
        return c;
    }

    /** (tests) one tick of the game for this match only. */
    public int klok() {
        return klok;
    }

    public boolean klaar(int i) {
        return klaar[i];
    }

    public static Component naam() {
        return Component.translatable("vadsrijk.z8spelen.spel.zone11_posterplakken");
    }
}
