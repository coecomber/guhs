package nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.MijnBouw;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.MijnLeen;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerMobs;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * De Stutreus (De Diepe Mijn, boss 2, lv 88, De Steunzaal; SPELEN10 4.3): a giant of old props, rails and rope, grey and creaking, holding
 * the ceiling up with both arms. He doesn't dare let go. (The mirror of Drukduim, who can hold nothing: he can let go of nothing.)
 * <ul>
 *   <li><b>Een arm</b> (fase 1): a kick (a red strip) or a swing (a red cone) with one arm. Every time an arm lets go, the ceiling sags:
 *       stones fall (circles) and three <b>cracks</b> glow on the floor under the ceiling. Take a prop from the pile (right-click the logs) and
 *       hold right-click on a glowing crack for 2 s: a propped crack never drops anything again. An unpropped crack drops a stone every 3 s
 *       after 10 s.</li>
 *   <li><b>Twee armen</b> (under 60 %): he lets go completely and stamps: a ring runs over the floor (jump over it). Without props it rains
 *       stones hard; with three props hardly any.</li>
 *   <li><b>Moe</b> (under 25 %): he sinks to his knees (nothing hurts him). Prop the last four cracks round the middle (everyone one; solo one
 *       after the other) while small Rotsrollen roll in: every prop is a quarter, the fourth cheers him up.</li>
 * </ul>
 */
public class Stutreus extends Z10KerkerBaas {
    public static final int STUT_KLIKKEN = 8, SCHEUR_WACHT = 200, MIDDEN = 4;
    private int trapCd = 60, zwaaiCd = 130, stampCd = 220, regenCd = 160, rolCd = 200;
    private final Map<UUID, int[]> stutten = new HashMap<>();
    private final Map<Integer, Integer> scheurT = new HashMap<>();
    /** Where props stand now (the run takes them away on a wipe; MijnBouw.rust finds them anyway). */
    public final List<BlockPos> gestut = new ArrayList<>();
    private int middenGestut, volgNummer;
    private boolean stutKlap, moeModus;
    /** Gametests. */
    public int trappen, zwaaien, stampen, scheurenGezet;

    public Stutreus(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "stutreus";
    }

    @Override
    protected String standInThema() {
        return "deurwachters";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "trap", "zwaai", "los", "stamp", "knie"};
    }

    @Override
    protected double hp(int level) {
        return 9000 + 310 * level;
    }

    @Override
    protected double klap(int level) {
        return 22 + 2.4 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.NATUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.25;
    }

    @Override
    protected double bereik() {
        return 4.2;
    }

    public boolean moe() {
        return moeModus || fase() >= 3;
    }

    @Override
    protected boolean immuun() {
        return super.immuun() || moe() && !stutKlap;
    }

    @Override
    protected String immuunKey() {
        return moe() ? key("stutreus.immuun") : super.immuunKey();
    }

    @Override
    protected double vadsVloer() {
        return moe() ? 0.01 : 0;
    }

    // ---- the cracks ------------------------------------------------------------------------------------------------------------------

    public List<Z3Doel> scheuren() {
        return doelen(Z10KerkerRegistry.SCHEUR.get());
    }

    private boolean vrij(Vec3 v) {
        for (BlockPos b : gestut) {
            if (Math.hypot(b.getX() + .5 - v.x, b.getZ() + .5 - v.z) < 2.6) {
                return false;
            }
        }
        for (Z3Doel d : scheuren()) {
            if (d.position().distanceToSqr(v) < 9) {
                return false;
            }
        }
        return true;
    }

    /** Three new cracks (at most six glow at once; dev/tests too). Returns how many came. */
    public int scheur(ServerLevel sl, int n) {
        int k = 0;
        Vec3 m = zMidden();
        for (int t = 0; t < 40 && k < n && scheuren().size() < 6; t++) {
            double a = getRandom().nextDouble() * Math.PI * 2, r = 3.5 + getRandom().nextDouble() * (losseStraal() - 5.5);
            Vec3 v = new Vec3(Math.floor(m.x + Math.cos(a) * r) + .5, m.y, Math.floor(m.z + Math.sin(a) * r) + .5);
            if (!vrij(v)) {
                continue;
            }
            Z3Doel d = zetDoel(sl, Z10KerkerRegistry.SCHEUR.get(), ++volgNummer, 0, v);
            if (d != null) {
                scheurT.put(d.nummer, 0);
                scheurenGezet++;
                k++;
            }
        }
        return k;
    }

    /** The last four, round the middle (fase 3). */
    private void middenScheuren(ServerLevel sl) {
        ruim(Z10KerkerRegistry.SCHEUR.get());
        Vec3 m = zMidden();
        for (int i = 0; i < MIDDEN; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            Vec3 v = new Vec3(Math.floor(m.x + Math.cos(a) * 3.2) + .5, m.y, Math.floor(m.z + Math.sin(a) * 3.2) + .5);
            Z3Doel d = zetDoel(sl, Z10KerkerRegistry.SCHEUR.get(), 1000 + i, 0, v);
            if (d != null) {
                d.zetStand(1);
                scheurT.put(d.nummer, -100000);
            }
        }
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (d.getType() != Z10KerkerRegistry.SCHEUR.get() || !(level() instanceof ServerLevel sl)) {
            return;
        }
        if (!MijnLeen.heeft(p, Z10KerkerRegistry.STUT.get())) {
            p.sendOverlayMessage(Component.translatable(key("stutreus.geen_stut")).withStyle(ChatFormatting.GRAY));
            return;
        }
        long nu = sl.getGameTime();
        int[] t = stutten.computeIfAbsent(p.getUUID(), k -> new int[] {-1, 0, 0});
        if (t[0] != d.nummer || nu - t[2] > 12) {
            t[0] = d.nummer;
            t[1] = 0;
        }
        t[1]++;
        t[2] = (int) nu;
        d.speel("klop");
        sl.playSound(null, d.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1f, 0.8f);
        if (t[1] < STUT_KLIKKEN) {
            p.sendOverlayMessage(Component.translatable(key("stutreus.zetten"), t[1], STUT_KLIKKEN).withStyle(ChatFormatting.GOLD));
            return;
        }
        t[1] = 0;
        MijnLeen.neem(p, Z10KerkerRegistry.STUT.get());
        zetStut(sl, d, p);
    }

    /** A prop under this crack (dev/tests too). */
    public void zetStut(ServerLevel sl, Z3Doel d, @Nullable ServerPlayer p) {
        BlockPos voet = BlockPos.containing(d.getX(), zMidden().y, d.getZ());
        MijnBouw.stut(sl, voet, false);
        gestut.add(voet);
        boolean midden = d.nummer >= 1000;
        scheurT.remove(d.nummer);
        doelWeg(d);
        sl.playSound(null, voet, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.6f, 0.7f);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()), voet.getX() + .5, voet.getY() + 2, voet.getZ() + .5,
                20, 0.3, 1.2, 0.3, 0.05);
        if (p != null) {
            p.sendOverlayMessage(Component.translatable(key("stutreus.gestut")).withStyle(ChatFormatting.GREEN));
        }
        if (midden && moe()) {
            middenGestut++;
            if (middenGestut >= MIDDEN) {
                verslagen(p);
                return;
            }
            stutKlap = true;
            try {
                super.krijgSchade(vads() / (MIDDEN - middenGestut + 1), p);
            } finally {
                stutKlap = false;
            }
            zegAlle(key("stutreus.midden"), ChatFormatting.GOLD, middenGestut, MIDDEN);
        }
    }

    // ---- the moves --------------------------------------------------------------------------------------------------------------------

    /** An arm lets go: the ceiling sags (stones and three cracks). */
    private void zak(ServerLevel sl) {
        scheur(sl, 3);
        steenregen(sl, 3);
        sl.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
    }

    /** Stones from the ceiling (never under a prop). */
    public void steenregen(ServerLevel sl, int n) {
        Vec3 m = zMidden();
        List<ServerPlayer> l = strijders();
        for (int i = 0; i < n; i++) {
            Vec3 v;
            if (!l.isEmpty() && i < l.size()) {
                v = voetVan(l.get(i));
            } else {
                double a = getRandom().nextDouble() * Math.PI * 2, r = getRandom().nextDouble() * (losseStraal() - 2);
                v = new Vec3(m.x + Math.cos(a) * r, m.y, m.z + Math.sin(a) * r);
            }
            if (vrij(v) || i < l.size()) {
                boolean onder = false;
                for (BlockPos b : gestut) {
                    onder |= Math.hypot(b.getX() + .5 - v.x, b.getZ() + .5 - v.z) < 2.6;
                }
                if (!onder) {
                    inslag(v, 2.2, tg(26), 0.12, "stutreus_steen", null, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()));
                }
            }
        }
    }

    public void trap(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        trappen++;
        Vec3 a = position(), dir = d.position().subtract(a).multiply(1, 0, 1);
        dir = dir.lengthSqr() < 0.01 ? voor() : dir.normalize();
        rol(a, a.add(dir.scale(11)), 2.4, tg(24), 4, 0.2, "stutreus_trap", ParticleTypes.CRIT, null);
        speel("trap");
        later(tg(24), () -> zak(sl));
    }

    public void zwaai(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        zwaaien++;
        kijkNaar(d.position());
        Vec3 c = position(), dir = voor();
        Z7Vfx.kegel(sl, c, dir, 8, 110, tg(26), ROOD);
        speel("zwaai");
        later(tg(26), () -> {
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                if (v.lengthSqr() <= 64 && (v.lengthSqr() < 2 || v.normalize().dot(dir) > Math.cos(Math.toRadians(55))) && Math.abs(p.getY() - c.y) < 3) {
                    mech(p, 0.2, "stutreus_zwaai");
                    duw(p, c, 1.0);
                }
            }
            zak(sl);
        });
    }

    /** Both arms let go: a stamp, a ring over the floor (jump over it), and a rain of stones that the props keep off. */
    public void stamp(ServerLevel sl) {
        stampen++;
        speel("stamp");
        kaart(key("stutreus.stamp"), ROOD);
        Vec3 c = zMidden();
        for (int i = 0; i < 3; i++) {
            double r0 = 2 + i * 3, r1 = r0 + 2.2;
            int t = tg(24) + i * 10;
            Z7Vfx.donut(sl, c, r0, r1, t, ROOD);
            later(t, () -> {
                Z7Vfx.golf(sl, c, r1, 0x8A7A6A);
                for (ServerPlayer p : strijders()) {
                    double q = vlak(p, c);
                    if (q >= r0 && q <= r1 && p.onGround() && Math.abs(p.getY() - c.y) < 2) {
                        mech(p, 0.18, "stutreus_stamp");
                    }
                }
            });
        }
        int n = Math.max(1, 7 - 2 * gestut.size());
        later(tg(24) + 30, () -> steenregen(sl, n));
    }

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (fase == 2) {
            praat("stutreus.los");
            stamp(sl);
        } else if (fase == 3) {
            moeFase(sl);
        }
    }

    /** On his knees: the four last cracks (dev/tests too). */
    public void moeFase(ServerLevel sl) {
        if (moeModus) {
            return;   // (the props' own damage may cross 25 %: never start over)
        }
        ontwaak();
        moeModus = true;
        middenGestut = 0;
        middenScheuren(sl);
        speel("knie");
        kaart(key("stutreus.moe"), GEEL);
        praat("stutreus.moe.zin");
        getNavigation().stop();
    }

    public int middenGestut() {
        return middenGestut;
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || moe()) {
            rustT = 10;
            return;
        }
        if (fase() >= 2 && stampCd <= 0) {
            stamp(sl);
            stampCd = 260;
            rustT = tg(24) + 40;
            laatsteAanval = "stamp";
        } else if (zwaaiCd <= 0) {
            zwaai(sl, null);
            zwaaiCd = 170;
            rustT = tg(26) + 15;
            laatsteAanval = "zwaai";
        } else if (trapCd <= 0) {
            trap(sl, null);
            trapCd = 120;
            rustT = tg(24) + 15;
            laatsteAanval = "trap";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected boolean bezig() {
        return moe() || super.bezig();
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        trapCd--;
        zwaaiCd--;
        stampCd--;
        regenCd--;
        // an unpropped crack drops a stone every 3 s once it has glowed for 10 s
        for (Z3Doel d : scheuren()) {
            int t = scheurT.merge(d.nummer, 1, Integer::sum);
            if (t > 0 && t % 10 == 0) {
                sl.sendParticles(ParticleTypes.ASH, d.getX(), zMidden().y + 8, d.getZ(), 4, 0.4, 0.2, 0.4, 0.01);
            }
            if (t >= SCHEUR_WACHT && (t - SCHEUR_WACHT) % 60 == 0) {
                inslag(d.position(), 2.0, tg(20), 0.14, "stutreus_scheur", null, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()));
            }
        }
        if (moe()) {
            if (--rolCd <= 0) {
                rolCd = 200;
                if (hulpOver(sl) < 3) {
                    roep(sl, Z10KerkerMobs.ROTSROL, 1, zMidden(), losseStraal() - 2);
                }
            }
            return;
        }
        if (fase() >= 2 && regenCd <= 0) {
            regenCd = 180;
            steenregen(sl, Math.max(1, 6 - 2 * gestut.size()));
        }
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return 1;
    }

    @Override
    protected void opPlof() {
        super.opPlof();
        praat("stutreus.blij");
    }

    @Override
    protected int plofDuur() {
        return 20 * 60 * 30;
    }
}
