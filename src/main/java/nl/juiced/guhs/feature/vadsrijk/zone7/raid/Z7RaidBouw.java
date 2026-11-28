package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Z7-RAID: the blocks and the in-world "HUD" of the Wijstoren.
 * <ul>
 *   <li>The template {@code guhs:vadsrijk/zone7/raid_wijstoren} (tools/vadsrijk/zone7/raid/wijstoren_binnen.py) is placed ONCE
 *       at the anchor (version {@link #VERSIE} in {@link Z7RaidData}) when a player comes within 160 blocks, or with
 *       {@code /guhs vadsrijk z7raid bouw}.</li>
 *   <li>The stiltezegel gates ({@link #poort}: grey glass on flight A of each floor's stair up).</li>
 *   <li><b>The light language</b> ({@link #lamp}): 16 waxed copper bulbs in the wall of every floor. In the silence the raid has
 *       no cast bars and no sounds: an attack is told by WHICH lamps light (the side it comes from, all of them = the whole
 *       hall, blinking = an interrupt) and by the posters.</li>
 *   <li><b>The posters</b> ({@link #poster}): 8 boards per floor (paper-coloured text displays on the wall, facing the middle):
 *       Wijsneus' rules. The bosses put the rule of the next attack on them ("VERBODEN TE SPRINGEN", "AFSTAND HOUDEN", ...).</li>
 *   <li><b>Dead terrain</b> ({@link #dood}): Wijsneus points and the floor turns grey; {@link #herstelDood} puts the original
 *       blocks back (wipe, reset, clear).</li>
 * </ul>
 */
public final class Z7RaidBouw {
    public static final int VERSIE = 1;
    public static final Identifier TEMPLATE = Guhs.id("vadsrijk/zone7/raid_wijstoren");
    public static final BlockState POORT = Blocks.GRAY_STAINED_GLASS.defaultBlockState();
    public static final BlockState DOOD = Blocks.GRAY_CONCRETE.defaultBlockState();
    public static final String TAG = "guhs_z7raid_poster";
    /** Poster colours (background ARGB). */
    public static final int PAPIER = 0xF0E8DCC0, PAPIER_ROOD = 0xF0F0B0A8, PAPIER_GRIJS = 0xF0B8B8C0, PAPIER_ROZE = 0xF0FFC8E8;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static long volgendeKijk;
    /** The floor blocks turned grey by Wijsneus (original states). */
    static final Map<BlockPos, BlockState> DOOD_OUD = new HashMap<>();

    private Z7RaidBouw() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && e.loadedFromDisk() && e.getEntity().entityTags().contains(TAG)) {
                e.setCanceled(true);   // a poster never comes back from disk: the boss writes fresh ones
            }
        });
    }

    static void tick(ServerLevel sl) {
        long nu = sl.getGameTime();
        if (nu < volgendeKijk) {
            return;
        }
        volgendeKijk = nu + 100;
        if (Z7RaidData.get(sl.getServer()).bouwVersie >= VERSIE) {
            return;
        }
        BlockPos a = Z7RaidPlekken.anker();
        for (ServerPlayer p : sl.players()) {
            if (p.blockPosition().distSqr(a) < 160 * 160) {
                plaats(sl);
                return;
            }
        }
    }

    public static boolean plaats(ServerLevel sl) {
        if (!zetTemplate(sl)) {
            return false;
        }
        Z7RaidData d = Z7RaidData.get(sl.getServer());
        d.zet(() -> d.bouwVersie = VERSIE);
        LOG.info("Z7-RAID: wijstoren v{} placed at {}", VERSIE, Z7RaidPlekken.anker().offset(Z7RaidPlekken.TEMPLATE_MIN));
        return true;
    }

    static boolean zetTemplate(ServerLevel sl) {
        Optional<StructureTemplate> t = sl.getStructureManager().get(TEMPLATE);
        if (t.isEmpty()) {
            LOG.warn("Z7-RAID: template {} missing", TEMPLATE);
            return false;
        }
        StructureTemplate tpl = t.get();
        BlockPos hoek = Z7RaidPlekken.anker().offset(Z7RaidPlekken.TEMPLATE_MIN);
        var maat = tpl.getSize();
        for (int cx = hoek.getX() >> 4; cx <= (hoek.getX() + maat.getX()) >> 4; cx++) {
            for (int cz = hoek.getZ() >> 4; cz <= (hoek.getZ() + maat.getZ()) >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }
        BoundingBox doos = new BoundingBox(hoek.getX(), hoek.getY(), hoek.getZ(), hoek.getX() + maat.getX() - 1, hoek.getY() + maat.getY() - 1,
                hoek.getZ() + maat.getZ() - 1);
        StructurePlaceSettings s = new StructurePlaceSettings().setBoundingBox(doos).setIgnoreEntities(true).setKnownShape(true);
        tpl.placeInWorld(sl, hoek, hoek, s, sl.getRandom(), 2);
        DOOD_OUD.clear();
        return true;
    }

    // ---- gates -----------------------------------------------------------------------------------------------------------------

    public static void poort(ServerLevel sl, int k, boolean dicht) {
        BlockPos[] l = Z7RaidPlekken.poortBlokken(k);
        for (BlockPos b : l) {
            BlockState nu = sl.getBlockState(b);
            if (dicht && nu.isAir()) {
                sl.setBlock(b, POORT, 3);
            } else if (!dicht && nu.is(Blocks.GRAY_STAINED_GLASS)) {
                sl.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        if (!dicht) {
            BlockPos m = l[1];
            Vfx.deeltjes(sl, Deeltje.CONFETTI, Vec3.atCenterOf(m), 40, 0xFF8AD0, 1.2, 0.08);
            sl.playSound(null, m, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2f, 1.2f);
        }
    }

    public static boolean poortOpen(ServerLevel sl, int k) {
        return sl.getBlockState(Z7RaidPlekken.poortBlokken(k)[1]).isAir();
    }

    // ---- the light language --------------------------------------------------------------------------------------------------

    /** Lamp i of floor k on/off. Returns false when the block there is no copper bulb (template missing, gametest). */
    public static boolean lamp(ServerLevel sl, int k, int i, boolean aan) {
        BlockPos b = Z7RaidPlekken.lamp(k, Math.floorMod(i, Z7RaidPlekken.LAMPEN));
        if (!sl.hasChunkAt(b)) {
            return false;
        }
        BlockState s = sl.getBlockState(b);
        if (!s.hasProperty(BlockStateProperties.LIT)) {
            return false;
        }
        if (s.getValue(BlockStateProperties.LIT) != aan) {
            sl.setBlock(b, s.setValue(BlockStateProperties.LIT, aan), 2);
        }
        return true;
    }

    public static void lampen(ServerLevel sl, int k, boolean aan) {
        for (int i = 0; i < Z7RaidPlekken.LAMPEN; i++) {
            lamp(sl, k, i, aan);
        }
    }

    /** Only the lamps within {@code breedte} radians of {@code hoek} on (the rest off): "it comes from there". */
    public static void sector(ServerLevel sl, int k, double hoek, double breedte) {
        for (int i = 0; i < Z7RaidPlekken.LAMPEN; i++) {
            double d = Math.abs(Math.atan2(Math.sin(Z7RaidPlekken.lampHoek(i) - hoek), Math.cos(Z7RaidPlekken.lampHoek(i) - hoek)));
            lamp(sl, k, i, d <= breedte);
        }
    }

    /** Every other lamp (a pattern: "interrupt it!"); {@code even} flips which half. */
    public static void om(ServerLevel sl, int k, boolean even) {
        for (int i = 0; i < Z7RaidPlekken.LAMPEN; i++) {
            lamp(sl, k, i, (i % 2 == 0) == even);
        }
    }

    public static boolean lampAan(ServerLevel sl, int k, int i) {
        BlockState s = sl.getBlockState(Z7RaidPlekken.lamp(k, i));
        return s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT);
    }

    // ---- posters -------------------------------------------------------------------------------------------------------------

    /** Writes poster i of floor k (replaces the old one). */
    public static void poster(ServerLevel sl, int k, int i, Component tekst, int achtergrond) {
        Vec3 p = Z7RaidPlekken.poster(k, i);
        BlockPos bp = BlockPos.containing(p);
        if (!sl.hasChunkAt(bp)) {
            return;
        }
        posterWeg(sl, k, i);
        Display.TextDisplay d = EntityType.TEXT_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
        if (d == null) {
            return;
        }
        CompoundTag tag = nl.juiced.guhs.storage.Nbt.saveWithoutId(d);
        tag.put("text", ComponentSerialization.CODEC.encodeStart(sl.registryAccess().createSerializationContext(NbtOps.INSTANCE), tekst).getOrThrow());
        tag.putInt("background", achtergrond);
        tag.putString("billboard", "fixed");
        tag.putBoolean("shadow", false);
        tag.putFloat("view_range", 2f);
        tag.putInt("line_width", 120);
        CompoundTag licht = new CompoundTag();
        licht.putInt("block", 15);
        licht.putInt("sky", 15);
        tag.put("brightness", licht);
        CompoundTag tr = new CompoundTag();
        tr.put("translation", floats(0, 0, 0));
        tr.put("left_rotation", floats(0, 0, 0, 1));
        tr.put("scale", floats(1.6f, 1.6f, 1.6f));
        tr.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", tr);
        nl.juiced.guhs.storage.Nbt.load(d, tag);
        // face the middle: a text display's front looks along +z for yaw 0
        double a = Z7RaidPlekken.posterHoek(i);
        float yaw = (float) Math.toDegrees(Math.atan2(Math.cos(a), -Math.sin(a)));
        d.snapTo(p.x, p.y, p.z, yaw, 0);
        d.addTag(TAG);
        d.addTag(TAG + "_" + k + "_" + i);
        sl.addFreshEntity(d);
    }

    public static void posterWeg(ServerLevel sl, int k, int i) {
        Vec3 p = Z7RaidPlekken.poster(k, i);
        for (Display.TextDisplay oud : sl.getEntitiesOfClass(Display.TextDisplay.class, new AABB(BlockPos.containing(p)).inflate(2),
                e -> e.entityTags().contains(TAG + "_" + k + "_" + i))) {
            oud.discard();
        }
    }

    /** All 8 posters of floor k show the same rule (the boss's next attack). */
    public static void posters(ServerLevel sl, int k, Component tekst, int achtergrond) {
        for (int i = 0; i < Z7RaidPlekken.POSTERS; i++) {
            poster(sl, k, i, tekst, achtergrond);
        }
    }

    /** The idle posters of a floor: Wijsneus' house rules (lang {@code vadsrijk.z7raid.regel.rust.<0..7>}). */
    public static void rustPosters(ServerLevel sl, int k) {
        for (int i = 0; i < Z7RaidPlekken.POSTERS; i++) {
            poster(sl, k, i, Component.translatable("vadsrijk.z7raid.regel.rust." + i).withColor(0x30303A), PAPIER);
        }
    }

    public static int telPosters(ServerLevel sl, int k) {
        BlockPos m = Z7RaidPlekken.midden(k);
        return sl.getEntitiesOfClass(Display.TextDisplay.class, new AABB(m).inflate(26, 6, 26), e -> e.entityTags().contains(TAG)).size();
    }

    public static void allePostersWeg(ServerLevel sl) {
        BlockPos a = Z7RaidPlekken.anker();
        if (!sl.hasChunkAt(a)) {
            return;
        }
        for (Display.TextDisplay oud : sl.getEntitiesOfClass(Display.TextDisplay.class, new AABB(a).inflate(30, 50, 30), e -> e.entityTags().contains(TAG))) {
            oud.discard();
        }
    }

    private static ListTag floats(float... f) {
        ListTag l = new ListTag();
        for (float v : f) {
            l.add(FloatTag.valueOf(v));
        }
        return l;
    }

    // ---- dead terrain ----------------------------------------------------------------------------------------------------------

    /** The floor under a circle turns grey (dead terrain); the old blocks are remembered. Returns the cells changed. */
    public static int dood(ServerLevel sl, Vec3 midden, double r) {
        int n = 0;
        int y = (int) Math.floor(midden.y) - 1;
        for (int x = (int) Math.floor(midden.x - r); x <= (int) Math.floor(midden.x + r); x++) {
            for (int z = (int) Math.floor(midden.z - r); z <= (int) Math.floor(midden.z + r); z++) {
                double dx = x + 0.5 - midden.x, dz = z + 0.5 - midden.z;
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                BlockPos b = new BlockPos(x, y, z);
                BlockState s = sl.getBlockState(b);
                if (s.isAir() || s.equals(DOOD) || !s.isCollisionShapeFullBlock(sl, b)) {
                    continue;
                }
                DOOD_OUD.putIfAbsent(b.immutable(), s);
                sl.setBlock(b, DOOD, 2);
                n++;
            }
        }
        return n;
    }

    public static int herstelDood(ServerLevel sl) {
        int n = 0;
        for (Map.Entry<BlockPos, BlockState> e : List.copyOf(DOOD_OUD.entrySet())) {
            if (sl.hasChunkAt(e.getKey()) && sl.getBlockState(e.getKey()).equals(DOOD)) {
                sl.setBlock(e.getKey(), e.getValue(), 2);
                n++;
            }
        }
        DOOD_OUD.clear();
        return n;
    }

    /** Puts every floor back as it was at a start: gates closed, lamps out, posters to the house rules, dead terrain gone. */
    static void reset(ServerLevel sl) {
        herstelDood(sl);
        for (int k = 0; k < Z7RaidPlekken.VERDIEPINGEN; k++) {
            poort(sl, k, true);
        }
        for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
            lampen(sl, k, false);
            rustPosters(sl, k);
        }
    }
}
