package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.geef;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Potje;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;

/**
 * Zone 11, De Geefronde (SPELEN11 8.1; hq04 Het Deelfeest, and always again on the square of Stilleveen): six long tables, one per village.
 * Above each table a little cloud says what it wants (soup, socks, a lamp, a cookie). Fetch it at the right stall and bring it (walking,
 * two things at a time at most); click the cloud. Every good gift: the table calls "Wie wil er nog?" and somebody else wants something new.
 * The Grote Dorpspomp slurps every 20 s: a wish that has waited 8 s or more turns grey (a point less). Stars: points in 90 s (8, 14, 20).
 * Together: everyone has his own stalls, passing a gift to a team mate (right-click him with it) counts double. Failing is fine in hq04:
 * they simply share on themselves ({@code zone11:geefronde} after any round you played).
 */
public final class Geefronde extends Z11Potje {
    public static final int MAX = 4, DUUR = 20 * 90, SLURP = 20 * 20, OUD = 20 * 8, GRIJS = 40, WIE_WIL = 30, MEE = 2;
    public static final String[] SOORTEN = {"soep", "sok", "lampje", "koekje"};
    public static final int TAFELS = 6, KRAMEN = 4;

    /** One table. */
    static final class Tafel {
        Vec3 plek = Vec3.ZERO, wolkPlek = Vec3.ZERO;
        SpelProp wolk;
        int wens = -1, vorige = -1, sinds, volgendeOp, grijsTot = -1, blijTot = -1;
    }

    private final Tafel[] tafels = new Tafel[TAFELS];
    private final Vec3[] kraamPlek = new Vec3[KRAMEN];
    private final SpelProp[] kramen = new SpelProp[KRAMEN];
    private final Random r;
    private Vec3 a = Vec3.ZERO, pomp = Vec3.ZERO;
    private int klok, gaven, grijs;
    private final Map<UUID, Integer> laatsteKlik = new HashMap<>();

    Geefronde(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed, "");
        this.r = new Random(seed);
    }

    public static SpelSoort soort() {
        return new SpelSoort(VOOR + "geefronde", Geefronde::new, MAX, Z11SpelPlek::geefronde, 26, Z11SpelPlek::geefronde, new int[] {8, 14, 20}, false, 40,
                120, MEE);
    }

    public static Item item(int soort) {
        return Z11SpelenRegistry.GAVEN.get(soort).get();
    }

    // ---- setting up ----------------------------------------------------------------------------------------------------------------

    @Override
    protected void klaarzetten() {
        a = Z11SpelPlek.geefronde();
        Vec3 p = Z11SpelPlek.van("zone11_dorpspomp_stilleveen");
        pomp = p != null && p.distanceTo(a) < 40 ? p : a.add(0, 0, -17);
        for (int i = 0; i < TAFELS; i++) {
            Tafel t = new Tafel();
            String id = "zone11_geeftafel_" + (i + 1);
            boolean echt = Z11SpelPlek.bekend(id);
            t.plek = echt ? Z11SpelPlek.van(id) : a.add((i % 3 - 1) * 7, 0, i < 3 ? -5 : -11);
            t.wolkPlek = t.plek.add(0, echt ? 1.9 : 2.3, 0);
            if (!echt) {
                SpelProp tafel = prop(t.plek, 0, "vr_zone11_spel_tafel", "tafel", 1f);
                if (tafel != null) {
                    tafel.naam = "t" + i;
                }
            }
            t.wolk = prop(t.wolkPlek, 0, "vr_zone11_spel_wolkje", "wolk_leeg", 1.3f);
            if (t.wolk != null) {
                t.wolk.naam = "t" + i;
            }
            t.volgendeOp = 10 + i * 22;
            tafels[i] = t;
            label(t.wolk, dorp(i).withStyle(ChatFormatting.GRAY));
        }
        for (int k = 0; k < KRAMEN; k++) {
            String id = "zone11_geefkraam_" + (k + 1);
            boolean echt = Z11SpelPlek.bekend(id);
            kraamPlek[k] = echt ? Z11SpelPlek.van(id) : a.add((k - 1.5) * 3, 0, 4.5);
            kramen[k] = echt ? prop(kraamPlek[k].add(0, 1.5, 0), 180, "vr_zone11_spel_gave", "gave_" + SOORTEN[k], 1f)
                    : prop(kraamPlek[k], 180, "vr_zone11_spel_kraam", "kraam_" + SOORTEN[k], 1.4f);
            if (kramen[k] != null) {
                kramen[k].naam = "k" + k;
            }
        }
    }

    static MutableComponent dorp(int i) {
        return Component.translatable("vadsrijk.kern.gebied." + Z11Ids.DORPEN.get(i));
    }

    static MutableComponent naam(int soort) {
        return tekst("geef.soort." + SOORTEN[soort]);
    }

    /** Whose stall is k (-1 alone: everybody's). */
    public int eigenaar(int k) {
        int n = deelnemers().size();
        return n <= 1 ? -1 : k % n;
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        int n = deelnemers().size();
        d.staat = new int[SOORTEN.length];
        naar(d, p, a.add((d.baan - (n - 1) / 2.0) * 1.4, 0, 1), 180, 10);
        p.sendSystemMessage(tekst(n > 1 ? "geef.uitleg.samen" : "geef.uitleg").withStyle(ChatFormatting.YELLOW));
        if (n > 1) {
            for (int k = 0; k < KRAMEN; k++) {
                if (eigenaar(k) == d.baan) {
                    p.sendSystemMessage(tekst("geef.jouwkraam", naam(k)).withStyle(ChatFormatting.AQUA));
                }
            }
        }
        return true;
    }

    @Override
    protected void start() {
        for (int k = 0; k < KRAMEN; k++) {
            int e = eigenaar(k);
            MutableComponent c = naam(k).withStyle(ChatFormatting.GOLD);
            if (e >= 0) {
                Deelnemer d = deelnemers().get(e);
                c.append(Component.literal(" (" + d.naam + ")").withStyle(ChatFormatting.GRAY));
            }
            label(kramen[k], c);
        }
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    // ---- the round ---------------------------------------------------------------------------------------------------------------------

    @Override
    protected void tik(int t) {
        klok++;
        for (int i = 0; i < TAFELS; i++) {
            Tafel ta = tafels[i];
            if (ta.wens < 0 && klok >= ta.volgendeOp && klok >= ta.grijsTot) {
                int w;
                do {
                    w = r.nextInt(SOORTEN.length);
                } while (w == ta.vorige);
                ta.wens = w;
                ta.vorige = w;
                ta.sinds = klok;
                textuur(ta.wolk, "wolk_" + SOORTEN[w]);
                label(ta.wolk, dorp(i).append(": ").append(naam(w)).withStyle(ChatFormatting.WHITE));
            }
            if (ta.blijTot == klok || ta.grijsTot == klok) {
                textuur(ta.wolk, "wolk_leeg");
                label(ta.wolk, dorp(i).withStyle(ChatFormatting.GRAY));
            }
        }
        if (klok % SLURP == 0) {
            slurp();
        }
        if (klok % 10 == 0) {
            for (Deelnemer d : actief()) {
                d.score = punten();
            }
        }
    }

    /** The Grote Dorpspomp slurps: every wish that waited too long turns grey (tests call it too). */
    public void slurp() {
        int n = 0;
        for (int i = 0; i < TAFELS; i++) {
            Tafel ta = tafels[i];
            if (ta.wens >= 0 && klok - ta.sinds >= OUD) {
                ta.wens = -1;
                ta.grijsTot = klok + GRIJS;
                ta.volgendeOp = klok + GRIJS + 20;
                textuur(ta.wolk, "wolk_grijs");
                label(ta.wolk, dorp(i).append(": ").append(tekst("geef.weg")).withStyle(ChatFormatting.DARK_GRAY));
                grijs++;
                n++;
            }
        }
        int weg = n;
        elk((d, p) -> {
            geluid(p, SoundEvents.GENERIC_DRINK, 1.2f, 0.45f);
            geluid(p, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 0.8f, 0.6f);
            vonk(p, ParticleTypes.SMOKE, pomp.add(0, 3, 0), 12, 0.6, 0.02);
            balk(d, tekst(weg > 0 ? "geef.slurp" : "geef.slurp.niks", weg).withStyle(weg > 0 ? ChatFormatting.GRAY : ChatFormatting.GREEN));
        });
        for (Deelnemer d : actief()) {
            d.score = punten();
        }
    }

    public int punten() {
        return Math.max(0, gaven - grijs);
    }

    // ---- clicking ----------------------------------------------------------------------------------------------------------------------

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        if (!eenKlik(d)) {
            return;
        }
        if (ding.naam.startsWith("t")) {
            geef(d, p, Integer.parseInt(ding.naam.substring(1)));
        } else if (ding.naam.startsWith("k")) {
            pak(d, p, Integer.parseInt(ding.naam.substring(1)));
        }
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        if (knop != 1) {
            return;
        }
        Vec3 oog = p.getEyePosition(), kijk = p.getLookAngle();
        double best = Math.toRadians(14);
        int wat = -1;
        for (int i = 0; i < TAFELS + KRAMEN; i++) {
            Vec3 v = i < TAFELS ? tafels[i].wolkPlek.add(0, 0.6, 0) : kraamPlek[i - TAFELS].add(0, 1.2, 0);
            Vec3 naar = v.subtract(oog);
            if (naar.length() > 6) {
                continue;
            }
            double h = Math.acos(Math.max(-1, Math.min(1, naar.normalize().dot(kijk))));
            if (h < best) {
                best = h;
                wat = i;
            }
        }
        if (wat >= 0 && eenKlik(d)) {
            if (wat < TAFELS) {
                geef(d, p, wat);
            } else {
                pak(d, p, wat - TAFELS);
            }
        }
    }

    private boolean eenKlik(Deelnemer d) {
        Integer vorige = laatsteKlik.put(d.id, klok);
        return vorige == null || vorige != klok;
    }

    /** How many gifts this player carries. */
    public static int draagt(ServerPlayer p) {
        int n = 0;
        for (int s = 0; s < SOORTEN.length; s++) {
            n += p.getInventory().countItem(item(s));
        }
        return n;
    }

    /** Takes a gift from stall k (tests call it too). */
    public void pak(Deelnemer d, ServerPlayer p, int k) {
        d.invoer = true;
        int e = eigenaar(k);
        if (e >= 0 && e != d.baan) {
            balk(d, tekst("geef.nietjouw", deelnemers().get(e).naam).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (draagt(p) >= MEE) {
            balk(d, tekst("geef.vol").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (krijg(d, p, k)) {
            geluid(p, SoundEvents.ITEM_PICKUP, 0.6f, 1.3f);
            balk(d, tekst("geef.gepakt", naam(k)).withStyle(ChatFormatting.WHITE));
        }
    }

    /** One gift of this kind into the player's hands (the core's loan, a second one on the same stack). */
    private boolean krijg(Deelnemer d, ServerPlayer p, int soort) {
        Item it = item(soort);
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(it)) {
                st.grow(1);
                return true;
            }
        }
        return leen(d, p, (GaveItem) it);
    }

    private static boolean neem(ServerPlayer p, int soort) {
        Item it = item(soort);
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(it)) {
                st.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Brings a gift to table i (tests call it too). */
    public void geef(Deelnemer d, ServerPlayer p, int i) {
        d.invoer = true;
        Tafel ta = tafels[i];
        if (ta.wens < 0) {
            balk(d, tekst("geef.wachtnog").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!neem(p, ta.wens)) {
            balk(d, tekst("geef.wil", dorp(i), naam(ta.wens)).withStyle(ChatFormatting.GOLD));
            return;
        }
        int[] door = (int[]) d.staat;
        int pt = 1;
        if (door != null && door[ta.wens] > 0) {
            door[ta.wens]--;
            pt = 2;
        }
        gaven += pt;
        ta.wens = -1;
        ta.blijTot = klok + WIE_WIL;
        ta.volgendeOp = klok + WIE_WIL + 10 + r.nextInt(20);
        textuur(ta.wolk, "wolk_blij");
        label(ta.wolk, tekst("geef.wiewil").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        int punt = pt;
        Vec3 v = ta.wolkPlek.add(0, 0.6, 0);
        elk((x, q) -> {
            geluid(q, SoundEvents.ALLAY_ITEM_GIVEN, 0.8f, 1.2f);
            vonk(q, ParticleTypes.HEART, v, 3 * punt, 0.4, 0.02);
        });
        balk(d, tekst(pt == 2 ? "geef.dubbel" : "geef.goed").withStyle(ChatFormatting.GREEN));
        for (Deelnemer x : actief()) {
            x.score = punten();
        }
    }

    /** Throws a gift to a team mate (a passed gift counts double at the table). */
    public void gooi(ServerPlayer van, ServerPlayer naar, int soort) {
        Deelnemer dv = deelnemer(van), dn = deelnemer(naar);
        if (dv == null || dn == null || dv == dn || fase() != Fase.BEZIG) {
            return;
        }
        dv.invoer = true;
        if (draagt(naar) >= MEE) {
            balk(dv, tekst("geef.zijnvol", dn.naam).withStyle(ChatFormatting.GOLD));
            return;
        }
        if (!neem(van, soort)) {
            return;
        }
        krijg(dn, naar, soort);
        if (dn.staat instanceof int[] door) {
            door[soort]++;
        }
        geluid(van, SoundEvents.SNOWBALL_THROW, 0.7f, 1.2f);
        geluid(naar, SoundEvents.ITEM_PICKUP, 0.7f, 1.4f);
        balk(dv, tekst("geef.gegooid", naam(soort), dn.naam).withStyle(ChatFormatting.AQUA));
        balk(dn, tekst("geef.gevangen", naam(soort), dv.naam).withStyle(ChatFormatting.AQUA));
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        regel(tag, tekst("geef.hud", gaven, grijs).withStyle(ChatFormatting.WHITE));
        int over = (SLURP - klok % SLURP) / 20;
        regel(tag, tekst("geef.hud.slurp", over).withStyle(over <= 5 ? ChatFormatting.RED : ChatFormatting.GRAY));
    }

    @Override
    protected Component uitslag(Deelnemer d) {
        return tekst("geef.uitslag", gaven, grijs);
    }

    @Override
    protected boolean heeftScore(Deelnemer d) {
        return d.score > 0;
    }

    @Override
    protected void verhaal(Deelnemer d, ServerPlayer p, int sterren) {
        if (d.invoer) {   // (hq04: failing is fine, the villages share on by themselves)
            NpcApi.meld(p, Z11Ids.MELD, "geefronde");
            if (sterren == 0) {
                p.sendSystemMessage(tekst("geef.zelf").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            }
        }
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    /** What table i wants now (-1 nothing). */
    public int wens(int i) {
        return tafels[i].wens;
    }

    public int gaven() {
        return gaven;
    }

    public int grijs() {
        return grijs;
    }

    /** (tests) table i wants this now. */
    public void zetWens(int i, int soort) {
        tafels[i].wens = soort;
        tafels[i].sinds = klok;
    }

    /** (tests) every waiting wish is old now. */
    public void verouder() {
        for (Tafel t : tafels) {
            t.sinds -= OUD;
        }
    }

    @Nullable
    public Vec3 wolk(int i) {
        return tafels[i].wolkPlek;
    }
}
