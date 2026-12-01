package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.verhaal.Cutscene;

/**
 * Z8-BEWEGING: the scripts of the three camera films (VERHAAL 3.6, 3.7, the raid's end), on the verhaal engine's {@link Cutscene}
 * (actors only the viewer sees, subtitles, hold to skip a film seen before, the server ends it). The lines run on by themselves
 * ({@code lied}: the Vadsrijk rule "no click to continue"). What moves besides the camera (the two knights, the castle, the helmet,
 * the throne room) is drawn by the client from {@link #tijd}: the named moments of a film in ticks.
 * Texts {@code scene.guhs.vr_z8_<film>.<n>}: tools/features/vadsrijk_z8beweging.py.
 */
public final class Z8Films {
    public static final String PRE = "vr_z8_";
    public static final String SCHUIFT = PRE + "burcht_schuift", FINALE = PRE + "finale", TROON = PRE + "troonzaal8";
    /** Anchors: the centre of De Dassenburcht as it is built (burcht_das.MIDDEN, ground), the middle of the joust lists (floor). Not spots
     * of the spot list: the models and the cameras were made round these. */
    public static final BlockPos DAS = new BlockPos(5650, 76, -270), LIJST = new BlockPos(5114, 64, -351);
    /** Film -> moment -> tick. */
    private static final Map<String, Map<String, Integer>> TIJDEN = new HashMap<>();

    /** The steps of the sliding castle, the ticks per step. */
    public static final int STAPPEN = 7, STAP_TICKS = 22;
    /** The knights' half track (blocks from the middle), and how far beside the barrier they ride; ticks per ride. */
    public static final double BAAN = 38, NAAST = 2.5;
    public static final int RIT_TICKS = 72;
    /** Where the two stand together (v, beside the barrier), where Streng lies on his belly (u, y, v). */
    public static final double SAMEN = 4.5;
    public static final Vec3 STRENG = new Vec3(4.2, 0, SAMEN + 1.6);
    /** The driving castle in the finale film, relative to the film's anchor (the middle of the lists): where it stops, how far it came. */
    public static final Vec3 BURCHT = new Vec3(282, 6, -11);
    public static final double BURCHT_AANLOOP = 62;

    private Z8Films() {
    }

    /** The tick of a named moment of a film (both sides). */
    public static int tijd(String film, String moment) {
        return TIJDEN.getOrDefault(film, Map.of()).getOrDefault(moment, 0);
    }

    /**
     * The lists lie diagonally on the field (veld.lijstbaan: from north-west to south-east): a spot along ({@code u}, positive = south-
     * east) and beside ({@code v}) the barrier, as a place relative to {@link #LIJST}.
     */
    public static Vec3 baan(double u, double y, double v) {
        double w = Math.sqrt(0.5);
        return new Vec3((u - v) * w, y, (u + v) * w);
    }

    /** The yaw of somebody who rides along +u. */
    public static final float BAAN_YAW = -45;

    /** A script that fills itself line by line. */
    private static final class Script {
        final String id;
        final Cutscene.Builder b;
        final Map<String, Integer> tijden = new HashMap<>();
        int t, n;
        /** The camera's numbers are along/beside the lists ({@link #baan}). */
        boolean lijst;

        private Vec3 p(double x, double y, double z) {
            return lijst ? baan(x, y, z) : new Vec3(x, y, z);
        }

        Script(String id) {
            this.id = id;
            this.b = Cutscene.maak(id);
        }

        /** The next line, for this many ticks; then a short pause. */
        Script lijn(int ticks) {
            b.lied(t, String.valueOf(n++), ticks);
            t += ticks + 8;
            return this;
        }

        /** Remember now under this name. */
        Script nu(String moment) {
            tijden.put(moment, t);
            return this;
        }

        Script wacht(int ticks) {
            t += ticks;
            return this;
        }

        Script knip(double x, double y, double z, double kx, double ky, double kz) {
            b.cameraKnip(t, p(x, y, z), p(kx, ky, kz));
            return this;
        }

        /** Glide on to this shot, arriving after {@code ticks}. */
        Script glij(int ticks, double x, double y, double z, double kx, double ky, double kz) {
            b.camera(t + ticks, p(x, y, z), p(kx, ky, kz));
            return this;
        }

        Script geluid(int na, SoundEvent s, float volume, float toon) {
            b.geluid(Math.max(0, t + na), () -> s, volume, toon);
            return this;
        }

        /** A few plucked notes (the Minnestreel). */
        Script pling(int... tonen) {
            for (int i = 0; i < tonen.length; i++) {
                geluid(i * 5, SoundEvents.NOTE_BLOCK_HARP.value(), 0.8f, (float) Math.pow(2, (tonen[i] - 18) / 12.0));
            }
            return this;
        }

        Script piep(int na) {
            return geluid(na, SoundEvents.NOTE_BLOCK_BIT.value(), 0.7f, 1.6f);
        }

        Cutscene klaar() {
            b.duur(t + 12).zwart(t - 6, t + 12);
            TIJDEN.put(id, tijden);
            return b.registreer();
        }
    }

    static void registreer() {
        if (Cutscene.van(FINALE) != null) {
            return;
        }
        schuift();
        finale();
        troon();
    }

    /** Anchor: the middle of De Dassenburcht. The model slides in front of the real castle; the camera stays low on its axis. */
    private static void schuift() {
        Script s = new Script(SCHUIFT);
        s.b.zwart(0, 34).cameraOntwijkt();
        s.knip(-150, 22, 6, -35, 26, 0).wacht(40).glij(150, -128, 16, 4, -35, 26, 0);
        s.lijn(70);                                                                                   // the title
        s.lijn(95);                                                                                   // left, right
        s.knip(-72, 8, 22, -36, 8, 6).glij(90, -70, 7, 20, -36, 9, 4).geluid(6, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.8f, 1.2f);
        s.nu("rok").lijn(80);                                                                         // the skirt goes up
        s.knip(-132, 12, 10, -35, 24, 0).nu("schuif");
        for (int i = 0; i < STAPPEN; i++) {
            s.piep(i * STAP_TICKS).geluid(i * STAP_TICKS + 4, SoundEvents.PISTON_EXTEND, 0.5f, 0.5f);
            s.b.schud(s.t + i * STAP_TICKS + 4, 0.35f, 5);
        }
        s.lijn(80).wacht(Math.max(0, STAPPEN * STAP_TICKS - 88));
        s.nu("gras").knip(-84, 6, 24, -42, 5, 14).lijn(100);                                          // the gardener
        s.knip(-150, 14, 8, -35, 24, 0).glij(90, -166, 18, 10, -35, 24, 0).lijn(95);                  // Meetlint
        s.klaar();
    }

    /** Anchor: the middle of the joust lists. Along and beside the barrier ({@link #baan}) until the wheels. */
    private static void finale() {
        Script s = new Script(FINALE);
        s.b.zwart(0, 24).cameraOntwijkt();
        s.lijst = true;
        s.knip(-6, 16, 40, 0, 2, 0).glij(150, 10, 11, 30, 0, 2, 0).wacht(24).lijn(60);
        s.geluid(0, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 0.7f, 1.3f).geluid(20, SoundEvents.VILLAGER_CELEBRATE, 1f, 1.1f).lijn(105);
        rit(s, 1);
        s.knip(BAAN - 8, 3.0, NAAST + 5, BAAN, 2.2, NAAST).pling(12, 16, 19, 24, 19).lijn(85);
        s.knip(-BAAN + 8, 3.2, -NAAST - 6, -BAAN, 2.6, -NAAST).nu("bluf1").lijn(90).geluid(-20, SoundEvents.WOOD_BREAK, 0.8f, 1.4f);
        rit(s, 2);
        s.knip(-BAAN + 8, 3.0, NAAST + 5, -BAAN, 2.2, NAAST).pling(14, 17, 21, 26, 21).lijn(75);
        s.knip(BAAN - 8, 3.2, -NAAST - 6, BAAN, 2.8, -NAAST).nu("bluf2").lijn(90).geluid(-30, SoundEvents.WOOD_BREAK, 0.8f, 1.2f)
                .geluid(-16, SoundEvents.WOOD_BREAK, 0.8f, 1.1f);
        rit(s, 3);
        s.knip(BAAN - 8, 3.0, NAAST + 5, BAAN, 2.2, NAAST).pling(16, 19, 23, 28, 24, 28).lijn(75);
        s.knip(-BAAN + 7, 3.2, -NAAST - 5, -BAAN, 2.8, -NAAST).nu("bluf3").geluid(30, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.6f, 1.9f).lijn(110);
        // the knabbel, POP
        s.nu("samen").knip(0, 3.4, SAMEN + 9, 0, 2.4, SAMEN).lijn(80);
        s.nu("pop").geluid(0, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1f, 1f).geluid(2, SoundEvents.CHICKEN_EGG, 1f, 0.6f);
        s.b.schud(s.t, 1.2f, 12);
        s.b.deeltjes(s.t, ParticleTypes.POOF, baan(2.2, 3.6, SAMEN), 40, 0.6);
        s.glij(50, 2, 5, SAMEN + 13, 1, 22, SAMEN - 4).lijn(36);
        s.knip(5.4, 2.6, SAMEN + 4.8, 2.2, 2.4, SAMEN).geluid(0, SoundEvents.ANVIL_LAND, 0.4f, 1.6f).lijn(85);         // Uilke
        s.glij(200, 4.6, 2.5, SAMEN + 4, 2.2, 2.4, SAMEN).geluid(0, SoundEvents.FIRE_EXTINGUISH, 0.5f, 0.6f).lijn(85);  // Trompetje was right
        s.lijn(60).lijn(105);                                                                                         // Brie
        s.knip(STRENG.x + 2.4, 1.1, STRENG.z + 2.6, STRENG.x, 0.6, STRENG.z).lijn(60).lijn(45).lijn(50);              // Streng
        // the wheels
        s.lijst = false;
        double bx = BURCHT.x, by = BURCHT.y, bz = BURCHT.z;
        s.nu("wielen").knip(126, by + 7, 63, bx - 8, by + 28, bz).geluid(0, SoundEvents.RAVAGER_ROAR, 0.8f, 0.7f);
        s.glij(200, 138, by + 6, 52, bx - 14, by + 28, bz);
        s.nu("rijdt");
        for (int i = 0; i < 11; i++) {
            s.geluid(i * 12, SoundEvents.PISTON_CONTRACT, 0.8f, 0.5f);
            s.b.schud(s.t + i * 12, 0.7f, 8);
        }
        s.lijn(55).lijn(80);
        s.nu("rem").geluid(0, SoundEvents.NOTE_BLOCK_BIT.value(), 1f, 1.9f).geluid(3, SoundEvents.ANVIL_PLACE, 0.5f, 0.6f);
        s.b.schud(s.t, 1.4f, 14);
        s.wacht(24).knip(206, by + 2, 34, bx - 40, by + 10, bz + 8).lijn(110);                                        // Streng: the handbrake
        s.knip(150, by + 12, 60, bx, by + 28, bz).nu("terug");
        for (int i = 0; i < 6; i++) {
            s.piep(i * 22);
        }
        s.lijn(80).wacht(40);
        s.klaar();
    }

    /** One ride: {@link #RIT_TICKS} from one end to the other, the lances touch in the middle. */
    private static void rit(Script s, int n) {
        boolean heen = n % 2 == 1;
        s.nu("rit" + n);
        if (n == 2) {
            s.knip(0, 2.2, 14, 0, 2.2, 0);
        } else {
            s.knip(heen ? -20 : 20, 3.4, 15, 0, 2.4, 0).glij(66, heen ? 16 : -16, 3.0, 13, 0, 2.4, 0);
        }
        for (int i = 0; i < 12; i++) {
            s.geluid(i * 6, SoundEvents.HORSE_GALLOP, 0.5f, 1f);
        }
        s.geluid(35, SoundEvents.SHIELD_BLOCK.value(), 0.7f, 1.8f).geluid(48, SoundEvents.VILLAGER_CELEBRATE, 0.8f, 1.1f);
        s.b.deeltjes(s.t + 35, ParticleTypes.CRIT, new Vec3(0, 2.6, 0), 12, 0.3);
        s.wacht(RIT_TICKS);
    }

    /** Anchor: high above the viewer; the client draws the closed throne room round it (nothing of it exists in the world). */
    private static void troon() {
        Script s = new Script(TROON);
        s.b.zwart(0, 20);
        s.knip(0.2, 2.6, 4.2, 1.8, 2.0, 0.4).glij(190, -0.6, 2.4, 3.2, 1.9, 1.9, 0.4).wacht(14);
        s.nu("tik").lijn(60).lijn(60).lijn(100);
        s.knip(0, 3.2, 8.4, 0, 1.4, 4.0).nu("vlag").glij(160, 0, 2.4, 6.6, 0, 1.2, 4.2).lijn(70).lijn(90);
        s.knip(-2.5, 2.0, 5.6, -5.5, 5.0, -3.0).nu("duim").glij(220, -2.2, 2.2, 5.2, -5.5, 5.6, -3.0).lijn(70).lijn(100).lijn(50).lijn(60);
        s.knip(0.4, 1.9, 5.6, 0, 1.15, 4.2).glij(90, 0.3, 1.7, 5.0, 0, 1.15, 4.2).wacht(40).lijn(60);
        s.klaar();
    }

    /** The camera's way through a film in the world (for SceneLaden: the chunks there). */
    static List<Vec3> pad(Cutscene s, BlockPos anker) {
        List<Vec3> l = new ArrayList<>();
        for (Cutscene.CameraPunt c : s.camera()) {
            l.add(Cutscene.wereld(anker, Rotation.NONE, c.pos()));
        }
        return l;
    }
}
