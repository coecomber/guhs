package nl.juiced.guhs.feature.vadsrijk.contra.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.client.StadClient;

/**
 * Z7-STAD: de automatenparade van de Klokspits (VASTELAND_REVAMP ronde 10: "klokkentoren met automatenparade op elk uur, in stilte
 * bevroren"). Six little copper guh automatons on a round brass track (r 4) in the reserved space of the tower: a drummer, a
 * trumpeter, a bell ringer, a dancer and two flag wavers. In silence they stand still in a row with dark eyes; once the Centrale is
 * awake, every hour of the Vadsrijk clock (and on the dev command) they ride a lap and a half, bobbing, with pink eyes, while a
 * little music box plays. Anchor = the middle of the track.
 */
final class KlokspitsModel extends Model {
    static final float SPOOR_R = 4f, DUUR = 22f;
    private static final int POPJES = 6;
    private Mesh spoor, lijf, kop, ogen, ogenUit, trom, bel, vlag;

    @Override
    void bouw() {
        Voxels sp = vox();
        sp.ringY(0, 0, 0, 0, SPOOR_R * 2 - 1.2, SPOOR_R * 2 + 1.2, GOUD);
        spoor = Mesh.bouwer().voxels(sp, 0.5f, 0, 1, 0).klaar();
        Voxels l = vox();
        l.blok(-1, 0, -1, 1, 2, 1, CUB).blok(-1, 0, -1, 1, 0, 1, CU).zet(0, 1, 2, GOUD);
        lijf = Mesh.bouwer().voxels(l, 0.25f, 0.5f, 0, 0.5f).klaar();
        Voxels k = vox();
        k.blok(-2, 0, -2, 2, 3, 2, ROZE).zet(-2, 4, 0, ROZE).zet(2, 4, 0, ROZE);
        kop = Mesh.bouwer().voxels(k, 0.25f, 0.5f, 0, 0.5f).klaar();
        Voxels o = vox();
        o.zet(-1, 2, 3, OOG).zet(1, 2, 3, OOG);
        ogen = Mesh.bouwer().voxels(o, 0.25f, 0.5f, 0, 0.5f).klaar();
        Voxels ou = vox();
        ou.zet(-1, 2, 3, ZWART).zet(1, 2, 3, ZWART);
        ogenUit = Mesh.bouwer().voxels(ou, 0.25f, 0.5f, 0, 0.5f).klaar();
        Voxels tr = vox();
        tr.ringZ(0, 1, 0, 0, 0, 1.6, ROZE_BETON);
        trom = Mesh.bouwer().voxels(tr, 0.25f, 0.5f, 0.5f, 0.5f).klaar();
        Voxels b = vox();
        b.blok(-1, 0, -1, 1, 1, 1, GOUD).zet(0, 2, 0, GOUD);
        bel = Mesh.bouwer().voxels(b, 0.25f, 0.5f, 0, 0.5f).klaar();
        Voxels v = vox();
        v.blok(0, 0, 0, 0, 6, 0, DONKER).blok(1, 4, 0, 3, 6, 0, MAGENTA);
        vlag = Mesh.bouwer().voxels(v, 0.25f, 0.5f, 0, 0.5f).klaar();
    }

    @Override
    void teken(Tekenaar t, Staat s) {
        t.push().zet(0, -0.5f, 0).deel(spoor).pop();
        float p = s.stil ? -1 : StadClient.paradeTijd(0);
        boolean loopt = p >= 0 && p < DUUR;
        for (int i = 0; i < POPJES; i++) {
            float x, z, yaw, bob = 0;
            if (loopt) {
                float f = Math.min(1, p / 2f) * Math.min(1, (DUUR - p) / 2f);
                double a = Math.PI * 2 * i / POPJES + p * 0.45 * f + Math.PI / 2;
                x = SPOOR_R * (float) Math.cos(a);
                z = SPOOR_R * (float) Math.sin(a);
                yaw = (float) Math.toDegrees(a);
                bob = (float) Math.abs(Math.sin(p * 6 + i)) * 0.25f;
            } else {
                // waiting in a row at the back of the track
                x = -2.5f + i;
                z = -SPOOR_R + 0.3f;
                yaw = 0;
            }
            t.push().zet(x, bob, z).draaiY(-yaw);
            t.deel(lijf);
            t.push().zet(0, 0.75f, 0).draaiY(loopt ? (float) Math.sin(p * 3 + i) * 25 : 0);
            t.deel(kop);
            t.deel(loopt ? ogen : ogenUit, loopt ? 0xF000F0 : t.licht, -1);
            t.pop();
            float arm = loopt ? (float) Math.sin(p * 9 + i) * 40 : 0;
            switch (i) {
                case 0 -> t.push().zet(0, 0.4f, 0.55f).draaiX(arm * 0.3f).deel(trom).pop();
                case 2 -> t.push().zet(0.45f, 0.5f + (loopt ? Math.abs((float) Math.sin(p * 4)) * 0.2f : 0), 0).deel(bel).pop();
                case 4, 5 -> t.push().zet(0.4f, 0.2f, 0).draaiZ(arm * 0.5f).deel(vlag).pop();
                default -> {
                }
            }
            t.pop();
            if (loopt && t.dichtbij(64)) {
                t.halo(x, 1.4f + bob, z, 0.5f, alfa(VADS, 0.4f));
            }
        }
    }

    @Override
    void tik(Staat s, ClientLevel level) {
        float p = StadClient.paradeTijd(0);
        if (p < 0 || p >= DUUR) {
            return;
        }
        if (level.getRandom().nextFloat() < 0.25f) {
            int[] noten = {0, 4, 7, 12, 7, 4, 5, 9};
            int n = noten[(int) (p * 2.5f) % noten.length];
            Vec3 w = s.wereld(0, 1.5f, 0);
            level.playLocalSound(w.x, w.y, w.z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.AMBIENT, 1.2f,
                    (float) Math.pow(2, (n - 12) / 12.0), false);
        }
        if (level.getRandom().nextFloat() < 0.1f) {
            Vec3 w = s.wereld((level.getRandom().nextFloat() - 0.5f) * 8, 2.5f, (level.getRandom().nextFloat() - 0.5f) * 8);
            level.addParticle(ParticleTypes.NOTE, w.x, w.y, w.z, level.getRandom().nextFloat(), 0, 0);
        }
    }
}
