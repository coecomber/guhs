package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;

/**
 * Guhscape combat: bows and thrown weapons (ronde 11-14: munitie, afstand).
 * <ul>
 *   <li>A bow shoots the arrows in the ammunition slot (one per shot), if the bow is strong enough for them
 *   ({@link GsItemStats#pijlTier}); thrown weapons (werppijltjes) are their own ammunition, in the weapon slot.</li>
 *   <li>Reach per bow ({@link GsWapenSoort#bereik}), Langeafstand +2 (max 10); the shot lands after 1 + floor((3 + d) / 6) ticks
 *   (thrown: 1 + floor(d / 6)).</li>
 *   <li>Where the arrow goes (MECHANIEK 5.6): without help 80 % falls under the target (to pick up again), 20 % breaks. With the
 *   {@link #PIJLENPIKKER} (quests' item, id string) in the cape slot: {@link #PIKKER_TERUG} % flies straight back into the
 *   ammunition slot, {@link #PIKKER_GROND} % falls on the ground, the rest breaks.</li>
 * </ul>
 */
public final class GsBoog {
    /** The arrow picker (item of agent quests). */
    public static final String PIJLENPIKKER = "guhs:gs_pijlenpikker";
    public static final int GROND = 80, PIKKER_TERUG = 75, PIKKER_GROND = 10;

    private GsBoog() {
    }

    /** One shot at the target. False: no (fitting) ammunition, a message was sent. */
    static boolean schiet(ServerPlayer p, Entity doel, long nu, double acc, double dmg) {
        if (!(doel instanceof GsVechter v)) {
            return false;
        }
        GsGevechtData d = GsGevechtData.van(p);
        GsWapenSoort w = GsUitrusting.wapen(p);
        GsVak bron = w.klasse == GsWapenSoort.Klasse.WERP ? GsVak.WAPEN : GsVak.MUNITIE;
        ItemStack munitie = d.vak(bron);
        if (munitie.isEmpty()) {
            GsBericht.stuur(p, w.klasse == GsWapenSoort.Klasse.WERP ? "gui.guhs.guhscape.gevecht.geen_werppijltjes" : "gui.guhs.guhscape.gevecht.geen_pijlen");
            return false;
        }
        if (w.klasse == GsWapenSoort.Klasse.BOOG) {
            GsItemStats pijl = GsUitrusting.stats(munitie), boog = GsUitrusting.stats(GsUitrusting.wapenStapel(p));
            if (pijl == null || pijl.vak() != GsVak.MUNITIE || pijl.pijlTier() <= 0) {
                GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.geen_pijlen");
                return false;
            }
            if (boog != null && pijl.pijlTier() > boog.pijlTier()) {
                GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.pijl_te_sterk");
                return false;
            }
        }
        Item item = munitie.getItem();
        GsUitrusting.gebruikMunitie(p, bron, 1);
        GsSpelerAanval.Rol r = GsSpelerAanval.afstand(p, v, acc, dmg);
        BlockPos van = GsTick.loper(p).tile, naar = GsSpelerAanval.tile(doel);
        int afstand = GsPad.afstand(van, naar);
        int vertraging = w.klasse == GsWapenSoort.Klasse.WERP ? GsFormules.vertragingWerp(afstand) : GsFormules.vertragingBoog(afstand);
        boolean pikker = PIJLENPIKKER.equals(BuiltInRegistries.ITEM.getKey(d.vak(GsVak.CAPE).getItem()).toString());
        GsSpelerAanval.plan(p, doel, nu, vertraging, r, GsUitrusting.stijl(p).soort(), (speler, schade) -> waarHeen(speler, doel, item, pikker, bron));
        p.swing(InteractionHand.MAIN_HAND, true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), w.klasse == GsWapenSoort.Klasse.WERP ? SoundEvents.TRIDENT_THROW.value() : SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 0.6f, 1.2f);
        spoor((ServerLevel) p.level(), p.position().add(0, 1.2, 0), doel.position().add(0, doel.getBbHeight() * 0.6, 0), ParticleTypes.CRIT);
        return true;
    }

    /** After landing: the arrow back in the slot, on the ground under the target, or broken. */
    static void waarHeen(ServerPlayer p, Entity doel, Item item, boolean pikker, GsVak bron) {
        int rol = GsSchade.rnd.nextInt(100);
        if (pikker && rol < PIKKER_TERUG) {
            GsGevechtData d = GsGevechtData.van(p);
            ItemStack nu = d.vak(bron);
            if (nu.isEmpty()) {
                d.zet(bron, new ItemStack(item));
                return;
            }
            if (nu.is(item)) {
                nu.grow(1);
                d.vuil = true;
                return;
            }
        }
        boolean grond = pikker ? rol >= PIKKER_TERUG && rol < PIKKER_TERUG + PIKKER_GROND : rol < GROND;
        if (grond && doel.level() instanceof ServerLevel sl) {
            leg(sl, GsSpelerAanval.tile(doel), new ItemStack(item));
        }
    }

    /** On a tile: onto a pile of the same arrows there (one stack per kind and tile), else a new pile. */
    public static void leg(ServerLevel level, BlockPos tile, ItemStack st) {
        Vec3 p = GsBeweging.stand(level, tile);
        List<ItemEntity> l = level.getEntitiesOfClass(ItemEntity.class, new AABB(p, p).inflate(0.45, 0.6, 0.45),
                e -> !e.isRemoved() && ItemStack.isSameItemSameComponents(e.getItem(), st) && e.getItem().getCount() + st.getCount() <= 64);
        if (!l.isEmpty()) {
            ItemStack daar = l.get(0).getItem().copy();
            daar.grow(st.getCount());
            l.get(0).setItem(daar);
            return;
        }
        GsKippen.leg(level, p, st);
    }

    static void spoor(ServerLevel level, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions deeltje) {
        int n = (int) Math.max(4, a.distanceTo(b) * 2);
        for (int i = 1; i <= n; i++) {
            Vec3 q = a.lerp(b, i / (double) n);
            level.sendParticles(deeltje, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }
}
