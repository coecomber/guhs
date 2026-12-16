package nl.juiced.guhs.feature.guhscape.kern;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied;

/**
 * Guhscape's kern: the dimension {@code guhs:guhscape}, the way in (the retro guh-pc's "Inloggen", {@code /guhs guhscape in})
 * and out, the inventory swap ({@link GsInventarisWissel}, by a reconciler on every dimension change, login, respawn and every
 * second), and the rules inside: no vanilla damage, hunger, attacking or item pick-ups (everything goes through
 * the click actions in game ticks), no other mobs.
 */
public final class GsKern {
    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, Guhs.id("guhscape"));

    private GsKern() {
    }

    /** Is this player in Guhscape? (Both sides: a dimension check.) */
    public static boolean isInGuhscape(@Nullable Player p) {
        return p != null && p.level().dimension() == DIM;
    }

    public static boolean in(@Nullable Level level) {
        return level != null && level.dimension() == DIM;
    }

    @Nullable
    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(DIM);
    }

    public static void register() {
        nl.juiced.guhs.world.TikWacht.post("GsTick", e -> GsTick.serverTick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                if (e.getFrom() == DIM || e.getTo() == DIM) {
                    GsTick.vergeet(p.getUUID());   // (golf 5, tp: also coming in, e.g. a vanilla /tp: a fresh walking state on the new spot)
                }
                verzoen(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                verzoen(p);
                if (isInGuhscape(p)) {
                    GsBeweging.zet(p, GsTick.loper(p).tile);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                verzoen(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                if (isInGuhscape(p)) {
                    onthoudPlek(p);
                }
                GsTick.vergeet(p.getUUID());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 7) {
                verzoen(p);
                if (isInGuhscape(p)) {
                    p.getFoodData().setFoodLevel(20);
                    if (p.getAbilities().flying) {
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();
                    }
                }
            }
        });
        // the rules inside
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (in(e.getEntity().level()) && e.getEntity() instanceof Player && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent e) -> {
            if (isInGuhscape(e.getEntity())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ItemEntityPickupEvent.Pre e) -> {
            if (isInGuhscape(e.getPlayer())) {
                e.setCanPickup(TriState.FALSE);   // (only by clicking: "Pakken")
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            Entity en = e.getEntity();
            if (in(e.getLevel()) && en instanceof Mob && !(en instanceof nl.juiced.guhs.feature.guhscape.gevecht.GsVechter) && !e.loadedFromDisk() && !nl.juiced.guhs.feature.guhscape.stad.GsStad.magErin(en)
                    && !(en instanceof nl.juiced.guhs.feature.guhscape.guhschool.GsGids)   // (golf 3 guhschool: the guides, also client side)
                    && !nl.juiced.guhs.feature.guhscape.skill.dorp.DorpFeature.magErin(en)) {   // (golf 3, skills-dorp: Mika's + stall owners, both sides)
                e.setCanceled(true);   // (no stray mobs: Guhscape has only its own creatures)
            }
        });
    }

    // =====================================================================================================================
    // in and out
    // =====================================================================================================================

    /** Why this player can't log in now, or null. */
    @Nullable
    static Component weigering(ServerPlayer p) {
        if (isInGuhscape(p)) {
            return Component.translatable("gui.guhs.guhscape.al_binnen");
        }
        if (nl.juiced.guhs.feature.vadsrijk.kern.Spelers.data(p).binnen) {
            return Component.translatable("gui.guhs.guhscape.niet_vanuit_vadsrijk");
        }
        if (nl.juiced.guhs.feature.guhpixel.Guhpixel.echt(p.level())) {
            return Component.translatable("gui.guhs.guhscape.niet_vanuit_guhpixel");
        }
        return null;
    }

    /** The "Inloggen" button / {@code /guhs guhscape in}. */
    public static boolean inloggen(ServerPlayer p) {
        Component nee = weigering(p);
        if (nee != null) {
            p.sendOverlayMessage(nee.copy().withStyle(ChatFormatting.GOLD));
            return false;
        }
        ServerLevel level = level(p.level().getServer());
        if (level == null) {
            p.sendOverlayMessage(Component.translatable("gui.guhs.guhscape.storing").withStyle(ChatFormatting.RED));
            return false;
        }
        GsTestgebied.zorg(level);
        nl.juiced.guhs.feature.guhscape.stad.GsStad.zorg(level);   // (slice stad: Knabbelstede stands)
        p.stopRiding();
        GsSpelerData d = GsSpelerData.van(p);
        CompoundTag t = new CompoundTag();
        t.putString("Dim", p.level().dimension().identifier().toString());
        t.putDouble("X", p.getX());
        t.putDouble("Y", p.getY());
        t.putDouble("Z", p.getZ());
        t.putFloat("Yaw", p.getYRot());
        t.putFloat("Pitch", p.getXRot());
        d.terug = t;
        BlockPos tile = null;
        if (d.ooitIngelogd && !d.plek.isEmpty()) {
            BlockPos b = BlockPos.of(d.plek.getLongOr("Tile", 0L));
            level.getChunk(b);   // (load it to check the tile)
            nl.juiced.guhs.feature.guhscape.wereld.lader.GsWereldLader.nu(level, b);   // (golf 4 lader: the world package's cells there stand)
            tile = GsPad.staanbaar(level, b) ? b : null;
        }
        boolean eerste = !d.ooitIngelogd;
        if (tile == null && eerste) {
            tile = nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.eersteStart(p, level);   // (golf 3 guhschool: a newcomer starts on the island)
        }
        if (tile == null) {
            tile = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);   // (first time / no valid tile: Knabbelstede's courtyard)
        }
        d.ooitIngelogd = true;
        Vec3 pos = GsBeweging.stand(level, tile);
        BlockPos eind = tile;
        p.teleport(new TeleportTransition(level, pos, Vec3.ZERO, nl.juiced.guhs.feature.guhscape.stad.GsStad.respawnYaw(), 0f, e -> {
        }));
        if (!isInGuhscape(p)) {
            return false;
        }
        verzoen(p);
        GsTick.vergeet(p.getUUID());
        GsBeweging.zet(p, eind);
        if (p.getAbilities().flying) {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        nl.juiced.guhs.feature.guhscape.bericht.GsBericht.stuur(p, eerste ? "gui.guhs.guhscape.welkom_eerste" : "gui.guhs.guhscape.welkom");
        return true;
    }

    /** Out of Guhscape: back to where the player logged in from (else their own respawn point). */
    public static boolean uitloggen(ServerPlayer p) {
        if (!isInGuhscape(p)) {
            return false;
        }
        onthoudPlek(p);
        GsTick.stop(p);
        GsTick.vergeet(p.getUUID());
        p.teleport(terugTransitie(p));
        verzoen(p);
        return true;
    }

    private static TeleportTransition terugTransitie(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        CompoundTag t = GsSpelerData.van(p).terug;
        if (t != null && !t.isEmpty()) {
            Identifier id = Identifier.tryParse(t.getStringOr("Dim", ""));
            ResourceKey<Level> dim = id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
            ServerLevel level = dim == null || dim == DIM ? null : server.getLevel(dim);
            if (level != null) {
                Vec3 pos = new Vec3(t.getDoubleOr("X", 0), t.getDoubleOr("Y", 80), t.getDoubleOr("Z", 0));
                return new TeleportTransition(level, pos, Vec3.ZERO, t.getFloatOr("Yaw", 0f), t.getFloatOr("Pitch", 0f), e -> {
                });
            }
        }
        return p.findRespawnPositionAndUseSpawnBlock(false, e -> {
        });
    }

    static void onthoudPlek(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putLong("Tile", GsTick.loper(p).tile.asLong());
        GsSpelerData.van(p).plek = t;
    }

    /** The test area rebuilt from scratch; with {@code speler}, also this player's skills, inventory and HP wiped. */
    public static void reset(ServerPlayer p, boolean speler) {
        ServerLevel level = level(p.level().getServer());
        if (level == null) {
            return;
        }
        GsTestgebied.herbouw(level);
        GsSpelerData d = GsSpelerData.van(p);
        d.plek = new CompoundTag();
        if (speler) {
            d.skillsTag(new CompoundTag());
            d.inventarisTag(new CompoundTag());
            d.hp = -1;
            d.ooitIngelogd = false;
        }
        if (isInGuhscape(p)) {
            GsTick.stop(p);
            Vec3 pos = GsBeweging.stand(level, GsTestgebied.SPAWN);
            p.teleportTo(pos.x, pos.y, pos.z);
            GsBeweging.zet(p, GsTestgebied.SPAWN);
        }
    }

    /** The inventory follows the dimension (never anything else): inside = stashed, outside = back. */
    public static void verzoen(ServerPlayer p) {
        if (isInGuhscape(p)) {
            GsInventarisWissel.naarBinnen(p);
        } else {
            GsInventarisWissel.naarBuiten(p);
            GsInventarisWissel.haalGevonden(p);
        }
    }

    /** Run on / off (payload of the run orb, or the R key). */
    public static void zetRennen(ServerPlayer p, boolean aan) {
        GsSpelerData.van(p).rennen = aan;
        nl.juiced.guhs.feature.guhscape.ui.GsOrbs.toonRennen(p, aan);   // (R key and run orb are one switch)
    }

    /** For the faint: back to the respawn in the starter town (Knabbelstede's courtyard) with full Levenspunten. */
    /** Back to the respawn (fainted). True when a place of its own already told the guh where they woke (the Guhschool). */
    public static boolean naarSpawn(ServerPlayer p) {
        ServerLevel level = level(p.level().getServer());
        if (level == null || !isInGuhscape(p)) {
            return false;
        }
        BlockPos school = nl.juiced.guhs.feature.guhscape.guhschool.GsGuhschool.flauwPlek(p);   // (golf 3 tutorial: on the island you wake on the schoolplein)
        zetOp(p, school != null ? school : nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level));
        GsGevecht.heel(p);
        return school != null;
    }

    /** Put a player who is in Guhscape on this tile (stops their action; test helpers and the respawn). */
    public static boolean zetOp(ServerPlayer p, BlockPos tile) {
        ServerLevel level = level(p.level().getServer());
        if (level == null || !isInGuhscape(p)) {
            return false;
        }
        GsTick.stop(p);
        nl.juiced.guhs.feature.guhscape.wereld.lader.GsWereldLader.nu(level, tile);   // (golf 4 lader: the world package's cells there stand)
        Vec3 pos = GsBeweging.stand(level, tile);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, tile);
        return true;
    }
}
