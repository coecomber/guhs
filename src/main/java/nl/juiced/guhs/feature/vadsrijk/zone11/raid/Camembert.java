package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid, stop 2: De Loketzaal, Kamerheer Camembert ("heeft u een afspraak?"; SPELEN11 5.2; helper Kanselier Wijsneus). A round hall with
 * four loket booths (red, yellow, blue, green); in the middle the deftig court master with a hard crust as a cloak: while he has it, damage does
 * little (x 0.25).
 * <ul>
 *   <li><b>The form</b>: over him a form appears with a colour and a shape. Fetch a form at the booth of that colour, stamp it at one of the four
 *       stamp posts (the shape) and give it to him (right mouse button). Right: his crust bursts open, 8 s double damage. Wrong: "Afgewezen", and
 *       a paper avalanche on you.</li>
 *   <li><b>The hooters</b> on the walls send the voice of the Keizer ("Delen... is dom."): a talking hooter turns the form's colour grey and
 *       hurts who stands before it. Wijsneus points at the one that will talk ("Daar."): hold it (2 s) to switch it off before it starts.</li>
 *   <li><b>Phase 2</b> (below 50 %): two forms at once (groups of 4+), the shapes swapped round. <b>Phase 3</b> (below 20 %): he melts when he gets
 *       warm: three stoves; warm a sock of your Geefmandje on one and give it to him ("Dit is... zacht. Dat staat niet in het protocol."); at
 *       three socks he sinks down, a puddle of himself.</li>
 * </ul>
 * Solo: one form at a time, the hooter talks only after 6 s.
 */
public class Camembert extends Z11RaidBaas {
    public static final int[] KLEUREN = {0xE0443A, 0xF2C232, 0x3A7AE0, 0x4AB04A};
    private final List<int[]> vraag = new ArrayList<>();
    /** Per player: the form carried {colour, shape (-1 = not stamped yet)}; warm socks carried. */
    final Map<UUID, int[]> formulier = new HashMap<>();
    final Map<UUID, Integer> warm = new HashMap<>();
    int korstT, vraagT, toeterT, toeterNr = -1, toeterFase, toeterVoortgang, sokken;
    private boolean smeltSchade, opgezet;
    /** Gametests. */
    public int goed, fout, toetersUit, toetersPraat;

    public Camembert(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "camembert";
    }

    @Override
    public int halte() {
        return 2;
    }

    @Override
    protected double basisHp() {
        return 36000;
    }

    @Override
    protected double basisKlap() {
        return 190;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.50, 0.20};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.35;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"stempel", "afgewezen", "barst", "smelt"};
    }

    @Override
    public double zStraal() {
        return 22;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return smeltSchade ? 1.0 : korstT > 0 ? 2.0 : Z11Schaal.KORST;
    }

    /** Before phase 3 he never drops below 19 %: the end is the warm socks, not a burst. */
    @Override
    protected double vadsVloer() {
        return fase() < 3 && !smeltSchade ? 0.19 : 0;
    }

    @Override
    protected boolean immuun() {
        return fase() >= 3 && !smeltSchade;
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.zone11raid.camembert.immuun";
    }

    public boolean korstOpen() {
        return korstT > 0;
    }

    public List<int[]> vraag() {
        return vraag;
    }

    private void zetOp(ServerLevel sl) {
        opgezet = true;
        nieuweVraag(sl);
        toeterT = Z11Schaal.toeterTussen(n()) / 2;
    }

    /** New forms over his head (two in phase 2 for groups of 4+; the shapes swapped round). */
    void nieuweVraag(ServerLevel sl) {
        vraag.clear();
        int aantal = Z11Schaal.formulieren(n(), fase());
        for (int i = 0; i < aantal; i++) {
            int k, v;
            do {
                k = getRandom().nextInt(4);
                v = getRandom().nextInt(4);
                if (fase() >= 2 && k == v) {
                    v = (v + 2) % 4;   // (phase 2: never the "obvious" shape of that booth's corner)
                }
            } while (bevat(k, v));
            vraag.add(new int[] {k, v});
        }
        vraagT = 20 * 40;
        for (ServerPlayer p : strijders()) {
            meld(p, "vadsrijk.zone11raid.camembert.vraag", ChatFormatting.GOLD);
        }
        Vfx.deeltjes(sl, Deeltje.STER, position().add(0, getBbHeight() + 1, 0), 8, 0xFFFFFF, 0.5, 0.03);
    }

    private boolean bevat(int k, int v) {
        for (int[] q : vraag) {
            if (q[0] == k && q[1] == v) {
                return true;
            }
        }
        return false;
    }

    // ---- the things of the hall ----------------------------------------------------------------------------------------------------

    /** A loket booth: a form of its colour. */
    void loket(ServerLevel sl, int kleur, ServerPlayer p) {
        formulier.put(p.getUUID(), new int[] {kleur, -1});
        sl.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
        meld(p, "vadsrijk.zone11raid.camembert.formulier." + kleur, ChatFormatting.WHITE);
    }

    /** A stamp post: stamps your form with its shape. */
    void paal(ServerLevel sl, int vorm, ServerPlayer p) {
        int[] f = formulier.get(p.getUUID());
        if (f == null) {
            meld(p, "vadsrijk.zone11raid.camembert.geen", ChatFormatting.GRAY);
            return;
        }
        f[1] = vorm;
        sl.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4f, 1.9f);
        meld(p, "vadsrijk.zone11raid.camembert.gestempeld." + vorm, ChatFormatting.WHITE);
    }

    /** A form given to him (or a warm sock in phase 3). True = he took something. */
    boolean geef(ServerLevel sl, ServerPlayer p) {
        if (fase() >= 3 && warm.getOrDefault(p.getUUID(), 0) > 0) {
            warm.merge(p.getUUID(), -1, Integer::sum);
            smelt(sl, p);
            return true;
        }
        int[] f = formulier.get(p.getUUID());
        if (f == null) {
            meld(p, fase() >= 3 ? "vadsrijk.zone11raid.camembert.warm.nodig" : "vadsrijk.zone11raid.camembert.geen", ChatFormatting.GRAY);
            return false;
        }
        if (f[1] < 0) {
            meld(p, "vadsrijk.zone11raid.camembert.stempel", ChatFormatting.GRAY);
            return false;
        }
        formulier.remove(p.getUUID());
        int[] raak = null;
        for (int[] q : vraag) {
            if (q[0] == f[0] && q[1] == f[1]) {
                raak = q;
            }
        }
        if (raak == null) {
            fout++;
            anim("afgewezen");
            zegGroep("vadsrijk.zone11raid.camembert.zeg.afgewezen");
            inslag(voetVan(p), 3.0, tg(16), 0.22, "lawine", null, ParticleTypes.WHITE_ASH);
            Vfx.deeltjes(sl, Deeltje.VEER, p.position().add(0, 2.5, 0), 30, 0xFFFFFF, 1.2, 0.05);
            return true;
        }
        goed++;
        vraag.remove(raak);
        korstT = Z11Schaal.KORST_OPEN;
        anim("barst");
        zegGroep("vadsrijk.zone11raid.camembert.zeg.goed");
        kaartAlle("vadsrijk.zone11raid.camembert.barst", GOUD);
        Vfx.deeltjes(sl, Deeltje.CONFETTI, position().add(0, getBbHeight() * 0.6, 0), 30, 0xFFF4D8, 1.0, 0.08);
        sl.playSound(null, blockPosition(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.HOSTILE, 2f, 0.6f);
        if (vraag.isEmpty()) {
            later(60, () -> {
                if (!geplofd() && level() instanceof ServerLevel s2) {
                    nieuweVraag(s2);
                }
            });
        }
        return true;
    }

    /** A stove: one sock of yours becomes a warm sock. */
    void komfoor(ServerLevel sl, ServerPlayer p) {
        if (fase() < 3) {
            meld(p, "vadsrijk.zone11raid.komfoor.koud", ChatFormatting.GRAY);
            return;
        }
        if (!Gaven.neemEen(p, Gaven.SOK)) {
            meld(p, "vadsrijk.zone11raid.komfoor.geen", ChatFormatting.GRAY);
            return;
        }
        warm.merge(p.getUUID(), 1, Integer::sum);
        sl.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 1.4f);
        meld(p, "vadsrijk.zone11raid.komfoor.warm", ChatFormatting.GOLD, warm.get(p.getUUID()));
    }

    void smelt(ServerLevel sl, @Nullable ServerPlayer p) {
        sokken++;
        anim("smelt");
        zegGroep(sokken >= Z11Schaal.SOKKEN ? "vadsrijk.zone11raid.camembert.zeg.plas" : "vadsrijk.zone11raid.camembert.zeg.zacht");
        Vfx.deeltjes(sl, Deeltje.SLIJM, position().add(0, 0.4, 0), 20, 0xFFF4D8, 1.0, 0.03);
        smeltSchade = true;
        try {
            krijgSchade(sokken >= Z11Schaal.SOKKEN ? vads() + 1 : Math.max(1, vads() - maxVads() * 0.20 * (Z11Schaal.SOKKEN - sokken) / Z11Schaal.SOKKEN),
                    p != null && zDoetMee(p) ? p : null);
        } finally {
            smeltSchade = false;
        }
    }

    /** Holding a hooter (every click while held: 4 ticks). */
    void toeterUit(ServerLevel sl, int nr, ServerPlayer p) {
        if (nr != toeterNr || toeterFase == 0) {
            meld(p, "vadsrijk.zone11raid.toeter.stil", ChatFormatting.GRAY);
            return;
        }
        toeterVoortgang = Math.min(Z11Schaal.TOETER_UIT, toeterVoortgang + 4);
        meld(p, "vadsrijk.zone11raid.toeter.draait", ChatFormatting.GOLD, toeterVoortgang * 100 / Z11Schaal.TOETER_UIT);
        if (toeterVoortgang >= Z11Schaal.TOETER_UIT) {
            toetersUit++;
            HofDing d = Z11Raid.ding(sl, HofDing.TOETER, nr);
            if (d != null) {
                d.zetStand(0f);
                sl.playSound(null, d.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.5f, 0.6f);
            }
            toeterFase = 0;
            toeterNr = -1;
            toeterT = Z11Schaal.toeterTussen(n());
            for (ServerPlayer q : strijders()) {
                meld(q, "vadsrijk.zone11raid.toeter.uit", ChatFormatting.GREEN);
            }
            Vinger w = Z11Raid.vinger(sl, Vinger.WIJSNEUS);
            if (w != null) {
                w.doe("lach", 30);
            }
        }
    }

    /** Is a hooter talking (the form's colour looks grey)? */
    public boolean toeterPraat() {
        return toeterFase == 2;
    }

    private void toeterTick(ServerLevel sl) {
        if (toeterFase == 0) {
            if (--toeterT <= 0) {   // Wijsneus points: "Daar."
                toeterNr = getRandom().nextInt(Z11RaidPlekken.TOETERS);
                toeterFase = 1;
                toeterVoortgang = 0;
                toeterT = Z11Schaal.toeterVoor(n());
                HofDing d = Z11Raid.ding(sl, HofDing.TOETER, toeterNr);
                Vec3 v = Z11RaidPlekken.toeter(toeterNr);
                if (d != null) {
                    d.zetStand(0.5f);
                }
                Telegraaf.cirkel(sl, v, 2.2, toeterT, PAARS);
                Vinger w = Z11Raid.vinger(sl, Vinger.WIJSNEUS);
                if (w != null) {
                    Vec3 r = v.subtract(w.position());
                    w.setYRot((float) (Math.atan2(-r.x, r.z) * 180 / Math.PI));
                    w.doe("wijs", 40);
                }
                for (ServerPlayer p : strijders()) {
                    Z11RaidPayloads.noot(p, "vadsrijk.zone11raid.wijsneus.daar", 0xC8A0FF, 30);
                }
                Z11Raid.zeg(sl, "wijsneus", "vadsrijk.zone11raid.wijsneus.daar");
            }
        } else if (toeterFase == 1) {
            if (--toeterT <= 0) {   // it talks
                toetersPraat++;
                toeterFase = 2;
                toeterT = Z11Schaal.TOETER_PRAAT;
                HofDing d = Z11Raid.ding(sl, HofDing.TOETER, toeterNr);
                if (d != null) {
                    d.zetStand(1f);
                }
                Z11Raid.zeg(sl, "keizer", "vadsrijk.zone11raid.toeter.keizer." + getRandom().nextInt(3));
            }
        } else {
            Vec3 v = Z11RaidPlekken.toeter(toeterNr);
            if (toeterT % 20 == 0) {   // the voice: a cone into the hall hurts a little, and the colours look grey
                Vec3 naar = zMidden().subtract(v).multiply(1, 0, 1).normalize();
                for (ServerPlayer p : strijders()) {
                    Vec3 d = p.position().subtract(v).multiply(1, 0, 1);
                    if (d.length() < 14 && d.normalize().dot(naar) > 0.6) {
                        mech(p, 0.05, "toeter");
                    }
                }
                sl.sendParticles(ParticleTypes.NOTE, v.x, v.y + 2, v.z, 3, 0.4, 0.3, 0.4, 0.5);
            }
            if (--toeterT <= 0) {
                HofDing d = Z11Raid.ding(sl, HofDing.TOETER, toeterNr);
                if (d != null) {
                    d.zetStand(0f);
                }
                toeterFase = 0;
                toeterNr = -1;
                toeterT = Z11Schaal.toeterTussen(n());
            }
        }
    }

    // ---- the fight -------------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            rustT = 20;
            return;
        }
        int keus = getRandom().nextInt(fase() >= 2 ? 4 : 3);
        ServerPlayer d = l.get(getRandom().nextInt(l.size()));
        switch (keus) {
            case 0 -> {   // the stamp: AFGEWEZEN under somebody
                anim("stempel");
                inslag(voetVan(d), 2.6, tg(30), 0.22, "afgewezen", null, ParticleTypes.CRIT);
                rustT = 70;
            }
            case 1 -> {   // "Heeft u een afspraak?": a ring of crust round himself
                anim("stempel");
                zegGroep("vadsrijk.zone11raid.camembert.zeg.afspraak");
                inslag(position(), 6.0, tg(40), 0.28, "afspraak", null, ParticleTypes.WHITE_ASH);
                rustT = 90;
            }
            case 2 -> {   // a paper avalanche on whoever stands closest to a booth
                inslag(voetVan(d), 3.4, tg(34), 0.2, "papier", null, ParticleTypes.WHITE_ASH);
                rustT = 70;
            }
            default -> {   // phase 2+: Grijpers from the booths
                zegGroep("vadsrijk.zone11raid.camembert.zeg.wacht");
                List<Vec3> deuren = new ArrayList<>();
                for (int[] k : Z11RaidPlekken.LOKETTEN) {
                    deuren.add(Z11RaidPlekken.punt(k));
                }
                roepGrijpers(sl, adds(1 + n() / 4), deuren);
                rustT = 120;
            }
        }
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        anim("stempel");
        zRaak(d, 1.0, "korstklap");
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return false;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (!opgezet) {
            zetOp(sl);
        }
        if (korstT > 0) {
            korstT--;
            if (korstT % 10 == 0) {
                Vfx.deeltjes(sl, Deeltje.STER, position().add(0, getBbHeight() * 0.6, 0), 2, 0xFFE89A, 0.6, 0.02);
            }
        }
        if (l.isEmpty() || fase() >= 3) {
            return;
        }
        if (--vraagT <= 0) {
            nieuweVraag(sl);
        }
        toeterTick(sl);
    }

    @Override
    protected void opFase(int f) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (f == 2) {
            zegGroep("vadsrijk.zone11raid.camembert.zeg.fase2");
            kaartAlle("vadsrijk.zone11raid.camembert.fase2", GEEL);
            nieuweVraag(sl);
        } else if (f >= 3) {
            vraag.clear();
            formulier.clear();
            korstT = 0;
            zegGroep("vadsrijk.zone11raid.camembert.zeg.fase3");
            kaartAlle("vadsrijk.zone11raid.camembert.fase3", ROOD);
            HofDing t = toeterNr >= 0 ? Z11Raid.ding(sl, HofDing.TOETER, toeterNr) : null;
            if (t != null) {
                t.zetStand(0f);
            }
            toeterFase = 0;
            for (int i = 0; i < Z11RaidPlekken.KOMFOREN.length; i++) {
                Z11Raid.dingErbij(HofDing.zet(sl, HofDing.KOMFOOR, i, Z11RaidPlekken.punt(Z11RaidPlekken.KOMFOREN[i]), 0));
            }
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        List<Object[]> l = new ArrayList<>();
        if (fase() >= 3) {
            l.add(new Object[] {"vadsrijk.zone11raid.hud.smelt", sokken / (float) Z11Schaal.SOKKEN, sokken >= Z11Schaal.SOKKEN});
        } else {
            l.add(new Object[] {"vadsrijk.zone11raid.hud.korst", korstT > 0 ? korstT / (float) Z11Schaal.KORST_OPEN : 0f, korstT > 0});
        }
        return l;
    }

    /** The HUD: the forms he wants (colour, shape; grey while a hooter talks) and the one you carry. */
    void hud(CompoundTag t, @Nullable ServerPlayer wie) {
        ListTag l = new ListTag();
        for (int[] q : vraag) {
            CompoundTag x = new CompoundTag();
            x.putInt("k", toeterPraat() ? -1 : q[0]);
            x.putInt("v", q[1]);
            l.add(x);
        }
        t.put("vraag", l);
        if (wie != null) {
            int[] f = formulier.get(wie.getUUID());
            if (f != null) {
                t.putIntArray("draagt", f);
            }
            int w = warm.getOrDefault(wie.getUUID(), 0);
            if (w > 0) {
                t.putInt("warm", w);
            }
        }
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            vraag.clear();
            zegGroep("vadsrijk.zone11raid.camembert.zeg.einde");
        }
        super.verslagen(laatste);
    }
}
