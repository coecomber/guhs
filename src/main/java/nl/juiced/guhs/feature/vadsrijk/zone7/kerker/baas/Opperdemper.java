package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7Toegang;

/**
 * Opperdemper Sus (miniboss 2 of Het Hart van de Centrale, lv 67, De Raderkamer): the Dempers' foreman, a Mika with enormous grey
 * earmuffs, a cap with a "Sst!" badge and a long damper stick. He keeps the Raderkamer's gears still. Beaten, he flees in smoke.
 * <ul>
 *   <li><b>Sst!</b>: grey circles under (half of) the fighters, after 1.5 s they muffle for 10 s: GEDEMPT (no sound, no boss bar)
 *       and 5 % a second. Step out.</li>
 *   <li><b>Raderzwaai</b>: he lets the big gear arm sweep half the room: a red half-disc (2 s), 30 % to whoever is in it.</li>
 *   <li><b>Dempstok</b>: a slam round himself (red circle, 1.2 s): 20 %.</li>
 *   <li>At 66 % and 33 % he whistles for Dempers: 1 solo, 2 for 2-3 players, 3 for 4+.</li>
 * </ul>
 */
public class Opperdemper extends Z7Baas {
    private final Dempzones sst = new Dempzones();
    private int sstCd = 100, zwaaiCd = 180, stokCd = 140;
    /** Gametests. */
    public int zwaaien;

    public Opperdemper(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean automaat() {
        return false;
    }

    @Override
    public String baasId() {
        return "opperdemper";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "zwaai", "stamp", "fluit"};
    }

    @Override
    protected double hp(int level) {
        return 9800 + 340 * level;
    }

    @Override
    protected double klap(int level) {
        return 20 + 2.2 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.ROZE;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.66, 0.33};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.9;
    }

    public Dempzones zones() {
        return sst;
    }

    static int dempers(int n) {
        return n <= 1 ? 1 : n <= 3 ? 2 : 3;
    }

    @Override
    protected void opFase(int fase) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        kaart("vadsrijk.z7kerker.opperdemper.fase", PAARS);
        speel("fluit");
        int n = roep(sl, "demper", dempers(strijders().size()), Vec3.atBottomCenterOf(Z7KerkerPlekken.RADERKAMER), 6);
        zegAlle("vadsrijk.z7kerker.opperdemper.dempers", ChatFormatting.GRAY, n);
        sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.HOSTILE, 2f, 1.6f);
    }

    /** Lays the "Sst!" circles under half the fighters (dev/tests too). */
    public void sst(ServerLevel sl) {
        List<ServerPlayer> l = strijders();
        int n = Math.max(1, (l.size() + 1) / 2);
        for (int i = 0; i < n && i < l.size(); i++) {
            sst.leg(sl, voetVan(l.get((i + getRandom().nextInt(l.size())) % l.size())), 3, tg(30), 200);
        }
        speel("stamp");
        praat("opperdemper.sst");
    }

    /** The gear arm sweeps the half of the room towards {@code doel} (dev/tests too). */
    public void raderzwaai(ServerLevel sl, Vec3 richting) {
        zwaaien++;
        Vec3 c = voetVan(Vec3.atBottomCenterOf(Z7KerkerPlekken.RADERKAMER));
        Vec3 r = richting.subtract(c).multiply(1, 0, 1);
        Vec3 dir = r.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : r.normalize();
        Z6Vfx.kegel(sl, c, dir, Z7KerkerPlekken.RADER_STRAAL + 1, 180, tg(40), ROOD);
        speel("zwaai");
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2f, 0.5f);
        later(tg(40), () -> {
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4f, 0.6f);
            sl.sendParticles(ParticleTypes.CRIT, c.x + dir.x * 4, c.y + 1, c.z + dir.z * 4, 60, 3, 0.5, 3, 0.2);
            for (ServerPlayer p : strijders()) {
                Vec3 v = p.position().subtract(c).multiply(1, 0, 1);
                if (v.lengthSqr() <= Math.pow(Z7KerkerPlekken.RADER_STRAAL + 1, 2) && v.dot(dir) > 0 && Math.abs(p.getY() - c.y) < 3) {
                    mech(p, 0.3, "raderzwaai");
                    duw(p, c, 0.8);
                }
            }
        });
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        if (sstCd <= 0) {
            sst(sl);
            sstCd = fase() >= 2 ? 200 : 260;
            rustT = 30;
            laatsteAanval = "sst";
            return;
        }
        if (zwaaiCd <= 0) {
            raderzwaai(sl, l.get(getRandom().nextInt(l.size())).position());
            zwaaiCd = 240;
            rustT = tg(40) + 20;
            laatsteAanval = "raderzwaai";
            return;
        }
        if (stokCd <= 0) {
            Z6Vfx.windup(this, tg(24));
            inslag(voetVan(position()), 4, 24, 0.2, "dempstok", null, ParticleTypes.CLOUD);
            later(tg(24), () -> speel("stamp"));
            stokCd = 160;
            rustT = tg(24) + 10;
            laatsteAanval = "dempstok";
            return;
        }
        rustT = 10;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        sstCd--;
        zwaaiCd--;
        stokCd--;
        sst.tick(sl, this, 0.05);
    }

    @Override
    protected void weg(ServerLevel sl) {
        super.weg(sl);
        sst.wis();
    }

    @Override
    protected void naVerslagen(ServerPlayer p) {
        Z7Toegang.meld(p, "opperdemper");
    }
}
