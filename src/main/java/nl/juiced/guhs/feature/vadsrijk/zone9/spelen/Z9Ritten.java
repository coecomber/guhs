package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Rit;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * Everything you ride on: the braid of Vlechtje (down, and up once you were invited), the cable of the merry band, the shoe catapult and the
 * hand of the clock, the tape of the wardrobe, and the sneeze track of the wolf (jump exactly at HATSJOE). Rope = {@code vr_z9_spel_koord}.
 */
public final class Z9Ritten {
    static final List<String> KOORDEN = List.of("z9_01_roetsj_op", "z9_01_roetsj_af", "z9_04_kabel_oost", "z9_05_katapult", "z9_05_wijzer", "z9_10_klim_top");
    /** The furthest a sneeze goes (blocks). */
    public static final int NIES_MAX = 32, NIES_MIN = 6;

    private Z9Ritten() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.KOORD, (p, pos, st) -> koord(p, pos));
        SpelBlok.KLIKS.put(SpelBlok.Soort.NIESKRUIS, (p, pos, st) -> nies(p));
    }

    /** A pull on a rope: the ride that starts here. */
    static void koord(ServerPlayer p, BlockPos pos) {
        String id = Z9Plek.dichtst(Vec3.atBottomCenterOf(pos), 8, KOORDEN);
        if (id == null) {
            return;
        }
        switch (id) {
            case "z9_01_roetsj_op" -> roetsj(p, false);
            case "z9_01_roetsj_af" -> roetsj(p, true);
            case "z9_04_kabel_oost" -> kabel(p);
            case "z9_05_katapult" -> katapult(p);
            case "z9_05_wijzer" -> wijzer(p);
            default -> meetlint(p);
        }
    }

    /** Along the braid: down to the ribbon, or up again (once you were let in: z9_vl1_gered). */
    public static boolean roetsj(ServerPlayer p, boolean op) {
        if (op && !Z9Dag.na(p, "z9_vl1_gered")) {
            Z9Taak.balk(p, "roetsj.nog");
            return false;
        }
        List<Vec3> l = Z9Plek.roetsj();
        if (op) {
            l = new ArrayList<>(l);
            Collections.reverse(l);
        }
        String naar = op ? "z9_01_roetsj_op" : "z9_01_roetsj_af";
        boolean ok = Z9Taak.start(p, new Z9Rit("glijbaan", l, op ? 0.75 : 0.55, 0, Z9Plek.nodig(naar), Z9Plek.yaw(naar), null).spoor(ParticleTypes.CHERRY_LEAVES)
                .elkeTik(x -> {
                    if (x.level().getGameTime() % 12 == 0) {
                        Z9Taak.geluid(x, SoundEvents.WOOL_STEP, 0.6f, op ? 0.9f : 1.4f);
                    }
                }).aangekomen(x -> {
                    if (!op) {
                        Z9Dag.verhaal(x, "roetsj");
                        Z9Dag.gespeeld(x, "glijbaan");
                        Z9Taak.balk(x, "roetsj.klaar");
                    }
                }));
        if (ok) {
            Z9Taak.balk(p, op ? "roetsj.op" : "roetsj.af");
        }
        return ok;
    }

    public static boolean kabel(ServerPlayer p) {
        Vec3 a = Z9Plek.nodig("z9_04_kabel_oost"), b = Z9Plek.nodig("z9_04_kabel_west");
        Vec3 r = b.subtract(a).normalize().scale(2.5);
        List<Vec3> l = List.of(a, a.add(r).add(0, 0.8, 0), b.subtract(r).add(0, 0.8, 0), b);
        boolean ok = Z9Taak.start(p, new Z9Rit("kabel", l, 0.5, 0, b, Z9Plek.yaw("z9_04_kabel_west"), null));
        if (ok) {
            Z9Taak.geluid(p, SoundEvents.CHAIN_STEP, 0.8f, 1.2f);
            Z9Taak.balk(p, "kabel");
        }
        return ok;
    }

    /** The elastic shoe shoots you onto the steps of the ball. */
    public static boolean katapult(ServerPlayer p) {
        if (!Z9Dag.na(p, "z9_gc1_past")) {
            Z9Taak.balk(p, "katapult.nog");
            return false;
        }
        Vec3 a = Z9Plek.nodig("z9_05_katapult"), b = Z9Plek.nodig("z9_05_bordes");
        boolean ok = Z9Taak.start(p, new Z9Rit("katapult", Z9Rit.boog(a, b, 12), 1.1, 0, b, Z9Plek.yaw("z9_05_bordes"), null).spoor(ParticleTypes.END_ROD)
                .aangekomen(x -> {
                    Z9Dag.gespeeld(x, "bal");
                    Z9Taak.balk(x, "katapult.klaar");
                }));
        if (ok) {
            Z9Taak.level(p).playSound(null, p.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1f, 0.7f);
            Z9Taak.balk(p, "katapult");
        }
        return ok;
    }

    /** Hanging on the big hand of the clock (sneak = let go: you stand beside it again). */
    public static boolean wijzer(ServerPlayer p) {
        if (!Z9Dag.na(p, "z9_gc2_twaalf")) {
            Z9Taak.balk(p, "wijzer.nog");
            return false;
        }
        // (the hand points at five to twelve: 30 degrees left of straight up as you look north at it from the south)
        Vec3 spil = Z9Plek.nodig("anker_z9_05_wijzer"), eind = Z9Plek.nodig("z9_05_wijzer");
        Vec3 tip = spil.add(-2.0, 3.4 - 1.9, 0.9);
        boolean ok = Z9Taak.start(p, new Z9Rit("wijzer", List.of(tip), 0, 20 * 60 * 5, eind, 180, eind).elkeTik(x -> {
            if (x.level().getGameTime() % 20 == 0) {
                Z9Taak.geluid(x, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), 0.5f, x.level().getGameTime() % 40 == 0 ? 1.0f : 1.2f);
            }
        }).vroeg(x -> Z9Taak.balk(x, "wijzer.los")));
        if (ok) {
            Z9Taak.balk(p, "wijzer");
            Z9Dag.gespeeld(p, "bal");
        }
        return ok;
    }

    /** Down the tape stair of the wardrobe. */
    public static boolean meetlint(ServerPlayer p) {
        Vec3 a = Z9Plek.nodig("z9_10_klim_top"), b = Z9Plek.nodig("z9_10_klim_eind");
        Vec3 c = new Vec3(a.x, a.y, b.z);
        return Z9Taak.start(p, new Z9Rit("meetlint", List.of(a.add(0, 0.3, 0), c.add(0, 0.3, 0), b.add(0, 0.2, 0)), 0.5, 0, b, Z9Plek.yaw("z9_10_klim_eind"), null));
    }

    // ---- the sneeze track --------------------------------------------------------------------------------------------------------------

    /** How far a jump this many ticks beside the HATSJOE goes. */
    public static int niesAfstand(int ernaast) {
        return Math.max(NIES_MIN, NIES_MAX - Math.max(0, Math.abs(ernaast) - 4) * 2);
    }

    public static boolean nies(ServerPlayer p) {
        if (!Z9Dag.na(p, "z9_bi2_wolf")) {
            Z9Taak.balk(p, "nies.nog");
            return false;
        }
        if (!Z9Plek.bij(p.position(), "z9_03_kruis", 3)) {
            Z9Taak.balk(p, "nies.kruis");
            return false;
        }
        return Z9Taak.start(p, new Nies());
    }

    /** Standing on the cross while the wolf takes a breath. */
    static final class Nies extends Z9Taak {
        private int hatsjoe, sprong = -1;

        Nies() {
            super("niesbaan", Z9Plek.nodig("z9_03_kruis"), 5);
        }

        @Override
        protected void begin(ServerPlayer p) {
            hatsjoe = 62 + p.getRandom().nextInt(40);
            zeg(p, "nies.uitleg");
        }

        /** (tests) the tick of the sneeze. */
        int hatsjoe() {
            return hatsjoe;
        }

        /** A jump now (the first one after the second HAAA counts). */
        void spring() {
            if (sprong < 0 && tik > 44) {
                sprong = tik;
            }
        }

        @Override
        protected boolean stap(ServerPlayer p) {
            if (tik == 18 || tik == 42) {
                balk(p, tik == 18 ? "nies.haa" : "nies.haaa");
                geluid(p, SoundEvents.PLAYER_BREATH, 1f, tik == 18 ? 0.8f : 0.6f);
            }
            if (p.getLastClientInput().jump()) {
                spring();
            }
            if (tik == hatsjoe) {
                balk(p, Component.translatable(K + "nies.hatsjoe").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                level(p).playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.5f, 1.6f);
                level(p).sendParticles(ParticleTypes.CLOUD, midden.x, midden.y + 1, midden.z, 25, 0.8, 0.6, 0.8, 0.15);
            }
            return tik >= hatsjoe + 26 || sprong >= 0 && tik > hatsjoe;
        }

        @Override
        protected void klaar(ServerPlayer p, nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop r) {
            if (r != nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop.KLAAR) {
                return;
            }
            vlieg(p, sprong < 0 ? NIES_MIN : niesAfstand(sprong - hatsjoe));
        }
    }

    static void vlieg(ServerPlayer p, int afstand) {
        Vec3 a = Z9Plek.nodig("z9_03_kruis"), hooi = Z9Plek.nodig("z9_03_hooi_top");
        Vec3 d = new Vec3(hooi.x - a.x, 0, hooi.z - a.z);
        double vol = d.length();
        double f = Math.min(1, afstand / (double) NIES_MAX);
        boolean raak = vol * (1 - f) < 5.5;                   // (everything that would hit the side of the haystack lands on top)
        Vec3 b = raak ? hooi : a.add(d.scale(f));
        boolean ok = Z9Taak.start(p, new Z9Rit("niesbaan", Z9Rit.boog(a, b, 4 + afstand * 0.3), 1.0, 0, b, kijk(d), null).spoor(ParticleTypes.CLOUD).aangekomen(x -> {
            ServerLevel sl = Z9Taak.level(x);
            sl.playSound(null, x.blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
            Z9Dag.gespeeld(x, "niesbaan");
            Z9Dag.gelukt(x, "niesbaan");
            nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Borden.zet(x, "niesbaan", afstand);
            boolean best = Z9Dag.record(x, "niesbaan", afstand, false);
            Z9SpelData data = Z9SpelData.get(sl.getServer());
            boolean dagrecord = data.zet("niesbaan", Z9Dag.dag(), x.getGameProfile().name(), afstand);
            Z9Taak.zeg(x, raak ? "nies.hooi" : "nies.gras", afstand);
            if (dagrecord) {
                Z9Taak.zeg(x, "nies.dagrecord", afstand);
            } else {
                Z9Taak.zeg(x, best ? "nies.best" : "nies.stand", data.naam("niesbaan", Z9Dag.dag()), data.score("niesbaan", Z9Dag.dag()));
            }
        }));
        if (!ok) {
            Z9Taak.balk(p, "nu_niet");
        }
    }

    private static float kijk(Vec3 d) {
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }
}
