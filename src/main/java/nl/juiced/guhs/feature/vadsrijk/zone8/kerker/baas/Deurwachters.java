package nl.juiced.guhs.feature.vadsrijk.zone8.kerker.baas;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Kroonruine;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry;

/**
 * De Deurwachters (first miniboss of De Kroonruine, lv 79): two enchanted armours at a door, "Na u." "Nee, na u.", since the winter of
 * '32. One creature that walks as a pair.
 * <ul>
 *   <li><b>Hellebaard</b>: a red strip before the left or the right one, then the other (22 %).</li>
 *   <li><b>Buiging</b>: a red circle in front of both (20 %). <b>Na-u-dans</b>: they cross the room along a strip (24 %).</li>
 *   <li><b>Samen door de deur</b> (at 50 and 20 %): they stand before the door and nobody goes first (untouchable). Push BOTH backs
 *       (right-click the pink hands) shortly after each other: solo 8 s, two players 3 s, more 2 s. They tumble through: 5 s stunned, 8 s
 *       +40 %, and they lose 5 %. Nobody pushes for half a minute = they give up by themselves.</li>
 * </ul>
 */
public class Deurwachters extends Z8KerkerBaas {
    private static final EntityDataAccessor<Boolean> DEUR = SynchedEntityData.defineId(Deurwachters.class, EntityDataSerializers.BOOLEAN);
    public static final int OPGEVEN = 600;
    /** Side -> game time of its push. */
    private final Map<Integer, Long> duw = new HashMap<>();
    private int deurT, klap, hakCd = 50, buigCd = 110, dansCd = 160;
    /** Gametests. */
    public int hakken, buigingen, dansen, samen;

    public Deurwachters(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DEUR, false);
    }

    public boolean aanDeDeur() {
        return entityData.get(DEUR);
    }

    @Override
    public String baasId() {
        return "deurwachters";
    }

    @Override
    protected String arenaNaam() {
        return Z8KerkerRegistry.ARENA_DEURWACHTERS;
    }

    @Override
    protected String standInThema() {
        return "ketelsmoor";
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"aanval", "hak_l", "hak_r", "buig", "dans", "val"};
    }

    @Override
    protected double hp(int level) {
        return 7500 + 265 * level;
    }

    @Override
    protected double klap(int level) {
        return 18 + 2.1 * level;
    }

    @Override
    public Element standaardElement() {
        return Element.GEEN;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.5, 0.2};
    }

    @Override
    protected double jaagSnelheid() {
        return 0.7;
    }

    @Override
    protected boolean bezig() {
        return aanDeDeur();
    }

    @Override
    protected boolean immuun() {
        return aanDeDeur();
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return klap > 0 ? 1.4 : 1;
    }

    // ---- together through the door -------------------------------------------------------------------------------------------------------

    /** How long the two pushes may lie apart. */
    public static int venster(int spelers) {
        return spelers <= 1 ? 160 : spelers == 2 ? 60 : 40;
    }

    @Override
    protected void opFase(int fase) {
        if (level() instanceof ServerLevel sl) {
            samenDoor(sl);
        }
    }

    /** They stand before the door (dev/tests too). */
    public void samenDoor(ServerLevel sl) {
        ruim(Z8KerkerRegistry.DUWPLEK.get());
        duw.clear();
        deurT = 0;
        ontwaak();
        entityData.set(DEUR, true);
        getNavigation().stop();
        Vec3 m = zMidden().add(0, 0, Math.min(8, zStraal() - 5));
        setPos(m.x, m.y, m.z);
        setYRot(0);
        setYBodyRot(0);
        setYHeadRot(0);
        for (int i = 0; i < 2; i++) {
            zetDoel(sl, Z8KerkerRegistry.DUWPLEK.get(), i, 0, plek(i == 0 ? -1.7 : 1.7, 0.4, -1.4));
        }
        for (Z3Doel d : doelen(Z8KerkerRegistry.DUWPLEK.get())) {
            d.kijk(180);
        }
        kaart(key("deur.samen"), PAARS);
        praat("deur.na_u.1");
        later(24, () -> praat("deur.na_u.2"));
        zegAlle(key("deur.duw"), ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public void doelGebruikt(Z3Doel d, ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl) || d.getType() != Z8KerkerRegistry.DUWPLEK.get() || !aanDeDeur()) {
            return;
        }
        duw(sl, d.nummer, p);
    }

    /** A push in side i's back (dev/tests too). */
    public void duw(ServerLevel sl, int i, @Nullable ServerPlayer p) {
        long nu = sl.getGameTime();
        duw.put(i, nu);
        Vec3 v = plek(i == 0 ? -1.7 : 1.7, 1.2, -0.8);
        sl.sendParticles(ParticleTypes.POOF, v.x, v.y, v.z, 8, 0.3, 0.3, 0.3, 0.03);
        sl.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.4f, 0.7f + 0.3f * i);
        Long ander = duw.get(1 - i);
        if (ander == null || nu - ander > venster(strijders().size())) {
            zegAlle(key("deur.een"), ChatFormatting.GOLD);
            return;
        }
        door(sl);
    }

    private void door(ServerLevel sl) {
        samen++;
        eindeDeur();
        klap = 160;
        speel("val");
        Statussen.geef(this, Status.VERDOOFD, 100, 1, null);
        List<ServerPlayer> l = strijders();
        for (ServerPlayer p : l) {
            Schade.doe(new Schade.Klap(p, this, maxVadsZonderZone() * 0.05 / Math.max(1, l.size()), Element.GEEN, Schade.Soort.WAAR, false, "z8kerker_deur"));
        }
        kaart(key("deur.door"), GOUD);
        praat("deur.door.zin");
        sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4f, 1.2f);
        Z7Vfx.golf(sl, position(), 5, GOUD);
    }

    private void eindeDeur() {
        entityData.set(DEUR, false);
        ruim(Z8KerkerRegistry.DUWPLEK.get());
        duw.clear();
        rustT = Math.max(rustT, 30);
    }

    // ---- the moves ---------------------------------------------------------------------------------------------------------------------------

    /** The halberd of the left or the right one (dev/tests too). */
    public void hak(ServerLevel sl, boolean linkse) {
        hakken++;
        Vec3 van = plek(linkse ? 1.6 : -1.6, 0, 0.5), naar = plek(linkse ? 1.6 : -1.6, 0, 10);
        Z7Vfx.lijn(sl, van, naar, 2.6, tg(24), ROOD);
        speel(linkse ? "hak_l" : "hak_r");
        Z6Vfx.cast(this, "deur_hak", tg(24));
        later(tg(24), () -> {
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1f, 0.8f);
            Z6Vfx.zand(sl, naar, 1);
            for (ServerPlayer p : strijders()) {
                if (inStrook(p.position(), van, naar, 1.3) && Math.abs(p.getY() - van.y) < 3) {
                    mech(p, 0.22, "deur_hak");
                }
            }
        });
    }

    public void buig(ServerLevel sl) {
        buigingen++;
        Vec3 c = plek(0, 0, 3.2);
        speel("buig");
        praat("deur.buig");
        inslag(c, 4, 30, 0.2, "deur_buig", null, ParticleTypes.CRIT);
    }

    /** They cross the room (dev/tests too). */
    public void dans(ServerLevel sl, @Nullable ServerPlayer op) {
        ServerPlayer d = op != null ? op : zDoel();
        if (d == null) {
            return;
        }
        dansen++;
        kijkNaar(d.position());
        Vec3 van = position(), naar = voetVan(van.add(voor().scale(13)));
        Z7Vfx.lijn(sl, van, naar, 4.6, tg(30), ROOD);
        speel("dans");
        Z6Vfx.cast(this, "deur_dans", tg(30));
        later(tg(30), () -> {
            Set<UUID> geraakt = new HashSet<>();
            taak(t -> {
                double f = Math.min(1, t / 12.0);
                Vec3 v = van.lerp(naar, f);
                setPos(v.x, getY(), v.z);
                setDeltaMovement(Vec3.ZERO);
                for (ServerPlayer p : strijders()) {
                    if (!geraakt.contains(p.getUUID()) && vlak(p, v) < 2.6 && Math.abs(p.getY() - v.y) < 3) {
                        geraakt.add(p.getUUID());
                        mech(p, 0.24, "deur_dans");
                        Z8KerkerBaas.duw(p, v, 0.9);
                    }
                }
                return f >= 1;
            });
        });
    }

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty()) {
            return;
        }
        if (dansCd <= 0) {
            dans(sl, null);
            dansCd = 240;
            rustT = tg(30) + 30;
            laatsteAanval = "dans";
        } else if (buigCd <= 0) {
            buig(sl);
            buigCd = 170;
            rustT = tg(30) + 12;
            laatsteAanval = "buig";
        } else if (hakCd <= 0) {
            ServerPlayer d = zDoel();
            boolean li = d == null || d.position().subtract(position()).dot(links()) > 0;
            hak(sl, li);
            later(tg(18), () -> {   // "nee, na u"
                if (!aanDeDeur()) {
                    hak(sl, !li);
                }
            });
            hakCd = 110;
            rustT = tg(44) + 10;
            laatsteAanval = "hak";
        } else {
            rustT = 10;
        }
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        hakCd--;
        buigCd--;
        dansCd--;
        if (klap > 0) {
            klap--;
        }
        if (aanDeDeur()) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            deurT++;
            if (deurT % 90 == 70) {
                Vec3 c = position();
                Z7Vfx.donut(sl, c, 3.2, 8, tg(26), ROOD);
                praat("deur.na_u." + (1 + deurT / 90 % 2));
                later(tg(26), () -> {
                    Z7Vfx.golf(sl, c, 8, LILA);
                    for (ServerPlayer p : strijders()) {
                        double q = vlak(p, c);
                        if (q >= 3.2 && q <= 8 && Math.abs(p.getY() - c.y) < 3) {
                            mech(p, 0.16, "deur_na_u");
                        }
                    }
                });
            }
            if (deurT >= OPGEVEN) {
                zegAlle(key("deur.opgeven"), ChatFormatting.GRAY);
                eindeDeur();
            }
        }
    }

    @Override
    protected void opPlof() {
        entityData.set(DEUR, false);
        super.opPlof();
        praat("deur.blij");
    }

    @Override
    protected void opgevrolijktAlle(ServerLevel sl, Set<ServerPlayer> wie) {
        super.opgevrolijktAlle(sl, wie);
        zegAlle(key("deur.open"), ChatFormatting.GREEN);
    }
}
