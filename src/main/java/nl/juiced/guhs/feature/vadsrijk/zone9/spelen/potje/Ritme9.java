package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.RitmeSpel;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * Walking on the beat ({@link RitmeSpel}): stand on the tile that lights up when the beat falls. Early is fine, a wrong tile is never punished,
 * only a beat you miss. The choir of Het Lelijke Guhje (eight sound tiles), the dance floor of the ball (a ring of twelve), the giant spinning
 * wheel (six treadles in a row) and the ring round the secret campfire.
 */
public final class Ritme9 extends Z9Potje {
    /**
     * @param tegels the middles of the tiles (feet)
     * @param straal how far from a tile's middle still counts (horizontal, on each axis)
     * @param toon   per tile: the note (0..24 on a note block)
     * @param wijs   per beat: the tile
     * @param tel    ticks per beat
     */
    public record Vloer(String id, Supplier<List<Vec3>> tegels, double straal, int[] toon, int[] wijs, int tel, Supplier<Vec3> naast, String gespeeld, String verhaal,
            String quest) {
        /** Three stars is all but a few, one star a third of the points. */
        int[] grenzen() {
            int m = wijs.length * 2;
            return new int[] {m * 34 / 100, m * 62 / 100, m * 86 / 100};
        }

        Vec3 midden() {
            Vec3 s = Vec3.ZERO;
            for (Vec3 v : tegels.get()) {
                s = s.add(v);
            }
            return s.scale(1.0 / tegels.get().size());
        }

        double ver() {
            Vec3 m = midden();
            return tegels.get().stream().mapToDouble(v -> v.distanceTo(m)).max().orElse(0) + 12;
        }
    }

    /** Alle eendjes zwemmen in het water (traditional): every step goes to the tile beside it or stays. */
    private static final int[] EENDJES = {0, 1, 2, 3, 4, 4, 5, 5, 5, 5, 4, 4, 5, 5, 5, 5, 4, 4, 3, 3, 3, 3, 2, 2, 1, 1, 1, 1, 0};
    private static final int[] WALS = {0, 1, 2, 1, 2, 3, 2, 3, 4, 5, 4, 5, 6, 7, 6, 7, 8, 9, 8, 9, 10, 11, 10, 11, 0, 1, 0, 11, 10, 9, 8, 9, 8, 7, 6, 5};
    private static final int[] SPIN = {0, 1, 2, 3, 4, 5, 4, 3, 2, 1, 0, 1, 2, 1, 2, 3, 2, 3, 4, 3, 4, 5, 4, 5, 4, 3, 4, 3, 2, 1, 2, 1, 0};
    private static final int[] VUUR = {0, 1, 2, 3, 4, 5, 0, 5, 4, 3, 2, 1, 0, 1, 2, 1, 2, 3, 4, 3, 4, 5, 0};

    public static final Vloer KOOR = new Vloer("z9_koor", () -> reeks("z9_09_toon_", 8), 1.7, new int[] {6, 8, 10, 11, 13, 15, 17, 18}, EENDJES, 22,
            () -> Z9Plek.nodig("z9_09_koor_spel"), "koor", "koor", "z9_le1_koor");
    public static final Vloer DANS = new Vloer("z9_dans", () -> reeks("z9_05_tegel_", 12), 1.15, new int[] {6, 10, 13, 18, 13, 10, 8, 11, 15, 20, 15, 11}, WALS, 16,
            () -> Z9Plek.nodig("z9_05_balzaal"), "bal", "", "");
    public static final Vloer SPINNEN = new Vloer("z9_spin", Ritme9::spinTegels, 1.05, new int[] {6, 8, 10, 13, 15, 18}, SPIN, 14,
            () -> Z9Plek.nodig("z9_13_spin"), "raad", "spin", "z9_re1_draad");
    public static final Vloer VUURDANS = new Vloer("z9_vuur", Ritme9::vuurTegels, 1.4, new int[] {6, 10, 13, 18, 13, 10}, VUUR, 22,
            () -> Z9Plek.nodig("z9_vuur"), "raad", "", "");
    public static final List<Vloer> ALLE = List.of(KOOR, DANS, SPINNEN, VUURDANS);

    private final Vloer vloer;

    private Ritme9(Vloer v, SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
        this.vloer = v;
    }

    /** The kind of match (made anew: the spots may come from data). */
    public static SpelSoort soort(Vloer v) {
        return new SpelSoort(v.id(), (s, l, seed) -> new Ritme9(v, s, l, seed), 1, v::midden, v.ver(), v.naast(), v.grenzen(), false, 20, v.wijs().length * 2, 0);
    }

    public static boolean start(ServerPlayer p, Vloer v) {
        return Z9Potje.start(p, soort(v)) != null;
    }

    static List<Vec3> reeks(String kop, int n) {
        List<Vec3> l = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            l.add(Z9Plek.nodig(kop + i));
        }
        return l;
    }

    /** Six treadles of 2 x 2 in a row, just north of the spot before the wheel. */
    static List<Vec3> spinTegels() {
        List<Vec3> l = new ArrayList<>();
        Vec3 o = Z9Plek.nodig("z9_13_spin");
        for (int i = 0; i < 6; i++) {
            l.add(o.add(-5.5 + 2 * i, 0, -1.5));
        }
        return l;
    }

    /** Six places round the fire (the fire is two north of the spot). */
    static List<Vec3> vuurTegels() {
        List<Vec3> l = new ArrayList<>();
        Vec3 m = Z9Plek.nodig("z9_vuur").add(0, 0, -2);
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(30 + i * 60);
            l.add(m.add(Math.sin(a) * 3.4, 0, Math.cos(a) * 3.4));
        }
        return l;
    }

    RitmeSpel ritme(Deelnemer d) {
        if (!(d.staat instanceof RitmeSpel)) {
            d.staat = new RitmeSpel(vloer.wijs(), vloer.tel(), 4, Math.min(8, vloer.tel() / 2 - 1), 2);
        }
        return (RitmeSpel) d.staat;
    }

    private boolean op(ServerPlayer p, int tegel) {
        Vec3 t = vloer.tegels().get().get(tegel);
        return Math.abs(p.getX() - t.x) <= vloer.straal() && Math.abs(p.getZ() - t.z) <= vloer.straal() && Math.abs(p.getY() - t.y) < 2.2;
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        List<Vec3> l = vloer.tegels().get();
        Vec3 a = l.get(vloer.wijs()[0]), b = l.get(vloer.wijs()[1]);
        naar(d, p, a, (float) Math.toDegrees(Math.atan2(-(b.x - a.x), b.z - a.z)), 15);
        Z9Taak.zeg(p, "ritme.uitleg");
        ritme(d);
        return true;
    }

    @Override
    protected int duur() {
        return (4 + vloer.wijs().length) * vloer.tel() + 40;
    }

    @Override
    protected void tik(int t) {
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p != null) {
                tik(d, p, t);
            }
        }
    }

    private void tik(Deelnemer d, ServerPlayer p, int t) {
        RitmeSpel r = ritme(d);
        int[] wijs = vloer.wijs();
        List<Vec3> l = vloer.tegels().get();
        if (r.stap() == RitmeSpel.Oordeel.GEMIST) {
            Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_BASS, 0.4f, 0.6f);
        }
        int tel = r.aftelTel();
        if (tel > 0) {
            p.sendOverlayMessage(Component.literal(String.valueOf(tel)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.8f, 1.2f);
        }
        int k = r.komend();
        if (t % 2 == 0 && r.open(k)) {
            Z9Taak.vonk(p, ParticleTypes.HAPPY_VILLAGER, l.get(wijs[k]).add(0, 0.3, 0), 4, 0.35, 0);
            Z9Taak.vonk(p, ParticleTypes.END_ROD, l.get(wijs[k]).add(0, 0.9, 0), 1, 0.15, 0);
        }
        if (t % 4 == 0 && k + 1 < wijs.length && wijs[k + 1] != wijs[k]) {
            Z9Taak.vonk(p, ParticleTypes.ENCHANT, l.get(wijs[k + 1]).add(0, 0.5, 0), 2, 0.3, 0);   // (the next one, faintly)
        }
        if (r.beat() >= 0) {
            Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.35f, 0.9f);
        }
        int na = r.na(), i = na < 0 ? -1 : na / vloer.tel();
        if (i >= 0 && i < wijs.length && na - i * vloer.tel() <= r.raakGoed && r.open(i) && op(p, wijs[i])) {
            RitmeSpel.Oordeel o = r.raak(wijs[i]);
            if (o == RitmeSpel.Oordeel.PERFECT || o == RitmeSpel.Oordeel.GOED) {
                d.score = r.punten();
                d.invoer = true;
                Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_FLUTE, 0.9f, (float) Math.pow(2, (vloer.toon()[wijs[i]] - 12) / 12.0));
                Z9Taak.vonk(p, ParticleTypes.NOTE, p.position().add(0, 2.1, 0), 1, 0.2, 0);
                if (r.reeks() > 0 && r.reeks() % 8 == 0) {
                    Z9Taak.balk(p, "ritme.reeks", r.reeks());
                }
            }
        }
        if (r.voorbij()) {
            af(d);
        }
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        regel(tag, Component.translatable(Z9Taak.K + "ritme.hud", ritme(d).geraakt(), vloer.wijs().length));
    }

    @Override
    protected int maximum() {
        return vloer.wijs().length * 2;
    }

    @Override
    protected String gespeeld() {
        return vloer.gespeeld();
    }

    @Override
    protected String verhaal() {
        return vloer.verhaal();
    }

    @Override
    protected String quest() {
        return vloer.quest();
    }
}
