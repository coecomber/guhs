package nl.juiced.guhs.feature.guhscape.mob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape: the brain of one monster, the same rules for all of them (MECHANIEK 6), worked off once per game tick in the NPC phase
 * ({@link GsMonsters#tick}). The entity (any vanilla look: a chicken, a wolf, a spider, a GeckoLib rat) only holds it and passes its
 * ticks on ({@link GsMonsterEntity}).
 * <ul>
 *   <li>It lives on the tile grid: one tile per game tick, walked smoothly over the 12 server ticks ({@link #serverTick}).</li>
 *   <li>Aggression (6.2): aggressive monsters pick a random eligible player within {@code jachtBereik}: not tolerant yet (10 minutes
 *   in one spot), combat level at most twice its own, not in combat with another monster (single combat).</li>
 *   <li>Chase with dumb walking (2.8), attack in reach when its timer allows; melee only straight next to the player, never
 *   diagonally; a monster standing on the player's tile steps aside first.</li>
 *   <li>Leash (6.3): more than {@code lijn} from its spawn (or the player more than lijn + 4) and it walks home, ignoring everybody
 *   for 10 ticks. No attack possible for 16 ticks: it gives up.</li>
 *   <li>Death (6.6): the vanilla tilt for 3 game ticks, then the drop on its tile for the player who did the most damage, the body is
 *   gone and its spawn waits {@code respawn} ticks.</li>
 * </ul>
 */
public final class GsMonsterBrein {
    /**
     * Golf 4 samenvoeg: a cage (a pit, a pen; x/z inclusive, feet y range). A monster whose home is in a cage never steps out of it
     * and only picks a fight with a guh standing inside it (a passer-by outside the fence is never hit). E.g. the Guhschool's Rattenkuil.
     */
    public record Kooi(int x1, int z1, int x2, int z2, int y1, int y2) {
        public boolean in(BlockPos p) {
            return p.getX() >= x1 && p.getX() <= x2 && p.getZ() >= z1 && p.getZ() <= z2 && p.getY() >= y1 && p.getY() <= y2;
        }
    }

    /** The cages by name (whoever owns the place registers it; {@link #zetKooi}). */
    public static final Map<String, Kooi> KOOIEN = new java.util.concurrent.ConcurrentHashMap<>();

    public static void zetKooi(String naam, Kooi k) {
        KOOIEN.put(naam, k);
    }

    /** The cage this home lies in, or null. */
    @Nullable
    public static Kooi kooiVan(@Nullable BlockPos thuis) {
        if (thuis == null || KOOIEN.isEmpty()) {
            return null;
        }
        for (Kooi k : KOOIEN.values()) {
            if (k.in(thuis)) {
                return k;
            }
        }
        return null;
    }

    /** May a monster at home on {@code thuis} stand on {@code t} (no cage, or inside its cage)? */
    public static boolean magInKooi(@Nullable BlockPos thuis, BlockPos t) {
        Kooi k = kooiVan(thuis);
        return k == null || k.in(t);
    }

    /** A step from {@code hier} to {@code q} is fine for the cage (always when it stands outside it already: then it may walk back in). */
    private boolean kooiStap(BlockPos hier, BlockPos q) {
        Kooi k = kooiVan(thuis);
        return k == null || k.in(q) || !k.in(hier);
    }

    public static final int DOOD_SERVER_TICKS = 3 * GsTick.SERVER_TICKS;

    public final Mob mob;
    public final GsMonsterSoort soort;
    public int hp;
    /** Its spawn point ({@link GsMonsters}), the middle and how far it wanders. */
    public String spawnId = "";
    @Nullable
    public BlockPos thuis;
    public int straal;
    /**
     * Golf 4: where the body stands on its tile, in blocks toward +x / +z (0.5 for an even N x N monster: its tile is the one just
     * west / north of the middle of its square, see GsModelMonster#gsMeleePlek).
     */
    public double midden;

    @Nullable
    UUID doelwit;
    long aanvalKlaar, laatsteKans, terugTot;
    /** Frozen until this tick (it can still hit what is in reach). */
    public long bevrorenTot;
    /** Weakened (the curse Verzwakken: its Aanvallen -5 %) until this tick. */
    public long verzwaktTot;
    @Nullable
    BlockPos wandelDoel;
    /** Single combat: the last player that fought it and when. */
    @Nullable
    UUID laatsteSpeler;
    long laatsteGevecht = -100;
    final Map<UUID, Integer> schade = new HashMap<>();
    boolean dood, dropsGedaan;
    @Nullable
    UUID dropEigenaar;

    // the smooth walk
    @Nullable
    private BlockPos tile;
    private Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
    private int stapTicks;

    public GsMonsterBrein(Mob mob, GsMonsterSoort soort) {
        this.mob = mob;
        this.soort = soort;
        this.hp = soort.stats().maxHp();
        this.straal = soort.dwaalStraal();
    }

    public boolean levend() {
        return !dood && hp > 0 && mob.isAlive() && !mob.isRemoved();
    }

    // ---- the tile and the smooth walk -----------------------------------------------------------------------------------------

    public BlockPos tile() {
        if (tile == null) {
            BlockPos b = mob.blockPosition();
            BlockPos g = GsPad.grond(mob.level(), b.getX(), b.getY(), b.getZ());
            tile = g != null ? g : b;
            naar = stand(tile);
            van = naar;
        }
        return tile;
    }

    public void stapNaar(BlockPos t) {
        tile();
        van = mob.position();
        tile = t.immutable();
        naar = stand(t);
        stapTicks = GsTick.SERVER_TICKS;
        draai(naar.x - van.x, naar.z - van.z);
    }

    /** Put it on a tile at once (spawn, tests). */
    public void zetOp(BlockPos t) {
        tile = t.immutable();
        naar = stand(t);
        van = naar;
        stapTicks = 0;
        mob.setPos(naar.x, naar.y, naar.z);
    }

    private Vec3 stand(BlockPos t) {
        Vec3 v = GsBeweging.stand(mob.level(), t);
        return midden == 0 ? v : v.add(midden, 0, midden);
    }

    public void kijkNaar(Vec3 p) {
        draai(p.x - mob.getX(), p.z - mob.getZ());
    }

    private void draai(double dx, double dz) {
        if (dx * dx + dz * dz < 1e-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
    }

    /** Every server tick (from the entity's tick): the body follows the tile. */
    public void serverTick() {
        if (mob.level().isClientSide() || !mob.isAlive()) {
            return;
        }
        tile();
        Vec3 p;
        if (stapTicks > 0) {
            stapTicks--;
            p = van.lerp(naar, 1.0 - stapTicks / (double) GsTick.SERVER_TICKS);
        } else {
            p = naar;
        }
        mob.setPos(p.x, p.y, p.z);
        mob.setDeltaMovement(Vec3.ZERO);
    }

    // ---- one game tick --------------------------------------------------------------------------------------------------------

    public void tick(ServerLevel level, long nu) {
        if (!levend()) {
            return;
        }
        BlockPos hier = tile();
        if (thuis == null) {
            thuis = hier;
        }
        if (nu % 100 == 0 && hp < soort.stats().maxHp()) {
            hp++;
        }
        if (nu < bevrorenTot) {   // (bound by Kluwen: green threads around its feet)
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPORE_BLOSSOM_AIR, mob.getX(), mob.getY() + 0.2, mob.getZ(), 4, 0.3, 0.1, 0.3, 0);
        }
        ServerPlayer doel = geldigDoel(level);
        if (doel == null && soort.agressief() && nu >= terugTot) {
            doel = zoekDoel(level, nu);
            if (doel != null) {
                doelwit = doel.getUUID();
                laatsteKans = nu;
                aanvalKlaar = Math.max(aanvalKlaar, nu + 1);
            }
        }
        if (doel != null) {
            vecht(level, doel, hier, nu);
            return;
        }
        // home from a leash, or wandering (6.4)
        RandomSource r = mob.getRandom();
        if (wandelDoel == null && nu >= terugTot && r.nextInt(8) == 0 && thuis != null) {
            wandelDoel = new BlockPos(thuis.getX() + r.nextInt(straal * 2 + 1) - straal, hier.getY(), thuis.getZ() + r.nextInt(straal * 2 + 1) - straal);
        }
        if (wandelDoel != null && nu >= bevrorenTot) {
            boolean klaar = wandelDoel.getX() == hier.getX() && wandelDoel.getZ() == hier.getZ();
            if (klaar || !domStap(level, wandelDoel, nu >= terugTot && binnen(hier))) {
                wandelDoel = null;
            }
        }
    }

    private void vecht(ServerLevel level, ServerPlayer doel, BlockPos hier, long nu) {
        wandelDoel = null;
        BlockPos daar = GsTick.loper(doel).tile;
        Kooi kooi = kooiVan(thuis);
        if (kooi != null && !kooi.in(daar)) {   // (golf 4 samenvoeg: caged monsters only fight inside their cage)
            laatLos(nu, false);
            return;
        }
        int lijn = soort.leiband();
        if (thuis != null && (GsPad.afstand(hier, thuis) > lijn || GsPad.afstand(daar, thuis) > lijn + 4)) {
            laatLos(nu, true);
            return;
        }
        GsVechter v = (GsVechter) mob;
        boolean eronder = v.gsAfstand(daar, hier) == 0;   // (the player stands on (under) its body)
        List<GsMonsterSoort.Aanval> kan = eronder ? List.of() : inBereik(v, hier, daar);
        if (eronder && nu >= bevrorenTot) {
            stapOpzij(level, hier);
        } else if (kan.isEmpty() && nu >= bevrorenTot) {
            BlockPos naast = daar;
            if (v.gsGrootte() <= 1) {
                int best = Integer.MAX_VALUE;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos t = daar.relative(dir);
                    int af = GsPad.afstand(t, hier);
                    if (af < best) {
                        best = af;
                        naast = t;
                    }
                }
            }
            domStap(level, naast, false);
            BlockPos nieuw = tile();
            kan = v.gsAfstand(daar, nieuw) == 0 ? List.of() : inBereik(v, nieuw, daar);
        }
        if (!kan.isEmpty()) {
            laatsteKans = nu;
            kijkNaar(doel.position());
            if (nu >= aanvalKlaar) {
                valAan(level, doel, kan.size() == 1 ? kan.get(0) : kan.get(mob.getRandom().nextInt(kan.size())), nu);
            }
        } else if (nu - laatsteKans > 16) {
            laatLos(nu, false);
        }
    }

    /**
     * The attacks that reach the player on {@code daar} from {@code hier}: melee from a melee spot of its body (straight next to its
     * square, {@link GsVechter#gsMeleePlek}), the others within their reach of its nearest tile.
     */
    List<GsMonsterSoort.Aanval> inBereik(GsVechter v, BlockPos hier, BlockPos daar) {
        List<GsMonsterSoort.Aanval> uit = new ArrayList<>(2);
        for (GsMonsterSoort.Aanval a : soort.aanvallen()) {
            if (a.bereik() <= 1 ? v.gsMeleePlek(daar, hier) : v.gsAfstand(daar, hier) <= a.bereik()) {
                uit.add(a);
            }
        }
        return uit;
    }

    /**
     * Golf 4: one attack on this player now (its animation starts now). Melee with {@code raakTick} 0 lands at once (golf 3), with a
     * raakTick it lands that many game ticks later; a projectile is released at its raakTick and then flies (MECHANIEK 5.6). The roll
     * is made now, the protection prayer counts when it lands. Returns the rolled damage.
     */
    public int valAan(ServerLevel level, ServerPlayer doel, GsMonsterSoort.Aanval a, long nu) {
        aanvalKlaar = nu + a.snelheid();
        laatsteSpeler = doel.getUUID();
        laatsteGevecht = nu;
        if (mob instanceof GsMonsterEntity me) {
            me.gsAanvalStart(a);
        }
        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (a.projectiel()) {
            return GsMonsters.projectiel(mob, doel, a, nu);
        }
        if (a.raakTick() <= 0) {
            return GsSchade.npcValtAan(mob, stats(nu), doel, a.type(), a.maxHit());
        }
        int s = GsSchade.rol(stats(nu), doel, a.type(), a.maxHit());
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick.planNpcTreffer(nu + a.raakTick(), mob, doel, s, a.type());
        return s;
    }

    /** Its numbers now (weakened: Aanvallen, Boogschieten and Magie -5 %). */
    public nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats stats(long nu) {
        var s = soort.stats();
        if (nu >= verzwaktTot) {
            return s;
        }
        return new nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats(s.naamSleutel(), s.gevechtsLevel(), s.maxHp(), s.aanval() * 95 / 100, s.kracht(),
                s.verdediging(), s.boog() * 95 / 100, s.magie() * 95 / 100, s.verdSteek(), s.verdHak(), s.verdPlet(), s.verdBoog(), s.verdMagie());
    }

    /** Drops its target; {@code naarHuis}: the leash (walk home, ignore everybody for 10 ticks). */
    void laatLos(long nu, boolean naarHuis) {
        doelwit = null;
        if (naarHuis) {
            terugTot = nu + 10;
            wandelDoel = thuis;
        }
    }

    @Nullable
    private ServerPlayer geldigDoel(ServerLevel level) {
        if (doelwit == null) {
            return null;
        }
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(doelwit);
        if (p == null || p.level() != level || !GsKern.isInGuhscape(p) || GsGevecht.hp(p) <= 0
                || GsPad.afstand(GsTick.loper(p).tile, tile()) > 16) {
            doelwit = null;
            return null;
        }
        return p;
    }

    /** The hunt scan (6.2). */
    @Nullable
    private ServerPlayer zoekDoel(ServerLevel level, long nu) {
        BlockPos hier = tile();
        int bereik = Math.min(8, Math.max(1, soort.jachtBereik()));
        List<ServerPlayer> kandidaten = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (!GsKern.isInGuhscape(p) || p.isSpectator() || GsGevecht.hp(p) <= 0) {
                continue;
            }
            BlockPos daar = GsTick.loper(p).tile;
            if (GsPad.afstand(daar, hier) > bereik || (thuis != null && GsPad.afstand(daar, thuis) > soort.leiband())) {
                continue;
            }
            if (!magInKooi(thuis, daar)) {
                continue;   // (golf 4 samenvoeg: a caged monster never goes for a guh outside its cage)
            }
            int cb = GsSkills.gevechtsLevel(GsSkills.alle(p));
            if (!soort.altijdAgressief() && cb > 2 * soort.stats().gevechtsLevel()) {
                continue;
            }
            GsGevechtData d = GsGevechtData.van(p);
            if (!soort.altijdAgressief() && d.tolAnker != null && nu - d.tolSinds >= 1000) {
                continue;
            }
            if (d.gevechtTot > nu && d.laatsteVijand != mob.getId() && d.laatsteVijand >= 0) {
                continue;   // (single combat: already fighting something else)
            }
            kandidaten.add(p);
        }
        return kandidaten.isEmpty() ? null : kandidaten.get(mob.getRandom().nextInt(kandidaten.size()));
    }

    /** One dumb step toward a tile: diagonal, else along x, else along z (no path finding). False: no step possible. */
    boolean domStap(ServerLevel level, BlockPos doel, boolean binnenBlijven) {
        BlockPos hier = tile();
        int dx = Integer.signum(doel.getX() - hier.getX()), dz = Integer.signum(doel.getZ() - hier.getZ());
        int[][] pogingen = {{dx, dz}, {dx, 0}, {0, dz}};
        for (int[] pg : pogingen) {
            if (pg[0] == 0 && pg[1] == 0) {
                continue;
            }
            BlockPos q = GsPad.stap(level, hier, pg[0], pg[1]);
            if (q != null && (!binnenBlijven || binnen(q)) && kooiStap(hier, q) && !bezet(level, q)) {
                stapNaar(q);
                return true;
            }
        }
        return false;
    }

    private void stapOpzij(ServerLevel level, BlockPos hier) {
        List<Direction> r = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        java.util.Collections.shuffle(r, new java.util.Random(mob.getRandom().nextLong()));
        for (Direction d : r) {
            BlockPos q = GsPad.stap(level, hier, d.getStepX(), d.getStepZ());
            if (q != null && kooiStap(hier, q) && !bezet(level, q)) {
                stapNaar(q);
                return;
            }
        }
    }

    private boolean binnen(BlockPos q) {
        return thuis == null || (Math.abs(q.getX() - thuis.getX()) <= straal && Math.abs(q.getZ() - thuis.getZ()) <= straal);
    }

    /** Another monster already stands (or walks) there? */
    private boolean bezet(ServerLevel level, BlockPos q) {
        for (Entity o : level.getEntities(mob, new AABB(q).inflate(2), o -> o instanceof GsMonsterEntity)) {
            GsMonsterBrein b = ((GsMonsterEntity) o).gsBrein();
            if (b.levend() && b.tile().getX() == q.getX() && b.tile().getZ() == q.getZ()) {
                return true;
            }
        }
        return false;
    }

    // ---- being hit, dying -----------------------------------------------------------------------------------------------------

    /** Is somebody else fighting it (single combat, MECHANIEK 5.12)? */
    public boolean vechtMetAnder(ServerPlayer p, long nu) {
        if (laatsteSpeler == null || laatsteSpeler.equals(p.getUUID()) || nu - laatsteGevecht >= 8) {
            return false;
        }
        ServerPlayer ander = p.level().getServer().getPlayerList().getPlayer(laatsteSpeler);
        return ander != null && ander.level() == p.level();
    }

    /** A hit landed on it: kill credit, the red flash, it fights back if it had nobody. */
    public void geraakt(ServerPlayer door, int s) {
        long nu = GsTick.nu();
        schade.merge(door.getUUID(), s, Integer::sum);
        laatsteSpeler = door.getUUID();
        laatsteGevecht = nu;
        if (doelwit == null && hp > 0 && nu >= terugTot && (!(mob instanceof GsMonsterEntity me) || me.gsVechtTerug())) {
            doelwit = door.getUUID();
            laatsteKans = nu;
            aanvalKlaar = Math.max(aanvalKlaar, nu + 1);
        }
        if (s > 0 && hp > 0 && mob.level() instanceof ServerLevel sl) {
            mob.invulnerableTime = 0;
            mob.hurtServer(sl, sl.damageSources().generic(), 0.01f);   // (only the red flash and its sound)
            mob.setHealth(mob.getMaxHealth());
        }
    }

    /** 0 Levenspunten: the drop goes to whoever did the most damage. */
    public void dood(ServerPlayer doder) {
        if (dood) {
            return;
        }
        dood = true;
        hp = 0;
        doelwit = null;
        UUID beste = doder.getUUID();
        int meest = -1;
        for (Map.Entry<UUID, Integer> e : schade.entrySet()) {
            if (e.getValue() > meest) {
                meest = e.getValue();
                beste = e.getKey();
            }
        }
        dropEigenaar = beste;
        GsGevechtData d = GsGevechtData.van(doder);
        if (d.laatsteVijand == mob.getId()) {
            d.laatsteVijand = -1;
        }
        GsSpelerAanval.doelDood(doder, mob);
        nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld(doder, "dood." + soort.id());   // (golf 3 tutorial: listening hook)
        if (mob.level() instanceof ServerLevel sl) {
            mob.invulnerableTime = 0;
            mob.hurtServer(sl, sl.damageSources().generic(), Float.MAX_VALUE);   // (the vanilla tilt and death sound, no poof)
            if (!mob.isDeadOrDying()) {
                mob.setHealth(0f);
                mob.die(sl.damageSources().generic());
            }
        }
    }

    /** From the entity's tickDeath: after 3 game ticks the drop, then it is gone. */
    public void tickDood() {
        mob.deathTime++;
        if (mob.deathTime >= DOOD_SERVER_TICKS && mob.level() instanceof ServerLevel sl && !mob.isRemoved()) {
            if (!dropsGedaan) {
                dropsGedaan = true;
                drops(sl);
                GsMonsters.gestorven(spawnId, GsTick.nu() + soort.respawn());
            }
            mob.remove(Entity.RemovalReason.KILLED);
        }
    }

    private void drops(ServerLevel level) {
        Vec3 p = GsBeweging.stand(level, tile());
        RandomSource r = mob.getRandom();
        for (GsMonsterSoort.Loot l : soort.loot()) {
            if (l.kans() > 1 && r.nextInt(l.kans()) != 0) {
                continue;
            }
            Item item = item(l.itemId());
            if (item == null) {
                item = item(l.reserve());
            }
            if (item == null || item == net.minecraft.world.item.Items.AIR) {
                continue;
            }
            int n = l.min() + (l.max() > l.min() ? r.nextInt(l.max() - l.min() + 1) : 0);
            GsKippen.leg(level, p, new ItemStack(item, n));
        }
        if (dropEigenaar != null) {
            ServerPlayer eig = level.getServer().getPlayerList().getPlayer(dropEigenaar);
            if (eig != null) {
                level.playSound(null, p.x, p.y, p.z, net.minecraft.sounds.SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.2f, 0.6f);
            }
        }
    }

    @Nullable
    static Item item(String id) {
        Identifier i = Identifier.tryParse(id);
        return i == null ? null : BuiltInRegistries.ITEM.getOptional(i).orElse(null);
    }

    // ---- saving ---------------------------------------------------------------------------------------------------------------

    public void schrijf(ValueOutput out) {
        out.putInt("gs_hp", hp);
        if (thuis != null) {
            out.putLong("gs_thuis", thuis.asLong());
        }
        out.putInt("gs_straal", straal);
        out.putString("gs_spawn", spawnId);
    }

    public void lees(ValueInput in) {
        hp = in.getIntOr("gs_hp", soort.stats().maxHp());
        long t = in.getLongOr("gs_thuis", Long.MIN_VALUE);
        thuis = t == Long.MIN_VALUE ? null : BlockPos.of(t);
        straal = in.getIntOr("gs_straal", soort.dwaalStraal());
        spawnId = in.getStringOr("gs_spawn", thuis != null ? GsMonsters.hokId(thuis) : "");
    }
}
