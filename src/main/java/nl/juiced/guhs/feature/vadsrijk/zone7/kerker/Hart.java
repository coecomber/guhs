package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.storage.Nbt;

import static nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken.*;

/**
 * Het Hart van de Centrale (main step 4), everything between the bosses:
 * <ul>
 *   <li><b>Het luik</b>: closed waxed copper trapdoors over the spiral stair in the Asput (placed by the game in the open cells
 *       only, again every 30 s while loaded). Right-click from above: down to the hatch room, only with access
 *       ({@link Z7Toegang#kerker}: step 4 accepted, or OP/creative), else "potdicht". From below: back up. Anyone found in the kerker
 *       without access is put back in the Asput.</li>
 *   <li><b>De Drukkamer</b>: four valves on the wall; every 6 s the pressure gauges flash an ORDER (pink sparks, rising notes).
 *       Turn the valves in that order and the steam wall across the way down vents for 5 minutes (a wrong valve: a puff of steam,
 *       10 %, start again). The wall is barrier blocks in the corridor's air.</li>
 *   <li><b>De Tandwielgang</b>: four giant gear wheels turn across the long corridor of layer B (block displays, three spokes
 *       each, one turn per 6 s, each wheel on its own beat). Go through when no spoke sweeps the floor (a red warning under the
 *       wheel just before): a spoke hits 15 % and throws you back.</li>
 *   <li><b>De Kernlift</b>: stand in the lift at the end of the Kernhal for 2 s and it takes you up to the Centrale plein.</li>
 *   <li>the trash (kern spawners in cave mode): Dempers, Toeteraars, automaton guards and spool sparks in the corridors and rooms.</li>
 * </ul>
 */
public final class Hart {
    private Hart() {
    }

    public static final String TAG = "guhs_z7kerker";
    public static final String RAD_TAG = "guhs_z7_rad";
    public static int WAND_OPEN_TICKS = 20 * 60 * 5;

    static void registreer() {
        nl.juiced.guhs.world.TikWacht.post("Z7Hart", e -> {
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl != null) {
                tick(sl);
            }
        });
        NeoForge.EVENT_BUS.addListener(Hart::klik);
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof Display && e.getEntity().entityTags().contains(RAD_TAG) && !RADEN_UUIDS.contains(e.getEntity().getUUID())) {
                e.setCanceled(true);   // a gear spoke from an older session: ours are made fresh
            } else if (wees(e.getEntity()) && e.getLevel() instanceof ServerLevel sl && Vadsrijk.in(sl)) {
                e.setCanceled(true);   // 1.12.1: an orphan spoke at 0,0,0 from the old bare Nbt.load (33k on live)
            }
        });
        spawners();
    }

    // ==================================================================================================== the hatch
    static BlockState luikBlok() {
        return Blocks.WAXED_COPPER_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.OPEN, false)
                .setValue(TrapDoorBlock.FACING, Direction.NORTH);
    }

    private static long luikGezet = -1;

    /** Lays the hatch over the spiral's open cells (never over a stair or anything solid). */
    public static int luik(ServerLevel sl) {
        int n = 0;
        for (BlockPos p : luikCellen()) {
            BlockState s = sl.getBlockState(p);
            if (s.isAir()) {
                sl.setBlock(p, luikBlok(), Block.UPDATE_CLIENTS);
                n++;
            } else if (s.is(Blocks.WAXED_COPPER_TRAPDOOR) && s.getValue(TrapDoorBlock.OPEN)) {
                sl.setBlock(p, luikBlok(), Block.UPDATE_CLIENTS);
            }
        }
        return n;
    }

    static boolean isLuik(BlockPos p) {
        return p.getY() == LUIK_Y && p.getX() >= SPIRAAL_X - 1 && p.getX() <= SPIRAAL_X + 3 && p.getZ() >= SPIRAAL_Z - 1 && p.getZ() <= SPIRAAL_Z + 3;
    }

    static void klik(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl) || !isLuik(e.getPos())) {
            return;
        }
        if (!sl.getBlockState(e.getPos()).is(Blocks.WAXED_COPPER_TRAPDOOR)) {
            return;
        }
        e.setCanceled(true);
        if (p.getY() < LUIK_Y) {
            naar(sl, p, INGANG, 0, "vadsrijk.z7kerker.luik.op");
            return;
        }
        if (!Z7Toegang.kerker(p)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z7kerker.luik.dicht").withStyle(ChatFormatting.GRAY));
            sl.playSound(null, e.getPos(), SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.6f);
            return;
        }
        naar(sl, p, AANKOMST, 180, "vadsrijk.z7kerker.luik.neer");
    }

    static void naar(ServerLevel sl, ServerPlayer p, BlockPos b, float yaw, String key) {
        sl.getChunk(b);
        sl.playSound(null, p.blockPosition(), SoundEvents.COPPER_TRAPDOOR_OPEN, SoundSource.PLAYERS, 1f, 0.8f);
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5, Set.of(), yaw, p.getXRot(), true);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
        p.sendOverlayMessage(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    // ==================================================================================================== the tick
    private static final Map<UUID, Long> HINT = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LIFT = new ConcurrentHashMap<>();

    static void tick(ServerLevel sl) {
        long nu = sl.getGameTime();
        boolean iemand = false;
        for (ServerPlayer p : sl.players()) {
            if (p.getX() > MIN_X - 40 && p.getX() < MAX_X + 40 && p.getZ() > MIN_Z - 40 && p.getZ() < MAX_Z + 40) {
                iemand = true;
                break;
            }
        }
        if (!iemand) {
            if (!RADEN.isEmpty()) {
                radenWeg(sl);
            }
            return;
        }
        if (nu % 600 == 0 || luikGezet < 0) {
            if (sl.isLoaded(INGANG)) {
                luik(sl);
                luikGezet = nu;
            }
        }
        if (nu % 10 == 0) {
            for (ServerPlayer p : sl.players()) {
                if (p.isSpectator()) {
                    continue;
                }
                boolean binnen = inKerker(p.getX(), p.getY(), p.getZ());
                if (binnen && !Z7Toegang.kerker(p)) {
                    naar(sl, p, INGANG, 0, "vadsrijk.z7kerker.luik.eruit");
                    continue;
                }
                if (p.position().distanceToSqr(Vec3.atBottomCenterOf(INGANG)) < 16 && p.getY() >= LUIK_Y) {
                    Long vorig = HINT.get(p.getUUID());
                    if (vorig == null || nu - vorig > 100) {
                        HINT.put(p.getUUID(), nu);
                        p.sendOverlayMessage(Component.translatable(Z7Toegang.kerker(p) ? "vadsrijk.z7kerker.luik.hint" : "vadsrijk.z7kerker.luik.hint.dicht")
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
                if (binnen) {
                    kernlift(sl, p);
                }
            }
        }
        drukkamer(sl, nu);
        wand(sl, nu);
        raden(sl, nu);
    }

    static void kernlift(ServerLevel sl, ServerPlayer p) {
        Vec3 l = Vec3.atBottomCenterOf(KERNLIFT);
        if (Math.abs(p.getY() - l.y) < 2 && p.position().distanceToSqr(l.x, p.getY(), l.z) < 2.4 * 2.4) {
            int t = LIFT.merge(p.getUUID(), 1, Integer::sum);
            if (t == 1) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.lift.hint").withStyle(ChatFormatting.GOLD));
                sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1f, 0.8f);
            } else if (t >= 4) {
                LIFT.remove(p.getUUID());
                naar(sl, p, BOVEN_PLEIN, 180, "vadsrijk.z7kerker.lift.boven");
            }
        } else {
            LIFT.remove(p.getUUID());
        }
    }

    // ==================================================================================================== De Drukkamer
    /** The four valves (their entity, and the order to turn them in). */
    static final List<UUID> KLEPPEN = new ArrayList<>();
    static int[] volgorde = {0, 1, 2, 3};
    static int stap;
    static long wandOpenTot = -1, laatsteToon;

    static Vec3 klepPlek(int i) {
        double a = Math.toRadians(45 + 90 * i);
        return new Vec3(DRUKKAMER.getX() + 0.5 + Math.cos(a) * 6.2, DRUKKAMER.getY(), DRUKKAMER.getZ() + 0.5 + Math.sin(a) * 6.2);
    }

    static final Z3Doel.Doelhouder PUZZEL = new Z3Doel.Doelhouder() {
        @Override
        public boolean magRaken(Player p) {
            return p instanceof ServerPlayer sp && Z7Toegang.kerker(sp);
        }

        @Override
        public void kapot(Z3Doel d, @Nullable LivingEntity bron) {
        }

        @Override
        public void gebruikt(Z3Doel d, ServerPlayer p) {
            klepGedraaid((ServerLevel) d.level(), d, p);
        }

        @Override
        public boolean bestaat() {
            return true;
        }
    };

    public static boolean wandOpen(ServerLevel sl) {
        return sl.getGameTime() < wandOpenTot;
    }

    static void nieuweVolgorde(ServerLevel sl) {
        List<Integer> l = new ArrayList<>(List.of(0, 1, 2, 3));
        java.util.Collections.shuffle(l, new java.util.Random(sl.getRandom().nextLong()));
        for (int i = 0; i < 4; i++) {
            volgorde[i] = l.get(i);
        }
        stap = 0;
    }

    static void drukkamer(ServerLevel sl, long nu) {
        boolean dichtbij = false;
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && p.position().distanceToSqr(Vec3.atBottomCenterOf(DRUKKAMER)) < 24 * 24 && Math.abs(p.getY() - DRUKKAMER.getY()) < 8) {
                dichtbij = true;
                break;
            }
        }
        if (!dichtbij) {
            return;
        }
        KLEPPEN.removeIf(u -> !(sl.getEntity(u) instanceof Z3Doel d) || d.isRemoved());
        if (KLEPPEN.size() < 4 && sl.isLoaded(DRUKKAMER)) {
            for (UUID u : KLEPPEN) {
                if (sl.getEntity(u) != null) {
                    sl.getEntity(u).discard();
                }
            }
            KLEPPEN.clear();
            for (int i = 0; i < 4; i++) {
                Z3Doel d = Z7KerkerRegistry.KLEP.get().create(sl, EntitySpawnReason.SPAWNER);
                if (d == null) {
                    return;
                }
                d.koppel(PUZZEL, i, 60, 1000, klepPlek(i));
                d.zetRaakbaar(false);
                d.addTag(TAG);
                d.kijk((float) Math.toDegrees(Math.atan2(-(DRUKKAMER.getX() + 0.5 - klepPlek(i).x), DRUKKAMER.getZ() + 0.5 - klepPlek(i).z)));
                sl.addFreshEntity(d);
                KLEPPEN.add(d.getUUID());
            }
            nieuweVolgorde(sl);
        }
        if (!wandOpen(sl) && nu - laatsteToon >= 120) {
            laatsteToon = nu;
            toonVolgorde(sl);
        }
    }

    /** The gauges flash the order: one valve every 12 ticks, pink sparks and a rising note. */
    static void toonVolgorde(ServerLevel sl) {
        for (int i = 0; i < 4; i++) {
            int k = volgorde[i], ii = i;
            Vec3 v = klepPlek(k).add(0, 2.2, 0);
            nl.juiced.guhs.feature.vadsrijk.bazen.BazenRegistry.later(sl.getServer(), 12 * i + 1, () -> {
                sl.sendParticles(new DustParticleOptions(0xFF7AC8, 1.8f), v.x, v.y, v.z, 16, 0.25, 0.25, 0.25, 0);
                sl.sendParticles(ParticleTypes.WAX_ON, v.x, v.y, v.z, 6, 0.3, 0.3, 0.3, 0.05);
                sl.playSound(null, v.x, v.y, v.z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.2f, 0.7f + 0.25f * ii);
            });
        }
    }

    static void klepGedraaid(ServerLevel sl, Z3Doel d, ServerPlayer p) {
        if (wandOpen(sl)) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.druk.al_open").withStyle(ChatFormatting.GRAY));
            return;
        }
        d.speel("open");
        Vec3 v = d.position().add(0, 1, 0);
        if (d.nummer == volgorde[stap]) {
            stap++;
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2f, 0.7f + 0.25f * stap);
            sl.sendParticles(new DustParticleOptions(0x7AE08A, 1.4f), v.x, v.y + 1, v.z, 12, 0.3, 0.3, 0.3, 0);
            if (stap >= 4) {
                wandOpenTot = sl.getGameTime() + WAND_OPEN_TICKS;
                stap = 0;
                for (ServerPlayer q : sl.players()) {
                    if (q.position().distanceToSqr(Vec3.atBottomCenterOf(DRUKKAMER)) < 30 * 30) {
                        q.sendSystemMessage(Component.translatable("vadsrijk.z7kerker.druk.open").withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                }
                sl.playSound(null, DRUK_UIT_A.x, DRUK_UIT_A.y, DRUK_UIT_A.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 2f, 0.6f);
            } else {
                p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.druk.goed", stap).withStyle(ChatFormatting.GREEN));
            }
        } else {
            stap = 0;
            sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y, v.z, 30, 0.6, 0.6, 0.6, 0.05);
            sl.playSound(null, v.x, v.y, v.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.2f, 1.4f);
            Schade.doe(new Schade.Klap(null, p, Spelers.maxVads(p) * 0.1, Element.VUUR, Schade.Soort.WAAR, false, "z7kerker_druk"));
            p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.druk.fout").withStyle(ChatFormatting.RED));
        }
    }

    // ---- the steam wall --------------------------------------------------------------------------------------------------------
    private static List<BlockPos> wandCellen;
    private static Boolean wandStaat;

    static List<BlockPos> wandCellen() {
        if (wandCellen == null) {
            List<BlockPos> l = new ArrayList<>();
            Vec3 dir = DRUK_UIT_B.subtract(DRUK_UIT_A).normalize();
            Vec3 p0 = DRUK_UIT_A.add(dir.scale(2.5));
            Vec3 zij = new Vec3(-dir.z, 0, dir.x);
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    Vec3 c = new Vec3(Math.floor(p0.x) + x + 0.5, 0, Math.floor(p0.z) + z + 0.5);
                    Vec3 d = c.subtract(p0.x, 0, p0.z);
                    if (Math.abs(d.dot(dir)) <= 0.9 && Math.abs(d.dot(zij)) <= 3.2) {
                        for (int y = LAAG_A; y <= LAAG_A + 4; y++) {
                            l.add(BlockPos.containing(c.x, y, c.z));
                        }
                    }
                }
            }
            wandCellen = List.copyOf(l);
        }
        return wandCellen;
    }

    static void wand(ServerLevel sl, long nu) {
        boolean open = wandOpen(sl);
        BlockPos m = BlockPos.containing(DRUK_UIT_A);
        if (!sl.isLoaded(m)) {
            return;
        }
        if (wandStaat == null || wandStaat != open) {
            wandStaat = open;
            for (BlockPos p : wandCellen()) {
                BlockState s = sl.getBlockState(p);
                if (open && s.is(Blocks.BARRIER)) {
                    sl.setBlock(p, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                } else if (!open && s.isAir()) {
                    sl.setBlock(p, Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        if (!open && nu % 6 == 0) {
            for (int i = 0; i < 6; i++) {
                BlockPos p = wandCellen().get(sl.getRandom().nextInt(wandCellen().size()));
                sl.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 1, 0.3, 0.3, 0.3, 0.01);
            }
            if (nu % 60 == 0) {
                sl.playSound(null, m, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 0.6f);
            }
        }
    }

    // ==================================================================================================== De Tandwielgang
    public static final int RAD_RONDE = 120, SPAKEN = 3;
    public static final double RAD_STRAAL = 3.2;
    static final double[] RAD_T = {0.2, 0.4, 0.6, 0.8};
    /** Per wheel its spoke displays (+ the hub). */
    static final Map<Integer, List<UUID>> RADEN = new HashMap<>();
    static final Set<UUID> RADEN_UUIDS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> GERAAKT = new ConcurrentHashMap<>();

    /** The hub of wheel i and the corridor direction there. */
    public static Vec3[] rad(int i) {
        Vec3[] p = gangPunt(RAD_T[i]);
        return new Vec3[] {p[0].add(0, 3, 0), p[1]};
    }

    /** The angle of wheel i at this game time (radians). */
    public static double hoek(int i, long t) {
        return 2 * Math.PI * (Math.floorMod(t + i * 37L, RAD_RONDE)) / RAD_RONDE;
    }

    /** Does a spoke of wheel i sweep the floor at this time (within 30 degrees of straight down)? */
    public static boolean gevaar(int i, long t) {
        double h = hoek(i, t);
        for (int s = 0; s < SPAKEN; s++) {
            double a = Math.floorMod((long) Math.round(Math.toDegrees(h + s * 2 * Math.PI / SPAKEN)), 360L);
            if (Math.abs(a - 180) <= 30) {
                return true;
            }
        }
        return false;
    }

    static Quaternionf draai(Vec3 as, double hoek) {
        return new Quaternionf().rotateAxis((float) hoek, (float) as.x, (float) as.y, (float) as.z);
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) {
            l.add(FloatTag.valueOf(f));
        }
        return l;
    }

    /** A spoke's transformation: a 0.6 x 3.2 x 0.6 copper bar from the hub out, turned by q. */
    static CompoundTag spaakTag(Quaternionf q, float lengte, float dik, int duur) {
        Vector3f t = q.transform(new Vector3f(-dik / 2, 0, -dik / 2), new Vector3f());
        CompoundTag tf = new CompoundTag();
        tf.put("translation", floats(t.x, t.y, t.z));
        tf.put("left_rotation", floats(q.x, q.y, q.z, q.w));
        tf.put("scale", floats(dik, lengte, dik));
        tf.put("right_rotation", floats(0, 0, 0, 1));
        CompoundTag tag = new CompoundTag();
        tag.put("transformation", tf);
        tag.putInt("interpolation_duration", duur);
        tag.putInt("start_interpolation", 0);
        return tag;
    }

    static void raden(ServerLevel sl, long nu) {
        for (int i = 0; i < RAD_T.length; i++) {
            Vec3[] r = rad(i);
            Vec3 hub = r[0], dir = r[1];
            boolean dichtbij = false;
            for (ServerPlayer p : sl.players()) {
                if (p.position().distanceToSqr(hub) < 40 * 40) {
                    dichtbij = true;
                    break;
                }
            }
            List<UUID> spaken = RADEN.get(i);
            if (!dichtbij) {
                if (spaken != null) {
                    weg(sl, spaken);
                    RADEN.remove(i);
                }
                continue;
            }
            if (!sl.isLoaded(BlockPos.containing(hub))) {
                continue;
            }
            if (spaken == null || spaken.stream().anyMatch(u -> sl.getEntity(u) == null || sl.getEntity(u).position().distanceToSqr(hub) > 25)) {
                if (spaken != null) {
                    weg(sl, spaken);
                }
                spaken = maakRad(sl, i, hub, dir, nu);
                RADEN.put(i, spaken);
            }
            if (nu % 4 == 0) {
                for (int s = 0; s < SPAKEN; s++) {
                    if (sl.getEntity(spaken.get(s)) instanceof Display.BlockDisplay d) {
                        Nbt.merge(d, spaakTag(draai(dir, hoek(i, nu + 4) + s * 2 * Math.PI / SPAKEN), (float) RAD_STRAAL, 0.6f, 4));
                    }
                }
            }
            // the warning under the wheel: red just before and while a spoke sweeps the floor
            if (nu % 3 == 0 && (gevaar(i, nu) || gevaar(i, nu + 8))) {
                Vec3 v = hub.add(0, -2.9, 0);
                Vec3 zij = new Vec3(-dir.z, 0, dir.x);
                for (int k = -2; k <= 2; k++) {
                    Vec3 q = v.add(zij.scale(k));
                    sl.sendParticles(new DustParticleOptions(0xFF2A2A, 1.2f), q.x, q.y, q.z, 1, 0.1, 0, 0.1, 0);
                }
            }
            if (gevaar(i, nu)) {
                for (ServerPlayer p : sl.players()) {
                    if (p.isSpectator() || p.isCreative()) {
                        continue;
                    }
                    Vec3 d = p.position().subtract(hub.x, hub.y - 3, hub.z);
                    double langs = d.dot(dir), opzij = d.subtract(dir.scale(langs)).multiply(1, 0, 1).length();
                    if (Math.abs(langs) < 0.9 && opzij < 2.8 && p.getY() >= hub.y - 3.5 && p.getY() < hub.y + 1) {
                        Long vorig = GERAAKT.get(p.getUUID());
                        if (vorig == null || nu - vorig > 20) {
                            GERAAKT.put(p.getUUID(), nu);
                            Schade.doe(new Schade.Klap(null, p, Spelers.maxVads(p) * 0.15, Element.GEEN, Schade.Soort.WAAR, false, "z7kerker_tandwiel"));
                            Vec3 weg = dir.scale(langs >= 0 ? 0.9 : -0.9);
                            p.setDeltaMovement(weg.x, 0.35, weg.z);
                            p.hurtMarked = true;
                            sl.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8f, 1.2f);
                            p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.tandwiel.raak").withStyle(ChatFormatting.RED));
                        }
                    }
                }
            }
        }
    }

    /** 1.12.1: an orphan of the old spoke update: a block display without tags, within 1 block of 0,0,0, showing air. */
    static boolean wees(net.minecraft.world.entity.Entity e) {
        if (!(e instanceof Display.BlockDisplay d) || !d.entityTags().isEmpty() || d.position().lengthSqr() > 1.0) {
            return false;
        }
        CompoundTag st = Nbt.saveWithoutId(d).getCompoundOrEmpty("block_state");
        String naam = st.getStringOr("Name", "minecraft:air");
        return naam.equals("minecraft:air");
    }

    static List<UUID> maakRad(ServerLevel sl, int i, Vec3 hub, Vec3 dir, long nu) {
        List<UUID> l = new ArrayList<>();
        for (int s = 0; s <= SPAKEN; s++) {
            Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
            if (d == null) {
                continue;
            }
            boolean naaf = s == SPAKEN;
            CompoundTag tag = naaf ? spaakTag(draai(dir, 0), 1.2f, 1.2f, 0) : spaakTag(draai(dir, hoek(i, nu) + s * 2 * Math.PI / SPAKEN), (float) RAD_STRAAL, 0.6f, 0);
            if (naaf) {
                ListTag t = new ListTag();
                for (float f : new float[] {-0.6f, -0.6f, -0.6f}) {
                    t.add(FloatTag.valueOf(f));
                }
                tag.getCompound("transformation").ifPresent(tf -> tf.put("translation", t));
            }
            CompoundTag st = new CompoundTag();
            st.putString("Name", naaf ? "minecraft:waxed_copper_block" : "minecraft:waxed_exposed_cut_copper");
            tag.put("block_state", st);
            tag.putFloat("view_range", 1.2f);
            tag.putInt("teleport_duration", 0);
            Nbt.load(d, tag);
            d.snapTo(hub.x, hub.y, hub.z, 0, 0);
            d.addTag(RAD_TAG);
            RADEN_UUIDS.add(d.getUUID());
            sl.addFreshEntity(d);
            l.add(d.getUUID());
        }
        return l;
    }

    static void weg(ServerLevel sl, List<UUID> l) {
        for (UUID u : l) {
            RADEN_UUIDS.remove(u);
            if (sl.getEntity(u) != null) {
                sl.getEntity(u).discard();
            }
        }
    }

    static void radenWeg(ServerLevel sl) {
        for (List<UUID> l : RADEN.values()) {
            weg(sl, l);
        }
        RADEN.clear();
    }

    // ==================================================================================================== the trash
    static void spawners() {
        s("z7kerker:gang_a#demper", new BlockPos(3832, LAAG_A, -1924), 2, "demper", 2, 66, 66, LAAG_A);
        s("z7kerker:druk#spoelvonk", DRUKKAMER, 4, "spoelvonk", 2, 66, 67, LAAG_A);
        BlockPos t1 = BlockPos.containing(gangPunt(0.5)[0]), t2 = BlockPos.containing(gangPunt(0.92)[0]);
        s("z7kerker:tandwielgang#toeteraar", t1, 2, "demper_toeteraar", 2, 66, 67, LAAG_B);
        s("z7kerker:tandwielgang#wachter", t2, 2, "automaat_wachter", 1, 67, 67, LAAG_B);
        s("z7kerker:reuzenrad#demper", REUZENRAD.offset(6, 0, 6), 3, "demper", 2, 67, 67, LAAG_B);
        s("z7kerker:reuzenrad#wachter", REUZENRAD.offset(-7, 0, 4), 2, "automaat_wachter", 1, 67, 67, LAAG_B);
        s("z7kerker:voorkamer#toeteraar", VOORKAMER, 4, "demper_toeteraar", 2, 67, 68, VOORKAMER_Y);
        s("z7kerker:voorkamer#spoelvonk", VOORKAMER.offset(3, 0, 3), 2, "spoelvonk", 1, 67, 68, VOORKAMER_Y);
    }

    private static void s(String id, BlockPos c, int r, String mob, int max, int min, int maxLv, int y) {
        Spawners.registreer(new Spawners.Spawner(id, c.atY(y), r, Z7Mobs.type(mob), max, 1200, min, maxLv, null, 0.05).grot(y - 2, y + 5));
    }
}
