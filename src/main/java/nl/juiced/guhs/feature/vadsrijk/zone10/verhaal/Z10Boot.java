package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Barrieres;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.BaanZitje;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Banen;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8Banen;

/**
 * The smuggler boat of De Glimgrot (VERHAAL10 4.2, 6.2 gl6; ZONE10_11 round 8): from the landing at the grate, through the Smokkelgeul under
 * the east flank, to De Uitmond on the Keizer side, and back. A one-way track of zone 8's {@link Banen} ({@code zone10_boot_heen} /
 * {@code zone10_boot_terug}, its seat {@link BaanZitje}), so the gully's per-player door ({@link Z10Barrieres#IN_BOOT}) lets you through only
 * in it. Open with {@link Z10Ids#VLAG_SMOKKELROUTE} (hq02). Action {@code zone10_boot:<uitmond|rooster>}. The track follows the anchors
 * {@code zone10_smokkelboot_rooster}, {@code zone10_rooster}, {@code zone10_uitmond}, {@code zone10_smokkelboot_uitmond} (land); a straight
 * line on the water in between until the land slice has the real gully (then: put its bends in {@code zone10_geul_1..n} anchors).
 */
public final class Z10Boot {
    static final String HEEN = "zone10_boot_heen", TERUG = "zone10_boot_terug";
    private static final Set<UUID> AAN_BOORD = ConcurrentHashMap.newKeySet();

    private Z10Boot() {
    }

    /** Common setup (both sides, so the trip's index is the same): the two tracks, and the gully's door says yes in the boat. */
    static void registreer() {
        List<Vec3> heen = punten();
        if (heen.size() >= 2) {
            Banen.voeg(HEEN, Banen.Soort.GLIJ, heen, "zone10_smokkelboot_uitmond", 9f, -0.25);
            List<Vec3> terug = new ArrayList<>(heen);
            java.util.Collections.reverse(terug);
            Banen.voeg(TERUG, Banen.Soort.GLIJ, terug, "zone10_smokkelboot_rooster", 9f, -0.25);
        }
        Z10Barrieres.IN_BOOT.add(Z10Boot::inBoot);
    }

    /** The landing, the grate, the bends of the gully (zone10_geul_1..), the mouth, the landing on the other side; on the water. */
    static List<Vec3> punten() {
        List<Vec3> l = new ArrayList<>();
        BlockPos a = Z10WereldPlekken.plek("zone10_smokkelboot_rooster"), r = Z10WereldPlekken.plek("zone10_rooster"), u = Z10WereldPlekken.plek("zone10_uitmond"),
                b = Z10WereldPlekken.plek("zone10_smokkelboot_uitmond");
        if (a == null || b == null) {
            return l;
        }
        l.add(Vec3.atBottomCenterOf(a));
        if (r != null) {
            l.add(Vec3.atBottomCenterOf(r));
        }
        for (int i = 1; i <= 32 && Z10WereldPlekken.plek("zone10_geul_" + i) != null; i++) {
            l.add(Vec3.atBottomCenterOf(Z10WereldPlekken.plek("zone10_geul_" + i)));
        }
        if (l.size() <= 2 && r != null && u != null) {   // (no bends known yet: a straight run, ten points)
            Vec3 v = Vec3.atBottomCenterOf(r), w = Vec3.atBottomCenterOf(u);
            for (int i = 1; i < 10; i++) {
                l.add(v.lerp(w, i / 10.0));
            }
        }
        if (u != null) {
            l.add(Vec3.atBottomCenterOf(u));
        }
        l.add(Vec3.atBottomCenterOf(b));
        return l;
    }

    static boolean inBoot(ServerPlayer p) {
        return p.getVehicle() instanceof BaanZitje z && z.rit().id().startsWith("zone10_boot");
    }

    static boolean open(ServerPlayer p) {
        return Questlog.vlag(p, Z10Ids.VLAG_SMOKKELROUTE);
    }

    /** {@code zone10_boot:<uitmond|rooster>}: on board towards there. Not open, or no ride here (a test level): straight to the other landing. */
    static void start(ServerPlayer p, String naar) {
        if (!open(p)) {
            Z10Verhaal.zeg(p, "boot.dicht", ChatFormatting.GRAY);
            return;
        }
        boolean heen = !naar.equals("rooster");
        Z10Verhaal.zeg(p, heen ? "boot.heen" : "boot.terug", ChatFormatting.DARK_AQUA);
        BaanZitje z = Banen.van(heen ? HEEN : TERUG) == null ? null : Z8Banen.start(p, heen ? HEEN : TERUG);
        if (z != null) {
            AAN_BOORD.add(p.getUUID());
            return;
        }
        Z10Verhaal.zet(p, Z10VerhaalPlekken.poi(heen ? "zone10_smokkelboot_uitmond" : "zone10_smokkelboot_rooster"), 0f);
        aangekomen(p, heen);
    }

    private static void aangekomen(ServerPlayer p, boolean heen) {
        AAN_BOORD.remove(p.getUUID());
        if (heen) {
            Z10Verhaal.zeg(p, "boot.uitmond", ChatFormatting.GRAY);
            if (Z10Haken.wachtOp(p, Z10Ids.MELD + ":meevaren")) {
                Z10Haken.meld(p, "meevaren");
            }
        } else if (Z10Haken.wachtOp(p, Z10Ids.MELD + ":terugvaren")) {
            Z10Haken.meld(p, "terugvaren");
        }
    }

    /** (every check, Z10Haken.verhaal) Getting on at a landing for the quest, and noticing the arrival. True = it asked something. */
    static boolean verhaal(ServerPlayer p) {
        if (AAN_BOORD.contains(p.getUUID()) && !inBoot(p)) {
            boolean heen = Z10Haken.bij(p, "zone10_smokkelboot_uitmond", 12);
            if (heen || Z10Haken.bij(p, "zone10_smokkelboot_rooster", 12)) {
                aangekomen(p, heen);
            } else {
                AAN_BOORD.remove(p.getUUID());
            }
            return false;
        }
        if (inBoot(p)) {
            return false;
        }
        String M = Z10Ids.MELD + ":";
        if (Z10Haken.wachtOp(p, M + "meevaren") && Z10Haken.bij(p, "zone10_smokkelboot_rooster", 5) && Z10Haken.probeer(p, "boot", 200)) {
            start(p, "uitmond");
            return true;
        }
        if (Z10Haken.wachtOp(p, M + "terugvaren") && Z10Haken.bij(p, "zone10_smokkelboot_uitmond", 5) && Z10Haken.probeer(p, "boot", 200)) {
            start(p, "rooster");
            return true;
        }
        return false;
    }

    static void vergeet(ServerPlayer p) {
        AAN_BOORD.remove(p.getUUID());
    }
}
