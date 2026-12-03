package nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.DiepeMijn;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerLoot;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerMobs;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.Z8Baas;

/**
 * The base of the three bosses of De Diepe Mijn (Knipperlicht, De Stutreus, Het Diepste Gat): zone 8's boss engine ({@link Z8Baas} on
 * zone 3's) with the mine's identity: texts under {@code vadsrijk.zone10kerker.*}, balance zone 10, the run's fixed group size for the HP,
 * a loose arena (the room: its middle and radius, never kern Arenas: the run spawns and resets it), chests from {@link Z10KerkerLoot},
 * never "empty arena = away" (the run decides on a wipe), and the run is told when it is cheered up ({@link DiepeMijn#baasVerslagen}).
 */
public abstract class Z10KerkerBaas extends Z8Baas {
    /** The run's group size (the HP stays what the run started with); 0 = count the fighters. */
    public int vasteSpelers;
    /** The room (set by the run; the tests set it too). */
    private int kamerStraal = 12;
    /** The helpers this fight called (they go with it). */
    protected final Set<UUID> hulpjes = new HashSet<>();

    protected Z10KerkerBaas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected String taal() {
        return "zone10kerker";
    }

    @Override
    public int baasZone() {
        return 10;
    }

    @Override
    protected double xpDeel() {
        return 0.2;
    }

    @Override
    protected int plofDuur() {
        return 200;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** The room: its middle (floor) and radius. */
    public void kamer(Vec3 midden, int straal) {
        zetThuis(midden);
        kamerStraal = straal;
    }

    @Override
    public int losseStraal() {
        return kamerStraal;
    }

    @Override
    public void schaal(int spelers) {
        super.schaal(vasteSpelers > 0 ? vasteSpelers : spelers);
    }

    /** (the run resets a wipe itself) */
    @Override
    protected void zLeeg() {
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return Z10KerkerLoot.kist(baasId(), p, mobLevel(), eersteKill, getRandom());
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        weg(sl);
        DiepeMijn.baasVerslagen(sl, this, List.copyOf(wie));
    }

    /** Calls {@code n} creatures of this kind round {@code c} (they belong to the fight). */
    protected int roep(ServerLevel sl, String naam, int n, Vec3 c, double r) {
        int k = 0;
        for (int i = 0; i < n; i++) {
            double a = getRandom().nextDouble() * Math.PI * 2;
            VadsrijkMob m = Z10KerkerMobs.zet(sl, naam, net.minecraft.core.BlockPos.containing(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r),
                    Math.max(80, mobLevel() - 1), "zone10kerker:" + baasId() + "#hulp", DiepeMijn.RUN_TAG, DiepeMijn.runTag());
            if (m != null) {
                hulpjes.add(m.getUUID());
                Z6Vfx.zand(sl, m.position(), 1.0);
                k++;
            }
        }
        return k;
    }

    protected int hulpOver(ServerLevel sl) {
        hulpjes.removeIf(u -> !(sl.getEntity(u) instanceof VadsrijkMob m) || m.geplofd() || m.isRemoved());
        return hulpjes.size();
    }

    /** The helpers go (a reset, the defeat). */
    public void weg(ServerLevel sl) {
        for (UUID u : hulpjes) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        hulpjes.clear();
    }

    private boolean opGezegd;

    /** The title card, and once per fight the boss's first words (Het Diepste Gat: and Kiezelbaard's answer). */
    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        if (!opGezegd && level() instanceof ServerLevel sl) {
            opGezegd = true;
            praat(baasId() + ".op");
            if (this instanceof DiepsteGat) {
                DiepeMijn.kiezelbaardZegt(sl, "luister");
            }
        }
    }

    /** The run's wipe line for everyone (the boss's own words). */
    public String wipeKey() {
        return key("wipe." + baasId());
    }

    @Nullable
    @Override
    protected String melding() {
        return null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl && reason.shouldDestroy()) {
            weg(sl);
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (geplofd() && !level().isClientSide()) {
            setDeltaMovement(0, Math.min(0.3, getDeltaMovement().y), 0);
        }
    }
}
