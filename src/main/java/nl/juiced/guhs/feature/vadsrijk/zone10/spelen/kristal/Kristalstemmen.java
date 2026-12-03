package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.kristal;

import java.util.List;
import java.util.Random;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10Potje;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;

/**
 * Zone 10, Kristalstemmen (SPELEN10 8.3; quest {@code zone10_kk1_stemmen} of Hartwachtster Zoemtoon, after hq06): the seven big crystals along the
 * rim of De Kristalkathedraal (anchors {@code zone10_kristal_1..7}) hum out of tune, differently every day (the same for everyone). Look at one and
 * turn your mouse wheel (or click: left lower, right higher). Two helpers: the sound (the beat between the crystal and the heart's A gets slower
 * until it stops) and a picture (two rings round the crystal slide over each other until they are one), so it works without sound. Held on the
 * right note for a moment, the crystal glows pink and sings along. Together: everyone tunes, the time counts for the group. Stars on time.
 */
public final class Kristalstemmen extends Z10Potje {
    public static final int KRISTALLEN = 7, MAX = 4, DUUR = 20 * 480;
    /** Ticks a crystal must stay on the right note (while you look at it) before it is tuned. */
    public static final int VAST = 16;
    /** How high the middle of a crystal is above its anchor (its foot). */
    public static final double HOOGTE = 3;
    static final float RING = 2.4f;

    private final int[] fout = new int[KRISTALLEN];
    private final boolean[] goed = new boolean[KRISTALLEN];
    private final int[] vast = new int[KRISTALLEN];
    private final SpelProp[] gloed = new SpelProp[KRISTALLEN];

    /** Per player: the hotbar slot of the last tick (the mouse wheel turns it), his last spot. */
    static final class Stemmer {
        int slot = -1;
        Vec3 waar = Vec3.ZERO;
        int gekeken = -1;
    }

    Kristalstemmen(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
        int[] v = vandaag(Z10SpelData.dag());
        System.arraycopy(v, 0, fout, 0, KRISTALLEN);
    }

    public static SpelSoort soort() {
        Vec3 m = midden();
        double r = 0;
        for (int i = 0; i < KRISTALLEN; i++) {
            r = Math.max(r, kristal(i).distanceTo(m));
        }
        return new SpelSoort(VOOR + "kristalstemmen", Kristalstemmen::new, MAX, () -> m, r + 70, Kristalstemmen::sta, new int[] {20 * 360, 20 * 180, 20 * 90}, true,
                60, 20 * 20, 0);
    }

    /** The foot of crystal i (0..6). */
    public static Vec3 kristal(int i) {
        return Z10SpelPlek.eerste("zone10_kristal_" + (i + 1), "zone10_kathedraal");
    }

    static Vec3 midden() {
        Vec3 s = Vec3.ZERO;
        for (int i = 0; i < KRISTALLEN; i++) {
            s = s.add(kristal(i));
        }
        return s.scale(1.0 / KRISTALLEN);
    }

    /** Where you stand if you start far off: the anchor zone10_kristalstemmen (hall 5 may set it), else the heart's platform. */
    static Vec3 sta() {
        return Z10SpelPlek.eerste("zone10_kristalstemmen", "zone10_hartplatform", "zone10_kathedraal");
    }

    /** Today's mistuning of the seven: 2..7 steps up or down, the same for everyone. */
    public static int[] vandaag(long dag) {
        Random r = new Random(dag * 7919L + 10);
        int[] f = new int[KRISTALLEN];
        for (int i = 0; i < KRISTALLEN; i++) {
            f[i] = (2 + r.nextInt(6)) * (r.nextBoolean() ? 1 : -1);
        }
        return f;
    }

    Stemmer stemmer(Deelnemer d) {
        if (!(d.staat instanceof Stemmer)) {
            d.staat = new Stemmer();
        }
        return (Stemmer) d.staat;
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Stemmer s = stemmer(d);
        if (p.position().distanceTo(soort.midden().get()) > soort.straal() - 20) {
            Vec3 v = sta();
            naar(d, p, v, p.getYRot(), 0);
        }
        s.slot = p.getInventory().getSelectedSlot();
        s.waar = p.position();
        p.sendSystemMessage(tekst("kristal.uitleg").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected boolean houdVast() {
        return false;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected Vec3 veilig(Deelnemer d) {
        return stemmer(d).waar;
    }

    /** The middle of crystal i (where the rings are). */
    public static Vec3 midden(int i) {
        return kristal(i).add(0, HOOGTE, 0);
    }

    /** The crystal this player looks at (a little cone, wider when near), or -1. */
    public static int gekeken(ServerPlayer p) {
        Vec3 oog = p.getEyePosition(), kijk = p.getLookAngle();
        int best = -1;
        double bestHoek = 9;
        for (int i = 0; i < KRISTALLEN; i++) {
            Vec3 naar = midden(i).subtract(oog);
            double afstand = naar.length();
            if (afstand > 180 || afstand < 0.5) {
                continue;
            }
            double hoek = Math.acos(Mth.clamp(naar.scale(1 / afstand).dot(kijk), -1, 1));
            double mag = Math.max(Math.toRadians(5), Math.atan(3.5 / afstand));
            if (hoek < mag && hoek < bestHoek) {
                bestHoek = hoek;
                best = i;
            }
        }
        return best;
    }

    @Override
    protected void tik(int t) {
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p == null) {
                continue;
            }
            Stemmer s = stemmer(d);
            s.waar = p.position();
            int k = gekeken(p);
            s.gekeken = k;
            int slot = p.getInventory().getSelectedSlot();
            if (s.slot >= 0 && slot != s.slot) {
                int delta = Math.floorMod(slot - s.slot + 4, 9) - 4;   // (wheel down = the next slot = lower)
                draai(d, k, -delta);
            }
            s.slot = slot;
            if (k >= 0) {
                hulp(p, k, t);
            }
        }
        if (t % 10 == 0) {
            for (int i = 0; i < KRISTALLEN; i++) {
                int n = i;
                Vec3 v = midden(i).add(0, HOOGTE, 0);
                elk((d, p) -> vonk(p, goed[n] ? new DustParticleOptions(0xFF7AC8, 1.6f) : ParticleTypes.NOTE, v, goed[n] ? 4 : 1, goed[n] ? 0.8 : 0.3, 0));
            }
        }
    }

    /** Turns crystal k by {@code stappen} (up +); also the clicks. */
    public void draai(Deelnemer d, int k, int stappen) {
        if (k < 0 || goed[k] || stappen == 0) {
            return;
        }
        d.invoer = true;
        fout[k] = Mth.clamp(fout[k] + stappen, -12, 12);
        vast[k] = 0;
        ServerPlayer p = speler(d);
        if (p != null) {
            geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, toon(fout[k]));
        }
    }

    static float toon(int f) {
        return (float) Mth.clamp(Math.pow(2, f / 12.0), 0.5, 2.0);
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        draai(d, gekeken(p), knop == 1 ? 1 : -1);
    }

    /** The two helpers for the crystal this player looks at; and holding it on the note tunes it. */
    private void hulp(ServerPlayer p, int k, int t) {
        Vec3 m = midden(k);
        if (goed[k]) {
            return;
        }
        int f = fout[k];
        if (f == 0) {
            if (++vast[k] >= VAST) {
                gestemd(k);
                return;
            }
        } else {
            vast[k] = 0;
            int periode = 5 + (int) Math.round(28.0 / Math.abs(f));
            if (t % periode == 0) {
                geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, toon(f));
            }
        }
        if (t % 40 == 0) {
            geluid(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.35f, 1f);   // (the heart's A)
        }
        if (t % 3 == 0) {
            ring(p, m, RING, 0xFF6EC7);
            ring(p, m, Math.max(0.3f, RING + f * 0.38f), f == 0 ? 0xFF6EC7 : 0xE8F4FF);
        }
    }

    private static void ring(ServerPlayer p, Vec3 m, float r, int kleur) {
        DustParticleOptions o = new DustParticleOptions(kleur, 1.1f);
        Vec3 naar = m.subtract(p.getEyePosition());
        Vec3 rechts = new Vec3(-naar.z, 0, naar.x);
        rechts = rechts.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : rechts.normalize();   // (the ring faces the player)
        int n = Math.max(10, (int) (r * 7));
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            vonk(p, o, m.add(rechts.scale(Math.cos(a) * r)).add(0, Math.sin(a) * r, 0), 1, 0, 0);
        }
    }

    private void gestemd(int k) {
        goed[k] = true;
        Vec3 v = kristal(k);
        gloed[k] = maak(SpelProp.nieuw(level, v, 0, "vr_zone10_spel_kristalgloed", "textures/vadsrijk/zone10spelen/kristalgloed.png", "", 1.6f));
        int klaar = gestemd();
        elk((d, p) -> {
            geluid(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1f);
            geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1f);
            geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.26f);
            vonk(p, ParticleTypes.END_ROD, midden(k), 16, 1.2, 0.03);
            balk(d, tekst("kristal.gestemd", klaar, KRISTALLEN).withStyle(ChatFormatting.LIGHT_PURPLE));
        });
        if (klaar == KRISTALLEN) {
            int t = Math.max(1, tikken());
            for (Deelnemer d : List.copyOf(actief())) {
                d.score = t;
                af(d);
            }
        }
    }

    public int gestemd() {
        int n = 0;
        for (boolean b : goed) {
            n += b ? 1 : 0;
        }
        return n;
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        regel(tag, tekst("kristal.hud", gestemd(), KRISTALLEN).withStyle(ChatFormatting.WHITE));
        int k = stemmer(d).gekeken;
        if (k >= 0 && !goed[k]) {
            int f = Math.abs(fout[k]);
            regel(tag, tekst("kristal.hud.zweving." + (f == 0 ? 0 : f <= 2 ? 1 : f <= 5 ? 2 : 3), k + 1).withStyle(ChatFormatting.AQUA));
        } else {
            regel(tag, tekst("kristal.hud.kijk").withStyle(ChatFormatting.GRAY));
        }
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    /** (tests) how far off crystal k is now. */
    public int fout(int k) {
        return fout[k];
    }

    /** (tests) one tick of looking at crystal k (the helpers, holding it). */
    public void kijkVoorTest(ServerPlayer p, int k) {
        hulp(p, k, tikken());
    }
}
