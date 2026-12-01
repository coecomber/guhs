package nl.juiced.guhs.feature.vadsrijk.stadsleven;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.feature.emotes.Emote;
import nl.juiced.guhs.feature.vadsrijk.ritme.Rooster;
import nl.juiced.guhs.feature.vadsrijk.zone8.leven.Z8Leven;
import nl.juiced.guhs.feature.vadsrijk.zone8.leven.Z8LevenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Z8-leven: the town life only Het Ridderrijk has:
 * <ul>
 *   <li>{@link Publiek}: guests on the stands of the four arenas of the tournament field: they sit near a player, cheer now and then, and a
 *       lot while a game runs; they go home at night;</li>
 *   <li>{@link Wacht}: two guards at the gate of a castle, day and night. They bow for a knight of their order
 *       ({@link Z8Leven#buigt}), at most once a minute per player, and have something to say about it.</li>
 * </ul>
 * Like every town scene: never saved, only near a player, within the caps of {@link StadsLeven}.
 */
final class Ridders {
    static final int PUBLIEK = 12, BUIG = 4, WACHT = 4;
    private static final GuhClothes[] GASTEN = {GuhClothes.VR_ITEM_RIDDERHELMPJE, GuhClothes.BLOESEMKRANSJE, GuhClothes.ZONNEHOEDJE, GuhClothes.PARTY_HAT,
            GuhClothes.BESTAAND_WACHTERSHELM, GuhClothes.BALLONPET};

    private Ridders() {
    }

    static MutableComponent regel(String pool, int n, RandomSource r) {
        return Component.translatable(Z8LevenRegistry.L + pool + "." + r.nextInt(n));
    }

    /** The line of a guard you click: a bow's line for a knight of the order, else what a guard says to a stranger. */
    static MutableComponent wachtRegel(ServerPlayer p, Steden.Stad stad, RandomSource r) {
        return Z8Leven.buigt(p, stad.id()) ? regel("buig." + stad.id(), BUIG, r) : regel("wacht." + stad.id(), WACHT, r);
    }

    /** Guests of the castles and of the tournament. */
    static void kleed(LevenGuh g, Steden.Stad stad, RandomSource r) {
        if (r.nextInt(4) > 0) {
            g.wear(GASTEN[r.nextInt(GASTEN.length)]);
        }
        if (r.nextInt(4) == 0) {
            g.wear(GuhClothes.VR_ITEM_RIDDERCAPE);
        }
    }

    // =====================================================================================================================

    /** The stands (veld.tribune): centre, arena radius, from/to angle (degrees), 7 rows of 2 deep and 1 high; wool seats on the back half. */
    record Tribune(String orde, double x, double z, double straal, double van, double tot) {
        static final int RIJEN = 7;
        static final int VLOER = 64;

        /** The cell above seat {@code hoek} (radians) of row {@code rij}. */
        BlockPos zitje(double hoek, int rij) {
            double s = straal + 1 + rij * 2 + 1.5;
            return new BlockPos(Mth.floor(x + s * Math.cos(hoek)), VLOER + rij + 2, Mth.floor(z + s * Math.sin(hoek)));
        }

        /** How far one block along row {@code rij} is (radians). */
        double stap(int rij) {
            return 1.0 / (straal + 1 + rij * 2 + 1.5);
        }
    }

    static final List<Tribune> TRIBUNES = List.of(tribune("hert", 225, 52, 34, 174, 288), tribune("zwaan", 315, 52, 34, 241, 375),
            tribune("das", 45, 52, 34, -24, 119), tribune("beer", 135, 76, 52, 80, 188));

    private static Tribune tribune(String orde, double hoek, double ver, double straal, double van, double tot) {
        double a = Math.toRadians(hoek);
        return new Tribune(orde, 5180 + ver * 1.22 * Math.cos(a), -405 + ver * Math.sin(a), straal, Math.toRadians(van), Math.toRadians(tot));
    }

    /** On a playing field of the tournament: the four arena floors, the giant cake, the shooting lanes, the soap-box finish. */
    static boolean speelveld(Vec3 p) {
        for (Tribune t : TRIBUNES) {
            double dx = p.x - t.x(), dz = p.z - t.z();
            if (p.y < Tribune.VLOER + 1.5 && dx * dx + dz * dz < (t.straal() + 0.5) * (t.straal() + 0.5)) {
                return true;
            }
        }
        return bij(p, 5180.5, -404.5, 27) || bij(p, 5338, -419, 26) || p.x > 5104 && p.x < 5144 && p.z > -470 && p.z < -420;
    }

    private static boolean bij(Vec3 p, double x, double z, double r) {
        return (p.x - x) * (p.x - x) + (p.z - z) * (p.z - z) < r * r;
    }

    /** A seat that can be sat on: wool below, room for a guh. */
    static boolean zitplaats(ServerLevel sl, BlockPos p) {
        return sl.hasChunkAt(p) && sl.getBlockState(p.below()).is(BlockTags.WOOL) && sl.getBlockState(p).isAir() && sl.getBlockState(p.above()).isAir();
    }

    static final class Publiek extends Groep {
        final List<LevenGuh> guhs = new ArrayList<>();
        final Vec3 m;
        int juicht;

        private Publiek(String sleutel, Steden.Stad stad, Vec3 m) {
            super(sleutel, Soort.PUBLIEK, stad);
            this.m = m;
        }

        @Nullable
        static Publiek maak(ServerLevel sl, Steden.Stad stad, Vec3 bij, RandomSource r, StadsLeven.Niveau n) {
            if (!stad.id().equals("z8_veld") || Rooster.nacht(sl)) {
                return null;
            }
            for (int poging = 0; poging < 10; poging++) {
                Tribune t = TRIBUNES.get(r.nextInt(TRIBUNES.size()));
                // an angle not too far from where the player stands (seen from the middle of the arena)
                double naar = Math.atan2(bij.z - t.z(), bij.x - t.x()) + (r.nextDouble() - 0.5) * 2.4;
                double hoek = t.van() + Mth.positiveModulo(naar - t.van(), Math.PI * 2);
                int rij = r.nextInt(Tribune.RIJEN);
                if (hoek > t.tot()) {
                    continue;
                }
                Publiek pu = zet(sl, stad, t, hoek, rij, bij, r, n);
                if (pu != null) {
                    return pu;
                }
            }
            return null;
        }

        /** A little group on one row (and the row in front), or null. */
        @Nullable
        static Publiek zet(ServerLevel sl, Steden.Stad stad, Tribune t, double hoek, int rij, Vec3 bij, RandomSource r, StadsLeven.Niveau n) {
            BlockPos mid = t.zitje(hoek, rij);
            Vec3 mv = Vec3.atBottomCenterOf(mid);
            double d = mv.distanceTo(bij);
            if (d < 5 || d > Soort.PUBLIEK.zicht - 8 || !zitplaats(sl, mid) || Steden.op(mv) != stad || !StadsLeven.vrij(mv, 9)) {
                return null;
            }
            Publiek pu = new Publiek(StadsLeven.nieuweSleutel("publiek"), stad, mv);
            int wil = n == StadsLeven.Niveau.VOL ? 5 + r.nextInt(2) : 3;
            for (int i = 0; i < 14 && pu.guhs.size() < wil; i++) {
                int rr = rij + (r.nextInt(3) == 0 ? -1 : 0);
                if (rr < 0) {
                    continue;
                }
                BlockPos p = t.zitje(hoek + (r.nextInt(9) - 4) * 1.15 * t.stap(rr), rr);
                Vec3 z = Vec3.atBottomCenterOf(p);
                if (!zitplaats(sl, p) || pu.guhs.stream().anyMatch(g -> g.distanceToSqr(z) < 1.0)) {
                    continue;
                }
                float yaw = (float) Math.toDegrees(Math.atan2(-(t.x() - z.x), t.z() - z.z));
                LevenGuh g = StadsLeven.maakGuh(sl, z, yaw, r, r.nextInt(6) == 0, stad);
                if (g == null) {
                    continue;
                }
                g.zit(true);
                g.kijk(yaw);
                pu.guhs.add(pu.lid(g));
            }
            if (pu.guhs.size() < 2) {
                pu.weg();
                return null;
            }
            return pu;
        }

        @Override
        Vec3 midden() {
            return m;
        }

        @Override
        String klikRegel(LevenGuh g) {
            return "publiek";
        }

        @Override
        boolean tick(ServerLevel sl) {
            t++;
            if (t % 100 == 0 && Rooster.nacht(sl)) {
                return false;   // the stands are empty at night
            }
            RandomSource r = sl.getRandom();
            if (juicht > 0 && --juicht == 0) {
                guhs.forEach(g -> g.houd(null));
            }
            if (t % 40 != 20 || juicht > 0) {
                return true;
            }
            boolean spel = !Z8SpelKern.lopend().isEmpty();
            if (r.nextInt(spel ? 4 : 10) == 0) {   // the group cheers
                for (LevenGuh g : guhs) {
                    if (r.nextInt(3) > 0) {
                        g.houd(r.nextInt(3) == 0 ? Emote.DANSEN : Emote.ZWAAIEN);
                    }
                }
                juicht = 60;
                if (Babbels.iemandHoort(sl, m)) {
                    sl.playSound(null, m.x, m.y + 1, m.z, Beestjes.geluid("vr.z8leven.juich"), SoundSource.NEUTRAL, spel ? 0.5f : 0.3f, 0.95f + r.nextFloat() * 0.15f);
                }
                return true;
            }
            if (r.nextInt(5) == 0) {
                Babbels.praat(sl, this, guhs, regel("publiek", PUBLIEK, r), 80);
            }
            return true;
        }
    }

    // =====================================================================================================================

    static final class Wacht extends Groep {
        /** How close a knight comes before they bow, how long until they bow again for the same one (ticks). */
        static final double ZIET = 7;
        static final int PAUZE = 1200, DUUR = 32;
        /** (town + player) -> the game time of the last bow: also remembered while the guards are away. */
        static final Map<String, Long> GEBOGEN = new HashMap<>();
        final List<LevenGuh> guhs = new ArrayList<>();
        final Vec3 m;
        final float uit;
        int buigt;

        private Wacht(String sleutel, Steden.Stad stad, Vec3 m, float uit) {
            super(sleutel, Soort.WACHT, stad);
            this.m = m;
            this.uit = uit;
        }

        /** The gate of a castle town, or null (the field and De Driesprong have none). */
        @Nullable
        static BlockPos poort(String stad) {
            return switch (stad) {
                case "z8_hert", "z8_zwaan", "z8_beer", "z8_das" -> Z8WereldPlekken.plek(stad + "_poort");
                default -> null;
            };
        }

        @Nullable
        static Wacht maak(ServerLevel sl, Steden.Stad stad, Vec3 bij, RandomSource r) {
            BlockPos poort = poort(stad.id());
            String sleutel = "wacht@" + stad.id();
            if (poort == null || StadsLeven.heeft(sleutel) || poort.distToCenterSqr(bij) > Math.pow(Soort.WACHT.zicht - 4, 2)) {
                return null;
            }
            BlockPos plein = Z8WereldPlekken.plek(stad.id());
            Vec3 pv = Vec3.atBottomCenterOf(poort);
            float uit = plein == null ? 0 : (float) Math.toDegrees(Math.atan2(-(pv.x - plein.getX()), pv.z - plein.getZ()));
            Wacht w = new Wacht(sleutel, stad, pv, uit);
            for (Plekken.Plek p : Plekken.rond(sl, pv, 1.5, 7, Plekken.Soort.GROND, r)) {
                Vec3 z = p.midden();
                if (Steden.op(z) != stad || Math.abs(z.y - pv.y) > 1.5 || !StadsLeven.vrij(z, 1.5) || w.guhs.stream().anyMatch(g -> g.distanceToSqr(z) < 9)) {
                    continue;
                }
                LevenGuh g = StadsLeven.maakGuh(sl, z, uit, r, false, stad);
                if (g == null) {
                    break;
                }
                g.wear(GuhClothes.BESTAAND_WACHTERSHELM);
                g.wear(stad.id().equals("z8_hert") ? GuhClothes.RING_ELFENMANTEL : GuhClothes.BESTAAND_WACHTERSMANTEL);
                w.guhs.add(w.lid(g));
                if (w.guhs.size() >= 2) {
                    break;
                }
            }
            if (w.guhs.isEmpty()) {
                return null;
            }
            return w;
        }

        @Override
        Vec3 midden() {
            return m;
        }

        @Override
        String klikRegel(LevenGuh g) {
            return "wacht";
        }

        /** May they bow for this player now? (notes it) */
        static boolean mag(UUID p, String stad, long nu) {
            Long oud = GEBOGEN.get(stad + p);
            if (oud != null && nu >= oud && nu - oud < PAUZE) {
                return false;
            }
            if (GEBOGEN.size() > 500) {
                GEBOGEN.clear();
            }
            GEBOGEN.put(stad + p, nu);
            return true;
        }

        @Override
        boolean tick(ServerLevel sl) {
            t++;
            RandomSource r = sl.getRandom();
            if (buigt > 0) {
                if (--buigt == 0) {
                    for (LevenGuh g : guhs) {
                        g.houd(null);
                        g.kijk(uit);
                    }
                }
                return true;
            }
            if (t % 10 == 0) {
                for (ServerPlayer p : sl.players()) {
                    if (!p.isSpectator() && StadsLeven.ziet(p) && guhs.stream().anyMatch(g -> g.distanceToSqr(p) < ZIET * ZIET) && Z8Leven.buigt(p, stad.id())
                            && mag(p.getUUID(), stad.id(), sl.getGameTime())) {
                        buig(sl, p, r);
                        return true;
                    }
                }
            }
            if (t % 200 == 100 && r.nextInt(3) == 0) {
                LevenGuh g = guhs.get(r.nextInt(guhs.size()));
                g.houd(Rooster.nacht(sl) ? Emote.GAPEN : Emote.RECHTOP);
                buigt = 60;
            }
            return true;
        }

        private void buig(ServerLevel sl, ServerPlayer p, RandomSource r) {
            for (LevenGuh g : guhs) {
                Vec3 d = p.position().subtract(g.position());
                g.kijk((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                g.houd(Emote.AAIEN);   // (the squish with the eyes shut: the deepest bow a guh has)
            }
            buigt = DUUR;
            sl.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.NEUTRAL, 0.6f, 1.1f);
            LevenGuh g = guhs.get(r.nextInt(guhs.size()));
            g.zeg(Babbels.bubbel(regel("buig." + stad.id(), BUIG, r)), 70);
        }
    }
}
