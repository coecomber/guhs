package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * Falcons: 60 seconds on the falcon platform. Duikje (chubby, easily distracted) flies to where you look; right-click = a dive. Fluff
 * balloons: 1, golden ones 3, five in a row without a pause +3. Too close past a snack stall and he sits down to eat. Together everyone
 * flies his own falcon among the same balloons; who is first has it.
 */
public class ValkPotje extends Potje {
    public static final int DUUR = 60 * 20, RIJTJE = 5, RIJTJE_BONUS = 3, RIJTJE_TIJD = 50, TERUG = 240, EXTRA = 4;

    static final class Valk {
        ValkVlucht vlucht = new ValkVlucht(Vec3.ZERO);
        @Nullable
        SpelProp prop;
        float yaw0, pitch0;
        int reeks, laatst;
        boolean uitKraam = true;
    }

    /** More players, more balloons; a caught one comes up elsewhere after {@link #TERUG} ticks. */
    private SpelProp[] ballon = new SpelProp[0];
    private int[] beurt = new int[0], sinds = new int[0];
    final Vec3 m;

    public ValkPotje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
        this.m = SpelPlekken.valkplatform();
    }

    static Valk valk(Deelnemer d) {
        if (!(d.staat instanceof Valk)) {
            d.staat = new Valk();
        }
        return (Valk) d.staat;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected void klaarzetten() {
        int n = ValkVlucht.BALLONNEN + EXTRA * (Math.max(1, deelnemers().size()) - 1);
        ballon = new SpelProp[n];
        beurt = new int[n];
        sinds = new int[n];
        for (int i = 0; i < n; i++) {
            zetBallon(i);
        }
        for (int k = 0; k < 2; k++) {
            maak(SpelProp.nieuw(level, ValkVlucht.kraam(k, m), k * 140, "vr_z8_spel_snackkraam", "textures/vadsrijk/z8spelen/snackkraam.png", "", 1f));
        }
    }

    private void zetBallon(int i) {
        boolean goud = ValkVlucht.goud(seed, i, beurt[i]);
        weg(ballon[i]);
        ballon[i] = maak(SpelProp.nieuw(level, waar(i), 0, "vr_z8_spel_ballon", "textures/vadsrijk/z8spelen/" + (goud ? "ballon_goud" : "ballon") + ".png", "", 1f));
    }

    private Vec3 waar(int i) {
        return ValkVlucht.ballon(seed, i, beurt[i], Math.max(0, tikken() - sinds[i]), m);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Valk v = valk(d);
        Vec3 s = m.add((d.baan % 3 - 1) * 1.1, 0, (d.baan / 3) * 1.1);
        naar(d, p, s, 180, -10);
        v.vlucht = new ValkVlucht(m.add(0, 5, -3 - d.baan));
        v.prop = maak(SpelProp.nieuw(level, v.vlucht.pos, 180, "vr_z8_spel_valk", "textures/vadsrijk/z8spelen/valk.png", "vlieg", 1f));
        if (v.prop != null && deelnemers().size() > 1) {
            v.prop.setCustomName(Component.translatable(Z8SpelKern.K + "valk.naam", d.naam));
            v.prop.setCustomNameVisible(true);
        }
        return leen(d, p, Z8SpelenRegistry.HANDSCHOEN.get());
    }

    @Override
    protected void start() {
        elk((d, p) -> {
            valk(d).yaw0 = p.getYRot();
            valk(d).pitch0 = p.getXRot();
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "valk.uitleg").withStyle(ChatFormatting.YELLOW));
        });
        for (int i = 0; i < ballon.length; i++) {
            sinds[i] = 0;
        }
    }

    @Override
    protected void tik(int t) {
        for (int i = 0; i < ballon.length; i++) {
            if (t < sinds[i]) {
                continue;
            }
            if (ballon[i] == null) {
                zetBallon(i);
            }
            if (ballon[i] != null) {
                Vec3 w = waar(i);
                ballon[i].setPos(w.x, w.y, w.z);
            }
        }
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p != null) {
                vlieg(d, p, valk(d), t);
            }
        }
    }

    private void vlieg(Deelnemer d, ServerPlayer p, Valk v, int t) {
        // (looking around is how you play: the only game where turning your head counts as doing something)
        if (Math.abs(p.getYRot() - v.yaw0) > 2 || Math.abs(p.getXRot() - v.pitch0) > 2) {
            d.invoer = true;
        }
        boolean at = v.vlucht.eet();
        v.vlucht.stap(kijkpunt(p), m);
        if (v.prop != null) {
            v.prop.zet(v.vlucht.pos, !v.vlucht.eet());
            v.prop.kantel((float) (-Math.toDegrees(Math.asin(v.vlucht.richting.y)) * 0.6));
            v.prop.anim(v.vlucht.eet() ? "eet" : v.vlucht.duikt() ? "duik" : "vlieg");
        }
        if (at) {
            if (t % 8 == 0) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.vlucht.pos.x, v.vlucht.pos.y + 0.5, v.vlucht.pos.z, 1, 0.2, 0.2, 0.2, 0);
            }
            return;
        }
        boolean bij = false;
        for (int k = 0; k < 2; k++) {
            bij |= ValkVlucht.kraam(k, m).add(0, 1, 0).distanceToSqr(v.vlucht.pos) < 3 * 3;
        }
        if (bij && v.uitKraam) {
            v.uitKraam = false;
            v.reeks = 0;
            v.vlucht.smul();
            p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "valk.snack").withStyle(ChatFormatting.GOLD));
            geluid(p, SoundEvents.GENERIC_EAT, 0.8f, 1.2f);
            return;
        }
        v.uitKraam = !bij;
        if (v.reeks > 0 && t - v.laatst > RIJTJE_TIJD) {
            v.reeks = 0;
        }
        for (int i = 0; i < ballon.length; i++) {
            if (t >= sinds[i] && waar(i).add(0, 0.4, 0).distanceToSqr(v.vlucht.pos) < ValkVlucht.VANG * ValkVlucht.VANG) {
                vang(d, p, v, i, t);
            }
        }
    }

    /** Where he looks: the balloon close to his line of sight, else a point ahead. */
    private Vec3 kijkpunt(ServerPlayer p) {
        Vec3 oog = p.getEyePosition(), k = p.getLookAngle(), beste = oog.add(k.scale(ValkVlucht.KIJK));
        double bd = Math.cos(Math.toRadians(6));
        for (int i = 0; i < ballon.length; i++) {
            if (tikken() < sinds[i]) {
                continue;
            }
            Vec3 naar = waar(i).add(0, 0.4, 0);
            double c = naar.subtract(oog).normalize().dot(k);
            if (c > bd) {
                bd = c;
                beste = naar;
            }
        }
        return beste;
    }

    private void vang(Deelnemer d, ServerPlayer p, Valk v, int i, int t) {
        if (!d.invoer) {
            return;   // (a falcon whose falconer sleeps catches nothing)
        }
        boolean goud = ValkVlucht.goud(seed, i, beurt[i]);
        Vec3 w = waar(i);
        int n = goud ? 3 : 1;
        v.reeks++;
        v.laatst = t;
        if (v.reeks % RIJTJE == 0) {
            n += RIJTJE_BONUS;
            p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "valk.rijtje", RIJTJE_BONUS).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        d.score += n;
        level.sendParticles(new DustParticleOptions(goud ? 0xFFD54A : 0xFF9FD0, 1.4f), w.x, w.y + 0.4, w.z, 16, 0.3, 0.3, 0.3, 0);
        level.playSound(null, w.x, w.y, w.z, SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 0.6f, 1.7f);
        geluid(p, SoundEvents.NOTE_BLOCK_BELL, 0.8f, goud ? 1.8f : 1.0f + 0.1f * Math.min(8, v.reeks));
        beurt[i]++;
        sinds[i] = t + TERUG;
        weg(ballon[i]);
        ballon[i] = null;
    }

    @Override
    protected void gebruik(Deelnemer d, ServerPlayer p, LeenItem item) {
        if (valk(d).vlucht.startDuik()) {
            geluid(p, net.minecraft.core.Holder.direct(SoundEvents.PHANTOM_SWOOP), 0.5f, 1.6f);
        }
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        gebruik(d, p, Z8SpelenRegistry.HANDSCHOEN.get());
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Valk v = valk(d);
        regel(tag, Component.translatable(Z8SpelKern.K + (v.vlucht.eet() ? "valk.hud.eet" : "valk.hud"), v.reeks % RIJTJE, RIJTJE));
    }

    /** (tests) where the balloon nearest to a point is. */
    Vec3 dichtst(Vec3 bij) {
        Vec3 beste = m.add(0, 8, 0);
        double bd = 1e9;
        for (int i = 0; i < ballon.length; i++) {
            if (tikken() >= sinds[i] && waar(i).distanceToSqr(bij) < bd) {
                beste = waar(i);
                bd = beste.distanceToSqr(bij);
            }
        }
        return beste.add(0, 0.4, 0);
    }
}
