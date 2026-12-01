package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.RuiterEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;

/**
 * Zone 8, the joust "De Kussenlans": one visit to the lists. One player rides against the ladder ({@link SteekLadder}), two ride against
 * each other, three to eight ride a knock-out (who is out throws confetti). A duel is three runs; the server works out both sides with
 * {@link SteekRit}: the beats (W, with the player's delay taken off), the aim (his look plus the wobble when the lances lock), the shield
 * (A/S/D until just before the clash). Nothing here hurts anyone, the points are all it knows.
 */
public class SteekPotje extends Potje {
    /** Waiting before a run (the herald), after the clash, after a duel (ticks). */
    public static final int OPSTEL = 60, EERST = 24, NA = 20, EINDE = 60;
    /** Lost a run by this many points: plof. */
    public static final int PLOF = 3;
    private static final String K = "vadsrijk.z8spelen.steek.";
    /** The opponent a player asked for (an old acquaintance; dev), for his next match. */
    static final Map<UUID, SteekLadder.Ruiter> GEVRAAGD = new ConcurrentHashMap<>();

    /** A player's result so far: his best duel. */
    static final class Staat {
        int ik, hij, duels;
        boolean gewonnen;
    }

    /** One side of a duel. */
    final class Kant {
        @Nullable
        final Deelnemer d;
        @Nullable
        final SteekLadder.Ruiter npc;
        final boolean b;
        @Nullable
        SteekpaardEntity paard;
        @Nullable
        RuiterEntity rijder;
        @Nullable
        SteekRit.Npc plan;
        int punten, schild = SteekRit.MIDDEN, slagen, raak, ritPunten;
        final int[] slag = new int[SteekRit.SLAGEN.length];
        boolean w, plof;
        long seed;
        /** Where the lance was when it locked: blocks beside, blocks above the opponent's feet. */
        double mikX = 9, mikH;

        Kant(@Nullable Deelnemer d, @Nullable SteekLadder.Ruiter npc, boolean b) {
            this.d = d;
            this.npc = npc;
            this.b = b;
        }

        @Nullable
        ServerPlayer speler() {
            return d == null ? null : SteekPotje.this.speler(d);
        }

        boolean weg() {
            return d != null && d.weg;
        }

        Component naam(@Nullable ServerPlayer kijker) {
            return npc != null ? npc.naam(kijker) : Component.literal(d == null ? "?" : d.naam);
        }
    }

    private enum Stap {
        OPSTELLEN, RIJDEN, NA, EINDE
    }

    private final SteekVeld veld = SteekVeld.nu();
    private final Random kans;
    @Nullable
    Kant a, b;
    private Stap stap = Stap.OPSTELLEN;
    private int stapT, rit;
    private long start;
    /** Knock-out: who still rides, who won this round. */
    private final List<Deelnemer> ronde = new ArrayList<>(), door = new ArrayList<>();
    private boolean over;

    public SteekPotje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
        kans = new Random(seed);
    }

    private Staat staat(Deelnemer d) {
        if (d.staat == null) {
            d.staat = new Staat();
        }
        return (Staat) d.staat;
    }

    // ---- the core's side -----------------------------------------------------------------------------------------------------------

    @Override
    protected void klaarzetten() {
        ronde.addAll(actief());
        if (ronde.size() > 2) {
            zeg(Component.translatable(K + "toernooi", ronde.size()).withStyle(ChatFormatting.GOLD));
        }
        volgendDuel();
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        staat(d);
        Kant k = kant(d);
        if (k == null) {
            naar(d, p, veld.wachtplek(d.baan), p.getYRot(), 0);
            return true;
        }
        return stijgOp(k);
    }

    @Override
    protected boolean houdVast() {
        return false;
    }

    @Override
    protected void start() {
        stap = Stap.OPSTELLEN;
        stapT = OPSTEL - EERST;   // (the countdown just was: the first run starts soon)
        kondigAan();
    }

    @Override
    protected int duur() {
        return 20 * 60 * 12;
    }

    @Override
    protected boolean magOp(Entity e) {
        if (!(e instanceof SteekpaardEntity s) || s.uit || !(a != null && a.paard == s || b != null && b.paard == s)) {
            return false;
        }
        // getting off: only sneaking off is refused (a teleport, the game itself may take you off)
        return !(e.getFirstPassenger() instanceof ServerPlayer p) || p.isShiftKeyDown();
    }

    @Override
    protected int sterren(Deelnemer d) {
        Staat s = staat(d);
        if (s.duels == 0) {
            return super.sterren(d);   // (dev command)
        }
        return s.gewonnen ? SteekRit.sterren(s.ik, s.hij) : 0;
    }

    @Override
    protected Component uitslagTekst(Deelnemer d) {
        Staat s = staat(d);
        return Component.literal(s.ik + " - " + s.hij);
    }

    @Override
    protected Vec3 veilig(Deelnemer d) {
        return SteekVeld.TEST != null ? veld.wachtplek(d.baan) : super.veilig(d);
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden r) {
        Kant k = kant(d);
        if (k != null && k.paard != null) {
            k.paard.uit = true;
            k.paard.ejectPassengers();
        }
        if (p != null) {
            SteekPayloads.stuur(p, new CompoundTag());
        }
        ronde.remove(d);
        door.remove(d);
    }

    @Override
    protected void opgeruimd() {
        over = true;
        a = null;
        b = null;
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Kant k = kant(d);
        if (k != null) {
            Kant ander = k == a ? b : a;
            regel(tag, Component.translatable(K + "rit", Math.min(SteekRit.RITTEN, rit + 1), SteekRit.RITTEN));
            regel(tag, Component.translatable(K + "stand", k.punten, ander == null ? 0 : ander.punten));
        }
    }

    // ---- duels ---------------------------------------------------------------------------------------------------------------------

    @Nullable
    Kant kant(Deelnemer d) {
        return a != null && a.d == d ? a : b != null && b.d == d ? b : null;
    }

    private Kant andere(Kant k) {
        return k == a ? b : a;
    }

    /** The next pair; false = nothing left to ride. */
    private boolean volgendDuel() {
        ruimDuel();
        ronde.removeIf(d -> d.weg);
        door.removeIf(d -> d.weg);
        if (ronde.isEmpty() && door.size() > 1) {
            ronde.addAll(door);
            door.clear();
        }
        if (ronde.isEmpty()) {
            return false;
        }
        Deelnemer een = ronde.remove(0);
        Deelnemer twee = ronde.isEmpty() ? null : ronde.remove(0);
        if (twee == null && deelnemers().size() > 1) {
            if (door.isEmpty()) {
                return false;   // (the last one left)
            }
            door.add(0, een);   // (an odd number: a free round)
            if (door.size() > 1) {
                ronde.addAll(door);
                door.clear();
                return volgendDuel();
            }
            return false;
        }
        a = new Kant(een, null, false);
        ServerPlayer p = speler(een);
        SteekLadder.Ruiter r = null;
        if (twee == null) {
            r = p == null ? null : GEVRAAGD.remove(p.getUUID());
            if (r == null) {
                r = p == null ? SteekLadder.ALLE.get(0) : SteekLadder.volgende(p);
            }
        }
        b = new Kant(twee, r, true);
        rit = 0;
        zetPaard(a);
        zetPaard(b);
        return true;
    }

    private void zetPaard(Kant k) {
        ServerPlayer p = k.speler();
        SteekpaardEntity e = Z8RijdierenRegistry.STEEKPAARD.get().create(level, EntitySpawnReason.EVENT);
        if (e == null) {
            return;
        }
        e.vanPotje = true;
        e.potje = this;
        e.zetUiterlijk(k.npc != null ? Uiterlijk.maak(k.npc.vacht(), "", "") : p == null ? "" : Z8Rijdieren.paardLook(p));
        boolean om = rit % 2 == 1;
        e.opstellen(veld.start(k.b, om), veld.heen(k.b, om));
        k.paard = maak(e);
        if (k.npc != null && k.paard != null) {
            RuiterEntity g = RuiterEntity.maak(level, k.npc.variant(), k.npc.kleren(), k.npc.naam(p == null ? ander(k) : p));
            if (g != null) {
                g.zichtbaar = e::zichtbaarVoor;
                g.snapTo(e.getX(), e.getY() + 2, e.getZ(), e.getYRot(), 0);
                k.rijder = maak(g);
                if (k.rijder != null) {
                    k.rijder.startRiding(k.paard, true, false);
                }
            }
        }
    }

    @Nullable
    private ServerPlayer ander(Kant k) {
        Kant o = andere(k);
        return o == null ? null : o.speler();
    }

    private void ruimDuel() {
        for (Kant k : new Kant[] {a, b}) {
            if (k != null) {
                if (k.paard != null) {
                    k.paard.uit = true;
                    k.paard.ejectPassengers();
                }
                weg(k.rijder);
                weg(k.paard);
            }
        }
        a = null;
        b = null;
    }

    private boolean stijgOp(Kant k) {
        ServerPlayer p = k.speler();
        if (p == null || k.paard == null) {
            return k.paard != null;
        }
        if (p.getVehicle() == k.paard) {
            return true;
        }
        Vec3 w = k.paard.position();
        naar(k.d, p, w, k.paard.getYRot(), 0);
        verplaatst(k.d);
        p.setYRot(k.paard.getYRot());
        return p.startRiding(k.paard, true, true);
    }

    private void kondigAan() {
        if (a == null || b == null) {
            return;
        }
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p == null) {
                continue;
            }
            p.sendSystemMessage(Component.translatable(K + "tegen", a.naam(p), b.naam(p)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.translatable(K + "trompetje." + level.getRandom().nextInt(6)).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
            if (b.npc != null) {
                p.sendSystemMessage(Component.literal("").append(b.naam(p)).append(": ").append(b.npc.zin(p)).withStyle(ChatFormatting.GRAY));
            }
            geluid(p, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0), 0.5f, 1.2f);
        }
        stuurStaat(true);
    }

    // ---- the clock -----------------------------------------------------------------------------------------------------------------

    @Override
    protected void tik(int t) {
        if (over || a == null || b == null) {
            klaar();
            return;
        }
        if (a.weg() || b.weg()) {   // (he left: the runs so far count, no bonus)
            Kant rest = a.weg() ? b : a;
            if (rest.d != null && !rest.weg()) {
                balk(rest.d, Component.translatable(K + "weg").withStyle(ChatFormatting.GRAY));
            }
            eindDuel();
            return;
        }
        stapT++;
        switch (stap) {
            case OPSTELLEN -> opstellen();
            case RIJDEN -> rijden();
            case NA -> {
                volg();
                if (level.getGameTime() - start >= SteekRit.DUUR + NA) {
                    rit++;
                    if (rit >= SteekRit.RITTEN) {
                        stap = Stap.EINDE;
                        stapT = 0;
                        meldEinde();
                    } else {
                        stap = Stap.OPSTELLEN;
                        stapT = 0;
                        zetKlaar();
                    }
                }
            }
            case EINDE -> {
                if (stapT >= EINDE) {
                    eindDuel();
                }
            }
        }
        if (!over && tikken() % 10 == 0) {
            stuurStaat(false);
        }
    }

    private void zetKlaar() {
        boolean om = rit % 2 == 1;
        for (Kant k : new Kant[] {a, b}) {
            if (k.paard != null) {
                k.paard.uit = false;
                k.paard.opstellen(veld.start(k.b, om), veld.heen(k.b, om));
                if (k.plof && k.rijder != null) {
                    k.rijder.startRiding(k.paard, true, false);
                }
            }
            if (k.d != null) {
                verplaatst(k.d);
                stijgOp(k);
            }
            k.plof = false;
        }
        zegBeiden(k -> Component.translatable(K + "rit", rit + 1, SteekRit.RITTEN).withStyle(ChatFormatting.GOLD));
        stuurStaat(true);
    }

    private void opstellen() {
        for (Kant k : new Kant[] {a, b}) {
            if (k.d != null && !k.weg() && k.speler() != null && k.speler().getVehicle() != k.paard) {
                stijgOp(k);
            }
            toetsen(k, -1);
        }
        if (stapT < OPSTEL) {
            return;
        }
        start = level.getGameTime() + 1;
        for (Kant k : new Kant[] {a, b}) {
            k.slagen = 0;
            java.util.Arrays.fill(k.slag, -1);
            k.raak = -1;
            k.ritPunten = 0;
            k.w = true;
            k.seed = kans.nextLong();
            k.plan = k.npc == null ? null : k.npc.rit(rit, new Random(k.seed));
            if (k.paard != null) {
                k.paard.rij(start);
            }
        }
        stap = Stap.RIJDEN;
        stapT = 0;
        zegBeiden(k -> Component.translatable(K + "hoefslag").withStyle(ChatFormatting.YELLOW));
        stuurStaat(true);
    }

    private void rijden() {
        int t = (int) (level.getGameTime() - start);
        volg();
        for (Kant k : new Kant[] {a, b}) {
            toetsen(k, t);
            for (int slag : SteekRit.SLAGEN) {
                if (t == slag && k.paard != null) {
                    level.playSound(null, k.paard.getX(), k.paard.getY(), k.paard.getZ(), SoundEvents.HORSE_GALLOP, SoundSource.NEUTRAL, 0.9f, 1f);
                }
            }
            lans(k, t);
        }
        if (t == SteekRit.SLAGEN[2] + SteekRit.GOED + 1) {
            zegBeiden(k -> Component.translatable(K + "richt").withStyle(ChatFormatting.AQUA));
        }
        if (t == SteekRit.SLOT) {
            for (Kant k : new Kant[] {a, b}) {
                mik(k);
            }
        }
        if (t == SteekRit.KLAP) {
            klap();
        }
        if (t >= SteekRit.KLAP + 1) {
            stap = Stap.NA;
            stapT = 0;
        }
    }

    /** (the riders stay on their horses; a player who got off some way is put back) */
    private void volg() {
        for (Kant k : new Kant[] {a, b}) {
            if (k.d != null && !k.weg() && !k.plof) {
                ServerPlayer p = k.speler();
                if (p != null && p.getVehicle() != k.paard && p.position().distanceToSqr(k.paard == null ? p.position() : k.paard.position()) < 100) {
                    stijgOp(k);
                }
            }
        }
    }

    /** The keys: W on the beat, A/S/D the shield. t &lt; 0 = waiting (only the shield). */
    private void toetsen(Kant k, int t) {
        if (k.plan != null) {
            if (t >= 0 && t <= SteekRit.KLAP) {
                k.schild = k.plan.schild(t);
                for (int i = 0; i < SteekRit.SLAGEN.length; i++) {
                    if (t == SteekRit.SLAGEN[i]) {
                        k.slag[i] = i < k.plan.slagen ? 1 : 0;
                    }
                }
                k.slagen = k.plan.slagen;
            }
        } else if (k.speler() != null) {
            ServerPlayer p = k.speler();
            Input in = Spelinvoer.van(p);
            if (t < SteekRit.SCHILD_TOT) {
                int s = in.left() && !in.right() ? SteekRit.HOOG : in.right() && !in.left() ? SteekRit.LAAG : in.backward() ? SteekRit.MIDDEN : k.schild;
                if (s != k.schild) {
                    k.schild = s;
                    geluid(p, SoundEvents.ARMOR_EQUIP_IRON, 0.5f, 1.3f);
                    stuurStaat(true);
                }
            }
            if (t >= 0 && in.forward() && !k.w) {
                double tt = t - Math.min(6, Math.max(0, vertraging(p) / 50.0));
                int beste = -1;
                for (int i = 0; i < SteekRit.SLAGEN.length; i++) {
                    if (Math.abs(tt - SteekRit.SLAGEN[i]) <= SteekRit.GOED && k.slag[i] < 0) {
                        beste = i;
                    }
                }
                if (beste < 0) {
                    for (int i = 0; i < SteekRit.SLAGEN.length; i++) {   // (between the beats: that one is missed; hammering W does not help)
                        if (k.slag[i] < 0 && Math.abs(tt - SteekRit.SLAGEN[i]) < 9) {
                            k.slag[i] = 0;
                            p.sendOverlayMessage(Component.translatable(K + "slag.mis").withStyle(ChatFormatting.GRAY));
                            break;
                        }
                    }
                } else {
                    int q = SteekRit.slag(beste, tt);
                    k.slag[beste] = q;
                    k.slagen++;
                    p.sendOverlayMessage(Component.translatable(K + (q == 2 ? "slag.perfect" : "slag.goed")).withStyle(q == 2 ? ChatFormatting.GOLD : ChatFormatting.GREEN));
                    geluid(p, SoundEvents.NOTE_BLOCK_XYLOPHONE, 0.9f, 1f + 0.2f * k.slagen);
                    if (k.paard != null) {
                        level.sendParticles(ParticleTypes.CLOUD, k.paard.getX(), k.paard.getY() + 0.3, k.paard.getZ(), 6, 0.5, 0.1, 0.5, 0.03);
                    }
                }
                stuurStaat(true);
            }
            k.w = in.forward();
        }
        if (k.paard != null) {
            k.paard.zetSchild(k.schild);
        }
    }

    private static int vertraging(ServerPlayer p) {
        return p.connection == null ? 0 : p.connection.latency();
    }

    /** Where the lance points on screen (for everyone who watches): the rider's look, or at what the opponent aims at. */
    private void lans(Kant k, int t) {
        if (k.paard == null) {
            return;
        }
        if (t < SteekRit.SLAGEN[2]) {
            k.paard.zetLans(0, -25);
            return;
        }
        if (t > SteekRit.KLAP) {
            return;
        }
        Kant o = andere(k);
        ServerPlayer p = k.speler();
        if (t > SteekRit.SLOT && p != null) {
            return;   // locked
        }
        if (p != null) {
            double[] z = SteekRit.zwabber(k.seed, t, k.slagen);
            k.paard.zetLans((float) Mth.clamp(Mth.wrapDegrees(p.getYRot() + z[0] - k.paard.getYRot()), -40, 40), (float) Mth.clamp(-p.getXRot() - z[1], -30, 30));
        } else if (k.plan != null && o.paard != null) {
            Vec3 d = o.paard.position().subtract(k.paard.position());
            double h = (k.plan.mikt == SteekRit.HOOG ? SteekRit.H_PLUIM : k.plan.mikt == SteekRit.MIDDEN ? SteekRit.H_BUIK : SteekRit.H_ENKEL) - 2.4;
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            k.paard.zetLans((float) Mth.clamp(Mth.wrapDegrees(yaw - k.paard.getYRot()), -40, 40), (float) Math.toDegrees(Math.atan2(h, Math.max(4, d.horizontalDistance()))));
        }
    }

    /** The lances lock: what this side will hit is fixed now (apart from the other's shield). */
    private double[] mikpunt(Kant k) {
        Kant o = andere(k);
        ServerPlayer p = k.speler();
        if (p == null || o.paard == null) {
            return new double[] {9, 0};
        }
        double[] z = SteekRit.zwabber(k.seed, SteekRit.SLOT, k.slagen);
        return mikpunt(p.getEyePosition(), p.getYRot() + z[0], p.getXRot() + z[1], o.paard.position());
    }

    /** {blocks beside, blocks above the feet} of the opponent where this look points. */
    static double[] mikpunt(Vec3 oog, double yaw, double pitch, Vec3 doel) {
        Vec3 d = doel.subtract(oog);
        double ver = Math.max(1, d.horizontalDistance());
        double fout = Mth.wrapDegrees(yaw - Math.toDegrees(Math.atan2(-d.x, d.z)));
        if (Math.abs(fout) > 60) {
            return new double[] {9, 0};
        }
        double r = Math.toRadians(fout);
        return new double[] {ver * Math.tan(r), oog.y - ver / Math.cos(r) * Math.tan(Math.toRadians(pitch)) - doel.y};
    }

    private void mik(Kant k) {
        double[] m = mikpunt(k);
        k.mikX = m[0];
        k.mikH = m[1];
    }

    private void klap() {
        for (Kant k : new Kant[] {a, b}) {
            Kant o = andere(k);
            k.raak = k.plan != null ? k.plan.raakt(o.schild) : SteekRit.trefpunt(k.mikX, k.mikH, o.schild);
        }
        for (Kant k : new Kant[] {a, b}) {
            k.ritPunten = SteekRit.punten(k.raak, k.slagen, andere(k).raak == SteekRit.SCHILD);
            k.punten += k.ritPunten;
        }
        Vec3 m = veld.midden().add(0, 2.4, 0);
        level.playSound(null, m.x, m.y, m.z, SoundEvents.WOOL_BREAK, SoundSource.NEUTRAL, 1.6f, 0.7f);
        level.playSound(null, m.x, m.y, m.z, SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.7f, 1.2f);
        level.sendParticles(ParticleTypes.CLOUD, m.x, m.y, m.z, 20, 1.2, 0.8, 1.2, 0.05);
        level.sendParticles(ParticleTypes.WAX_ON, m.x, m.y, m.z, 24, 1.4, 1, 1.4, 0.2);
        for (Kant k : new Kant[] {a, b}) {
            Kant o = andere(k);
            if (k.d != null && !k.weg()) {
                String wat = k.raak == SteekRit.PLUIM ? "pluim" : k.raak == SteekRit.BUIK ? "buik" : k.raak == SteekRit.SCHILD ? "schild" : "lucht";
                net.minecraft.network.chat.MutableComponent c = Component.translatable(K + "raak." + wat)
                        .withStyle(k.raak >= SteekRit.BUIK ? ChatFormatting.GOLD : ChatFormatting.WHITE);
                if (o.raak == SteekRit.SCHILD) {
                    c.append("  ").append(Component.translatable(K + "weer").withStyle(ChatFormatting.AQUA));
                }
                balk(k.d, c);
            }
            if (o.ritPunten - k.ritPunten >= PLOF) {
                plof(k);
            }
        }
        stuurStaat(true);
    }

    /** Into the bale of fluff; the horse rides on alone, very proud. */
    private void plof(Kant k) {
        k.plof = true;
        if (k.paard == null) {
            return;
        }
        k.paard.uit = true;
        Vec3 zij = veld.start(k.b, false).subtract(veld.start(!k.b, true)).normalize();
        Vec3 w = k.paard.position().add(zij.scale(2.4));
        ServerPlayer p = k.speler();
        if (p != null) {
            p.stopRiding();
            if (p.getVehicle() == null) {
                verplaatst(k.d);
                naar(k.d, p, w.add(0, 0.2, 0), p.getYRot(), p.getXRot());
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, false));
                p.setDeltaMovement(zij.x * 0.2, 0.45, zij.z * 0.2);
                p.hurtMarked = true;
            }
            p.sendSystemMessage(Component.translatable(K + "plof").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (k.rijder != null) {
            k.rijder.stopRiding();
            k.rijder.snapTo(w.x, w.y, w.z, k.paard.getYRot(), 0);
        }
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, w.x, w.y + 1, w.z, 60, 0.9, 0.6, 0.9, 0.05);
        level.sendParticles(ParticleTypes.POOF, w.x, w.y + 0.4, w.z, 16, 0.8, 0.3, 0.8, 0.03);
        level.playSound(null, w.x, w.y, w.z, SoundEvents.WOOL_FALL, SoundSource.NEUTRAL, 1.5f, 0.8f);
    }

    private void meldEinde() {
        for (Kant k : new Kant[] {a, b}) {
            if (k.d == null || k.weg()) {
                continue;
            }
            Kant o = andere(k);
            boolean win = k.punten > o.punten;
            Component c = Component.translatable(K + (win ? "win" : k.punten == o.punten ? "gelijk" : "verlies"), k.punten, o.punten)
                    .withStyle(win ? ChatFormatting.GOLD : ChatFormatting.WHITE);
            ServerPlayer p = k.speler();
            if (p != null) {
                p.sendSystemMessage(c);
                geluid(p, win ? net.minecraft.core.Holder.direct(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE) : SoundEvents.NOTE_BLOCK_BELL, 0.7f, 1.2f);
            }
            if (k.paard != null) {
                level.sendParticles(win ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.HEART, k.paard.getX(), k.paard.getY() + 3, k.paard.getZ(), 14, 0.6, 0.4, 0.6, 0);
            }
        }
        stuurStaat(true);
    }

    /** A duel is over: the scores, who goes on, the next pair or the end. */
    private void eindDuel() {
        Kant ka = a, kb = b;
        for (Kant k : new Kant[] {ka, kb}) {
            if (k.d == null || k.weg()) {
                continue;
            }
            Kant o = k == ka ? kb : ka;
            Staat s = staat(k.d);
            s.duels++;
            boolean win = k.punten > o.punten || o.weg() && rit > 0 && k.punten >= o.punten && k.punten > 0;
            if (s.duels == 1 || win && (!s.gewonnen || k.punten > s.ik)) {
                s.ik = k.punten;
                s.hij = o.punten;
                s.gewonnen = win;
                k.d.score = k.punten;
            }
            if (win && o.npc != null && k.speler() != null && SteekLadder.versla(k.speler(), o.npc)
                    && SteekLadder.aantal(k.speler()) == SteekLadder.ALLE.size()) {
                k.speler().sendSystemMessage(Component.translatable(K + "ladder.klaar").withStyle(ChatFormatting.GOLD));
            }
        }
        if (deelnemers().size() > 2) {
            Kant wint = ka.weg() ? kb : kb.weg() ? ka : ka.punten != kb.punten ? (ka.punten > kb.punten ? ka : kb) : kans.nextBoolean() ? ka : kb;
            if (wint.d != null && !wint.weg()) {
                door.add(wint.d);
            }
            Kant verloor = wint == ka ? kb : ka;
            ServerPlayer p = verloor.speler();
            if (p != null) {
                ruimVoor(verloor);
                naar(verloor.d, p, veld.wachtplek(verloor.d.baan), p.getYRot(), 0);
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 2, p.getZ(), 40, 1, 0.5, 1, 0.05);
            }
            if (volgendDuel()) {
                stap = Stap.OPSTELLEN;
                stapT = 0;
                for (Kant k : new Kant[] {a, b}) {
                    if (k.d != null) {
                        stijgOp(k);
                    }
                }
                kondigAan();
                return;
            }
            if (!door.isEmpty()) {
                zeg(Component.translatable(K + "toernooi.win", door.get(0).naam).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
        klaar();
    }

    private void ruimVoor(Kant k) {
        if (k.paard != null) {
            k.paard.uit = true;
            k.paard.ejectPassengers();
        }
    }

    private void zegBeiden(java.util.function.Function<Kant, Component> f) {
        for (Kant k : new Kant[] {a, b}) {
            if (k != null && k.d != null && !k.weg()) {
                balk(k.d, f.apply(k));
            }
        }
    }

    // ---- what the riders see -------------------------------------------------------------------------------------------------------

    private void stuurStaat(boolean nu) {
        for (Kant k : new Kant[] {a, b}) {
            ServerPlayer p = k == null ? null : k.speler();
            if (p == null) {
                continue;
            }
            Kant o = andere(k);
            CompoundTag t = new CompoundTag();
            t.putString("stap", stap.name());
            t.putLong("start", stap == Stap.RIJDEN || stap == Stap.NA ? start : -1);
            t.putInt("rit", Math.min(rit + 1, SteekRit.RITTEN));
            t.putInt("ik", k.punten);
            t.putInt("hij", o.punten);
            t.putInt("schild", k.schild);
            t.putInt("slagen", k.slagen);
            t.putIntArray("slag", k.slag.clone());
            t.putLong("seed", k.seed);
            t.putInt("paard", k.paard == null ? -1 : k.paard.getId());
            t.putInt("ander", o.paard == null ? -1 : o.paard.getId());
            nl.juiced.guhs.taal.Tekst.put(t, "naam", o.naam(p));
            SteekPayloads.stuur(p, t);
        }
    }

    // ---- tests / dev ---------------------------------------------------------------------------------------------------------------

    /** (tests) the run in play and its tick, the points of this player and his opponent. */
    int rit() {
        return rit;
    }

    int ritTik() {
        return stap == Stap.RIJDEN || stap == Stap.NA ? (int) (level.getGameTime() - start) : -1;
    }

    int[] punten(Deelnemer d) {
        Kant k = kant(d);
        return k == null ? new int[] {staat(d).ik, staat(d).hij} : new int[] {k.punten, andere(k).punten};
    }

    @Nullable
    SteekpaardEntity paard(Deelnemer d) {
        Kant k = kant(d);
        return k == null ? null : k.paard;
    }

    @Nullable
    SteekpaardEntity paardVanAnder(Deelnemer d) {
        Kant k = kant(d);
        return k == null ? null : andere(k).paard;
    }
}
