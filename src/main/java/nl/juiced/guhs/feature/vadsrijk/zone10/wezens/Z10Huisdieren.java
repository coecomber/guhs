package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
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
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.BergWezens;

/**
 * The five pets of De Holle Berg (SPELEN10 6), purely cosmetic, each with one little trick; the always-on bonus is a row in
 * {@code huisdieren.AltijdBonus}. The quests give them with the action {@code zone10_huisdier:<id>} (the story slice calls it). The glow
 * worm is called LICHTPITJE: "Glimwormpje" is already the name of two creatures of the mod (the name check, BESLOTEN S2); the action still
 * understands {@code glimwormpje}.
 * <ul>
 *   <li>Mijnkanarie: sings along when someone is near you; stand still for a while and it sleeps in your hat;</li>
 *   <li>Lichtpitje: glows brighter in the dark; crawls to your lantern when you hold one;</li>
 *   <li>Kristalslakje: a glitter trail for a few counts; now and then it sings an A, off key;</li>
 *   <li>Grotvleermuisje: hangs upside down from your head when you stand still; sometimes it pinches "something warm" (a sock);</li>
 *   <li>Salamandertje: lies down by warm blocks (a campfire, lava at a safe distance) and sighs; leaves warm little footprints.</li>
 * </ul>
 */
public final class Z10Huisdieren {
    public static final String KANARIE = "mijnkanarie", LICHTPITJE = "lichtpitje", SLAKJE = "kristalslakje", VLEERMUISJE = "grotvleermuisje",
            SALAMANDERTJE = "salamandertje";
    /** The old working name the quests may still use. */
    public static final String GLIMWORMPJE = "glimwormpje";
    public static final List<String> IDS = List.of(KANARIE, LICHTPITJE, SLAKJE, VLEERMUISJE, SALAMANDERTJE);
    /** Standing still this long (ticks) = the canary sleeps in your hat, the little bat hangs from your head. */
    public static final int STIL = 100;
    public static final List<Huisdier> HUISDIEREN = List.of(pet(KANARIE, 0.62f, false), pet(LICHTPITJE, 0.8f, true), pet(SLAKJE, 0.75f, true),
            pet(VLEERMUISJE, 0.62f, false), pet(SALAMANDERTJE, 1.0f, false));
    private static final Map<UUID, Vec3> PLEK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> STIL_T = new ConcurrentHashMap<>();
    private static boolean geregistreerd;

    private Z10Huisdieren() {
    }

    private static Huisdier pet(String id, float schaal, boolean gloed) {
        String pad = "vadsrijk/zone10/wezens/huisdier_" + id;
        return Huisdieren.registreer(new Huisdier(id, "guhs:vr_zone10_huisdier_" + id, pad, "textures/" + pad + ".png", pad, schaal,
                gloed ? "textures/" + pad + "_glowmask.png" : null));
    }

    /** The pet id for a quest's word ({@code glimwormpje} is Lichtpitje now); null when it is none of ours. */
    @Nullable
    public static String id(String woord) {
        String w = GLIMWORMPJE.equals(woord) ? LICHTPITJE : woord;
        return IDS.contains(w) ? w : null;
    }

    static void register() {
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_HUISDIER, (p, woord) -> {
            String id = id(woord);
            if (id == null) {
                org.slf4j.LoggerFactory.getLogger("guhs/zone10wezens").warn("zone10_huisdier: unknown pet {}", woord);
                return;
            }
            Huisdieren.geef(p, id);
        });
        if (geregistreerd) {
            return;
        }
        geregistreerd = true;
        HuisdierEntity.ZELFSTANDIG.add(Z10Huisdieren::opHoofd);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 10 == 4) {
                for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
                    kunstje(p);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            PLEK.remove(e.getEntity().getUUID());
            STIL_T.remove(e.getEntity().getUUID());
        });
    }

    /** How long (ticks, in steps of 10) this player has stood still. */
    public static int stil(ServerPlayer p) {
        return STIL_T.getOrDefault(p.getUUID(), 0);
    }

    /** The canary and the little bat sit on your head while you stand still (kern's follow logic is skipped then). */
    private static boolean opHoofd(HuisdierEntity h) {
        String s = h.soortId();
        if (!KANARIE.equals(s) && !VLEERMUISJE.equals(s) || !(h.level() instanceof ServerLevel sl) || !(sl.getPlayerByUUID(h.eigenaar()) instanceof ServerPlayer p)
                || Huisdieren.uit(p) != h || stil(p) < STIL || p.isSpectator()) {
            return false;
        }
        double op = VLEERMUISJE.equals(s) ? 1.75 : 1.95;
        h.getNavigation().stop();
        h.snapTo(p.getX(), p.getY() + op, p.getZ(), p.getYRot(), 0);
        h.setDeltaMovement(Vec3.ZERO);
        h.resetFallDistance();
        if (KANARIE.equals(s) && h.tickCount % 30 == 0) {
            sl.sendParticles(new DustParticleOptions(0xFFF2A0, 0.6f), p.getX(), p.getY() + 2.4, p.getZ(), 1, 0.1, 0.1, 0.1, 0);
        }
        return true;
    }

    private static void kunstje(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl)) {
            return;
        }
        Vec3 nu = p.position(), was = PLEK.put(p.getUUID(), nu);
        STIL_T.merge(p.getUUID(), 10, (a, b) -> was != null && was.distanceToSqr(nu) < 0.01 ? a + b : 0);
        HuisdierEntity h = Huisdieren.uit(p);
        if (h == null || !IDS.contains(h.soortId())) {
            return;
        }
        var r = p.getRandom();
        switch (h.soortId()) {
            case KANARIE -> {
                if (stil(p) < STIL && r.nextInt(80) == 0 && !sl.getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(8), q -> q != p).isEmpty()) {
                    sl.sendParticles(ParticleTypes.NOTE, h.getX(), h.getY() + 0.8, h.getZ(), 3, 0.3, 0.2, 0.3, 1);
                    sl.playSound(null, h.blockPosition(), SoundEvents.PARROT_AMBIENT, SoundSource.NEUTRAL, 0.6f, 1.8f);
                }
            }
            case LICHTPITJE -> {
                boolean donker = sl.getMaxLocalRawBrightness(h.blockPosition()) < 6;
                if (donker && r.nextInt(3) == 0) {
                    sl.sendParticles(new DustParticleOptions(0x7CC8FF, 0.8f), h.getX(), h.getY() + 0.3, h.getZ(), 2, 0.15, 0.1, 0.15, 0);
                }
                if (BergWezens.licht(p) && h.distanceTo(p) > 1.2) {
                    h.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 1.2);
                }
            }
            case SLAKJE -> {
                if (h.getDeltaMovement().horizontalDistanceSqr() > 0.0004) {
                    sl.sendParticles(new DustParticleOptions(0xFFB4E0, 0.7f), h.getX(), h.getY() + 0.05, h.getZ(), 2, 0.1, 0, 0.1, 0);
                    sl.sendParticles(ParticleTypes.WAX_ON, h.getX(), h.getY() + 0.1, h.getZ(), 1, 0.1, 0, 0.1, 0);
                }
                if (r.nextInt(160) == 0) {
                    sl.playSound(null, h.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.5f, 0.97f);   // (an A. Almost.)
                    sl.sendParticles(ParticleTypes.NOTE, h.getX(), h.getY() + 0.6, h.getZ(), 1, 0, 0, 0, 0.4);
                }
            }
            case VLEERMUISJE -> {
                if (stil(p) >= STIL && r.nextInt(240) == 0) {
                    p.sendSystemMessage(Component.translatable(Z10WezensRegistry.KEY + "huisdier.sok").withStyle(ChatFormatting.LIGHT_PURPLE));
                    sl.sendParticles(ParticleTypes.HEART, h.getX(), h.getY() + 0.5, h.getZ(), 1, 0.1, 0.1, 0.1, 0);
                }
            }
            case SALAMANDERTJE -> {
                if (h.getDeltaMovement().horizontalDistanceSqr() > 0.0004 && r.nextInt(2) == 0) {
                    sl.sendParticles(new DustParticleOptions(0xFF9A50, 0.6f), h.getX(), h.getY() + 0.03, h.getZ(), 1, 0.05, 0, 0.05, 0);
                }
                if (r.nextInt(30) == 0 && warmBij(sl, h.blockPosition())) {
                    sl.sendParticles(ParticleTypes.HEART, h.getX(), h.getY() + 0.4, h.getZ(), 1, 0.1, 0.1, 0.1, 0);
                    sl.playSound(null, h.blockPosition(), SoundEvents.FOX_SLEEP, SoundSource.NEUTRAL, 0.5f, 1.3f);
                }
            }
            default -> {
            }
        }
    }

    /** A campfire, lava or magma within 4 blocks (it lies down near it, never in it). */
    static boolean warmBij(ServerLevel sl, BlockPos c) {
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-4, -2, -4), c.offset(4, 2, 4))) {
            BlockState s = sl.getBlockState(b);
            if (s.is(BlockTags.CAMPFIRES) || s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.FIRE)) {
                return true;
            }
        }
        return false;
    }
}
