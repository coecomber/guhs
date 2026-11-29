package nl.juiced.guhs.feature.vadsrijk.geluid.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied;
import nl.juiced.guhs.world.GuhTime;

/**
 * Het Piep Paradijs: the sounds of its places (the beds and the missing music are {@link GebiedSfeerSpeler}/{@link GeluidSpeler}'s).
 * Client only and cheap: outside the basin it does one distance check a second; inside it looks once per 10 ticks at ~15 fixed points
 * and the brooks' polylines, plays at most {@link #MAX_LUSSEN} soft loops (the nearest of each kind) and now and then one little sound.
 * <ul>
 *   <li>loops: the waterfalls (heard from afar; up close the game's own waterfall rush takes over, so ours steps back), the brooks, the
 *   little mills and the Muisjesmolen, and in the evening the Blubs singing in the Zangkom (you hear it swell when you come closer);</li>
 *   <li>one-shots: mouse squeaks on the square, in the tea quarter and by the burrows (by day), clinking cups in the tea quarter,
 *   fairy chimes over the meadows and the lake at night.</li>
 * </ul>
 * Slider "wereldgeluiden" on top of Minecraft's "Omgeving"; the one-shots share the world sounds' pause ({@link WereldGeluiden#losVrij}).
 */
public final class PiepGeluiden {
    static final int MAX_LUSSEN = 3;
    private static final RandomSource R = RandomSource.create();

    /** A kind of loop: its sound, how far it carries, its volume at the spot, and when it sounds. */
    private record Soort(String id, double bereik, float vol, String plekken) {
    }

    private static final List<Soort> SOORTEN = List.of(
            new Soort("blubkoor", 44, 0.50f, "pp_zangkom"),
            new Soort("waterval", 64, 0.34f, "pp_anker_sluierval,pp_anker_bloesemval,pp_anker_oostval,pp_anker_heuvelval,pp_anker_fluisterval"),
            new Soort("molentje", 18, 0.30f, "pp_molen,pp_anker_molentje_1,pp_anker_molentje_2,pp_anker_molentje_3,pp_anker_molentje_4"),
            new Soort("beek", 13, 0.26f, ""));

    /** A place with little sounds: the spot, its radius, what, when (0 day, 1 night, 2 always until bedtime), the pause (ticks). */
    private record Los(String plek, int straal, String id, float vol, int wanneer, int pauze) {
    }

    private static final List<Los> LOSSE = List.of(
            new Los("pp_theewijkje", 42, "kopjes", 0.34f, 0, 110), new Los("pp_theetuin", 16, "kopjes", 0.30f, 0, 140),
            new Los("pp_theewijkje", 46, "piep", 0.30f, 0, 130), new Los("pp_muisjesplein", 34, "piep", 0.34f, 0, 100),
            new Los("pp_wortelholletjes", 50, "piep", 0.26f, 0, 190), new Los("pp_kraamkamer", 20, "piep", 0.28f, 0, 160),
            new Los("pp_muisjesplein", 34, "piep", 0.16f, 1, 420), new Los("pp_theewijkje", 46, "piep", 0.14f, 1, 420),
            new Los("pp_molen", 18, "molen", 0.22f, 0, 150),
            new Los("pp_wensboom", 60, "feetjes", 0.26f, 1, 120), new Los("pp_bloemenvelden", 50, "feetjes", 0.24f, 1, 160),
            new Los("pp_wolkenweide", 46, "feetjes", 0.24f, 1, 160));

    private static final Map<String, Lus> LUSSEN = new HashMap<>();
    private static final Map<Los, Integer> VOLGENDE = new HashMap<>();
    private static List<Vec3> beek = List.of();
    private static int klok;
    private static boolean binnen;
    @Nullable
    private static ClientLevel vorig;

    private PiepGeluiden() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        LocalPlayer p = mc.player;
        if (l != vorig) {
            vorig = l;
            wis();
        }
        if (l == null || p == null || mc.isPaused()) {
            return;
        }
        klok++;
        if (!binnen && klok % 20 != 0 || klok % 10 != 0) {
            return;
        }
        float vol = GeluidConfig.wereld();
        binnen = vol > 0 && Vadsrijk.in(l) && PiepGebied.in(p.getX(), p.getY(), p.getZ());
        if (!binnen) {
            LUSSEN.values().forEach(x -> x.doel = 0);
            LUSSEN.values().removeIf(AbstractTickableSoundInstance::isStopped);
            return;
        }
        long t = GuhTime.timeOfDay(l);
        boolean nacht = t > 13000 && t < 23000;
        lussen(mc, p, vol, t);
        losse(mc, p, vol, nacht);
    }

    // ---- the loops ---------------------------------------------------------------------------------------------------------------------

    /** The Blubs sing in the evening: from just before sunset until well into the night. */
    static boolean avond(long t) {
        return t > 11500 && t < 17500;
    }

    private static void lussen(Minecraft mc, LocalPlayer p, float vol, long t) {
        LUSSEN.values().removeIf(AbstractTickableSoundInstance::isStopped);
        int n = 0;
        for (Soort s : SOORTEN) {
            boolean mag = !s.id().equals("blubkoor") || avond(t);
            Vec3 plek = mag ? dichtst(s, p.position()) : null;
            double d = plek == null ? 1e9 : Math.sqrt(plek.distanceToSqr(p.getEyePosition()));
            float doel = plek == null || d >= s.bereik() || n >= MAX_LUSSEN ? 0 : sterkte(s, d) * vol;
            Lus lus = LUSSEN.get(s.id());
            if (doel < 0.004f) {
                if (lus != null) {
                    lus.doel = 0;
                }
                continue;
            }
            n++;
            if (lus == null) {
                lus = new Lus("pp.lus." + s.id(), plek);
                LUSSEN.put(s.id(), lus);
                lus.doel = doel;
                mc.getSoundManager().play(lus);
            } else {
                lus.doel = doel;
                lus.naar = plek;
            }
        }
    }

    /** Nothing at the edge of the range, softly rising; the waterfall steps back within 24 blocks (the game's own rush is there). */
    private static float sterkte(Soort s, double d) {
        double f = Math.pow(1 - d / s.bereik(), 1.6);
        if (s.id().equals("waterval") && d < 24) {
            f *= 0.35 + 0.65 * d / 24;
        }
        return (float) (s.vol() * f);
    }

    @Nullable
    private static Vec3 dichtst(Soort s, Vec3 o) {
        Vec3 best = null;
        double bd = (s.bereik() + 2) * (s.bereik() + 2);
        if (s.plekken().isEmpty()) {
            for (Vec3 v : beek()) {
                double dx = v.x - o.x, dz = v.z - o.z, d = dx * dx + dz * dz;
                if (d < bd) {
                    bd = d;
                    best = new Vec3(v.x, o.y, v.z);   // (a brook has no height of its own here: it runs at your feet)
                }
            }
            return best;
        }
        for (String id : s.plekken().split(",")) {
            BlockPos b = PiepGebied.plek(id);
            if (b != null) {
                double d = Vec3.atCenterOf(b).distanceToSqr(o);
                if (d < bd) {
                    bd = d;
                    best = Vec3.atCenterOf(b);
                }
            }
        }
        return best;
    }

    /** The brooks' polylines, a point every 4 blocks (once). */
    private static List<Vec3> beek() {
        if (beek.isEmpty()) {
            List<Vec3> l = new ArrayList<>();
            for (int[][] b : PiepGebied.BEEKJES) {
                for (int i = 0; i + 1 < b.length; i++) {
                    double len = Math.hypot(b[i + 1][0] - b[i][0], b[i + 1][1] - b[i][1]);
                    int n = Math.max(1, (int) (len / 4));
                    for (int k = 0; k < n; k++) {
                        double f = k / (double) n;
                        l.add(new Vec3(Mth.lerp(f, b[i][0], b[i + 1][0]), 64, Mth.lerp(f, b[i][1], b[i + 1][1])));
                    }
                }
            }
            beek = List.copyOf(l);
        }
        return beek;
    }

    // ---- the little sounds ---------------------------------------------------------------------------------------------------------------

    private static void losse(Minecraft mc, LocalPlayer p, float vol, boolean nacht) {
        if (!WereldGeluiden.losVrij()) {
            return;
        }
        for (int i = 0, start = R.nextInt(LOSSE.size()); i < LOSSE.size(); i++) {
            Los s = LOSSE.get((start + i) % LOSSE.size());
            if ((s.wanneer() == 1) != nacht || klok < VOLGENDE.getOrDefault(s, 0)) {
                continue;
            }
            BlockPos b = PiepGebied.plek(s.plek());
            if (b == null) {
                continue;
            }
            double dx = p.getX() - b.getX(), dz = p.getZ() - b.getZ();
            if (dx * dx + dz * dz > s.straal() * s.straal()) {
                continue;
            }
            VOLGENDE.put(s, klok + s.pauze() + R.nextInt(s.pauze()));
            WereldGeluiden.losGebruikt();
            double a = R.nextDouble() * Math.PI * 2, d = 4 + R.nextDouble() * 7;
            speel(mc, s.id(), new Vec3(p.getX() + Math.cos(a) * d, p.getY() + 0.5 + R.nextDouble() * 1.5, p.getZ() + Math.sin(a) * d), s.vol() * vol);
            return;
        }
    }

    private static void speel(Minecraft mc, String id, Vec3 c, float v) {
        mc.getSoundManager().play(new SimpleSoundInstance(GeluidSpeler.event("pp.los." + id), SoundSource.AMBIENT, v, 0.94f + R.nextFloat() * 0.14f, R,
                c.x, c.y, c.z));
    }

    // ---- dev -----------------------------------------------------------------------------------------------------------------------------

    /** Dev: one of our sounds in front of you (a loop: 8 s of it). */
    static void voorbeeld(String id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) {
            return;
        }
        Vec3 c = p.getEyePosition().add(p.getLookAngle().scale(4));
        if (nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepSfeer.LUSSEN.contains(id)) {
            Lus l = new Lus("pp.lus." + id, c);
            l.doel = 0.4f;
            l.leven = 160;
            mc.getSoundManager().play(l);
        } else {
            speel(mc, id, c, 0.5f);
        }
    }

    static void info() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        LUSSEN.forEach((id, x) -> sb.append(id).append(' ').append(Math.round(x.doel * 100)).append("%  "));
        p.sendSystemMessage(Component.literal("Piep Paradijs: " + (PiepGebied.in(p.getX(), p.getY(), p.getZ()) ? "binnen" : "buiten") + "  |  lussen: "
                + (sb.length() == 0 ? "-" : sb) + "  |  bed: " + GebiedSfeerSpeler.huidig()).withStyle(ChatFormatting.AQUA));
    }

    private static void wis() {
        Minecraft mc = Minecraft.getInstance();
        LUSSEN.values().forEach(x -> mc.getSoundManager().stop(x));
        LUSSEN.clear();
        VOLGENDE.clear();
        binnen = false;
    }

    /** A soft loop at a spot; it glides to the nearest spot of its kind and its volume follows the distance. */
    private static final class Lus extends AbstractTickableSoundInstance {
        volatile float doel;
        int leven = -1;
        Vec3 naar;

        Lus(String id, Vec3 c) {
            super(GeluidSpeler.event(id), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.volume = 0.004f;
            this.attenuation = SoundInstance.Attenuation.NONE;   // (the distance is in the volume; the direction is in the position)
            this.naar = c;
            this.x = c.x;
            this.y = c.y;
            this.z = c.z;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (leven >= 0 && --leven <= 0) {
                doel = 0;
            }
            volume = Mth.lerp(0.05f, volume, doel);
            x = Mth.lerp(0.1, x, naar.x);
            y = Mth.lerp(0.1, y, naar.y);
            z = Mth.lerp(0.1, z, naar.z);
            if (doel <= 0 && volume < 0.003f) {
                stop();
            }
        }
    }
}
