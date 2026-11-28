package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7Toegang;

/**
 * Ketelsmoor (miniboss 1 of Het Hart van de Centrale, lv 66, De Ketelzaal): a fat copper boiler automaton that sat down on the
 * six boilers with a damper lid, so the Centrale has no steam. Set right, it whistles happily.
 * <ul>
 *   <li><b>Overdruk</b> (scales with the group): boilers go red and swell; each gets a VALVE at its foot (right-click it to vent).
 *       Not vented in time = the boiler bursts: 35 % round it and 12 % to everyone in the hall. Solo 1 boiler at a time with 11 s;
 *       3-4 players 2 boilers, 5+ 3 boilers with 7.5 s (split up!). A vented boiler blows its steam into Ketelsmoor: 3 % of his
 *       Vads for the one who turned it.</li>
 *   <li><b>Stoomstoot</b>: a red strip at someone (1 s): 22 %.</li>
 *   <li><b>Dekselslag</b>: he jumps at someone with his lid down: a red circle (1.5 s), 25 %.</li>
 *   <li>Under half his Vads the lid flies open: everything comes faster.</li>
 * </ul>
 */
public class Ketelsmoor extends Z7Baas {
    record Druk(int ketel, UUID klep, long tot) {
    }

    private final List<Druk> druk = new ArrayList<>();
    private int drukCd = 160, stootCd = 90, slagCd = 200;
    /** Gametests: boilers that burst / were vented. */
    public int gebarsten, ontlucht;

    public Ketelsmoor(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "ketelsmoor";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "stoot", "deksel", "fluit", "sprong"};
    }

    @Override
    protected double hp(int level) {
        return 9000 + 320 * level;
    }

    @Override
    protected double klap(int level) {
        return 18 + 2.1 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.VUUR;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.5};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.5;
    }

    @Override
    protected void opFase(int fase) {
        kaart("vadsrijk.z7kerker.ketelsmoor.fase", PAARS);
        zeg("vadsrijk.z7kerker.ketelsmoor.deksel_open", ChatFormatting.GOLD);
        speel("deksel");
    }

    /** How many boilers go at once and how long you have (ticks), by the fighters now. */
    public int tegelijk() {
        int n = Math.max(1, strijders().size());
        return n <= 2 ? 1 : n <= 4 ? 2 : 3;
    }

    public int drukTijd() {
        int n = Math.max(1, strijders().size());
        return tg(n <= 1 ? 220 : n <= 2 ? 190 : 150);
    }

    static Vec3 klepPlek(int ketel) {
        BlockPos k = Z7KerkerPlekken.KETELS.get(ketel);
        Vec3 c = Vec3.atBottomCenterOf(Z7KerkerPlekken.KETELZAAL);
        Vec3 v = Vec3.atBottomCenterOf(k);
        Vec3 d = c.subtract(v).multiply(1, 0, 1).normalize();
        return v.add(d.scale(2.8));
    }

    /** Puts boilers under pressure (dev/tests too). */
    public void overdruk(ServerLevel sl) {
        List<Integer> vrij = new ArrayList<>();
        for (int i = 0; i < Z7KerkerPlekken.KETELS.size(); i++) {
            int ii = i;
            if (druk.stream().noneMatch(d -> d.ketel() == ii)) {
                vrij.add(i);
            }
        }
        int n = Math.min(tegelijk(), vrij.size());
        long tot = sl.getGameTime() + drukTijd();
        for (int i = 0; i < n; i++) {
            int ketel = vrij.remove(getRandom().nextInt(vrij.size()));
            Z3Doel klep = Z7KerkerRegistry.KLEP.get().create(sl, EntitySpawnReason.SPAWNER);
            if (klep == null) {
                continue;
            }
            klep.koppel(this, ketel, 1000, klepPlek(ketel));
            klep.zetRaakbaar(false);
            sl.addFreshEntity(klep);
            druk.add(new Druk(ketel, klep.getUUID(), tot));
            Vec3 k = Vec3.atBottomCenterOf(Z7KerkerPlekken.KETELS.get(ketel));
            Z6Vfx.cirkel(sl, k, 7, (int) (tot - sl.getGameTime()), ROOD);
            Z6Vfx.zuil(sl, klep.position(), 3, ROZE_GLOED, (int) (tot - sl.getGameTime()));
        }
        speel("fluit");
        zegAlle("vadsrijk.z7kerker.ketelsmoor.overdruk", ChatFormatting.RED, n);
        sl.playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2f, 0.6f);
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        for (Druk k : List.copyOf(druk)) {
            if (k.klep().equals(d.getUUID())) {
                druk.remove(k);
                ontlucht++;
                d.speel("open");
                d.discard();
                Vec3 v = Vec3.atBottomCenterOf(Z7KerkerPlekken.KETELS.get(k.ketel())).add(0, 3, 0);
                sl.sendParticles(new DustParticleOptions(STOOM, 2.4f), v.x, v.y, v.z, 60, 0.8, 1.2, 0.8, 0.05);
                sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y, v.z, 20, 0.5, 0.8, 0.5, 0.05);
                sl.playSound(null, v.x, v.y, v.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.5f, 1.2f);
                p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.z7kerker.ketelsmoor.ontlucht").withStyle(ChatFormatting.LIGHT_PURPLE));
                Schade.doe(new Schade.Klap(p, this, maxVadsZonderZone() * 0.03, Element.GEEN, Schade.Soort.WAAR, false, "z7kerker_klep"));
                return;
            }
        }
    }

    private void barst(ServerLevel sl, Druk k) {
        gebarsten++;
        if (sl.getEntity(k.klep()) != null) {
            sl.getEntity(k.klep()).discard();
        }
        Vec3 v = Vec3.atBottomCenterOf(Z7KerkerPlekken.KETELS.get(k.ketel()));
        sl.sendParticles(ParticleTypes.EXPLOSION, v.x, v.y + 2, v.z, 3, 1, 1, 1, 0);
        sl.sendParticles(new DustParticleOptions(0xFFFFFF, 2.6f), v.x, v.y + 2, v.z, 80, 3, 1.5, 3, 0.1);
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6f, 0.8f);
        List<ServerPlayer> dichtbij = mechRond(v, 7, 0.35, "overdruk");
        for (ServerPlayer p : strijders()) {
            if (!dichtbij.contains(p)) {
                mech(p, 0.12, "overdruk_stoom");
            }
        }
        zegAlle("vadsrijk.z7kerker.ketelsmoor.barst", ChatFormatting.RED);
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        boolean snel = fase() >= 1;
        if (drukCd <= 0 && druk.isEmpty()) {
            overdruk(sl);
            drukCd = snel ? 300 : 380;
            rustT = 30;
            laatsteAanval = "overdruk";
            return;
        }
        if (slagCd <= 0) {
            ServerPlayer d = l.get(getRandom().nextInt(l.size()));
            Vec3 naar = voetVan(d);
            speel("sprong");
            zSpring(naar, tg(30), 4);
            inslag(naar, 4, 30, 0.25, "dekselslag", null, ParticleTypes.CLOUD);
            slagCd = snel ? 160 : 220;
            rustT = tg(30) + 20;
            laatsteAanval = "dekselslag";
            return;
        }
        if (stootCd <= 0) {
            ServerPlayer d = l.get(getRandom().nextInt(l.size()));
            Vec3 a = voetVan(position()), r = voetVan(d).subtract(a).multiply(1, 0, 1);
            r = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
            Vec3 b = a.add(r.scale(14));
            Z6Vfx.lijn(sl, a, b, 2.6, tg(20), ROOD);
            Z6Vfx.windup(this, tg(20));
            later(tg(20), () -> {
                speel("stoot");
                sl.sendParticles(new DustParticleOptions(STOOM, 2f), (a.x + b.x) / 2, a.y + 1.2, (a.z + b.z) / 2, 80, Math.abs(b.x - a.x) / 3, 0.4,
                        Math.abs(b.z - a.z) / 3, 0.02);
                sl.playSound(null, blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 2f, 0.6f);
                for (ServerPlayer p : strijders()) {
                    if (inStrook(p.position(), a, b, 2.6) && Math.abs(p.getY() - a.y) < 3) {
                        mech(p, 0.22, "stoomstoot");
                    }
                }
            });
            stootCd = snel ? 100 : 140;
            rustT = 30;
            laatsteAanval = "stoomstoot";
            return;
        }
        rustT = 10;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        drukCd--;
        stootCd--;
        slagCd--;
        long nu = sl.getGameTime();
        for (Druk k : List.copyOf(druk)) {
            if (nu >= k.tot()) {
                druk.remove(k);
                barst(sl, k);
            } else if (nu % 10 == 0) {
                Vec3 v = Vec3.atBottomCenterOf(Z7KerkerPlekken.KETELS.get(k.ketel())).add(0, 2.5, 0);
                sl.sendParticles(new DustParticleOptions(ROOD, 1.6f), v.x, v.y, v.z, 12, 1.2, 1.4, 1.2, 0);
                if ((k.tot() - nu) % 40 < 10) {
                    sl.playSound(null, v.x, v.y, v.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 1f, 0.5f + (float) (k.tot() - nu) / 400f);
                }
            }
        }
    }

    @Override
    protected void weg(ServerLevel sl) {
        super.weg(sl);
        for (Druk k : druk) {
            if (sl.getEntity(k.klep()) != null) {
                sl.getEntity(k.klep()).discard();
            }
        }
        druk.clear();
    }

    @Override
    protected void naVerslagen(ServerPlayer p) {
        Z7Toegang.meld(p, "ketelsmoor");
    }

    @Override
    protected void naVerslagenAlle(ServerLevel sl, List<ServerPlayer> wie) {
        for (BlockPos k : Z7KerkerPlekken.KETELS) {
            Vec3 v = Vec3.atBottomCenterOf(k).add(0, 3, 0);
            sl.sendParticles(new DustParticleOptions(ROZE_GLOED, 2f), v.x, v.y, v.z, 30, 0.6, 1, 0.6, 0.02);
        }
    }

    /** (tests) the boilers under pressure now. */
    public int onderDruk() {
        return druk.size();
    }

    @Nullable
    public UUID klepVan(int i) {
        return i < druk.size() ? druk.get(i).klep() : null;
    }
}
