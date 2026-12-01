package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import nl.juiced.guhs.feature.vadsrijk.karakter.Karakter;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Zone 9, slice spelen: one little game of one player (no match, no score boards: those are part B on zone 8's game core). At most one at a
 * time; it claims {@link Z8SpelKern} so attacks, the Knuffelsprong, gliding and the mount key are quiet. {@link #klaar} is called exactly
 * once, whatever ends it: played out, walked off, log-out, faint, teleport (= too far away), dimension, scene, character switch, server stop.
 */
public abstract class Z9Taak {
    static final Logger LOG = LogUtils.getLogger();
    public static final String K = "vadsrijk.z9spelen.";
    private static final Map<UUID, Z9Taak> BEZIG = new ConcurrentHashMap<>();
    /** Who falls softly until this game time (or until he stands). */
    private static final Map<UUID, Long> ZACHT = new ConcurrentHashMap<>();
    private static boolean eenmaal;

    public final String spel;
    protected final Vec3 midden;
    protected final double straal;
    protected int tik;
    private boolean weg;

    protected Z9Taak(String spel, Vec3 midden, double straal) {
        this.spel = spel;
        this.midden = midden;
        this.straal = straal;
    }

    /** One tick; true = played to its end. */
    protected abstract boolean stap(ServerPlayer p);

    /** Cleans up (always called, exactly once). */
    protected void klaar(ServerPlayer p, Z9Stop r) {
    }

    /** Just started. */
    protected void begin(ServerPlayer p) {
    }

    // ---- starting and stopping -----------------------------------------------------------------------------------------------------

    @Nullable
    public static Z9Taak van(Player p) {
        return BEZIG.get(p.getUUID());
    }

    public static boolean bezig(Player p) {
        return BEZIG.containsKey(p.getUUID());
    }

    public static boolean bezig(Player p, String spel) {
        Z9Taak t = van(p);
        return t != null && t.spel.equals(spel);
    }

    /** Why this player can't start a game now (a lang key), or null. */
    @Nullable
    public static String magNiet(ServerPlayer p) {
        if (bezig(p) || Z8SpelKern.bezig(p)) {
            return K + "bezig";
        }
        if (RijkScenes.bezig(p) || !p.isAlive() || p.isSpectator() || p.isPassenger()) {
            return K + "nu_niet";
        }
        return null;
    }

    public static boolean start(ServerPlayer p, Z9Taak t) {
        String nee = magNiet(p);
        if (nee != null) {
            p.sendOverlayMessage(Component.translatable(nee).withStyle(ChatFormatting.GOLD));
            return false;
        }
        if (!Z8SpelKern.begin(p, "z9_" + t.spel)) {
            return false;
        }
        BEZIG.put(p.getUUID(), t);
        try {
            t.begin(p);
        } catch (RuntimeException ex) {
            LOG.warn("z9 spelen: {} did not start", t.spel, ex);
            stop(p, Z9Stop.FOUT);
            return false;
        }
        return bezig(p);
    }

    public static void stop(ServerPlayer p, Z9Stop r) {
        Z9Taak t = BEZIG.remove(p.getUUID());
        if (t == null) {
            return;
        }
        Z8SpelKern.einde(p.getUUID());
        if (!t.weg) {
            t.weg = true;
            try {
                t.klaar(p, r);
            } catch (RuntimeException ex) {
                LOG.warn("z9 spelen: {} did not end cleanly ({})", t.spel, r, ex);
            }
        }
    }

    /** Everything of this player, whatever it is. */
    public static void stopAlles(ServerPlayer p, Z9Stop r) {
        stop(p, r);
        Z9Effect.stopAlles(p, r);
    }

    // ---- soft landings ---------------------------------------------------------------------------------------------------------------

    /** No fall damage for the next fall (within {@code ticks}). */
    public static void zacht(ServerPlayer p, int ticks) {
        ZACHT.put(p.getUUID(), p.level().getGameTime() + ticks);
        p.resetFallDistance();
    }

    public static boolean valtZacht(ServerPlayer p) {
        Long t = ZACHT.get(p.getUUID());
        return t != null && p.level().getGameTime() <= t;
    }

    // ---- the tick --------------------------------------------------------------------------------------------------------------------

    /** (Z9SpelenRegistry, once) */
    public static synchronized void init() {
        if (eenmaal) {
            return;
        }
        eenmaal = true;
        nl.juiced.guhs.world.TikWacht.post("Z9Taak", e -> tick(e.getServer()));
        Haken.FLAUW.add(p -> stopAlles(p, Z9Stop.FLAUW));
        Haken.BINNEN.add((p, in) -> {
            if (!in) {
                stopAlles(p, Z9Stop.DIMENSIE);
            }
        });
        Karakter.VOOR_WISSEL.add(p -> stopAlles(p, Z9Stop.PERSONAGE));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stopAlles(p, Z9Stop.UITGELOGD);
                ZACHT.remove(p.getUUID());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stopAlles(p, Z9Stop.DIMENSIE);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
                stopAlles(p, Z9Stop.SERVER);
            }
            BEZIG.clear();
            ZACHT.clear();
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && valtZacht(p)) {
                e.setDistance(0);
                e.setDamageMultiplier(0);
                ZACHT.remove(p.getUUID());
            }
        });
    }

    static void tick(MinecraftServer s) {
        for (Map.Entry<UUID, Z9Taak> e : new ArrayList<>(BEZIG.entrySet())) {
            ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
            if (p == null) {
                BEZIG.remove(e.getKey());
                Z8SpelKern.einde(e.getKey());
                continue;
            }
            stapVan(p, e.getValue());
        }
        Z9Effect.tick(s);
    }

    /** One tick of this player's game (also for tests). */
    public static void stapVan(ServerPlayer p, Z9Taak t) {
        if (!p.isAlive()) {
            stop(p, Z9Stop.FLAUW);
            return;
        }
        if (RijkScenes.bezig(p)) {
            stop(p, Z9Stop.SCENE);
            return;
        }
        double dx = p.getX() - t.midden.x, dz = p.getZ() - t.midden.z;
        if (dx * dx + dz * dz > t.straal * t.straal || Math.abs(p.getY() - t.midden.y) > t.straal + 30) {
            stop(p, Z9Stop.WEG);
            return;
        }
        t.tik++;
        boolean af;
        try {
            af = t.stap(p);
        } catch (RuntimeException ex) {
            LOG.warn("z9 spelen: {} stopped", t.spel, ex);
            stop(p, Z9Stop.FOUT);
            return;
        }
        if (af) {
            stop(p, Z9Stop.KLAAR);
        }
    }

    // ---- small helpers -----------------------------------------------------------------------------------------------------------------

    public static ServerLevel level(ServerPlayer p) {
        return (ServerLevel) p.level();
    }

    public static void balk(ServerPlayer p, Component c) {
        p.sendOverlayMessage(c);
    }

    public static void balk(ServerPlayer p, String sleutel, Object... args) {
        p.sendOverlayMessage(Component.translatable(K + sleutel, args).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public static void zeg(ServerPlayer p, String sleutel, Object... args) {
        p.sendSystemMessage(Component.translatable(K + sleutel, args).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** A sound only this player hears. */
    public static void geluid(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> s, float volume, float toon) {
        try {
            if (p.connection != null) {
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(s, net.minecraft.sounds.SoundSource.RECORDS, p.getX(), p.getY(), p.getZ(),
                        volume, toon, p.getRandom().nextLong()));
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }

    public static void geluid(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float volume, float toon) {
        geluid(p, net.minecraft.core.Holder.direct(s), volume, toon);
    }

    /** Particles only this player sees. */
    public static void vonk(ServerPlayer p, net.minecraft.core.particles.ParticleOptions o, Vec3 v, int n, double spreiding, double snel) {
        try {
            level(p).sendParticles(p, o, true, true, v.x, v.y, v.z, n, spreiding, spreiding, spreiding, snel);
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }

    public static void zetNeer(ServerPlayer p, Vec3 v, float yaw) {
        p.stopRiding();
        p.teleportTo(level(p), v.x, v.y, v.z, java.util.Set.of(), yaw, 0, false);
        p.resetFallDistance();
    }

    /** Ticks as "1:02,4" or "12,3". */
    public static String tijd(int ticks) {
        int t = ticks / 2;
        return t >= 600 ? (t / 600) + ":" + String.format("%02d,%d", t / 10 % 60, t % 10) : (t / 10) + "," + (t % 10);
    }

    /** (tests) any world is good. */
    public static boolean test;

    public static boolean inRijk(Level l) {
        return test || nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk.in(l);
    }
}
