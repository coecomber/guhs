package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Vector3f;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Bouwwerken;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;

/**
 * 08 De Zonnekroon: ~96 mirror "sunflowers" (heliostats) on short posts around the receiver tower (tower and posts are the frame).
 * By day every mirror turns so that it throws the sun onto the crown (its face halfway between the sun and the crown, the sun
 * from the world clock), a faint beam from each mirror to the crown, and the crown glows by how high the sun is; at night the
 * mirrors fold flat and the crown only smoulders. Within 24 blocks of the camera a detailed flower, further away a simple one.
 * ~120 mirrors on a field of radius 44 (the zone's meadow).
 */
final class ZonnekroonModel extends Model {
    private static final float ONTVANGER_Y = Bouwwerken.KROON_Y - 0.5f;
    private Mesh fijn, grof, kroon, orb;

    @Override
    void bouw() {
        Voxels v = vox();
        for (int x = -5; x <= 4; x++) {
            for (int z = -5; z <= 4; z++) {
                double r = Math.sqrt((x + 0.5) * (x + 0.5) + (z + 0.5) * (z + 0.5)), a = Math.atan2(z + 0.5, x + 0.5);
                if (r <= 3.3) {
                    v.zet(x, 0, z, IJS);
                    v.zet(x, -1, z, CU);
                } else if (r <= 4.2 + 0.9 * Math.max(0, Math.cos(a * 8))) {
                    v.zet(x, 0, z, Math.cos(a * 8) > 0.3 ? GEEL : GOUD);
                }
            }
        }
        v.blok(-1, -3, -1, 0, -2, 0, GOUD);
        fijn = Mesh.bouwer().voxels(v, 0.18f, 0, 0, 0).klaar();
        Voxels g = vox();
        g.blok(-1, 0, -1, 1, 0, 1, IJS).zet(0, 0, -2, GOUD).zet(0, 0, 2, GOUD).zet(-2, 0, 0, GOUD).zet(2, 0, 0, GOUD);
        grof = Mesh.bouwer().voxels(g, 0.5f, 0.5f, 0.5f, 0.5f).klaar();
        Voxels k = vox();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            k.lijn(3 * Math.cos(a), 0.5, 3 * Math.sin(a), 6 * Math.cos(a), 3.5, 6 * Math.sin(a), 0, i % 2 == 0 ? GOUD : GEEL);
        }
        k.ringY(0, 0, 0, 0, 2, 3.4, GOUD);
        kroon = Mesh.bouwer().voxels(k, 0.5f, 0, 0, 0).klaar();
        orb = Mesh.bouwer().bol(0, 0, 0, 1.3f, 1.3f, 1.3f, 12, 18, WIT, (x, y, z) -> 0xFFFFE6B0, 15).klaar();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        float tt = s.t + s.fase;
        double a = s.dag / 24000.0 * Math.PI * 2;
        float zonHoog = (float) Math.sin(a);
        float zon = Math.max(0, Math.min(1, zonHoog * 3));
        // sun direction in the machine's own frame (east = +x in the world)
        double y = Math.toRadians(-s.yaw()), c = Math.cos(y), sn = Math.sin(y);
        float wx = (float) Math.cos(a), wy = zonHoog;
        Vector3f zonDir = new Vector3f((float) (wx * c), wy, (float) (-wx * sn)).normalize();
        boolean dicht = t.dichtbij(64);
        Vector3f n = new Vector3f();
        int straal = alfa(0xFFFFE8C8, 0.10f * zon);
        for (int i = 0; i < Bouwwerken.SPIEGELS.size(); i++) {
            int[] p = Bouwwerken.SPIEGELS.get(i);
            float px = p[0], pz = p[1], py = Bouwwerken.SPIEGEL_Y;
            Vector3f naar = new Vector3f(-px, ONTVANGER_Y - py, -pz).normalize();
            if (zon > 0) {
                n.set(zonDir).add(naar).normalize();
                n.lerp(new Vector3f(0, 1, 0).add(naar.x * 0.3f, 0, naar.z * 0.3f).normalize(), 1 - zon).normalize();
            } else {
                n.set(naar.x * 0.3f, 1, naar.z * 0.3f).normalize();
            }
            float wiebel = (float) Math.sin(tt * 0.7f + i) * 1.5f;
            // per mirror: the detailed flower only within 24 blocks of the camera
            float kx = s.kijk.x - px, ky = s.kijk.y - py, kz = s.kijk.z - pz;
            Mesh kop = kx * kx + ky * ky + kz * kz < 24 * 24 ? fijn : grof;
            t.push().zet(px, py, pz).richt(n.x, n.y, n.z).draaiY(wiebel * 10).deel(kop).pop();
            if (zon > 0.05f && (dicht || i % 2 == 0)) {
                t.balk(px + n.x * 0.2f, py + n.y * 0.2f, pz + n.z * 0.2f, 0, ONTVANGER_Y, 0, 0.35f, straal, alfa(straal, 1.6f));
            }
        }
        float gloed = 0.25f + 0.75f * zon;
        t.push().zet(0, Bouwwerken.KROON_Y - 2.9f, 0).draaiY(tt * 9f).deel(kroon).pop();
        float puls = 0.9f + 0.1f * (float) Math.sin(tt * 1.7f);
        t.push().zet(0, ONTVANGER_Y, 0).schaal(puls, puls, puls).deel(orb, 0xF000F0, -1).pop();
        t.halo(0, ONTVANGER_Y, 0, (2.5f + 4f * zon) * puls, alfa(0xFFFFC070, 0.35f + 0.5f * gloed));
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        if (level.getRandom().nextFloat() < 0.2f) {
            Vec3 w = s.wereld((level.getRandom().nextFloat() - 0.5f) * 3, ONTVANGER_Y + (level.getRandom().nextFloat() - 0.5f) * 3,
                    (level.getRandom().nextFloat() - 0.5f) * 3);
            level.addParticle(ParticleTypes.END_ROD, w.x, w.y, w.z, 0, 0.02, 0);
        }
    }
}
