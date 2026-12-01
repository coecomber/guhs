package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims;
import nl.juiced.guhs.feature.vadsrijk.vfx.BaasVfx;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;

/**
 * Z8-RAID: the base of the bosses (De Grote Stempel, Sergeant Streng, Brie) and the Das-knechten of De Rijdende Burcht, on the zone-3
 * engine ({@link Z3Baas}) with the raid rules of zones 6 and 7: scaling from {@link Z8Schaal} with the group at the start (1-10), only
 * members of the raid group in this stop's arena fight ({@link Z8Raid#doetMee}), interruptible casts ({@link #giet}), cheered up at the
 * end (confetti, hearts; never a defeat), chests from {@link Z8RaidLoot}. No minimum level: LevelKloof makes it hard for who is far below 80.
 */
public abstract class Z8RaidBaas extends Z3Baas {
    public static final int LEVEL = 80;
    public static final int GOUD = 0xF2C25A, WIT = 0xF6F2E6, BLIK = 0xB4BCC8, LINT = 0xD63C46;
    /** Gametests: a fixed group size (0 = the raid's). */
    public int testN;
    private int geschaaldN = -1;
    @Nullable
    private Runnable gietKlaar, gietBreuk;
    private int gietT, gietDuur;
    private double gietSchade, gietNodig;
    public int onderbroken;

    protected Z8RaidBaas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** The stop (4-6; a knecht: any). */
    public abstract int halte();

    protected abstract double basisHp();

    protected abstract double basisKlap();

    public boolean echteBaas() {
        return true;
    }

    public int n() {
        return testN > 0 ? Z8Schaal.n(testN) : Z8Raid.n();
    }

    public int m() {
        return Z8Schaal.mech(n());
    }

    @Override
    public String titelKey() {
        return "vadsrijk.z8raid." + baasId();
    }

    @Override
    protected double hp(int level) {
        return basisHp() * (1 + 0.02 * (level - LEVEL));
    }

    @Override
    protected double klap(int level) {
        return basisKlap() * (1 + 0.02 * (level - LEVEL)) * Z8Schaal.schadeFactor(n());
    }

    @Override
    public int xp() {
        if (!echteBaas()) {
            return 0;
        }
        // the balance of 1.11.1: the end boss half a level (also later), the others a quarter (later a fifth)
        int l = Math.max(1, Math.min(Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(Levels.beloningXp(l) * (raidEindbaas() ? EERSTE_DEEL : 0.25)));
    }

    protected boolean raidEindbaas() {
        return false;
    }

    @Override
    protected double herhaalDeel() {
        return raidEindbaas() ? EERSTE_DEEL : HERHAAL_RAID;
    }

    @Override
    public Element standaardElement() {
        return Element.GEEN;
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
    public void schaal(int spelers) {
        int nu = n();
        if (nu == geschaaldN || geplofd()) {
            return;
        }
        geschaaldN = nu;
        zetMaxVads(vadsOp(mobLevel()) * hpFactor(nu), true);
    }

    protected double hpFactor(int n) {
        return Z8Schaal.factor(n);
    }

    @Override
    public int losseStraal() {
        return 0;
    }

    @Override
    public double zStraal() {
        return Z8RaidPlekken.STRAAL;
    }

    @Override
    public boolean zDoetMee(Player p) {
        if (p.isSpectator() || !p.isAlive()) {
            return false;
        }
        if (testN > 0) {
            Vec3 m = zMidden();
            double dx = p.getX() - m.x, dz = p.getZ() - m.z;
            return dx * dx + dz * dz <= 24 * 24 && Math.abs(p.getY() - m.y) < 10;
        }
        return p instanceof ServerPlayer sp && Z8Raid.doetMee(sp, halte());
    }

    @Override
    public boolean inGevecht(Player p) {
        return zDoetMee(p);
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return testN > 0 || ((Z8Raid.inGroep(p) || p.isCreative()) && Z8RaidPlekken.inArena(halte(), p.getX(), p.getY(), p.getZ()));
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        Tips.toon(p, "vadsrijk.z8raid.tip." + baasId());
    }

    @Override
    protected int enrageTicks() {
        return (int) (20 * 60 * 8 * Z8Schaal.enrageFactor(n()));
    }

    public int enrageSeconden() {
        return enrageTijd() / 20;
    }

    @Override
    public int baasZone() {
        return 8;
    }

    /** Extra bars in the raid HUD: {lang key, fraction 0..1, done?}. */
    public List<Object[]> hudExtra() {
        return List.of();
    }

    @Override
    protected void enrage(ServerLevel sl) {
        kaart("vadsrijk.z8raid.enrage", ROOD);
        zegGroep("vadsrijk.z8raid." + baasId() + ".zeg.enrage");
    }

    @Nullable
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return echteBaas() ? Z8RaidMuziek.id(baasId(), fase()) : null;
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        // (the end boss: the clear chest comes from Z8Raid.klaar)
        return echteBaas() && !raidEindbaas() ? Z8RaidLoot.baasKist(baasId(), p, getRandom()) : new LootTabel.Resultaat(List.of(), 0);
    }

    @Override
    protected void beloon(ServerLevel sl, Set<ServerPlayer> helpers) {
        if (echteBaas()) {
            super.beloon(sl, helpers);
        }
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd() && echteBaas() && testN == 0 && level() instanceof ServerLevel sl) {
            Z8Raid.baasVerslagen(sl, this);
        }
    }

    /** Cheered up: confetti, hearts, a happy trumpet. */
    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 v = position().add(0, getBbHeight() / 2, 0);
        double r = Math.max(1.0, getBbWidth());
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v, (int) (24 * r), 0xFFD86A, r * 0.7, 0.15);
        Vfx.deeltjes(sl, Deeltje.ROOK, v, (int) (10 * r), WIT, r * 0.6, 0.06);
        Vfx.deeltjes(sl, Deeltje.HART, v.add(0, r * 0.5, 0), 6, 0xFF6AB0, r * 0.4, 0.05);
        Vfx.flits(sl, v, r * 1.2, 0xFFF4D0);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1f, 1.4f);
    }

    // ---- interruptible casts -------------------------------------------------------------------------------------------------

    public void giet(String naam, int ticks, double breek, Runnable klaar, @Nullable Runnable bijBreuk) {
        gietT = 0;
        gietDuur = Math.max(10, ticks);
        gietSchade = 0;
        gietNodig = Math.max(1, maxVadsZonderZone() * breek);
        gietKlaar = klaar;
        gietBreuk = bijBreuk;
        Vfx.cast(this, "vadsrijk.z8raid.cast." + naam, gietDuur, true);
        BaasVfx.windup(this, gietDuur);
        getNavigation().stop();
    }

    public boolean giet() {
        return gietKlaar != null;
    }

    @Override
    public void krijgSchade(double n, @Nullable LivingEntity bron) {
        double voor = vads();
        super.krijgSchade(n, bron);
        double echt = voor - vads();
        if (gietKlaar != null && echt > 0) {
            gietSchade += echt;
            Vfx.castBreuk(this, (float) Math.min(1, gietSchade / gietNodig));
            if (gietSchade >= gietNodig) {
                Runnable b = gietBreuk;
                gietKlaar = null;
                gietBreuk = null;
                onderbroken++;
                Vfx.castStop(this, true);
                Statussen.geef(this, Status.VERDOOFD, 40, 1, null);
                if (level() instanceof ServerLevel sl) {
                    Vfx.deeltjes(sl, Deeltje.STER, position().add(0, getBbHeight() + 0.3, 0), 12, GOUD, 0.6, 0.05);
                }
                zeg("vadsrijk.z8raid.onderbroken", ChatFormatting.GOLD);
                if (b != null) {
                    b.run();
                }
            }
        }
    }

    protected boolean gietTick() {
        if (gietKlaar == null) {
            return false;
        }
        if (++gietT >= gietDuur) {
            Runnable k = gietKlaar;
            gietKlaar = null;
            gietBreuk = null;
            Vfx.castStop(this, false);
            k.run();
            return false;
        }
        return true;
    }

    @Override
    protected boolean bezig() {
        return giet();
    }

    public void zegGroep(String key, Object... args) {
        spreek(key, args);
    }

    public void kaartAlle(String key, int kleur) {
        kaart(key, kleur);
    }

    public static void meld(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendOverlayMessage(Component.translatable(key, args).withStyle(kleur));
    }

    /** A few Das-knechten round this boss. */
    protected void roepKnechten(ServerLevel sl, int n) {
        for (int i = 0; i < n; i++) {
            double a = getRandom().nextDouble() * Math.PI * 2;
            Vec3 v = zMidden().add(Math.cos(a) * 12, 0, Math.sin(a) * 12);
            BurchtKnecht k = BurchtKnecht.zet(sl, v, halte(), testN);
            if (k != null) {
                k.testFilter = testFilter;
            }
        }
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk");
        controllers.add(new AnimationController<>("beweeg", 4, state -> state.setAndContinue(state.isMoving() ? walk : idle)));
        AnimationController<Z8RaidBaas> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        BaasAnims.controllers(controllers);
    }

    public void anim(String a) {
        speel(a);
    }
}
