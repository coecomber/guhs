package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10Potje;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone10.spelen.Z10SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;

/**
 * Zone 10, De Lorrierace (SPELEN10 8.1; quest {@code zone10_di1_lorrie} of Lorriemeester Remmeloos): a lorrie from the lorrietoren on terrace 94
 * down round De Put. S brakes, A/D sets the next switch, space hops; too fast in a bend or into a gap = two seconds of dust, then back on the
 * last switch. Stars on time (the robot's times, {@link Lorriebaan#grenzen}). Alone against your own ghost (your best run, only you see it), or
 * with up to six: three lanes side by side, two rows on the start (the second row's clock starts at the line). Leaving half-way: the lorrie goes, you stand on the tower again; so do finishers (Remmeloos hoists
 * the lorries back up).
 */
public final class Lorrierace extends Z10Potje {
    public static final String MODEL = "vr_zone10_spel_lorrie", TEX = "textures/vadsrijk/zone10spelen/lorrie.png", TEX_GEEST = "textures/vadsrijk/zone10spelen/lorrie_geest.png";
    public static final int MAX = 6, DUUR = 20 * 240, GEEST_STAP = 4;
    /** How high the lorrie's middle rides above the rail. */
    public static final double HOOG = 0.05;
    /** How far the second row of the start stands behind the first (blocks). */
    public static final double RIJ = 4;
    public final Lorriebaan baan;

    /** One racer. */
    public static final class Rijder {
        public final LorrieRit.Stand st = new LorrieRit.Stand();
        @Nullable
        SpelProp lorrie, geest;
        int[] geestSpoor = new int[0];
        final List<Integer> spoor = new ArrayList<>();
        double lat;
        /** The tick he crossed the start line (the second row starts behind it; the clock runs from the line), -1 = not yet. */
        int startTik = 0;
        Vec3 laatst = Vec3.ZERO;
    }

    Lorrierace(SpelSoort soort, ServerLevel level, long seed, Lorriebaan baan) {
        super(soort, level, seed);
        this.baan = baan;
    }

    public static SpelSoort soort() {
        Lorriebaan b = Lorriebaan.nu();
        int[] g = b.grenzen();
        return new SpelSoort(VOOR + "lorrierace", (s, l, seed) -> new Lorrierace(s, l, seed, b), MAX, () -> b.midden, b.straal, () -> toren(b), g, true, 100,
                g[2] / 2, 0);
    }

    /** Where you stand before and after (the tower's anchor, else the start of the track). */
    static Vec3 toren(Lorriebaan b) {
        Vec3 v = Z10SpelPlek.van("zone10_lorrietoren");
        return v != null && v.distanceTo(b.spoor.midden(0)) < 30 ? v : b.spoor.midden(0).add(0, 0.2, 0);
    }

    public Rijder rijder(Deelnemer d) {
        if (!(d.staat instanceof Rijder)) {
            d.staat = new Rijder();
        }
        return (Rijder) d.staat;
    }

    private Vec3 nul() {
        return baan.spoor.midden(0);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Rijder r = rijder(d);
        int baanNr = d.baan % 3;
        r.lat = baanNr == 0 ? 0 : baanNr == 1 ? Lorriebaan.BAAN : -Lorriebaan.BAAN;
        if (deelnemers().size() > 3) {   // (two rows: the front row on the start line, the second row RIJ blocks behind it)
            boolean achter = d.baan >= 3;
            r.st.s = achter ? 0.5 : 0.5 + RIJ;
            r.st.terug = r.st.s;
            r.startTik = achter ? -1 : 0;
        }
        Vec3 v = baan.op(-1, r.st.s, r.lat, HOOG);
        float yaw = baan.spoor.yaw(r.st.s);
        r.lorrie = maak(SpelProp.nieuw(level, v, yaw, MODEL, TEX, "", 1f));
        if (r.lorrie == null) {
            return false;
        }
        r.lorrie.maat(0.6f);
        r.laatst = v;
        naar(d, p, v.add(0, 0.6, 0), yaw, 15);
        if (!p.startRiding(r.lorrie, true, true)) {
            weg(r.lorrie);
            r.lorrie = null;
            return false;
        }
        if (deelnemers().size() == 1) {
            r.geestSpoor = Z10SpelData.geest(p);
            if (r.geestSpoor.length >= 6) {
                r.geest = maak(SpelProp.nieuw(level, v, yaw, MODEL, TEX_GEEST, "", 1f));
                if (r.geest != null) {
                    java.util.UUID wie = p.getUUID();
                    r.geest.ziet = x -> x.getUUID().equals(wie);
                }
            }
        }
        p.sendSystemMessage(tekst("lorrie.uitleg").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected boolean houdVast() {
        return false;
    }

    @Override
    protected boolean magOp(Entity voertuig) {
        for (Deelnemer d : deelnemers()) {
            if (d.staat instanceof Rijder r && r.lorrie == voertuig) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected void tik(int t) {
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p != null && !d.klaar) {
                Input in = Spelinvoer.van(p);
                rij(d, p, new LorrieRit.Invoer(in.backward(), (in.right() ? 1 : 0) - (in.left() ? 1 : 0), in.jump()), t);
            }
        }
    }

    /** One tick of one racer (also the test robot's way in). */
    public void rij(Deelnemer d, ServerPlayer p, LorrieRit.Invoer in, int t) {
        Rijder r = rijder(d);
        if (in.rem() || in.zij() != 0 || in.spring()) {
            d.invoer = true;
        }
        LorrieRit.stap(baan, r.st, in);
        if (r.startTik < 0 && r.st.stuk < 0 && r.st.s >= 0.5 + RIJ) {
            r.startTik = t;
        }
        int g = r.st.gebeurd;
        zet(r);
        verplaatst(d);
        if (r.lorrie != null && p.getVehicle() != r.lorrie && !r.lorrie.isRemoved()) {
            p.startRiding(r.lorrie, true, true);   // (back in, whatever took him out)
        }
        effecten(d, p, r, g);
        if (t % GEEST_STAP == 0) {
            Vec3 o = nul();
            r.spoor.add((int) Math.round((r.laatst.x - o.x) * 8));
            r.spoor.add((int) Math.round((r.laatst.y - o.y) * 8));
            r.spoor.add((int) Math.round((r.laatst.z - o.z) * 8));
        }
        geest(r, t);
        if ((g & LorrieRit.FINISH) != 0) {
            d.score = Math.max(1, t - Math.max(0, r.startTik));
            af(d);
        }
    }

    private void zet(Rijder r) {
        if (r.lorrie == null) {
            return;
        }
        LorrieRit.Stand st = r.st;
        Baan l = baan.lijn(st.stuk);
        double s = Math.min(st.s, l.lengte);
        if (st.stof > 0) {
            r.lorrie.rol(Mth.clamp(r.lorrie.rol() + 6, 0, 34));
            return;
        }
        Vec3 v = baan.op(st.stuk, s, r.lat, HOOG + st.hup);
        r.lorrie.rol(0);
        r.lorrie.setYRot(l.yaw(s));
        r.lorrie.kantel((float) Math.toDegrees(-Math.atan(l.helling(s))));
        r.lorrie.zet(v, false);
        r.laatst = v;
    }

    private void geest(Rijder r, int t) {
        if (r.geest == null || r.geestSpoor.length < 6) {
            return;
        }
        int n = r.geestSpoor.length / 3;
        double f = Math.min(n - 1.0, t / (double) GEEST_STAP);
        int i = Math.min(n - 2, (int) f);
        double k = Math.min(1, f - i);
        Vec3 o = nul();
        Vec3 a = new Vec3(r.geestSpoor[i * 3], r.geestSpoor[i * 3 + 1], r.geestSpoor[i * 3 + 2]).scale(1 / 8.0);
        Vec3 b = new Vec3(r.geestSpoor[i * 3 + 3], r.geestSpoor[i * 3 + 4], r.geestSpoor[i * 3 + 5]).scale(1 / 8.0);
        Vec3 w = o.add(a.lerp(b, k));
        r.geest.zet(w, true);
    }

    private void effecten(Deelnemer d, ServerPlayer p, Rijder r, int g) {
        Vec3 v = r.laatst;
        if ((g & LorrieRit.ONTSPOORD) != 0) {
            vonk(p, ParticleTypes.CAMPFIRE_COSY_SMOKE, v.add(0, 0.6, 0), 6, 0.5, 0.02);
            vonk(p, ParticleTypes.POOF, v.add(0, 0.4, 0), 14, 0.6, 0.05);
            geluid(p, SoundEvents.ANVIL_LAND, 0.4f, 0.7f);
            zegBalk(d, (g & LorrieRit.GAT) != 0 ? "lorrie.gat" : "lorrie.ontspoord");
        }
        if (r.st.stof > 0 && r.st.stof % 5 == 0) {
            vonk(p, ParticleTypes.CLOUD, v.add(0, 0.5, 0), 3, 0.4, 0.01);
        }
        if ((g & LorrieRit.TERUG) != 0) {
            zegBalk(d, "lorrie.terug");
            geluid(p, SoundEvents.CHAIN_PLACE, 0.6f, 1f);
        }
        if ((g & LorrieRit.HUP) != 0) {
            geluid(p, SoundEvents.RABBIT_JUMP, 0.8f, 0.8f);
        }
        if ((g & LorrieRit.LAND) != 0) {
            geluid(p, SoundEvents.WOOD_FALL, 0.8f, 0.9f);
        }
        if ((g & LorrieRit.WISSEL) != 0) {
            geluid(p, SoundEvents.LEVER_CLICK, 0.8f, 1.2f);
            zegBalk(d, "lorrie.kort");
        }
        if ((g & LorrieRit.FINISH) != 0) {
            geluid(p, SoundEvents.BELL_BLOCK, 1f, 1.2f);
        }
        if (r.st.stof == 0 && level.getGameTime() % 8 == 0) {
            geluid(p, SoundEvents.CHAIN_STEP, 0.25f, (float) (0.6 + r.st.v));
        }
        LorrieRit.Stand st = r.st;
        if (level.getGameTime() % 4 == 0 && st.stuk < 0) {
            Lorriebaan.Wissel w = baan.volgende(st.s);
            if (w != null && w.van() - st.s < 40) {
                boolean kort = st.keuze == (w.rechts() ? 1 : -1);
                Vec3 k = kort ? w.kort().op(Math.min(4, w.kort().lengte), 0) : baan.spoor.op(w.van() + 4, 0);
                vonk(p, kort ? ParticleTypes.WAX_ON : ParticleTypes.HAPPY_VILLAGER, k.add(0, 0.6, 0), 3, 0.25, 0);
            }
        }
        if (level.getGameTime() % 3 == 0 && st.stuk >= 0) {
            Lorriebaan.Wissel w = baan.wissels.get(st.stuk);
            if (w.gat0() - st.s < 14 && w.gat1() > st.s) {
                vonk(p, ParticleTypes.CRIT, w.kort().op(w.gat0(), 0).add(0, 0.4, 0), 2, 0.3, 0);
                vonk(p, ParticleTypes.CRIT, w.kort().op(w.gat1(), 0).add(0, 0.4, 0), 2, 0.3, 0);
            }
        }
    }

    /** Is a bend ahead (within 18 blocks) slower than the lorrie is now? */
    public boolean remNodig(Rijder r) {
        LorrieRit.Stand st = r.st;
        if (st.stof > 0 || st.finish) {
            return false;
        }
        for (double a = 0; a < 18; a += 1) {
            double s = st.s + a;
            Baan l = baan.lijn(st.stuk);
            if (s > l.lengte) {
                break;
            }
            if (st.v > baan.vmax(st.stuk, s)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Rijder r = rijder(d);
        int vol = (int) Math.round(Mth.clamp(r.st.v / 0.7, 0, 1) * 10);
        boolean rem = remNodig(r);
        regel(tag, tekst("lorrie.hud.snel", "▮".repeat(vol) + "▯".repeat(10 - vol)).withStyle(rem ? ChatFormatting.RED : ChatFormatting.WHITE));
        if (rem) {
            regel(tag, tekst("lorrie.hud.rem").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        if (r.st.stuk >= 0) {
            Lorriebaan.Wissel w = baan.wissels.get(r.st.stuk);
            double tot = w.gat0() - r.st.s;
            if (tot > -0.25 && tot <= LorrieRit.sprongWijdte(r.st.v)) {
                regel(tag, tekst("lorrie.hud.nu").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else if (w.gat1() > r.st.s) {
                regel(tag, tekst("lorrie.hud.spring").withStyle(ChatFormatting.GOLD));
            }
        } else {
            Lorriebaan.Wissel w = baan.volgende(r.st.s);
            if (w != null) {
                boolean kort = r.st.keuze == (w.rechts() ? 1 : -1);
                regel(tag, tekst("lorrie.hud.wissel", tekst(w.rechts() ? "lorrie.rechts" : "lorrie.links"), tekst(kort ? "lorrie.hud.kort" : "lorrie.hud.veilig"))
                        .withStyle(kort ? ChatFormatting.AQUA : ChatFormatting.GREEN));
            }
        }
        if (r.st.ontspoord > 0) {
            regel(tag, tekst("lorrie.hud.ontspoord", r.st.ontspoord).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden reden) {
        Rijder r = rijder(d);
        weg(r.lorrie);
        weg(r.geest);
        if (p != null && p.isPassenger()) {
            p.stopRiding();
        }
        r.lorrie = null;
        r.geest = null;
    }

    @Override
    protected void naAf(Deelnemer d, ServerPlayer p, int sterren) {
        Rijder r = rijder(d);
        if (d.score > 0 && Z10SpelData.best(p, spel()) == d.score && r.spoor.size() >= 6) {
            Z10SpelData.zetGeest(p, r.spoor.stream().mapToInt(Integer::intValue).toArray());
        }
        p.sendSystemMessage(tekst("lorrie.omhoog").withStyle(ChatFormatting.GRAY));
    }

    /** (tests) the lorrie of a racer. */
    @Nullable
    public SpelProp lorrie(Deelnemer d) {
        return rijder(d).lorrie;
    }
}
