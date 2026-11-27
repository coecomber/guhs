package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 17 De Stoomcarrousel on the Marktplein: a swing carousel on vadskracht. The pink glass column with its gold spiral glows from
 * inside, the wavy pink-and-white canopy with lanterns turns, and twelve swinging seats with little guhs fly outward as it speeds
 * up. A ride lasts 30 s (5 s up to speed, 20 s full, 5 s slowing down), then 12 s rest; the steam organ on the base plays a
 * tune while it turns. The round base and the organ are the frame.
 */
final class CarrouselModel extends Model {
    private static final float CYCLUS = 42f, MAX = 60f, KAP_Y = 11f, RAND = 6f, KETTING = 4f;
    private static final int STOELEN = 12;
    /** The organ tune (semitones from F#3 as note-block pitches), one note per 0.3 s. */
    private static final int[] DEUNTJE = {6, 10, 13, 10, 6, 10, 13, 18, 17, 13, 10, 13, 11, 8, 6, -1};
    private Mesh zuil, kap, stoel, ketting;

    @Override
    void bouw() {
        Voxels z = vox();
        for (int y = 0; y < 20; y++) {
            z.cilinderY(0, 0, y, y, 2.0, 0, ROZE_GLAS);
            double a = y * 0.7;
            z.zet((int) Math.floor(1.7 * Math.cos(a)), y, (int) Math.floor(1.7 * Math.sin(a)), GOUD);
            z.zet((int) Math.floor(1.7 * Math.cos(a + Math.PI)), y, (int) Math.floor(1.7 * Math.sin(a + Math.PI)), GOUD);
        }
        z.cilinderY(0, 0, 0, 0, 2.6, 0, GOUD).cilinderY(0, 0, 19, 19, 2.6, 0, GOUD);
        zuil = Mesh.bouwer().voxels(z, 0.5f, 0, 0, 0).klaar();
        Voxels k = vox();
        for (int x = -15; x <= 15; x++) {
            for (int zz = -15; zz <= 15; zz++) {
                double r = Math.sqrt((x + 0.5) * (x + 0.5) + (zz + 0.5) * (zz + 0.5));
                double a = Math.atan2(zz + 0.5, x + 0.5);
                double rand = 14 + Math.sin(a * 8) * 0.8;
                if (r > rand) {
                    continue;
                }
                int y = (int) Math.round(5 - r * 0.32);
                int sector = (int) Math.floor((a + Math.PI) / (Math.PI * 2) * 16);
                k.zet(x, y, zz, r > rand - 1.2 ? GOUD : sector % 2 == 0 ? ROZE : WOL);
                if (r > rand - 2.2) {
                    k.zet(x, y - 1, zz, r > rand - 1.2 ? GOUD : sector % 2 == 0 ? ROZE : WOL);   // (the scalloped valance hangs a bit)
                }
            }
        }
        for (int i = 0; i < STOELEN; i++) {
            double a = Math.PI * 2 * (i + 0.5) / STOELEN;
            k.zet((int) Math.floor(12.8 * Math.cos(a)), -1, (int) Math.floor(12.8 * Math.sin(a)), LANTAARN);
        }
        k.bol(0, 7, 0, 1.6, 0, GOUD).blok(-1, 8, -1, 0, 9, 0, ROZE).zet(-1, 10, -1, MAGENTA).zet(0, 10, 0, MAGENTA);
        kap = Mesh.bouwer().voxels(k, 0.5f, 0, 0, 0).klaar();
        Voxels st = vox();
        st.blok(-2, 0, -2, 1, 0, 1, CU).blok(-2, 1, -2, 1, 3, -2, CU).blok(-2, 1, -2, -2, 1, 1, GOUD).blok(1, 1, -2, 1, 1, 1, GOUD);
        st.blok(-1, 1, -1, 0, 3, 0, ROZE).blok(-2, 2, -1, 1, 2, 0, ROZE).zet(-1, 4, -1, MAGENTA).zet(0, 4, -1, MAGENTA);
        st.zet(-1, 3, 1, ZWART).zet(0, 3, 1, ZWART);
        stoel = Mesh.bouwer().voxels(st, 0.25f, 0, 0, 0).klaar();
        ketting = Mesh.bouwer().staaf(0, 0, 0, 0, -1, 0, 0.07f, GOUD, 0xFFDDBB66, 0).klaar();
    }

    /** Turned angle (degrees) and speed (0..1) at time tt. */
    private static float[] draai(float tt) {
        int k = (int) Math.floor(tt / CYCLUS);
        float f = tt - k * CYCLUS, hoek, v;
        if (f < 5) {
            float u = f / 5;
            hoek = MAX * 5 * (u * u * u - u * u * u * u / 2);
            v = zacht(u);
        } else if (f < 25) {
            hoek = MAX * 2.5f + MAX * (f - 5);
            v = 1;
        } else if (f < 30) {
            float u = (f - 25) / 5;
            hoek = MAX * 22.5f + MAX * 5 * (u - (u * u * u - u * u * u * u / 2));
            v = 1 - zacht(u);
        } else {
            hoek = MAX * 25;
            v = 0;
        }
        return new float[]{(k * MAX * 25 + hoek) % 360f, v};
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        float[] d = draai(tt);
        float hoek = d[0], v = d[1];
        float zwaai = 40f * v * v;
        t.push().zet(0, 1, 0).draaiY(hoek * 0.5f).deel(zuil).pop();
        t.push().draaiY(hoek);
        float wiebel = (float) Math.sin(tt * 1.3f) * 1.5f * v;
        t.push().zet(0, KAP_Y, 0).draaiX(wiebel).deel(kap).pop();
        boolean fijn = t.dichtbij(64);
        for (int i = 0; i < STOELEN; i++) {
            float eigen = zwaai + (float) Math.sin(tt * 2.1f + i) * 3f * v;
            t.push().draaiY(i * 360f / STOELEN).zet(RAND, KAP_Y - 0.6f, 0).draaiZ(eigen);
            t.push().schaal(1, KETTING, 1).deel(ketting).pop();
            t.push().zet(0, -KETTING - 0.25f, 0).draaiY(90).deel(stoel).pop();
            t.pop();
            if (fijn) {
                double a = Math.PI * 2 * (i + 0.5) / STOELEN;
                t.halo((float) Math.cos(a) * 6.4f, KAP_Y - 0.25f, (float) Math.sin(a) * 6.4f, 0.8f, alfa(0xFFFFC060, 0.5f));
            }
        }
        t.pop();
        // the glowing column: a core and two spiral strands of beads climbing
        float gloed = 0.5f + 0.5f * v;
        t.zuil(0, 0, 1, 11, 0.55f, 6, alfa(VADS, 0.4f * gloed + 0.15f), alfa(VADS_WIT, 0.5f * gloed + 0.1f));
        if (fijn) {
            for (int sn = 0; sn < 2; sn++) {
                for (int i = 0; i < 8; i++) {
                    float f = (tt * (0.15f + 0.25f * v) + i / 8f) % 1f;
                    double a = f * Math.PI * 6 + sn * Math.PI + Math.toRadians(hoek * 0.5f);
                    t.blokje((float) Math.cos(a) * 1.15f, 1 + f * 10, (float) -Math.sin(a) * 1.15f, 0.1f, VADS);
                }
            }
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float tt = s.t + s.fase;
        float f = tt % CYCLUS;
        if (f >= 30) {
            return;
        }
        int noot = (int) Math.floor(tt / 0.3f);
        if (noot != s.be.geluidFase && dichtbij(s, level, 40)) {
            s.be.geluidFase = noot;
            int n = DEUNTJE[Math.floorMod(noot, DEUNTJE.length)];
            if (n >= 0) {
                Vec3 w = s.wereld(0, 3, 3);
                float pitch = (float) Math.pow(2, (n - 12) / 12.0);
                level.playLocalSound(w.x, w.y, w.z, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.AMBIENT, 0.9f, pitch, false);
                if (noot % 4 == 0) {
                    level.playLocalSound(w.x, w.y, w.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.AMBIENT, 0.7f, pitch * 0.5f, false);
                }
                Vec3 p = s.wereld((level.getRandom().nextInt(3) - 1), 5.4f, 3);
                level.addParticle(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, 0.05, 0);
            }
        }
    }
}
