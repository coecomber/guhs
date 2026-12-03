package nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.MijnBouw;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.MijnLeen;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerMobs;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * Knipperlicht (De Diepe Mijn, boss 1, lv 88, De Donkere Zaal; SPELEN10 4.2): a huge old mine lamp, grey and cracked, that came to life
 * from the greyness. Afraid of the dark, so it eats all the light, and then it is darker still.
 * <ul>
 *   <li><b>Uitblazen</b> (fase 1): he and his Lichtmotjes blow the eight copper wall lamps out one by one. In the dark you only see him when
 *       he flickers. Light a lamp again: hold right-click on it for 2 s with the lamp from De Lampenkamer. In the light he takes double damage;
 *       in the dark he hits harder (x1.3).</li>
 *   <li><b>Dwaallichtjes</b> (under 50 %): he splits into three little lights. Only the real one blinks to the work song (short, short,
 *       short, long). Hit that one (his damage x2); a wrong one flashes you (2 s blind). After 30 s or when the real one is out, he is back.</li>
 *   <li><b>Leeg</b> (under 20 %): he ate everything and flickers; nothing hurts him. Hang your lamp on his hook (right-click it with your
 *       lamp; everyone one, solo one): every lamp fills him a little, the last one cheers him up.</li>
 *   <li>Cheered up he hangs himself from the ceiling and lights the rest of the mine (light blocks over the hall, every lamp on).</li>
 * </ul>
 */
public class Knipperlicht extends Z10KerkerBaas {
    private static final EntityDataAccessor<Boolean> ZICHTBAAR = SynchedEntityData.defineId(Knipperlicht.class, EntityDataSerializers.BOOLEAN);
    public static final int LICHT_R = 9, AANSTEEK_KLIKKEN = 8, LICHTJES_TICKS = 20 * 30;
    /** Short, short, short, long (in 4-tick steps; 1 = lit). */
    static final int[] LIED = {1, 0, 1, 0, 1, 0, 1, 1, 1, 0, 0, 0};
    private int blaasCd = 90, motCd = 140, vonkCd = 120, knipT, lichtjesT, echt;
    private final Map<UUID, Integer> motLamp = new HashMap<>(), motT = new HashMap<>();
    private final Map<UUID, int[]> aansteek = new HashMap<>();
    private int nodig, gehangen;
    private boolean haakKlap, leegModus;
    /** Gametests. */
    public int geblazen, aangestoken, flitsen, lichtjesFases;

    public Knipperlicht(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ZICHTBAAR, true);
    }

    /** (client) Is he drawn right now? In the dark only while he flickers. */
    public boolean zichtbaar() {
        return entityData.get(ZICHTBAAR);
    }

    @Override
    public String baasId() {
        return "knipperlicht";
    }

    @Override
    protected String standInThema() {
        return "kruimels";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "blaas", "knipper", "splits", "flakker", "hang"};
    }

    @Override
    protected double hp(int level) {
        return 8600 + 300 * level;
    }

    @Override
    protected double klap(int level) {
        return 21 + 2.3 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.VUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.5, 0.2};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.7;
    }

    public boolean leeg() {
        return leegModus || fase() >= 3;
    }

    public int lichtjes() {
        return doelen(Z10KerkerRegistry.DWAALLICHT.get()).size();
    }

    @Override
    protected boolean immuun() {
        return super.immuun() || !haakKlap && (leeg() || lichtjes() > 0);
    }

    @Override
    protected String immuunKey() {
        return leeg() ? key("knipperlicht.immuun.leeg") : lichtjes() > 0 ? key("knipperlicht.immuun.lichtjes") : super.immuunKey();
    }

    // ---- the light ---------------------------------------------------------------------------------------------------------------------

    /** Is a burning lamp within reach of him (he stands in its light)? */
    public boolean inLicht() {
        if (!(level() instanceof ServerLevel sl)) {
            return true;
        }
        for (int i = 0; i < Z10KerkerPlekken.DZ_LAMPEN.size(); i++) {
            BlockPos l = Z10KerkerPlekken.DZ_LAMPEN.get(i);
            double dx = l.getX() + .5 - getX(), dz = l.getZ() + .5 - getZ();
            if (dx * dx + dz * dz <= LICHT_R * LICHT_R && MijnBouw.lampAan(sl, i)) {
                return true;
            }
        }
        return false;
    }

    public int lampenAan(ServerLevel sl) {
        int n = 0;
        for (int i = 0; i < Z10KerkerPlekken.DZ_LAMPEN.size(); i++) {
            n += MijnBouw.lampAan(sl, i) ? 1 : 0;
        }
        return n;
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return haakKlap ? 1 : inLicht() ? 2.0 : 1.0;
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        speel("aanval");
        zRaak(d, inLicht() ? 1.0 : 1.3, "knipperlicht_klap");
    }

    /** Blows lamp i out (dev/tests too). */
    public void blaasUit(ServerLevel sl, int i) {
        if (!MijnBouw.lampAan(sl, i)) {
            return;
        }
        geblazen++;
        MijnBouw.lamp(sl, i, false);
        BlockPos l = Z10KerkerPlekken.DZ_LAMPEN.get(i);
        sl.sendParticles(ParticleTypes.SMOKE, l.getX() + .5, l.getY() + .6, l.getZ() + .5, 20, 0.3, 0.3, 0.3, 0.02);
        sl.playSound(null, l, SoundEvents.CANDLE_EXTINGUISH, SoundSource.HOSTILE, 2f, 0.6f);
    }

    /** A player held right-click on a lamp block with his lamp: after {@link #AANSTEEK_KLIKKEN} clicks in a row it burns. True = lit now. */
    public boolean steekAan(ServerLevel sl, ServerPlayer p, int i) {
        if (MijnBouw.lampAan(sl, i)) {
            return false;
        }
        long nu = sl.getGameTime();
        int[] t = aansteek.computeIfAbsent(p.getUUID(), k -> new int[] {-1, 0, 0});
        if (t[0] != i || nu - t[2] > 12) {
            t[0] = i;
            t[1] = 0;
        }
        t[1]++;
        t[2] = (int) nu;
        BlockPos l = Z10KerkerPlekken.DZ_LAMPEN.get(i);
        sl.sendParticles(ParticleTypes.SMALL_FLAME, l.getX() + .5, l.getY() + .5, l.getZ() + .5, 3, 0.2, 0.2, 0.2, 0.01);
        if (t[1] < AANSTEEK_KLIKKEN) {
            p.sendOverlayMessage(Component.translatable(key("knipperlicht.aansteken"), t[1], AANSTEEK_KLIKKEN).withStyle(ChatFormatting.GOLD));
            return false;
        }
        t[1] = 0;
        aangestoken++;
        MijnBouw.lamp(sl, i, true);
        sl.playSound(null, l, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 1.5f, 1.0f);
        p.sendOverlayMessage(Component.translatable(key("knipperlicht.aan")).withStyle(ChatFormatting.YELLOW));
        return true;
    }

    // ---- the moves --------------------------------------------------------------------------------------------------------------------

    private int naasteBrandende(ServerLevel sl, Vec3 v) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < Z10KerkerPlekken.DZ_LAMPEN.size(); i++) {
            if (!MijnBouw.lampAan(sl, i)) {
                continue;
            }
            double d = Vec3.atCenterOf(Z10KerkerPlekken.DZ_LAMPEN.get(i)).distanceToSqr(v);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /** He floats to a lamp and blows it out (telegraph: smoke at the lamp). */
    public void blaas(ServerLevel sl) {
        int i = naasteBrandende(sl, position());
        if (i < 0) {
            return;
        }
        BlockPos l = Z10KerkerPlekken.DZ_LAMPEN.get(i);
        speel("blaas");
        kijkNaar(Vec3.atCenterOf(l));
        sl.sendParticles(new DustParticleOptions(0x6A6A6A, 1.4f), l.getX() + .5, l.getY() + .5, l.getZ() + .5, 20, 0.3, 0.3, 0.3, 0.01);
        zegAlle(key("knipperlicht.blaast"), ChatFormatting.GRAY);
        later(tg(30), () -> blaasUit(sl, i));
    }

    /** One or two Lichtmotjes come to the lamps (each blows its lamp out after 8 s unless cheered up). */
    public void motjes(ServerLevel sl) {
        int n = Math.min(2, 1 + Math.max(0, strijders().size() - 2));
        for (int k = 0; k < n; k++) {
            List<Integer> aan = new ArrayList<>();
            for (int i = 0; i < Z10KerkerPlekken.DZ_LAMPEN.size(); i++) {
                if (MijnBouw.lampAan(sl, i)) {
                    aan.add(i);
                }
            }
            if (aan.isEmpty()) {
                return;
            }
            int i = aan.get(getRandom().nextInt(aan.size()));
            BlockPos l = Z10KerkerPlekken.DZ_LAMPEN.get(i);
            Vec3 m = Vec3.atBottomCenterOf(Z10KerkerPlekken.DZ);
            Vec3 v = Vec3.atCenterOf(l).lerp(m, 0.15);
            VadsrijkMob mot = Z10KerkerMobs.zet(sl, Z10KerkerMobs.LICHTMOTJE, BlockPos.containing(v.x, Z10KerkerPlekken.DZ.getY(), v.z), Math.max(80, mobLevel() - 2),
                    "zone10kerker:knipperlicht#motje", nl.juiced.guhs.feature.vadsrijk.zone10.kerker.DiepeMijn.RUN_TAG, nl.juiced.guhs.feature.vadsrijk.zone10.kerker.DiepeMijn.runTag());
            if (mot != null) {
                hulpjes.add(mot.getUUID());
                motLamp.put(mot.getUUID(), i);
                motT.put(mot.getUUID(), 0);
            }
        }
        zegAlle(key("knipperlicht.motjes"), ChatFormatting.LIGHT_PURPLE);
    }

    private void motjesTik(ServerLevel sl) {
        for (var it = motLamp.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            Entity m = sl.getEntity(e.getKey());
            if (!(m instanceof VadsrijkMob v) || v.geplofd() || v.isRemoved()) {
                it.remove();
                motT.remove(e.getKey());
                continue;
            }
            int t = motT.merge(e.getKey(), 1, Integer::sum);
            BlockPos l = Z10KerkerPlekken.DZ_LAMPEN.get(e.getValue());
            if (t % 20 == 0) {
                sl.sendParticles(new DustParticleOptions(0xFFE08A, 1.0f), l.getX() + .5, l.getY() + .5, l.getZ() + .5, 6, 0.4, 0.4, 0.4, 0.01);
            }
            if (t >= 160) {
                blaasUit(sl, e.getValue());
                motT.put(e.getKey(), 0);
            }
        }
    }

    /** Sparks from his broken glass: circles under everyone. */
    public void vonken(ServerLevel sl) {
        for (ServerPlayer p : strijders()) {
            inslag(voetVan(p), 2.4, tg(24), 0.14, "knipperlicht_vonk", null, ParticleTypes.SMALL_FLAME);
        }
        speel("knipper");
        sl.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.2f, 1.4f);
    }

    // ---- fase 2: the little lights ----------------------------------------------------------------------------------------------------

    /** He splits into three lights (dev/tests too). */
    public void splits(ServerLevel sl) {
        ruim(Z10KerkerRegistry.DWAALLICHT.get());
        lichtjesFases++;
        echt = getRandom().nextInt(3);
        lichtjesT = 0;
        Vec3 m = zMidden();
        double start = getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            Vec3 v = ring(m, 7, start + i * Math.PI * 2 / 3).add(0, 2.2, 0);
            zetDoel(sl, Z10KerkerRegistry.DWAALLICHT.get(), i, maxVadsZonderZone() * 0.06, v);
        }
        speel("splits");
        entityData.set(ZICHTBAAR, false);
        kaart(key("knipperlicht.splits"), GEEL);
        praat("knipperlicht.splits.zin");
        sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2f, 1.5f);
    }

    private void samen(ServerLevel sl, boolean geraakt) {
        ruim(Z10KerkerRegistry.DWAALLICHT.get());
        entityData.set(ZICHTBAAR, true);
        if (geraakt) {
            Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
            zegAlle(key("knipperlicht.samen.raak"), ChatFormatting.GREEN);
        } else {
            zegAlle(key("knipperlicht.samen"), ChatFormatting.GRAY);
        }
        speel("knipper");
    }

    public int echteLicht() {
        return echt;
    }

    @Override
    public void doelGeraakt(Z3Doel d, double n, @Nullable LivingEntity bron) {
        if (d.getType() != Z10KerkerRegistry.DWAALLICHT.get() || !(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.nummer == echt) {
            haakKlap = true;
            try {
                super.krijgSchade(n * 2, bron);
            } finally {
                haakKlap = false;
            }
            return;
        }
        d.zetVads(d.maxVads());
        if (bron instanceof ServerPlayer p) {
            flitsen++;
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
            p.sendOverlayMessage(Component.translatable(key("knipperlicht.flits")).withStyle(ChatFormatting.YELLOW));
            sl.sendParticles(ParticleTypes.END_ROD, d.getX(), d.getY() + 0.5, d.getZ(), 20, 0.3, 0.3, 0.3, 0.2);
        }
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (d.getType() == Z10KerkerRegistry.DWAALLICHT.get() && level() instanceof ServerLevel sl) {
            samen(sl, true);
        }
    }

    // ---- fase 3: empty --------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            splits(sl);
        } else if (fase == 3) {
            leegFase(sl);
        }
    }

    /** Empty: the hook under him; every fighter hangs a lamp (dev/tests too). */
    public void leegFase(ServerLevel sl) {
        if (leegModus) {
            return;   // (the lamps' own damage may cross 20 %: never start over)
        }
        if (lichtjes() > 0) {
            samen(sl, false);
        }
        ontwaak();
        leegModus = true;
        nodig = Math.max(1, Math.min(5, vasteSpelers > 0 ? Math.min(vasteSpelers, Math.max(1, strijders().size())) : strijders().size()));
        gehangen = 0;
        ruim(Z10KerkerRegistry.LAMPHAAK.get());
        zetDoel(sl, Z10KerkerRegistry.LAMPHAAK.get(), 0, 0, position().add(0, 0.2, 0));
        speel("flakker");
        kaart(key("knipperlicht.leeg"), GEEL);
        praat("knipperlicht.leeg.zin");
        zegAlle(key("knipperlicht.haak"), ChatFormatting.GOLD, nodig);
    }

    public int nodig() {
        return nodig;
    }

    public int gehangen() {
        return gehangen;
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (d.getType() != Z10KerkerRegistry.LAMPHAAK.get() || !leeg() || !(level() instanceof ServerLevel sl)) {
            return;
        }
        if (!MijnLeen.neem(p, Z10KerkerRegistry.LAMP.get())) {
            p.sendOverlayMessage(Component.translatable(key("knipperlicht.geen_lamp")).withStyle(ChatFormatting.GRAY));
            return;
        }
        hangLamp(sl, p);
    }

    /** One lamp on his hook (dev/tests too). */
    public void hangLamp(ServerLevel sl, @Nullable ServerPlayer p) {
        gehangen++;
        sl.playSound(null, blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.HOSTILE, 2f, 0.7f + gehangen * 0.1f);
        sl.sendParticles(new DustParticleOptions(0xFFD86A, 2f), getX(), getY() + 2, getZ(), 40, 0.8, 0.8, 0.8, 0.05);
        speel("hang");
        if (gehangen >= nodig) {
            ruim(Z10KerkerRegistry.LAMPHAAK.get());
            verslagen(p);
            return;
        }
        haakKlap = true;
        try {
            super.krijgSchade(vads() * gehangen / (double) (nodig + 1), p);
        } finally {
            haakKlap = false;
        }
        zegAlle(key("knipperlicht.gehangen"), ChatFormatting.GOLD, gehangen, nodig);
    }

    @Override
    protected double vadsVloer() {
        return leeg() ? 0.01 : 0;
    }

    // ---- the tick --------------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || leeg() || lichtjes() > 0) {
            rustT = 10;
            return;
        }
        if (blaasCd <= 0 && lampenAan(sl) > 0) {
            blaas(sl);
            blaasCd = fase() >= 2 ? 150 : 120;
            rustT = tg(30) + 10;
            laatsteAanval = "blaas";
        } else if (motCd <= 0) {
            motjes(sl);
            motCd = 300;
            rustT = 20;
            laatsteAanval = "motjes";
        } else if (vonkCd <= 0) {
            vonken(sl);
            vonkCd = 180;
            rustT = tg(24) + 10;
            laatsteAanval = "vonken";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        blaasCd--;
        motCd--;
        vonkCd--;
        motjesTik(sl);
        knipT++;
        boolean licht = inLicht();
        if (lichtjes() > 0) {
            lichtjesT++;
            for (Z3Doel d : doelen(Z10KerkerRegistry.DWAALLICHT.get())) {
                int stap = (knipT / 4) % LIED.length;
                d.zetStand(d.nummer == echt ? LIED[stap] : (getRandom().nextInt(5) == 0 ? 1 : 0));
            }
            if (lichtjesT >= LICHTJES_TICKS) {
                samen(sl, false);
            }
        } else {
            entityData.set(ZICHTBAAR, licht || leeg() || knipT % 50 < 8);
        }
        if (knipT % 50 == 0 && !licht) {
            sl.playSound(null, blockPosition(), SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.HOSTILE, 1f, 0.5f);
        }
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    protected void opPlof() {
        super.opPlof();
        entityData.set(ZICHTBAAR, true);
        praat("knipperlicht.blij");
        if (level() instanceof ServerLevel sl) {
            for (int i = 0; i < Z10KerkerPlekken.DZ_LAMPEN.size(); i++) {
                MijnBouw.lamp(sl, i, true);
            }
            MijnBouw.licht(sl, true);
            setNoGravity(true);
            Vec3 m = zMidden();
            snapTo(m.x, m.y + 7, m.z, getYRot(), 0);
        }
    }

    @Override
    protected int plofDuur() {
        return 20 * 60 * 30;
    }

    @Override
    public void tick() {
        super.tick();
        if (geplofd() && !level().isClientSide()) {
            setDeltaMovement(Vec3.ZERO);
            Vec3 m = zMidden();
            if (Math.abs(getY() - (m.y + 7)) > 0.2) {
                setPos(m.x, m.y + 7, m.z);
            }
        }
    }
}
