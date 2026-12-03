package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
 * Zone 10 raid, stop 2: Knokkel Knarsbeen at De Persvloer ("veertig jaar knieen"; SPELEN10 5.2). Belts carry grey crystals into the second
 * Duim; he stands on a catwalk above them at the levers, out of reach.
 * <ul>
 *   <li><b>His knees are the telegraph</b>: one KNARS = the left press comes down, two = the right one, three = all of the floor (stand on a
 *       pink safe tile or next to a cushion).</li>
 *   <li><b>Kandij</b>: crates of kandij from Dieptal stand by the belts ("met dank, de mijnwerkers"). Take some, click a crystal on a belt:
 *       swapped. After 10 kandij (solo 6, 2-3 players 8) the second Duim sticks; he has to come down to look: then he can be hit (20 s, at most
 *       a third of him per look).</li>
 *   <li>Three rounds. Then he sits; whoever swapped the most kandij gives him an oil can: "Ze knarsen... van plezier."</li>
 * </ul>
 */
public class Knarsbeen extends Z10RaidBaas {
    static final int PERS_OP = 11, KRISTAL_TICKS = 34;
    @Nullable
    private UUID links, rechts, duim;
    private final List<UUID> spul = new ArrayList<>();
    final Map<UUID, Integer> draagt = new HashMap<>(), gewisseldDoor = new HashMap<>();
    int gewisseld, beneden, rondes, kristalT;
    private boolean opgezet;
    /** Gametests. */
    public int knarsen, slagen, geraakt;

    public Knarsbeen(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public String baasId() {
        return "knarsbeen";
    }

    @Override
    public int halte() {
        return 2;
    }

    @Override
    protected double basisHp() {
        return 40000;
    }

    @Override
    protected double basisKlap() {
        return 270;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.67, 0.34};
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"knars", "hendel", "kijk", "zit"};
    }

    public boolean boven() {
        return beneden <= 0;
    }

    @Override
    protected boolean immuun() {
        return boven();
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.zone10raid.knarsbeen.immuun";
    }

    /** At most a third per look at the stuck Duim. */
    @Override
    protected double vadsVloer() {
        return Math.max(0, 1 - (rondes + 1) / 3.0);
    }

    Vec3 bandMidden(int kant) {
        return Vec3.atBottomCenterOf(Z10RaidPlekken.lokaal(new int[] {(Z10RaidPlekken.BAND_X1 + Z10RaidPlekken.BAND_X2) / 2, 0, kant * Z10RaidPlekken.BAND_Z}));
    }

    /** The left / right half of the floor (a strip along x). */
    Vec3[] helft(int kant) {
        Vec3 a = Z10RaidPlekken.punt(new int[] {-70, 0, kant * 9}), b = Z10RaidPlekken.punt(new int[] {-14, 0, kant * 9});
        return new Vec3[] {a, b};
    }

    private void zetOp(ServerLevel sl) {
        opgezet = true;
        Vec3 l = bandMidden(-1), r = bandMidden(1);
        Pers pl = Pers.zet(sl, l.add(0, PERS_OP, 0), 56, 12.5f, 3f, Pers.DUIM), pr = Pers.zet(sl, r.add(0, PERS_OP, 0), 56, 12.5f, 3f, Pers.DUIM);
        Pers pd = Pers.zet(sl, Z10RaidPlekken.punt(new int[] {-20, 0, 0}).add(0, 4, 0), 7, 22, 6, Pers.DUIM);
        links = pl == null ? null : pl.getUUID();
        rechts = pr == null ? null : pr.getUUID();
        duim = pd == null ? null : pd.getUUID();
        for (Pers p : new Pers[] {pl, pr, pd}) {
            if (p != null) {
                spul.add(p.getUUID());
            }
        }
        for (int[] k : Z10RaidPlekken.KRATTEN) {
            RaidDing d = RaidDing.zet(sl, RaidDing.KRAT, 0, Z10RaidPlekken.punt(k), 0);
            if (d != null) {
                spul.add(d.getUUID());
            }
        }
        for (int[] m : Z10RaidPlekken.MANDEN[2]) {
            RaidDing d = RaidDing.zet(sl, RaidDing.MAND, 0, Z10RaidPlekken.punt(m), 0);
            if (d != null) {
                spul.add(d.getUUID());
            }
        }
        if (testN == 0) {
            Vec3 b = Z10RaidPlekken.punt(Z10RaidPlekken.BRUG);
            snapTo(b.x, b.y, b.z, 90, 0);
        }
    }

    @Nullable
    private Pers pers(ServerLevel sl, @Nullable UUID u) {
        return u != null && sl.getEntity(u) instanceof Pers p ? p : null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : spul) {
                var e = sl.getEntity(u);
                if (e != null) {
                    e.discard();
                }
            }
        }
        spul.clear();
        super.remove(reason);
    }

    // ---- KNARS ---------------------------------------------------------------------------------------------------------------------

    /** k KNARSen, then the press(es): 1 left, 2 right, 3 all of the floor. */
    public void knars(ServerLevel sl, int k) {
        knarsen++;
        int tussen = 12, w = tg(k * tussen + 22);
        for (int i = 0; i < k; i++) {
            int nr = i + 1;
            later(i * tussen, () -> {
                anim("knars");
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.HOSTILE, 2.5f, 0.45f);
                for (ServerPlayer p : strijders()) {
                    meld(p, "vadsrijk.zone10raid.knarsbeen.knars." + nr, ChatFormatting.GOLD);
                }
            });
        }
        if (k == 1 || k == 3) {
            Vec3[] h = helft(-1);
            Telegraaf.lijn(sl, h[0], h[1], 13, w, ROOD);
        }
        if (k == 2 || k == 3) {
            Vec3[] h = helft(1);
            Telegraaf.lijn(sl, h[0], h[1], 13, w, ROOD);
        }
        if (k == 3) {
            Telegraaf.lijn(sl, Z10RaidPlekken.punt(new int[] {-70, 0, 0}), Z10RaidPlekken.punt(new int[] {-14, 0, 0}), 5, w, ROOD);
            for (int[] v : Z10RaidPlekken.VEILIG) {
                Telegraaf.veilig(sl, Z10RaidPlekken.punt(v), 1.4, w);
            }
        }
        later(w - 6, () -> {
            for (Pers p : new Pers[] {k != 2 ? pers(sl, links) : null, k != 1 ? pers(sl, rechts) : null}) {
                if (p != null) {
                    p.naar(Z10RaidPlekken.anker().getY(), PERS_OP / 6.0);
                }
            }
        });
        later(w, () -> slag(sl, k));
        rustT = w + (boven() ? 70 : 90);
    }

    void slag(ServerLevel sl, int k) {
        slagen++;
        List<ServerPlayer> onder = new ArrayList<>();
        for (ServerPlayer p : strijders()) {
            int kant = Z10RaidPlekken.kant(p.getZ());
            boolean in = k == 3 ? !Z10RaidPlekken.opVeilig(p.getX(), p.getY(), p.getZ()) : kant == (k == 1 ? -1 : 1);
            if (in && p.getY() < Z10RaidPlekken.anker().getY() + 3) {
                onder.add(p);
            }
        }
        for (ServerPlayer p : Kussens.vang(sl, onder, 1.8, null)) {
            geraakt++;
            mech(p, k == 3 ? 0.34 : 0.28, "pers");
        }
        Vec3 m = Z10RaidPlekken.punt(new int[] {-42, 0, k == 1 ? -9 : k == 2 ? 9 : 0});
        sl.playSound(null, m.x, m.y, m.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2f, 0.5f);
        Vfx.schud(sl, m, 40, 0.5f, 10);
        later(6, () -> {
            for (Pers p : new Pers[] {pers(sl, links), pers(sl, rechts)}) {
                if (p != null) {
                    p.naar(Z10RaidPlekken.anker().getY() + PERS_OP, PERS_OP / 30.0);
                }
            }
        });
    }

    // ---- kandij ---------------------------------------------------------------------------------------------------------------------

    int nodig() {
        return Z10Schaal.kandij(n());
    }

    /** A crate: three kandij in your arms. */
    void pakKandij(ServerLevel sl, ServerPlayer p) {
        draagt.put(p.getUUID(), 3);
        sl.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 1.2f);
        meld(p, "vadsrijk.zone10raid.kandij.gepakt", ChatFormatting.LIGHT_PURPLE, 3);
    }

    /** A crystal on the belt: swap it for kandij. */
    boolean wissel(ServerLevel sl, RaidDing d, ServerPlayer p) {
        if (d.stand() >= 1 || !boven() && beneden > 0 && gewisseld >= nodig()) {
            return false;
        }
        int heb = draagt.getOrDefault(p.getUUID(), 0);
        if (heb <= 0) {
            meld(p, "vadsrijk.zone10raid.kandij.leeg", ChatFormatting.GRAY);
            return false;
        }
        draagt.put(p.getUUID(), heb - 1);
        d.zetStand(1f);
        gewisseld++;
        gewisseldDoor.merge(p.getUUID(), 1, Integer::sum);
        sl.playSound(null, d.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 1.4f);
        Vfx.deeltjes(sl, Deeltje.STER, d.position().add(0, 0.6, 0), 6, ROZE_K, 0.3, 0.03);
        for (ServerPlayer q : strijders()) {
            meld(q, "vadsrijk.zone10raid.kandij.gewisseld", ChatFormatting.LIGHT_PURPLE, Math.min(gewisseld, nodig()), nodig());
        }
        if (gewisseld >= nodig() && boven()) {
            later(30, () -> vast(sl));
        }
        return true;
    }

    /** The second Duim sticks: he comes down to look. */
    void vast(ServerLevel sl) {
        if (!boven() || geplofd()) {
            return;
        }
        beneden = Z10Schaal.benedenTicks(n());
        Pers d = pers(sl, duim);
        if (d != null) {
            Vfx.deeltjes(sl, Deeltje.ROOK, d.position().add(0, 2, 0), 30, 0xC8C0D0, 2, 0.05);
        }
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.5f, 0.6f);
        zegGroep("vadsrijk.zone10raid.knarsbeen.zeg.vast");
        kaartAlle("vadsrijk.zone10raid.knarsbeen.beneden", GEEL);
        anim("kijk");
        if (testN == 0) {
            Vec3 b = Z10RaidPlekken.punt(Z10RaidPlekken.BENEDEN);
            snapTo(b.x, b.y, b.z, 90, 0);
            Vfx.deeltjes(sl, Deeltje.ROOK, b.add(0, 1, 0), 16, 0xC8C0D0, 0.8, 0.05);
        }
        rustT = Math.max(rustT, 60);
    }

    /** Back up the catwalk (the look is over, or a third came off). */
    void omhoog(ServerLevel sl, boolean geraakt) {
        beneden = 0;
        gewisseld = 0;
        if (geraakt) {
            rondes++;
            zegGroep("vadsrijk.zone10raid.knarsbeen.zeg.au." + Math.min(2, rondes - 1));
        } else {
            zegGroep("vadsrijk.zone10raid.knarsbeen.zeg.terug");
        }
        if (testN == 0) {
            Vec3 b = Z10RaidPlekken.punt(Z10RaidPlekken.BRUG);
            snapTo(b.x, b.y, b.z, 90, 0);
        }
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.LADDER_STEP, SoundSource.HOSTILE, 2f, 0.6f);
    }

    // ---- the belts --------------------------------------------------------------------------------------------------------------------

    private void banden(ServerLevel sl) {
        if (--kristalT <= 0) {
            kristalT = KRISTAL_TICKS;
            for (int kant : new int[] {-1, 1}) {
                Vec3 v = Z10RaidPlekken.punt(new int[] {Z10RaidPlekken.BAND_X1, 0, kant * Z10RaidPlekken.BAND_Z}).add(0, 0.05, 0);
                RaidDing d = RaidDing.zet(sl, RaidDing.KRISTAL, 0, v, 0);
                if (d != null) {
                    d.vaart = 0.09;
                    spul.add(d.getUUID());
                }
            }
        }
        double eind = Z10RaidPlekken.anker().getX() + Z10RaidPlekken.BAND_X2 + 0.5;
        for (UUID u : List.copyOf(spul)) {
            if (sl.getEntity(u) instanceof RaidDing d && d.soort() == RaidDing.KRISTAL && d.getX() >= eind) {
                sl.sendParticles(d.stand() >= 1 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.ASH, d.getX(), d.getY() + 0.5, d.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
                d.discard();
                spul.remove(u);
            }
        }
    }

    // ---- the rotation -----------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || inIntro()) {
            rustT = 10;
            return;
        }
        int k;
        if (!boven()) {
            k = 1 + getRandom().nextInt(2);
        } else {
            int r = getRandom().nextInt(fase() >= 2 ? 3 : 4);
            k = r == 0 ? 3 : 1 + getRandom().nextInt(2);
        }
        knars(sl, k);
        laatsteAanval = "knars" + k;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        if (!boven()) {
            anim("hendel");
            zRaak(d, 1.0, "knie");
        }
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (!opgezet) {
            zetOp(sl);
        }
        if (l.isEmpty()) {
            return;
        }
        banden(sl);
        if (beneden > 0) {
            double vloer = vadsVloer() * maxVads();
            if (vads() <= vloer + 0.5) {
                omhoog(sl, true);
            } else if (--beneden <= 0) {
                omhoog(sl, false);
            }
        }
    }

    @Override
    protected void opFase(int fase) {
        zegGroep("vadsrijk.zone10raid.knarsbeen.zeg.fase" + Math.min(3, fase));
    }

    @Override
    public List<Object[]> hudExtra() {
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[] {"vadsrijk.zone10raid.hud.kandij", Math.min(1f, gewisseld / (float) nodig()), gewisseld >= nodig()});
        if (beneden > 0) {
            l.add(new Object[] {"vadsrijk.zone10raid.hud.beneden", beneden / (float) Z10Schaal.benedenTicks(n()), false});
        }
        return l;
    }

    /** Who swapped the most kandij (gives him the oil can). */
    @Nullable
    UUID meesteKandij() {
        UUID best = null;
        int n = 0;
        for (var e : gewisseldDoor.entrySet()) {
            if (e.getValue() > n) {
                n = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            beneden = 0;
            anim("zit");
            if (level() instanceof ServerLevel sl) {
                UUID w = meesteKandij();
                Component wie = w != null && sl.getEntity(w) instanceof ServerPlayer p ? p.getDisplayName()
                        : laatste instanceof ServerPlayer p ? p.getDisplayName() : Component.translatable("vadsrijk.zone10raid.iemand");
                for (ServerPlayer p : strijders()) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.zone10raid.knarsbeen.oliekan", wie).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                zegGroep("vadsrijk.zone10raid.knarsbeen.zeg.einde");
            }
        }
        super.verslagen(laatste);
    }
}
