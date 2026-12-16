package nl.juiced.guhs.feature.guhscape.baas;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.geckolib.animation.RawAnimation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein;

/**
 * Mosmoeke (the user's model and notitie.md, gevechtsdata.json): a moss giantess who has kept a forgotten greenhouse for a hundred
 * years, in De Overwoekerde Kas. 3 x 3, cb 120, 300 Levenspunten, an attack every 6 ticks.
 * <ul>
 *   <li><b>Staf</b> ({@code aanval_melee}, crush, max 16, hits at +2) when you stand next to her; <b>magie</b> ({@code aanval_magie},
 *   max 10: the green knob swells, lets go at +2, hits at +3) from afar, and now and then next to her too. The protection prayers
 *   work.</li>
 *   <li><b>Stekjes</b>: once she lost 25 % (below 75 %), every attack of hers and every hit on her has a 1 in 5 chance that she calls
 *   3 {@link Stekje}s ({@code roep_stekjes}: the staff into the ground, they grow out of it at +3). One group at a time, then about 20
 *   ticks rest. While any Stekje lives she is <b>beschermd</b> (that loop): your hits do nothing. Prune them with a pruning shear or
 *   an axe ("Snoeien", or hit them with an axe).</li>
 * </ul>
 */
public class Mosmoeke extends GsBaas {
    public static final int LEVEL = 120, HP = 300, SNELHEID = 6, MAX_STAF = 16, MAX_MAGIE = 10, STEKJES = 3, KANS = 5, RUST = 20;
    public static final int BESCHERMD = 1;
    /** Game tests: the dice for the Stekjes (true = always, false = never), null = 1 in 5. */
    public static Boolean roepTest = null;

    public final List<Stekje> stekjes = new ArrayList<>();
    /**
     * Golf 4 samenvoeg: every Stekje she grew that still exists. A cut-off one goes {@link #STEKJE_WEG} server ticks after its
     * {@code gesnoeid}; all of them go when she dies or is gone (they were left standing as a green ball before).
     */
    private final List<Stekje> alleStekjes = new ArrayList<>();
    static final int STEKJE_WEG = 40;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            ruimStekjes(false);
        }
    }

    @Override
    public void remove(RemovalReason reden) {
        ruimStekjes(true);
        super.remove(reden);
    }

    private void ruimStekjes(boolean alles) {
        long nu = level().getGameTime();
        for (java.util.Iterator<Stekje> it = alleStekjes.iterator(); it.hasNext();) {
            Stekje s = it.next();
            boolean gevallen = !s.gsBrein().levend() || s.gsHp() <= 0;
            if (gevallen && s.doodOp < 0) {
                s.doodOp = nu;
            }
            if (s.isRemoved() || alles || dood || isRemoved() || gevallen && nu - s.doodOp >= STEKJE_WEG) {
                if (!s.isRemoved()) {
                    s.discard();
                }
                it.remove();
            }
        }
    }
    private long roepTot = -1, rustTot = -1;
    private boolean roepGevraagd;

    public Mosmoeke(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "mosmoeke";
    }

    @Override
    public int maat() {
        return 3;
    }

    @Override
    public int basisHp() {
        return HP;
    }

    @Override
    protected GsMonsterStats stats(int maxHp) {
        return new GsMonsterStats("entity.guhs.gs_mosmoeke", LEVEL, maxHp, 100, 100, 100, 1, 110, 40, 40, 40, 40, 60);
    }

    @Override
    protected String introAnim() {
        return null;
    }

    @Override
    protected int introTicks() {
        return 2;
    }

    @Override
    protected void wordtWakker(ServerLevel level, long nu) {
        geluid(level, SoundEvents.AZALEA_PLACE, 1.4f, 0.6f);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "aanval_magie", "roep_stekjes"};
    }

    private static final RawAnimation BESCHERMD_LOOP = RawAnimation.begin().thenLoop("beschermd");

    @Override
    protected RawAnimation basisAnim(int h) {
        return h == BESCHERMD ? BESCHERMD_LOOP : null;
    }

    @Override
    protected void opReset(ServerLevel level) {
        roepTot = rustTot = -1;
        roepGevraagd = false;
    }

    @Override
    protected void ruimOp(ServerLevel level) {
        super.ruimOp(level);
        for (Stekje s : stekjes) {
            s.discard();
        }
        stekjes.clear();
    }

    /** Are there living Stekjes (she cannot be hurt)? */
    public boolean beschermd() {
        stekjes.removeIf(s -> s.isRemoved());
        for (Stekje s : stekjes) {
            if (s.gsBrein().levend()) {
                return true;
            }
        }
        return roepTot >= 0;
    }

    @Override
    public String status() {
        return beschermd() ? "beschermd" : "";
    }

    /** May a 1-in-5 call the Stekjes now (below 75 %, none alive, rested)? */
    private boolean magRoepen(long nu) {
        return procent() < 75 && !beschermd() && nu >= rustTot && !dood;
    }

    private boolean dobbel() {
        return roepTest != null ? roepTest : getRandom().nextInt(KANS) == 0;
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        // her helpers think (the monster framework, ticked here)
        boolean hadStekjes = !stekjes.isEmpty();
        for (Stekje s : new ArrayList<>(stekjes)) {
            GsMonsterBrein b = s.gsBrein();
            if (b.levend()) {
                b.tick(level, nu);
            }
        }
        if (roepTot >= 0 && nu >= roepTot) {
            roepTot = -1;
            groei(level, inKamer);
        }
        boolean beschermd = beschermd();
        zetHouding(beschermd ? BESCHERMD : NORMAAL);
        if (hadStekjes && !beschermd && !stekjes.isEmpty()) {
            stekjes.clear();
            rustTot = nu + RUST;
            zeg(inKamer, "gui.guhs.guhscape.baas.mosmoeke.kwetsbaar");
        }
        if (roepGevraagd) {
            roepGevraagd = false;
            if (magRoepen(nu) && aanloop == null) {
                roep(level, nu);
                return;
            }
        }
        if (aanloop != null) {
            if ("magie".equals(aanloop) && nu - aanloopStart == 2) {
                los(level);
            }
            if (nu >= aanloopRaak) {
                aanloop = null;
            }
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        boolean naast = naast(pt);
        if (onder(pt)) {
            jaag(1, pt);
        }
        if (nu < volgende) {
            return;
        }
        if (magRoepen(nu) && dobbel()) {
            roep(level, nu);
            return;
        }
        String s = dwing != null ? dwing : naast && getRandom().nextInt(3) != 0 ? "staf" : "magie";
        dwing = null;
        if ("roep".equals(s)) {
            roep(level, nu);
            return;
        }
        if ("staf".equals(s) && !naast) {
            s = "magie";
        }
        if ("magie".equals(s) && afstand(pt) > 10) {
            jaag(1, pt);
            return;
        }
        if ("staf".equals(s)) {
            begin("staf", "aanval_melee", doel, nu, 2, SNELHEID);
            plan(doel, nu + 2, MAX_STAF, GsAanvalType.PLET);
            geluid(level, SoundEvents.WOOD_HIT, 1.2f, 0.6f);
        } else {
            begin("magie", "aanval_magie", doel, nu, 3, SNELHEID);
            geluid(level, SoundEvents.EVOKER_PREPARE_ATTACK, 1.0f, 1.2f);
            knop(level, 10);
        }
    }

    /** The green knob of her staff (where the magic comes from). */
    private Vec3 knopPlek() {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.4)).add(Vec3.directionFromRotation(0, getYRot() + 90).scale(-1.0)).add(0, 2.8, 0);
    }

    private void knop(ServerLevel level, int n) {
        Vec3 k = knopPlek();
        deeltjes(level, ParticleTypes.HAPPY_VILLAGER, k.x, k.y, k.z, n, 0.3);
        deeltjes(level, ParticleTypes.SPORE_BLOSSOM_AIR, k.x, k.y, k.z, n / 2, 0.3);
    }

    private void los(ServerLevel level) {
        ServerPlayer p = speler(level, aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile)) {
            return;
        }
        plan(p, aanloopRaak, MAX_MAGIE, GsAanvalType.MAGIE);
        boog(level, ParticleTypes.HAPPY_VILLAGER, knopPlek(), p.position().add(0, 0.8, 0), 0.8, 14);
        geluid(level, SoundEvents.EVOKER_CAST_SPELL, 1.0f, 1.0f);
    }

    /** {@code roep_stekjes}: the staff into the ground; they grow at +3. */
    private void roep(ServerLevel level, long nu) {
        aanloop = null;
        roepTot = nu + 3;
        volgende = Math.max(volgende, nu + 4);
        triggerAnim("actie", "roep_stekjes");
        geluid(level, SoundEvents.ROOTED_DIRT_BREAK, 1.4f, 0.6f);
        knop(level, 16);
    }

    /** Three Stekjes grow out of the ground around her (each goes for a guh). */
    private void groei(ServerLevel level, List<ServerPlayer> inKamer) {
        if (arena == null) {
            return;
        }
        List<BlockPos> plekken = new ArrayList<>();
        for (BlockPos t : arena.vloerTegels()) {
            int af = afstand(t);
            if (af >= 1 && af <= 3) {
                boolean bezet = false;
                for (ServerPlayer p : inKamer) {
                    bezet |= GsTick.loper(p).tile.equals(t);
                }
                if (!bezet) {
                    plekken.add(t);
                }
            }
        }
        for (int i = 0; i < STEKJES && !plekken.isEmpty(); i++) {
            BlockPos t = plekken.remove(getRandom().nextInt(plekken.size()));
            Stekje s = maakStekje(level, t);
            if (s != null) {
                if (!inKamer.isEmpty()) {
                    s.gsBrein().geraakt(inKamer.get(i % inKamer.size()), 0);   // (each one goes for a guh)
                }
                stekjes.add(s);
                alleStekjes.add(s);
            }
        }
        zeg(inKamer, "gui.guhs.guhscape.baas.mosmoeke.stekjes");
    }

    @Nullable
    private Stekje maakStekje(ServerLevel level, BlockPos t) {
        Stekje s = BaasFeature.STEKJE.get().create(level, EntitySpawnReason.EVENT);
        if (s == null) {
            return null;
        }
        Vec3 p = GsBeweging.stand(level, t);
        s.snapTo(p.x, p.y, p.z, getRandom().nextFloat() * 360f, 0f);
        GsMonsterBrein b = s.gsBrein();
        b.thuis = arena != null ? arena.midden() : t;
        b.straal = 6;
        b.spawnId = "baas_stekje";
        level.addFreshEntity(s);
        b.zetOp(t);
        level.sendParticles(ParticleTypes.COMPOSTER, p.x, p.y + 0.2, p.z, 10, 0.3, 0.1, 0.3, 0.02);
        return s;
    }

    // ---- hit while protected ----------------------------------------------------------------------------------------------------

    @Override
    public int gsDemp(int s) {
        return beschermd() ? 0 : s;
    }

    @Override
    public void gsZetHp(int nieuw) {
        if (beschermd() && nieuw < hp) {
            return;   // (protected: nothing comes through)
        }
        super.gsZetHp(nieuw);
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int s) {
        if (beschermd()) {
            GsBericht.stuur(door, "gui.guhs.guhscape.baas.mosmoeke.beschermd");
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.COMPOSTER, getX(), getY() + 1.5, getZ(), 8, 0.8, 0.6, 0.8, 0.02);
            }
            schade.merge(door.getUUID(), 0, Integer::sum);
            return;
        }
        super.gsGeraakt(door, s);
        if (magRoepen(nuTick) && dobbel()) {
            roepGevraagd = true;   // (a hit may call them too; she does it in her own tick)
        }
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (roepTot >= 0) {
            return new Voorspel((int) Math.max(0, roepTot - nu), "stekjes", ORANJE);
        }
        if (aanloop != null) {
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, "magie".equals(aanloop) ? GROEN : ROOD);
        }
        return new Voorspel((int) Math.max(0, volgende - nu), "rust", GRIJS);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        if (t.type() == GsAanvalType.MAGIE) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 0.6, p.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
        }
    }

    @Override
    protected void sterf() {
        super.sterf();
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.AZALEA_LEAVES_BREAK, 1.4f, 0.5f);
        }
    }
}
