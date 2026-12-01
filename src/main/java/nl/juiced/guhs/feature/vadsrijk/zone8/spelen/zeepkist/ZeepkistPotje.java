package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.RuiterEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Toeter;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.Z8RijdierenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Zone 8, the soapbox race: one race down De Glibberberg. Always at least four soapboxes (players + bots), at most eight players in two
 * rows; or alone against a ghost (your own best / this week's fastest). The time is the server's; the five gates go in order (missed = a
 * second, a bit back); a ride the server had to correct is no record. The rider's game drives without delay ({@link LijnEntity}).
 */
public class ZeepkistPotje extends Potje implements LijnEntity.Rit {
    public static final int VAKKEN = 4, MAX_TICKS = 20 * 150, NAKOMERS = 20 * 30;
    /** The three pushes in the countdown: W on these ticks. */
    public static final int[] DUWEN = {18, 36, 54};
    public static final int DUW_RUIM = 6;
    private static final String K = "vadsrijk.z8spelen.zeepkist.";
    private static final AtomicInteger NUMMER = new AtomicInteger(1);

    /** Who a player wants to race: with the bots (default), his own ghost, the week's ghost. For his next race. */
    public enum Modus {
        BOTS, GEEST, WEEK
    }

    static final Map<UUID, Modus> MODUS = new ConcurrentHashMap<>();

    /** A player's ride. */
    static final class Rijder {
        @Nullable
        KistEntity kist;
        int duwen, poort, terug, klaarOp = -1, plek;
        final boolean[] geduwd = new boolean[DUWEN.length];
        boolean w, correctie;
        double vorigeS;
        final List<Integer> spoor = new ArrayList<>();
        String look = "";
    }

    /** A bot. */
    static final class Bot {
        final ZeepkistRijden.Bot soort;
        final GuhVariant variant;
        final List<GuhClothes> kleren;
        final String look;
        final LijnEntity.Stand st = new LijnEntity.Stand();
        final Random r;
        int baan, wacht, klaarOp = -1;
        @Nullable
        KistEntity kist;
        @Nullable
        RuiterEntity rijder;

        Bot(ZeepkistRijden.Bot soort, GuhVariant variant, String look, long seed, GuhClothes... kleren) {
            this.soort = soort;
            this.variant = variant;
            this.look = look;
            this.kleren = List.of(kleren);
            r = new Random(seed);
        }
    }

    private final int nummer = NUMMER.getAndIncrement();
    private final Zeepkistbaan z = Zeepkistbaan.nu();
    private final List<Bot> bots = new ArrayList<>();
    private final List<int[]> glad = new ArrayList<>();
    private Modus modus = Modus.BOTS;
    @Nullable
    private Geesten.Geest geest;
    @Nullable
    private KistEntity geestKist;
    private int eersteKlaar = -1;
    private boolean over, klaargezet;

    public ZeepkistPotje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
    }

    private Rijder rijder(Deelnemer d) {
        if (d.staat == null) {
            d.staat = new Rijder();
        }
        return (Rijder) d.staat;
    }

    /** A grid spot: four lanes, the second row a bit back. */
    private double[] vak(int i) {
        double lat = Mth.lerp((i % VAKKEN) / (double) (VAKKEN - 1), -z.half() + 0.2, z.half() - 0.2);
        return new double[] {Math.max(0.3, z.start - 1.2 - (i / VAKKEN) * 2.6), lat};
    }

    // ---- the core's side -----------------------------------------------------------------------------------------------------------

    @Override
    protected void klaarzetten() {
        klaargezet = true;
        Baandingen.erbij(level, this);
        List<Deelnemer> l = actief();
        ServerPlayer een = l.isEmpty() ? null : speler(l.get(0));
        if (een != null) {
            Modus m = MODUS.remove(een.getUUID());
            if (m != null && l.size() == 1) {
                modus = m;
                Geesten g = Geesten.get(level.getServer());
                geest = m == Modus.GEEST ? g.eigen(een.getUUID()) : m == Modus.WEEK ? g.week() : null;
                if (geest == null && m != Modus.BOTS) {
                    een.sendSystemMessage(Component.translatable(K + "geen_geest").withStyle(ChatFormatting.GRAY));
                    modus = Modus.BOTS;
                }
            }
        }
        if (modus == Modus.BOTS && l.size() < VAKKEN) {
            boolean na = een != null && Questlog.vlag(een, Z8Ids.VLAG_ONTHULD);
            List<Bot> alle = new ArrayList<>(List.of(
                    new Bot(new ZeepkistRijden.Bot("badkuip", 0.85, 3, 0, false, 0.5), GuhVariant.NORMAL, "badkuip", seed + 1, GuhClothes.KNIGHT_HELMET),
                    new Bot(new ZeepkistRijden.Bot("zwaan", 0.65, 2, -0.6, false, 0.3), GuhVariant.SNOW, "", seed + 2, GuhClothes.KOORSTRIKJE),
                    new Bot(new ZeepkistRijden.Bot("beer", 0.40, 1, 0, false, 0.2), GuhVariant.CHOCO, "zuurstok", seed + 3, GuhClothes.KNIGHT_HELMET),
                    na ? new Bot(new ZeepkistRijden.Bot("elf", 0.30, 0, 1.2, true, 0), GuhVariant.SNOW, "", seed + 4)
                            : new Bot(new ZeepkistRijden.Bot("das", 0.55, 2, 1.4, false, 0), GuhVariant.SNOW, "", seed + 4, GuhClothes.KNIGHT_HELMET)));
            while (l.size() + bots.size() < VAKKEN && !alle.isEmpty()) {
                // (the bathtub and the Das's soapbox are always there first)
                Bot b = alle.remove(bots.size() == 1 ? alle.size() - 1 : 0);
                b.baan = l.size() + bots.size();
                double[] v = vak(b.baan);
                b.st.s = v[0];
                b.st.lat = v[1];
                bots.add(b);
            }
        }
        for (Bot b : bots) {
            zorgBot(b);
        }
        if (geest != null && een != null) {
            geestKist = kist(z.start, 0, geest.look(), null);
            if (geestKist != null) {
                geestKist.zetGeest(een.getUUID());
                geestKist.setCustomName(Component.translatable(K + "geest", geest.naam()));
                geestKist = maak(geestKist);
            }
        }
    }

    @Nullable
    private KistEntity kist(double s, double lat, String look, @Nullable Component naam) {
        KistEntity k = Z8RijdierenRegistry.KIST.get().create(level, EntitySpawnReason.EVENT);
        if (k == null) {
            return null;
        }
        k.zetBaan(z.baan);
        k.zetUiterlijk(look);
        k.zetRace(nummer);
        k.rit = this;
        k.st.s = s;
        k.st.lat = lat;
        k.sync();
        k.zetOp();
        if (naam != null) {
            k.setCustomName(naam);
        }
        return k;
    }

    /** The bot's soapbox is there whenever its place is in a live chunk (a bot far ahead goes on without one). */
    private void zorgBot(Bot b) {
        if (b.kist != null && !b.kist.isRemoved()) {
            return;
        }
        if (!level.isPositionEntityTicking(BlockPos.containing(z.baan.op(b.st.s, b.st.lat)))) {
            return;
        }
        if (b.rijder != null) {
            weg(b.rijder);
        }
        KistEntity k = kist(b.st.s, b.st.lat, b.look.isEmpty() ? "" : Uiterlijk.maak(b.look, "", ""), null);
        b.kist = k == null ? null : maak(k);
        if (b.kist == null) {
            return;
        }
        b.kist.zetFase(LijnEntity.WACHT);
        RuiterEntity r = RuiterEntity.maak(level, b.variant, b.kleren, Component.translatable(K + "bot." + b.soort.id()));
        if (r != null) {
            r.snapTo(b.kist.getX(), b.kist.getY() + 0.5, b.kist.getZ(), b.kist.getYRot(), 0);
            b.rijder = maak(r);
            if (b.rijder != null) {
                b.rijder.startRiding(b.kist, true, false);
            }
        }
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Rijder r = rijder(d);
        double[] v = vak(d.baan);
        r.look = Z8Rijdieren.kistLook(p);
        KistEntity k = kist(v[0], v[1], r.look, null);
        r.kist = k == null ? null : maak(k);
        if (r.kist == null) {
            return false;
        }
        r.vorigeS = v[0];
        naar(d, p, r.kist.position(), r.kist.getYRot(), 8);
        if (!p.startRiding(r.kist, true, true)) {
            return false;
        }
        p.setYRot(r.kist.getYRot());
        p.sendSystemMessage(Component.translatable(K + "uitleg").withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Override
    protected boolean houdVast() {
        return false;
    }

    @Override
    protected void aftellen(Deelnemer d, ServerPlayer p) {
        Rijder r = rijder(d);
        verplaatst(d);
        int t = tikken();
        for (int duw : DUWEN) {
            if (t == duw) {
                geluid(p, SoundEvents.NOTE_BLOCK_BASEDRUM, 1f, 1f);
                p.sendOverlayMessage(Component.translatable(K + "start").withStyle(ChatFormatting.YELLOW));
            }
        }
        boolean w = Spelinvoer.van(p).forward();
        if (w && !r.w) {
            double tt = t - Math.min(6, p.connection == null ? 0 : p.connection.latency() / 50.0);
            for (int i = 0; i < DUWEN.length; i++) {
                if (!r.geduwd[i] && Math.abs(tt - DUWEN[i]) <= 9) {
                    r.geduwd[i] = true;   // (one push per beat: hammering W does not help)
                    if (Math.abs(tt - DUWEN[i]) <= DUW_RUIM) {
                        r.duwen++;
                        p.sendOverlayMessage(r.duwen == DUWEN.length ? Component.translatable(K + "duw.raket").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                : Component.translatable(K + "duw", r.duwen).withStyle(ChatFormatting.GREEN));
                        geluid(p, SoundEvents.NOTE_BLOCK_XYLOPHONE, 0.9f, 0.9f + 0.2f * r.duwen);
                    }
                    break;
                }
            }
        }
        r.w = w;
    }

    @Override
    protected void start() {
        for (Deelnemer d : actief()) {
            Rijder r = rijder(d);
            if (r.kist != null) {
                r.kist.zetFase(LijnEntity.RIJDT);
                r.kist.zetTerug(r.kist.st.s, r.kist.st.lat, ZeepkistRijden.START_V + r.duwen * ZeepkistRijden.DUW_V);
                r.vorigeS = r.kist.st.s;
                r.spoor.add(Geesten.pak(r.kist.st.s));
                r.spoor.add(Geesten.pak(r.kist.st.lat));
            }
        }
        for (Bot b : bots) {
            b.st.v = ZeepkistRijden.START_V + b.soort.duwen() * ZeepkistRijden.DUW_V;
        }
        for (Bot b : bots) {
            if (b.baan == actief().size()) {
                zeg(Component.literal("").append(Component.translatable(K + "bot." + b.soort.id())).append(": ")
                        .append(Component.translatable(K + "bot." + b.soort.id() + ".zin")).withStyle(ChatFormatting.GRAY));
            }
        }
        elk((d, p) -> p.sendOverlayMessage(Component.translatable(K + "af").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
    }

    @Override
    protected int duur() {
        return MAX_TICKS;
    }

    @Override
    protected boolean magOp(Entity e) {
        if (!(e instanceof KistEntity k) || k.uit || k.race() != nummer) {
            return false;
        }
        return !(e.getFirstPassenger() instanceof ServerPlayer p) || p.isShiftKeyDown();   // (only sneaking off is refused)
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden r) {
        Rijder x = rijder(d);
        if (x.kist != null) {
            x.kist.uit = true;
            x.kist.ejectPassengers();
            weg(x.kist);
            x.kist = null;
        }
    }

    @Override
    protected void opgeruimd() {
        over = true;
        if (klaargezet) {
            Baandingen.eraf(level, this);
        }
        bots.clear();
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Rijder r = rijder(d);
        regel(tag, Component.translatable(K + "hud.plek", plek(r), actief().size() + bots.size()));
        regel(tag, Component.translatable(K + "poort", Math.min(z.poorten.size(), r.poort), z.poorten.size()));
        if (r.kist != null && r.kist.bel()) {
            regel(tag, Component.translatable(K + "bel"));
        }
    }

    private int plek(Rijder r) {
        if (r.klaarOp >= 0) {
            return r.plek;
        }
        double s = r.kist == null ? 0 : r.kist.st.s;
        int n = 1;
        for (Deelnemer d : actief()) {
            Rijder x = rijder(d);
            if (x != r && (x.klaarOp >= 0 || x.kist != null && x.kist.st.s > s)) {
                n++;
            }
        }
        for (Bot b : bots) {
            n += b.klaarOp >= 0 || b.st.s > s ? 1 : 0;
        }
        return n;
    }

    // ---- the clock -----------------------------------------------------------------------------------------------------------------

    /** (LijnEntity.Rit) the soapboxes stay as long as the race lasts. */
    @Override
    public boolean tik(LijnEntity e) {
        return !over;
    }

    @Override
    protected void tik(int t) {
        List<Double> waar = new ArrayList<>();
        for (Deelnemer d : new ArrayList<>(actief())) {
            ServerPlayer p = speler(d);
            Rijder r = rijder(d);
            if (p == null || d.klaar) {
                continue;
            }
            if (r.kist == null || r.kist.isRemoved()) {
                klaarMet(d, p, r, -1);
                continue;
            }
            if (p.getVehicle() != r.kist) {
                if (p.position().distanceToSqr(r.kist.position()) > 100) {
                    continue;   // (teleported away: the core's check stops him)
                }
                verplaatst(d);
                p.startRiding(r.kist, true, true);
            }
            rijd(d, p, r, t);
            if (!d.klaar) {
                waar.add(r.kist.st.s);
            }
        }
        for (Bot b : bots) {
            rijd(b, t);
            waar.add(b.st.s);
        }
        if (geestKist != null && geest != null && !geestKist.isRemoved()) {
            geestKist.st.s = geest.s(t);
            geestKist.st.lat = geest.lat(t);
            geestKist.sync();
            geestKist.zetOp();
        }
        if (t % 4 == 0 && !over) {
            Baandingen.tik(level, waar);
            for (int i = glad.size() - 1; i >= 0; i--) {
                glad.get(i)[3] -= 4;
                if (glad.get(i)[3] <= 0) {
                    glad.remove(i);
                    stuurGlad();
                } else {
                    Vec3 v = z.baan.op(glad.get(i)[0] / 16.0, glad.get(i)[1] / 16.0);
                    level.sendParticles(ParticleTypes.BUBBLE_POP, v.x, v.y + 0.2, v.z, 3, 0.5, 0.05, 0.5, 0.01);
                }
            }
        }
        if (!over && eersteKlaar >= 0 && t - eersteKlaar > NAKOMERS) {
            eind();
        }
    }

    private void rijd(Deelnemer d, ServerPlayer p, Rijder r, int t) {
        KistEntity k = r.kist;
        if (r.terug > 0) {
            if (--r.terug == 0) {
                k.zetFase(LijnEntity.RIJDT);
                k.zetTerug(k.st.s, k.st.lat, ZeepkistRijden.START_V + 0.1);
            }
            r.vorigeS = k.st.s;
            return;
        }
        if (!k.gezien) {
            k.simuleer(LijnEntity.invoer(Spelinvoer.van(p)));
        }
        double s0 = r.vorigeS, s1 = k.st.s;
        r.vorigeS = s1;
        r.correctie |= k.gecorrigeerd;
        for (int i = 0; i < z.dingen.size(); i++) {
            Zeepkistbaan.Ding b = z.dingen.get(i);
            if (b.soort() == Zeepkistbaan.Soort.BEL && b.s() > s0 && b.s() <= s1 && Math.abs(k.st.lat - b.lat()) < 1.2 && !k.bel()) {
                k.zetBel(true);
            }
        }
        if (r.poort < z.poorten.size() && s1 >= z.poorten.get(r.poort).s()) {
            Zeepkistbaan.Poort g = z.poorten.get(r.poort);
            if (Math.abs(k.st.lat - g.lat()) <= Zeepkistbaan.POORT + 0.25) {
                r.poort++;
                geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1f + 0.1f * r.poort);
            } else {
                balk(d, Component.translatable(K + "gemist").withStyle(ChatFormatting.GOLD));
                geluid(p, SoundEvents.NOTE_BLOCK_BASS, 0.9f, 0.7f);
                k.zetFase(LijnEntity.WACHT);
                verplaatst(d);
                k.zetTerug(Math.max(z.start, g.s() - 8), Mth.clamp(g.lat(), -z.half(), z.half()), 0);
                r.terug = 20;
                r.vorigeS = k.st.s;
                return;
            }
        }
        if (t % Geesten.ELKE == 0) {
            r.spoor.add(Geesten.pak(k.st.s));
            r.spoor.add(Geesten.pak(k.st.lat));
        }
        if (s1 >= z.finish && r.poort >= z.poorten.size()) {
            klaarMet(d, p, r, t);
        }
    }

    /** Over the line (t), or out of the race (-1). */
    private void klaarMet(Deelnemer d, ServerPlayer p, Rijder r, int t) {
        r.plek = plek(r);
        r.klaarOp = t;
        d.score = t;
        if (t > 0) {
            if (eersteKlaar < 0) {
                eersteKlaar = t;
            }
            zeg(Component.literal(d.naam + ": ").append(Component.translatable(K + "finish", r.plek, Z8SpelKern.tijd(t))).withStyle(ChatFormatting.GOLD));
            if (!r.correctie) {
                int uit = Geesten.get(level.getServer()).zet(d.id, new Geesten.Geest(d.naam, t, r.look, r.spoor.stream().mapToInt(Integer::intValue).toArray()));
                if (uit > 0) {
                    p.sendSystemMessage(Component.translatable(K + (uit == 2 ? "weekrecord" : "record")).withStyle(ChatFormatting.AQUA));
                }
            }
            schuimbad(d, p);
            for (Bot b : bots) {
                if (b.soort.id().equals("elf") && b.klaarOp < 0) {
                    p.sendSystemMessage(Component.literal("").append(Component.translatable(K + "bot.elf")).append(": ")
                            .append(Component.translatable(K + "bot.elf.eind")).withStyle(ChatFormatting.GRAY));
                }
            }
        }
        if (r.kist != null) {
            r.kist.uit = true;
            r.kist.ejectPassengers();
            weg(r.kist);
            r.kist = null;
        }
        klaar(d);
    }

    /** Plof, into the foam bath. */
    private void schuimbad(Deelnemer d, ServerPlayer p) {
        if (z.schuimbad == null) {
            return;
        }
        Rijder r = rijder(d);
        if (r.kist != null) {
            r.kist.uit = true;
            p.stopRiding();
        }
        Vec3 v = z.schuimbad.add((d.baan % 3 - 1) * 1.2, 0.4, (d.baan / 3 - 1) * 1.2);
        verplaatst(d);
        naar(d, p, v, p.getYRot(), 0);
        level.sendParticles(ParticleTypes.BUBBLE_POP, v.x, v.y + 0.8, v.z, 60, 1.2, 0.6, 1.2, 0.1);
        level.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 0.4, v.z, 30, 1, 0.3, 1, 0.05);
        level.playSound(null, v.x, v.y, v.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.NEUTRAL, 1f, 1.2f);
        p.sendSystemMessage(Component.translatable(K + "schuim").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private void rijd(Bot b, int t) {
        if (b.klaarOp < 0) {
            if (b.wacht > 0) {
                b.wacht--;
            } else {
                double oud = b.st.s;
                for (Deelnemer d : actief()) {
                    KistEntity k = rijder(d).kist;
                    if (k != null) {
                        b.st.lat += ZeepkistRijden.duw(b.st.s, b.st.lat, k.st.s, k.st.lat);
                    }
                }
                ZeepkistRijden.stap(z, b.st, ZeepkistRijden.bot(z, b.soort, b.st, b.r, t), gladVoor(), b.kist == null ? -2 - b.baan : b.kist.getId(), -1);
                for (Zeepkistbaan.Poort g : z.poorten) {
                    if (oud < g.s() && b.st.s >= g.s() && Math.abs(b.st.lat - g.lat()) > Zeepkistbaan.POORT + 0.25) {
                        b.st.s = g.s() - 7;
                        b.st.lat = g.lat();
                        b.st.v = ZeepkistRijden.START_V;
                        b.wacht = 20;
                    }
                }
                if (b.st.s >= z.finish) {
                    b.klaarOp = t;
                }
            }
        } else if (b.st.s < z.baan.lengte - 0.3) {
            b.st.s = Math.min(z.baan.lengte - 0.3, b.st.s + Math.max(0.1, b.st.v *= 0.97));
        }
        if (t % 5 == 0) {
            zorgBot(b);
        }
        if (b.kist != null && !b.kist.isRemoved()) {
            b.kist.st.s = b.st.s;
            b.kist.st.lat = b.st.lat;
            b.kist.st.v = b.st.v;
            b.kist.st.hup = b.st.hup;
            b.kist.st.tol = b.st.tol;
            b.kist.sync();
            b.kist.zetOp();
        }
    }

    /** Not over the line in time: no time, but he rode along. */
    @Override
    protected void eind() {
        for (Deelnemer d : actief()) {
            if (!d.klaar) {
                d.score = -1;
            }
        }
        klaar();
    }

    // ---- the buttons ---------------------------------------------------------------------------------------------------------------

    /** Left click (0): the horn; right click (1): the bubble behind you becomes a slippery spot. */
    public void knop(ServerPlayer p, int knop) {
        Deelnemer d = deelnemer(p);
        if (d == null || fase() != Fase.BEZIG || d.klaar) {
            return;
        }
        Rijder r = rijder(d);
        if (r.kist == null) {
            return;
        }
        d.invoer = true;
        if (knop == 0) {
            if (Toeter.blaas(p, r.kist)) {
                boolean kip = r.kist.toeter();
                Baandingen.kippenOpzij(level, r.kist.st.s, r.kist.st.s + ZeepkistRijden.TOETER);
                if (kip) {
                    balk(d, Component.translatable(K + "applaus").withStyle(ChatFormatting.GREEN));
                }
            }
        } else if (r.kist.bel()) {
            r.kist.zetBel(false);
            glad.add(new int[] {(int) Math.round((r.kist.st.s - 1.6) * 16), (int) Math.round(r.kist.st.lat * 16), r.kist.getId(), 20 * 20});
            stuurGlad();
            balk(d, Component.translatable(K + "bel.weg").withStyle(ChatFormatting.AQUA));
            geluid(p, Holder.direct(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP), 1f, 1.2f);
        }
    }

    private void stuurGlad() {
        for (Deelnemer d : actief()) {
            KistEntity k = rijder(d).kist;
            if (k != null) {
                CompoundTag t = new CompoundTag();
                int[] g = new int[glad.size() * 3];
                for (int i = 0; i < glad.size(); i++) {
                    System.arraycopy(glad.get(i), 0, g, i * 3, 3);
                }
                t.putIntArray("g", g);
                k.zetGlad(t);
            }
        }
    }

    private double[] gladVoor() {
        double[] g = new double[glad.size() * 3];
        for (int i = 0; i < glad.size(); i++) {
            g[i * 3] = glad.get(i)[0] / 16.0;
            g[i * 3 + 1] = glad.get(i)[1] / 16.0;
            g[i * 3 + 2] = glad.get(i)[2];
        }
        return g;
    }

    // ---- tests ---------------------------------------------------------------------------------------------------------------------

    @Nullable
    KistEntity kist(Deelnemer d) {
        return rijder(d).kist;
    }

    List<Bot> bots() {
        return bots;
    }

    int duwen(Deelnemer d) {
        return rijder(d).duwen;
    }

    int poort(Deelnemer d) {
        return rijder(d).poort;
    }

    /** (dev) the first soapbox to the last gate. */
    void bijna(Deelnemer d) {
        Rijder r = rijder(d);
        if (r.kist != null) {
            r.poort = z.poorten.size();
            r.correctie = true;
            r.kist.zetTerug(Math.max(z.start, z.finish - 12), 0, 0.4);
            r.vorigeS = r.kist.st.s;
        }
    }
}
