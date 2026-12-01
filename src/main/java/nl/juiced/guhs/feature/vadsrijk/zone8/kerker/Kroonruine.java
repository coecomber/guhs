package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Zit;

import static nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerPlekken.*;

/**
 * De Kroonruine (main step hq05), everything between the bosses:
 * <ul>
 *   <li><b>the gate</b> in the Wachtkamer (per player: a click takes you through while the story lets you, always back out);</li>
 *   <li><b>the two "NA U" doors</b>: open for everybody while the room's boss is cheered up (until it is back), and for whoever beat it in
 *       the last hour a click takes you through, always back from the far side; they never shut on somebody. Every door is a row in
 *       {@link Z8Deuren}; nobody can be locked in or out by someone else;</li>
 *   <li><b>the food lift</b> behind the Round Table (stand on it: up to the ruin) and its hatch in the Wachtkamer (down, for who has been);</li>
 *   <li><b>the chairs</b>: sit; during hq05's last step sitting down starts the scene {@code z8_scene:tafel};</li>
 *   <li>the little armours on the stairs (kern spawners in cave mode).</li>
 * </ul>
 * The rooms are shared (like zone 7's Hart): a boss sleeps or comes back after five minutes; who may not be here is put before the gate.
 */
public final class Kroonruine {
    /** A door: its box, its boss arena (null = the gate), where a click puts you (front / back), and which side is the front. */
    public record Deur(String id, BlockPos van, BlockPos tot, @Nullable String arena, BlockPos voor, BlockPos achter, String opent) {
        public boolean heeft(BlockPos p) {
            return p.getX() >= van.getX() && p.getX() <= tot.getX() && p.getY() >= van.getY() && p.getY() <= tot.getY() && p.getZ() >= van.getZ() && p.getZ() <= tot.getZ();
        }

        /** Is this spot on the front side (the side you come from)? */
        public boolean vooraan(Vec3 v) {
            Vec3 m = Vec3.atCenterOf(van).add(Vec3.atCenterOf(tot)).scale(0.5);
            Vec3 n = Vec3.atCenterOf(voor).subtract(Vec3.atCenterOf(achter)).multiply(1, 0, 1);
            return v.subtract(m).dot(n) > 0;
        }
    }

    public static final Deur POORT = new Deur("z8_kerker_poort", new BlockPos(5325, 60, -313), new BlockPos(5325, 62, -311), null, POORT_VOOR, POORT_ACHTER,
            "hq05 aangenomen (z8_kerker:open): klik; van binnen altijd");
    public static final Deur NA_U = new Deur("z8_kerker_deur_na_u", new BlockPos(5284, 49, -299), new BlockPos(5286, 51, -299), Z8KerkerRegistry.ARENA_DEURWACHTERS,
            new BlockPos(5285, 49, -302), new BlockPos(5285, 49, -297), "De Deurwachters opgevrolijkt (open tot ze terug zijn; daarna klik wie ze het laatste uur had)");
    public static final Deur KRUIMELS = new Deur("z8_kerker_deur_kruimels", new BlockPos(5298, 40, -258), new BlockPos(5298, 42, -256), Z8KerkerRegistry.ARENA_KRUIMELS,
            new BlockPos(5295, 40, -257), new BlockPos(5300, 40, -257), "De Kruimelwacht opgevrolijkt (open tot hij terug is; daarna klik wie hem het laatste uur had)");
    public static final List<Deur> DEUREN = List.of(POORT, NA_U, KRUIMELS);
    public static final int RUN_TICKS = 20 * 60 * 60;

    /** Door id -> open now (null = not looked yet this session). */
    static final Map<String, Boolean> STAAT = new ConcurrentHashMap<>();
    /** Player -> arena -> game time he helped to cheer it up. */
    static final Map<UUID, Map<String, Long>> VERSLAGEN = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LIFT_T = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HINT = new ConcurrentHashMap<>();

    private Kroonruine() {
    }

    static void registreer() {
        for (Deur d : DEUREN) {
            Z8Deuren.voeg(d.id(), d.van(), d.tot(), d.opent(), d.arena() == null);
        }
        nl.juiced.guhs.world.TikWacht.post("Z8Kroonruine", e -> {
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl != null) {
                tick(sl);
            }
        });
        NeoForge.EVENT_BUS.addListener(Kroonruine::klik);
        spawners();
    }

    // ==================================================================================================== doors
    /** The closed door's blocks. */
    static BlockState deurBlok(Deur d, BlockPos p) {
        boolean midden = p.getY() == d.van().getY() + 1 && p.getX() * 2 == d.van().getX() + d.tot().getX() && p.getZ() * 2 == d.van().getZ() + d.tot().getZ();
        return midden ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
    }

    public static boolean open(Deur d, ServerLevel sl) {
        return sl.getBlockState(d.van()).isAir();
    }

    /** Opens or shuts the blocks of a door; shutting waits while somebody stands in it. Returns whether the door is now as asked. */
    public static boolean zet(ServerLevel sl, Deur d, boolean open) {
        AABB doos = AABB.encapsulatingFullBlocks(d.van(), d.tot());
        if (!open && !sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, doos.inflate(0.35), e -> e.isAlive() && !e.isSpectator()).isEmpty()) {
            return false;
        }
        for (BlockPos p : BlockPos.betweenClosed(d.van(), d.tot())) {
            BlockState s = sl.getBlockState(p), wil = open ? Blocks.CAVE_AIR.defaultBlockState() : deurBlok(d, p);
            if (open ? !s.isAir() : s.isAir()) {
                sl.setBlock(p.immutable(), wil, Block.UPDATE_CLIENTS);
            }
        }
        STAAT.put(d.id(), open);
        return true;
    }

    /** Is this room's boss cheered up right now (its respawn runs)? */
    static boolean verslagenNu(ServerLevel sl, String arena) {
        VadsrijkBaas b = Arenas.baas(sl, arena);
        return b == null && Arenas.respawnOp(arena) > sl.getGameTime();
    }

    static void deuren(ServerLevel sl) {
        for (Deur d : DEUREN) {
            if (d.arena() == null || !sl.isLoaded(d.van())) {
                continue;
            }
            boolean wil = verslagenNu(sl, d.arena());
            Boolean is = STAAT.get(d.id());
            if (is == null || is != wil) {
                boolean gedaan = zet(sl, d, wil);
                if (gedaan && is != null) {
                    Vec3 m = Vec3.atCenterOf(d.van()).add(Vec3.atCenterOf(d.tot())).scale(0.5);
                    sl.playSound(null, m.x, m.y, m.z, wil ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 2f, 0.6f);
                }
            }
        }
    }

    /** (the bosses) These players cheered it up. */
    public static void verslagen(ServerLevel sl, String arena, Iterable<ServerPlayer> wie) {
        for (ServerPlayer p : wie) {
            VERSLAGEN.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(arena, sl.getGameTime());
        }
    }

    /** May a click take this player through from the front? */
    public static boolean magDoor(ServerPlayer p, Deur d) {
        if (d.arena() == null) {
            return Z8KerkerToegang.mag(p);
        }
        if (p.isCreative() || Z8KerkerToegang.geweest(p)) {
            return true;
        }
        Long t = VERSLAGEN.getOrDefault(p.getUUID(), Map.of()).get(d.arena());
        return t != null && p.level().getGameTime() - t <= RUN_TICKS;
    }

    /** A click on a shut door: through it (from the far side always), or the line why not (tests too). Returns true = through. */
    public static boolean doorDeur(ServerLevel sl, ServerPlayer p, Deur d) {
        boolean vooraan = d.vooraan(p.position());
        if (vooraan && !magDoor(p, d)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z8kerker.deur.dicht." + d.id().substring("z8_kerker_".length())).withStyle(ChatFormatting.GRAY));
            sl.playSound(null, d.van(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1f, 0.7f);
            return false;
        }
        naar(sl, p, vooraan ? d.achter() : d.voor(), p.getYRot(), vooraan ? "vadsrijk.z8kerker.deur.in" : "vadsrijk.z8kerker.deur.uit");
        return true;
    }

    static void klik(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl)) {
            return;
        }
        BlockPos b = e.getPos();
        if (b.getX() < MIN_X || b.getX() > MAX_X || b.getZ() < MIN_Z || b.getZ() > MAX_Z || b.getY() > 66) {
            return;
        }
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        for (Deur d : DEUREN) {
            if (d.heeft(b)) {
                e.setCanceled(true);
                doorDeur(sl, p, d);
                return;
            }
        }
        if (b.equals(LIFT_LUIK) || b.equals(LIFT_VAT)) {
            e.setCanceled(true);
            if (Z8KerkerToegang.geweest(p)) {
                naar(sl, p, LIFT.south(3), 0, "vadsrijk.z8kerker.lift.neer");
            } else {
                p.sendSystemMessage(Component.translatable("vadsrijk.z8kerker.lift.soep").withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        if (b.getY() == HAL.getY() && sl.getBlockState(b).getBlock() instanceof StairBlock) {
            for (int i = 0; i < STOELEN.size(); i++) {
                int[] o = STOELEN.get(i);
                if (b.equals(HAL.offset(o[0], 0, o[1]))) {
                    e.setCanceled(true);
                    stoel(sl, p, i);
                    return;
                }
            }
        }
    }

    // ==================================================================================================== the chairs
    /** Is this player at "go and sit first" (hq05: the armour is cheered up, the scene not seen)? */
    public static boolean tafelStap(ServerPlayer p) {
        if (!Questlog.actief(p, Z8Ids.HQ05)) {
            return false;
        }
        Quest q = Quests.alle().get(Z8Ids.HQ05);
        boolean kerker = false, tafel = true;
        for (int i = 0; q != null && i < q.doelen().size(); i++) {
            String doel = q.doelen().get(i).doel();
            if ("z8:kerker_klaar".equals(doel)) {
                kerker = Questlog.doelKlaar(p, q, i);
            } else if ("z8:tafel".equals(doel)) {
                tafel = Questlog.doelKlaar(p, q, i);
            }
        }
        return kerker && !tafel;
    }

    static void stoel(ServerLevel sl, ServerPlayer p, int i) {
        if (Arenas.baas(sl, Z8KerkerRegistry.ARENA_HARNAS) instanceof Z8Baas b && b.wakker()) {
            return;   // (the fight: the cushions are its own)
        }
        var scene = QuestMotor.ACTIES.get(Z8Ids.ACTIE_SCENE);
        if (tafelStap(p) && scene != null) {
            scene.accept(p, "tafel");
            return;
        }
        Vec3 v = Z8KerkerPlekken.stoel(i);
        Vec3 m = Vec3.atBottomCenterOf(HAL);
        float yaw = (float) Math.toDegrees(Math.atan2(-(m.x - v.x), m.z - v.z));
        Vec3 weg = v.add(v.subtract(m).normalize().scale(1.4));
        if (Z8Zit.zit(sl, p, v.add(0, 0.35, 0), yaw, weg.add(0, 0.1, 0), null) != null) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z8kerker.stoel." + Math.min(i, 4)).withStyle(ChatFormatting.GOLD));
        }
    }

    // ==================================================================================================== the tick
    static void naar(ServerLevel sl, ServerPlayer p, BlockPos b, float yaw, @Nullable String key) {
        sl.getChunk(b);
        sl.playSound(null, p.blockPosition(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.PLAYERS, 1f, 0.7f);
        p.stopRiding();
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5, Set.of(), yaw, p.getXRot(), true);
        p.resetFallDistance();
        if (key != null) {
            p.sendOverlayMessage(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    static void tick(ServerLevel sl) {
        long nu = sl.getGameTime();
        if (nu % 10 != 3) {
            return;
        }
        boolean iemand = false;
        for (ServerPlayer p : sl.players()) {
            if (p.getX() > MIN_X - 48 && p.getX() < MAX_X + 48 && p.getZ() > MIN_Z - 48 && p.getZ() < MAX_Z + 48) {
                iemand = true;
                break;
            }
        }
        if (!iemand || !sl.isLoaded(POORT_VOOR) || !sl.isLoaded(MARKER) || !sl.isLoaded(ZAAL_B)) {
            return;
        }
        if (!KroonBouw.gebouwd(sl)) {
            KroonBouw.bouw(sl, false);   // (the tiles do not have it)
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator()) {
                continue;
            }
            boolean binnen = in(p.getX(), p.getY(), p.getZ());
            if (binnen && !Z8KerkerToegang.mag(p)) {
                naar(sl, p, POORT_VOOR, 90, "vadsrijk.z8kerker.eruit");
                continue;
            }
            if (!binnen && p.position().distanceToSqr(Vec3.atBottomCenterOf(POORT_VOOR)) < 9) {
                Long vorig = HINT.get(p.getUUID());
                if (vorig == null || nu - vorig > 100 || nu < vorig) {
                    HINT.put(p.getUUID(), nu);
                    p.sendOverlayMessage(Component.translatable(Z8KerkerToegang.mag(p) ? "vadsrijk.z8kerker.poort.hint" : "vadsrijk.z8kerker.poort.hint.dicht")
                            .withStyle(ChatFormatting.GRAY));
                }
            }
            if (binnen) {
                lift(sl, p);
                if (nlBinnen(p)) {
                    p.sendSystemMessage(Component.translatable("vadsrijk.z8kerker.binnen").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                }
            }
        }
        deuren(sl);
    }

    /** The first time inside (story line), once per player. */
    private static boolean nlBinnen(ServerPlayer p) {
        return nl.juiced.guhs.feature.vadsrijk.kern.Spelers.data(p).gezien.add("z8kerker:binnen");
    }

    static void lift(ServerLevel sl, ServerPlayer p) {
        Vec3 l = Vec3.atBottomCenterOf(LIFT);
        if (Math.abs(p.getY() - l.y) < 2 && p.position().distanceToSqr(l.x, p.getY(), l.z) < 1.8 * 1.8) {
            int t = LIFT_T.merge(p.getUUID(), 1, Integer::sum);
            if (t == 1) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.z8kerker.lift.hint").withStyle(ChatFormatting.GOLD));
                sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1f, 0.8f);
            } else if (t >= 4) {
                LIFT_T.remove(p.getUUID());
                naar(sl, p, boven(sl), 0, "vadsrijk.z8kerker.lift.boven");
            }
        } else {
            LIFT_T.remove(p.getUUID());
        }
    }

    static BlockPos boven(ServerLevel sl) {
        sl.getChunk(BOVEN);
        return nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8BazenPlekken.opDeGrond(sl, BOVEN);
    }

    // ==================================================================================================== the little armours
    private static void spawners() {
        s("z8kerker:trap_west#harnasje", new BlockPos(5312, 54, -312), 2, 2, 78, 79, 51, 58);
        s("z8kerker:trap_zuid#harnasje", new BlockPos(5285, 44, -284), 2, 2, 78, 79, 40, 48);
        s("z8kerker:wachtrij#harnasje", new BlockPos(5316, 33, -257), 2, 2, 79, 80, 30, 38);
        s("z8kerker:wachtrij_eind#harnasje", new BlockPos(5330, 30, -264), 2, 1, 79, 80, 30, 34);
    }

    private static void s(String id, BlockPos c, int r, int max, int min, int maxLv, int y0, int y1) {
        Spawners.registreer(new Spawners.Spawner(id, c, r, Z8Mobs.type(Z8Mobs.HARNASJE), max, 1200, min, maxLv, null, 0.05).grot(y0, y1));
    }
}
