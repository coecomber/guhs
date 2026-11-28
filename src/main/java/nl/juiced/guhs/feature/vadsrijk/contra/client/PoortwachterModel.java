package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 13 De Poortwachter: a giant friendly guh automaton knee-deep in the canal by the Zuidpoort. Legs and barrel torso are the frame;
 * moving: the big pink head (turns to the player near him, blinks, breathes), his right arm (-x at facing south) turning the
 * crank of the bridge winch on the pier west of him (8 s of cranking every 45 s), the left arm holding up a swinging lantern
 * and waving at a player who comes close, a glowing chest core. Anchor = the canal's top water block; the water reaches his knees.
 */
final class PoortwachterModel extends Model {
    private static final float NEK_Y = 14f;
    /** Crank side (-x: his right hand, toward the bridge winch on the pier west of him) and lantern side (+x). */
    private static final float[] SCHOUDER_R = {-3.9f, 11.2f, 0}, SCHOUDER_L = {3.9f, 11.2f, 0};
    private static final float[] SLINGER = {-8.6f, 10f, 0f};
    private static final float CYCLUS = 45f, DRAAIEN = 8f;
    private Mesh hoofd, ogen, leden, arm, gewricht, slinger, lantaarn;

    @Override
    void bouw() {
        Voxels v = vox();
        for (int x = -9; x <= 8; x++) {
            for (int y = 0; y <= 11; y++) {
                for (int z = -7; z <= 6; z++) {
                    boolean rx = x == -9 || x == 8, ry = y == 0 || y == 11, rz = z == -7 || z == 6;
                    if ((rx ? 1 : 0) + (ry ? 1 : 0) + (rz ? 1 : 0) >= 2) {
                        continue;   // (rounded edges)
                    }
                    v.zet(x, y, z, ROZE);
                }
            }
        }
        // eye sockets (gold rims, the glowing eyes are their own part), magenta brows, cheeks and mouth
        for (int s : new int[]{-1, 1}) {
            int x0 = s < 0 ? -8 : 2, x1 = s < 0 ? -3 : 7;
            v.blok(x0, 3, 6, x1, 8, 6, GOUD);
            v.blok(x0 + 1, 9, 6, x1 - 1, 9, 6, MAGENTA);
            v.blok(s < 0 ? -9 : 7, 1, 6, s < 0 ? -8 : 8, 2, 6, MAGENTA);
            // ears with orange tips
            int ex = s < 0 ? -7 : 4;
            v.blok(ex, 12, -1, ex + 2, 16, 0, MAGENTA).blok(ex, 17, -1, ex + 2, 17, 0, TERRA).blok(ex + 1, 18, -1, ex + 1, 18, 0, TERRA);
        }
        v.blok(-2, 1, 6, 1, 1, 6, MAGENTA);
        v.blok(-1, 12, -4, 0, 14, -3, CUB).zet(-1, 15, -4, GOUD);   // a little steam pipe
        hoofd = Mesh.bouwer().voxels(v, 0.5f, 0, 0, 0).klaar();
        Voxels o = vox();
        o.blok(-7, 4, 7, -4, 7, 7, OOG).blok(3, 4, 7, 6, 7, 7, OOG);
        o.zet(-5, 6, 8, WIT).zet(4, 6, 8, WIT);
        ogen = Mesh.bouwer().voxels(o, 0.5f, 0, 0, 0, 0, 0, 0, true).klaar();
        Voxels l = vox();
        l.blok(-7, 4, 7, -4, 7, 7, ROZE_BETON).blok(3, 4, 7, 6, 7, 7, ROZE_BETON);
        leden = Mesh.bouwer().voxels(l, 0.5f, 0, 0, 0).klaar();
        arm = Mesh.bouwer().staaf(0, 0, 0, 0, 1, 0, 1.0f, CUO, 0xFFFFFFFF, 0).klaar();
        gewricht = Mesh.bouwer().bol(0, 0, 0, 0.75f, 0.75f, 0.75f, 8, 12, GOUD, (x, y, z) -> 0xFFFFFFFF, 0).klaar();
        Voxels sl = vox();
        sl.ringX(0, 0, 0, 0, 3.0, 3.9, GOUD);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            sl.lijn(0.5, 3.4 * Math.cos(a), 3.4 * Math.sin(a), 0.5, 0, 0, 0, CU);
        }
        sl.blok(-2, -1, -1, 1, 0, 0, CUB);
        slinger = Mesh.bouwer().voxels(sl, 0.5f, 0.5f, 0, 0).klaar();
        Voxels la = vox();
        la.blok(-2, 0, -2, 1, 0, 1, CUB).blok(-2, 5, -2, 1, 5, 1, CUB).blok(-1, 6, -1, 0, 6, 0, GOUD);
        for (int x : new int[]{-2, 1}) {
            for (int z : new int[]{-2, 1}) {
                la.blok(x, 1, z, x, 4, z, CU);
            }
        }
        la.blok(-1, 1, -1, 0, 4, 0, OOG);
        lantaarn = Mesh.bouwer().voxels(la, 0.5f, 0, 6, 0).klaar();
    }

    private void lid(Tekenaar t, float[] a, float[] b) {
        float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        t.push().zet(a[0], a[1], a[2]).richt(dx, dy, dz).schaal(1, len, 1).deel(arm).pop();
        t.push().zet(b[0], b[1], b[2]).deel(gewricht).pop();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        // ---- head: look at the player when he is near, else look around slowly ----
        float doelYaw, doelPitch;
        float hx = s.kijk.x, hy = s.kijk.y - (NEK_Y + 3), hz = s.kijk.z;
        float hor = (float) Math.sqrt(hx * hx + hz * hz);
        if (hor < 40 && hor > 1.5f) {
            doelYaw = Math.max(-65, Math.min(65, (float) Math.toDegrees(Math.atan2(hx, hz))));
            doelPitch = Math.max(-25, Math.min(20, (float) Math.toDegrees(Math.atan2(-hy, hor))));
        } else {
            doelYaw = (float) Math.sin(tt * 0.15f) * 30f;
            doelPitch = 5f;
        }
        long nu = (long) (tt * 1000);
        float dt = s.be.kijkTijd == Long.MIN_VALUE ? 1f : Math.max(0, Math.min(0.5f, (nu - s.be.kijkTijd) / 1000f));
        s.be.kijkTijd = nu;
        float k = 1 - (float) Math.exp(-dt * 2.2f);
        boolean slaapt = s.stil;   // Z7-STAD: asleep for this player until he greets them (step 1): head down, eyes shut, still
        if (slaapt) {
            s.be.kijkYaw = 0;
            s.be.kijkPitch = 24;
        } else {
            s.be.kijkYaw += (doelYaw - s.be.kijkYaw) * k;
            s.be.kijkPitch += (doelPitch - s.be.kijkPitch) * k;
        }
        float adem = (float) Math.sin(tt * 0.8f) * 0.08f;
        boolean knipper = slaapt || (tt % 4.7f) < 0.16f;
        t.push().zet(0, NEK_Y + adem, 0).draaiY(s.be.kijkYaw).draaiX(s.be.kijkPitch).zet(0, 0, 0.3f);
        t.deel(hoofd);
        if (knipper) {
            t.deel(leden);
        } else {
            t.deel(ogen, 0xF000F0, -1);
        }
        t.pop();
        // ---- right arm: the bridge crank ----
        float fase = tt % CYCLUS;
        int ronde = (int) Math.floor(tt / CYCLUS);
        float slag = ronde * 720f + 720f * zacht(fase / DRAAIEN);
        float brug = nl.juiced.guhs.feature.vadsrijk.zone7.stad.client.StadClient.brugStand(0);
        if (brug >= 0) {
            slag = tt * 160f;   // Z7-STAD: the arrival scene: he winds the bridge down by hand
        }
        float c = (float) Math.toRadians(slag);
        float[] hand = {SLINGER[0] + 0.9f, SLINGER[1] + 1.6f * (float) Math.sin(c), SLINGER[2] + 1.6f * (float) Math.cos(c)};
        t.push().zet(SLINGER[0], SLINGER[1], SLINGER[2]).draaiX(-slag).deel(slinger).pop();
        float[] elR = {(SCHOUDER_R[0] + hand[0]) / 2 - 0.4f, (SCHOUDER_R[1] + hand[1]) / 2 - 1.6f, (SCHOUDER_R[2] + hand[2]) / 2 + 1.0f};
        t.push().zet(SCHOUDER_R[0], SCHOUDER_R[1], SCHOUDER_R[2]).deel(gewricht).pop();
        lid(t, SCHOUDER_R, elR);
        lid(t, elR, hand);
        // ---- left arm: lantern up, waving when a player is close ----
        boolean zwaai = !slaapt && hor < 24 && (tt % 14f) < 3.2f;
        float zw = zwaai ? (float) Math.sin((tt % 14f) * 7f) : 0;
        float[] handL = {6.6f + zw * 1.3f, 16.2f + (zwaai ? 1.2f : 0) + adem, 1.4f};
        float[] elL = {6.2f, 12.6f, 1.2f};
        t.push().zet(SCHOUDER_L[0], SCHOUDER_L[1], SCHOUDER_L[2]).deel(gewricht).pop();
        lid(t, SCHOUDER_L, elL);
        lid(t, elL, handL);
        float slingerHoek = (float) Math.sin(tt * 1.7f) * 10f + zw * 25f;
        t.push().zet(handL[0], handL[1] - 0.6f, handL[2]).draaiZ(slingerHoek).deel(lantaarn).pop();
        double sh = Math.toRadians(slingerHoek);
        float lx = handL[0] + (float) Math.sin(sh) * 2.0f, ly = handL[1] - 0.6f - (float) Math.cos(sh) * 2.0f;
        t.halo(lx, ly, handL[2], 2.2f, alfa(0xFFFFC060, 0.55f));
        // ---- chest core ----
        float puls = 0.7f + 0.3f * (float) Math.sin(tt * 2.4f);
        t.halo(0, 8.5f, 2.6f, 2.0f * puls, alfa(VADS, 0.7f));
        t.blokje(0, 8.5f, 2.2f, 0.6f * puls, alfa(VADS_WIT, 0.6f));
        BrugDeel.teken(t, s);   // Z7-STAD: the lowering bridge deck east of him (only during the arrival scene)
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float tt = s.t + s.fase;
        if (level.getRandom().nextFloat() < 0.04f) {
            Vec3 w = s.wereld(-0.5f, NEK_Y + 8.2f, -1.8f);
            level.addParticle(ParticleTypes.CLOUD, w.x, w.y, w.z, 0, 0.12, 0);
        }
        float fase = tt % CYCLUS;
        if (fase < DRAAIEN && level.getRandom().nextFloat() < 0.12f) {
            Vec3 w = s.wereld(SLINGER[0], SLINGER[1], SLINGER[2]);
            level.playLocalSound(w.x, w.y, w.z, SoundEvents.CHAIN_STEP, SoundSource.AMBIENT, 0.6f, 0.6f, false);
        }
        if (level.getRandom().nextFloat() < 0.2f) {
            int kant = level.getRandom().nextBoolean() ? 2 : -2;
            Vec3 w = s.wereld(kant + (level.getRandom().nextFloat() - 0.5f) * 3, 1.0f, (level.getRandom().nextFloat() - 0.5f) * 3);
            level.addParticle(ParticleTypes.SPLASH, w.x, w.y, w.z, 0, 0.05, 0);
        }
    }
}
