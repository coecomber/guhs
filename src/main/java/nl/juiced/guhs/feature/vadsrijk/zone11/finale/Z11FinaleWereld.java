package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 finale, what stays in the world:
 * <ul>
 *   <li><b>The Keizer's head at the throne balcony</b> (BOUWPLAN11 2.5, B9): a client model that breathes and opens one eye once a minute, on the
 *       anchor {@link #KOP_PLEK} of the land4 slice (no anchor = no head: nothing guessed in another slice's building). Per viewer: only players
 *       who have not satisfied him see it ({@link Z11Figuur#broadcastToPlayer}); his back is kleur's decor.</li>
 *   <li><b>The kitten on Knuffelkamp</b> (VERHAAL11 4.7, BESLOTEN V4): in the evening by Kok Knapperkorst's campfire, for players who finished the
 *       zone ({@code zone11_klaar}) or saw the credits; it only says "...nog eentje?" and runs away when you come too close (back a little later).
 *       Its spot: {@link #KATJE_PLEK} if Knuffelkamp's places have it (request), else beside {@code kampvuur_kamp}. By day it is gone.</li>
 *   <li>The door of the troondeur ({@link Z11Finale#deur}).</li>
 * </ul>
 */
public final class Z11FinaleWereld {
    public static final String KOP_PLEK = "zone11_keizer_kop", KATJE_PLEK = "zone11_katje";
    public static final int OOG_ELKE = 1200, OOG_OPEN = 40, KATJE_BIJ = 3, KATJE_ZEG = 9;
    @Nullable
    static UUID kop, katje;
    static long katjeTerug;
    static final Map<UUID, Long> GEZEGD = new HashMap<>();
    /** Players whose na_de_aftiteling is playing: the kitten is there for them, day or night. */
    static final Map<UUID, Long> VOOR = new HashMap<>();

    private Z11FinaleWereld() {
    }

    static boolean katjeVoor(ServerPlayer p) {
        return Questlog.vlag(p, Z11Ids.VLAG_KLAAR) || Z11FinaleData.gezien(p, "aftiteling") || VOOR.containsKey(p.getUUID());
    }

    static void katjeVoor(ServerLevel sl, ServerPlayer p) {
        VOOR.put(p.getUUID(), sl.getGameTime() + Z11FinaleScenes.duur("na_de_aftiteling") + 40);
    }

    static boolean nacht(ServerLevel sl) {
        long t = nl.juiced.guhs.world.GuhTime.timeOfDay(sl);
        return t >= 12500 && t <= 23400;
    }

    @Nullable
    static Vec3 katjePlek(ServerLevel sl) {
        BlockPos b = WereldPlekken.plek(KATJE_PLEK);
        if (b == null) {
            BlockPos vuur = WereldPlekken.plek("kampvuur_kamp");
            if (vuur == null) {
                return null;
            }
            b = vuur.offset(-3, 0, 2);
            sl.getChunk(b);
            b = new BlockPos(b.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()), b.getZ());
        }
        return Vec3.atBottomCenterOf(b);
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || sl.getGameTime() % 10 != 0) {
            return;
        }
        long nu = sl.getGameTime();
        for (ServerPlayer p : sl.players()) {
            Z11Finale.deur(p);
        }
        VOOR.values().removeIf(t -> t < nu);
        kopTick(sl, nu);
        katjeTick(sl, nu);
    }

    // ---- the head ---------------------------------------------------------------------------------------------------------------

    static void kopTick(ServerLevel sl, long nu) {
        BlockPos anker = Z11WereldPlekken.plek(KOP_PLEK);
        Z11Figuur f = kop != null && sl.getEntity(kop) instanceof Z11Figuur z ? z : null;
        boolean nodig = false;
        if (anker != null) {
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(anker) < 220 * 220 && !Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
                    nodig = true;
                    break;
                }
            }
        }
        if (!nodig || !sl.hasChunkAt(anker)) {
            if (f != null && (anker == null || nu % 200 == 0)) {
                f.discard();
                kop = null;
            }
            return;
        }
        if (f == null) {
            BlockPos m = Z11WereldPlekken.plek(Z11Ids.SCHAAL);
            Vec3 v = Vec3.atBottomCenterOf(anker);
            float yaw = m == null ? 0 : Z11FinaleKeizer.yawNaar(v, Vec3.atCenterOf(m));
            f = Z11Figuur.zet(sl, Z11Figuur.KOP, v, yaw, "adem");
            if (f == null) {
                return;
            }
            f.kijker = p -> !Questlog.vlag(p, Z11Ids.VLAG_KEIZER);
            kop = f.getUUID();
        }
        long fase = nu % OOG_ELKE;
        f.zetGloed(fase < OOG_OPEN ? 2 : 0);   // once a minute one red eye opens
    }

    // ---- the kitten ---------------------------------------------------------------------------------------------------------------

    static void katjeTick(ServerLevel sl, long nu) {
        Vec3 plek = katjePlek(sl);
        Z11Figuur f = katje != null && sl.getEntity(katje) instanceof Z11Figuur z ? z : null;
        boolean nodig = false;
        if (plek != null) {
            for (ServerPlayer p : sl.players()) {
                if (p.position().distanceToSqr(plek) < 80 * 80 && katjeVoor(p) && (nacht(sl) || VOOR.containsKey(p.getUUID()))) {
                    nodig = true;
                    break;
                }
            }
        }
        if (!nodig) {
            if (f != null) {
                sl.sendParticles(ParticleTypes.POOF, f.getX(), f.getY() + 0.4, f.getZ(), 6, 0.2, 0.2, 0.2, 0.01);
                f.discard();
                katje = null;
            }
            return;
        }
        if (f == null) {
            f = Z11Figuur.zet(sl, Z11Figuur.KATJE, plek, 160f, "zit");
            if (f == null) {
                return;
            }
            f.kijker = Z11FinaleWereld::katjeVoor;
            katje = f.getUUID();
        }
        boolean weg = f.position().distanceToSqr(plek) > 4;
        ServerPlayer dichtst = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : sl.players()) {
            if (!katjeVoor(p)) {
                continue;
            }
            double d = p.position().distanceToSqr(f.position());
            if (d < best) {
                best = d;
                dichtst = p;
            }
        }
        if (dichtst != null && best < KATJE_BIJ * KATJE_BIJ && f.naar == null) {   // too close: Mika's always run (and come back)
            Vec3 r = f.position().subtract(dichtst.position()).multiply(1, 0, 1);
            r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
            Vec3 doel = f.position().add(r.scale(10));
            doel = new Vec3(doel.x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(doel.x), (int) Math.floor(doel.z)), doel.z);
            f.naar = doel;
            f.vaart = 0.32;
            f.zetAnim("ren");
            katjeTerug = nu + 300;
            return;
        }
        if (weg && f.naar == null && nu >= katjeTerug) {
            f.naar = plek;
            f.vaart = 0.12;
            f.zetAnim("loop");
        }
        if (!weg && f.naar == null) {
            f.zetAnim("zit");
        }
        if (f.naar == null && weg && nu < katjeTerug) {
            f.zetAnim("zit");
        }
        for (ServerPlayer p : sl.players()) {   // it only ever says one thing
            if (katjeVoor(p) && p.position().distanceToSqr(f.position()) < KATJE_ZEG * KATJE_ZEG && nu - GEZEGD.getOrDefault(p.getUUID(), -10000L) > 600) {
                GEZEGD.put(p.getUUID(), nu);
                p.sendOverlayMessage(Component.translatable(Z11Finale.T + "katje.zegt").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            }
        }
    }
}
