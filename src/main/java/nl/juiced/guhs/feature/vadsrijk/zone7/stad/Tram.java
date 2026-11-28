package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Z7-STAD: De Zweeftram (VASTELAND_REVAMP ronde 8 + 12: "tramrit over de daken, daarna snelreis binnen de stad", main step 3).
 * The cable is static in the tiles (ring r 131 round the Centrale, y 110); the cabins are {@link TramCabine}s. A stop is a tube-post
 * pillar at the ground spot of a halte ({@link StadPlekken#HALTE_PLEK}); right-click it:
 * <ul>
 *   <li>before {@code z7_stad:tram}: the tram stands still ("stil is snel", says Wijsneus);</li>
 *   <li>the first time after it: the round trip over the roofs (a full lap from this stop back to it), then meld
 *   {@code z7:tramrit};</li>
 *   <li>after that: fast travel to any other stop (the short way round the ring), or the round trip again.</li>
 * </ul>
 * Getting off halfway is not possible (sneaking does nothing in the cabin); a cabin that loses its rider puts them down at the
 * stop it was going to.
 */
public final class Tram {
    static final String SLEUTEL = "vr_z7stad_tram";
    static final String K = Z7Stad.K + "tram.";
    /** The ring: centre = the Centrale, radius, cable height; the cabin hangs this far below the cable. */
    static final double CX = Z7WereldPlekken.CENTRALE_X + 0.5, CZ = Z7WereldPlekken.CENTRALE_Z + 0.5;
    static final float R = 131f;
    static final double KABEL_Y = 110, HANG = 4.2;
    static final float SNEL = 16f, RONDRIT = 14f;
    static final int RONDE = 90, STOP = 99;

    private Tram() {
    }

    static void init() {
        Praat.luister(SLEUTEL, Tram::antwoord);
    }

    /** A spot on the ring (the cabin's floor) at angle a (radians; 0 = east, +pi/2 = south). */
    public static Vec3 opRing(double a) {
        return new Vec3(CX + R * Math.cos(a), KABEL_Y - HANG, CZ + R * Math.sin(a));
    }

    /** The ring angle of a stop (where its ground spot is, seen from the Centrale). */
    static float hoek(String halte) {
        BlockPos b = grond(halte);
        if (b == null) {
            return 0;
        }
        return (float) Math.atan2(b.getZ() + 0.5 - CZ, b.getX() + 0.5 - CX);
    }

    @Nullable
    static BlockPos grond(String halte) {
        String spot = StadPlekken.HALTE_PLEK.get(halte);
        return spot == null ? null : Z7WereldPlekken.plek(spot);
    }

    /** The stop whose angle is nearest (for a lost rider). */
    static String dichtste(double hoek) {
        String best = "station";
        double d = Double.MAX_VALUE;
        for (String h : StadPlekken.HALTE_PLEK.keySet()) {
            double x = Math.abs(Math.atan2(Math.sin(hoek - hoek(h)), Math.cos(hoek - hoek(h))));
            if (x < d) {
                d = x;
                best = h;
            }
        }
        return best;
    }

    // ---- the stop menu ---------------------------------------------------------------------------------------------------------

    private static final Map<java.util.UUID, String> BIJ = new java.util.concurrent.ConcurrentHashMap<>();

    /** A click on a stop pillar. */
    static void halte(ServerPlayer p, String halte) {
        if (!StadData.vlag(p, "tram")) {
            Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(null, K + "naam", K + "stil")));
            StadScenes.geluid(p, SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f, 0.5f);
            return;
        }
        BIJ.put(p.getUUID(), halte);
        List<Praat.Optie> o = new ArrayList<>();
        o.add(new Praat.Optie(RONDE, K + "rondrit"));
        if (StadData.vlag(p, "tramrit")) {
            int i = 0;
            for (String h : StadPlekken.HALTE_PLEK.keySet()) {
                if (!h.equals(halte)) {
                    o.add(new Praat.Optie(i, K + "naar." + h));
                }
                i++;
            }
        }
        o.add(new Praat.Optie(STOP, K + "blijf"));
        Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(null, K + "naam", StadData.vlag(p, "tramrit") ? K + "welkom" : K + "eerste",
                Component.translatable(K + "halte." + halte))), o.toArray(new Praat.Optie[0]));
    }

    private static void antwoord(ServerPlayer p, @Nullable Entity spreker, int optie) {
        String van = BIJ.remove(p.getUUID());
        if (van == null || optie < 0) {
            return;
        }
        if (optie == STOP) {
            Praat.sluit(p);
            return;
        }
        Praat.sluit(p);
        if (optie == RONDE) {
            rit(p, van, van, true);
            return;
        }
        List<String> l = new ArrayList<>(StadPlekken.HALTE_PLEK.keySet());
        if (optie >= 0 && optie < l.size()) {
            rit(p, van, l.get(optie), false);
        }
    }

    /** Starts a trip from one stop to another (rondrit: a full lap). Returns the cabin, or null. */
    @Nullable
    static TramCabine rit(ServerPlayer p, String van, String naar, boolean rondrit) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return null;
        }
        float a0 = hoek(van), a1 = hoek(naar);
        float boog;
        if (rondrit) {
            boog = (float) (Math.PI * 2);
        } else {
            boog = (float) Math.atan2(Math.sin(a1 - a0), Math.cos(a1 - a0));   // the short way round
            if (Math.abs(boog) < 0.05f) {
                boog = 0.05f;
            }
        }
        TramCabine c = Z7Stad.CABINE.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (c == null) {
            return null;
        }
        c.naarHalte = naar;
        c.rondrit = rondrit;
        c.zetRit(a0, boog, rondrit ? RONDRIT : SNEL, sl.getGameTime() + 10);
        sl.addFreshEntity(c);
        p.stopRiding();
        p.teleportTo(sl, c.getX(), c.getY() + 0.2, c.getZ(), java.util.Set.of(), p.getYRot(), p.getXRot(), true);
        p.startRiding(c, true, true);
        StadScenes.geluid(p, SoundEvents.BELL_BLOCK, 0.8f, 1.6f);
        p.sendSystemMessage(Component.translatable(rondrit ? K + "chat.rondrit" : K + "chat.rit", Component.translatable(K + "halte." + naar))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return c;
    }

    /** The trip is over: down to the stop's ground spot; the first round trip melds {@code z7:tramrit}. */
    static void aangekomen(ServerPlayer p, TramCabine c) {
        String naar = c.naarHalte != null ? c.naarHalte : dichtste(c.hoek(0));
        c.uit = true;
        p.stopRiding();
        neerzetten(p, naar);
        StadScenes.geluid(p, SoundEvents.BELL_BLOCK, 0.8f, 1.2f);
        if (!StadData.vlag(p, "tramrit")) {
            StadData.zetVlag(p, "tramrit", true);
            p.sendSystemMessage(Component.translatable(K + "chat.snelreis").withStyle(ChatFormatting.GOLD));
        }
        if (c.rondrit) {
            NpcApi.meld(p, "z7", "tramrit");
        }
    }

    /** Puts a player on the ground at a stop. */
    static void neerzetten(ServerPlayer p, String halte) {
        BlockPos b = grond(halte);
        if (b == null || !(p.level() instanceof ServerLevel sl)) {
            return;
        }
        BlockPos zuil = StadPlekken.waar(sl.getServer(), "halte_" + halte);
        float yaw = p.getYRot();
        if (zuil != null) {
            yaw = (float) Math.toDegrees(Math.atan2(-(zuil.getX() - b.getX()), zuil.getZ() - b.getZ()));
        }
        p.teleportTo(sl, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, java.util.Set.of(), yaw, 0, true);
        p.fallDistance = 0;
    }

    /** A cabin's rider wants off halfway (sneak): not over the roofs. Called from the mount event. */
    static boolean magUitstappen(Entity rider, Entity cabine) {
        return !(cabine instanceof TramCabine c) || c.uit || c.isRemoved() || c.tijd(0) >= c.duur();
    }

    /** Logging out in a cabin: put down at the stop it was going to (never saved in the air). */
    static void uitgelogd(ServerPlayer p) {
        if (p.getVehicle() instanceof TramCabine c) {
            c.uit = true;
            String naar = c.naarHalte != null ? c.naarHalte : dichtste(c.hoek(0));
            p.stopRiding();
            neerzetten(p, naar);
            c.discard();
        }
    }
}
