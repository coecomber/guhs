package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.emotes.Emote;
import nl.juiced.guhs.feature.emotes.GuhEmotes;
import nl.juiced.guhs.feature.vadsrijk.klassen.schot.Schoten;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Spelinvoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * "De Slag om de Kers": the cake fight on the giant cake. 3 minutes, four teams of three (Beer, Zwaan, Hert, Das); cake knights fill the
 * empty places. Right-click = throw (hold = further), shift = pie dish up for a second. A hit = 1 blob and 1 point; five blobs = you are
 * caked: 4 s of blissful licking (+3 for whoever did it). A team alone on the top gets a point every 5 s; every 45 s a wedding cake
 * appears there. Never any damage: everything is own counting.
 * <p>The Das: before the reveal very neat (they sweep first), afterwards without helmets and thankful for every hit ({@code z8_onthuld} of
 * whoever started the match decides how they act; how they look is per viewer).
 */
public class TaartPotje extends Potje {
    public static final int DUUR = 3 * 60 * 20, TAARTEN = 6, KLODDERS = 5, INGETAART = 80, BIJVUL = 30, SCHAAL = 20, SCHAAL_WACHT = 80, KERS = 100, BRUID = 45 * 20;
    public static final List<String> TEAMS = List.of("beer", "zwaan", "hert", "das");
    public static final int DAS = 3;
    static final double ZWAARTE = 0.045;
    private static final int[] KLEUR = {0xFFB0492A, 0xFF4A7BD0, 0xFF3F9A4A, 0xFF8A8A94};

    enum Soort {
        AANVALLER, BEWAKER, SNOEPER
    }

    /** Everyone on the cake: a player ({@code d}) or a knight ({@code bot}). */
    static final class Vechter {
        final int team;
        @Nullable
        final Deelnemer d;
        @Nullable
        Taartridder bot;
        @Nullable
        SpelProp blij;
        Soort soort = Soort.AANVALLER;
        int klodders, punten, taarten = TAARTEN, ingetaartTot, schildTot, schildKlaar, vult, keerIngetaart;
        boolean bruid, inLucht;
        double hoogst;
        // a knight's walk
        int punt, wacht, gooi, stil;
        List<TaartKaart.Kant> weg = new ArrayList<>();
        double langs;
        Vec3 plek = Vec3.ZERO;

        Vechter(int team, @Nullable Deelnemer d) {
            this.team = team;
            this.d = d;
        }

        boolean ingetaart(int t) {
            return t < ingetaartTot;
        }
    }

    final List<Vechter> vechters = new ArrayList<>();
    final int[] kers = new int[4];
    private final List<Schoten.Schot> schoten = new ArrayList<>();
    private final Random rnd;
    final Vec3 m;
    private boolean onthuld, dasVerliest;
    private int kersTeam = -1, kersTijd;
    @Nullable
    private SpelProp bruidstaart;

    public TaartPotje(SpelSoort soort, ServerLevel level, long seed) {
        super(soort, level, seed);
        this.rnd = new Random(seed);
        this.m = SpelPlekken.taart();
    }

    // ---- setting up ----------------------------------------------------------------------------------------------------------------

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected void klaarzetten() {
        ServerPlayer eerste = deelnemers().isEmpty() ? null : speler(deelnemers().get(0));
        onthuld = eerste != null && Questlog.vlag(eerste, Z8Ids.VLAG_ONTHULD);
        dasVerliest = rnd.nextInt(3) != 0;
        int[] n = new int[4];
        for (Deelnemer d : deelnemers()) {
            ServerPlayer p = speler(d);
            int team = p == null ? 0 : teamVoor(p, n);
            n[team]++;
            vechters.add(new Vechter(team, d));
        }
        for (int team = 0; team < 4; team++) {
            for (int k = n[team]; k < 3; k++) {
                Vechter v = new Vechter(team, null);
                v.soort = Soort.values()[k];
                zetBot(v, k);
                vechters.add(v);
            }
        }
    }

    /** The team a player wants (Bavarois asks), else the emptiest of the three orders. */
    private int teamVoor(ServerPlayer p, int[] n) {
        int wil = Lintjes.tag(p).getIntOr("team", -1);
        if (wil >= 0 && wil < 4 && n[wil] < 3) {
            return wil;
        }
        int beste = 0;
        for (int t = 1; t < 3; t++) {
            if (n[t] < n[beste]) {
                beste = t;
            }
        }
        return n[beste] < 3 ? beste : DAS;
    }

    private void zetBot(Vechter v, int k) {
        v.punt = TaartKaart.dichtst(0, Math.PI / 4 + v.team * Math.PI / 2 + (k - 1) * 0.3);
        v.plek = TaartKaart.PUNT.get(v.punt).bij(m);
        v.wacht = 10 + rnd.nextInt(30) + (v.team == DAS && !onthuld ? 100 : 0);   // (the Das sweeps the cake first)
        v.gooi = 60 + rnd.nextInt(60);
        Taartridder g = Z8SpelenRegistry.TAARTRIDDER.get().create(level, EntitySpawnReason.EVENT);
        if (g == null) {
            return;
        }
        g.snapTo(v.plek.x, v.plek.y, v.plek.z, rnd.nextFloat() * 360, 0);
        g.setVariant(v.team == 0 ? GuhVariant.CHOCO : v.team == 1 ? GuhVariant.SNOW : v.team == 2 ? GuhVariant.MINT : GuhVariant.NORMAL);
        g.wear(v.team == DAS ? GuhClothes.KNIGHT_HELMET : GuhClothes.VR_ITEM_RIDDERHELMPJE);
        g.wear(v.team == DAS ? GuhClothes.KNIGHT_ARMOUR : GuhClothes.VR_ITEM_RIDDERCAPE);
        g.setCustomName(Component.translatable(Z8SpelKern.K + "taart.bot." + TEAMS.get(v.team) + "." + k).withColor(KLEUR[v.team] & 0xFFFFFF));
        g.setCustomNameVisible(true);
        if (v.team == DAS) {
            g.ziet = p -> !Questlog.vlag(p, Z8Ids.VLAG_ONTHULD);
            SpelProp b = maak(SpelProp.nieuw(level, v.plek, 0, "vr_z8_spel_mika", "textures/vadsrijk/z8spelen/mika.png", "idle", 1f));
            if (b != null) {
                b.ziet = p -> Questlog.vlag(p, Z8Ids.VLAG_ONTHULD);
                b.setCustomName(Component.translatable(Z8SpelKern.K + "onthuld.taart.bot." + k).withColor(KLEUR[DAS] & 0xFFFFFF));
                b.setCustomNameVisible(true);
            }
            v.blij = b;
        }
        v.bot = maak(g);
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        Vechter v = van(d);
        if (v == null) {
            return false;
        }
        int k = 0;
        for (Vechter x : vechters) {
            if (x == v) {
                break;
            }
            k += x.team == v.team ? 1 : 0;
        }
        Vec3 s = TaartKaart.start(v.team, k, m);
        float yaw = (float) Math.toDegrees(Math.atan2(-(m.x - s.x), m.z - s.z));
        naar(d, p, s, yaw, 0);
        p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "taart.team", Component.translatable(Z8SpelKern.K + "orde." + TEAMS.get(v.team))
                .withColor(KLEUR[v.team] & 0xFFFFFF)).withStyle(ChatFormatting.GOLD));
        return leen(d, p, Z8SpelenRegistry.TAART.get());
    }

    @Override
    protected void start() {
        elk((d, p) -> p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "taart.uitleg").withStyle(ChatFormatting.YELLOW)));
        if (onthuld) {
            elk((d, p) -> dasZegt(p, "voor"));
        }
    }

    /** A line of the sorry Das: only for who saw the reveal. */
    private void dasZegt(ServerPlayer p, String wat) {
        if (Questlog.vlag(p, Z8Ids.VLAG_ONTHULD)) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "onthuld.das." + wat).withStyle(ChatFormatting.GRAY));
        }
    }

    @Nullable
    Vechter van(Deelnemer d) {
        for (Vechter v : vechters) {
            if (v.d == d) {
                return v;
            }
        }
        return null;
    }

    @Nullable
    private LivingEntity lijf(Vechter v) {
        return v.d != null ? speler(v.d) : v.bot;
    }

    // ---- playing -------------------------------------------------------------------------------------------------------------------

    @Override
    protected void tik(int t) {
        for (Vechter v : vechters) {
            if (v.d != null) {
                ServerPlayer p = speler(v.d);
                if (p != null) {
                    speler(v, v.d, p, t);
                }
            } else {
                bot(v, t);
            }
        }
        kers(t);
        schoten.removeIf(s -> s.leeftijd > s.maxLeeftijd);
    }

    private void speler(Vechter v, Deelnemer d, ServerPlayer p, int t) {
        double dx = p.getX() - m.x, dy = p.getY() - m.y, dz = p.getZ() - m.z;
        if (v.ingetaart(t)) {
            p.setDeltaMovement(Vec3.ZERO);
            if (p.position().distanceToSqr(v.plek) > 0.3) {
                naar(d, p, v.plek, p.getYRot(), p.getXRot());
            }
            if (t == v.ingetaartTot - 1) {
                terug(v, d, p);
            }
            return;
        }
        if (v.taarten < TAARTEN && TaartKaart.schotel(dx, dy, dz)) {
            if (++v.vult >= BIJVUL) {
                v.vult = 0;
                v.taarten = TAARTEN;
                p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.bijgevuld").withStyle(ChatFormatting.GREEN));
                geluid(p, net.minecraft.core.Holder.direct(SoundEvents.ITEM_PICKUP), 0.8f, 1.2f);
            } else if (v.vult % 10 == 1) {
                p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.bijvullen").withStyle(ChatFormatting.YELLOW));
            }
        } else {
            v.vult = 0;
        }
        if (Spelinvoer.van(p).shift()) {
            schild(v, t);
        }
        // falling off the cake: you land in the cream
        if (!p.onGround()) {
            v.hoogst = v.inLucht ? Math.max(v.hoogst, dy) : dy;
            v.inLucht = true;
        } else if (v.inLucht) {
            v.inLucht = false;
            if (v.hoogst - dy >= 3) {
                p.resetFallDistance();
                p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.gevallen").withStyle(ChatFormatting.WHITE));
                klodder(v, null, t, p);
            }
        }
        // the wedding cake: walk up to it
        if (bruidstaart != null && !v.bruid && p.distanceToSqr(bruidstaart) < 2.6) {
            pakBruid(v, p);
        }
        LeenItem hoort = v.bruid ? Z8SpelenRegistry.BRUIDSTAART.get() : Z8SpelenRegistry.TAART.get();
        if (t % 20 == 0 && !LeenItem.heeft(p, hoort)) {
            leen(d, p, hoort);
        }
    }

    private void pakBruid(Vechter v, @Nullable ServerPlayer p) {
        weg(bruidstaart);
        bruidstaart = null;
        v.bruid = true;
        if (p != null && v.d != null) {
            leen(v.d, p, Z8SpelenRegistry.BRUIDSTAART.get());
            p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.bruid").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    boolean schild(Vechter v, int t) {
        if (t < v.schildKlaar || v.ingetaart(t)) {
            return false;
        }
        v.schildTot = t + SCHAAL;
        v.schildKlaar = t + SCHAAL + SCHAAL_WACHT;
        LivingEntity e = lijf(v);
        if (e != null) {
            level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8f, 1.5f);
            if (e instanceof ServerPlayer p) {
                p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.schaal").withStyle(ChatFormatting.AQUA));
            }
        }
        return true;
    }

    private void terug(Vechter v, Deelnemer d, ServerPlayer p) {
        v.klodders = 0;
        v.taarten = TAARTEN;
        Vec3 s = TaartKaart.start(v.team, 1, m);
        naar(d, p, s, p.getYRot(), 0);
    }

    @Override
    protected void losgelaten(Deelnemer d, ServerPlayer p, LeenItem item, int ticks) {
        Vechter v = van(d);
        int t = tikken();
        if (v == null || v.ingetaart(t) || t < v.schildTot) {
            return;
        }
        double kracht = 0.75 + 1.15 * Math.min(1, ticks / 20.0);
        Vec3 van = p.getEyePosition().add(p.getLookAngle().scale(0.5)).add(0, -0.1, 0);
        if (item == Z8SpelenRegistry.BRUIDSTAART.get()) {
            if (v.bruid) {
                v.bruid = false;
                p.getInventory().clearOrCountMatchingItems(s -> s.is(item), -1, p.inventoryMenu.getCraftSlots());
                gooi(v, p, van, p.getLookAngle().scale(kracht), true);
                leen(d, p, Z8SpelenRegistry.TAART.get());
            }
            return;
        }
        if (v.taarten <= 0) {
            p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.op").withStyle(ChatFormatting.RED));
            return;
        }
        if (t < v.gooi) {
            return;
        }
        v.gooi = t + 8;
        v.taarten--;
        gooi(v, p, van, p.getLookAngle().scale(kracht), false);
    }

    private List<LivingEntity> doelen(Vechter van) {
        List<LivingEntity> l = new ArrayList<>();
        for (Vechter x : vechters) {
            if (x.team != van.team && !x.ingetaart(tikken())) {
                LivingEntity e = lijf(x);
                if (e != null && !e.isRemoved()) {
                    l.add(e);
                }
            }
        }
        return l;
    }

    void gooi(Vechter v, LivingEntity wie, Vec3 van, Vec3 snelheid, boolean bruid) {
        Schoten.Schot s = Schoten.vuur(level, wie.getUUID(), van, snelheid);
        s.spel = true;
        s.zwaartekracht = ZWAARTE;
        s.straal = bruid ? 0.5 : 0.3;
        s.maxLeeftijd = 80;
        s.doelen = () -> doelen(v);
        s.opRaak = (x, e) -> {
            raak(v, e, x.snelheid);
            return false;
        };
        s.opEinde = (x, waar, blok) -> spat(v, waar, bruid);
        s.spoor = (sl, a, b, leeftijd) -> {
            if (leeftijd % 2 == 0) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE, b.x, b.y, b.z, 1, 0.05, 0.05, 0.05, 0);
            }
        };
        Schoten.metBeeld(s, bruid ? "guhs:vr_z8_bruidstaart" : "guhs:vr_z8_taart", bruid ? 1.4f : 0.8f, false);
        schoten.add(s);
        level.playSound(null, van.x, van.y, van.z, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, bruid ? 0.6f : 0.9f);
    }

    /** The pie lands: cream; the wedding cake splashes over 4 blocks. */
    void spat(Vechter v, Vec3 waar, boolean bruid) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), waar.x, waar.y, waar.z, bruid ? 60 : 12, 0.3, 0.2, 0.3, 0.12);
        level.playSound(null, waar.x, waar.y, waar.z, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.7f, bruid ? 0.7f : 1.3f);
        if (bruid) {
            for (LivingEntity e : doelen(v)) {
                if (e.position().add(0, 0.5, 0).distanceToSqr(waar) < 16) {
                    Vechter x = vind(e);
                    if (x != null) {
                        klodder(x, v, tikken(), e);
                    }
                }
            }
        }
    }

    @Nullable
    private Vechter vind(LivingEntity e) {
        for (Vechter x : vechters) {
            if (lijf(x) == e) {
                return x;
            }
        }
        return null;
    }

    void raak(Vechter v, LivingEntity e, Vec3 richting) {
        Vechter x = vind(e);
        int t = tikken();
        if (x == null || x.ingetaart(t)) {
            return;
        }
        if (t < x.schildTot && vanVoren(e.getLookAngle(), richting)) {
            level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
            return;
        }
        klodder(x, v, t, e);
        if (x.team == DAS && onthuld && v.d != null) {
            ServerPlayer p = speler(v.d);
            if (p != null && rnd.nextInt(4) == 0) {
                dasZegt(p, "geraakt");
            }
        } else if (x.team == 0 && x.d == null && x.soort == Soort.SNOEPER && v.d != null) {
            ServerPlayer p = speler(v.d);
            if (p != null && rnd.nextInt(3) == 0) {
                p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "taart.bram").withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /** Does a dish held towards {@code kijk} stop something flying along {@code richting}? (only from the front) */
    static boolean vanVoren(Vec3 kijk, Vec3 richting) {
        Vec3 k = new Vec3(kijk.x, 0, kijk.z), r = new Vec3(richting.x, 0, richting.z);
        return k.lengthSqr() > 1e-6 && r.lengthSqr() > 1e-6 && k.normalize().dot(r.normalize()) < -0.35;
    }

    /** One blob on x (by v, or by its own fall). */
    void klodder(Vechter x, @Nullable Vechter v, int t, LivingEntity lijf) {
        if (x.ingetaart(t)) {
            return;
        }
        x.klodders++;
        if (v != null) {
            punten(v, 1);
        }
        ServerPlayer px = x.d == null ? null : speler(x.d);
        if (px != null) {
            slagroom(px, 24);
        }
        if (x.klodders >= KLODDERS) {
            x.ingetaartTot = t + INGETAART;
            x.keerIngetaart++;
            x.plek = lijf.position();
            x.bruid = false;
            if (v != null) {
                punten(v, 3);
                ServerPlayer pv = v.d == null ? null : speler(v.d);
                if (pv != null) {
                    pv.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.ingemaakt", lijf.getDisplayName()).withStyle(ChatFormatting.GOLD));
                }
            }
            if (px != null) {
                slagroom(px, INGETAART);
                px.sendSystemMessage(Component.translatable(Z8SpelKern.K + "taart.ingetaart").withStyle(ChatFormatting.LIGHT_PURPLE));
                Taart.telIngetaart(px);
            } else if (x.bot != null) {
                x.bot.emotes.start(Emote.SMAKKEN, false, GuhEmotes.Source.SELF);
            }
            level.sendParticles(ParticleTypes.HEART, lijf.getX(), lijf.getY() + 1, lijf.getZ(), 4, 0.3, 0.3, 0.3, 0);
        }
    }

    private void punten(Vechter v, int n) {
        v.punten += n;
        if (v.d != null) {
            v.d.score += n;
        }
    }

    private void slagroom(ServerPlayer p, int ticks) {
        int groot = Lintjes.tag(p).getIntOr("slagroom", 2);   // (Bavarois: on / small / off)
        if (groot > 0) {
            SpelPayloads.stuur(p, new SpelPayloads.Slagroom(ticks * 4 + groot));
        }
        geluid(p, net.minecraft.core.Holder.direct(SoundEvents.SLIME_BLOCK_BREAK), 0.7f, 1.2f);
    }

    // ---- the cherry ----------------------------------------------------------------------------------------------------------------

    private int laag(Vechter v) {
        LivingEntity e = lijf(v);
        return e == null || v.ingetaart(tikken()) ? -1 : TaartKaart.laag(e.getX() - m.x, e.getY() - m.y, e.getZ() - m.z);
    }

    private void kers(int t) {
        int team = -1;
        for (Vechter v : vechters) {
            if (laag(v) == 3) {
                team = team == -1 || team == v.team ? v.team : -2;
            }
        }
        if (team < 0 || team != kersTeam) {
            kersTeam = team;
            kersTijd = 0;
        } else if (++kersTijd >= KERS) {
            kersTijd = 0;
            kers[team]++;
            for (Vechter v : vechters) {
                if (v.team == team && laag(v) == 3) {
                    if (v.d != null) {   // (own points too; the team's point is counted once)
                        v.d.score++;
                        ServerPlayer p = speler(v.d);
                        if (p != null) {
                            p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "taart.kers").withStyle(ChatFormatting.RED));
                        }
                    }
                }
            }
        }
        if (t % BRUID == 0 && t < DUUR && bruidstaart == null) {
            bruidstaart = maak(SpelProp.nieuw(level, m.add(-2.5, TaartKaart.HOOGTE[3], -1), 0, "vr_z8_spel_bruidstaart", "textures/vadsrijk/z8spelen/bruidstaart.png",
                    "", 1f));
            zeg(Component.translatable(Z8SpelKern.K + "taart.bruidstaart").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ---- the knights ---------------------------------------------------------------------------------------------------------------

    private void bot(Vechter v, int t) {
        if (v.bot == null) {
            return;
        }
        if (v.ingetaart(t)) {
            zet(v, v.plek, null);
            if (t == v.ingetaartTot - 1) {
                v.klodders = 0;
                v.taarten = TAARTEN;
                v.weg = new ArrayList<>();
                v.punt = TaartKaart.dichtst(0, Math.PI / 4 + v.team * Math.PI / 2);
                v.plek = TaartKaart.PUNT.get(v.punt).bij(m);
                zet(v, v.plek, null);
                v.wacht = 10;
            }
            return;
        }
        Vec3 was = v.plek;
        if (v.weg.isEmpty()) {
            if (--v.wacht <= 0) {
                kiesDoel(v, t);
            } else if (v.team == DAS && !onthuld && t < 100 && t % 20 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, v.plek.x, v.plek.y + 0.2, v.plek.z, 3, 0.4, 0.05, 0.4, 0.01);   // (sweep, sweep)
            }
        } else {
            TaartKaart.Kant k = v.weg.get(0);
            double v0 = v.soort == Soort.AANVALLER ? 0.17 : 0.14;
            v.langs += v0 / Math.max(0.1, k.lengte());
            if (v.langs >= 1) {
                v.langs = 0;
                v.punt = k.naar();
                v.weg.remove(0);
                v.plek = TaartKaart.PUNT.get(v.punt).bij(m);
                if (v.weg.isEmpty()) {
                    v.wacht = v.soort == Soort.BEWAKER ? 50 + rnd.nextInt(40) : 15 + rnd.nextInt(40);
                }
            } else {
                v.plek = TaartKaart.op(k, v.langs, m);
            }
        }
        v.stil = v.plek.distanceToSqr(was) < 1e-6 ? v.stil + 1 : 0;
        // (no taarten left: to the dish; there they are handed out)
        if (v.taarten <= 0 && TaartKaart.PUNT.get(v.punt).laag() == 0 && v.weg.isEmpty()) {
            v.taarten = TAARTEN;
        }
        if (bruidstaart != null && v.plek.distanceToSqr(bruidstaart.position()) < 12) {
            pakBruid(v, null);
        }
        Vec3 kijk = null;
        if (t >= v.gooi && (v.taarten > 0 || v.bruid) && t > 40) {
            Vechter doel = doelwit(v, t);
            if (doel != null) {
                LivingEntity e = lijf(doel);
                kijk = e.position();
                botGooi(v, e, t);
            } else {
                v.gooi = t + 10;
            }
        }
        if (t >= v.schildKlaar && rnd.nextInt(160) == 0) {
            schild(v, t);
        }
        zet(v, v.plek, kijk);
    }

    private void zet(Vechter v, Vec3 waar, @Nullable Vec3 kijk) {
        Taartridder b = v.bot;
        Vec3 d = kijk != null ? kijk.subtract(waar) : waar.subtract(b.position());
        if (d.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            b.setYRot(yaw);
            b.setYHeadRot(yaw);
            b.setYBodyRot(yaw);
        }
        b.setPos(waar.x, waar.y, waar.z);
        if (v.blij != null) {
            v.blij.setYRot(b.getYRot());
            v.blij.setPos(waar.x, waar.y, waar.z);
        }
    }

    private void kiesDoel(Vechter v, int t) {
        int laag;
        if (v.taarten <= 0 && !v.bruid) {
            laag = 0;
        } else {
            laag = switch (v.soort) {
                case BEWAKER -> rnd.nextInt(10) < 6 ? 3 : 2;
                case AANVALLER -> 1 + rnd.nextInt(3);
                case SNOEPER -> {
                    if (v.taarten > 3 && rnd.nextInt(3) == 0) {   // (eats half of its ammunition)
                        v.taarten -= 2;
                        v.bot.emotes.start(Emote.SMAKKEN, false, GuhEmotes.Source.SELF);
                    }
                    yield rnd.nextInt(3);
                }
            };
        }
        List<Integer> punten = TaartKaart.RINGPUNTEN.get(laag);
        double a = Math.atan2(v.plek.z - m.z, v.plek.x - m.x);
        int doel = laag == 0 ? TaartKaart.dichtst(0, a) : punten.get(rnd.nextInt(punten.size()));
        if (doel == v.punt) {
            doel = punten.get((punten.indexOf(doel) + 1) % punten.size());
        }
        v.weg = new ArrayList<>(TaartKaart.weg(v.punt, doel));
        v.langs = 0;
    }

    @Nullable
    private Vechter doelwit(Vechter v, int t) {
        Vechter beste = null;
        double bd = 17 * 17;
        Vec3 oog = v.plek.add(0, 0.8, 0);
        for (Vechter x : vechters) {
            LivingEntity e = lijf(x);
            if (x.team == v.team || x.ingetaart(t) || e == null) {
                continue;
            }
            double d = e.position().distanceToSqr(v.plek) * (0.6 + rnd.nextDouble());
            if (d < bd && vrijZicht(oog, e.position().add(0, e.getBbHeight() * 0.6, 0))) {
                bd = d;
                beste = x;
            }
        }
        return beste;
    }

    private boolean vrijZicht(Vec3 a, Vec3 b) {
        return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    private void botGooi(Vechter v, LivingEntity e, int t) {
        Vec3 van = v.plek.add(0, 0.85, 0);
        Vec3 naar = e.position().add(0, e.getBbHeight() * 0.5, 0);
        Vec3 d = naar.subtract(van);
        double h = Math.max(0.5, d.horizontalDistance()), hs = 0.95;
        double tijd = h / hs;
        double vy = d.y / tijd + 0.5 * ZWAARTE * (tijd + 1);
        double fout = v.soort == Soort.AANVALLER ? 0.085 : 0.12;
        if (onthuld && v.team == DAS && dasVerliest && DUUR - t < 200 && wint(DAS)) {
            fout = 0.9;   // (in the last ten counts Nummer Elf's team misses on purpose)
        }
        double yaw = Math.atan2(d.z, d.x) + rnd.nextGaussian() * fout;
        gooi(v, v.bot, van, new Vec3(Math.cos(yaw) * hs, vy + rnd.nextGaussian() * fout * 0.5, Math.sin(yaw) * hs), v.bruid);
        if (v.bruid) {
            v.bruid = false;
        } else {
            v.taarten--;
        }
        v.gooi = t + 32 + rnd.nextInt(34) + (v.soort == Soort.SNOEPER ? 20 : 0);
    }

    // ---- the score -----------------------------------------------------------------------------------------------------------------

    int teamPunten(int team) {
        int n = kers[team];
        for (Vechter v : vechters) {
            n += v.team == team ? v.punten : 0;
        }
        return n;
    }

    boolean wint(int team) {
        for (int x = 0; x < 4; x++) {
            if (x != team && teamPunten(x) >= teamPunten(team)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        Vechter v = van(d);
        if (v == null) {
            return;
        }
        MutableComponent c = Component.empty();
        for (int x = 0; x < 4; x++) {
            c.append(Component.literal((x > 0 ? "  " : "")).append(Component.translatable(Z8SpelKern.K + "orde." + TEAMS.get(x)).withColor(KLEUR[x] & 0xFFFFFF))
                    .append(" " + teamPunten(x)));
        }
        regel(tag, c);
        regel(tag, Component.translatable(Z8SpelKern.K + "taart.hud", v.bruid ? "1" : String.valueOf(v.taarten), v.klodders, KLODDERS));
    }

    @Override
    protected void naUitslag(Deelnemer d, @Nullable ServerPlayer p, @Nullable Uitslag u) {
        Vechter v = van(d);
        if (p == null || v == null) {
            return;
        }
        int beste = 0;
        for (int x = 1; x < 4; x++) {
            if (teamPunten(x) > teamPunten(beste)) {
                beste = x;
            }
        }
        p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "taart.einde", Component.translatable(Z8SpelKern.K + "orde." + TEAMS.get(beste)), teamPunten(beste),
                teamPunten(v.team)).withStyle(ChatFormatting.YELLOW));
        if (onthuld) {
            dasZegt(p, beste == DAS ? "wint" : beste == v.team ? "verliest" : "meedoen");
        }
    }

    @Override
    protected void opgeruimd() {
        for (Schoten.Schot s : schoten) {
            s.opRaak = null;
            s.opEinde = null;
            s.stop();
        }
        schoten.clear();
        bruidstaart = null;
    }

    // ---- (tests) -------------------------------------------------------------------------------------------------------------------

    int[] stand() {
        return new int[] {teamPunten(0), teamPunten(1), teamPunten(2), teamPunten(3)};
    }
}
