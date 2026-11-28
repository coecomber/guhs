package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas;

import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7Toegang;

/**
 * De Grote Demper (end boss of Het Hart van de Centrale, lv 68, De Kernhal): Kootje van Kanselier Wijsneus, a big Mika in a grey
 * coat with earmuffs like cushions, who laid a heavy DEMPDEKEN over the Centrale's core. The fight pulls the blanket off in four
 * quarters (the last one when he flees in smoke). The design's rule (VASTELAND_REVAMP Ronde 14-15): the valve/hook mechanic
 * scales, solo doable (they close slower, fewer Dempers), in a group you split up.
 * <ul>
 *   <li><b>De deken eraf</b> (75 / 50 / 25 %): Kootje holds on to the blanket (immune) and the blanket HOOKS on the copper pillars
 *       light up: 2 solo, 3 for 2-3 players, 4 for 4+. Right-click a hook and stay by it 2 s to pull it loose; a loose hook stays
 *       loose 25 s solo / 16 s for 2-3 / 12 s for 4+. Dempers (1 / 2 / 3) walk to loose hooks and fasten them again (5 s solo,
 *       3 s in a group). All hooks loose at once = a quarter of the blanket comes off: pink light from the core, Kootje is dazed
 *       5 s and loses 6 %.</li>
 *   <li><b>Dempgolf</b>: grey circles under half the fighters: GEDEMPT for 8 s (no sound, no boss bar) and 6 % a second.</li>
 *   <li><b>Stille stamp</b>: a red circle under someone (1.8 s): 30 %.</li>
 *   <li><b>Dekenzwiep</b>: the blanket's hem sweeps a quarter circle (1.4 s): 25 % and a push.</li>
 * </ul>
 * Beaten: the whole blanket is off and the core glows pink again ({@code z7:kerker_klaar} for everyone who counted).
 */
public class GroteDemper extends Z7Baas {
    static final class Haak {
        final int nummer;
        UUID doel;
        long losTot = -1;
        @Nullable
        UUID trekker;
        int trekT, dichtT;

        Haak(int nummer, UUID doel) {
            this.nummer = nummer;
            this.doel = doel;
        }

        boolean los(long nu) {
            return losTot > nu;
        }
    }

    private final Dempzones golf = new Dempzones();
    private final List<Haak> haken = new ArrayList<>();
    private int dekenFase = -1, kwartenEraf, golfCd = 120, stampCd = 80, zwiepCd = 160, spelersFase = 1;
    /** Gametests. */
    public int kwartGelukt, haakDicht;
    public static int TREK_TICKS = 40;

    public GroteDemper(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean automaat() {
        return false;
    }

    @Override
    public String baasId() {
        return "grote_demper";
    }

    @Override
    public boolean eindbaas() {
        return true;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "klap", "stamp", "zwiep", "houd", "duizel"};
    }

    @Override
    protected double hp(int level) {
        return 14000 + 450 * level;
    }

    @Override
    protected double klap(int level) {
        return 24 + 2.6 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.ROZE;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.75, 0.5, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.6;
    }

    @Override
    protected boolean immuun() {
        return dekenFase >= 0;
    }

    @Override
    protected String immuunKey() {
        return "vadsrijk.z7kerker.demper.immuun";
    }

    @Override
    protected boolean bezig() {
        return dekenFase >= 0;
    }

    public boolean dekenBezig() {
        return dekenFase >= 0;
    }

    public int kwartenEraf() {
        return kwartenEraf;
    }

    public Dempzones zones() {
        return golf;
    }

    // ---- the blanket over the core (real blocks: grey wool on the core's top) -------------------------------------------------

    static List<BlockPos> dekenCellen(int kwart) {
        List<BlockPos> l = new ArrayList<>();
        int r = (int) Math.ceil(Z7KerkerPlekken.DEKEN_R);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                // the core's centre (3840.5, -1923.5) is the middle of the KERN block: offsets are whole cells
                double px = x, pz = z;
                if (Math.hypot(px, pz) > Z7KerkerPlekken.DEKEN_R) {
                    continue;
                }
                int k = (px >= 0 ? 0 : 1) + (pz >= 0 ? 0 : 2);
                if (kwart < 0 || k == kwart) {
                    l.add(new BlockPos(Z7KerkerPlekken.KERN.getX() + x, Z7KerkerPlekken.DEKEN_Y, Z7KerkerPlekken.KERN.getZ() + z));
                }
            }
        }
        return l;
    }

    /** The whole blanket back on the core (the boss is there again). */
    public static void dekenOp(ServerLevel sl) {
        for (BlockPos p : dekenCellen(-1)) {
            sl.getChunk(p);
            BlockState s = sl.getBlockState(p);
            if (s.isAir() || s.is(Blocks.GRAY_WOOL) || s.is(Blocks.LIGHT_GRAY_WOOL)) {
                sl.setBlock(p, (p.getX() + p.getZ()) % 3 == 0 ? Blocks.LIGHT_GRAY_WOOL.defaultBlockState() : Blocks.GRAY_WOOL.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** A quarter (or all, -1) off. */
    public static void dekenEraf(ServerLevel sl, int kwart) {
        for (BlockPos p : dekenCellen(kwart)) {
            BlockState s = sl.getBlockState(p);
            if (s.is(Blocks.GRAY_WOOL) || s.is(Blocks.LIGHT_GRAY_WOOL)) {
                sl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                sl.sendParticles(new DustParticleOptions(0x8A8894, 1.5f), p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
            }
        }
        Vec3 k = Vec3.atBottomCenterOf(Z7KerkerPlekken.KERN).add(0.5, 5, 0.5);
        sl.sendParticles(new DustParticleOptions(ROZE_GLOED, 2.4f), k.x, k.y, k.z, 80, 2.5, 1.5, 2.5, 0.05);
        sl.playSound(null, k.x, k.y, k.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2f, 1.2f);
    }

    public static int dekenOver(ServerLevel sl) {
        int n = 0;
        for (BlockPos p : dekenCellen(-1)) {
            BlockState s = sl.getBlockState(p);
            if (s.is(Blocks.GRAY_WOOL) || s.is(Blocks.LIGHT_GRAY_WOOL)) {
                n++;
            }
        }
        return n;
    }

    // ---- the hooks -------------------------------------------------------------------------------------------------------------

    static int hakenVoor(int n) {
        return n <= 1 ? 2 : n <= 3 ? 3 : 4;
    }

    static int openTijd(int n) {
        return n <= 1 ? 500 : n <= 3 ? 320 : 240;
    }

    static int dichtTijd(int n) {
        return n <= 1 ? 100 : 60;
    }

    @Override
    protected void opFase(int fase) {
        if (level() instanceof ServerLevel sl) {
            startDeken(sl);
        }
    }

    /** Kootje holds the blanket: the hooks light up, Dempers come (dev/tests too). */
    public void startDeken(ServerLevel sl) {
        stopHaken(sl);
        spelersFase = Math.max(1, strijders().size());
        dekenFase = kwartenEraf;
        int h = hakenVoor(spelersFase);
        List<Integer> plekken = new ArrayList<>(List.of(0, 1, 2, 3));
        java.util.Collections.shuffle(plekken, new java.util.Random(getRandom().nextLong()));
        for (int i = 0; i < h; i++) {
            Z3Doel d = Z7KerkerRegistry.HAAK.get().create(sl, EntitySpawnReason.SPAWNER);
            if (d == null) {
                continue;
            }
            int plek = plekken.get(i);
            d.koppel(this, plek, 1000, Z7KerkerPlekken.HAKEN.get(plek));
            d.zetRaakbaar(false);
            sl.addFreshEntity(d);
            haken.add(new Haak(plek, d.getUUID()));
            Z6Vfx.zuil(sl, d.position(), 5, ROZE_GLOED, 60);
        }
        speel("houd");
        kaart("vadsrijk.z7kerker.demper.deken", PAARS);
        zegAlle("vadsrijk.z7kerker.demper.haken", ChatFormatting.LIGHT_PURPLE, h);
        praat("demper.houvast");
        int n = roep(sl, "demper", Opperdemper.dempers(spelersFase), Vec3.atBottomCenterOf(Z7KerkerPlekken.KERN), 9);
        if (n > 0) {
            zegAlle("vadsrijk.z7kerker.demper.dempers", ChatFormatting.GRAY, n);
        }
        getNavigation().moveTo(Z7KerkerPlekken.KERN.getX() + 0.5, Z7KerkerPlekken.KERN.getY(), Z7KerkerPlekken.KERN.getZ() + 3.5, 0.8);
    }

    private void stopHaken(ServerLevel sl) {
        for (Haak h : haken) {
            if (sl.getEntity(h.doel) != null) {
                sl.getEntity(h.doel).discard();
            }
        }
        haken.clear();
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        long nu = level().getGameTime();
        for (Haak h : haken) {
            if (h.doel.equals(d.getUUID())) {
                if (h.los(nu)) {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.demper.haak.al").withStyle(ChatFormatting.GRAY));
                } else if (h.trekker == null || !h.trekker.equals(p.getUUID())) {
                    h.trekker = p.getUUID();
                    h.trekT = 0;
                    d.speel("grijp");
                    p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.demper.haak.trek").withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                return;
            }
        }
    }

    /** (dev/tests) pulls hook i loose at once. */
    public void maakLos(ServerLevel sl, int i) {
        if (i < haken.size()) {
            Haak h = haken.get(i);
            h.losTot = sl.getGameTime() + openTijd(spelersFase);
            h.trekker = null;
        }
    }

    public int hakenAantal() {
        return haken.size();
    }

    public int hakenLos() {
        long nu = level().getGameTime();
        return (int) haken.stream().filter(h -> h.los(nu)).count();
    }

    private void hakenTick(ServerLevel sl) {
        long nu = sl.getGameTime();
        for (Haak h : haken) {
            Vec3 v = Z7KerkerPlekken.HAKEN.get(h.nummer);
            // pulling: stay by it
            if (h.trekker != null) {
                ServerPlayer p = sl.getEntity(h.trekker) instanceof ServerPlayer sp && sp.isAlive() ? sp : null;
                if (p == null || p.position().distanceToSqr(v) > 9) {
                    if (p != null) {
                        p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.demper.haak.los_gelaten").withStyle(ChatFormatting.GRAY));
                    }
                    h.trekker = null;
                } else if (++h.trekT >= TREK_TICKS) {
                    h.trekker = null;
                    h.losTot = nu + openTijd(spelersFase);
                    h.dichtT = 0;
                    sl.playSound(null, v.x, v.y, v.z, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.6f, 0.8f);
                    sl.sendParticles(new DustParticleOptions(ROZE_GLOED, 1.6f), v.x, v.y + 1.5, v.z, 30, 0.4, 1, 0.4, 0.05);
                    p.sendOverlayMessage(Component.translatable("vadsrijk.z7kerker.demper.haak.los").withStyle(ChatFormatting.LIGHT_PURPLE));
                } else if (h.trekT % 8 == 0) {
                    sl.playSound(null, v.x, v.y, v.z, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1f, 0.6f + h.trekT / 60f);
                }
            }
            // the rope from the hook to the core: pink when loose, grey when fast
            if (nu % 5 == 0) {
                Vec3 k = Vec3.atBottomCenterOf(Z7KerkerPlekken.KERN).add(0.5, 5, 0.5);
                int kleur = h.los(nu) ? ROZE_GLOED : 0x7A7884;
                for (int s = 1; s < 8; s++) {
                    Vec3 q = v.add(0, 2.5, 0).lerp(k, s / 8.0);
                    sl.sendParticles(new DustParticleOptions(kleur, 1.1f), q.x, q.y, q.z, 1, 0, 0, 0, 0);
                }
            }
        }
        // the Dempers fasten loose hooks again
        hulpOver(sl);
        for (UUID u : hulpjes) {
            if (!(sl.getEntity(u) instanceof VadsrijkMob m)) {
                continue;
            }
            Haak doel = null;
            double best = Double.MAX_VALUE;
            for (Haak h : haken) {
                double d = h.los(nu) ? m.position().distanceToSqr(Z7KerkerPlekken.HAKEN.get(h.nummer)) : Double.MAX_VALUE;
                if (d < best) {
                    best = d;
                    doel = h;
                }
            }
            if (doel == null) {
                continue;
            }
            Vec3 v = Z7KerkerPlekken.HAKEN.get(doel.nummer);
            if (best > 2.4 * 2.4) {
                if (nu % 20 == 0) {
                    m.getNavigation().moveTo(v.x, v.y, v.z, 1.0);
                }
            } else if (++doel.dichtT >= dichtTijd(spelersFase)) {
                doel.losTot = -1;
                doel.dichtT = 0;
                haakDicht++;
                sl.playSound(null, v.x, v.y, v.z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.6f, 0.6f);
                zegAlle("vadsrijk.z7kerker.demper.haak.dicht", ChatFormatting.RED);
            } else if (doel.dichtT % 10 == 0) {
                sl.sendParticles(ParticleTypes.SMOKE, v.x, v.y + 1.5, v.z, 6, 0.3, 0.5, 0.3, 0.01);
            }
        }
        if (!haken.isEmpty() && haken.stream().allMatch(h -> h.los(nu))) {
            kwartEraf(sl);
        }
    }

    /** All hooks loose: a quarter of the blanket off, Kootje dazed (dev/tests too). */
    public void kwartEraf(ServerLevel sl) {
        kwartGelukt++;
        stopHaken(sl);
        dekenEraf(sl, Math.min(3, kwartenEraf));
        kwartenEraf++;
        dekenFase = -1;
        speel("duizel");
        Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
        for (ServerPlayer p : strijders()) {
            Schade.doe(new Schade.Klap(p, this, maxVadsZonderZone() * 0.06 / Math.max(1, strijders().size()), Element.ROZE, Schade.Soort.WAAR, false,
                    "z7kerker_deken"));
        }
        kaart("vadsrijk.z7kerker.demper.kwart", ROZE_GLOED);
        zegAlle("vadsrijk.z7kerker.demper.kwart.tekst", ChatFormatting.LIGHT_PURPLE, kwartenEraf);
        praat("demper.au");
    }

    // ---- the attacks -------------------------------------------------------------------------------------------------------

    public void dempgolf(ServerLevel sl) {
        List<ServerPlayer> l = strijders();
        int n = Math.max(1, (l.size() + 1) / 2);
        for (int i = 0; i < n && i < l.size(); i++) {
            golf.leg(sl, voetVan(l.get((i + getRandom().nextInt(l.size())) % l.size())), 4, tg(30), 160);
        }
        speel("klap");
        Z6Vfx.golf(sl, voetVan(position()), 10, 0x8A8894);
        praat("demper.sst");
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        if (dekenFase >= 0) {
            if (golfCd <= 0) {
                dempgolf(sl);
                golfCd = 220;
            }
            rustT = 20;
            return;
        }
        if (golfCd <= 0) {
            dempgolf(sl);
            golfCd = 240;
            rustT = 30;
            laatsteAanval = "dempgolf";
            return;
        }
        if (zwiepCd <= 0) {
            ServerPlayer d = l.get(getRandom().nextInt(l.size()));
            Vec3 c = voetVan(position());
            Vec3 r = voetVan(d).subtract(c).multiply(1, 0, 1);
            Vec3 dir = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
            Z6Vfx.kegel(sl, c, dir, 9, 90, tg(28), ROOD);
            Z6Vfx.windup(this, tg(28));
            later(tg(28), () -> {
                speel("zwiep");
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 2f, 0.5f);
                for (ServerPlayer p : strijders()) {
                    Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                    if (v.lengthSqr() <= 81 && v.normalize().dot(dir) > Math.cos(Math.toRadians(45)) && Math.abs(p.getY() - c.y) < 3) {
                        mech(p, 0.25, "dekenzwiep");
                        duw(p, c, 1.0);
                    }
                }
            });
            zwiepCd = 200;
            rustT = tg(28) + 15;
            laatsteAanval = "dekenzwiep";
            return;
        }
        if (stampCd <= 0) {
            ServerPlayer d = l.get(getRandom().nextInt(l.size()));
            inslag(voetVan(d), 3.5, 36, 0.3, "stille_stamp", null, ParticleTypes.WHITE_ASH);
            later(tg(36), () -> speel("stamp"));
            stampCd = 130;
            rustT = 25;
            laatsteAanval = "stille_stamp";
            return;
        }
        rustT = 10;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        golfCd--;
        zwiepCd--;
        stampCd--;
        golf.tick(sl, this, 0.06);
        if (dekenFase >= 0) {
            hakenTick(sl);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount == 3 && level() instanceof ServerLevel sl && !geplofd()) {
            if (position().distanceToSqr(Vec3.atBottomCenterOf(Z7KerkerPlekken.KERN)) < 6 * 6) {   // (the arena centre is the core itself)
                BlockPos s = Z7KerkerPlekken.KERNHAL;
                teleportTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
                zetThuis(Vec3.atBottomCenterOf(s));
            }
            if (kwartenEraf == 0) {
                dekenOp(sl);   // the blanket is whole again for a fresh Kootje
            }
        }
    }

    @Override
    protected void weg(ServerLevel sl) {
        super.weg(sl);
        stopHaken(sl);
        golf.wis();
        dekenFase = -1;
    }

    @Override
    protected void naVerslagenAlle(ServerLevel sl, List<ServerPlayer> wie) {
        dekenEraf(sl, -1);
        Vec3 k = Vec3.atBottomCenterOf(Z7KerkerPlekken.KERN).add(0.5, 4, 0.5);
        Z6Vfx.zuil(sl, k, 12, ROZE_GLOED, 120);
        for (ServerPlayer p : wie) {
            Z7Toegang.meld(p, "kerker_klaar");
            p.sendSystemMessage(Component.translatable("vadsrijk.z7kerker.demper.klaar").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.titel(p, Component.translatable("vadsrijk.z7kerker.titel.klaar").withStyle(ChatFormatting.LIGHT_PURPLE),
                    Component.translatable("vadsrijk.z7kerker.titel.klaar.onder"), 80, 0xFF7AC8);
        }
    }
}
