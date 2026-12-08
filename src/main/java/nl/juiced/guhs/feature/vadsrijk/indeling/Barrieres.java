package nl.juiced.guhs.feature.vadsrijk.indeling;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;

/**
 * T-WERELD: the barriers between the zones of the island sea (WERELDINDELING §3, W-1: passable ONLY by airship). The terrain does
 * most of it (sheer spires of the Splinterwand, the Wolkenkloof channel, the open sea with currents, the grey mist); this is the
 * soft, invisible push-back on top: a player (or the mount / boat / glider he is on) outside every zone's free area is pushed
 * back towards the nearest zone, with bubbles/cloud puffs and one line on the action bar. Never a hard wall: only when someone
 * gets far into a gap (a fast glider, a dev teleport into the sea) is he put back at his last free spot.
 * <p>Exempt: creative/spectator, scenes ({@link RijkScenes}), entities/vehicles tagged {@link #TAG_VRIJ}, and every
 * {@link #VRIJSTELLING} predicate (t-luchtschip registers its airship ride there).
 */
public final class Barrieres {
    private Barrieres() {
    }

    /** Players or vehicles with this tag are never pushed (the airship, a scripted ride). */
    public static final String TAG_VRIJ = "guhs_luchtschip";
    /** Extra exemptions (t-luchtschip: "is this player on an airship flight?"). */
    public static final List<Predicate<ServerPlayer>> VRIJSTELLING = new CopyOnWriteArrayList<>();
    /**
     * z10-contract: a place that is shut for ONE player (a per-player door: zone10.Z10Barrieres). Null = free for him here; else the
     * barrier's id (its line: {@code vadsrijk.indeling.barriere.<soort>}) and where he goes when no last free spot is known.
     */
    public interface PerSpeler {
        @javax.annotation.Nullable
        Dicht dicht(ServerPlayer p, double x, double y, double z);
    }

    public record Dicht(String soort, @javax.annotation.Nullable Vec3 uit) {
    }

    /** Per-player doors (add only); asked before the free areas, for every player who is not exempt. */
    public static final List<PerSpeler> PER_SPELER = new CopyOnWriteArrayList<>();
    /** Dev switch ({@code /guhs vadsrijk indeling barriere uit}). */
    public static volatile boolean aan = true;

    /** A free area: superellipse (p 4) round (cx, cz) with half axes rx/rz, optionally only from y {@code vanafY} up. */
    public record Vrij(String zone, double cx, double cz, double rx, double rz, int vanafY) {
        public double maat(double x, double z) {
            double a = Math.abs(x - cx) / rx, b = Math.abs(z - cz) / rz;
            return Math.pow(a * a * a * a + b * b * b * b, 0.25);
        }

        public boolean bevat(double x, double y, double z) {
            return y >= vanafY && maat(x, z) <= 1.0;
        }
    }

    /**
     * The free areas (land + a swimming margin). Between them lie the barriers: zone 1 / zone 2 meet only across the Splinterwand
     * band (z ~ -680..-790), zone 2 / zone 3 across the Wolkenkloof channel (x ~ 1034..1104), zone 3 / zone 4 across the Wolkenval
     * (x ~ 1704..1765), Knuffelkamp / zone 1 across the Zoete-Zeestroom.
     */
    public static final List<Vrij> VRIJ = List.of(
            new Vrij("kamp", -373, 996, 205, 200, -64),
            // 1.10.9: the Ambachtseiland (1.10.4, tools/vadsrijk/kamp/ambachtseiland.py: centre -610,1030, land ~152x128 plus the
            // Vissteiger on the west coast). The camp area above ends at x ~-578, so the islet and its bridge lay in the
            // "Zoete-Zeestroom" and pushed every walker back ("alleen een luchtschip komt hier voorbij").
            new Vrij("kamp_ambachtseiland", -610, 1030, 110, 95, -64),
            new Vrij("z1", 0, -20, 715, 660, -64),
            new Vrij("z1_zw", -560, 600, 120, 110, -64),          // the south-west peninsula
            new Vrij("z1_schildpad", 520, 720, 90, 90, -64),      // the turtle island off the south-east coast
            // 1.10.2: the water between the south-east coast and the turtle island (a zone-1 secret, geheim_schildpad 524,76,722).
            // The two areas above only touched in one point (~520, 630): between them lay a 30-40 block strip of "current"
            // that pushed every swimmer / boat back to the coast. This lane joins them (x ~380..560, z ~580..700).
            new Vrij("z1_schildpad_vaarweg", 470, 640, 90, 60, -64),
            new Vrij("z2", 704, -1143, 330, 395, -64),
            new Vrij("z3", 1404, -576, 300, 300, -64),
            new Vrij("z3_werf", 1655, -827, 115, 115, -64),
            new Vrij("z4", 2184, -491, 426, 270, -64),           // (T-INT: fitted to t-z4wereld's real islands, clouds excluded: max 0.947; the Wolkenval stays a barrier)
            new Vrij("z5", 2795, -520, 420, 200, 150),
            new Vrij("z6", 3730, -760, 470, 330, -64),            // U-Z6WERELD: Het Zijdeland (the mainland west coast x ~3292; De Roze Kliffen + de Zijdewind across the strait)
            new Vrij("z7", 4000, -2048, 490, 460, -64),           // zone 7 Vadswatt (relocated, continent layout; closed by the gate)
            new Vrij("z8", 5184, -352, 660, 500, -64),            // zone 8 Het Ridderrijk (only while it is open: GrauweNevel.dicht)
            new Vrij("z9", 5952, -1248, 430, 460, -64),           // zone 9 Het Opengeslagen Boek (likewise)
            new Vrij("z10", 5248, -2912, 600, 820, -64),          // zone 10 De Holle Berg (likewise; the Keizerzone in its north-east corner stays forbidden)
            new Vrij("z11", 6144, -3264, 700, 760, -64),          // zone 11 Het Keizerrijk (likewise; its walls are per player: zone11.Z11Barrieres)
            new Vrij("proeftuin", 3096, 3096, 140, 140, -64));

    /** The whole island sea: outside it nothing is pushed (far dev spots, gametests). */
    public static boolean inZeegebied(double x, double z) {
        // U-Z6WERELD: x 3500 -> 4700 (zone 6 + its sea); zone 7: z -1900 -> -2752; 1.11 continent: the whole Grote Vasteland
        // (ZeeVulling's box: x up to 7167, z from -4288)
        return x > -1300 && x < ZeeVulling.MAX_X + 1 && z > ZeeVulling.MIN_Z && z < 1700;
    }

    private static final Map<UUID, Vec3> LAATST_VRIJ = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MELDING = new ConcurrentHashMap<>();

    public static boolean vrij(double x, double y, double z) {
        return vrij(x, y, z, true);
    }

    /**
     * @param nevel false: ignore the Grauwe nevel and the closed paradise ({@link GrauweNevel}; ops may pass those, not the rest)
     */
    public static boolean vrij(double x, double y, double z, boolean nevel) {
        if (VastelandVorm.verboden(x, y, z)) {         // 1.11: the Keizerzone + the paradise ring (tunnels/pass excepted)
            return false;
        }
        if (nevel && GrauweNevel.paradijsDicht(x, y, z)) {   // Ronde 19: Het Verborgen Paradijs is closed for now
            return false;
        }
        if (!inZeegebied(x, z)) {
            return true;
        }
        for (Vrij v : VRIJ) {
            if (v.bevat(x, y, z) && !GrauweNevel.dicht(v.zone())) {   // (z8: a later zone's free area only counts once the zone is open)
                return true;
            }
        }
        // 1.11: the whole mainland (+ a swimming margin) is ONE free area; Ronde 19: trimmed by the Grauwe nevel
        return VastelandVorm.vrij(x, z) && !(nevel && GrauweNevel.inNevel(x, z));
    }

    /** The nearest free area to x/y/z (by how far outside it you are, relative to its size). */
    public static Vrij dichtste(double x, double y, double z) {
        Vrij best = VRIJ.get(1);
        double bd = Double.MAX_VALUE;
        for (Vrij v : VRIJ) {
            if (GrauweNevel.dicht(v.zone())) {
                continue;
            }
            double d = (v.maat(x, z) - 1) * Math.min(v.rx(), v.rz()) + (y < v.vanafY() ? v.vanafY() - y : 0);
            if (d < bd) {
                bd = d;
                best = v;
            }
        }
        return best;
    }

    /** Which barrier you are in (for the message): by the two nearest zones and the height. */
    public static String soort(double x, double y, double z, boolean inWater) {
        if (VastelandVorm.inGebied(x, z)) {             // 1.11 continent
            if (VastelandVorm.inKeizer(x, z)) {
                return "keizer";
            }
            if (VastelandVorm.inRing(x, y, z)) {
                return "bergring";
            }
            if (GrauweNevel.paradijsDicht(x, y, z)) {       // Ronde 19
                return "paradijs";
            }
            if (VastelandVorm.vrij(x, z) && GrauweNevel.inNevel(x, z)) {
                return "nevel";
            }
            if (x > 3330 && !VastelandVorm.vrij(x, z)) {
                return "vasteland";
            }
        }
        if (x > 4150 && x < 4288 && z > -1250 && z < -300) {   // (z8: never on the strip to Het Ridderrijk)          // U-Z6WERELD: east of the Zijdeland (zone 7 later)
            return "oostgrens";
        }
        if (x > 3060 && x < 3330 && z > -1150 && z < -360) {   // U-Z6WERELD: the strait between Hoogvads and the Roze Kliffen
            return "zijdewind";
        }
        if (!inWater && y > 100) {
            return "wind";
        }
        if (x > 2380 && z > -420) {
            return "mist";
        }
        if (z < -640 && z > -820 && x < 1000) {
            return "wand";
        }
        if (x > 1000 && x < 1130 && z < -300) {
            return "kloof";
        }
        if (x > 1650 && x < 1800) {
            return "wolkenval";
        }
        return "stroming";
    }

    static boolean vrijgesteld(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || RijkScenes.bezig(p) || p.entityTags().contains(TAG_VRIJ)) {
            return true;
        }
        Entity v = p.getRootVehicle();
        if (v != p && v.entityTags().contains(TAG_VRIJ)) {
            return true;
        }
        for (Predicate<ServerPlayer> f : VRIJSTELLING) {
            if (f.test(p)) {
                return true;
            }
        }
        return false;
    }

    /** Ronde 19: ops pass the Grauwe nevel and the closed paradise (like the zone gate), not the older barriers. */
    static boolean opVrij(ServerPlayer p) {
        return GrauweNevel.opsVrij && p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /** Every 4 ticks from the server tick. */
    static void tik(MinecraftServer server, long t) {
        if (!aan || t % 4 != 0) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            controleer(sl, p, t);
        }
    }

    /** One player (public for the gametests): true when he was pushed back or put back. */
    public static boolean controleer(ServerLevel sl, ServerPlayer p, long t) {
        if (vrijgesteld(p)) {
            return false;
        }
        double x = p.getX(), y = p.getY(), z = p.getZ();
        for (PerSpeler h : PER_SPELER) {   // z10: a per-player door (the cat flap, the smugglers' gully, rubble): straight back
            Dicht d = h.dicht(p, x, y, z);
            if (d != null) {
                terugPerSpeler(sl, p, t, d);
                return true;
            }
        }
        if (vrij(x, y, z) || opVrij(p) && vrij(x, y, z, false)) {
            if (t % 20 == 0) {
                LAATST_VRIJ.put(p.getUUID(), p.position());
            }
            return false;
        }
        duw(sl, p, t);
        return true;
    }

    /** z10: back to the last free spot (or the door's own way out; else he stays and only hears the line). */
    private static void terugPerSpeler(ServerLevel sl, ServerPlayer p, long t, Dicht d) {
        Vec3 terug = LAATST_VRIJ.get(p.getUUID());
        if (terug == null) {
            terug = d.uit();
        }
        if (terug != null) {
            if (p.getRootVehicle() != p) {
                p.stopRiding();
            }
            p.teleport(new TeleportTransition(sl, terug, Vec3.ZERO, p.getYRot(), p.getXRot(), TeleportTransition.DO_NOTHING));
        }
        meld(p, d.soort(), t, terug != null);
    }

    /** Tests: set (or with null forget) the last free spot. */
    public static void zetLaatstVrij(ServerPlayer p, @javax.annotation.Nullable Vec3 v) {
        if (v == null) {
            LAATST_VRIJ.remove(p.getUUID());
        } else {
            LAATST_VRIJ.put(p.getUUID(), v);
        }
    }

    private static void duw(ServerLevel sl, ServerPlayer p, long t) {
        double x = p.getX(), y = p.getY(), z = p.getZ();
        if (VastelandVorm.verboden(x, y, z) || GrauweNevel.paradijsDicht(x, y, z) || (x > 3330 && VastelandVorm.inGebied(x, z))) {
            duwVasteland(sl, p, t);
            return;
        }
        Vrij v = dichtste(x, y, z);
        double buiten = (v.maat(x, z) - 1) * Math.min(v.rx(), v.rz());
        Vec3 terug = LAATST_VRIJ.get(p.getUUID());
        Entity rijdt = p.getRootVehicle();
        if (buiten > 60 && terug != null) {          // far into a gap (fast glider, teleport): back to the last free spot
            if (rijdt != p) {
                p.stopRiding();
            }
            p.teleport(new TeleportTransition(sl, terug, Vec3.ZERO, p.getYRot(), p.getXRot(), TeleportTransition.DO_NOTHING));
            meld(p, soort(x, y, z, p.isInWater()), t, true);
            return;
        }
        Vec3 naar = new Vec3(v.cx() - x, 0, v.cz() - z);
        if (naar.lengthSqr() < 1e-4) {
            return;
        }
        double kracht = 0.32 + Math.min(0.5, buiten / 60.0);
        Vec3 duw = naar.normalize().scale(kracht);
        Entity e = rijdt != p ? rijdt : p;
        Vec3 dm = e.getDeltaMovement();
        double vy = dm.y;
        if (!p.isInWater() && y > 70 && (p.isFallFlying() || rijdt != p)) {
            vy = Math.min(vy, -0.08);                   // the wind muur pushes gliders and flying mounts down and back
        }
        e.setDeltaMovement(dm.x * 0.4 + duw.x, vy, dm.z * 0.4 + duw.z);
        e.hurtMarked = true;
        p.hurtMarked = true;
        String s = soort(x, y, z, p.isInWater());
        if (t % 8 == 0) {
            if (p.isInWater()) {
                sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, x, y + 0.3, z, 14, 0.8, 0.4, 0.8, 0.05);
                sl.sendParticles(ParticleTypes.SPLASH, x, y + 1, z, 10, 0.8, 0.2, 0.8, 0.1);
            } else if (s.equals("zijdewind")) {               // U-Z6WERELD: warm wind with blossom and silk threads
                sl.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 1, z, 12, 1.4, 0.8, 1.4, 0.02);
                sl.sendParticles(ParticleTypes.END_ROD, x, y + 1.2, z, 2, 1.0, 0.5, 1.0, 0.01);
            } else if (s.equals("mist") || s.equals("oostgrens")) {
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 1, z, 6, 1.5, 0.6, 1.5, 0.01);
            } else {
                sl.sendParticles(ParticleTypes.CLOUD, x, y + 1, z, 8, 1.0, 0.5, 1.0, 0.05);
            }
        }
        meld(p, s, t, false);
    }

    /**
     * 1.11 continent: the Keizerzone, the paradise ring and the sea off the mainland push you back the way you came (towards your
     * last free spot): the ring and the Keizer wall are a hard border (a teleport back when you got more than 24 blocks in),
     * never a slow drift towards some zone centre on the other side of the continent.
     */
    private static void duwVasteland(ServerLevel sl, ServerPlayer p, long t) {
        double x = p.getX(), y = p.getY(), z = p.getZ();
        Vec3 terug = LAATST_VRIJ.get(p.getUUID());
        Entity rijdt = p.getRootVehicle();
        String s = soort(x, y, z, p.isInWater());
        Vec3 naar;
        if (terug != null) {
            naar = new Vec3(terug.x - x, 0, terug.z - z);
            if (naar.lengthSqr() > 24 * 24 || (s.equals("bergring") && y > terug.y + 12)) {
                if (rijdt != p) {
                    p.stopRiding();
                }
                p.teleport(new TeleportTransition(sl, terug, Vec3.ZERO, p.getYRot(), p.getXRot(), TeleportTransition.DO_NOTHING));
                meld(p, s, t, true);
                return;
            }
        } else if (s.equals("nevel") || s.equals("paradijs")) {
            // Ronde 19, no free spot known (a login or a teleport into it): deep in the nevel or anywhere in the closed paradise ->
            // put on the nearest playable ground (the paradise: just outside the west tunnel); near the nevel's edge -> pushed back
            boolean nevel = s.equals("nevel");
            if (!nevel || GrauweNevel.diepte(x, z) < -24) {
                double[] q = nevel ? GrauweNevel.terugPunt(x, z, 10) : GrauweNevel.paradijsUitgang();
                int bx = (int) Math.floor(q[0]), bz = (int) Math.floor(q[1]);
                Vec3 v = new Vec3(bx + 0.5, sl.getChunk(bx >> 4, bz >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx & 15, bz & 15) + 1,
                        bz + 0.5);
                if (rijdt != p) {
                    p.stopRiding();
                }
                p.teleport(new TeleportTransition(sl, v, Vec3.ZERO, p.getYRot(), p.getXRot(), TeleportTransition.DO_NOTHING));
                LAATST_VRIJ.put(p.getUUID(), v);
                meld(p, s, t, true);
                return;
            }
            double[] r = GrauweNevel.terugRichting(x, z);
            naar = new Vec3(r[0], 0, r[1]);
        } else if (s.equals("keizer")) {
            naar = new Vec3(x - VastelandVorm.KEIZER_X, 0, z - VastelandVorm.KEIZER_Z);   // (no free spot known: out of the zone)
        } else if (s.equals("bergring")) {
            double[] r = VastelandVorm.ring(x, z);
            double uit = r[0] > (r[1] + r[2]) / 2 ? 1 : -1;
            naar = new Vec3((x - VastelandVorm.RING_X) * uit, 0, (z - VastelandVorm.RING_Z) * uit);
        } else {
            naar = new Vec3(5000 - x, 0, -1800 - z);                                         // the sea off the coast: to the land
        }
        if (naar.lengthSqr() < 1e-4) {
            return;
        }
        Entity e = rijdt != p ? rijdt : p;
        Vec3 duw = naar.normalize().scale(0.45);
        Vec3 dm = e.getDeltaMovement();
        e.setDeltaMovement(dm.x * 0.3 + duw.x, Math.min(dm.y, s.equals("vasteland") ? dm.y : 0.0), dm.z * 0.3 + duw.z);
        e.hurtMarked = true;
        p.hurtMarked = true;
        if (t % 8 == 0) {
            if (p.isInWater()) {
                sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, x, y + 0.3, z, 14, 0.8, 0.4, 0.8, 0.05);
            } else if (s.equals("keizer")) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 1, z, 8, 1.0, 0.6, 1.0, 0.01);
            } else if (s.equals("nevel")) {                   // Ronde 19: thick grey wisps
                sl.sendParticles(ParticleTypes.WHITE_SMOKE, x, y + 1, z, 10, 1.4, 0.8, 1.4, 0.01);
                sl.sendParticles(ParticleTypes.CLOUD, x, y + 1, z, 4, 1.2, 0.6, 1.2, 0.02);
            } else if (s.equals("paradijs")) {               // a little sparkle: it IS a paradise
                sl.sendParticles(ParticleTypes.END_ROD, x, y + 1.2, z, 3, 0.8, 0.5, 0.8, 0.01);
                sl.sendParticles(ParticleTypes.CLOUD, x, y + 1, z, 4, 1.0, 0.5, 1.0, 0.03);
            } else {
                sl.sendParticles(ParticleTypes.CLOUD, x, y + 1, z, 8, 1.0, 0.5, 1.0, 0.05);
            }
        }
        meld(p, s, t, false);
    }

    private static void meld(ServerPlayer p, String soort, long t, boolean nu) {
        Long vorig = MELDING.get(p.getUUID());
        if (!nu && vorig != null && t - vorig < 60) {
            return;
        }
        MELDING.put(p.getUUID(), t);
        p.sendOverlayMessage(Component.translatable(sleutel(soort, t)).withStyle(switch (soort) {
            case "nevel" -> ChatFormatting.GRAY;
            case "paradijs" -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.AQUA;
        }));
    }

    /** Ronde 19: the nevel has {@value #NEVEL_REGELS} lines that take turns. */
    public static final int NEVEL_REGELS = 3;

    /** The lang key of a barrier's message. */
    public static String sleutel(String soort, long t) {
        return "vadsrijk.indeling.barriere." + soort + (soort.equals("nevel") ? "." + (1 + Math.floorMod(t / 60, NEVEL_REGELS)) : "");
    }

    static void vergeet(UUID id) {
        LAATST_VRIJ.remove(id);
        MELDING.remove(id);
    }
}
