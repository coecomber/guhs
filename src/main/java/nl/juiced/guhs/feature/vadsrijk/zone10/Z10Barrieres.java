package nl.juiced.guhs.feature.vadsrijk.zone10;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * z10-contract: the per-player barriers of De Holle Berg, through {@link Barrieres#PER_SPELER} (the same push-back and line as every
 * barrier). The Grenspas stays the only way on foot: (1) the Smokkelgeul (the underground river behind the grate of De Glimgrot) only in
 * the smuggler boat ({@link #IN_BOOT}: the verhaal slice's ride says yes; a ride tagged {@code Barrieres.TAG_VRIJ} is free anyway); (2) the
 * cat flap of De Grenspoort only with {@link Z10Ids#VLAG_LUIK} (hq08, the Duim ring), and behind it the Keizerzone stays closed
 * ({@code VastelandVorm.verboden}) until zone 11 opens it; (3) the rubble of Schacht 13 ({@link Z10Ids#VLAG_PUIN}), the heel door
 * ({@link Z10Ids#VLAG_HIEL}) and the gate of Schacht Nul ({@link Z10Ids#VLAG_SCHACHT_NUL}). Who logs in inside one goes to its nearest way
 * out (the boat's two landings: who logs out on the water comes back on a landing, never in the gully).
 * <p>The boxes are PROVISIONAL like the places (Z10WereldPlekken); the hall slices move them by moving the anchors.
 */
public final class Z10Barrieres {
    /** "Is this player in the smuggler boat?" (verhaal adds its ride; add only). */
    public static final List<Predicate<ServerPlayer>> IN_BOOT = new CopyOnWriteArrayList<>();

    private Z10Barrieres() {
    }

    public static boolean inBoot(ServerPlayer p) {
        for (Predicate<ServerPlayer> f : IN_BOOT) {
            if (f.test(p)) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos a(String id) {
        BlockPos b = Z10WereldPlekken.plek(id);
        if (b == null) {
            throw new IllegalStateException("zone10 anchor missing: " + id);
        }
        return b;
    }

    /** Once (Z10WereldRegistry): the contract's five per-player doors, then the hook. */
    public static void registreer() {
        if (Z10Deuren.van("zone10_geul") == null) {
            BlockPos r = a("zone10_rooster"), u = a("zone10_uitmond");
            Z10Deuren.voeg("zone10_geul", new BlockPos(r.getX() + 10, 46, Math.min(r.getZ(), u.getZ()) - 8),
                    new BlockPos(u.getX() - 10, 74, Math.max(r.getZ(), u.getZ()) + 18), "in de smokkelboot (na hq02)", Z10Barrieres::inBoot,
                    List.of(a("zone10_smokkelboot_rooster"), a("zone10_smokkelboot_uitmond")));
            BlockPos l = a("zone10_kattenluik");
            Z10Deuren.voeg("zone10_kattenluik", l.offset(-1, 0, -1), l.offset(1, 2, 1), "zone10:ringsloten met de ring van de Duim (hq08)",
                    p -> Questlog.vlag(p, Z10Ids.VLAG_LUIK), List.of(l.offset(-4, 0, 0)));
            BlockPos s = a("zone10_schacht13");
            Z10Deuren.voeg("zone10_puin", s.offset(-5, 0, -3), s.offset(1, 5, 3), "zone10:puin in hq04", p -> Questlog.vlag(p, Z10Ids.VLAG_PUIN),
                    List.of(s.offset(4, 0, 0)));
            BlockPos h = a("zone10_hiel");
            Z10Deuren.voeg("zone10_hiel", h.offset(-1, 0, -1), h.offset(1, 2, 1), "zone10:hiel in hq04", p -> Questlog.vlag(p, Z10Ids.VLAG_HIEL),
                    List.of(a("zone10_trap_onder")));
            BlockPos n = a("zone10_schacht_nul");
            Z10Deuren.voeg("zone10_schacht_nul", n.offset(-2, 0, -2), n.offset(2, 3, 0), "Bikkel neuriet na hq05 (zone10_kerker:open)",
                    p -> Questlog.vlag(p, Z10Ids.VLAG_SCHACHT_NUL), List.of(n.offset(0, 0, 5)));
        }
        if (!Barrieres.PER_SPELER.contains(HAAK)) {
            Barrieres.PER_SPELER.add(HAAK);
        }
    }

    static final Barrieres.PerSpeler HAAK = (p, x, y, z) -> {
        Z10Deuren.Deur d = Z10Deuren.dichtVoor(p, x, y, z);
        if (d == null) {
            return null;
        }
        Vec3 best = null;
        for (BlockPos b : d.uit()) {
            Vec3 v = Vec3.atBottomCenterOf(b);
            if (best == null || v.distanceToSqr(x, y, z) < best.distanceToSqr(x, y, z)) {
                best = v;
            }
        }
        return new Barrieres.Dicht(d.id(), best);
    };
}
