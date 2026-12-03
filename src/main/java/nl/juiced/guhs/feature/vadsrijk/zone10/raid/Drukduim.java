package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 10 raid, stop 4: Maarschalk Drukduim ("de laatste deur"; SPELEN10 5.4). The arena is the heart of the Pers, round, under De Grote Pers
 * (the ceiling is one giant press plate); behind him the wall of De Grote Meter.
 * <p><b>The rule:</b> he SAYS what he does, one word per beat, and it comes at the full stop. Whoever listens has time.
 * <ul>
 *   <li>"Ik. Plet. Jou.": a circle on one player (groups of 3+: two), it lands on "Jou.";</li>
 *   <li>"Ik. Plet. Alles.": the whole floor, except next to a cushion (a cushion protects two players, then it is flat);</li>
 *   <li>"Ik. Druk. Door.": a wall of pressure slides across from one side (step aside, or jump: on a cushion it goes under you);</li>
 *   <li>"Deur. Dicht.": he stands before a door; Persknechten come out of the others;</li>
 *   <li>"Tel.": he counts the players on his thumb; at the last count everyone outside a cushion circle gets a push.</li>
 * </ul>
 * <b>Zacht</b>: every cushion he flattens is a layer; at 10 (solo 6) he sits for 8 s ("...Zacht."): double damage. <b>Phase 2</b> "Twee.
 * Nullen." (below 60 %): both thumbs, two sentences through each other (gold = left thumb, blue = right thumb), and hands fly out of De Grote
 * Meter (lines). <b>Phase 3</b> De Grote Pers (below 25 %): the ceiling comes down one block per 10 s; every cushion put under it holds it 5 s.
 * At 10 % he stops: "Ik. Kan. Niet. ...Meer." The ceiling on the floor is the enrage (a wipe: "Plat. Maar zacht plat.").
 */
public class Drukduim extends Z10RaidBaas {
    public enum Zin {
        PLET_JOU(3), PLET_ALLES(3), DRUK_DOOR(3), DEUR_DICHT(2), TEL(1);

        final int woorden;

        Zin(int woorden) {
            this.woorden = woorden;
        }
    }

    static final int TEL = 20, ZIT_TICKS = 160, PLAAT_RUST = 16;
    private final List<Lopend> lopend = new ArrayList<>();
    private final List<UUID> spul = new ArrayList<>();
    @Nullable
    private UUID plaat;
    private boolean opgezet;
    int zacht, zitT, plafond = Z10Schaal.PLAFOND_HOOG, plafondT, meterT = 20 * 12, deurT;
    /** Gametests. */
    public int zinnen, zachtGezeten, kussensPlat, geraakt;
    public final List<String> gezegd = new ArrayList<>();
    @Nullable
    public Zin laatsteZin;

    /** A sentence in the air: its words, beat, thumb, aim. */
    final class Lopend {
        final Zin zin;
        final int duim;
        int t, woord;
        final int tussen;
        final List<UUID> doelen = new ArrayList<>();
        final List<Vec3> plekken = new ArrayList<>();
        Vec3 richting = new Vec3(1, 0, 0);
        int deur;

        Lopend(Zin zin, int duim, int start, int tussen) {
            this.zin = zin;
            this.duim = duim;
            this.t = -start;
            this.tussen = tussen;
        }

        int woorden() {
            return zin == Zin.TEL ? 1 + Math.min(10, Math.max(1, strijders().size())) : zin.woorden;
        }
    }

    public Drukduim(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return "drukduim";
    }

    @Override
    public int halte() {
        return 4;
    }

    @Override
    protected boolean raidEindbaas() {
        return true;
    }

    @Override
    protected double basisHp() {
        return 62000;
    }

    @Override
    protected double basisKlap() {
        return 300;
    }

    @Override
    protected double[] fases() {
        return new double[] {0.60, 0.25};
    }

    @Override
    protected double jaagSnelheid() {
        return zitT > 0 || deurT > 0 ? 0 : 0.55;
    }

    @Override
    protected String[] actieAnimaties() {
        return new String[] {"plet", "druk", "tel", "zacht", "sla", "kan_niet"};
    }

    @Override
    protected int enrageTicks() {
        return 20 * 60 * 14;   // (the real enrage is the ceiling)
    }

    @Override
    protected double schadeFactor(@Nullable LivingEntity bron) {
        return zitT > 0 ? 2.0 : 1.0;
    }

    int zachtNodig() {
        return Z10Schaal.zacht(n());
    }

    public boolean zit() {
        return zitT > 0;
    }

    private void zetOp(ServerLevel sl) {
        opgezet = true;
        Vec3 m = Vec3.atBottomCenterOf(Z10RaidPlekken.midden(4));
        Pers p = Pers.zet(sl, m.add(0, PLAAT_RUST, 0), 48, 48, 4, Pers.PLAAT);
        if (p != null) {
            plaat = p.getUUID();
            spul.add(plaat);
        }
        for (int[] mand : Z10RaidPlekken.MANDEN[4]) {
            RaidDing d = RaidDing.zet(sl, RaidDing.MAND, 0, Z10RaidPlekken.punt(mand), 0);
            if (d != null) {
                spul.add(d.getUUID());
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : spul) {
                var e = sl.getEntity(u);
                if (e != null) {
                    e.discard();
                }
            }
        }
        spul.clear();
        super.remove(reason);
    }

    @Nullable
    Pers plaat(ServerLevel sl) {
        return plaat != null && sl.getEntity(plaat) instanceof Pers p ? p : null;
    }

    // ---- the words ----------------------------------------------------------------------------------------------------------------

    /** Starts a sentence: its first word comes after {@code start} ticks, then one word per beat. */
    public Lopend zeg(ServerLevel sl, Zin zin, int duim, int start) {
        zinnen++;
        laatsteZin = zin;
        Lopend l = new Lopend(zin, duim, start, tg(TEL));
        lopend.add(l);
        return l;
    }

    boolean praat() {
        return !lopend.isEmpty();
    }

    private void woordenTick(ServerLevel sl) {
        for (Lopend l : List.copyOf(lopend)) {
            if (l.t < 0) {
                l.t++;
                continue;
            }
            if (l.t % l.tussen == 0) {
                woord(sl, l, l.woord);
                if (l.woord == 0) {
                    richt(sl, l);
                }
                if (l.woord >= l.woorden() - 1) {
                    lopend.remove(l);
                    doe(sl, l);
                    continue;
                }
                l.woord++;
            }
            l.t++;
        }
    }

    /** One word, to everybody (big in the HUD, and in the action bar): the key {@code drukduim.woord.<zin>.<i>}. */
    private void woord(ServerLevel sl, Lopend l, int i) {
        String key = l.zin == Zin.TEL && i > 0 ? "vadsrijk.zone10raid.drukduim.tel." + Math.min(10, i)
                : "vadsrijk.zone10raid.drukduim.woord." + l.zin.name().toLowerCase(java.util.Locale.ROOT) + "." + i;
        gezegd.add(key);
        if (gezegd.size() > 40) {
            gezegd.remove(0);
        }
        int kleur = l.duim == 0 ? 0xF2C25A : 0x8AC8FF;
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.9f, l.duim == 0 ? 0.5f : 0.7f);
        for (ServerPlayer p : strijders()) {
            meld(p, key, l.duim == 0 ? ChatFormatting.GOLD : ChatFormatting.AQUA);
            CompoundTag t = new CompoundTag();
            t.putString("woord", key);
            t.putInt("kleur", kleur);
            t.putInt("duur", l.tussen + 4);
            Z10RaidPayloads.stuur(p, t);
        }
    }

    /** Gametests: a sentence aimed now (its first word said), to be done with {@link #doe}. */
    Lopend nu(ServerLevel sl, Zin zin) {
        Lopend l = new Lopend(zin, 0, 0, tg(TEL));
        laatsteZin = zin;
        richt(sl, l);
        return l;
    }

    /** At the first word: who / where / which side. */
    void richt(ServerLevel sl, Lopend l) {
        List<ServerPlayer> s = strijders();
        Vec3 m = zMidden();
        int w = l.tussen * (l.woorden() - 1);
        switch (l.zin) {
            case PLET_JOU -> {
                List<ServerPlayer> kies = new ArrayList<>(s);
                java.util.Collections.shuffle(kies, new java.util.Random(getRandom().nextLong()));
                for (int i = 0; i < Math.min(Z10Schaal.doelen(n()), kies.size()); i++) {
                    ServerPlayer p = kies.get(i);
                    Vec3 v = voetVan(p);
                    l.doelen.add(p.getUUID());
                    l.plekken.add(v);
                    Telegraaf.cirkel(sl, v, 3.6, w, l.duim == 0 ? GEEL : IJSBLAUW);
                }
            }
            case PLET_ALLES -> {
                Telegraaf.cirkel(sl, m, Z10RaidPlekken.ARENA_R, w, ROOD);
                for (Kussen k : Kussens.bij(sl, m, Z10RaidPlekken.ARENA_R + 2)) {
                    Telegraaf.veilig(sl, k.position(), 1.8, w);
                }
            }
            case DRUK_DOOR -> {
                double a = getRandom().nextInt(4) * Math.PI / 2;
                l.richting = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 rand = m.subtract(l.richting.scale(Z10RaidPlekken.ARENA_R));
                Vec3 dwars = new Vec3(-l.richting.z, 0, l.richting.x).scale(Z10RaidPlekken.ARENA_R);
                Telegraaf.lijn(sl, rand.subtract(dwars), rand.add(dwars), 2.4, w, ROOD);
            }
            case DEUR_DICHT -> {
                l.deur = getRandom().nextInt(4);
                Telegraaf.cirkel(sl, Z10RaidPlekken.deur(l.deur), 2.5, w, PAARS);
            }
            case TEL -> {
                for (Kussen k : Kussens.bij(sl, m, Z10RaidPlekken.ARENA_R + 2)) {
                    Telegraaf.veilig(sl, k.position(), 3, w);
                }
            }
        }
    }

    /** The full stop: it happens. */
    void doe(ServerLevel sl, Lopend l) {
        Vec3 m = zMidden();
        int[] plat = {0};
        switch (l.zin) {
            case PLET_JOU -> {
                anim("plet");
                for (Vec3 v : l.plekken) {
                    List<ServerPlayer> in = inCirkel(v, 3.6);
                    for (ServerPlayer p : Kussens.vang(sl, in, 3.6, plat)) {
                        geraakt++;
                        mech(p, 0.42, "plet_jou");
                    }
                    for (Kussen k : Kussens.bij(sl, v, 3.6)) {   // a cushion in the circle takes the blow too
                        Kussens.plet(sl, k);
                        plat[0]++;
                    }
                    slagEffect(sl, v, 3.6);
                }
            }
            case PLET_ALLES -> {
                anim("plet");
                for (ServerPlayer p : Kussens.vang(sl, strijders(), 1.8, plat)) {
                    geraakt++;
                    mech(p, 0.45, "plet_alles");
                }
                slagEffect(sl, m, Z10RaidPlekken.ARENA_R);
            }
            case DRUK_DOOR -> {
                anim("druk");
                drukDoor(sl, l.richting);
            }
            case DEUR_DICHT -> {
                anim("sla");
                Vec3 d = Z10RaidPlekken.deur(l.deur);
                if (testN == 0) {
                    getNavigation().stop();
                    snapTo(d.x, d.y, d.z, getYRot(), 0);
                }
                deurT = 20 * 10;
                List<Vec3> andere = new ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    if (i != l.deur) {
                        andere.add(Z10RaidPlekken.deur(i));
                    }
                }
                roepKnechten(sl, adds(Z10Schaal.adds(n())), andere);
            }
            case TEL -> {
                anim("tel");
                for (ServerPlayer p : strijders()) {
                    if (Kussens.naast(sl, p, 3.0) == null) {
                        mech(p, 0.10, "tel");
                        RaidStuk.duw(p, m, 1.4);
                    }
                }
            }
        }
        if (plat[0] > 0) {
            erbij(sl, plat[0]);
        }
    }

    private void slagEffect(ServerLevel sl, Vec3 v, double r) {
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2f, 0.4f);
        Vfx.golf(sl, v, r, 0x9AA0AC, 10);
        Vfx.schud(sl, v, r + 20, 0.7f, 12);
        sl.sendParticles(ParticleTypes.EXPLOSION, v.x, v.y + 0.3, v.z, (int) Math.max(2, r / 3), r * 0.4, 0.2, r * 0.4, 0);
    }

    /** The wall of pressure: a strip that moves across the arena; on a cushion (half a block up) or in the air it goes under you. */
    private void drukDoor(ServerLevel sl, Vec3 r) {
        Vec3 m = zMidden();
        double van = -Z10RaidPlekken.ARENA_R, tot = Z10RaidPlekken.ARENA_R, stap = 0.7;
        java.util.Set<UUID> al = new java.util.HashSet<>();
        int duur = (int) Math.ceil((tot - van) / stap);
        taak(i -> {
            double pos = van + i * stap;
            Vec3 c = m.add(r.scale(pos));
            if (i % 3 == 0) {
                Vec3 dwars = new Vec3(-r.z, 0, r.x);
                for (int k = -6; k <= 6; k++) {
                    Vec3 q = c.add(dwars.scale(k * 3.5));
                    sl.sendParticles(ParticleTypes.CLOUD, q.x, q.y + 0.4, q.z, 1, 0.2, 0.3, 0.2, 0.01);
                }
            }
            for (ServerPlayer p : strijders()) {
                double d = p.position().subtract(m).dot(r);
                if (Math.abs(d - pos) < 0.9 && !al.contains(p.getUUID()) && p.onGround() && !Kussens.erop(sl, p)) {
                    al.add(p.getUUID());
                    geraakt++;
                    mech(p, 0.3, "druk_door");
                    p.setDeltaMovement(r.x * 1.3, 0.4, r.z * 1.3);
                    p.hurtMarked = true;
                }
            }
            return i >= duur;
        });
    }

    /** Flattened cushions make him soft. */
    void erbij(ServerLevel sl, int n) {
        kussensPlat += n;
        zacht += n;
        Vfx.deeltjes(sl, Deeltje.PLUIS, position().add(0, getBbHeight() * 0.7, 0), 6 * n, 0xFFE8F4, 1.2, 0.04);
        if (zacht >= zachtNodig() && zitT == 0) {
            zacht = 0;
            zitT = ZIT_TICKS;
            zachtGezeten++;
            lopend.clear();
            getNavigation().stop();
            anim("zacht");
            zegGroep("vadsrijk.zone10raid.drukduim.zeg.zacht");
            kaartAlle("vadsrijk.zone10raid.drukduim.zit", ROZE);
            sl.playSound(null, blockPosition(), SoundEvents.WOOL_FALL, SoundSource.HOSTILE, 3f, 0.4f);
        }
    }

    /** Somebody put a cushion down: in phase 3 it holds the ceiling 5 s. */
    void gelegd(ServerLevel sl, Kussen k) {
        if (fase() >= 3 && !geplofd() && k.position().distanceToSqr(zMidden()) < (Z10RaidPlekken.ARENA_R + 2) * (Z10RaidPlekken.ARENA_R + 2)) {
            plafondT -= Z10Schaal.PLAFOND_KUSSEN;
            Vfx.deeltjes(sl, Deeltje.PLUIS, k.position().add(0, 1, 0), 10, 0xFFD8EC, 0.6, 0.06);
        }
    }

    // ---- the rotation -------------------------------------------------------------------------------------------------------------

    @Override
    protected void kiesAanval(ServerLevel sl, List<ServerPlayer> l) {
        if (l.isEmpty() || inIntro() || zitT > 0 || praat()) {
            rustT = 10;
            return;
        }
        int f = fase();
        Zin a = kies(f, null);
        zeg(sl, a, 0, 0);
        int lang = tg(TEL) * (a.woorden + 1);
        if (f >= 2) {
            Zin b = kies(f, a);
            zeg(sl, b, 1, tg(TEL) / 2);
            lang += tg(TEL) / 2;
        }
        rustT = lang + (f >= 2 ? 50 : 60);
        laatsteAanval = a.name();
    }

    Zin kies(int fase, @Nullable Zin niet) {
        List<Zin> l = new ArrayList<>(List.of(Zin.PLET_JOU, Zin.PLET_JOU, Zin.PLET_ALLES, Zin.DRUK_DOOR, Zin.DRUK_DOOR, Zin.TEL));
        if (deurT <= 0) {
            l.add(Zin.DEUR_DICHT);
        }
        if (niet != null) {
            l.removeIf(z -> z == niet || z == Zin.DEUR_DICHT || solo() && z == Zin.PLET_JOU && niet == Zin.PLET_JOU);
        }
        return l.get(getRandom().nextInt(l.size()));
    }

    @Override
    protected void bijt(ServerLevel sl, ServerPlayer d) {
        if (zitT <= 0 && !praat()) {
            anim("sla");
            zRaak(d, 1.0, "duimklap");
        }
    }

    @Override
    protected boolean bezig() {
        return zitT > 0 || deurT > 0;
    }

    @Override
    protected void vecht(ServerLevel sl, List<ServerPlayer> l) {
        if (!opgezet) {
            zetOp(sl);
        }
        if (zitT > 0) {
            zitT--;
            if (tickCount % 20 == 0) {
                Vfx.deeltjes(sl, Deeltje.HART, position().add(0, getBbHeight() + 0.4, 0), 2, 0xFF8AC0, 0.8, 0.03);
            }
            if (zitT == 0) {
                zegGroep("vadsrijk.zone10raid.drukduim.zeg.op");
                rustT = 30;
            }
        }
        if (deurT > 0 && --deurT == 0 && testN == 0) {
            Vec3 m = zMidden();
            snapTo(m.x, m.y, m.z, getYRot(), 0);
        }
        woordenTick(sl);
        if (l.isEmpty()) {
            return;
        }
        if (fase() >= 2 && --meterT <= 0) {   // hands fly out of De Grote Meter (east wall)
            meterT = 20 * 13;
            Vec3 m = zMidden();
            for (int i = 0; i < Math.min(3, 1 + m()); i++) {
                double z = (getRandom().nextDouble() * 2 - 1) * (Z10RaidPlekken.ARENA_R - 3);
                rol(m.add(Z10RaidPlekken.ARENA_R, 0, z), m.add(-Z10RaidPlekken.ARENA_R, 0, z * 0.6), 1.8, tg(34), 18, 0.2, "wijzer", ParticleTypes.CRIT, null);
            }
        }
        if (fase() >= 3) {
            plafondTick(sl, l);
        }
    }

    /** Phase 3: the ceiling comes down, one block per 10 s; on the floor = the enrage. */
    void plafondTick(ServerLevel sl, List<ServerPlayer> l) {
        Pers p = plaat(sl);
        double y0 = zMidden().y;
        if (++plafondT >= Z10Schaal.PLAFOND_STAP) {
            plafondT = 0;
            plafond--;
            for (Kussen k : Kussens.bij(sl, zMidden(), Z10RaidPlekken.ARENA_R + 2)) {
                Kussens.plet(sl, k);
            }
            sl.playSound(null, getX(), getY() + 8, getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 2.5f, 0.3f);
            Vfx.schud(sl, zMidden(), 40, 0.4f, 8);
            if (plafond <= 0) {
                if (p != null) {
                    p.naar(y0 + 0.6, 0.2);
                }
                for (ServerPlayer q : l) {
                    mech(q, 0.6, "grote_pers");
                }
                kaartAlle("vadsrijk.zone10raid.drukduim.plat", ROOD);
                if (testN == 0) {
                    Z10Raid.plat(sl, 4);
                }
                plafond = Z10Schaal.PLAFOND_HOOG;
                return;
            }
        }
        if (p != null) {
            p.naar(y0 + 2 + plafond, 0.05);
        }
    }

    @Override
    protected void opFase(int fase) {
        lopend.clear();
        if (fase == 2) {
            zegGroep("vadsrijk.zone10raid.drukduim.zeg.fase2");
            kaartAlle("vadsrijk.zone10raid.drukduim.fase2", GEEL);
        } else if (fase >= 3) {
            plafond = Z10Schaal.PLAFOND_HOOG;
            plafondT = 0;
            zegGroep("vadsrijk.zone10raid.drukduim.zeg.fase3");
            kaartAlle("vadsrijk.zone10raid.drukduim.fase3", ROOD);
        }
    }

    @Override
    public void krijgSchade(double n, @Nullable LivingEntity bron) {
        super.krijgSchade(n, bron);
        if (!geplofd() && vads() > 0 && vads() <= maxVads() * 0.10) {   // at 10 % he stops
            lopend.clear();
            anim("kan_niet");
            zegGroep("vadsrijk.zone10raid.drukduim.zeg.kan_niet");
            super.krijgSchade(vads() + 1, bron);
        }
    }

    @Override
    public List<Object[]> hudExtra() {
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[] {"vadsrijk.zone10raid.hud.zacht", zitT > 0 ? zitT / (float) ZIT_TICKS : Math.min(1f, zacht / (float) zachtNodig()), zitT > 0});
        if (fase() >= 3) {
            l.add(new Object[] {"vadsrijk.zone10raid.hud.plafond", plafond / (float) Z10Schaal.PLAFOND_HOOG, false});
        }
        return l;
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        if (!was) {
            lopend.clear();
            zitT = 0;
            if (level() instanceof ServerLevel sl) {
                Pers p = plaat(sl);
                if (p != null) {
                    p.naar(zMidden().y + PLAAT_RUST + 2, 0.1);
                }
            }
        }
        super.verslagen(laatste);
    }
}
