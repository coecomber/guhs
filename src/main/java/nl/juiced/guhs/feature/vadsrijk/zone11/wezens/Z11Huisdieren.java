package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierEntity;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * The five pets of Het Keizerrijk (SPELEN11 3), purely cosmetic, each with one little trick; the always-on bonus is a row in
 * {@code huisdieren.AltijdBonus}. The quests give them with the action {@code zone11_huisdier:<id>} (the story slice calls it).
 * <ul>
 *   <li>Bloeilammetje: where it stands still, little flowers grow for a few counts; bleats off key when you jump;</li>
 *   <li>Pompmuisje: runs rounds about you when you run; stands still when you stand still and turns its tap (a drop comes out);</li>
 *   <li>Stempelpootje: stamps little hearts on the ground behind you (they fade); now and then it stamps your shoe;</li>
 *   <li>Kleurvlekje: takes the colour of the block it sits on; jumps on your shoulder when you stand still;</li>
 *   <li>Roze Maantje: floats above your head; glows softly at night (a glowing texture, no real light); blinks when you give something away.</li>
 * </ul>
 */
public final class Z11Huisdieren {
    public static final String LAMMETJE = "bloeilammetje", MUISJE = "pompmuisje", POOTJE = "stempelpootje", VLEKJE = "kleurvlekje", MAANTJE = "roze_maantje";
    public static final List<String> IDS = List.of(LAMMETJE, MUISJE, POOTJE, VLEKJE, MAANTJE);
    public static final int STIL = 100;
    public static final List<Huisdier> HUISDIEREN = List.of(pet(LAMMETJE, 0.72f, false), pet(MUISJE, 0.8f, false), pet(POOTJE, 0.8f, false),
            pet(VLEKJE, 0.9f, false), pet(MAANTJE, 0.7f, true));
    private static final Map<UUID, Vec3> PLEK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> STIL_T = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SPRONGEN = new ConcurrentHashMap<>();
    private static boolean geregistreerd;

    private Z11Huisdieren() {
    }

    private static Huisdier pet(String id, float schaal, boolean gloed) {
        String pad = "vadsrijk/zone11/wezens/huisdier_" + id;
        return Huisdieren.registreer(new Huisdier(id, "guhs:vr_zone11_huisdier_" + id, pad, "textures/" + pad + ".png", pad, schaal,
                gloed ? "textures/" + pad + "_glowmask.png" : null));
    }

    @Nullable
    public static String id(String woord) {
        String w = "maantje".equals(woord) ? MAANTJE : woord;
        return IDS.contains(w) ? w : null;
    }

    static void register() {
        QuestMotor.ACTIES.put(Z11Ids.ACTIE_HUISDIER, (p, woord) -> {
            String id = id(woord);
            if (id == null) {
                org.slf4j.LoggerFactory.getLogger("guhs/zone11wezens").warn("zone11_huisdier: unknown pet {}", woord);
                return;
            }
            Huisdieren.geef(p, id);
        });
        if (geregistreerd) {
            return;
        }
        geregistreerd = true;
        HuisdierEntity.ZELFSTANDIG.add(Z11Huisdieren::zelf);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 10 == 6) {
                for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
                    kunstje(p);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            PLEK.remove(e.getEntity().getUUID());
            STIL_T.remove(e.getEntity().getUUID());
            SPRONGEN.remove(e.getEntity().getUUID());
        });
    }

    public static int stil(ServerPlayer p) {
        return STIL_T.getOrDefault(p.getUUID(), 0);
    }

    /** The colour spot on your shoulder while you stand still; the pink moon always above your head; the pump mouse's rounds. */
    private static boolean zelf(HuisdierEntity h) {
        String s = h.soortId();
        if (!IDS.contains(s) || !(h.level() instanceof ServerLevel sl) || !(sl.getPlayerByUUID(h.eigenaar()) instanceof ServerPlayer p)
                || Huisdieren.uit(p) != h || p.isSpectator()) {
            return false;
        }
        if (MAANTJE.equals(s)) {
            double t = h.tickCount * 0.08;
            h.getNavigation().stop();
            h.snapTo(p.getX() + Math.cos(t) * 0.3, p.getY() + 2.35 + Math.sin(h.tickCount * 0.1) * 0.08, p.getZ() + Math.sin(t) * 0.3, p.getYRot(), 0);
            h.setDeltaMovement(Vec3.ZERO);
            h.resetFallDistance();
            return true;
        }
        if (VLEKJE.equals(s) && stil(p) >= STIL) {
            double a = Math.toRadians(p.getYRot());
            h.getNavigation().stop();
            h.snapTo(p.getX() + Math.cos(a) * 0.38, p.getY() + 1.45, p.getZ() + Math.sin(a) * 0.38, p.getYRot(), 0);
            h.setDeltaMovement(Vec3.ZERO);
            h.resetFallDistance();
            return true;
        }
        if (MUISJE.equals(s) && p.isSprinting()) {
            double t = h.tickCount * 0.25;
            h.getNavigation().moveTo(p.getX() + Math.cos(t) * 2.2, p.getY(), p.getZ() + Math.sin(t) * 2.2, 1.6);
            return true;
        }
        return false;
    }

    private static void kunstje(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl)) {
            return;
        }
        Vec3 nu = p.position(), was = PLEK.put(p.getUUID(), nu);
        STIL_T.merge(p.getUUID(), 10, (a, b) -> was != null && was.distanceToSqr(nu) < 0.01 ? a + b : 0);
        int sprongen = p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
        Integer vorig = SPRONGEN.put(p.getUUID(), sprongen);
        HuisdierEntity h = Huisdieren.uit(p);
        if (h == null || !IDS.contains(h.soortId())) {
            return;
        }
        var r = p.getRandom();
        boolean stilH = h.getDeltaMovement().horizontalDistanceSqr() < 0.0004;
        switch (h.soortId()) {
            case LAMMETJE -> {
                if (stilH && r.nextInt(2) == 0) {
                    sl.sendParticles(new DustParticleOptions(r.nextBoolean() ? 0xFFB0D8 : 0xFFF0A0, 0.8f), h.getX(), h.getY() + 0.05, h.getZ(), 3, 0.5, 0, 0.5, 0);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, h.getX(), h.getY() + 0.1, h.getZ(), 1, 0.4, 0, 0.4, 0);
                }
                if (vorig != null && sprongen > vorig) {
                    sl.playSound(null, h.blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 0.7f, 1.6f + r.nextFloat() * 0.3f);   // (off key)
                }
            }
            case MUISJE -> {
                if (stil(p) >= 30 && r.nextInt(12) == 0) {
                    sl.sendParticles(ParticleTypes.DRIPPING_WATER, h.getX(), h.getY() + 0.7, h.getZ(), 1, 0.05, 0, 0.05, 0);
                }
            }
            case POOTJE -> {
                if (!stilH && r.nextInt(2) == 0) {
                    Vec3 achter = h.position().subtract(h.getDeltaMovement().normalize().scale(0.4));
                    sl.sendParticles(new DustParticleOptions(0xFF6FB4, 1.1f), achter.x, h.getY() + 0.03, achter.z, 2, 0.06, 0, 0.06, 0);
                }
                if (r.nextInt(400) == 0) {
                    p.sendSystemMessage(Component.translatable(Z11WezensRegistry.KEY + "huisdier.schoen").withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
            case VLEKJE -> {
                BlockPos onder = h.blockPosition().below();
                BlockState b = sl.getBlockState(onder);
                if (!b.isAir() && r.nextInt(2) == 0) {
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), h.getX(), h.getY() + 0.3, h.getZ(), 2, 0.12, 0.1, 0.12, 0);
                }
            }
            case MAANTJE -> {
                if (sl.isDarkOutside() && r.nextInt(4) == 0) {
                    sl.sendParticles(new DustParticleOptions(0xFFB0D8, 0.6f), h.getX(), h.getY() + 0.3, h.getZ(), 1, 0.15, 0.1, 0.15, 0);
                }
            }
            default -> {
            }
        }
    }

    /** The pink moon blinks when you give something away (Z11Beestjes, the Geefmandje). */
    public static void gaf(ServerPlayer p) {
        HuisdierEntity h = Huisdieren.uit(p);
        if (h != null && MAANTJE.equals(h.soortId()) && p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, h.getX(), h.getY() + 0.3, h.getZ(), 4, 0.15, 0.15, 0.15, 0.02);
        }
    }
}
