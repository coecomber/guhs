package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerLoot;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7Mobs;

/**
 * The base of the kerker slice's four bosses (Ketelsmoor, Opperdemper Sus, De Grote Demper, De Ontspoorde Boorkop): zone 3's
 * fight engine ({@link Z3Baas}: every fighter a target, fraction-of-max-Vads mechanics at 60 % at most, per-tick tasks, enrage)
 * with the zone-7 identity: texts under {@code vadsrijk.z7kerker.baas.<id>} (title card + {@code .onder}), balance zone 7 (zone 4+
 * HP and enrage), chests from {@link Z7KerkerLoot}, borrowed music, a meld for the story per contributor, and the zone-7 tone: an
 * automaton is SET RIGHT (a poof of pink steam, cogs and a happy whistle), a Demper flees in a puff of grey smoke.
 */
public abstract class Z7Baas extends Z3Baas {
    public static final int KOPER = 0xE0884A, STOOM = 0xF4C6DC, GRIJS = 0x9A98A6, ROZE_GLOED = 0xFF7AC8;
    /** The creatures this boss called (they go away with it). */
    protected final List<UUID> hulpjes = new ArrayList<>();

    protected Z7Baas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** An automaton (set right: steam) instead of a Demper (flees: smoke)? */
    protected boolean automaat() {
        return true;
    }

    @Override
    protected boolean isMika() {
        return !automaat();
    }

    @Override
    public String titelKey() {
        return "vadsrijk.z7kerker.baas." + baasId();
    }

    @Override
    public int baasZone() {
        return 7;
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        Tips.toon(p, "vadsrijk.z7kerker.tip." + baasId());
    }

    @Override
    public int xp() {
        int l = Math.max(1, Math.min(Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(Levels.beloningXp(l) * 0.35));
    }

    @Override
    protected int enrageTicks() {
        return 20 * 60 * 9;
    }

    /** The music: a borrowed zone-6 boss theme until zone 7 has its own (the ambacht slice owns the sounds). */
    @Nullable
    @Override
    public net.minecraft.resources.Identifier muziek() {
        return nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Muziek.id(automaat() ? "astrolabiumwachter" : "glimmertje");
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return Z7KerkerLoot.kist(baasId(), p, mobLevel(), eersteKill, getRandom());
    }

    /** A chat line by the boss (key under vadsrijk.z7kerker.). */
    public void praat(String key, Object... args) {
        spreek("vadsrijk.z7kerker." + key, args);
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd() && level() instanceof ServerLevel sl) {
            weg(sl);
            List<ServerPlayer> wie = new ArrayList<>();
            for (ServerPlayer p : sl.players()) {
                if (bijdragen().spelers().contains(p.getUUID()) || zDoetMee(p)) {
                    wie.add(p);
                }
            }
            for (ServerPlayer p : wie) {
                NpcApi.meld(p, "z7_baas", baasId());
                naVerslagen(p);
            }
            naVerslagenAlle(sl, wie);
        }
    }

    /** Per contributor (and everyone in the fight) after the defeat: the story hooks. */
    protected void naVerslagen(ServerPlayer p) {
    }

    /** Once after the defeat, with everyone who counted. */
    protected void naVerslagenAlle(ServerLevel sl, List<ServerPlayer> wie) {
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl && reason.shouldDestroy()) {
            weg(sl);
        }
        super.remove(reason);
    }

    /** The helpers go (a reset, the defeat). */
    protected void weg(ServerLevel sl) {
        for (UUID u : hulpjes) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        hulpjes.clear();
    }

    /** Calls {@code n} creatures of this kind round {@code c} (they belong to the fight). */
    protected int roep(ServerLevel sl, String naam, int n, Vec3 c, double r) {
        int k = 0;
        for (int i = 0; i < n; i++) {
            double a = getRandom().nextDouble() * Math.PI * 2;
            BlockPos b = BlockPos.containing(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
            VadsrijkMob m = Z7Mobs.zet(sl, naam, b, Math.max(60, mobLevel() - 1), false, null, "z7kerker:" + baasId() + "#hulp", "guhs_z7kerker");
            if (m != null) {
                hulpjes.add(m.getUUID());
                Z6Vfx.zand(sl, m.position(), 1.2);
                k++;
            }
        }
        return k;
    }

    /** How many of this fight's helpers still stand. */
    protected int hulpOver(ServerLevel sl) {
        hulpjes.removeIf(u -> !(sl.getEntity(u) instanceof VadsrijkMob m) || m.geplofd() || m.isRemoved());
        return hulpjes.size();
    }

    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        Vec3 v = position().add(0, getBbHeight() / 2, 0);
        if (!automaat()) {
            rook(sl, position(), getBbWidth());
            return;
        }
        Z6Vfx.feest(sl, v, Math.max(1.5, getBbWidth()));
        sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(STOOM, 2.2f), v.x, v.y, v.z, 80, getBbWidth() / 2, getBbHeight() / 2,
                getBbWidth() / 2, 0.05);
        sl.playSound(null, blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.NEUTRAL, 2f, 0.8f);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1f, 1.4f);
    }
}
