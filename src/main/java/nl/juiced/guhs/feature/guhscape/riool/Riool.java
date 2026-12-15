package nl.juiced.guhs.feature.guhscape.riool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterBrein;

/**
 * Het Riool onder Tikkerdam, at run time: who is in it, its sewer rats (the monster framework, ticked here, not by GsMonsters), De
 * Rattenkoning (put back asleep when missing, 20 ticks after a kill), the boss counter for the players in the throne room, fainting
 * (back at the entrance, nothing lost: a practice boss in this test version) and the loot. Driven once per game tick right after
 * {@code GsTick} ({@link #serverTick}, a TikWacht listener registered after the kern's).
 * <p>
 * Tikkerdam does not exist yet, so the riool lies far away in {@code guhs:guhscape} ({@link #OORSPRONG}); in and out with
 * {@code /guhs guhscape riool [uit]} (creative / operators).
 */
public final class Riool {
    public static final BlockPos OORSPRONG = new BlockPos(-24000, 64, 24000);
    public static final Riool ECHT = new Riool(new RioolKamer(OORSPRONG), false);

    /** A group of sewer rats (relative to the origin). */
    record Spawn(String id, int dx, int dy, int dz, int straal, int aantal) {
    }

    static final List<Spawn> SPAWNS = List.of(new Spawn("riool_gang", 0, 1, 14, 2, 3), new Spawn("riool_laag", 0, 0, 32, 1, 2));

    public final RioolKamer kamer;
    /** A game test's riool: spawns without waiting for entity ticking. */
    final boolean proef;
    @Nullable
    public Rattenkoning koning;
    long koningTerug;
    final Map<String, List<Rioolrat>> ratten = new HashMap<>();
    final Map<String, Long> terug = new HashMap<>();
    private final Set<UUID> tellerAan = new HashSet<>();

    /** Where every guh came from (for "uit"). */
    private static final Map<UUID, BlockPos> VANDAAN = new HashMap<>();
    private record Later(Entity e, long tick) {
    }

    private static final List<Later> LATER = new ArrayList<>();
    private static long laatste = Long.MIN_VALUE;

    public Riool(RioolKamer kamer, boolean proef) {
        this.kamer = kamer;
        this.proef = proef;
    }

    // =====================================================================================================================
    // in and out
    // =====================================================================================================================

    /** {@code /guhs guhscape riool}: to the entrance (logging into Guhscape first when needed; building the riool on first use). */
    public static boolean in(ServerPlayer p) {
        if (!GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
            return false;
        }
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return false;
        }
        zorg(level);
        BlockPos hier = GsTick.loper(p).tile;
        if (!ECHT.kamer.inRiool(hier)) {
            VANDAAN.put(p.getUUID(), hier);
        }
        GsKern.zetOp(p, ECHT.kamer.ingang());
        GsBericht.stuur(p, "gui.guhs.guhscape.riool.welkom");
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.8f, 0.7f);
        return true;
    }

    /** {@code /guhs guhscape riool uit}: back to where you came from (else Knabbelstede). */
    public static boolean uit(ServerPlayer p) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null || !GsKern.isInGuhscape(p)) {
            return false;
        }
        BlockPos t = VANDAAN.remove(p.getUUID());
        if (t == null || !GsPad.staanbaar(level, t)) {
            t = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);
        }
        GsKern.zetOp(p, t);
        stuur(p, RioolPayloads.Teller.UIT);
        return true;
    }

    /** The test command "kamer": just outside the gate of the throne room. */
    public static boolean naarKamer(ServerPlayer p) {
        if (!in(p)) {
            return false;
        }
        GsKern.zetOp(p, ECHT.kamer.poort());
        return true;
    }

    /** Built (again) when its version is behind. */
    public static void zorg(ServerLevel level) {
        RioolData d = RioolData.van(level);
        if (d.gebouwd < RioolBouw.VERSIE) {
            RioolBouw.bouw(level, OORSPRONG);
            d.gebouwd = RioolBouw.VERSIE;
            d.setDirty();
        }
    }

    /** {@code GsSchade}'s faint hook: fainted in the riool = awake at its entrance with full Levenspunten, nothing lost. */
    public static boolean flauw(ServerPlayer p) {
        if (!GsKern.isInGuhscape(p) || !ECHT.kamer.inRiool(GsTick.loper(p).tile)) {
            return false;
        }
        GsKern.zetOp(p, ECHT.kamer.ingang());
        GsGevecht.heel(p);
        GsBericht.stuur(p, "gui.guhs.guhscape.riool.flauw");
        stuur(p, RioolPayloads.Teller.UIT);
        return true;
    }

    // =====================================================================================================================
    // the tick
    // =====================================================================================================================

    /** TikWacht, every server tick: once per new game tick. */
    static void serverTick(MinecraftServer server) {
        long nu = GsTick.nu();
        if (nu == laatste) {
            return;
        }
        laatste = nu;
        ServerLevel level = GsKern.level(server);
        if (level == null) {
            return;
        }
        List<ServerPlayer> binnen = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (GsKern.isInGuhscape(p) && ECHT.kamer.inRiool(GsTick.loper(p).tile)) {
                binnen.add(p);
            }
        }
        if (binnen.isEmpty() && ECHT.koning == null && LATER.isEmpty() && ECHT.tellerAan.isEmpty()) {
            return;
        }
        ECHT.tick(level, binnen, nu);
    }

    /** One game tick of this riool; {@code binnen}: the guhs anywhere in it. */
    public void tick(ServerLevel level, List<ServerPlayer> binnen, long nu) {
        for (Iterator<Later> it = LATER.iterator(); it.hasNext();) {
            Later l = it.next();
            if (nu >= l.tick() || l.e().isRemoved()) {
                l.e().discard();
                it.remove();
            }
        }
        if (!binnen.isEmpty()) {
            ratten(level, nu);
        }
        if (koning != null && koning.isRemoved()) {
            koning = null;
        }
        if (koning == null && !binnen.isEmpty() && nu >= koningTerug && (proef || level.isPositionEntityTicking(kamer.midden()))) {
            maakKoning(level);
        }
        List<ServerPlayer> inKamer = new ArrayList<>();
        for (ServerPlayer p : binnen) {
            if (kamer.binnen(GsTick.loper(p).tile) && GsGevecht.hp(p) > 0) {
                inKamer.add(p);
            }
        }
        if (koning != null) {
            koning.spelTick(level, inKamer, nu);
        }
        Set<UUID> nuAan = new HashSet<>();
        for (ServerPlayer p : inKamer) {
            if (koning != null && koning.doen != Rattenkoning.Doen.SLAAP) {
                int[] t = koning.teller(nu);
                stuur(p, new RioolPayloads.Teller(koning.getId(), t[0], t[1], koning.fase, koning.hp, koning.max));
                nuAan.add(p.getUUID());
            }
        }
        for (UUID u : tellerAan) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
            if (p != null && !nuAan.contains(u)) {
                stuur(p, RioolPayloads.Teller.UIT);
            }
        }
        tellerAan.clear();
        tellerAan.addAll(nuAan);
    }

    public Rattenkoning maakKoning(ServerLevel level) {
        Rattenkoning k = RioolFeature.RATTENKONING.get().create(level, EntitySpawnReason.EVENT);
        if (k == null) {
            return null;
        }
        k.plaats(kamer);
        k.reset(level);
        k.naDood = (kk, wie) -> koningDood(level, kk, wie);
        level.addFreshEntity(k);
        koning = k;
        return k;
    }

    /** The sewer rats of the corridors: missing ones come back (one at a time, after their respawn), all of them think. */
    private void ratten(ServerLevel level, long nu) {
        for (Spawn s : SPAWNS) {
            List<Rioolrat> l = ratten.computeIfAbsent(s.id(), k -> new ArrayList<>());
            for (Iterator<Rioolrat> it = l.iterator(); it.hasNext();) {
                Rioolrat r = it.next();
                if (r.isRemoved()) {
                    it.remove();
                    terug.merge(s.id(), nu + r.gsBrein().soort.respawn(), Math::max);
                }
            }
            BlockPos midden = kamer.o().offset(s.dx(), s.dy(), s.dz());
            long levend = l.stream().filter(r -> r.gsBrein().levend()).count();
            if (levend < s.aantal() && nu >= terug.getOrDefault(s.id(), 0L) && (proef || level.isPositionEntityTicking(midden))) {
                RandomSource rnd = level.getRandom();
                for (int poging = 0; poging < 8; poging++) {
                    BlockPos t = GsPad.grond(level, midden.getX() + rnd.nextInt(s.straal() * 2 + 1) - s.straal(), midden.getY(),
                            midden.getZ() + rnd.nextInt(s.straal() * 2 + 1) - s.straal());
                    if (t != null) {
                        Rioolrat r = maakRat(level, RioolFeature.RIOOLRAT.get(), t, midden, s.straal(), s.id());
                        if (r != null) {
                            l.add(r);
                        }
                        break;
                    }
                }
                terug.put(s.id(), nu + 2);
            }
            for (Rioolrat r : l) {
                GsMonsterBrein b = r.gsBrein();
                if (b.levend()) {
                    b.tick(level, nu);
                }
            }
        }
    }

    /** A rat of the framework on exactly this tile (home {@code thuis}, wandering {@code straal}). */
    @Nullable
    public static Rioolrat maakRat(ServerLevel level, EntityType<Rioolrat> type, BlockPos t, BlockPos thuis, int straal, String spawnId) {
        Rioolrat r = type.create(level, EntitySpawnReason.EVENT);
        if (r == null) {
            return null;
        }
        Vec3 p = GsBeweging.stand(level, t);
        r.snapTo(p.x, p.y, p.z, level.getRandom().nextFloat() * 360f, 0f);
        GsMonsterBrein b = r.gsBrein();
        b.thuis = thuis;
        b.straal = straal;
        b.spawnId = spawnId;
        level.addFreshEntity(r);
        b.zetOp(t);
        return r;
    }

    /** Gone at game tick {@code tick} (the eaten cheese after its last bite). */
    static void later(Entity e, long tick) {
        LATER.add(new Later(e, tick));
    }

    // =====================================================================================================================
    // the loot (SKILLS 26)
    // =====================================================================================================================

    /** Kroonkurkenkroontje: 1 in this many. */
    public static final int KROON_KANS = 128;

    private void koningDood(ServerLevel level, Rattenkoning k, @Nullable UUID wie) {
        koningTerug = k.nuTick + 20;
        Vec3 plek = GsBeweging.stand(level, k.tile);
        RandomSource r = k.getRandom();
        leg(level, plek, "guhs:gs_koningsbotje", null, 1);
        Item munt = item("guhs:gs_munten");
        if (munt != null && munt != Items.AIR) {
            leg(level, plek, "guhs:gs_munten", null, 500 + r.nextInt(1501));
        } else {
            leg(level, plek, "minecraft:gold_nugget", null, 20 + r.nextInt(41));   // (until the guhlden exist)
        }
        ServerPlayer eigenaar = wie == null ? null : level.getServer().getPlayerList().getPlayer(wie);
        if (r.nextInt(KROON_KANS) == 0) {
            leg(level, plek, "guhs:gs_kroonkurkenkroontje", null, 1);
            if (eigenaar != null) {
                RioolData d = RioolData.van(level);
                d.rattenvorst.put(eigenaar.getUUID(), true);
                d.setDirty();
                Component c = Component.translatable("gui.guhs.guhscape.riool.kroon", eigenaar.getName()).withStyle(ChatFormatting.GOLD);
                for (ServerPlayer p : level.players()) {
                    GsBericht.stuur(p, c, GsBericht.OPENBAAR);
                }
            }
        }
        RioolData d = RioolData.van(level);
        for (ServerPlayer p : level.players()) {
            if (kamer.binnen(GsTick.loper(p).tile)) {
                int n = d.telKill(p.getUUID());
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.riool.kc", n), GsBericht.LEVEL);
            }
        }
    }

    private static void leg(ServerLevel level, Vec3 plek, String id, @Nullable String reserve, int n) {
        Item it = item(id);
        if (it == null || it == Items.AIR) {
            return;
        }
        int max = new ItemStack(it).getMaxStackSize();
        while (n > 0) {
            int nu = Math.min(n, max);
            GsKippen.leg(level, plek, new ItemStack(it, nu));
            n -= nu;
        }
    }

    @Nullable
    static Item item(String id) {
        Identifier i = Identifier.tryParse(id);
        return i == null ? null : BuiltInRegistries.ITEM.getOptional(i).orElse(null);
    }

    static void stuur(ServerPlayer p, RioolPayloads.Teller t) {
        RioolPayloads.stuur(p, t);
    }
}
