package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeest;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.ritme.Ritme;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11, slice leven: the day of the villages and of Grauwhoven (SPELEN11 10.1, 10.2), PER PLAYER grey or freed, plus the still queues
 * and the dancers (two npc sets: kleur's {@code zone11_set:<ring>:voor|na}, so each viewer sees one).
 * <ul>
 *   <li><b>The villages (land I):</b> 07:00 grey: the queue at the pump starts, Edammer counts / freed: the shutters open, "Wie wil er
 *   nog?"; 12:00 grey: the handing-in, the pump sighs / freed: soup on the squares, long tables in Stilleveen; 19:00 (freed, r1_8 done)
 *   Stilleveen sings (Muzikant Strijk, the first bars on bells); 20:00 grey: everyone inside, one lamp per cellar / freed: the village
 *   feast, each evening in another village.</li>
 *   <li><b>Grauwhoven (land III):</b> grey: the Omroep speaks on every hour; the queue on the Wachtrijplein moves one step every
 *   {@link #RIJ_STAP} ticks (10 minutes). Freed: 08:00 Radio Guh plays a request (after r3_8, VERHAAL11), 12:00 the Wachtrijpolonaise.</li>
 * </ul>
 * The figures are props ({@link BeestjesRegistry#FIGUUR}: never saved, no hitbox, seen from 8 chunks) and only exist while a player is near.
 * Lines: {@code vadsrijk.zone11leven.ritme.*}, only to the player they are about (chat, or the action bar for the frequent ones).
 */
public final class Z11Ritme {
    public static final int OCHTEND = 1000, RADIO = 2000, MIDDAG = 6000, ZINGT = 13000, AVOND = 14000;
    /** The queue on the Wachtrijplein moves one step every 10 minutes (real time). */
    public static final int RIJ_STAP = 20 * 60 * 10;
    /** How long the polonaise goes round the square (ticks). */
    public static final int POLONAISE_DUUR = 20 * 40;
    public static final double BIJ = 56;
    static final String L = Z11LevenRegistry.L + "ritme.";
    static final String R1_8 = "zone11_r1_8_kraaien", R3_8 = "zone11_r3_8_omroep";
    static final String GRAUW_MODEL = "vr_zone11_npc_bezette_guh", VRIJ_MODEL = "vr_zone11_npc_bezette_guh_bevrijd";
    /** Radio Guh's five kinds of request (r3_8), three of each. */
    static final String[] RADIO_SOORTEN = {"liedje", "groet", "recept", "mop", "slaapliedje"};
    static final int RADIO_REGELS = 3, OMROEP_REGELS = 8;
    /** The first two bars of Stilleveen's song (semitones above the tonic A), on note-block bells. */
    static final int[] STIL_NOTEN = {0, 4, 7, 9, 7, 5, 4, 2, 4};

    private static long vorige = -1, polonaiseTot = -1, rijOp = -1;
    private static final Map<String, List<NlBeest>> FIG = new HashMap<>();
    private static final Map<String, Boolean> POLONAISE = new HashMap<>();
    private static final List<long[]> NOTEN = new ArrayList<>();
    private static final List<ServerPlayer> NOTEN_SPELERS = new ArrayList<>();

    private Z11Ritme() {
    }

    // ---- the clock ----------------------------------------------------------------------------------------------------------------

    /** Did the clock pass moment {@code m} going from {@code a} to {@code b} (0..23999, a normal step forward, wrapping at midnight)? */
    static boolean voorbij(long a, long b, long m) {
        long stap = Math.floorMod(b - a, 24000L);
        if (stap == 0 || stap > 400) {
            return false;   // (standing still, or a jump: /time set, a night's sleep)
        }
        long d = Math.floorMod(m - a, 24000L);
        return d > 0 && d <= stap;
    }

    static List<Integer> momenten(long a, long b) {
        List<Integer> l = new ArrayList<>();
        for (int m : new int[] {OCHTEND, RADIO, MIDDAG, ZINGT, AVOND}) {
            if (voorbij(a, b, m)) {
                l.add(m);
            }
        }
        return l;
    }

    /** Does this step pass a whole hour (the Omroep)? */
    static boolean uur(long a, long b) {
        for (int m = 0; m < 24000; m += 1000) {
            if (voorbij(a, b, m)) {
                return true;
            }
        }
        return false;
    }

    /** The village of the feast on day {@code dag} (one after the other). */
    static String feestDorp(long dag) {
        return Z11Ids.DORPEN.get((int) Math.floorMod(dag, (long) Z11Ids.DORPEN.size()));
    }

    /** Radio Guh's request of day {@code dag}: key suffix "<kind>.<n>". */
    static String verzoekje(long dag) {
        String soort = RADIO_SOORTEN[(int) Math.floorMod(dag, (long) RADIO_SOORTEN.length)];
        return soort + "." + Math.floorMod(dag / RADIO_SOORTEN.length, (long) RADIO_REGELS);
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = server.getLevel(Vadsrijk.DIM);
        if (sl == null) {
            return;
        }
        if (GrauweNevel.OPEN.getAsInt() < Z11Ids.ZONE) {
            ruim();
            return;
        }
        long gt = sl.getGameTime();
        noten(sl, gt);
        if (gt % 4 == 1) {
            dans(sl, gt);
        }
        if (gt % 20 != 9) {
            return;
        }
        long tijd = Ritme.tijd(sl);
        if (vorige >= 0) {
            for (int m : momenten(vorige, tijd)) {
                moment(sl, m, gt);
            }
            if (uur(vorige, tijd)) {
                omroep(sl);
            }
        }
        vorige = tijd;
        if (rijOp < 0) {
            rijOp = gt + RIJ_STAP;
        } else if (gt >= rijOp) {
            rijOp = gt + RIJ_STAP;
            rijStap(sl);
        }
        figuren(sl, gt);
    }

    // ---- the moments (per player) -----------------------------------------------------------------------------------------------

    @Nullable
    private static String dorp(ServerPlayer p) {
        if (VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) != VadsrijkZones.Zone.Z11) {
            return null;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
        return g != null && Z11Steden.RING.containsKey(g.id()) ? g.id() : null;
    }

    /** In land III (the city, its squares and its rest areas)? */
    private static boolean inStad(ServerPlayer p) {
        if (VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) != VadsrijkZones.Zone.Z11) {
            return false;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
        return g != null && g.ring() == 3;
    }

    static void moment(ServerLevel sl, int m, long gt) {
        long dag = Ritme.dag(sl);
        for (ServerPlayer p : sl.players()) {
            String d = dorp(p);
            boolean dorp = d != null && Z11Ids.DORPEN.contains(d);
            boolean vrij1 = Z11Stand.vrij(p, 1);
            switch (m) {
                case OCHTEND -> {
                    if (dorp) {
                        zeg(p, vrij1 ? "ochtend_vrij" : "ochtend_grauw", true);
                        geluid(p, vrij1 ? Z11LevenRegistry.LUIK.get() : Z11LevenRegistry.ZUCHT.get(), 0.8f);
                    }
                }
                case RADIO -> {
                    if (inStad(p) && Z11Stand.vrij(p, 3) && Questlog.klaar(p, R3_8)) {
                        geluid(p, Z11LevenRegistry.RADIO.get(), 1f);
                        p.sendSystemMessage(Component.translatable(L + "radio").withStyle(ChatFormatting.LIGHT_PURPLE));
                        p.sendSystemMessage(Component.translatable(L + "radio." + verzoekje(dag)).withStyle(ChatFormatting.GOLD));
                    }
                }
                case MIDDAG -> {
                    if (dorp) {
                        zeg(p, vrij1 ? (Z11Steden.STILLEVEEN.equals(d) ? "middag_vrij_stilleveen" : "middag_vrij") : "middag_grauw", true);
                        geluid(p, vrij1 ? Z11LevenRegistry.SOEPBEL.get() : Z11LevenRegistry.SLURP.get(), 0.9f);
                    } else if (Z11Steden.WACHTRIJPLEIN.equals(d) && Z11Stand.vrij(p, 3)) {
                        zeg(p, "polonaise", false);
                    }
                }
                case ZINGT -> {
                    if (Z11Steden.STILLEVEEN.equals(d) && vrij1 && Questlog.klaar(p, R1_8)) {
                        zeg(p, "zingt", false);
                        zingNoten(sl, p, gt);
                    }
                }
                case AVOND -> {
                    if (dorp) {
                        if (vrij1) {
                            p.sendSystemMessage(Component.translatable(L + "avond_vrij", Component.translatable("vadsrijk.kern.gebied." + feestDorp(dag)))
                                    .withStyle(ChatFormatting.GOLD), false);
                        } else {
                            zeg(p, "avond_grauw", true);
                        }
                    }
                }
                default -> {
                }
            }
        }
        if (m == MIDDAG) {
            polonaiseTot = gt + POLONAISE_DUUR;
        }
    }

    /** On the hour: the Omroep, to whoever stands in grey land III. */
    static void omroep(ServerLevel sl) {
        int i = (int) Math.floorMod(Ritme.tijd(sl) / 1000, (long) OMROEP_REGELS);
        for (ServerPlayer p : sl.players()) {
            if (inStad(p) && !Z11Stand.vrij(p, 3)) {
                geluid(p, Z11LevenRegistry.OMROEP.get(), 0.9f);
                p.sendSystemMessage(Component.translatable(L + "omroep." + i).withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    private static void zeg(ServerPlayer p, String k, boolean balk) {
        p.sendSystemMessage(Component.translatable(L + k).withStyle(ChatFormatting.GOLD), balk);
    }

    /** A sound only this player hears (the same packet as the old ServerPlayer#playNotifySound). */
    static void geluid(ServerPlayer p, SoundEvent s, float vol) {
        stuur(p, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), p.getX(), p.getY(), p.getZ(), vol, 1f);
    }

    private static void stuur(ServerPlayer p, Holder<SoundEvent> s, double x, double y, double z, float vol, float pitch) {
        if (p.connection != null) {
            p.connection.send(new ClientboundSoundPacket(s, SoundSource.AMBIENT, x, y, z, vol, pitch, p.getRandom().nextLong()));
        }
    }

    /** Stilleveen sings: the first two bars of its song on bells by the pump, notes rising out of it, only for this player. */
    private static void zingNoten(ServerLevel sl, ServerPlayer p, long gt) {
        for (int i = 0; i < STIL_NOTEN.length; i++) {
            NOTEN.add(new long[] {gt + 8L * i + (i >= 5 ? 8 : 0), STIL_NOTEN[i]});
            NOTEN_SPELERS.add(p);
        }
    }

    private static void noten(ServerLevel sl, long gt) {
        BlockPos pomp = Z11WereldPlekken.plek("zone11_dorpspomp_stilleveen");
        Iterator<long[]> it = NOTEN.iterator();
        Iterator<ServerPlayer> sp = NOTEN_SPELERS.iterator();
        while (it.hasNext()) {
            long[] n = it.next();
            ServerPlayer p = sp.next();
            if (gt < n[0]) {
                continue;
            }
            it.remove();
            sp.remove();
            if (p.isRemoved() || pomp == null) {
                continue;
            }
            float pitch = (float) Math.pow(2, (n[1] - 3) / 12.0);
            stuur(p, SoundEvents.NOTE_BLOCK_BELL, pomp.getX() + 0.5, pomp.getY() + 2, pomp.getZ() + 0.5, 1.6f, pitch);
            sl.sendParticles(p, ParticleTypes.NOTE, false, true, pomp.getX() + 0.5, pomp.getY() + 2.5, pomp.getZ() + 0.5, 1, 0.3, 0.2, 0.3, n[1] / 24.0);
        }
    }

    // ---- the figures --------------------------------------------------------------------------------------------------------------

    /** The anchor of a town's figures: its pump, or (Grauwhoven) the square. */
    @Nullable
    static BlockPos anker(String stad) {
        BlockPos b = Z11WereldPlekken.plek(Z11Ids.DORPEN.contains(stad) ? "zone11_dorpspomp_" + stad.substring("zone11_".length()) : stad);
        return b != null ? b : Z11WereldPlekken.plek(stad);
    }

    /** The direction the queue stands in, away from the pump: away from the story's own queue anchor if there is one, else out of the village. */
    static Vec3 richting(String stad, BlockPos pomp) {
        BlockPos weg = Z11WereldPlekken.plek("zone11_rij_" + stad.substring("zone11_".length()));
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(stad);
        Vec3 van = weg != null ? Vec3.atCenterOf(weg) : g != null ? Vec3.atCenterOf(g.kern().midden(pomp.getY())) : null;
        Vec3 d = van == null ? Vec3.ZERO : Vec3.atCenterOf(pomp).subtract(van).multiply(1, 0, 1);
        return d.lengthSqr() < 0.5 ? new Vec3(1, 0, 0) : d.normalize();
    }

    static int rijLengte(String stad) {
        return Z11Steden.WACHTRIJPLEIN.equals(stad) ? 8 : 5;
    }

    /** The k-th place of the queue (0 = at the front, two blocks from the pump). */
    static Vec3 rijPlek(BlockPos pomp, Vec3 d, int k) {
        return new Vec3(pomp.getX() + 0.5 + d.x * (2 + k * 1.3), pomp.getY(), pomp.getZ() + 0.5 + d.z * (2 + k * 1.3));
    }

    private static void figuren(ServerLevel sl, long gt) {
        for (Map.Entry<String, Integer> e : Z11Steden.RING.entrySet()) {
            String stad = e.getKey();
            int ring = e.getValue();
            BlockPos pomp = anker(stad);
            boolean bij = pomp != null && spelerBij(sl, pomp);
            List<NlBeest> rij = FIG.computeIfAbsent(stad + ":rij", k -> new ArrayList<>()), dans = FIG.computeIfAbsent(stad + ":dans", k -> new ArrayList<>());
            if (!bij) {
                weg(rij);
                weg(dans);
                continue;
            }
            rij.removeIf(NlBeest::isRemoved);
            if (rij.isEmpty()) {
                Vec3 d = richting(stad, pomp);
                float yaw = (float) Math.toDegrees(Math.atan2(d.x, -d.z));
                for (int k = 0; k < rijLengte(stad); k++) {
                    NlBeest b = figuur(sl, rijPlek(pomp, d, k), yaw, GRAUW_MODEL, "idle", tag(ring, false));
                    if (b != null) {
                        rij.add(b);
                    }
                }
            }
            dans.removeIf(NlBeest::isRemoved);
            boolean polonaise = Z11Steden.WACHTRIJPLEIN.equals(stad) && gt < polonaiseTot;
            if (dans.isEmpty() || POLONAISE.getOrDefault(stad, false) != polonaise) {
                weg(dans);
                POLONAISE.put(stad, polonaise);
                int n = polonaise ? 10 : 5;
                for (int k = 0; k < n; k++) {
                    NlBeest b = figuur(sl, dansPlek(stad, pomp, polonaise, gt, k, n), 0, VRIJ_MODEL, k % 2 == 0 ? "blij" : "walk", tag(ring, true));
                    if (b != null) {
                        dans.add(b);
                    }
                }
            }
        }
    }

    /** The dancers round the pump (a slow turning circle; on the Wachtrijplein at noon the polonaise: one long line on a wide circle). */
    private static void dans(ServerLevel sl, long gt) {
        for (Map.Entry<String, Integer> e : Z11Steden.RING.entrySet()) {
            List<NlBeest> dans = FIG.get(e.getKey() + ":dans");
            BlockPos pomp = dans == null || dans.isEmpty() ? null : anker(e.getKey());
            if (pomp == null) {
                continue;
            }
            boolean polonaise = POLONAISE.getOrDefault(e.getKey(), false);
            for (int k = 0; k < dans.size(); k++) {
                Vec3 v = dansPlek(e.getKey(), pomp, polonaise, gt, k, dans.size());
                Double y = vloer(sl, Mth.floor(v.x), pomp.getY(), Mth.floor(v.z));
                if (y != null) {
                    dans.get(k).zet(new Vec3(v.x, y, v.z));
                }
            }
        }
    }

    /** The k-th dancer's place now: a slow turning circle round the pump, or the polonaise (one line on a wide circle). */
    static Vec3 dansPlek(String stad, BlockPos pomp, boolean polonaise, long gt, int k, int n) {
        double r = polonaise ? 9 : Z11Steden.WACHTRIJPLEIN.equals(stad) ? 6 : 3.6;
        double a = gt * (polonaise ? 0.012 : 0.006) + (polonaise ? k * 0.32 : Math.PI * 2 * k / Math.max(1, n));
        return new Vec3(pomp.getX() + 0.5 + Math.cos(a) * r, pomp.getY(), pomp.getZ() + 0.5 + Math.sin(a) * r);
    }

    /** Grauwhoven's queue moves one place: the front one leaves, everybody steps forward, a new one joins at the back. */
    static void rijStap(ServerLevel sl) {
        List<NlBeest> rij = FIG.get(Z11Steden.WACHTRIJPLEIN + ":rij");
        BlockPos plein = anker(Z11Steden.WACHTRIJPLEIN);
        if (rij == null || rij.isEmpty() || plein == null) {
            return;
        }
        NlBeest voor = rij.remove(0);
        voor.discard();
        Vec3 d = richting(Z11Steden.WACHTRIJPLEIN, plein);
        for (int k = 0; k < rij.size(); k++) {
            Vec3 v = rijPlek(plein, d, k);
            Double y = vloer(sl, Mth.floor(v.x), plein.getY(), Mth.floor(v.z));
            rij.get(k).setPos(v.x, y != null ? y : rij.get(k).getY(), v.z);
        }
        float yaw = (float) Math.toDegrees(Math.atan2(d.x, -d.z));
        NlBeest b = figuur(sl, rijPlek(plein, d, rij.size()), yaw, GRAUW_MODEL, "idle", tag(3, false));
        if (b != null) {
            rij.add(b);
        }
    }

    static String tag(int ring, boolean na) {
        return "zone11_set:" + ring + (na ? ":na" : ":voor");
    }

    @Nullable
    private static NlBeest figuur(ServerLevel sl, Vec3 v, float yaw, String model, String anim, String tag) {
        Double y = vloer(sl, Mth.floor(v.x), Mth.floor(v.y), Mth.floor(v.z));
        if (y == null) {
            return null;
        }
        return NlBeest.maak(BeestjesRegistry.FIGUUR.get(), sl, new Vec3(v.x, y, v.z), yaw, model, "textures/entity/" + model + ".png", model, anim, 0.95f, tag);
    }

    @Nullable
    static Double vloer(ServerLevel sl, int x, int y, int z) {
        for (int dy = 3; dy >= -4; dy--) {
            BlockPos p = new BlockPos(x, y + dy, z);
            if (sl.getBlockState(p.below()).isSolidRender() && sl.getBlockState(p).getCollisionShape(sl, p).isEmpty()
                    && sl.getBlockState(p.above()).getCollisionShape(sl, p.above()).isEmpty() && sl.getFluidState(p).isEmpty()) {
                return (double) y + dy;
            }
        }
        return null;
    }

    private static boolean spelerBij(ServerLevel sl, BlockPos b) {
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && Math.abs(p.getY() - b.getY()) < 32 && p.distanceToSqr(b.getX() + 0.5, p.getY(), b.getZ() + 0.5) < BIJ * BIJ) {
                return true;
            }
        }
        return false;
    }

    private static void weg(List<NlBeest> l) {
        for (NlBeest b : l) {
            if (!b.isRemoved()) {
                b.discard();
            }
        }
        l.clear();
    }

    static void ruim() {
        FIG.values().forEach(Z11Ritme::weg);
        FIG.clear();
        POLONAISE.clear();
        NOTEN.clear();
        NOTEN_SPELERS.clear();
        polonaiseTot = -1;
    }

    /** Dev: the figures now. */
    static String stand() {
        StringBuilder sb = new StringBuilder("figuren:");
        FIG.forEach((k, v) -> sb.append(' ').append(k).append('=').append(v.size()));
        return sb.append(", polonaise tot ").append(polonaiseTot).toString();
    }

    /** Dev: a moment right now (and the polonaise / the queue step). */
    static void momentNu(ServerLevel sl, String wat) {
        long gt = sl.getGameTime();
        switch (wat) {
            case "radio" -> moment(sl, RADIO, gt);
            case "middag" -> moment(sl, MIDDAG, gt);
            case "zingt" -> moment(sl, ZINGT, gt);
            case "avond" -> moment(sl, AVOND, gt);
            case "omroep" -> omroep(sl);
            case "rij" -> rijStap(sl);
            default -> moment(sl, OCHTEND, gt);
        }
    }
}
