package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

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
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;

/**
 * Zone 11 raid: the base of the bosses of Het Hof van Nooitgenoeg (Kamerheer Camembert, Sleutelmeester Mascarpone, Opper-Grijper Pecorino) and
 * the Grijpers, on the zone-3 engine ({@link Z3Baas}) with the raid rules of zones 6-10: scaling from {@link Z11Schaal} with the group at the
 * start (1-10), only members of the raid group in this stop's rooms fight ({@link Z11Raid#doetMee}), cheered up at the end (Mika's: they sit down,
 * melt or flee in a puff of smoke; never a defeat), chests from {@link Z11RaidLoot}. No minimum level: LevelKloof makes it hard for who is far
 * below 99.
 */
public abstract class Z11RaidBaas extends Z3Baas {
    public static final int LEVEL = 99;
    public static final int GRAUW = 0x9A9AA4, ROOM = 0xFFF4D8, ROZE_K = 0xFF9AC8, GOUD = 0xF2C25A;
    /** Gametests: a fixed group size (0 = the raid's). */
    public int testN;
    private int geschaaldN = -1;

    protected Z11RaidBaas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** The stop (2-4; a Grijper: any). */
    public abstract int halte();

    protected abstract double basisHp();

    protected abstract double basisKlap();

    public boolean echteBaas() {
        return true;
    }

    public int n() {
        return testN > 0 ? Z11Schaal.n(testN) : Z11Raid.n();
    }

    public int m() {
        return Z11Schaal.mech(n());
    }

    public boolean solo() {
        return Z11Schaal.solo(n());
    }

    @Override
    public String titelKey() {
        return "vadsrijk.zone11raid." + baasId();
    }

    @Override
    protected double hp(int level) {
        return basisHp() * (1 + 0.02 * (level - LEVEL));
    }

    @Override
    protected double klap(int level) {
        return basisKlap() * (1 + 0.02 * (level - LEVEL)) * Z11Schaal.schadeFactor(n());
    }

    @Override
    public int xp() {
        if (!echteBaas()) {
            return 0;
        }
        // as zone 8: the end boss half a level (also later), the others a quarter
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
        return Z11Schaal.factor(n);
    }

    @Override
    public int losseStraal() {
        return 0;
    }

    @Override
    public double zStraal() {
        return 30;
    }

    @Override
    public boolean zDoetMee(Player p) {
        if (p.isSpectator() || !p.isAlive()) {
            return false;
        }
        if (testN > 0) {
            Vec3 m = zMidden();
            double dx = p.getX() - m.x, dz = p.getZ() - m.z;
            return dx * dx + dz * dz <= 34 * 34 && Math.abs(p.getY() - m.y) < 16;
        }
        return p instanceof ServerPlayer sp && Z11Raid.doetMee(sp, halte());
    }

    @Override
    public boolean inGevecht(Player p) {
        return zDoetMee(p);
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return testN > 0 || ((Z11Raid.inGroep(p) || p.isCreative()) && Z11RaidPlekken.inArena(halte(), p.getX(), p.getY(), p.getZ()));
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        Tips.toon(p, "vadsrijk.zone11raid.tip." + baasId());
    }

    @Override
    protected int enrageTicks() {
        return (int) (20 * 60 * 9 * (solo() ? 1.25 : 1.0));
    }

    public int enrageSeconden() {
        return enrageTijd() / 20;
    }

    @Override
    public int baasZone() {
        return 11;
    }

    /** Extra bars in the raid HUD: {lang key, fraction 0..1, done?}. */
    public List<Object[]> hudExtra() {
        return List.of();
    }

    @Override
    protected void enrage(ServerLevel sl) {
        kaart("vadsrijk.zone11raid.enrage", ROOD);
    }

    @Nullable
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return echteBaas() ? Z11RaidMuziek.id(baasId(), fase()) : null;
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        // (the end boss: the clear chest comes from Z11Raid.klaar)
        return echteBaas() && !raidEindbaas() ? Z11RaidLoot.baasKist(baasId(), p, getRandom()) : new LootTabel.Resultaat(List.of(), 0);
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
            Z11Raid.baasVerslagen(sl, this);
        }
    }

    /** Cheered up: confetti, hearts, a soft "pfoef" (the bosses of the court sit down or melt; a Grijper flees in smoke). */
    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (!echteBaas()) {
            rook(sl, position(), getBbWidth());
            return;
        }
        Vec3 v = position().add(0, getBbHeight() / 2, 0);
        double r = Math.max(1.0, getBbWidth());
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v, (int) (24 * r), 0xFFD86A, r * 0.7, 0.15);
        Vfx.deeltjes(sl, Deeltje.HART, v.add(0, r * 0.5, 0), 6, 0xFF6AB0, r * 0.4, 0.05);
        Vfx.flits(sl, v, r * 1.2, 0xFFF4D0);
        sl.playSound(null, blockPosition(), SoundEvents.WOOL_FALL, SoundSource.NEUTRAL, 2f, 0.6f);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1f, 1.2f);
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

    /** A few Grijpers on foot from these doors (they help their master; no xp, no loot). */
    protected void roepGrijpers(ServerLevel sl, int n, List<Vec3> deuren) {
        for (int i = 0; i < n; i++) {
            Vec3 v = deuren.isEmpty() ? zMidden().add(Math.cos(i) * 10, 0, Math.sin(i) * 10) : deuren.get((i + getRandom().nextInt(deuren.size())) % deuren.size());
            Grijper k = Grijper.loop(sl, v, halte(), testN);
            if (k != null) {
                k.testFilter = testFilter;
            }
        }
    }

    public void anim(String a) {
        speel(a);
    }

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk"), zit = RawAnimation.begin().thenLoop("zit");
        controllers.add(new AnimationController<>("beweeg", 4, state -> state.setAndContinue(geplofd() && echteBaas() ? zit : state.isMoving() ? walk : idle)));
        AnimationController<Z11RaidBaas> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
        for (String a : actieAnimaties()) {
            actie.triggerableAnim(a, RawAnimation.begin().thenPlay(a));
        }
        controllers.add(actie);
        BaasAnims.controllers(controllers);
    }
}
