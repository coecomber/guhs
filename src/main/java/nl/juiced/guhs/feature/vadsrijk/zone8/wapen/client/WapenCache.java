package nl.juiced.guhs.feature.vadsrijk.zone8.wapen.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhwinter.tekenen.TekenPixels;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Wapen;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.WapenVorm;
import nl.juiced.guhs.feature.vadsrijk.zone8.wapen.Z8WapenPayloads;

/**
 * The coats of arms on this client. {@link #RIJEN}: who has arms (always complete, from the server); the pictures are asked for when they are
 * to be drawn and kept as two dynamic textures each: the cut-out arms (32 x 32, see-through round the shape) and the cloak (the vanilla cape
 * sheet at four times its size, the arms on the outside). At most {@link #MAX} pictures = 192 textures, the least recently used go first. A new
 * version replaces the old one when it arrives. While the editor is open your own arms are its canvas ({@link #voorbeeld}).
 */
public final class WapenCache {
    public static final int MAX = 96;
    /** The cloak before its picture is here (and for anyone far away). */
    public static final Identifier KAAP_LEEG = Guhs.id("textures/vadsrijk/kleding/kaap_wapen.png");
    private static final long OPNIEUW_MS = 8_000;
    private static final int KW = 256, KH = 128;

    /** One picture: the arms, the cloak, and its two main colours (RGB). */
    public record Beeld(int versie, Identifier wapen, Identifier kaap, int kleur1, int kleur2) {
    }

    private static final Map<UUID, Z8WapenPayloads.Rij> RIJEN = new HashMap<>();
    private static final LinkedHashMap<UUID, Beeld> BEELDEN = new LinkedHashMap<>(64, 0.75f, true);
    private static final Map<UUID, Long> GEVRAAGD = new HashMap<>();
    private static List<UUID> ridders = List.of();
    private static Z8WapenPayloads.Staat staat = new Z8WapenPayloads.Staat(0, 0);

    @Nullable
    private static UUID voorbeeldVan;
    @Nullable
    private static Beeld voorbeeld;

    private WapenCache() {
    }

    // ---- from the server -----------------------------------------------------------------------------------------------------------------

    static void lijst(Z8WapenPayloads.Lijst l) {
        if (l.alles()) {
            RIJEN.clear();
        }
        for (Z8WapenPayloads.Rij r : l.rijen()) {
            if (r.versie() <= 0) {
                RIJEN.remove(r.maker());
                weg(r.maker());
            } else {
                RIJEN.put(r.maker(), r);
                GEVRAAGD.remove(r.maker());
            }
        }
        List<Z8WapenPayloads.Rij> k = new ArrayList<>(RIJEN.values());
        k.removeIf(r -> r.ridder() <= 0);
        k.sort(Comparator.comparingLong(Z8WapenPayloads.Rij::ridder).thenComparing(Z8WapenPayloads.Rij::maker));
        ridders = k.stream().map(Z8WapenPayloads.Rij::maker).toList();
    }

    static void data(Z8WapenPayloads.Data d) {
        GEVRAAGD.put(d.maker(), System.currentTimeMillis());
        int[] px = d.pixels().length == 0 ? null : Wapen.pakUit(d.pixels());
        if (px == null) {
            return;
        }
        weg(d.maker());
        BEELDEN.put(d.maker(), maak(d.maker().toString(), d.versie(), WapenVorm.van(d.vorm()), px));
        while (BEELDEN.size() > MAX) {
            weg(BEELDEN.keySet().iterator().next());
        }
    }

    static void staat(Z8WapenPayloads.Staat s) {
        staat = s;
    }

    static void wis() {
        for (UUID u : List.copyOf(BEELDEN.keySet())) {
            weg(u);
        }
        RIJEN.clear();
        GEVRAAGD.clear();
        ridders = List.of();
        staat = new Z8WapenPayloads.Staat(0, 0);
        stopVoorbeeld();
    }

    private static void weg(UUID u) {
        Beeld b = BEELDEN.remove(u);
        if (b != null) {
            laatLos(b);
        }
    }

    private static void laatLos(Beeld b) {
        Minecraft.getInstance().getTextureManager().release(b.wapen());
        Minecraft.getInstance().getTextureManager().release(b.kaap());
    }

    // ---- to draw -------------------------------------------------------------------------------------------------------------------------

    @Nullable
    public static Z8WapenPayloads.Rij rij(UUID u) {
        return RIJEN.get(u);
    }

    /** The picture of this account's arms; null when there is none, or not here yet (it is asked for). */
    @Nullable
    public static Beeld beeld(@Nullable UUID u) {
        if (u == null) {
            return null;
        }
        if (voorbeeld != null && u.equals(voorbeeldVan)) {
            return voorbeeld;
        }
        Z8WapenPayloads.Rij r = RIJEN.get(u);
        if (r == null) {
            return null;
        }
        Beeld b = BEELDEN.get(u);
        if (b == null || b.versie() < r.versie()) {
            long nu = System.currentTimeMillis();
            Long g = GEVRAAGD.get(u);
            if ((g == null || nu - g > OPNIEUW_MS) && Minecraft.getInstance().getConnection() != null) {
                GEVRAAGD.put(u, nu);
                ClientPacketDistributor.sendToServer(new Z8WapenPayloads.Vraag(u));
            }
        }
        return b;
    }

    /** The cloak's texture of this player. {@code ver}: too far away for a picture. */
    public static Identifier kaap(UUID u, boolean ver) {
        Beeld b = ver ? null : beeld(u);
        return b == null ? KAAP_LEEG : b.kaap();
    }

    /** Is the arm shield of this account on? (While drawing: always on yourself.) */
    public static boolean armschild(UUID u) {
        Z8WapenPayloads.Rij r = RIJEN.get(u);
        return r != null && r.armschild() || voorbeeld != null && u.equals(voorbeeldVan);
    }

    /** The n-th knight of the row of honour, or null. */
    @Nullable
    public static UUID ridder(int n) {
        return n < ridders.size() ? ridders.get(n) : null;
    }

    public static Z8WapenPayloads.Staat staat() {
        return staat;
    }

    /** Is this player drawing right now (the cloak shows in the editor's preview, worn or not)? */
    public static boolean tekent(UUID u) {
        return voorbeeld != null && u.equals(voorbeeldVan);
    }

    // ---- the editor's preview --------------------------------------------------------------------------------------------------------------

    static void voorbeeld(UUID u, WapenVorm vorm, int[] px) {
        stopVoorbeeld();
        voorbeeldVan = u;
        voorbeeld = maak("voorbeeld", 0, vorm, px);
    }

    static void stopVoorbeeld() {
        if (voorbeeld != null) {
            laatLos(voorbeeld);
        }
        voorbeeld = null;
        voorbeeldVan = null;
    }

    // ---- the pictures ----------------------------------------------------------------------------------------------------------------------

    private static Beeld maak(String naam, int versie, WapenVorm vorm, int[] px) {
        int[] k = kleuren(vorm, px);
        Identifier w = Guhs.id("dynamic/vr_z8_wapen/" + naam), c = Guhs.id("dynamic/vr_z8_wapen_kaap/" + naam);
        Minecraft mc = Minecraft.getInstance();
        mc.getTextureManager().register(w, new DynamicTexture(() -> "guhs z8 wapen", wapenBeeld(vorm, px)));
        mc.getTextureManager().register(c, new DynamicTexture(() -> "guhs z8 wapenkaap", kaapBeeld(vorm, px, k)));
        return new Beeld(versie, w, c, k[0], k[1]);
    }

    private static int pixel(WapenVorm vorm, int[] px, int x, int y) {
        return vorm.binnen(x, y) ? TekenPixels.toon(px[y * Wapen.N + x]) : 0;
    }

    private static NativeImage wapenBeeld(WapenVorm vorm, int[] px) {
        NativeImage img = new NativeImage(Wapen.N, Wapen.N, false);
        for (int y = 0; y < Wapen.N; y++) {
            for (int x = 0; x < Wapen.N; x++) {
                img.setPixel(x, y, pixel(vorm, px, x, y));
            }
        }
        return img;
    }

    /** The two colours used most (inside the cut-out, paper counts); a second one that differs enough, else the first one darker. */
    private static int[] kleuren(WapenVorm vorm, int[] px) {
        Map<Integer, Integer> tel = new HashMap<>();
        for (int y = 0; y < Wapen.N; y++) {
            for (int x = 0; x < Wapen.N; x++) {
                int p = pixel(vorm, px, x, y);
                if (p != 0) {
                    tel.merge(p & 0xF0F0F0, 1, Integer::sum);
                }
            }
        }
        List<Map.Entry<Integer, Integer>> l = new ArrayList<>(tel.entrySet());
        l.sort(Map.Entry.<Integer, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        int een = l.isEmpty() ? 0xD070A0 : l.get(0).getKey() | 0x080808;
        for (Map.Entry<Integer, Integer> e : l) {
            if (verschil(e.getKey(), een) > 90) {
                return new int[]{een, e.getKey() | 0x080808};
            }
        }
        return new int[]{een, donker(een, 0.6f)};
    }

    private static int verschil(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
    }

    static int donker(int rgb, float f) {
        return (int) ((rgb >> 16 & 255) * f) << 16 | (int) ((rgb >> 8 & 255) * f) << 8 | (int) ((rgb & 255) * f);
    }

    /** The cape sheet (64 x 32, times four): cloth in the first colour with a hem in the second, the arms on the outside face (1..11, 1..17). */
    private static NativeImage kaapBeeld(WapenVorm vorm, int[] px, int[] k) {
        NativeImage img = new NativeImage(KW, KH, false);
        for (int y = 0; y < KH; y++) {
            for (int x = 0; x < KW; x++) {
                boolean buiten = x >= 4 && x < 44 && y >= 4 && y < 68;
                int c = buiten ? k[0] : donker(k[0], 0.82f);
                int in = buiten ? Math.min(Math.min(x - 4, 43 - x), 67 - y) : 9;
                if (in < 2) {
                    c = k[1];
                } else if (in == 3) {
                    c = donker(k[0], 0.85f);
                } else if (buiten && (x + y * 3) % 7 == 0) {
                    c = donker(k[0], 0.94f);
                }
                img.setPixel(x, y, 0xFF000000 | c);
            }
        }
        for (int y = 0; y < Wapen.N; y++) {
            for (int x = 0; x < Wapen.N; x++) {
                int p = pixel(vorm, px, x, y);
                if (p != 0) {
                    img.setPixel(8 + x, 18 + y, p);
                } else if (rand(vorm, x, y)) {
                    img.setPixel(8 + x, 18 + y, 0xFF000000 | donker(k[0], 0.6f));
                }
            }
        }
        return img;
    }

    /** Just outside the cut-out: a thin shadow line. */
    private static boolean rand(WapenVorm vorm, int x, int y) {
        return x > 0 && vorm.binnen(x - 1, y) || x < Wapen.N - 1 && vorm.binnen(x + 1, y) || y > 0 && vorm.binnen(x, y - 1);
    }
}
