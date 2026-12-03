package nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.DiepeMijn;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerMobs;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * Het Diepste Gat (De Diepe Mijn, the end boss, lv 89; SPELEN10 4.4): the hole Koning Ikwil de Vierde had dug under the heart. No animal and
 * no Mika: hunger, with teeth of grey crystal. Mijnkoning Kiezelbaard kneels before it with his pickaxe across the rim; you never fight him.
 * <ul>
 *   <li><b>Aders</b> (fase 1): four grey veins in the walls feed it, each with three weak spots. While a vein feeds it, it hardly feels a
 *       thing (25 %) and it does not drop under 60 %. It beats (a ring over the floor: jump over it) and spits grey ore (circles). Every vein
 *       cut: the hole shrinks a step and Kiezelbaard sighs.</li>
 *   <li><b>Honger</b> (under 60 %): it SUCKS (walk against it). Push the carts of rubble down the four rails into it: one player slow, two
 *       fast (walk behind the cart). Every cart in = the hole is shut for 6 s and defenceless (x2); the rest of the time 35 %. Grey gruisjes
 *       roll out of the rim.</li>
 *   <li><b>Dicht</b> (under 25 %): small. Kiezelbaard has his hands free and hacks along (a fixed tick). It pulls one player towards the
 *       rim (a circle at his feet): the others pull him back with a hug (sneak next to him); solo Kiezelbaard pulls you back after 4 s. It
 *       will not go under 4 % before the LAST cart: "...nog... eentje?" "Nee. Genoeg."</li>
 *   <li>Cheered up the hole closes into a flat stone with a sleeping little face.</li>
 * </ul>
 */
public class DiepsteGat extends Z10KerkerBaas {
    private static final EntityDataAccessor<Integer> GROOTTE = SynchedEntityData.defineId(DiepsteGat.class, EntityDataSerializers.INT);
    public static final double[] ADER_HOEK = {45, 135, 315, 250};
    public static final int KAR_DICHT = 120, KAR_TERUG = 200;
    public static final double KAR_LANGZAAM = 0.045, KAR_SNEL = 0.09, ZUIG = 0.03;
    private int klopCd = 120, spuugCd = 90, gruisCd = 240, grijpCd = 200, tikCd = 40, dichtT, grijpT;
    @Nullable
    private UUID gegrepen;
    private final Map<Integer, Integer> karTerug = new HashMap<>();
    private final Map<Integer, Double> karR = new HashMap<>();
    /** Gametests. */
    public int adersWeg, karrenErin, kloppen, grepen;

    public DiepsteGat(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(GROOTTE, 0);
    }

    /** 0 (wide open) .. 4 (small): the client shrinks the mouth. */
    public int grootte() {
        return entityData.get(GROOTTE);
    }

    @Override
    public String baasId() {
        return "diepste_gat";
    }

    @Override
    public boolean eindbaas() {
        return true;
    }

    @Override
    protected double xpDeel() {
        return 0.35;
    }

    @Override
    protected String standInThema() {
        return "harnas";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "klop", "spuug", "zuig", "dicht", "hap"};
    }

    @Override
    protected double hp(int level) {
        return 15500 + 470 * level;
    }

    @Override
    protected double klap(int level) {
        return 20 + 2.2 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.GEEN;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.6, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return 0;
    }

    @Override
    protected double bereik() {
        return 4.5;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- veins ------------------------------------------------------------------------------------------------------------------------

    public List<Z3Doel> aders() {
        return doelen(Z10KerkerRegistry.ADER.get());
    }

    /** The four veins, three weak spots each (dev/tests too). */
    public void aderen(ServerLevel sl) {
        ruim(Z10KerkerRegistry.ADER.get());
        for (int a = 0; a < ADER_HOEK.length; a++) {
            for (int s = 0; s < 3; s++) {
                Vec3 v = Z10KerkerPlekken.gat(ADER_HOEK[a] + (s - 1) * 7, Z10KerkerPlekken.G_R - 0.9).add(0, 1 + s * 1.6, 0);
                zetDoel(sl, Z10KerkerRegistry.ADER.get(), a * 3 + s, maxVadsZonderZone() * 0.025, v);
            }
        }
    }

    private int adersOver() {
        boolean[] over = new boolean[ADER_HOEK.length];
        for (Z3Doel d : aders()) {
            over[d.nummer / 3] = true;
        }
        int n = 0;
        for (boolean b : over) {
            n += b ? 1 : 0;
        }
        return n;
    }

    @Override
    public void doelKapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z10KerkerRegistry.ADER.get()) {
            int ader = d.nummer / 3, voor = adersOver();
            doelWeg(d);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_BASALT.defaultBlockState()), d.getX(), d.getY(), d.getZ(), 30, 0.4, 0.4, 0.4, 0.1);
            if (adersOver() < voor) {
                adersWeg++;
                entityData.set(GROOTTE, Math.min(4, ADER_HOEK.length - adersOver()));
                zegAlle(key("diepste_gat.ader"), ChatFormatting.GREEN, ADER_HOEK.length - adersOver(), ADER_HOEK.length);
                DiepeMijn.kiezelbaardZegt(sl, "zucht");
                sl.playSound(null, blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.8f, 0.5f);
                speel("dicht");
            }
            if (ader >= 0 && adersOver() == 0) {
                zegAlle(key("diepste_gat.aders_weg"), ChatFormatting.GOLD);
            }
        }
    }

    // ---- carts ------------------------------------------------------------------------------------------------------------------------

    public List<Z3Doel> karren() {
        return doelen(Z10KerkerRegistry.KAR.get());
    }

    private Vec3 karPlek(int rail, double r) {
        return Z10KerkerPlekken.gat(Z10KerkerPlekken.RAIL_HOEK[rail], r);
    }

    /** A cart at the far end of rail i (dev/tests too). */
    public Z3Doel kar(ServerLevel sl, int rail) {
        for (Z3Doel d : karren()) {
            if (d.nummer == rail) {
                return d;
            }
        }
        double r = Z10KerkerPlekken.RAIL_LENGTE[rail] - 1.5;
        karR.put(rail, r);
        Z3Doel d = zetDoel(sl, Z10KerkerRegistry.KAR.get(), rail, 0, karPlek(rail, r));
        if (d != null) {
            d.kijk((float) (Z10KerkerPlekken.RAIL_HOEK[rail] + 90));
        }
        return d;
    }

    /** Who pushes cart d: players behind it (the far side from the hole), within 2 blocks. */
    public int duwers(Z3Doel d) {
        int rail = d.nummer;
        double r = karR.getOrDefault(rail, 10.0);
        Vec3 achter = karPlek(rail, r + 1.4);
        int n = 0;
        if (!(level() instanceof ServerLevel sl)) {
            return 0;
        }
        for (ServerPlayer p : sl.players()) {   // (the carts start in the side corridors, outside the fight's circle)
            if (p.isAlive() && !p.isSpectator() && testFilter.test(p) && vlak(p, achter) < 2.0 && Math.abs(p.getY() - achter.y) < 2) {
                n++;
            }
        }
        return n;
    }

    /** Moves the carts by who pushes them; one at the rim drops in. */
    public void karrenTik(ServerLevel sl) {
        for (Z3Doel d : karren()) {
            int n = duwers(d);
            if (n > 0) {
                duw(sl, d, n == 1 ? KAR_LANGZAAM : KAR_SNEL);
            }
        }
    }

    /** Pushes cart d this far towards the hole (dev/tests too). */
    public void duw(ServerLevel sl, Z3Doel d, double v) {
        {
            int rail = d.nummer;
            double r = karR.getOrDefault(rail, Z10KerkerPlekken.RAIL_LENGTE[rail] - 1.5);
            r = Math.max(Z10KerkerPlekken.GAT_R + 0.8, r - v);
            karR.put(rail, r);
            d.zetPlek(karPlek(rail, r));
            if (tickCount % 8 == 0) {
                sl.playSound(null, d.blockPosition(), SoundEvents.MINECART_RIDING, SoundSource.PLAYERS, 0.4f, 0.7f);
            }
            if (r <= Z10KerkerPlekken.GAT_R + 0.9) {
                karErin(sl, d);
            }
        }
    }

    private void karErin(ServerLevel sl, Z3Doel d) {
        int rail = d.nummer;
        karrenErin++;
        doelWeg(d);
        karR.remove(rail);
        karTerug.put(rail, KAR_TERUG);
        dichtT = KAR_DICHT;
        speel("dicht");
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), getX(), getY() + 0.5, getZ(), 60, 1.5, 0.5, 1.5, 0.1);
        sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
        if (fase() >= 3 && vads() <= maxVads() * 0.045) {
            zegAlle(key("diepste_gat.laatste"), ChatFormatting.LIGHT_PURPLE);
            DiepeMijn.kiezelbaardZegt(sl, "genoeg");
            verslagen(null);
            return;
        }
        kaart(key("diepste_gat.dicht"), GEEL);
    }

    public boolean dicht() {
        return dichtT > 0;
    }

    // ---- the moves --------------------------------------------------------------------------------------------------------------------

    /** It beats: a ring over the floor (jump over it). */
    public void klop(ServerLevel sl) {
        kloppen++;
        speel("klop");
        Vec3 c = zMidden();
        double r0 = 5 + getRandom().nextInt(2) * 3.5, r1 = r0 + 2.4;
        Z7Vfx.donut(sl, c, r0, r1, tg(26), PAARS);
        later(tg(26), () -> {
            Z7Vfx.golf(sl, c, r1, 0x6A6A7A);
            for (ServerPlayer p : strijders()) {
                double q = vlak(p, c);
                if (q >= r0 && q <= r1 && p.onGround() && Math.abs(p.getY() - c.y) < 2) {
                    mech(p, 0.15, "diepste_gat_klop");
                }
            }
        });
    }

    /** It spits grey ore: circles under one or two players. */
    public void spuug(ServerLevel sl) {
        List<ServerPlayer> l = strijders();
        if (l.isEmpty()) {
            return;
        }
        speel("spuug");
        for (int i = 0; i < Math.min(2, l.size()); i++) {
            ServerPlayer p = l.get(getRandom().nextInt(l.size()));
            inslag(voetVan(p), 2.4, tg(24), 0.14, "diepste_gat_erts", null, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()));
        }
    }

    /** It grabs one player (fase 3): pulled to the rim unless somebody hugs him back (dev/tests too). */
    public void grijp(ServerLevel sl, @Nullable ServerPlayer op) {
        List<ServerPlayer> l = strijders();
        ServerPlayer p = op != null ? op : l.isEmpty() ? null : l.get(getRandom().nextInt(l.size()));
        if (p == null) {
            return;
        }
        grepen++;
        gegrepen = p.getUUID();
        grijpT = 0;
        speel("hap");
        p.sendOverlayMessage(Component.translatable(key("diepste_gat.gegrepen")).withStyle(ChatFormatting.LIGHT_PURPLE));
        zegAlle(key("diepste_gat.grijp"), ChatFormatting.LIGHT_PURPLE, p.getDisplayName());
    }

    @Nullable
    public ServerPlayer gegrepen() {
        return gegrepen != null && level() instanceof ServerLevel sl && sl.getEntity(gegrepen) instanceof ServerPlayer p ? p : null;
    }

    private void los(ServerLevel sl, ServerPlayer p, String waarom) {
        gegrepen = null;
        Vec3 c = zMidden(), d = p.position().subtract(c).multiply(1, 0, 1);
        d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
        if (!"rand".equals(waarom)) {
            p.push(d.x * 0.6, 0.2, d.z * 0.6);
            p.hurtMarked = true;
        }
        p.sendOverlayMessage(Component.translatable(key("diepste_gat.los." + waarom)).withStyle(ChatFormatting.GREEN));
    }

    /** (every tick in fase 3) The grabbed player is pulled; a hug frees him (public: gametests). */
    public void grijpTik(ServerLevel sl) {
        ServerPlayer p = gegrepen();
        if (p == null) {
            gegrepen = null;
            return;
        }
        grijpT++;
        Vec3 c = zMidden();
        Z7Vfx.cirkel(sl, p.position(), 1.2, 4, PAARS);
        double q = vlak(p, c);
        if (q > Z10KerkerPlekken.GAT_R + 0.6) {
            Vec3 d = c.subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.07);
            p.push(d.x, 0, d.z);
            p.hurtMarked = true;
        } else {
            mech(p, 0.2, "diepste_gat_hap");
            los(sl, p, "rand");
            Vec3 d = p.position().subtract(c).multiply(1, 0, 1);
            d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
            p.teleportTo(c.x + d.x * 6, c.y + 0.1, c.z + d.z * 6);
            return;
        }
        for (ServerPlayer h : strijders()) {
            if (h != p && h.isShiftKeyDown() && h.distanceToSqr(p) < 2.2 * 2.2) {
                los(sl, p, "knuffel");
                return;
            }
        }
        if (grijpT >= 80 && strijders().size() <= 1) {
            DiepeMijn.kiezelbaardZegt(sl, "trek");
            los(sl, p, "kiezelbaard");
        } else if (grijpT >= 200) {
            los(sl, p, "kiezelbaard");
        }
    }

    // ---- phases, damage ---------------------------------------------------------------------------------------------------------------

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        ontwaak();
        if (fase == 2) {
            ruim(Z10KerkerRegistry.ADER.get());
            entityData.set(GROOTTE, 2);
            for (int i = 0; i < Z10KerkerPlekken.RAIL_HOEK.length; i++) {
                kar(sl, i);
            }
            speel("zuig");
            kaart(key("diepste_gat.honger"), ROOD);
            praat("diepste_gat.honger.zin");
        } else if (fase == 3) {
            entityData.set(GROOTTE, 4);
            kaart(key("diepste_gat.klein"), GEEL);
            DiepeMijn.kiezelbaardZegt(sl, "hakt");
            DiepeMijn.kiezelbaardStaat(sl, true);
        }
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        if (fase() == 1) {
            return adersOver() > 0 ? 0.25 : 1;
        }
        return dicht() ? 2.0 : 0.35;
    }

    @Override
    protected double vadsVloer() {
        if (fase() == 1 && adersOver() > 0) {
            return 0.6;
        }
        return fase() >= 3 ? 0.04 : 0;
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            rustT = 10;
            return;
        }
        if (klopCd <= 0) {
            klop(sl);
            klopCd = fase() >= 2 ? 200 : 160;
            rustT = tg(26) + 10;
            laatsteAanval = "klop";
        } else if (spuugCd <= 0) {
            spuug(sl);
            spuugCd = 140;
            rustT = tg(24) + 10;
            laatsteAanval = "spuug";
        } else if (fase() >= 3 && grijpCd <= 0 && gegrepen == null) {
            grijp(sl, null);
            grijpCd = 240;
            rustT = 20;
            laatsteAanval = "grijp";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        klopCd--;
        spuugCd--;
        grijpCd--;
        if (fase() == 1 && aders().isEmpty() && adersWeg == 0 && tickCount > 40) {
            aderen(sl);
        }
        if (fase() >= 2) {
            karrenTik(sl);
            for (var e : new HashMap<>(karTerug).entrySet()) {
                int t = e.getValue() - 1;
                if (t <= 0) {
                    karTerug.remove(e.getKey());
                    kar(sl, e.getKey());
                } else {
                    karTerug.put(e.getKey(), t);
                }
            }
            if (dichtT > 0) {
                dichtT--;
            } else {
                Vec3 c = zMidden();
                for (ServerPlayer p : l) {
                    double q = vlak(p, c);
                    if (q > Z10KerkerPlekken.GAT_R && q < Z10KerkerPlekken.G_R + 1 && !p.getUUID().equals(gegrepen)) {
                        Vec3 d = c.subtract(p.position()).multiply(1, 0, 1).normalize().scale(ZUIG);
                        p.push(d.x, 0, d.z);
                        p.hurtMarked = true;
                    }
                }
                if (tickCount % 6 == 0) {
                    sl.sendParticles(new DustParticleOptions(0x5A5A66, 1.4f), c.x, c.y + 0.5, c.z, 8, 4, 0.2, 4, 0.0);
                }
            }
            if (--gruisCd <= 0) {
                gruisCd = 240;
                if (hulpOver(sl) < 4) {
                    roep(sl, Z10KerkerMobs.GRUISJE, 2, zMidden(), Z10KerkerPlekken.GAT_R + 1.5);
                }
            }
        }
        if (fase() >= 3) {
            grijpTik(sl);
            if (--tikCd <= 0) {
                tikCd = 40;
                DiepeMijn.kiezelbaardHakt(sl);
                super.krijgSchade(maxVads() * 0.006, null);
            }
        }
        // standing in the hole: spat out
        if (dichtT <= 0) {
            Vec3 c = zMidden();
            for (ServerPlayer p : l) {
                if (vlak(p, c) < Z10KerkerPlekken.GAT_R - 0.6 && Math.abs(p.getY() - c.y) < 2) {
                    Vec3 d = p.position().subtract(c).multiply(1, 0, 1);
                    d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
                    mech(p, 0.1, "diepste_gat_spuug");
                    p.teleportTo(c.x + d.x * 5.5, c.y + 0.1, c.z + d.z * 5.5);
                    p.sendOverlayMessage(Component.translatable(key("diepste_gat.uitgespuugd")).withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }

    @Override
    protected boolean vechtZonderStrijders() {
        return true;
    }

    @Override
    protected void opPlof() {
        super.opPlof();
        entityData.set(GROOTTE, 4);
        praat("diepste_gat.blij");
    }

    @Override
    protected int plofDuur() {
        return 20 * 60 * 30;
    }
}
