package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * <b>De Grauwe Keizer-Mika</b> (lv 100 advice, hq17, SOLO; SPELEN11 6, VERHAAL11 4.6; model A "de hongerige kater", ronde 13): a head of ~17
 * blocks with its front paws and a crown far too small, over the south edge of the floor of the Lege Schaal (his back is the ridge round the rim).
 * He never moves. His red Mika eyes are the telegraph of his big attacks: they glow ({@link #gloed}) a second before a paw or a breath. On the
 * zone-3 engine ({@link Z3Baas}: mechanic hits as fractions of max Vads, red circles), but the phases are his own, by MECHANIC, not only by HP:
 * <ol>
 *   <li><b>De Greep</b> (100-70 %): four living Vadsleidingen grab (a grey mist spot 1,5 s, then the hose slams; it sucks you in a little). At the
 *       foot of each a valve: hold 3 s to close it; while you turn, that hose strikes at you once. All four closed = the phase is over (the bar
 *       jumps to 70 %). Meanwhile a paw slams (2 s shadow); a paw that lies is open for 2 s: hit it ({@link #POOT_FACTOR}).</li>
 *   <li><b>Het Oog</b> (70-40 %): the Oog sinks over the bowl; its gaze is a searchlight (in it you are slow and grey and do 10 % less). Light a
 *       lantern (click), turn the mirror beside it (click) until the pink beam hits the Oog: it blinks pink, he flinches (4 s double damage). Four
 *       hits = the phase is over. The paw now also slams the mirrors: a fallen mirror is set right with a 1 s hold.</li>
 *   <li><b>De Lege Maag</b> (40-10 %): he breathes in (6 s, the colour is pulled to his mouth) and rests (6 s: hit his nose and paws). Four warm
 *       spots on the floor keep you where you are; after every breath one shrinks; relight it with a gift from your basket (Vahoegje on the rim
 *       refills the basket).</li>
 *   <li><b>Het Laatste Pootje</b> (10 %): the bar drops no more ("Er valt niks meer te pakken."), he attacks no more, lays his head down and an
 *       open paw slides slowly to you. Put your weapon away and give him what you have (right mouse on the paw): {@link Z11Finale#gegeven}.</li>
 * </ol>
 * No level penalty (BESLOTEN S2: he takes your level), no loot (the last loot of the continent is the raid set), no enrage, no reset when you
 * faint: you wake on the rim and the phase starts again ({@link #herstart}). Steuntje ({@link Z11FinaleData#steuntje}): telegraphs 50 % longer and a
 * pink shield that catches one hit a minute.
 */
public class Z11FinaleKeizer extends Z3Baas {
    private static final EntityDataAccessor<Integer> GLOED = SynchedEntityData.defineId(Z11FinaleKeizer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> HOUDING = SynchedEntityData.defineId(Z11FinaleKeizer.class, EntityDataSerializers.STRING);
    public static final double[] GRENS = {1.0, 0.70, 0.40, 0.10};
    public static final double POOT_FACTOR = 1.5, LICHT_FACTOR = 0.9, NORMAAL_FACTOR = 0.5;
    public static final int KRAAN_TICKS = 60, RECHT_TICKS = 20, SCHRIK_TICKS = 80, ADEM_TICKS = 120, RUST_TICKS = 120;
    public static final int GAVEN = 4;

    public UUID eigenaar;
    public int slot;
    public boolean actief;
    private int fase = 1;
    private int faseT;
    // fase 1
    public final float[] kraan = new float[4];
    public final boolean[] dicht = new boolean[4];
    private final int[] grijpT = {60, 120, 180, 240};
    private final boolean[] kraanSlag = new boolean[4];
    private int pootT = 140;
    @Nullable
    private UUID poot;
    private int pootLigt;
    // fase 2
    public final boolean[] lantaarnAan = new boolean[4];
    public final boolean[] spiegelOm = new boolean[4], spiegelKlaar = new boolean[4];
    public final int[] richting = new int[4];
    private final float[] rechtzet = new float[4];
    public int treffers;
    private int schrikT;
    private Vec3 licht;
    private double lichtHoek;
    private boolean inLicht;
    // fase 3
    private boolean adem;
    private int ademT;
    public final float[] warm = {1, 1, 1, 1};
    public int gaven = GAVEN;
    // fase 4
    private int pootjeT;
    @Nullable
    private UUID openPoot;
    private int hint;
    // steuntje
    private long schildKlaar;
    /** Gametests: what happened. */
    public int grepen, slagen, ademhalingen, schilden;
    public final List<UUID> dingen = new ArrayList<>();
    @Nullable
    public UUID oog, mand;

    public Z11FinaleKeizer(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(GLOED, 0);
        b.define(HOUDING, "idle");
    }

    /** 1 = both red eyes glow (a telegraph). */
    public int gloed() {
        return entityData.get(GLOED);
    }

    /** The loop the head holds: idle (breathing), inadem, rust, leg (head on the floor, fase 4). */
    public String houding() {
        return entityData.get(HOUDING);
    }

    void zetHouding(String h) {
        if (!h.equals(houding())) {
            entityData.set(HOUDING, h);
        }
    }

    public int faseNu() {
        return fase;
    }

    /** Is the player in the Oog's searchlight right now (fase 2: grey and slow)? */
    public boolean inLicht() {
        return fase == 2 && inLicht;
    }

    // ---- identity -----------------------------------------------------------------------------------------------------------------

    @Override
    public String baasId() {
        return "keizer";
    }

    @Override
    public String titelKey() {
        return "vadsrijk.zone11finale.keizer";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"poot_l", "poot_r", "schrik", "zuig"};
    }

    @Override
    protected double hp(int level) {
        return 15500 + 470 * level;
    }

    @Override
    protected double klap(int level) {
        return 22 + 2.4 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.GEEN;
    }

    @Override
    protected double[] fases() {
        return new double[0];
    }

    @Override
    public int baasZone() {
        return 11;
    }

    @Override
    protected boolean hogeZone() {
        return true;
    }

    @Override
    protected boolean isMika() {
        return true;
    }

    @Override
    public int losseStraal() {
        return 130;
    }

    @Override
    public double zStraal() {
        return 130;
    }

    @Override
    public Vec3 zMidden() {
        return Vec3.atBottomCenterOf(Z11FinaleKom.midden(slot));
    }

    @Override
    public boolean zDoetMee(Player p) {
        return actief && p.isAlive() && !p.isSpectator() && p.getUUID().equals(eigenaar) && testFilter.test(p instanceof ServerPlayer sp ? sp : null)
                && Z11FinaleKom.inArena(slot, p.getX(), p.getZ()) && Math.abs(p.getY() - zMidden().y) < 14;
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return false;
    }

    @Override
    protected boolean bezig() {
        return true;   // (he never walks or bites: everything is his own phase logic)
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected int enrageTicks() {
        return Integer.MAX_VALUE / 4;
    }

    @Override
    protected void zLeeg() {
        // (never reset: the finale decides)
    }

    @Override
    public int xp() {
        return 0;
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return new LootTabel.Resultaat(List.of(), 0);
    }

    @Override
    protected void beloon(ServerLevel sl, Set<ServerPlayer> helpers) {
        // (no loot, no xp: the quest rewards)
    }

    @Override
    protected void opPlof() {
        // (no plof: the scenes take over)
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Nullable
    @Override
    public Identifier muziek() {
        return Guhs.id(GeluidPlan.baasId(switch (fase) {
            case 2 -> "keizer_oog";
            case 3 -> "keizer_maag";
            case 4 -> "keizer_pootje";
            default -> "keizer";
        }));
    }

    @Nullable
    ServerPlayer speler() {
        return level() instanceof ServerLevel sl && eigenaar != null && sl.getEntity(eigenaar) instanceof ServerPlayer p ? p : null;
    }

    boolean steuntje() {
        ServerPlayer p = speler();
        return p != null && Z11FinaleData.steuntje(p, fase);
    }

    @Override
    public int tg(int ticks) {
        return (int) Math.round(super.tg(ticks) * (steuntje() ? 1.5 : 1.0));
    }

    /** Steuntje: Vahoegje catches one hit a minute with a pink shield. */
    @Override
    public void mech(ServerPlayer p, double fractie, String skill) {
        if (steuntje() && level().getGameTime() >= schildKlaar && level() instanceof ServerLevel sl) {
            schildKlaar = level().getGameTime() + 1200;
            schilden++;
            Vfx.deeltjes(sl, Deeltje.HART, p.position().add(0, 1, 0), 14, 0xFF8AD0, 0.8, 0.05);
            Vfx.flits(sl, p.position().add(0, 1, 0), 1.6, 0xFFB0E0);
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.steuntje.schild").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        super.mech(p, fractie, skill);
    }

    // ---- damage --------------------------------------------------------------------------------------------------------------------

    @Override
    protected double vadsVloer() {
        return fase >= 4 ? GRENS[3] : GRENS[fase];
    }

    @Override
    protected boolean immuun() {
        return fase >= 4 || !actief;
    }

    @Override
    protected String immuunKey() {
        return fase >= 4 ? "vadsrijk.zone11finale.niks_te_pakken" : "vadsrijk.zone11finale.wacht";
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        double f = switch (fase) {
            case 2 -> schrikT > 0 ? 2.0 : NORMAAL_FACTOR;
            case 3 -> adem ? NORMAAL_FACTOR : 1.0;
            default -> NORMAAL_FACTOR;
        };
        return f * (inLicht ? LICHT_FACTOR : 1.0);
    }

    /** A hit on a paw that lies on the floor (it hangs on its own target). */
    @Override
    public void doelGeraakt(Z3Doel d, double n, @Nullable LivingEntity bron) {
        if (d.getUUID().equals(poot) && pootLigt > 0 && !immuun()) {
            super.krijgSchade(n * POOT_FACTOR / schadeFactor(bron), bron);
        }
        d.zetVads(d.maxVads());
    }

    /** The open paw of fase 4 is clicked. */
    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (d.getUUID().equals(openPoot) && p.getUUID().equals(eigenaar)) {
            Z11Finale.probeerGeven(p, this);
        }
    }

    // ---- set up ------------------------------------------------------------------------------------------------------------------

    /** Places the things of the fight for this slot (once) and starts in this phase. */
    void bereid(ServerLevel sl, int fase) {
        for (int i = 0; i < 4; i++) {
            Vec3 k = Z11FinaleKom.kraan(slot, i);
            Z11FinaleDing kr = ding(sl, Z11FinaleDing.KRAAN, i, k, 0);
            Z11FinaleDing b = ding(sl, Z11FinaleDing.BUIS, i, k.add(0, 0.2, 0), 0);
            if (b != null) {
                b.zetTuit(Z11FinaleKom.tuit(slot, i).subtract(b.position()));
            }
            Vec3 s = Z11FinaleKom.spiegel(slot, i);
            ding(sl, Z11FinaleDing.SPIEGEL, i, s, 0);
            ding(sl, Z11FinaleDing.LANTAARN, i, Z11FinaleKom.lantaarn(slot, i), 0);
            Z11FinaleDing w = ding(sl, Z11FinaleDing.WARMTE, i, Z11FinaleKom.warm(slot, i), 0);
            if (w != null) {
                w.zetNr(i);   // (which warm thing: lamp, soup, paint, sock)
            }
            if (kr != null) {
                kr.zetStand(0);
            }
        }
        Z11FinaleDing o = ding(sl, Z11FinaleDing.OOG, 0, Z11FinaleKom.oog(slot).add(0, 50, 0), 0);
        oog = o == null ? null : o.getUUID();
        Z11FinaleDing m = ding(sl, Z11FinaleDing.MAND, 0, Z11FinaleKom.mand(slot), 0);
        mand = m == null ? null : m.getUUID();
        begin(sl, fase, true);
    }

    static float yawNaar(Vec3 van, Vec3 naar) {
        return (float) Math.toDegrees(Math.atan2(naar.z - van.z, naar.x - van.x)) - 90f;
    }

    @Nullable
    private Z11FinaleDing ding(ServerLevel sl, int soort, int i, Vec3 v, float yaw) {
        Z11FinaleDing d = Z11FinaleDing.zet(sl, soort, i, v, yaw);
        if (d != null) {
            d.slot = slot;
            d.eigenaar = eigenaar;
            dingen.add(d.getUUID());
        }
        return d;
    }

    /** All things of a kind, by index. */
    Z11FinaleDing[] dingen(ServerLevel sl, int soort) {
        Z11FinaleDing[] l = new Z11FinaleDing[4];
        for (UUID u : dingen) {
            if (sl.getEntity(u) instanceof Z11FinaleDing d && d.soort() == soort && d.index >= 0 && d.index < 4) {
                l[d.index] = d;
            }
        }
        return l;
    }

    @Nullable
    Z11FinaleDing oogDing(ServerLevel sl) {
        return oog != null && sl.getEntity(oog) instanceof Z11FinaleDing d ? d : null;
    }

    /** Takes away everything this fight placed (also the paws). */
    void ruimOp(ServerLevel sl) {
        for (UUID u : dingen) {
            if (sl.getEntity(u) != null) {
                sl.getEntity(u).discard();
            }
        }
        dingen.clear();
        for (UUID u : new UUID[] {poot, openPoot}) {
            if (u != null && sl.getEntity(u) != null) {
                sl.getEntity(u).discard();
            }
        }
    }

    /** A phase begins: its mechanics as new; the bar on its border ({@code opnieuw}: exactly there; else only down to it). */
    void begin(ServerLevel sl, int f, boolean opnieuw) {
        fase = Math.max(1, Math.min(4, f));
        faseT = 0;
        double grens = GRENS[fase - 1] * maxVads();
        if (opnieuw || vads() > grens) {
            heal(grens - vads());
        }
        weg(sl, poot);
        poot = null;
        pootLigt = 0;
        pootT = 120;
        Z11FinaleDing[] kranen = dingen(sl, Z11FinaleDing.KRAAN), buizen = dingen(sl, Z11FinaleDing.BUIS);
        Z11FinaleDing[] spiegels = dingen(sl, Z11FinaleDing.SPIEGEL), lantaarns = dingen(sl, Z11FinaleDing.LANTAARN), warmtes = dingen(sl, Z11FinaleDing.WARMTE);
        for (int i = 0; i < 4; i++) {
            boolean klaar1 = fase > 1;
            dicht[i] = klaar1;
            kraan[i] = klaar1 ? 1 : 0;
            kraanSlag[i] = false;
            grijpT[i] = 60 + 50 * i;
            zet(kranen[i], kraan[i]);
            zet(buizen[i], klaar1 ? 1 : 0);
            if (buizen[i] != null) {
                buizen[i].zetEind(Vec3.ZERO);
            }
            lantaarnAan[i] = false;
            spiegelOm[i] = false;
            spiegelKlaar[i] = fase > 2;
            rechtzet[i] = 0;
            richting[i] = fase == 2 ? (verkeerd(i) ) : goed(i);
            if (spiegels[i] != null) {
                spiegels[i].zetNr(richting[i]);
                spiegels[i].zetStand(spiegelKlaar[i] ? 2 : 0);
            }
            zet(lantaarns[i], 0);
            warm[i] = fase == 3 ? 1 : 0;
            zet(warmtes[i], warm[i]);
        }
        treffers = fase > 2 ? 4 : 0;
        schrikT = 0;
        adem = false;
        ademT = RUST_TICKS;
        gaven = GAVEN;
        pootjeT = 0;
        hint = 0;
        weg(sl, openPoot);
        openPoot = null;
        Z11FinaleDing o = oogDing(sl);
        if (o != null) {
            o.zetNr(0);
            o.setPos(Z11FinaleKom.oog(slot).add(0, fase == 2 ? 0 : 50, 0));
        }
        lichtHoek = 0;
        licht = zMidden();
        inLicht = false;
        entityData.set(GLOED, 0);
        zetHouding(fase >= 4 ? "leg" : "idle");
        ServerPlayer p = speler();
        if (p != null) {
            Z11FinaleData.zetFase(p, fase);
        }
    }

    /** The mirror's direction (of 8) that sends the beam up to the Oog: facing the middle. */
    int goed(int i) {
        return Math.floorMod(Math.round((Z11FinaleKom.SPIEGELS[i] + 180) / 45f), 8);
    }

    int verkeerd(int i) {
        return Math.floorMod(goed(i) + 3 + (i % 3), 8);
    }

    private static void zet(@Nullable Z11FinaleDing d, float s) {
        if (d != null) {
            d.zetStand(s);
        }
    }

    private void weg(ServerLevel sl, @Nullable UUID u) {
        if (u != null && sl.getEntity(u) != null) {
            sl.getEntity(u).discard();
        }
    }

    /** A faint: the same phase again from its start (the bar on its border, its mechanics new). */
    void herstart(ServerLevel sl) {
        begin(sl, fase, true);
    }

    // ---- the fight ----------------------------------------------------------------------------------------------------------------

    /** He lies over the rim and never turns his body (the engine's look-at would swing 17 blocks of head round). */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            setYRot(180f);
            setYBodyRot(180f);
            setYHeadRot(180f);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        // (never: bezig() is always true; the phases are in vecht)
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return false;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (!actief || l.isEmpty()) {
            return;
        }
        ServerPlayer p = l.get(0);
        faseT++;
        if (pootLigt > 0 && --pootLigt == 0) {
            Z3Doel d = poot == null ? null : sl.getEntity(poot) instanceof Z3Doel z ? z : null;
            if (d != null) {
                sl.sendParticles(ParticleTypes.CLOUD, d.getX(), d.getY() + 1, d.getZ(), 12, 1.5, 0.5, 1.5, 0.02);
                d.discard();
            }
            poot = null;
        }
        switch (fase) {
            case 1 -> greep(sl, p);
            case 2 -> oog(sl, p);
            case 3 -> maag(sl, p);
            default -> pootje(sl, p);
        }
    }

    // ---- fase 1: De Greep -----------------------------------------------------------------------------------------------------------

    private void greep(ServerLevel sl, ServerPlayer p) {
        long nu = sl.getGameTime();
        Z11FinaleDing[] kranen = dingen(sl, Z11FinaleDing.KRAAN), buizen = dingen(sl, Z11FinaleDing.BUIS);
        for (int i = 0; i < 4; i++) {
            if (dicht[i] || kranen[i] == null) {
                continue;
            }
            boolean houdt = kranen[i].houdt(p, nu);
            if (houdt) {
                kraan[i] = Math.min(1, kraan[i] + 1f / KRAAN_TICKS);
                if (!kraanSlag[i] && kraan[i] > 0.2f) {   // while you turn, that hose strikes at you once (clear telegraph)
                    kraanSlag[i] = true;
                    grijp(sl, p, i, buizen[i]);
                }
                if (faseT % 4 == 0) {
                    sl.playSound(null, kranen[i].blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4f, 0.6f + kraan[i]);
                }
            } else if (kraan[i] > 0) {
                kraan[i] = Math.max(0, kraan[i] - 0.25f / KRAAN_TICKS);
            }
            kranen[i].zetStand(kraan[i]);
            if (kraan[i] >= 1) {
                dicht[i] = true;
                zet(buizen[i], 1);
                if (buizen[i] != null) {
                    buizen[i].zetEind(Vec3.ZERO);
                    Vfx.deeltjes(sl, Deeltje.BLAD, buizen[i].position().add(0, 2, 0), 40, 0xFFB0D8, 2.5, 0.1);
                }
                sl.playSound(null, kranen[i].blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 1.5f, 1.2f);
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.kraan.dicht", aantal(dicht), 4).withStyle(ChatFormatting.LIGHT_PURPLE));
                continue;
            }
            if (--grijpT[i] <= 0) {
                grijpT[i] = tg(150) + getRandom().nextInt(80);
                grijp(sl, p, i, buizen[i]);
            }
        }
        if (aantal(dicht) >= 4) {
            volgende(sl, p);
            return;
        }
        pootSlag(sl, p, null, 150);
    }

    static int aantal(boolean[] l) {
        int n = 0;
        for (boolean b : l) {
            n += b ? 1 : 0;
        }
        return n;
    }

    /** A hose grabs at you: a grey mist spot (1,5 s), then the hose slams there and sucks you towards it for 2 s. */
    private void grijp(ServerLevel sl, ServerPlayer p, int i, @Nullable Z11FinaleDing buis) {
        if (buis == null) {
            return;
        }
        grepen++;
        Vec3 doel = p.position();
        int w = tg(30);
        Telegraaf.cirkel(sl, doel, 3.2, w, Telegraaf.GRIJS);
        sl.sendParticles(new DustParticleOptions(0x8A8A8A, 2.4f), doel.x, doel.y + 0.4, doel.z, 30, 1.4, 0.2, 1.4, 0);
        later(w, () -> {
            if (geplofd() || fase != 1 || dicht[i]) {
                return;
            }
            buis.zetEind(doel.subtract(buis.position()).add(0, 0.4, 0));
            sl.playSound(null, doel.x, doel.y, doel.z, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 2f, 0.5f);
            for (ServerPlayer q : mechRond(doel, 3.2, 0.22, "greep")) {
                q.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.greep.raak").withStyle(ChatFormatting.GRAY));
            }
            taak(t -> {   // the suck: a soft pull to the hose's mouth (walking in circles helps)
                if (geplofd() || fase != 1) {
                    return true;
                }
                ServerPlayer q = speler();
                if (q != null && t % 2 == 0 && q.position().distanceToSqr(doel) < 18 * 18) {
                    Vec3 r = doel.subtract(q.position()).multiply(1, 0, 1);
                    if (r.lengthSqr() > 1) {
                        Vec3 v = r.normalize().scale(0.045);
                        q.push(v.x, 0, v.z);
                        q.hurtMarked = true;
                    }
                    sl.sendParticles(new DustParticleOptions(0x9A9AA2, 1.4f), q.getX(), q.getY() + 0.8, q.getZ(), 2, 0.3, 0.3, 0.3, 0);
                }
                if (t >= 40) {
                    buis.zetEind(Vec3.ZERO);
                    return true;
                }
                return false;
            });
        });
    }

    /** A paw slams: a big shadow (2 s; on a fallen... any spot), then it lies there 2 s, open to hits. Fase 2: sometimes at a mirror. */
    private void pootSlag(ServerLevel sl, ServerPlayer p, @Nullable Vec3 plek, int elke) {
        if (--pootT > 0 || poot != null) {
            return;
        }
        pootT = tg(elke) + getRandom().nextInt(60);
        Vec3 doel = plek != null ? plek : p.position();
        int w = tg(40);
        slagen++;
        entityData.set(GLOED, 1);
        speel(doel.x < getX() ? "poot_r" : "poot_l");
        sl.playSound(null, getX(), getY() + 8, getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.5f, 0.35f);
        later(20, () -> entityData.set(GLOED, 0));
        Telegraaf.cirkel(sl, doel, 5.5, w, Telegraaf.ROOD);
        later(w, () -> {
            if (geplofd() || fase >= 3) {
                return;
            }
            sl.playSound(null, doel.x, doel.y, doel.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2f, 0.6f);
            sl.sendParticles(ParticleTypes.CLOUD, doel.x, doel.y + 0.4, doel.z, 30, 3, 0.3, 3, 0.05);
            mechRond(doel, 5.5, 0.30, "poot");
            if (fase == 2) {
                Z11FinaleDing[] sp = dingen(sl, Z11FinaleDing.SPIEGEL);
                for (int i = 0; i < 4; i++) {
                    if (sp[i] != null && !spiegelKlaar[i] && sp[i].position().distanceToSqr(doel) < 6 * 6) {
                        spiegelOm[i] = true;
                        lantaarnAan[i] = false;
                        sp[i].zetStand(1);
                        zet(dingen(sl, Z11FinaleDing.LANTAARN)[i], 0);
                    }
                }
            }
            Z3Doel d = Z11FinaleRegistry.POOT.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
            if (d != null) {
                d.koppel(this, 0, 1000, doel);
                d.kijk(yawNaar(doel, position()) + 180);
                d.zetStand(0);
                sl.addFreshEntity(d);
                poot = d.getUUID();
                pootLigt = 40;
                ServerPlayer q = speler();
                if (q != null) {
                    q.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.poot.open").withStyle(ChatFormatting.GOLD));
                }
            }
        });
    }

    // ---- fase 2: Het Oog --------------------------------------------------------------------------------------------------------------

    private void oog(ServerLevel sl, ServerPlayer p) {
        long nu = sl.getGameTime();
        Z11FinaleDing o = oogDing(sl);
        if (o != null) {
            Vec3 doel = Z11FinaleKom.oog(slot);
            if (o.position().y > doel.y + 0.05) {
                o.setPos(doel.x, Math.max(doel.y, o.getY() - 0.4), doel.z);
            }
            if (o.nr() == 1 && schrikT < SCHRIK_TICKS - 20) {
                o.zetNr(0);
            }
        }
        if (schrikT > 0) {
            schrikT--;
        }
        // the searchlight: a grey cone sliding over the floor, slowly after you
        lichtHoek += 0.012;
        Vec3 m = zMidden();
        Vec3 dwaal = m.add(Math.cos(lichtHoek) * 30, 0, Math.sin(lichtHoek * 1.3) * 30);
        licht = licht.lerp(dwaal.lerp(p.position(), 0.45), 0.02);
        inLicht = p.position().distanceToSqr(licht.x, p.getY(), licht.z) < 6 * 6;
        if (faseT % 5 == 0) {
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                sl.sendParticles(new DustParticleOptions(0xB8B8C0, 2.0f), licht.x + Math.cos(a) * 6, licht.y + 0.2, licht.z + Math.sin(a) * 6, 1, 0, 0, 0, 0);
            }
            if (o != null) {
                Vfx.straal(sl, o.position(), licht.add(0, 0.2, 0), 1.2, 0xA0A0A8, 6);
            }
        }
        if (inLicht && faseT % 10 == 0) {
            Statussen.geef(p, Status.PLAKKERIG, 20, 0.3, this);
        }
        Z11FinaleDing[] spiegels = dingen(sl, Z11FinaleDing.SPIEGEL), lantaarns = dingen(sl, Z11FinaleDing.LANTAARN);
        for (int i = 0; i < 4; i++) {
            if (spiegels[i] == null || spiegelKlaar[i]) {
                continue;
            }
            if (spiegelOm[i]) {   // a fallen mirror: hold 1 s to set it right
                if (spiegels[i].houdt(p, nu)) {
                    rechtzet[i] += 1f / RECHT_TICKS;
                    if (rechtzet[i] >= 1) {
                        rechtzet[i] = 0;
                        spiegelOm[i] = false;
                        spiegels[i].zetStand(0);
                        sl.playSound(null, spiegels[i].blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4f, 1.2f);
                    }
                }
                continue;
            }
            if (lantaarnAan[i] && faseT % 6 == 0) {   // the lit lantern shines in the mirror: a pink ray where it faces now
                Vec3 van = spiegels[i].position().add(0, 1.6, 0);
                if (richting[i] == goed(i) && o != null) {
                    treffer(sl, p, i, spiegels[i], lantaarns[i], o);
                } else {
                    double a = Math.toRadians(richting[i] * 45);
                    Vec3 naar = van.add(Math.cos(a) * 9, 4, Math.sin(a) * 9);
                    Vfx.straal(sl, van, naar, 0.35, 0xFF8AD0, 6);
                }
            }
        }
        if (treffers >= 4) {
            if (o != null) {
                o.zetNr(2);
            }
            volgende(sl, p);
            return;
        }
        // the paw: at you, or (half the time) at a mirror that still stands
        Vec3 aanSpiegel = null;
        if (getRandom().nextBoolean()) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                if (spiegels[i] != null && !spiegelKlaar[i] && !spiegelOm[i]) {
                    l.add(spiegels[i].position());
                }
            }
            aanSpiegel = l.isEmpty() ? null : l.get(getRandom().nextInt(l.size()));
        }
        pootSlag(sl, p, aanSpiegel, 170);
    }

    private void treffer(ServerLevel sl, ServerPlayer p, int i, Z11FinaleDing spiegel, @Nullable Z11FinaleDing lantaarn, Z11FinaleDing o) {
        spiegelKlaar[i] = true;
        lantaarnAan[i] = false;
        treffers++;
        spiegel.zetStand(2);
        zet(lantaarn, 0);
        Vfx.straal(sl, spiegel.position().add(0, 1.6, 0), o.position(), 1.4, 0xFF5FC8, 30);
        if (Z11FinaleData.optie(p, "flits")) {
            Vfx.flits(sl, o.position(), 8, 0xFF8AD0);
        }
        o.zetNr(1);
        schrikT = SCHRIK_TICKS;
        speel("schrik");
        sl.playSound(null, o.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 3f, 0.6f);
        p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.oog.treffer", treffers, 4).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** A click on a lantern or a mirror (fase 2). */
    void klikOog(ServerLevel sl, Z11FinaleDing d, ServerPlayer p) {
        if (fase != 2 || d.index < 0 || d.index > 3) {
            return;
        }
        int i = d.index;
        if (spiegelKlaar[i]) {
            return;
        }
        if (d.soort() == Z11FinaleDing.LANTAARN) {
            if (!lantaarnAan[i] && !spiegelOm[i]) {
                lantaarnAan[i] = true;
                d.zetStand(1);
                sl.playSound(null, d.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1f, 1.2f);
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.lantaarn.aan").withStyle(ChatFormatting.GOLD));
            }
        } else if (d.soort() == Z11FinaleDing.SPIEGEL && !spiegelOm[i]) {
            richting[i] = (richting[i] + 1) % 8;
            d.zetNr(richting[i]);
            sl.playSound(null, d.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6f, 1.6f);
            if (!lantaarnAan[i]) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.spiegel.donker").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    // ---- fase 3: De Lege Maag ---------------------------------------------------------------------------------------------------------

    private void maag(ServerLevel sl, ServerPlayer p) {
        Z11FinaleDing[] warmtes = dingen(sl, Z11FinaleDing.WARMTE);
        if (--ademT <= 0) {
            adem = !adem;
            if (adem) {
                ademT = tg(ADEM_TICKS);
                ademhalingen++;
                zetHouding("inadem");
                sl.playSound(null, getX(), getY() + 10, getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5f, 0.3f);
            } else {   // the breath is over: one warm spot gets smaller
                ademT = RUST_TICKS;
                zetHouding("rust");
                List<Integer> aan = new ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    if (warm[i] > 0) {
                        aan.add(i);
                    }
                }
                if (!aan.isEmpty()) {
                    int i = aan.get(getRandom().nextInt(aan.size()));
                    warm[i] = Math.max(0, warm[i] - 0.34f);
                    if (warm[i] < 0.1f) {
                        warm[i] = 0;
                    }
                    zet(warmtes[i], warm[i]);
                }
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.maag.rust").withStyle(ChatFormatting.GOLD));
            }
        }
        if (!adem && ademT == tg(20)) {   // a second before the next breath: his eyes glow
            entityData.set(GLOED, 1);
        }
        if (adem) {
            entityData.set(GLOED, ademT > tg(ADEM_TICKS) - 20 ? 1 : 0);
            boolean veilig = false;
            for (int i = 0; i < 4; i++) {
                if (warmtes[i] != null && warm[i] > 0 && p.position().distanceToSqr(warmtes[i].getX(), p.getY(), warmtes[i].getZ()) < Math.pow(straalWarm(warm[i]), 2)) {
                    veilig = true;
                }
            }
            if (!veilig) {
                Vec3 bek = Z11FinaleKom.bek(slot);
                Vec3 r = bek.subtract(p.position()).multiply(1, 0, 1);
                if (r.lengthSqr() > 1) {
                    Vec3 v = r.normalize().scale(0.07);
                    p.push(v.x, 0, v.z);
                    p.hurtMarked = true;
                }
                if (faseT % 4 == 0) {
                    sl.sendParticles(new DustParticleOptions(0xFF8AD0, 1.2f), p.getX(), p.getY() + 1, p.getZ(), 3, 0.4, 0.5, 0.4, 0);
                }
                if (p.position().distanceToSqr(bek.x, p.getY(), bek.z) < 7 * 7 && faseT % 20 == 0) {
                    mech(p, 0.25, "maag");
                    duw(p, bek, 1.2);
                }
            }
        } else {
            entityData.set(GLOED, ademT <= tg(20) ? 1 : 0);
        }
        if (faseT % 10 == 0) {
            for (int i = 0; i < 4; i++) {
                if (warmtes[i] != null && warm[i] > 0) {
                    double r = straalWarm(warm[i]);
                    for (int k = 0; k < 10; k++) {
                        double a = k * Math.PI / 5 + faseT * 0.02;
                        sl.sendParticles(new DustParticleOptions(0xFFC070, 1.4f), warmtes[i].getX() + Math.cos(a) * r, warmtes[i].getY() + 0.2,
                                warmtes[i].getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                    }
                }
            }
        }
        if (vads() <= GRENS[3] * maxVads() + 0.5) {
            volgende(sl, p);
        }
    }

    public static double straalWarm(float w) {
        return 1.5 + 3.0 * w;
    }

    /** A click on a warm spot (relight it with a gift) or on Vahoegje's basket (fill your gifts). */
    void klikMaag(ServerLevel sl, Z11FinaleDing d, ServerPlayer p) {
        if (d.soort() == Z11FinaleDing.MAND) {
            if (gaven < GAVEN) {
                gaven = GAVEN;
                nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.doeActie(p, nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids.ACTIE_GEEFMAND + ":vul", null);
                sl.playSound(null, d.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1f, 1.1f);
            }
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.mand.vol", gaven).withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        if (fase != 3 || d.soort() != Z11FinaleDing.WARMTE) {
            return;
        }
        int i = d.index;
        if (warm[i] >= 0.99f) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.warm.vol").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (gaven <= 0) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.mand.leeg").withStyle(ChatFormatting.GRAY));
            return;
        }
        gaven--;
        warm[i] = 1;
        d.zetStand(1);
        Vfx.deeltjes(sl, Deeltje.STER, d.position().add(0, 1, 0), 24, 0xFFD080, 1.2, 0.08);
        sl.playSound(null, d.blockPosition(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.5f);
        p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.warm.aan." + i, gaven).withStyle(ChatFormatting.GOLD));
    }

    // ---- fase 4: Het Laatste Pootje ---------------------------------------------------------------------------------------------------

    private void pootje(ServerLevel sl, ServerPlayer p) {
        pootjeT++;
        zetHouding("leg");
        Z3Doel d = openPoot != null && sl.getEntity(openPoot) instanceof Z3Doel z ? z : null;
        if (d == null) {
            d = Z11FinaleRegistry.POOT.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
            if (d != null) {
                Vec3 start = Z11FinaleKom.bek(slot).add(4, -1, -3);
                d.koppel(this, 1, 1000, start);
                d.zetStand(1);
                d.zetRaakbaar(false);
                sl.addFreshEntity(d);
                openPoot = d.getUUID();
            }
        }
        if (d != null) {   // slides very slowly towards you, open
            Vec3 naar = p.position();
            Vec3 r = naar.subtract(d.position()).multiply(1, 0, 1);
            if (r.length() > 2.2) {
                Vec3 v = d.position().add(r.normalize().scale(0.035));
                d.zetPlek(v);
                d.kijk(yawNaar(v, naar));
            }
        }
        int t8 = 8 * 20, t20 = 20 * 20, t40 = 40 * 20;
        if (hint == 0 && pootjeT >= t8) {
            hint = 1;
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.pootje.hint.1").withStyle(ChatFormatting.GRAY));
            Z11Finale.hint(p, 1);
        } else if (hint == 1 && pootjeT >= t20) {
            hint = 2;
            Z11Finale.hint(p, 2);
        } else if (hint == 2 && pootjeT >= t40) {
            hint = 3;
            Z11Finale.hint(p, 3);
        }
    }

    /** Hits in fase 4: no damage, a floating line. */
    @Override
    public void krijgSchade(double n, @Nullable LivingEntity bron) {
        if (fase >= 4 && bron instanceof ServerPlayer p && level() instanceof ServerLevel sl) {
            if (level().getGameTime() % 10 == 0 || getRandom().nextInt(3) == 0) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone11finale.niks_te_pakken").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 6, getZ() - 6, 6, 1, 0.5, 1, 0.01);
            }
            return;
        }
        super.krijgSchade(n, bron);
    }

    // ---- phase changes ------------------------------------------------------------------------------------------------------------

    private void volgende(ServerLevel sl, ServerPlayer p) {
        int nieuw = fase + 1;
        if (nieuw > 4) {
            return;
        }
        entityData.set(GLOED, 0);
        begin(sl, nieuw, false);
        Z11Finale.faseBereikt(p, this, nieuw);
    }

    /** Dev / gametests: jump to a phase. */
    public void naarFase(ServerLevel sl, int f) {
        begin(sl, f, true);
    }

    // ---- GeckoLib -----------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Z11FinaleKeizer>("beweeg", 8, state -> state.setAndContinue(Z11Figuur.loop(state.animatable().houding()))));
        AnimationController<Z11FinaleKeizer> actie = new AnimationController<>("actie", 3, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
    }
}
