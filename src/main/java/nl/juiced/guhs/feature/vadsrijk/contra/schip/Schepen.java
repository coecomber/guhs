package nl.juiced.guhs.feature.vadsrijk.contra.schip;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlok;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraBlokEntity;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraSoort;
import nl.juiced.guhs.feature.vadsrijk.contra.Contrapties;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * VW-SCHIP: the Vadsschip's registry and server logic. Its anchor is a {@code guhs:vw_contraptie[soort=vadsschip]} in the middle
 * of the berth (the water surface), facing the open sea; the anchor's block entity keeps one ship alive ({@link #ankerTik}).
 * Route: the world slice's waypoints ({@code vadsschip_route_<n>} in Z7WereldPlekken, else the ZONE7_PLEKKEN values), turned with
 * the facing for a preview anywhere.
 */
public final class Schepen {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<Vadsschip>> SCHIP = ENTITY_TYPES.register("vw_vadsschip",
            () -> EntityType.Builder.<Vadsschip>of(Vadsschip::new, MobCategory.MISC).sized(2f, 2f).noSummon().noSave().fireImmune()
                    .clientTrackingRange(16).updateInterval(40)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vw_vadsschip"))));

    /** The Noordhaven berth and route as the world slice wrote them (ZONE7_PLEKKEN.md), facing north. */
    static final BlockPos LIGPLAATS = new BlockPos(3900, 62, -2034);
    private static final int[][] ROUTE = {{0, -38}, {4, -98}, {18, -168}, {40, -228}, {60, -266}};

    /** (server) the ship of each anchor. */
    private static final Map<Long, Vadsschip> SCHEPEN = new ConcurrentHashMap<>();
    private static final Map<Long, Vaarroute> ROUTES = new ConcurrentHashMap<>();

    private Schepen() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }

    /** The real berth anchor (from the world slice, else the planned spot). */
    public static BlockPos ligplaats() {
        BlockPos p = Z7WereldPlekken.plek("anker_vadsschip");
        return p != null ? p : LIGPLAATS;
    }

    /** The route of the ship of this anchor (cached; both sides). */
    public static Vaarroute route(BlockPos anker, Direction richting) {
        return ROUTES.computeIfAbsent(anker.asLong() * 4 + richting.get2DDataValue(), k -> new Vaarroute(punten(anker, richting)));
    }

    private static List<Vec2> punten(BlockPos anker, Direction richting) {
        List<Vec2> l = new ArrayList<>();
        l.add(new Vec2(0, 0));
        if (anker.equals(ligplaats())) {
            for (int i = 1; i < 20; i++) {
                BlockPos p = Z7WereldPlekken.plek("vadsschip_route_" + i);
                if (p == null) {
                    break;
                }
                l.add(new Vec2(p.getX() - anker.getX(), p.getZ() - anker.getZ()));
            }
            if (l.size() >= 3) {
                return l;
            }
            l.subList(1, l.size()).clear();
        }
        for (int[] r : ROUTE) {
            float x = r[0], z = r[1];
            switch (richting) {
                case SOUTH -> l.add(new Vec2(-x, -z));
                case EAST -> l.add(new Vec2(-z, x));
                case WEST -> l.add(new Vec2(z, -x));
                default -> l.add(new Vec2(x, z));
            }
        }
        return l;
    }

    /** The period in ticks: the configured one, but always room for the whole trip plus a minute at the berth. */
    static int periodeTicks(SchipData d, Vaarroute r) {
        return Math.max(d.periode, (int) Math.ceil(Vaarroute.VERTREK + r.duur + 60)) * 20;
    }

    // ---- server --------------------------------------------------------------------------------------------------------------

    /** The anchor's block entity ticker (server, only for soort vadsschip): keep one ship, where the clock says. */
    public static void ankerTik(Level level, BlockPos pos, BlockState state, ContraBlokEntity be) {
        if (!(level instanceof ServerLevel sl) || (level.getGameTime() + pos.hashCode()) % 20 != 0) {
            return;
        }
        long sleutel = pos.asLong();
        Vadsschip s = SCHEPEN.get(sleutel);
        if (s != null && !s.isRemoved()) {
            return;
        }
        Direction richting = state.getValue(ContraBlok.FACING);
        Vaarroute r = route(pos, richting);
        SchipData d = SchipData.get(sl.getServer());
        int p = periodeTicks(d, r);
        double f = Math.floorMod(sl.getGameTime() - d.start, (long) p) / 20.0;
        Vaarroute.Stand st = r.stand((float) f);
        Vec3 plek = new Vec3(pos.getX() + 0.5 + st.x(), pos.getY() + 1.0, pos.getZ() + 0.5 + st.z());
        if (!sl.isLoaded(BlockPos.containing(plek))) {
            return;
        }
        Vadsschip nieuw = SCHIP.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (nieuw == null) {
            return;
        }
        nieuw.zet(pos, richting);
        nieuw.zetKlok(d.start, p);
        nieuw.snapTo(plek.x, plek.y, plek.z, st.yaw(), 0);
        sl.addFreshEntity(nieuw);
        SCHEPEN.put(sleutel, nieuw);
    }

    /** Every tick of a ship on the server: its clock, its anchor, and everyone off before it leaves. */
    static void schipTik(Vadsschip s) {
        if (!(s.level() instanceof ServerLevel sl)) {
            return;
        }
        Vaarroute r = route(s.anker(), s.richting());
        if (s.tickCount % 20 == 0) {
            SchipData d = SchipData.get(sl.getServer());
            s.zetKlok(d.start, periodeTicks(d, r));
        }
        if (s.tickCount % 100 == 0 && sl.isLoaded(s.anker())) {
            BlockState a = sl.getBlockState(s.anker());
            if (!a.is(Contrapties.BLOK.get()) || a.getValue(ContraBlok.SOORT) != ContraSoort.VADSSCHIP) {
                s.discard();
                return;
            }
            SCHEPEN.putIfAbsent(s.anker().asLong(), s);
        }
        float t = s.tijd(0);
        if (t >= 1.0f && t < 1.6f && s.tickCount % 5 == 0) {
            vanBoord(sl, s);
        }
    }

    /** Everybody standing on the ship goes to the quay (just before it casts off). */
    static void vanBoord(ServerLevel sl, Vadsschip s) {
        AABB dek = new AABB(s.getX() - 18, s.getY() - 2, s.getZ() - 18, s.getX() + 18, s.getY() + 6, s.getZ() + 18);
        float r = -s.getYRot() * Mth.DEG_TO_RAD;
        Vec3 kade = s.position().add(new Vec3(-12.5, Vadsschip.DEK, -6).yRot(r));
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, dek)) {
            Vec3 lokaal = p.position().subtract(s.position()).yRot(-r);
            boolean aanBoord = Math.abs(lokaal.x) < 4.8 && Math.abs(lokaal.z) < 16.5 && lokaal.y > 0.5 && lokaal.y < 6;
            boolean opDePlank = lokaal.x < -4.4 && lokaal.x > -11 && Math.abs(lokaal.z + 6) < 1.4 && lokaal.y > 0.5 && lokaal.y < 3;
            if (aanBoord || opDePlank) {
                p.teleportTo(kade.x, kade.y, kade.z);
                p.sendSystemMessage(Component.translatable(Contrapties.K + "schip.vanboord").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    /** Dev: every ship blows its horn and leaves now. */
    public static void vertrekNu(ServerLevel sl) {
        SchipData d = SchipData.get(sl.getServer());
        d.start = sl.getGameTime();
        d.setDirty();
    }

    /** Dev: seconds between two departures (at least 60; never shorter than a trip + a minute). */
    public static int interval(ServerLevel sl, int seconden) {
        SchipData d = SchipData.get(sl.getServer());
        long fase = sl.getGameTime() - d.start;
        d.periode = Math.max(60, seconden);
        d.start = sl.getGameTime() - Math.floorMod(fase, (long) d.periode * 20);
        d.setDirty();
        return periodeTicks(d, route(ligplaats(), Direction.NORTH)) / 20;
    }
}
