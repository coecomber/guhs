package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;

/**
 * The look of the game things of zone 9 as plain boxes (no model files): floating beds, golden balls, the giant key, the chess pieces (guhs with a
 * hat per piece: the king a crown with a ball, the queen points, the tower a tower, the runner a mitre, the horse ears and a snout, the pawn nothing),
 * the mark on a square. Units: blocks; y = 0 is the floor; the front looks at -z.
 */
final class Z9Vorm {
    /** A box: corners in blocks and its colour. */
    private record Doos(float x1, float y1, float z1, float x2, float y2, float z2, int kleur) {
    }

    private static final int WIT_VACHT = 0xF7E6D0, WIT_BUIK = 0xFFF6EA, WIT_HOED = 0xF2C04A, ZWART_VACHT = 0x6A4A5E, ZWART_BUIK = 0x8A6A7C, ZWART_HOED = 0x4A2E7A;
    private static final int OOG = 0x2A1E22, NEUS = 0xF08CA8;
    private static final Map<Long, Z9Vorm> CACHE = new HashMap<>();

    private final List<Doos> dozen = new ArrayList<>();

    static Z9Vorm van(Z9Ding.Soort s, int kleur) {
        return CACHE.computeIfAbsent((long) s.ordinal() << 32 | kleur & 0xFFFFFFFFL, k -> maak(s, kleur));
    }

    private static int meng(int a, int b, float f) {
        int r = 0;
        for (int i = 0; i < 24; i += 8) {
            r |= Mth.clamp(Math.round(Mth.lerp(f, a >> i & 255, b >> i & 255)), 0, 255) << i;
        }
        return r;
    }

    /** A box round the middle (x, z), from y up, w wide, h high, d deep. */
    private Z9Vorm b(double x, double y, double z, double w, double h, double d, int kleur) {
        dozen.add(new Doos((float) (x - w / 2), (float) y, (float) (z - d / 2), (float) (x + w / 2), (float) (y + h), (float) (z + d / 2), kleur));
        return this;
    }

    private static Z9Vorm maak(Z9Ding.Soort s, int kleur) {
        Z9Vorm v = new Z9Vorm();
        switch (s) {
            case BED -> {
                v.b(0, 0, 0, 2.3, 0.22, 2.3, 0xB0805A).b(0, 0.22, 0, 2.15, 0.16, 2.15, 0xFFF6EA).b(0, 0.3, -0.35, 2.2, 0.14, 1.5, kleur);
                v.b(0, 0.36, 0.8, 1.4, 0.16, 0.5, 0xFFFFFF).b(0, 0.12, 1.12, 2.3, 0.62, 0.12, 0xC8946A).b(0, 0.42, -0.1, 2.21, 0.04, 0.3, meng(kleur, 0xFFFFFF, 0.5f));
                for (int i = -1; i <= 1; i += 2) {
                    v.b(i * 1.0, -0.12, -1.0, 0.3, 0.4, 0.3, 0x9A6C48).b(i * 1.0, -0.12, 1.0, 0.3, 0.8, 0.3, 0x9A6C48);
                }
            }
            case KUSSEN -> v.b(0, 0.02, 0, 1.45, 0.34, 1.2, kleur).b(0, 0.02, 0, 1.2, 0.34, 1.45, kleur).b(0, 0.0, 0, 1.2, 0.43, 1.2, meng(kleur, 0xFFFFFF, 0.25f))
                    .b(0, 0.42, 0, 0.18, 0.04, 0.18, 0xFFFFFF);
            case BAL -> {
                v.b(0, 0.12, 0, 1.0, 0.76, 1.0, kleur).b(0, 0, 0, 0.76, 1.0, 0.76, kleur).b(0, 0.12, 0, 1.06, 0.76, 0.76, meng(kleur, 0xFFFFFF, 0.15f));
                v.b(0, 0.12, 0, 0.76, 0.76, 1.06, meng(kleur, 0xFFFFFF, 0.15f)).b(-0.22, 1.0, 0, 0.12, 0.2, 0.12, kleur).b(0.22, 1.0, 0, 0.12, 0.2, 0.12, kleur);
                v.b(0, 1.18, 0, 0.56, 0.1, 0.12, kleur);
                v.b(-0.18, 0.56, -0.53, 0.1, 0.14, 0.03, OOG).b(0.18, 0.56, -0.53, 0.1, 0.14, 0.03, OOG).b(0, 0.36, -0.53, 0.3, 0.06, 0.03, 0xC8466A);
            }
            case SLEUTEL -> {
                v.b(0, 0.1, 0, 0.28, 0.28, 3.4, kleur).b(0, 0, 2.2, 1.6, 0.48, 0.3, kleur).b(0, 0, 1.2, 1.6, 0.48, 0.3, kleur);
                v.b(-0.65, 0, 1.7, 0.3, 0.48, 1.0, kleur).b(0.65, 0, 1.7, 0.3, 0.48, 1.0, kleur).b(0.45, 0.05, -1.5, 0.7, 0.38, 0.28, kleur).b(0.35, 0.05, -1.0, 0.5, 0.38, 0.24, kleur);
            }
            case VLAK -> {
                for (int i = -1; i <= 1; i += 2) {
                    v.b(i * 1.7, 0, 0, 0.24, 0.05, 3.64, kleur).b(0, 0, i * 1.7, 3.64, 0.05, 0.24, kleur);
                }
            }
            case STUK -> stuk(v, (char) kleur);
            default -> {
            }
        }
        return v;
    }

    private static void stuk(Z9Vorm v, char c) {
        boolean wit = c >= 'A' && c <= 'Z';
        int vacht = wit ? WIT_VACHT : ZWART_VACHT, buik = wit ? WIT_BUIK : ZWART_BUIK, hoed = wit ? WIT_HOED : ZWART_HOED;
        char t = Character.toUpperCase(c);
        double k = t == 'P' ? 0.72 : t == 'K' || t == 'Q' ? 1.1 : 1.0;      // (a pawn is small)
        // the foot of a chess piece
        v.b(0, 0, 0, 2.0 * k, 0.22, 2.0 * k, hoed).b(0, 0.22, 0, 1.7 * k, 0.18, 1.7 * k, meng(hoed, 0xFFFFFF, 0.3f));
        // a round guh on it: body, belly, paws, ears, snout
        double y = 0.4;
        v.b(0, y, 0, 1.36 * k, 1.1 * k, 1.12 * k, vacht).b(0, y + 0.12 * k, 0, 1.12 * k, 0.86 * k, 1.36 * k, vacht);
        v.b(0, y + 0.14 * k, -0.66 * k, 0.74 * k, 0.6 * k, 0.12 * k, buik);
        v.b(-0.36 * k, y - 0.02, -0.6 * k, 0.36 * k, 0.2 * k, 0.4 * k, vacht).b(0.36 * k, y - 0.02, -0.6 * k, 0.36 * k, 0.2 * k, 0.4 * k, vacht);
        v.b(0, y + 0.2 * k, 0.74 * k, 0.4 * k, 0.4 * k, 0.24 * k, buik);
        double h = y + 1.02 * k;
        v.b(0, h, -0.04 * k, 1.16 * k, 0.86 * k, 1.0 * k, vacht).b(0, h + 0.08 * k, -0.54 * k, 0.56 * k, 0.34 * k, 0.16 * k, buik).b(0, h + 0.3 * k, -0.64 * k, 0.18 * k, 0.12 * k, 0.08 * k, NEUS);
        v.b(-0.34 * k, h + 0.42 * k, -0.55 * k, 0.16 * k, 0.2 * k, 0.04 * k, OOG).b(0.34 * k, h + 0.42 * k, -0.55 * k, 0.16 * k, 0.2 * k, 0.04 * k, OOG);
        v.b(-0.3 * k, h + 0.52 * k, -0.57 * k, 0.06 * k, 0.07 * k, 0.04 * k, 0xFFFFFF).b(0.38 * k, h + 0.52 * k, -0.57 * k, 0.06 * k, 0.07 * k, 0.04 * k, 0xFFFFFF);
        v.b(-0.5 * k, h + 0.78 * k, 0, 0.32 * k, 0.26 * k, 0.2 * k, vacht).b(0.5 * k, h + 0.78 * k, 0, 0.32 * k, 0.26 * k, 0.2 * k, vacht);
        double top = h + 0.86 * k;
        switch (t) {
            case 'K' -> {
                v.b(0, top, 0, 0.86, 0.3, 0.86, hoed);
                for (int i = -1; i <= 1; i++) {
                    v.b(i * 0.34, top + 0.3, -0.34, 0.18, 0.2, 0.18, hoed).b(i * 0.34, top + 0.3, 0.34, 0.18, 0.2, 0.18, hoed);
                }
                v.b(0, top + 0.3, 0, 0.46, 0.26, 0.46, 0xC83A5A).b(0, top + 0.56, 0, 0.12, 0.44, 0.12, hoed).b(0, top + 0.72, 0, 0.36, 0.12, 0.12, hoed);
            }
            case 'Q' -> {
                v.b(0, top, 0, 0.9, 0.2, 0.9, hoed);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    v.b(Math.sin(a) * 0.38, top + 0.2, Math.cos(a) * 0.38, 0.14, 0.34, 0.14, hoed).b(Math.sin(a) * 0.38, top + 0.54, Math.cos(a) * 0.38, 0.12, 0.12, 0.12, 0xF08CC0);
                }
                v.b(0, top + 0.2, 0, 0.3, 0.46, 0.3, 0xF08CC0);
            }
            case 'R' -> {
                v.b(0, top - 0.06, 0, 0.92, 0.5, 0.92, hoed).b(0, top + 0.44, 0, 1.08, 0.16, 1.08, hoed);
                for (int i = -1; i <= 1; i++) {
                    for (int j = -1; j <= 1; j++) {
                        if (i != 0 || j != 0) {
                            v.b(i * 0.42, top + 0.6, j * 0.42, 0.24, 0.24, 0.24, (i + j) % 2 == 0 ? hoed : meng(hoed, 0xFFFFFF, 0.3f));
                        }
                    }
                }
            }
            case 'B' -> v.b(0, top - 0.04, 0, 0.74, 0.3, 0.6, hoed).b(0, top + 0.26, 0, 0.56, 0.32, 0.46, hoed).b(0, top + 0.58, 0, 0.32, 0.26, 0.3, hoed).b(0, top + 0.84, 0, 0.16, 0.16, 0.16, 0xFFFFFF)
                    .b(0, top + 0.1, -0.31, 0.1, 0.5, 0.04, 0xC83A5A).b(0, top + 0.28, -0.25, 0.34, 0.1, 0.06, 0xC83A5A);
            case 'N' -> {
                v.b(0, top - 0.1, 0.12, 0.62, 0.62, 0.7, hoed).b(0, top + 0.02, -0.42, 0.46, 0.36, 0.56, hoed).b(0, top + 0.5, 0.3, 0.16, 0.2, 0.5, meng(hoed, 0x000000, 0.35f));
                v.b(-0.2, top + 0.5, 0.0, 0.14, 0.26, 0.14, hoed).b(0.2, top + 0.5, 0.0, 0.14, 0.26, 0.14, hoed);
                v.b(-0.32, top + 0.26, -0.1, 0.03, 0.12, 0.12, OOG).b(0.32, top + 0.26, -0.1, 0.03, 0.12, 0.12, OOG);
            }
            default -> v.b(0, top, 0, 0.34, 0.14, 0.34, hoed);
        }
    }

    void teken(PoseStack.Pose pose, VertexConsumer vc, int licht) {
        for (Doos d : dozen) {
            vlak(pose, vc, licht, d, d.x1, d.y2, d.z1, d.x1, d.y2, d.z2, d.x2, d.y2, d.z2, d.x2, d.y2, d.z1, 0, 1, 0);
            vlak(pose, vc, licht, d, d.x1, d.y1, d.z2, d.x1, d.y1, d.z1, d.x2, d.y1, d.z1, d.x2, d.y1, d.z2, 0, -1, 0);
            vlak(pose, vc, licht, d, d.x2, d.y2, d.z1, d.x2, d.y1, d.z1, d.x1, d.y1, d.z1, d.x1, d.y2, d.z1, 0, 0, -1);
            vlak(pose, vc, licht, d, d.x1, d.y2, d.z2, d.x1, d.y1, d.z2, d.x2, d.y1, d.z2, d.x2, d.y2, d.z2, 0, 0, 1);
            vlak(pose, vc, licht, d, d.x1, d.y2, d.z1, d.x1, d.y1, d.z1, d.x1, d.y1, d.z2, d.x1, d.y2, d.z2, -1, 0, 0);
            vlak(pose, vc, licht, d, d.x2, d.y2, d.z2, d.x2, d.y1, d.z2, d.x2, d.y1, d.z1, d.x2, d.y2, d.z1, 1, 0, 0);
        }
    }

    private static void vlak(PoseStack.Pose pose, VertexConsumer vc, int licht, Doos d, float... q) {
        int kleur = 0xFF000000 | d.kleur;
        float nx = q[12], ny = q[13], nz = q[14];
        for (int i = 0; i < 4; i++) {
            vc.addVertex(pose, q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).setColor(kleur).setUv(i == 0 || i == 1 ? 0.02f : 0.98f, i == 0 || i == 3 ? 0.02f : 0.98f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(pose, nx, ny, nz);
        }
    }
}
