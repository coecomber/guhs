package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Potje;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Formulier;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Regel;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel.Reglement.Stempel;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;

/**
 * Zone 11, Het Stempelspel (SPELEN11 8.3; hq10 "Formulier Nul", r3_1 the queue, always to play) at Het Grote Loket: a form slides along the
 * counter with three boxes (a colour, a shape, a word). Four stamps stand on the rack: click them in turn to stamp box 1, 2 and 3 by the
 * reglement (three rules, and one more with every new form; the later rule wins). The form slides faster every time. Wrong, or too late, is
 * AFGEWEZEN (the clerk sighs; nothing worse than lost time). Together (the best way): one player reads the reglement (only he sees it), the
 * other stands at the counter and only he sees the forms; talk in the chat or out loud. Stars: good forms in 90 s (3, 6, 9).
 */
public final class Stempelspel extends Z11Potje {
    public static final int MAX = 2, DUUR = 20 * 90, PAUZE = 25;
    public static final String R3_1 = "zone11_r3_1_wachtrij";
    static final ChatFormatting[] KLEUR = {ChatFormatting.RED, ChatFormatting.YELLOW, ChatFormatting.BLUE, ChatFormatting.GREEN};
    static final ChatFormatting[] STEMPELKLEUR = {ChatFormatting.GREEN, ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.AQUA};
    static final String[] VORMTEKEN = {"●", "■", "▲", "★"};
    static final String[] STEMPELTEKEN = {"✔", "✘", "⌛", "∅"};

    private final List<Regel> volgorde;
    private final Random r;
    private final SpelProp[] stempels = new SpelProp[4];
    private SpelProp formulierProp, bord;
    private Vec3 s = Vec3.ZERO, f = new Vec3(0, 0, 1), rechts = new Vec3(1, 0, 0);
    private float yaw;
    private Formulier formulier;
    private final List<Stempel> gezet = new ArrayList<>();
    private int nummer, start, pauzeTot = -1, klok, goed;
    private final Map<UUID, Integer> laatsteKlik = new HashMap<>();
    /** (tests) a fixed weekday. */
    @Nullable
    public static java.time.DayOfWeek TEST_DAG;

    Stempelspel(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed, "");
        this.volgorde = Reglement.volgorde(seed);
        this.r = new Random(seed ^ 0x5EED);
    }

    public static SpelSoort soort() {
        return new SpelSoort(VOOR + "stempelspel", Stempelspel::new, MAX, Z11SpelPlek::loket, 18, Z11SpelPlek::loket, new int[] {3, 6, 9}, false, 40, 30, 0);
    }

    /** The time a form takes to slide past (ticks): 19 s, then faster, never under 7 s. */
    public static int tijd(int nummer) {
        return Math.max(140, 380 - 30 * (nummer - 1));
    }

    public static java.time.DayOfWeek dag() {
        return TEST_DAG != null ? TEST_DAG : Z11SpelData.weekdag();
    }

    /** The extra rules in force for form {@code nummer} (none for the first, one more each next form). */
    public List<Regel> regels(int nummer) {
        return volgorde.subList(0, Math.max(0, Math.min(volgorde.size(), nummer - 1)));
    }

    // ---- setting up ----------------------------------------------------------------------------------------------------------------

    /** Is this player the one at the counter (alone: yes)? */
    public boolean aanLoket(Deelnemer d) {
        return deelnemers().size() < 2 || d.baan == 0;
    }

    /** Does this player see the reglement (alone: yes)? */
    public boolean leest(Deelnemer d) {
        return deelnemers().size() < 2 || d.baan == 1;
    }

    /** Does this player see the form (the one at the counter; alone: yes)? */
    public boolean zietFormulier(ServerPlayer p) {
        Deelnemer d = deelnemer(p);
        return d != null && aanLoket(d);
    }

    @Override
    protected void klaarzetten() {
        s = Z11SpelPlek.loket();
        Direction d = Z11SpelPlek.richting(level, s, "zone11_stempelspel", Direction.SOUTH);
        f = new Vec3(d.getStepX(), 0, d.getStepZ());
        rechts = new Vec3(f.z, 0, -f.x);
        yaw = Z11Potje.yaw(Vec3.ZERO, f);
        for (int k = 0; k < 4; k++) {
            Stempel st = Stempel.values()[k];
            stempels[k] = prop(stempelPlek(k), yaw, "vr_zone11_spel_stempel", "stempel_" + st.id(), 0.45f);
            if (stempels[k] != null) {
                stempels[k].naam = "s" + k;
                label(stempels[k], stempelNaam(st));
            }
        }
        bord = prop(bordPlek(), yaw, "vr_zone11_spel_reglement", "reglement", 1.1f);
        if (bord != null) {
            bord.naam = "bord";
            bord.ziet = p -> {
                Deelnemer x = deelnemer(p);
                return x != null && leest(x);
            };
            label(bord, tekst("stempel.bord").withStyle(ChatFormatting.GOLD));
        }
        formulierProp = prop(formulierPlek(0), yaw, "vr_zone11_spel_formulier", "formulier", 0.5f);
        if (formulierProp != null) {
            formulierProp.ziet = this::zietFormulier;
        }
    }

    Vec3 stempelPlek(int k) {
        return s.subtract(f.scale(0.75)).add(rechts.scale((k - 1.5) * 0.55)).add(0, 1.0, 0);
    }

    Vec3 bordPlek() {
        return s.add(rechts.scale(-3.6)).subtract(f.scale(0.6));
    }

    /** The form along the counter: 0 = just in on the left, 1 = gone on the right. */
    Vec3 formulierPlek(double deel) {
        return s.subtract(f.scale(1.35)).add(rechts.scale(-2.4 + 4.8 * deel)).add(0, 1.02, 0);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        boolean samen = deelnemers().size() > 1;
        Vec3 v = !samen || d.baan == 0 ? s : bordPlek().add(f.scale(1.6));
        naar(d, p, v, Z11Potje.yaw(Vec3.ZERO, f.scale(-1)), 10);
        p.sendSystemMessage(tekst(!samen ? "stempel.uitleg" : d.baan == 0 ? "stempel.uitleg.loket" : "stempel.uitleg.lezer").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected void start() {
        volgende();
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    private void volgende() {
        nummer++;
        List<Regel> nu = regels(nummer);
        formulier = Reglement.nieuw(r, nu.isEmpty() ? null : nu.get(nu.size() - 1));
        gezet.clear();
        start = klok;
        pauzeTot = -1;
        if (formulierProp != null) {
            formulierProp.zet(formulierPlek(0), false);
            label(formulierProp, inhoud(formulier));
        }
        if (nummer > 1 && nummer - 1 <= volgorde.size()) {
            Regel nieuw = volgorde.get(nummer - 2);
            for (Deelnemer d : actief()) {
                if (leest(d)) {
                    balk(d, tekst("stempel.nieuweregel", regelTekst(nieuw)).withStyle(ChatFormatting.GOLD));
                }
            }
        }
    }

    @Override
    protected void tik(int t) {
        klok++;
        if (formulier == null) {
            return;
        }
        if (pauzeTot >= 0) {
            if (klok >= pauzeTot) {
                volgende();
            }
            return;
        }
        double deel = (klok - start) / (double) tijd(nummer);
        if (formulierProp != null) {
            formulierProp.zet(formulierPlek(Math.min(1, deel)), false);
        }
        if (deel >= 1) {
            oordeel(true);
        }
    }

    // ---- stamping --------------------------------------------------------------------------------------------------------------------

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        if (!eenKlik(d)) {
            return;
        }
        if (ding.naam.startsWith("s")) {
            stempel(d, Integer.parseInt(ding.naam.substring(1)));
        } else if (ding.naam.equals("bord")) {
            leesVoor(p);
        }
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        int k = gekeken(p);
        if (k >= 0 && eenKlik(d)) {
            stempel(d, k);
        }
    }

    private boolean eenKlik(Deelnemer d) {
        Integer vorige = laatsteKlik.put(d.id, klok);
        return vorige == null || vorige != klok;
    }

    /** The stamp this player looks at (within 12 degrees), or -1. */
    public int gekeken(ServerPlayer p) {
        Vec3 oog = p.getEyePosition(), kijk = p.getLookAngle();
        int best = -1;
        double bestHoek = Math.toRadians(12);
        for (int k = 0; k < 4; k++) {
            Vec3 naar = stempelPlek(k).add(0, 0.2, 0).subtract(oog);
            if (naar.length() > 6) {
                continue;
            }
            double hoek = Math.acos(Math.max(-1, Math.min(1, naar.normalize().dot(kijk))));
            if (hoek < bestHoek) {
                bestHoek = hoek;
                best = k;
            }
        }
        return best;
    }

    /** Stamp k on the next box (tests call it too). */
    public void stempel(Deelnemer d, int k) {
        if (formulier == null || pauzeTot >= 0 || gezet.size() >= 3 || k < 0 || k > 3) {
            return;
        }
        if (!aanLoket(d)) {
            balk(d, tekst("stempel.jijleest").withStyle(ChatFormatting.GRAY));
            return;
        }
        d.invoer = true;
        Stempel st = Stempel.values()[k];
        gezet.add(st);
        elk((x, p) -> {
            geluid(p, SoundEvents.WOOD_HIT, 1f, 0.7f + 0.15f * gezet.size());
            geluid(p, SoundEvents.BOOK_PUT, 0.8f, 1.2f);
        });
        if (formulierProp != null) {
            label(formulierProp, inhoud(formulier));
        }
        if (gezet.size() == 3) {
            oordeel(false);
        }
    }

    private void oordeel(boolean telaat) {
        Stempel[] juist = Reglement.juist(formulier, regels(nummer), dag());
        boolean ok = !telaat && Arrays.equals(gezet.toArray(new Stempel[0]), juist);
        if (ok) {
            goed++;
            for (Deelnemer x : deelnemers()) {
                x.score = goed;
            }
        }
        Vec3 v = formulierProp != null ? formulierProp.position().add(0, 0.4, 0) : s;
        elk((x, p) -> {
            if (ok) {
                balk(x, tekst("stempel.goed", goed).withStyle(ChatFormatting.GREEN));
                geluid(p, SoundEvents.VILLAGER_YES, 0.8f, 1.1f);
                vonk(p, ParticleTypes.HAPPY_VILLAGER, v, 6, 0.3, 0);
                if (Questlog.actief(p, R3_1)) {
                    NpcApi.meld(p, Z11Ids.MELD, "wachtrij_hulp");
                }
            } else {
                balk(x, tekst(telaat ? "stempel.telaat" : "stempel.fout").withStyle(ChatFormatting.RED));
                geluid(p, SoundEvents.VILLAGER_NO, 0.8f, 0.8f);
                vonk(p, ParticleTypes.CLOUD, v, 4, 0.2, 0.01);
                p.sendSystemMessage(tekst("stempel.hadmoeten", stempelRij(juist)).withStyle(ChatFormatting.GRAY));
            }
        });
        if (formulierProp != null) {
            label(formulierProp, tekst(ok ? "stempel.label.goed" : "stempel.label.afgewezen").withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED,
                    ChatFormatting.BOLD));
        }
        pauzeTot = klok + PAUZE;
    }

    /** The reglement in the chat (a click on the board). */
    private void leesVoor(ServerPlayer p) {
        for (Component c : reglementRegels()) {
            p.sendSystemMessage(c);
        }
    }

    // ---- texts -----------------------------------------------------------------------------------------------------------------------

    public static MutableComponent stempelNaam(Stempel s) {
        return Component.literal(STEMPELTEKEN[s.ordinal()] + " ").append(tekst("stempel.s." + s.id())).withStyle(STEMPELKLEUR[s.ordinal()], ChatFormatting.BOLD);
    }

    static MutableComponent stempelRij(Stempel[] s) {
        MutableComponent c = Component.empty();
        for (int i = 0; i < s.length; i++) {
            c.append(Component.literal((i + 1) + ". ").withStyle(ChatFormatting.GRAY)).append(stempelNaam(s[i])).append(" ");
        }
        return c;
    }

    static MutableComponent kleurDeel(Formulier f) {
        return Component.literal("■ ").append(tekst("stempel.kleur." + f.kleur().name().toLowerCase(java.util.Locale.ROOT)))
                .withStyle(KLEUR[f.kleur().ordinal()]);
    }

    static MutableComponent vormDeel(Formulier f) {
        return Component.literal(VORMTEKEN[f.vorm().ordinal()] + " ").append(tekst("stempel.vorm." + f.vorm().name().toLowerCase(java.util.Locale.ROOT)))
                .withStyle(ChatFormatting.WHITE);
    }

    static MutableComponent woordDeel(Formulier f) {
        return Component.literal("\"" + f.woord() + "\"").withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    /** What stands on the form (the label above the paper). */
    MutableComponent inhoud(Formulier f) {
        MutableComponent c = Component.empty();
        MutableComponent[] delen = {kleurDeel(f), vormDeel(f), woordDeel(f)};
        for (int i = 0; i < 3; i++) {
            c.append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)).append(delen[i]);
            if (i < gezet.size()) {
                c.append(Component.literal(" " + STEMPELTEKEN[gezet.get(i).ordinal()]).withStyle(STEMPELKLEUR[gezet.get(i).ordinal()]));
            }
            c.append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
        }
        return c;
    }

    public static MutableComponent regelTekst(Regel r) {
        if (r == Regel.ROOD_DINSDAG) {
            return tekst("stempel.regel." + r.id(), tekst("stempel.dag." + dag().name().toLowerCase(java.util.Locale.ROOT)));
        }
        return tekst("stempel.regel." + r.id());
    }

    /** The reglement as it stands now: the three base rules and the extra ones in force. */
    public List<Component> reglementRegels() {
        List<Component> l = new ArrayList<>();
        l.add(tekst("stempel.reglement").withStyle(ChatFormatting.GOLD));
        l.add(tekst("stempel.basis.kleur").withStyle(ChatFormatting.WHITE));
        l.add(tekst("stempel.basis.vorm").withStyle(ChatFormatting.WHITE));
        l.add(tekst("stempel.basis.woord").withStyle(ChatFormatting.WHITE));
        int i = 4;
        for (Regel r : regels(Math.max(1, nummer))) {
            l.add(Component.literal(i++ + ". ").withStyle(ChatFormatting.YELLOW).append(regelTekst(r).withStyle(ChatFormatting.YELLOW)));
        }
        return l;
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        if (formulier == null) {
            return;
        }
        if (aanLoket(d)) {
            int over = Math.max(0, (tijd(nummer) - (klok - start)) / 20);
            regel(tag, tekst("stempel.hud", nummer, pauzeTot >= 0 ? 0 : over, goed).withStyle(ChatFormatting.WHITE));
            MutableComponent[] delen = {kleurDeel(formulier), vormDeel(formulier), woordDeel(formulier)};
            for (int i = 0; i < 3; i++) {
                MutableComponent c = Component.literal((i == gezet.size() && pauzeTot < 0 ? "▶ " : "  ") + (i + 1) + ". ").withStyle(ChatFormatting.GRAY)
                        .append(delen[i]).append(Component.literal("  >  ").withStyle(ChatFormatting.DARK_GRAY));
                c.append(i < gezet.size() ? stempelNaam(gezet.get(i)) : Component.literal("?").withStyle(ChatFormatting.DARK_GRAY));
                regel(tag, c);
            }
        }
        if (leest(d)) {
            for (Component c : reglementRegels()) {
                regel(tag, c);
            }
        }
    }

    @Override
    protected Component uitslag(Deelnemer d) {
        return tekst("stempel.uitslag", d.score);
    }

    @Override
    protected void verhaal(Deelnemer d, ServerPlayer p, int sterren) {
        if (sterren >= 1) {
            NpcApi.meld(p, Z11Ids.MELD, "loket");
        }
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    @Nullable
    public Formulier formulier() {
        return formulier;
    }

    public int nummer() {
        return nummer;
    }

    /** Is a new form on the counter (not waiting between two)? */
    public boolean wacht() {
        return formulier != null && pauzeTot < 0;
    }

    public Stempel[] juistNu() {
        return Reglement.juist(formulier, regels(nummer), dag());
    }

    public int goed() {
        return goed;
    }
}
