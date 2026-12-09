package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11, slice rijden: the draisine net per player (BOUWPLAN11 BESLOTEN B8, 9.2; SPELEN11 4).
 * <ul>
 *   <li><b>Open</b> for a player after {@code zone11_hq08_kranen} (the pumps are off: the pipes are a road now); before that nothing gets on;</li>
 *   <li><b>your own Pompdraisine</b>: ride it up a ramp or stairs onto a pipe ({@link Draisinenet.Halte}) and it gets onto the rails by itself
 *       (a {@link DraisineWagen} carries it); jump at a halte = off again, down on your draisine;</li>
 *   <li><b>the free verzetsdraisines</b>: one parked at the halte nearest each of the four camps (an ownerless Pompdraisine you right-click;
 *       never saved, put back when someone comes near); it is lent (level 1, no tandem bonus, no riding xp) and hops back when you get off;
 *       the quest action {@code zone11_draisine:<kamp|buis|baan>} does the same from wherever an NPC or a block calls it;</li>
 *   <li><b>log out halfway</b> = the wagon and the draisine are gone and you stand on the nearest halte of that track;</li>
 *   <li><b>rq_draisine</b> ("rij hem een keer over het hele buizennet van de gordel"): every track of ring II driven for at least
 *       {@link #DEKKING} (in stretches of {@link #VAK} blocks, kept per player) = meld {@code zone11:draisine_rit} (again each time you get on
 *       afterwards, so a quest taken later still sees it).</li>
 * </ul>
 */
public final class Z11Draisines {
    public static final String K = "vadsrijk.zone11rijden.draisine.";
    /** The entity tag of a parked verzetsdraisine (+ ":" + camp). */
    public static final String TAG = "zone11_verzetsdraisine";
    /** The entity tag of Knipsel's kite parked on top of De Omroeptoren (rq_vlieger's jump before the kite is yours). */
    public static final String TAG_VLIEGER = "zone11_proefvlieger";
    /** The quest that opens the net (VERHAAL11: rq_draisine "na hq08"). */
    public static final String OPEN_NA = Z11Ids.HOOFD.get(7);
    /** Get on within this many blocks (flat) of a halte, on your own Pompdraisine. */
    public static final double OPSTAP = 2.5;
    /** rq_draisine: stretches of this many blocks, this share of each ring-II track. */
    public static final int VAK = 16;
    public static final double DEKKING = 0.8;
    static final String DATA = "zone11rijden";

    /** (tests, dev) the net open for everyone. */
    public static boolean TEST_OPEN;
    /** Per player: the halte he just got off at (no getting on again until he is a few blocks away). */
    static final Map<UUID, Vec3> UIT = new ConcurrentHashMap<>();
    /** The parked verzetsdraisine per camp. */
    static final Map<String, UUID> GEPARKEERD = new ConcurrentHashMap<>();

    private Z11Draisines() {
    }

    /** May this player use the draisine net (after hq08; dev flag)? */
    public static boolean open(ServerPlayer p) {
        return TEST_OPEN || Spelers.data(p).extra(DATA).getBooleanOr("net_dev", false) || Questlog.klaarLees(p, OPEN_NA);
    }

    // ---- getting on ----------------------------------------------------------------------------------------------------------------

    /** Put draisine r (with its riders) on track h.baan at the halte, facing the way the rider looks. */
    @Nullable
    public static DraisineWagen instappen(RijdierEntity r, Draisinenet.Halte h, float kijkYaw) {
        if (!(r.level() instanceof ServerLevel sl)) {
            return null;
        }
        DraisineWagen w = Z11RijdierenRegistry.WAGEN.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (w == null) {
            return null;
        }
        Vec3 kijk = Vec3.directionFromRotation(0, kijkYaw);
        int richting = h.baan().richting(h.s()).dot(kijk) >= 0 ? 1 : -1;
        if (h.s() < 2) {
            richting = 1;
        } else if (h.s() > h.baan().lengte() - 2) {
            richting = -1;
        }
        w.zet(h.baan(), h.s(), richting);
        sl.addFreshEntity(w);
        r.startRiding(w, true, true);
        if (r.eigenRuiter() instanceof ServerPlayer p) {
            p.sendOverlayMessage(Component.translatable(K + "op"));
            nl.juiced.guhs.feature.vadsrijk.kern.Tips.toon(p, K + "tip");
            if (klaar(p)) {
                NpcApi.meld(p, Z11Ids.MELD, "draisine_rit");   // (a quest taken after the ride still sees it)
            }
        }
        sl.playSound(null, w.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 0.8f, 1.2f);
        return w;
    }

    /** A free verzetsdraisine for p at halte h (he is lifted onto it). */
    @Nullable
    public static DraisineWagen leen(ServerPlayer p, Draisinenet.Halte h) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return null;
        }
        if (!open(p)) {
            EcoUtil.zeg(p, K + "dicht");
            return null;
        }
        if (p.getVehicle() instanceof RijdierEntity oud) {
            Rijdieren.poef(oud);
        }
        p.stopRiding();
        Vec3 o = h.plek();
        RijdierEntity r = EcoSpul.type(RijdierSoort.POMPDRAISINE).create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (r == null) {
            return null;
        }
        r.snapTo(o.x, o.y + 0.1, o.z, p.getYRot(), 0);
        r.zetLeen(p.getUUID());
        r.zetUiterlijk("");
        sl.addFreshEntity(r);
        p.teleportTo(o.x, o.y + 0.2, o.z);
        p.startRiding(r, true, true);
        DraisineWagen w = instappen(r, h, p.getYRot());
        EcoUtil.zeg(p, K + "leen");
        return w;
    }

    /** The quest action {@code zone11_draisine:<kamp|buis|baan>} (empty = the halte nearest to you). */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(Locale.ROOT);
        Draisinenet.Halte h = null;
        if (Z11Ids.KAMPEN.contains("zone11_" + a) || Z11Ids.KAMPEN.contains(a)) {
            h = kampHalte(a.startsWith("zone11_") ? a : "zone11_" + a);
        } else if (!a.isEmpty()) {
            double best = Double.MAX_VALUE;
            for (Draisinenet.Halte x : Draisinenet.HALTES) {
                if (x.baan().id.equals(a) || x.baan().buis.equals(a)) {
                    double d = x.plek().distanceToSqr(p.position());
                    if (d < best) {
                        best = d;
                        h = x;
                    }
                }
            }
        } else {
            h = Draisinenet.dichtsteHalte(p.getX(), p.getZ(), 0);
        }
        if (h == null) {
            com.mojang.logging.LogUtils.getLogger().warn("zone11_draisine: no halte for '{}'", arg);
            EcoUtil.zeg(p, K + "geen");
            return;
        }
        leen(p, h);
    }

    /** The halte of a camp's verzetsdraisine: an anchor {@code zone11_draisine_<kamp>} if a land slice set one, else the halte of the camp's ring nearest to it. */
    @Nullable
    public static Draisinenet.Halte kampHalte(String kamp) {
        BlockPos anker = Z11WereldPlekken.plek("zone11_draisine_" + kamp.replace("zone11_", ""));
        if (anker != null) {
            Draisinenet.Halte h = Draisinenet.halteBij(anker.getX() + 0.5, anker.getY(), anker.getZ() + 0.5, 6);
            if (h != null) {
                return h;
            }
        }
        BlockPos k = Z11WereldPlekken.plek(kamp);
        int i = Z11Ids.KAMPEN.indexOf(kamp);
        if (k == null || i < 0) {
            return null;
        }
        Draisinenet.Halte h = Draisinenet.dichtsteHalte(k.getX() + 0.5, k.getZ() + 0.5, i + 1);   // (camp n = land n)
        return h != null ? h : Draisinenet.dichtsteHalte(k.getX() + 0.5, k.getZ() + 0.5, 0);
    }

    // ---- getting off -------------------------------------------------------------------------------------------------------------

    /** Off the net at halte h: the draisine stands on the ramp's platform, you still on it. */
    static void uitstappen(DraisineWagen w, Draisinenet.Halte h) {
        RijdierEntity r = w.draisine();
        Vec3 o = h.plek();
        if (r != null) {
            r.stopRiding();
            r.snapTo(o.x, o.y + 0.1, o.z, w.getYRot(), 0);
            r.setDeltaMovement(Vec3.ZERO);
            if (r.eigenRuiter() instanceof ServerPlayer p) {
                UIT.put(p.getUUID(), o);
                p.sendOverlayMessage(Component.translatable(K + "af"));
            }
        }
        w.ejectPassengers();
        w.discard();
        if (w.level() instanceof ServerLevel sl) {
            sl.playSound(null, BlockPos.containing(o), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 0.7f, 0.9f);
        }
    }

    /** Log out on the net: you stand on the nearest halte of that track (else of its ring); wagon and draisine go. */
    static void uitgelogd(ServerPlayer p) {
        Entity root = p.getRootVehicle();
        if (!(root instanceof DraisineWagen w)) {
            return;
        }
        Draisinenet.Baan b = w.baan();
        Draisinenet.Halte h = b == null ? null : Draisinenet.halteOp(b, w.s());
        if (h == null && b != null) {
            Vec3 o = b.op(w.s());
            h = Draisinenet.dichtsteHalte(o.x, o.z, b.ring);
        }
        RijdierEntity r = w.draisine();
        p.stopRiding();
        if (r != null) {
            r.ejectPassengers();
            r.discard();
        }
        w.ejectPassengers();
        w.discard();
        if (h != null) {
            Vec3 o = h.plek();
            p.teleportTo(o.x, o.y + 0.2, o.z);
        }
    }

    // ---- every few ticks per player ----------------------------------------------------------------------------------------------

    /** Riding your own Pompdraisine onto a halte: onto the net. */
    static void tik(ServerPlayer p) {
        Vec3 uit = UIT.get(p.getUUID());
        if (uit != null && uit.distanceToSqr(p.position()) > 25) {
            UIT.remove(p.getUUID());
            uit = null;
        }
        if (uit != null || !(p.getVehicle() instanceof RijdierEntity r) || r.soort() != RijdierSoort.POMPDRAISINE || r.isPassenger()
                || r.eigenRuiter() != p) {
            return;
        }
        Draisinenet.Halte h = Draisinenet.halteBij(r.getX(), r.getY(), r.getZ(), OPSTAP);
        if (h == null) {
            return;
        }
        if (!open(p)) {
            if (p.tickCount % 200 < 5) {
                p.sendOverlayMessage(Component.translatable(K + "dicht"));
            }
            return;
        }
        instappen(r, h, p.getYRot());
    }

    /** Every tick the wagon drives: the stretches of ring II for rq_draisine. */
    static void gereden(ServerPlayer p, DraisineWagen w) {
        Draisinenet.Baan b = w.baan();
        if (b == null || b.ring != 2 || w.tickCount % 5 != 0) {
            return;
        }
        CompoundTag d = Spelers.data(p).extra(DATA);
        String sleutel = "dek_" + b.id;
        long bits = d.getLongOr(sleutel, 0L), nieuw = bits | 1L << Math.min(62, (int) (w.s() / VAK));
        if (nieuw != bits) {
            d.putLong(sleutel, nieuw);
            if (!d.getBooleanOr("rit", false) && klaar(p)) {
                d.putBoolean("rit", true);
                EcoUtil.zeg(p, K + "rit");
                NpcApi.meld(p, Z11Ids.MELD, "draisine_rit");
            }
        }
    }

    /** Has p driven the whole net of ring II (every track for {@link #DEKKING})? */
    public static boolean klaar(ServerPlayer p) {
        List<Draisinenet.Baan> l = Draisinenet.inRing(2);
        if (l.isEmpty()) {
            return false;
        }
        CompoundTag d = Spelers.data(p).extra(DATA);
        for (Draisinenet.Baan b : l) {
            if (dekking(b, d.getLongOr("dek_" + b.id, 0L)) < DEKKING) {
                return false;
            }
        }
        return true;
    }

    /** The share of track b covered by these stretch bits. */
    public static double dekking(Draisinenet.Baan b, long bits) {
        int n = Math.max(1, Math.min(63, (int) Math.ceil(b.lengte() / VAK)));
        int k = 0;
        for (int i = 0; i < n; i++) {
            k += (bits >> i & 1) != 0 ? 1 : 0;
        }
        return k / (double) n;
    }

    // ---- the parked verzetsdraisines ---------------------------------------------------------------------------------------------

    /** Every 2 seconds: a parked verzetsdraisine at each camp's halte while somebody is near; gone when nobody is. */
    static void parkeer(ServerLevel sl) {
        if (nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.open() < 11) {
            return;
        }
        for (String kamp : Z11Ids.KAMPEN) {
            Draisinenet.Halte h = kampHalte(kamp);
            if (h == null) {
                continue;
            }
            Vec3 o = h.plek();
            UUID id = GEPARKEERD.get(kamp);
            Entity e = id == null ? null : sl.getEntity(id);
            boolean dichtbij = sl.getNearestPlayer(o.x, o.y, o.z, 64, false) != null;
            boolean ver = sl.getNearestPlayer(o.x, o.y, o.z, 96, false) == null;
            if (e != null && e.isAlive()) {
                if (ver) {
                    e.discard();
                    GEPARKEERD.remove(kamp);
                }
                continue;
            }
            if (!dichtbij || !sl.isLoaded(BlockPos.containing(o))) {
                continue;
            }
            RijdierEntity r = EcoSpul.type(RijdierSoort.POMPDRAISINE).create(sl, EntitySpawnReason.MOB_SUMMONED);
            if (r == null) {
                continue;
            }
            r.nietBewaren = true;
            r.snapTo(o.x, o.y + 0.05, o.z, DraisineWagen.yaw(h.baan(), h.s(), 1), 0);
            r.addTag(TAG);
            r.addTag(TAG + ":" + kamp);
            r.setNoAi(true);
            sl.addFreshEntity(r);
            GEPARKEERD.put(kamp, r.getUUID());
        }
        parkeerVlieger(sl);
    }

    /** Knipsel's kite on top of De Omroeptoren (vindbaar: you click it, then you jump): like the free draisines, never saved. */
    static void parkeerVlieger(ServerLevel sl) {
        BlockPos top = Z11WereldPlekken.plek("zone11_omroeptop");
        if (top == null) {
            return;
        }
        Vec3 o = Vec3.atBottomCenterOf(top);
        UUID id = GEPARKEERD.get(TAG_VLIEGER);
        Entity e = id == null ? null : sl.getEntity(id);
        if (e != null && e.isAlive()) {
            if (sl.getNearestPlayer(o.x, o.y, o.z, 96, false) == null) {
                e.discard();
                GEPARKEERD.remove(TAG_VLIEGER);
            }
            return;
        }
        if (sl.getNearestPlayer(o.x, o.y, o.z, 48, false) == null || !sl.isLoaded(top)) {
            return;
        }
        RijdierEntity r = EcoSpul.type(RijdierSoort.FORMULIERENVLIEGER).create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (r == null) {
            return;
        }
        r.nietBewaren = true;
        r.snapTo(o.x, o.y, o.z, 0, 0);
        r.addTag(TAG_VLIEGER);
        r.setNoAi(true);
        sl.addFreshEntity(r);
        GEPARKEERD.put(TAG_VLIEGER, r.getUUID());
    }

    /** RijdierEntity.KLIK: a right click on a parked verzetsdraisine. */
    static boolean klik(ServerPlayer p, RijdierEntity r) {
        if (r.entityTags().contains(TAG_VLIEGER) && r.eigenaar() == null) {
            Z11Rijdieren.leen(p, RijdierSoort.FORMULIERENVLIEGER, Z11Rijdieren.PROEFVLIEGER);   // (Knipsel's kite: lent, it flies off when you let go)
            return true;
        }
        if (!r.entityTags().contains(TAG) || r.eigenaar() != null) {
            return false;
        }
        Draisinenet.Halte h = Draisinenet.halteBij(r.getX(), r.getY(), r.getZ(), 4);
        if (h != null) {
            leen(p, h);
        }
        return true;
    }

    /** The turntable clanks (server). */
    static void geluidDraaischijf(DraisineWagen w) {
        if (w.level() instanceof ServerLevel sl) {
            sl.playSound(null, w.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.NEUTRAL, 0.6f, 0.8f);
            sl.sendParticles(ParticleTypes.CRIT, w.getX(), w.getY() + 0.3, w.getZ(), 6, 0.6, 0.1, 0.6, 0.05);
        }
    }

    /** (dev / tests) a short report of the net. */
    public static List<String> overzicht() {
        List<String> l = new ArrayList<>();
        l.add("bron " + Draisinenet.BRON + ", " + Draisinenet.BANEN.size() + " banen, " + Draisinenet.HALTES.size() + " haltes, " + Draisinenet.WISSELS.size() + " wissels");
        for (Draisinenet.Baan b : Draisinenet.BANEN) {
            l.add(String.format(Locale.ROOT, "%s ring %d, %.0f blokken, %d haltes", b.id, b.ring, b.lengte(),
                    Draisinenet.HALTES.stream().filter(h -> h.baan() == b).count()));
        }
        return l;
    }

    static boolean inRijk(ServerPlayer p) {
        return Vadsrijk.in(p);
    }
}
