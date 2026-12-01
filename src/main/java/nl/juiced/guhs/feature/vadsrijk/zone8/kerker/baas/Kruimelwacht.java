package nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8Mobs;

/**
 * De Kruimelwacht (second miniboss of De Kroonruine, lv 79): the head of a row of enchanted armours with brooms. "WIJ... hebben... de
 * kruimels... bewaard. Driehonderd jaar. ALLE kruimels." Whoever spills is looked at angrily by an empty visor.
 * <ul>
 *   <li><b>Bezemveeg</b>: a red cone (20 %). <b>Stofwolk</b>: a purple ring (16 %). <b>Kruimelregen</b>: red circles under everybody.</li>
 *   <li><b>Je morst!</b>: a purple mark on somebody: for four seconds crumbs drop where he stands (13 % each): keep walking.</li>
 *   <li><b>Alle kruimels</b> (at 60 and 30 %): crumb heaps (solo 3, 4, 5); behind them he is hardly touched (35 %) and dust puffs up every
 *       five seconds. Sweep a heap away (three right-clicks) or hit it apart. All gone: 5 s stunned, 7 s +50 %. From 60 % a few little
 *       armours help sweeping.</li>
 * </ul>
 */
public class Kruimelwacht extends Z8KerkerBaas {
    public static final int VEEG_KLIKKEN = 3;
    private final List<UUID> hulpjes = new ArrayList<>();
    private int overstuur, stofT, veegCd = 50, stofCd = 120, regenCd = 90, morsCd = 150;
    /** Gametests. */
    public int vegen, wolken, morsen, hopenWeg;

    public Kruimelwacht(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "kruimels";
    }

    @Override
    protected String arenaNaam() {
        return Z8KerkerRegistry.ARENA_KRUIMELS;
    }

    @Override
    protected String standInThema() {
        return "opperdemper";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "veeg", "stof", "schud", "boos"};
    }

    @Override
    protected double hp(int level) {
        return 7800 + 270 * level;
    }

    @Override
    protected double klap(int level) {
        return 19 + 2.15 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.3};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.85;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return overstuur > 0 ? 1.5 : hopen() > 0 ? 0.35 : 1;
    }

    public int hopen() {
        return doelen(Z8KerkerRegistry.KRUIMELHOOP.get()).size();
    }

    // ---- the heaps -------------------------------------------------------------------------------------------------------------------------

    public static int hopenVoor(int spelers) {
        return spelers <= 1 ? 3 : spelers <= 3 ? 4 : 5;
    }

    @Override
    protected void opFase(int fase) {
        if (level() instanceof ServerLevel sl) {
            alleKruimels(sl);
            if (hulpjes.isEmpty()) {
                int n = 1 + Math.min(3, Math.max(1, strijders().size()));
                for (int i = 0; i < n; i++) {
                    Vec3 v = voetVan(ring(zMidden(), 8, i * Math.PI * 2 / n));
                    VadsrijkMob m = Z8Mobs.zet(sl, Z8Mobs.HARNASJE, BlockPos.containing(v), Math.max(60, mobLevel() - 1), "z8kerker:kruimels#hulp");
                    if (m != null) {
                        hulpjes.add(m.getUUID());
                    }
                }
            }
        }
    }

    /** The heaps (dev/tests too). */
    public void alleKruimels(ServerLevel sl) {
        ruim(Z8KerkerRegistry.KRUIMELHOOP.get());
        stofT = 0;
        int n = hopenVoor(strijders().size());
        double start = getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            zetDoel(sl, Z8KerkerRegistry.KRUIMELHOOP.get(), i, maxVadsZonderZone() * 0.035, voetVan(ring(zMidden(), Math.min(8, zStraal() - 4), start + i * Math.PI * 2 / n)));
        }
        speel("schud");
        kaart(key("kruimels.alle"), PAARS);
        praat("kruimels.bewaard");
        zegAlle(key("kruimels.hopen"), ChatFormatting.LIGHT_PURPLE, n);
        sl.playSound(null, blockPosition(), SoundEvents.SAND_PLACE, SoundSource.HOSTILE, 2f, 0.6f);
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl) || d.getType() != Z8KerkerRegistry.KRUIMELHOOP.get()) {
            return;
        }
        d.zetStand(d.stand() + 1);
        d.speel("klop");
        sl.playSound(null, d.blockPosition(), SoundEvents.BRUSH_SAND, SoundSource.PLAYERS, 1.4f, 1f);
        if (d.stand() >= VEEG_KLIKKEN) {
            hoopWeg(sl, d);
        } else {
            p.sendOverlayMessage(Component.translatable(key("kruimels.veeg"), d.stand(), VEEG_KLIKKEN).withStyle(ChatFormatting.GOLD));
        }
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getType() == Z8KerkerRegistry.KRUIMELHOOP.get() && level() instanceof ServerLevel sl) {
            hoopWeg(sl, d);
        }
    }

    private void hoopWeg(ServerLevel sl, Z3Doel d) {
        Vec3 v = d.position().add(0, 0.5, 0);
        hopenWeg++;
        doelWeg(d);
        sl.sendParticles(new DustParticleOptions(0xDCA85E, 1.8f), v.x, v.y, v.z, 50, 0.8, 0.5, 0.8, 0.05);
        sl.playSound(null, BlockPos.containing(v), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.6f, 0.8f);
        if (hopen() > 0) {
            zegAlle(key("kruimels.over"), ChatFormatting.LIGHT_PURPLE, hopen());
            return;
        }
        overstuur = 140;
        Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
        speel("boos");
        praat("kruimels.weg");
        kaart(key("kruimels.overstuur"), GOUD);
    }

    // ---- the moves ---------------------------------------------------------------------------------------------------------------------------

    public void veeg(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        vegen++;
        kijkNaar(d.position());
        Vec3 c = position();
        Vec3 dir = voor();
        Z7Vfx.kegel(sl, c, dir, 8, 120, tg(24), ROOD);
        speel("veeg");
        Z6Vfx.cast(this, "kruimel_veeg", tg(24));
        later(tg(24), () -> {
            sl.playSound(null, blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.HOSTILE, 2f, 0.6f);
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                if (v.lengthSqr() <= 64 && (v.lengthSqr() < 2 || v.normalize().dot(dir) > Math.cos(Math.toRadians(60))) && Math.abs(p.getY() - c.y) < 3) {
                    mech(p, 0.2, "kruimel_veeg");
                    duw(p, c, 1.0);
                }
            }
        });
    }

    public void wolk(ServerLevel sl) {
        wolken++;
        Vec3 c = position();
        Z7Vfx.donut(sl, c, 2.6, 7.5, tg(26), PAARS);
        speel("stof");
        later(tg(26), () -> {
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.6, c.z, 60, 4, 0.4, 4, 0.01);
            Z7Vfx.golf(sl, c, 7.5, 0xDCA85E);
            for (ServerPlayer p : strijders()) {
                double q = vlak(p, c);
                if (q >= 2.6 && q <= 7.5 && Math.abs(p.getY() - c.y) < 3) {
                    mech(p, 0.16, "kruimel_stof");
                }
            }
        });
    }

    /** "Je morst!" (dev/tests too): keep walking for four seconds. */
    public void mors(ServerLevel sl, @Nullable ServerPlayer op) {
        List<ServerPlayer> l = strijders();
        ServerPlayer p = op != null ? op : l.isEmpty() ? null : l.get(getRandom().nextInt(l.size()));
        if (p == null) {
            return;
        }
        morsen++;
        speel("boos");
        praat("kruimels.mors", p.getDisplayName());
        p.sendOverlayMessage(Component.translatable(key("kruimels.mors.jij")).withStyle(ChatFormatting.LIGHT_PURPLE));
        Z7Vfx.cirkel(sl, p.position(), 1.6, tg(20), PAARS);
        for (int i = 0; i < 4; i++) {
            later(tg(20) + i * 20, () -> {
                if (p.isAlive() && zDoetMee(p)) {
                    inslag(new Vec3(p.getX(), Math.floor(p.getY() + 0.01), p.getZ()), 2.2, 20, 0.13, "kruimel_mors", null, ParticleTypes.CRIT);
                }
            });
        }
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        if (morsCd <= 0) {
            mors(sl, null);
            morsCd = 260;
            rustT = 40;
            laatsteAanval = "mors";
        } else if (stofCd <= 0) {
            wolk(sl);
            stofCd = 200;
            rustT = tg(26) + 15;
            laatsteAanval = "stofwolk";
        } else if (veegCd <= 0) {
            veeg(sl, null);
            veegCd = 120;
            rustT = tg(24) + 15;
            laatsteAanval = "veeg";
        } else if (regenCd <= 0) {
            for (ServerPlayer p : l) {
                inslag(voetVan(p), 2.4, 26, 0.14, "kruimel_regen", null, ParticleTypes.CRIT);
            }
            speel("schud");
            regenCd = 190;
            rustT = 30;
            laatsteAanval = "kruimelregen";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        veegCd--;
        stofCd--;
        regenCd--;
        morsCd--;
        if (overstuur > 0) {
            overstuur--;
        }
        if (hopen() > 0 && ++stofT % 100 == 80) {
            for (ServerPlayer p : l) {
                inslag(voetVan(p), 2.2, 22, 0.1, "kruimel_pluf", null, ParticleTypes.CLOUD);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        hulpWeg();
        super.remove(reason);
    }

    private void hulpWeg() {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : hulpjes) {
                Entity e = sl.getEntity(u);
                if (e != null) {
                    e.discard();
                }
            }
        }
        hulpjes.clear();
    }

    @Override
    protected void opPlof() {
        super.opPlof();
        praat("kruimels.blij");
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        super.opgevrolijktAlle(sl, wie);
        hulpWeg();
        zegAlle(key("kruimels.open"), ChatFormatting.GREEN);
    }
}
