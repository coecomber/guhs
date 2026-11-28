package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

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
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims;
import nl.juiced.guhs.feature.vadsrijk.vfx.BaasVfx;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;

/**
 * Z7-RAID: the base of the three Wijstoren bosses and their adds (posters, Dempertjes), on the zone-3 engine ({@link Z3Baas}) with
 * the raid rules of zone 6 (Z6RaidBaas) and the SILENCE of this raid:
 * <ul>
 *   <li><b>Scaling</b> from {@link Z7Schaal} with the group size at the start (1-10), never with who stands in the arena;</li>
 *   <li><b>Who fights</b>: only members of the raid group in this floor's arena ({@link Z7Raid#doetMee});</li>
 *   <li><b>No names, no sounds</b>: the interruptible casts ({@link #giet}) show a bar without a name ("• • •"); the attacks are
 *       told by the wall lamps ({@link #licht}, {@link #sector}) and the posters ({@link #regel}); the client mutes the world while
 *       you fight (Z7RaidClient);</li>
 *   <li>cheered up at the end (confetti, pink steam, never a death), chests from {@link Z7RaidLoot}.</li>
 * </ul>
 */
public abstract class Z7RaidBaas extends Z3Baas {
    public static final int LEVEL = 70;
    public static final int KOPER = 0xE08A4A, MESSING = 0xF2C25A, STOOM = 0xFF9AD8, GRAUW = 0x9A9AA6, STIL = 0x6A6A80;
    /** Gametests: a fixed group size (0 = the raid's). */
    public int testN;
    private int geschaaldN = -1;
    @Nullable
    private Runnable gietKlaar, gietBreuk;
    private int gietT, gietDuur;
    private double gietSchade, gietNodig;
    public int onderbroken;

    protected Z7RaidBaas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** The floor (1-3). */
    public abstract int verdieping();

    protected abstract double basisHp();

    protected abstract double basisKlap();

    public boolean echteBaas() {
        return true;
    }

    public int n() {
        return testN > 0 ? Z7Schaal.n(testN) : Z7Raid.n();
    }

    public int m() {
        return Z7Schaal.mech(n());
    }

    @Override
    public String titelKey() {
        return "vadsrijk.z7raid." + baasId();
    }

    @Override
    protected double hp(int level) {
        return basisHp() * (1 + 0.02 * (level - LEVEL));
    }

    @Override
    protected double klap(int level) {
        return basisKlap() * (1 + 0.02 * (level - LEVEL)) * Z7Schaal.schadeFactor(n());
    }

    @Override
    public int xp() {
        if (!echteBaas()) {
            return 0;
        }
        // 1.11 (user 2026-11-28): the end boss weighs most (half a level, later a quarter), the others a quarter (later a tenth)
        int l = Math.max(1, Math.min(nl.juiced.guhs.feature.vadsrijk.kern.Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(nl.juiced.guhs.feature.vadsrijk.kern.Levels.beloningXp(l) * (raidEindbaas() ? EERSTE_DEEL : 0.25)));
    }

    /** The raid's last boss. */
    protected boolean raidEindbaas() {
        return baasId().equals("wijsneus");
    }

    @Override
    protected double herhaalDeel() {
        return raidEindbaas() ? HERHAAL_ZWAAR : HERHAAL_DEEL;
    }

    @Override
    public Element standaardElement() {
        return Element.ROZE;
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

    /** The HP factor for this many players (adds override it). */
    protected double hpFactor(int n) {
        return Z7Schaal.factor(n);
    }

    @Override
    public int losseStraal() {
        return 0;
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
        return p instanceof ServerPlayer sp && Z7Raid.doetMee(sp, verdieping());
    }

    @Override
    public boolean inGevecht(Player p) {
        return zDoetMee(p);
    }

    @Override
    public boolean magIntro(ServerPlayer p) {
        return testN > 0 || Z7Raid.inGroep(p) || p.isCreative();
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        Tips.toon(p, "vadsrijk.z7raid.tip." + baasId());
    }

    @Override
    protected int enrageTicks() {
        return (int) (20 * 60 * 8 * Z7Schaal.enrageFactor(n()));
    }

    public int enrageSeconden() {
        return enrageTijd() / 20;
    }

    @Override
    public int baasZone() {
        return 7;
    }

    /** Extra bars in the raid HUD: {lang key, fraction 0..1, done?}. */
    public List<Object[]> hudExtra() {
        return List.of();
    }

    @Override
    protected void enrage(ServerLevel sl) {
        kaart("vadsrijk.z7raid.enrage", ROOD);
        Z7RaidBouw.lampen(sl, verdieping(), true);
    }

    @Nullable
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return echteBaas() ? Z7RaidMuziek.id(baasId(), fase()) : null;
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return echteBaas() ? Z7RaidLoot.baasKist(baasId(), p, getRandom()) : new LootTabel.Resultaat(List.of(), 0);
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
        if (!was && geplofd() && echteBaas() && level() instanceof ServerLevel sl) {
            Z7RaidBouw.lampen(sl, verdieping(), true);
            Z7Raid.baasVerslagen(sl, this);
        }
    }

    /** Cheered up, never "dead": pink steam, confetti and hearts, a happy toot. */
    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 v = position().add(0, getBbHeight() / 2, 0);
        double r = Math.max(1.0, getBbWidth());
        Vfx.deeltjes(sl, Deeltje.ROOK, v, (int) (20 * r), STOOM, r * 0.7, 0.08);
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v, (int) (18 * r), 0xFF8AD0, r * 0.7, 0.15);
        Vfx.deeltjes(sl, Deeltje.HART, v.add(0, r * 0.5, 0), 6, 0xFF6AB0, r * 0.4, 0.05);
        Vfx.flits(sl, v, r * 1.2, 0xFFE0F0);
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.NEUTRAL, 1.5f, 1.6f);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1f, 1.5f);
    }

    // ---- the silence's language: lamps + posters ------------------------------------------------------------------------------

    /** All lamps of this floor on (true) or off. */
    public void licht(boolean aan) {
        if (level() instanceof ServerLevel sl && testN == 0) {
            Z7RaidBouw.lampen(sl, verdieping(), aan);
        }
    }

    /** Only the lamps on the side of this point light up ("it comes from there"). */
    public void sector(Vec3 naar, double breedte) {
        if (level() instanceof ServerLevel sl && testN == 0) {
            Vec3 m = zMidden();
            Z7RaidBouw.sector(sl, verdieping(), Math.atan2(naar.z - m.z, naar.x - m.x), breedte);
        }
    }

    /** Every poster of this floor shows rule {@code id} ({@code vadsrijk.z7raid.regel.<id>}); "rust" = the house rules. */
    public void regel(String id, int achtergrond) {
        if (!(level() instanceof ServerLevel sl) || testN > 0) {
            return;
        }
        if ("rust".equals(id)) {
            Z7RaidBouw.rustPosters(sl, verdieping());
            return;
        }
        Z7RaidBouw.posters(sl, verdieping(), Component.translatable("vadsrijk.z7raid.regel." + id).withStyle(s -> s.withBold(true).withColor(0x2A1A2A)),
                achtergrond);
        laatsteRegel = id;
    }

    /** Gametests: the last rule put on the posters. */
    public String laatsteRegel = "";

    // ---- interruptible casts (no name: the lamps blink) --------------------------------------------------------------------

    public void giet(int ticks, double breek, Runnable klaar, @Nullable Runnable bijBreuk) {
        gietT = 0;
        gietDuur = Math.max(10, ticks);
        gietSchade = 0;
        gietNodig = Math.max(1, maxVadsZonderZone() * breek);
        gietKlaar = klaar;
        gietBreuk = bijBreuk;
        Vfx.cast(this, "vadsrijk.z7raid.cast.stil", gietDuur, true);
        BaasVfx.windup(this, gietDuur);
        getNavigation().stop();
        regel("onderbreek", Z7RaidBouw.PAPIER_ROZE);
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
                nl.juiced.guhs.feature.vadsrijk.kern.Statussen.geef(this, nl.juiced.guhs.feature.vadsrijk.kern.Status.VERDOOFD, 40, 1, null);
                if (level() instanceof ServerLevel sl) {
                    Vfx.deeltjes(sl, Deeltje.STER, position().add(0, getBbHeight() + 0.3, 0), 12, MESSING, 0.6, 0.05);
                }
                licht(false);
                regel("rust", 0);
                zeg("vadsrijk.z7raid.onderbroken", ChatFormatting.LIGHT_PURPLE);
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
        if (++gietT % 8 == 0 && level() instanceof ServerLevel sl && testN == 0) {
            Z7RaidBouw.om(sl, verdieping(), (gietT / 8) % 2 == 0);   // blinking lamps = "stop him!"
        }
        if (gietT >= gietDuur) {
            Runnable k = gietKlaar;
            gietKlaar = null;
            gietBreuk = null;
            Vfx.castStop(this, false);
            licht(false);
            regel("rust", 0);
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

    // ---- GeckoLib -------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk");
        controllers.add(new AnimationController<>("beweeg", 4, state -> state.setAndContinue(state.isMoving() ? walk : idle)));
        AnimationController<Z7RaidBaas> actie = new AnimationController<>("actie", 2, state -> PlayState.STOP);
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
