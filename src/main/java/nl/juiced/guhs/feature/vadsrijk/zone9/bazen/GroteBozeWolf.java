package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Vast;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * De Grote Boze Wolf (field boss, lv 82, on the field at the three houses; VERHAAL9 6.1). He is not angry, he has a cold: he wants to
 * know what the houses smell like. He sits there sniffing until somebody taps him (nobody is pulled into a fight by walking past).
 * <ul>
 *   <li><b>Phase 1, De Blazer</b> (to 50 %): <i>Niesgolf</i>: his cheeks swell (2 s), then a purple cone blows you away (no harm) and three
 *       pieces of roof roll along (red strips, 12 %). They stay: right-click one, walk to him (or click him) and it goes into his mouth: he
 *       chews (stunned, +40 %); during the HAAA the sneeze shoots back in. <i>Dakpannen</i>: red circles under everybody; <i>Stamp</i>.</li>
 *   <li><b>Halfway</b> he has to lie down for a bit: gone (untouchable) and back dressed as grandma.</li>
 *   <li><b>Phase 2, Oma</b> (to 20 %): <i>Breien</i>: rows of needles come up, one plain, one purl (red strips, then the rows between);
 *       <i>Kluwen</i>: who is hit is tangled up in wool: a friend clicks the ball, or you wriggle loose; <i>Dutje</i>: she pretends to
 *       sleep: who hits her then gets a hug (held for two counts, very warm); nobody hits = she really wakes up with a start (stunned).</li>
 *   <li><b>Phase 3, Uitgeblazen</b>: his sneezes get smaller; a hanky on the ground (blue field): somebody stands in it when he sneezes =
 *       TOEOEOET, stunned and +40 %; nobody = everybody 10 %.</li>
 * </ul>
 * Nothing can get stuck: no mechanic is needed to go on. Cheered up he sits down with his scarf ({@link #ZIT}).
 */
public class GroteBozeWolf extends Z9Baas {
    private static final EntityDataAccessor<Integer> HOUDING = SynchedEntityData.defineId(GroteBozeWolf.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KLEED = SynchedEntityData.defineId(GroteBozeWolf.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> NIEST = SynchedEntityData.defineId(GroteBozeWolf.class, EntityDataSerializers.BOOLEAN);
    /** Held poses. */
    public static final int WACHT = 0, STAAT = 1, WEG = 2, DUT = 3, ZIT = 4;
    /** Looks: the wolf, grandma, blown out, with his scarf. */
    public static final int WOLF = 0, OMA = 1, LEEG = 2, SJAAL = 3;
    public static final int HAAA = 42, DUT_TICKS = 110, VERKLEED_TICKS = 120, DAK_TICKS = 500, ZAKDOEK_TICKS = 90;
    /** How near you have to come to throw a piece of roof into his mouth. */
    public static final double GOOI = 6.5;
    private static final Item[] STUK = {Items.BREAD, Items.HONEYCOMB, Items.COOKIE};

    /** Who carries which piece of roof since when. */
    private final Map<UUID, int[]> draagt = new HashMap<>();
    /** Ball of wool -> who is in it. */
    private final Map<UUID, UUID> inKluwen = new HashMap<>();
    private int blij, niesT, verkleedT, dutT, zakdoekT, tsjies, zinT;
    private int niesCd = 60, dakCd = 150, stampCd = 110, breiCd = 60, kluwenCd = 130, dutCd = 320, zakCd = 70, tsjieCd = 50;
    private boolean geknuffeld;
    private Vec3 zakdoek = Vec3.ZERO;
    /** Gametests. */
    public int geniesd, onderbroken, gehapt, gebreid, verstrikt, dutjes, knuffels, geschrokken, gesnoten, gemist;

    public GroteBozeWolf(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUDING, WACHT);
        b.define(KLEED, WOLF);
        b.define(NIEST, false);
    }

    public int houding() {
        return entityData.get(HOUDING);
    }

    private void zet(int h) {
        entityData.set(HOUDING, h);
        setInvisible(h == WEG);
    }

    public int kleed() {
        return entityData.get(KLEED);
    }

    /** The cloud of the sneeze is drawn. */
    public boolean niest() {
        return entityData.get(NIEST);
    }

    @Override
    public String baasId() {
        return "wolf";
    }

    @Override
    protected String melding() {
        return "wolf";
    }

    @Override
    protected boolean beginSlapend() {
        return true;
    }

    @Override
    protected String standInThema() {
        return "galmwolf";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "haaa", "nies", "hap", "stamp", "brei", "gooi", "knuffel", "schrik", "tsjie", "toeter"};
    }

    @Override
    protected double hp(int level) {
        return 13000 + 410 * level;
    }

    @Override
    protected double klap(int level) {
        return 25 + 2.7 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.5, 0.2};
    }

    /** z9-leven: his music per phase (GeluidPlan.alias): sneaking, knitting as granny, the last phase. */
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return nl.juiced.guhs.Guhs.id("vr.z9baas.muziek.wolf" + (fase() > 1 ? "_" + Math.min(3, fase()) : ""));
    }

    /** A phase is never skipped: he passes each threshold once. */
    @Override
    protected double vadsVloer() {
        return fase() == 1 ? 0.49 : fase() == 2 ? 0.19 : 0;
    }

    @Override
    protected double jaagSnelheid() {
        return fase() == 3 ? 0.55 : 0.75;
    }

    @Override
    protected boolean bezig() {
        return verkleedT > 0 || dutT > 0 || niesT > 0 || houding() != STAAT;
    }

    @Override
    protected boolean immuun() {
        return verkleedT > 0 || super.immuun();
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return blij > 0 ? 1.4 : dutT > 0 ? 0.5 : 1;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    public boolean dut() {
        return dutT > 0;
    }

    public boolean verkleedtZich() {
        return verkleedT > 0;
    }

    // ---- waking up, clicking him ----------------------------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level() instanceof ServerLevel sl) || geplofd()) {
            return InteractionResult.PASS;
        }
        if (!wakker()) {
            if (zDoetMee(p)) {
                maakWakker(p);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        if (draagt.containsKey(p.getUUID())) {
            gooi(sl, p);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void opWakker(@Nullable ServerPlayer p) {
        zet(STAAT);
        praat("wolf.op.1");
        later(60, () -> praat("wolf.op.2"));
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.HOSTILE, 2f, 0.5f);
        }
    }

    // ---- phase 1: De Blazer ---------------------------------------------------------------------------------------------------------

    /** The sneeze: cheeks, cone, pieces of roof (dev/tests too). */
    public void nies(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        ontwaak();
        kijkNaar(d.position());
        getNavigation().stop();
        Vec3 c = position(), dir = voor();
        int w = tg(HAAA);
        niesT = w + 4;
        niesCd = 300;
        geniesd++;
        speel("haaa");
        Z6Vfx.cast(this, "wolf_nies", w);
        zegAlle(key("wolf.haaa"), ChatFormatting.LIGHT_PURPLE);
        sl.playSound(null, blockPosition(), SoundEvents.PANDA_PRE_SNEEZE, SoundSource.HOSTILE, 3f, 0.5f);
        double r = Math.max(10, zStraal() - 1);
        Z7Vfx.kegel(sl, c, dir, r, 80, w, PAARS);
        Vec3[] eind = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            double h = Math.atan2(dir.z, dir.x) + (i - 1) * 0.42;
            eind[i] = c.add(Math.cos(h) * (r - 1), 0, Math.sin(h) * (r - 1));
            Z7Vfx.lijn(sl, c.add(Math.cos(h) * 2, 0, Math.sin(h) * 2), eind[i], 1.8, w, ROOD);
        }
        int nummer = geniesd;
        later(w, () -> {
            if (niesT <= 0 || nummer != geniesd || fase() != 1) {
                return;   // (a piece of roof shot down his throat, or he lies down)
            }
            hatsjoe(sl, c, dir, r, eind);
        });
    }

    private void hatsjoe(ServerLevel sl, Vec3 c, Vec3 dir, double r, Vec3[] eind) {
        speel("nies");
        zegAlle(key("wolf.hatsjoe"), ChatFormatting.LIGHT_PURPLE);
        entityData.set(NIEST, true);
        later(16, () -> entityData.set(NIEST, false));
        sl.playSound(null, blockPosition(), SoundEvents.PANDA_SNEEZE, SoundSource.HOSTILE, 4f, 0.5f);
        for (int i = 1; i <= r; i++) {
            Vec3 q = c.add(dir.scale(i)).add(0, 1.4, 0);
            sl.sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 7, 0.16 * i, 0.5, 0.16 * i, 0.05);
        }
        for (ServerPlayer p : strijders()) {
            Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
            if (v.lengthSqr() <= r * r && (v.lengthSqr() < 3 || v.normalize().dot(dir) > Math.cos(Math.toRadians(40))) && Math.abs(p.getY() - c.y) < 4) {
                Vec3 weg = dir.scale(1.5);   // (away, no harm)
                p.setDeltaMovement(weg.x, 0.55, weg.z);
                p.hurtMarked = true;
            }
        }
        ruim(Z9BazenRegistry.DAKSTUK.get());
        for (int i = 0; i < 3; i++) {
            Vec3 a = c.add(eind[i].subtract(c).normalize().scale(2)), b = Z9BazenPlekken.opVloer(sl, voetVan(eind[i]));
            rol(a, b, 1.8, 1, 24, 0.12, "wolf_dak", new ItemParticleOption(ParticleTypes.ITEM, STUK[i]), null);
            int soort = i;
            later(28, () -> legDak(sl, soort, b));
        }
    }

    /** A piece of roof lies there for a while (tests too). */
    public void legDak(ServerLevel sl, int soort, Vec3 v) {
        if (fase() != 1 || geplofd()) {
            return;
        }
        Z3Doel d = zetDoel(sl, Z9BazenRegistry.DAKSTUK.get(), soort, 0, v);
        if (d != null) {
            d.zetStand(soort);
            later(DAK_TICKS, () -> {
                if (!d.isRemoved()) {
                    doelWeg(d);
                }
            });
        }
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z9BazenRegistry.DAKSTUK.get()) {
            if (draagt.containsKey(p.getUUID())) {
                p.sendOverlayMessage(Component.translatable(key("wolf.dakstuk.al")).withStyle(ChatFormatting.GRAY));
                return;
            }
            draagt.put(p.getUUID(), new int[] {d.nummer, tickCount});
            doelWeg(d);
            p.sendOverlayMessage(Component.translatable(key("wolf.dakstuk")).withStyle(ChatFormatting.GOLD));
            sl.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 0.8f);
        } else if (d.getType() == Z9BazenRegistry.KLUWEN.get()) {
            UUID wie = inKluwen.get(d.getUUID());
            if (wie != null && !wie.equals(p.getUUID()) && sl.getEntity(wie) instanceof ServerPlayer q) {
                Z3Vast.los(q);
                p.sendOverlayMessage(Component.translatable(key("wolf.kluwen.los"), q.getDisplayName()).withStyle(ChatFormatting.GREEN));
            }
        }
    }

    public boolean draagt(ServerPlayer p) {
        return draagt.containsKey(p.getUUID());
    }

    /** Into his mouth (tests too). During the HAAA it stops the sneeze. */
    public void gooi(ServerLevel sl, ServerPlayer p) {
        int[] s = draagt.remove(p.getUUID());
        if (s == null || geplofd() || verkleedT > 0) {
            return;
        }
        Vec3 mond = plek(0, 2.9, 1.8), van = p.position().add(0, 1.3, 0);
        for (int i = 0; i <= 10; i++) {
            Vec3 v = van.lerp(mond, i / 10.0).add(0, 1.6 * Math.sin(Math.PI * i / 10.0), 0);
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, STUK[s[0]]), v.x, v.y, v.z, 2, 0.05, 0.05, 0.05, 0);
        }
        boolean tijdens = niesT > 0;
        niesT = 0;
        gehapt++;
        speel("hap");
        praat("wolf.mjam." + s[0]);
        if (tijdens) {
            onderbroken++;
            zegAlle(key("wolf.slik"), ChatFormatting.GREEN);
        }
        kaart(key("wolf.mjam.kaart"), GEEL);
        Statussen.geef(this, Status.VERDOOFD, tijdens ? 100 : 60, 1, null);
        blij = Math.max(blij, tijdens ? 130 : 80);
        sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.HOSTILE, 2f, 0.6f);
    }

    private void dakpannen(List<ServerPlayer> l) {
        for (ServerPlayer p : l) {
            inslag(voetVan(p), 2.5, 28, 0.14, "wolf_pan", null, new ItemParticleOption(ParticleTypes.ITEM, Items.BRICK));
        }
    }

    /** He jumps and lands (dev/tests too). */
    public void stamp(ServerLevel sl) {
        Vec3 c = position();
        int w = tg(22);
        speel("stamp");
        Z7Vfx.cirkel(sl, c, 5, w, ROOD);
        later(w, () -> {
            Z7Vfx.golf(sl, c, 5.4, 0x8A90A8);
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_BIG_FALL, SoundSource.HOSTILE, 2f, 0.5f);
            for (ServerPlayer p : mechRond(c, 5, 0.17, "wolf_stamp")) {
                duw(p, c, 0.9);
            }
        });
    }

    // ---- halfway: grandma -------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        niesT = 0;
        entityData.set(NIEST, false);
        draagt.clear();
        ruim(Z9BazenRegistry.DAKSTUK.get());
        if (fase == 2) {
            breiCd = VERKLEED_TICKS + 40;
            kluwenCd = VERKLEED_TICKS + 120;
            dutCd = VERKLEED_TICKS + 280;
            verkleed(sl);
        } else if (fase == 3) {
            stopDut();
            losKluwens();
            ontwaak();
            entityData.set(KLEED, LEEG);
            zakCd = 90;
            tsjieCd = 60;
            speel("schrik");
            kaart(key("wolf.fase3"), PAARS);
            praat("wolf.muts");
            rustT = 60;
        }
    }

    /** He lies down for a bit: behind the edge of the field in a cloud, and back as grandma. */
    private void verkleed(ServerLevel sl) {
        ontwaak();
        verkleedT = VERKLEED_TICKS;
        praat("wolf.liggen");
        getNavigation().stop();
        Vec3 m = zMidden(), naar = Vec3.atBottomCenterOf(Z9BazenPlekken.DUIK).subtract(m).multiply(1, 0, 1);
        if (arena() == null || naar.lengthSqr() < 1 || naar.lengthSqr() > 60 * 60) {
            naar = new Vec3(0, 0, -1);
        }
        Vec3 plek = Z9BazenPlekken.opVloer(sl, m.add(naar.normalize().scale(Math.max(4, Math.min(12, zStraal() - 1)))));
        zSpring(plek, 22, 4);
        later(24, () -> {
            wolk(sl);
            zet(WEG);
        });
        later(48, () -> sl.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.HOSTILE, 2f, 0.8f));
        later(76, () -> {
            entityData.set(KLEED, OMA);
            zet(STAAT);
            wolk(sl);
            zSpring(Z9BazenPlekken.opVloer(sl, zMidden()), 22, 4);
        });
        later(102, () -> {
            kaart(key("wolf.fase2"), PAARS);
            praat("wolf.oma.1");
        });
        later(150, () -> zegAlle(key("wolf.oma.jij"), ChatFormatting.WHITE));
        later(190, () -> praat("wolf.oma.2"));
    }

    private void wolk(ServerLevel sl) {
        sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 50, 1.2, 1.4, 1.2, 0.06);
        sl.playSound(null, blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.HOSTILE, 2f, 0.6f);
    }

    // ---- phase 2 ------------------------------------------------------------------------------------------------------------------------

    /** Knitting: rows of needles, first one plain, then one purl (dev/tests too). */
    public void brei(ServerLevel sl) {
        gebreid++;
        breiCd = 240;
        speel("brei");
        praat("wolf.brei");
        double h = getRandom().nextDouble() * Math.PI, r = zStraal();
        Vec3 c = zMidden(), langs = new Vec3(Math.cos(h), 0, Math.sin(h)), dwars = new Vec3(-Math.sin(h), 0, Math.cos(h));
        rij(sl, c, langs, dwars, r, 0, 0);
        rij(sl, c, langs, dwars, r, 2.4, 30);
    }

    private void rij(ServerLevel sl, Vec3 c, Vec3 langs, Vec3 dwars, double r, double schuif, int na) {
        later(na, () -> {
            int w = tg(32);
            List<Vec3[]> l = new ArrayList<>();
            for (double q = -r + schuif; q <= r; q += 4.8) {
                double half = Math.sqrt(Math.max(1, r * r - q * q));
                Vec3 m = c.add(dwars.scale(q));
                Vec3[] s = {m.subtract(langs.scale(half)), m.add(langs.scale(half))};
                l.add(s);
                Z7Vfx.lijn(sl, s[0], s[1], 2.2, w, ROOD);
            }
            later(w, () -> {
                for (Vec3[] s : l) {
                    for (double f = 0.05; f < 1; f += 0.08) {
                        Vec3 v = s[0].lerp(s[1], f);
                        sl.sendParticles(ParticleTypes.CRIT, v.x, v.y + 0.5, v.z, 2, 0.2, 0.5, 0.2, 0.1);
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.HOSTILE, 2f, 1.3f);
                for (ServerPlayer p : strijders()) {
                    for (Vec3[] s : l) {
                        if (inStrook(p.position(), s[0], s[1], 1.1) && Math.abs(p.getY() - c.y) < 4) {
                            mech(p, 0.15, "wolf_naald");
                            p.push(0, 0.35, 0);
                            p.hurtMarked = true;
                            break;
                        }
                    }
                }
            });
        });
    }

    /** A ball of wool at this player (dev/tests too). */
    public void kluwen(ServerLevel sl, ServerPlayer op) {
        int w = tg(28);
        Vec3 v = voetVan(op);
        kijkNaar(op.position());
        speel("gooi");
        Z7Vfx.cirkel(sl, v, 2.2, w, ROOD);
        later(w, () -> {
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.RED_WOOL), v.x, v.y + 0.6, v.z, 20, 0.8, 0.4, 0.8, 0.08);
            sl.playSound(null, BlockPos.containing(v), SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 2f, 0.7f);
            for (ServerPlayer p : mechRond(v, 2.2, 0.07, "wolf_kluwen")) {
                strik(sl, p);
            }
        });
    }

    /** This player is tangled up (tests too). */
    public void strik(ServerLevel sl, ServerPlayer p) {
        if (Z3Vast.vast(p) || geplofd()) {
            return;
        }
        Vec3 plek = p.position();
        Z3Vast.pak(this, p, "z9_kluwen", () -> plek, 6, 120, 0.015, null);
        if (!Z3Vast.vast(p)) {
            return;
        }
        verstrikt++;
        Z3Doel d = zetDoel(sl, Z9BazenRegistry.KLUWEN.get(), 0, 0, plek.add(0.9, 0, 0));
        if (d != null) {
            inKluwen.put(d.getUUID(), p.getUUID());
        }
        for (ServerPlayer q : strijders()) {
            if (q != p) {
                q.sendOverlayMessage(Component.translatable(key("wolf.kluwen.help"), p.getDisplayName()).withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    private void losKluwens() {
        if (level() instanceof ServerLevel sl) {
            Z3Vast.losAlles(getUUID(), sl.getServer());
        }
        inKluwen.clear();
        ruim(Z9BazenRegistry.KLUWEN.get());
    }

    /** She pretends to sleep (dev/tests too). */
    public void dutje(ServerLevel sl) {
        ontwaak();
        dutjes++;
        dutCd = 700;
        dutT = DUT_TICKS;
        geknuffeld = false;
        getNavigation().stop();
        zet(DUT);
        praat("wolf.slaap");
        kaart(key("wolf.slaap.kaart"), PAARS);
        sl.playSound(null, blockPosition(), SoundEvents.FOX_SLEEP, SoundSource.HOSTILE, 3f, 0.5f);
    }

    private void stopDut() {
        dutT = 0;
        if (houding() == DUT) {
            zet(STAAT);
        }
    }

    /** Somebody really hit her during the nap (Z9BazenRegistry's damage hook): a hug. */
    public void geslagenInSlaap(ServerPlayer p) {
        if (dutT <= 0 || dutT > DUT_TICKS - 12 || geknuffeld || !zDoetMee(p) || !(level() instanceof ServerLevel sl)) {
            return;   // (12 ticks of grace: what was already in the air does not count)
        }
        geknuffeld = true;
        knuffels++;
        stopDut();
        kijkNaar(p.position());
        Vec3 bij = plek(0, 0.6, 2.2);
        Vec3 vloer = new Vec3(bij.x, Z9BazenPlekken.opVloer(sl, bij).y, bij.z);
        Z3Vast.pak(this, p, "z9_knuffel", () -> vloer, 999, 40, 0, null);
        speel("knuffel");
        praat("wolf.knuffel");
        sl.sendParticles(ParticleTypes.HEART, vloer.x, vloer.y + 2, vloer.z, 10, 0.6, 0.5, 0.6, 0);
        rustT = 60;
    }

    private void wakkerGeschrokken(ServerLevel sl) {
        geschrokken++;
        zet(STAAT);
        speel("schrik");
        praat("wolf.wakker");
        kaart(key("wolf.wakker.kaart"), GEEL);
        Statussen.geef(this, Status.VERDOOFD, 80, 1, null);
        blij = Math.max(blij, 110);
        sl.playSound(null, blockPosition(), SoundEvents.PANDA_WORRIED_AMBIENT, SoundSource.HOSTILE, 2f, 0.6f);
    }

    // ---- phase 3 ------------------------------------------------------------------------------------------------------------------------

    private void tsjie(List<ServerPlayer> l) {
        tsjies++;
        speel("tsjie");
        praat("wolf.tsjie." + Math.min(3, tsjies));
        for (ServerPlayer p : l) {
            inslag(voetVan(p), 1.8, 26, 0.09, "wolf_tsjie", null, ParticleTypes.CLOUD);
        }
    }

    /** A hanky on the ground (dev/tests too). */
    public void zakdoek(ServerLevel sl) {
        ruim(Z9BazenRegistry.ZAKDOEK.get());
        double h = getRandom().nextDouble() * Math.PI * 2;
        zakdoek = Z9BazenPlekken.opVloer(sl, voetVan(ring(position(), 5, h)));
        zakdoekT = ZAKDOEK_TICKS;
        zakCd = 320;
        zetDoel(sl, Z9BazenRegistry.ZAKDOEK.get(), 0, 0, zakdoek);
        Z7Vfx.cirkel(sl, zakdoek, 3, ZAKDOEK_TICKS, BLAUW);
        Z6Vfx.zuil(sl, zakdoek, 5, BLAUW, ZAKDOEK_TICKS);
        zegAlle(key("wolf.zakdoek"), ChatFormatting.AQUA);
    }

    public Vec3 zakdoekPlek() {
        return zakdoek;
    }

    private void snuit(ServerLevel sl, List<ServerPlayer> l) {
        ruim(Z9BazenRegistry.ZAKDOEK.get());
        boolean iemand = l.stream().anyMatch(p -> vlak(p, zakdoek) <= 3.3 && Math.abs(p.getY() - zakdoek.y) < 4);
        if (iemand) {
            gesnoten++;
            ontwaak();
            kijkNaar(zakdoek);
            speel("toeter");
            kaart(key("wolf.zakdoek.goed"), BLAUW);
            Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
            blij = Math.max(blij, 140);
            sl.playSound(null, blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 30f, 1.6f);
            sl.sendParticles(ParticleTypes.CLOUD, zakdoek.x, zakdoek.y + 1, zakdoek.z, 30, 1, 0.6, 1, 0.08);
        } else {
            gemist++;
            zegAlle(key("wolf.zakdoek.mis"), ChatFormatting.GRAY);
            for (ServerPlayer p : l) {
                mech(p, 0.10, "wolf_zakdoek");
            }
        }
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || bezig()) {
            return;
        }
        rustT = 10;
        switch (fase()) {
            case 1 -> {
                if (niesCd <= 0) {
                    nies(sl, afstandsDoel());
                    na("nies", tg(HAAA) + 40);
                } else if (stampCd <= 0 && !inCirkel(position(), 5).isEmpty()) {
                    stamp(sl);
                    stampCd = 170;
                    na("stamp", 40);
                } else if (dakCd <= 0) {
                    dakpannen(l);
                    dakCd = 190;
                    na("dakpannen", 34);
                }
            }
            case 2 -> {
                if (dutCd <= 0) {
                    dutje(sl);
                    na("dutje", 20);
                } else if (kluwenCd <= 0) {
                    ServerPlayer d = afstandsDoel();
                    if (d != null) {
                        praat("wolf.kluwen");
                        kluwen(sl, d);
                        ServerPlayer e = l.get(getRandom().nextInt(l.size()));
                        if (l.size() >= 4 && e != d) {
                            kluwen(sl, e);
                        }
                    }
                    kluwenCd = 260;
                    na("kluwen", 50);
                } else if (breiCd <= 0) {
                    brei(sl);
                    na("brei", 80);
                } else if (stampCd <= 0 && !inCirkel(position(), 5).isEmpty()) {
                    stamp(sl);
                    stampCd = 200;
                    na("stamp", 40);
                }
            }
            default -> {
                if (zakCd <= 0 && zakdoekT <= 0) {
                    zakdoek(sl);
                    na("zakdoek", ZAKDOEK_TICKS + 20);
                } else if (tsjieCd <= 0) {
                    tsjie(l);
                    tsjieCd = 120;
                    na("tsjie", 40);
                }
            }
        }
    }

    private void na(String wat, int rust) {
        laatsteAanval = wat;
        rustT = rust;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        speel("aanval");
        zRaak(d, 0.9, "wolf_poot");
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        niesCd--;
        dakCd--;
        stampCd--;
        breiCd--;
        kluwenCd--;
        dutCd--;
        zakCd--;
        tsjieCd--;
        for (ServerPlayer p : new ArrayList<>(l)) {   // a carried piece of roof goes in when you are near enough
            int[] s = draagt.get(p.getUUID());
            if (s != null && tickCount - s[1] > 10 && vlak(p, position()) <= GOOI && houding() == STAAT) {
                gooi(sl, p);
            }
        }
        if (zakdoekT > 0) {
            zakdoekT--;
            if (zakdoekT == 40) {
                kijkNaar(zakdoek);
                speel("tsjie");
                sl.playSound(null, blockPosition(), SoundEvents.PANDA_PRE_SNEEZE, SoundSource.HOSTILE, 2f, 0.8f);
            } else if (zakdoekT == 0) {
                snuit(sl, l);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (tickCount == 2 && arena() != null) {
            BlockPos g = Z9BazenPlekken.opDeGrond(sl, arena().centrum());
            setPos(g.getX() + 0.5, g.getY(), g.getZ() + 0.5);
            zetThuis(Vec3.atBottomCenterOf(g));
        }
        if (blij > 0) {
            blij--;
        }
        if (geplofd()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            return;
        }
        if (niesT > 0) {
            niesT--;
            getNavigation().stop();
        }
        if (verkleedT > 0 && --verkleedT == 0) {
            zet(STAAT);
            entityData.set(KLEED, Math.max(OMA, kleed()));
            rustT = 30;
        }
        if (dutT > 0) {
            getNavigation().stop();
            if (tickCount % 12 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() + 0.3, getZ(), 1, 0.3, 0.2, 0.3, 0.01);
            }
            if (--dutT == 0) {
                wakkerGeschrokken(sl);
            }
        }
        if (tickCount % 10 == 0 && !inKluwen.isEmpty()) {   // (loose again: the ball goes)
            for (Z3Doel d : doelen(Z9BazenRegistry.KLUWEN.get())) {
                UUID wie = inKluwen.get(d.getUUID());
                if (wie == null || !(sl.getEntity(wie) instanceof ServerPlayer p) || !Z3Vast.vast(p)) {
                    inKluwen.remove(d.getUUID());
                    doelWeg(d);
                }
            }
        }
        if (!wakker() && tickCount % 60 == 0 && ++zinT % 4 == 0) {
            for (ServerPlayer p : sl.players()) {
                if (p.distanceToSqr(this) < 64) {
                    p.sendOverlayMessage(Component.translatable(key("wolf.tik")).withStyle(ChatFormatting.GOLD));
                }
            }
        }
    }

    /** The field stayed empty: he goes looking for another roof (a fresh one sits down there). */
    @Override
    protected void zLeeg() {
        if (wakker()) {
            praat("wolf.weg");
        }
        super.zLeeg();
    }

    // ---- cheered up -----------------------------------------------------------------------------------------------------------------------

    @Override
    protected int plofDuur() {
        return 320;
    }

    @Override
    protected void opPlof() {
        losKluwens();
        dutT = 0;
        niesT = 0;
        verkleedT = 0;
        zakdoekT = 0;
        entityData.set(NIEST, false);
        entityData.set(KLEED, SJAAL);
        zet(ZIT);
        super.opPlof();
        praat("wolf.blij.1");
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 20f, 1.9f);
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 60, () -> {
                if (!isRemoved()) {
                    praat("wolf.blij.2");
                }
            });
        }
    }

    /** Zakdoek Maat Wolf: the action of slice spullen (by post, once per account; nothing without that slice). */
    @Override
    protected void opgevrolijkt(ServerPlayer p) {
        var sier = nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor.ACTIES.get("z9_sier");
        if (sier != null) {
            sier.accept(p, "zakdoek");
        }
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        zegAlle(key("wolf.klaar"), ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel) {
            losKluwens();
        }
        super.remove(reason);
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk"), zit = RawAnimation.begin().thenLoop("zit"),
                slaap = RawAnimation.begin().thenLoop("slaap"), tevreden = RawAnimation.begin().thenLoop("blij");
        controllers.add(new AnimationController<GroteBozeWolf>("beweeg", 6, state -> state.setAndContinue(switch (houding()) {
            case WACHT -> zit;
            case DUT -> slaap;
            case ZIT -> tevreden;
            default -> state.isMoving() ? walk : idle;
        })));
        AnimationController<GroteBozeWolf> actie = new AnimationController<>("actie", 3, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }
}
