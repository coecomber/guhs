package nl.juiced.guhs.feature.guhscape.actie;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.wereld.GsBomen;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/** The actions of the POC: walking, chopping, fighting a chicken, picking something up, the bank booth. */
public final class GsActies {
    private GsActies() {
    }

    /** "Lopen hier": walk to that tile (or as close as it gets). */
    public record Loop(BlockPos doel) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            return switch (GsBeweging.naarTile(p, doel)) {
                case AANGEKOMEN, VAST -> Stand.KLAAR;
                case ONDERWEG -> Stand.BEZIG;
            };
        }
    }

    /** "Hakken": walk next to the trunk, then a try every 4 game ticks until the tree falls (for everybody) or the bag is full. */
    public static final class Hak implements GsActie {
        public static final int TRY_TICKS = 4;
        private final GsBoom boom;
        private boolean begonnen;

        public Hak(GsBoom boom) {
            this.boom = boom;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (!boom.staat()) {
                return Stand.KLAAR;   // (someone else felled it: you simply stop)
            }
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, boom.stam), boom.stam, boom.stam);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(Vec3.atCenterOf(boom.stam.above()));
            if (!begonnen) {
                if (GsSkills.level(p, GsSkill.HOUTHAKKEN) < boom.soort.level) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.boom.te_laag." + boom.soort.id);
                    return Stand.KLAAR;
                }
                if (!GsInventaris.heeftRuimte(p)) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.hout_vol");
                    return Stand.KLAAR;
                }
                begonnen = true;
                l.actieBegin = tick;
                l.rolTimer = Math.max(tick + 1, l.rolTimer);   // (first roll next tick; re-clicking never rolls sooner, 4.4)
                GsBericht.stuur(p, "gui.guhs.guhscape.hakken_begin");
            }
            boom.gehakt(tick);
            if ((tick - l.actieBegin) % 2 == 0) {   // (the chopping swing, twice per roll)
                p.swing(InteractionHand.MAIN_HAND, true);
                p.level().playSound(null, boom.stam, SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1f, 0.8f + p.getRandom().nextFloat() * 0.2f);
            }
            if (tick < l.rolTimer) {
                return Stand.BEZIG;
            }
            l.rolTimer = tick + TRY_TICKS;
            if (p.getRandom().nextDouble() >= boom.soort.kans(GsSkills.level(p, GsSkill.HOUTHAKKEN))) {
                return Stand.BEZIG;
            }
            if (!GsInventaris.voegToe(p, new ItemStack(boom.soort.hout))) {
                return Stand.KLAAR;
            }
            GsBericht.stuur(p, "gui.guhs.guhscape.hout_gekregen");
            GsSkills.geefXp(p, GsSkill.HOUTHAKKEN, boom.soort.xp);
            if (boom.valtOm(p.getRandom()) && p.level() instanceof ServerLevel sl) {
                GsBomen.kap(sl, GsWereldData.van(sl), boom);
                l.kijkNaar(null);
                return Stand.KLAAR;
            }
            if (!GsInventaris.heeftRuimte(p)) {
                GsBericht.stuur(p, "gui.guhs.guhscape.hout_vol");
                return Stand.KLAAR;
            }
            return Stand.BEZIG;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    /** "Aanvallen": walk next to the chicken (it may walk), then a hit every {@link GsGevecht#SPELER_AANVAL_TICKS} ticks until it dies. */
    public record Vecht(GsKip kip) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (!kip.levend() || kip.level() != p.level()) {
                GsTick.loper(p).kijkNaar(null);
                return Stand.KLAAR;
            }
            BlockPos daar = kip.tile();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, daar), daar, daar);
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(kip.position().add(0, 0.4, 0));
            if (tick >= l.aanvalKlaar) {
                l.aanvalKlaar = tick + GsGevecht.SPELER_AANVAL_TICKS;
                GsGevecht.spelerRaakt(p, kip);
            }
            return kip.levend() ? Stand.BEZIG : Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    /** "Pakken": walk onto the item's tile, then into the Guhscape inventory. */
    public record Pak(ItemEntity item) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (item.isRemoved() || item.level() != p.level()) {
                return Stand.KLAAR;
            }
            BlockPos b = item.blockPosition();
            BlockPos tile = GsPad.grond(p.level(), b.getX(), b.getY(), b.getZ());
            if (tile == null) {
                tile = b;
            }
            BlockPos doel = tile;
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> (t.getX() == doel.getX() && t.getZ() == doel.getZ())
                    || (GsPad.naast(t, doel) && !GsPad.staanbaar(p.level(), doel)), doel, doel);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            ItemStack s = item.getItem().copy();
            if (GsInventaris.voegToe(p, s)) {
                item.discard();
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 1.4f);
            }
            return Stand.KLAAR;
        }
    }

    /** "Bankieren" at the booth: walk up to it; the bank itself is for later. */
    public record Bank(BlockPos loket) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, loket.atY(t.getY())), loket, loket);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(loket));
            GsBericht.stuur(p, u == GsBeweging.Uitkomst.VAST ? "gui.guhs.guhscape.kan_er_niet_bij" : "gui.guhs.guhscape.bank_dicht");
            return Stand.KLAAR;
        }
    }
}
