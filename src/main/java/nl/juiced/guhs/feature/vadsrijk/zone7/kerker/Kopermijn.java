package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import nl.juiced.guhs.feature.vadsrijk.dubbel.Dubbel;
import nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeon;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonNet;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonRij;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonType;
import nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeons;
import nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotKerker;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Boorkop;

import static nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerPlekken.*;

/**
 * De Kopermijn, the zone-7 cave run (lv 66-68). The user's wish (Ronde 18): caves must differ more in build and mechanics; this
 * one goes DOWN instead of forward, with a LIFTSCHACHT. A {@link Dungeon} of type GROT behind the copper dungeon door in the
 * entrance tunnel (the generic door / window / queue / cooldown, {@link DungeonRij}); its own run:
 * <ol>
 *   <li><b>WACHT</b>: the cage stands at the Liftstation (open to the south). Everyone in the group steps in; when every member in
 *       the mine is aboard, it shuts (3 s) and goes down.</li>
 *   <li><b>RIJDT</b>: the cage drops a block every {@link Liftkooi#TICKS_PER_BLOK} ticks to the next stop.</li>
 *   <li><b>GOLF</b>: at stops 1-3 the gallery side opens and a wave comes out of it (bigger with the group: Kopervonken + vonkjes;
 *       boring automatons + steam beetles; at stop 3 also the elite drill automaton). Beaten = "back in the cage!"; it only moves
 *       on with everyone aboard again.</li>
 *   <li><b>BAAS</b>: the bottom, De Boorput: De Ontspoorde Boorkop ({@link Boorkop}, HP for the group's size).</li>
 *   <li><b>KLAAR</b>: the personal chests, the clear, {@code z7:grot_klaar}; the cage takes whoever steps in back up.</li>
 * </ol>
 * A member who is in the mine but higher up than the cage (back in through the door after fainting) is fetched into the cage after
 * 10 s. The secret (once per player, at any time in the run): the crack between the barrels at stop 2, down the old ladder to the
 * room of the very first Guhrad: {@code z7:eerste_guhrad}. Run creatures carry U-DUBBEL keys {@code z7grot:<slot>} and a run tag;
 * older ones are refused when they load.
 */
public final class Kopermijn implements Dungeon {
    public enum Staat {
        SLAAPT, WACHT, DICHT, RIJDT, GOLF, BAAS, KLAAR
    }

    public static final String RUN_TAG = "guhs_z7grot";
    public static final String GEHEIM = "z7grot:eerste_guhrad";
    static final Kopermijn INSTANTIE = new Kopermijn();

    // the run (one: the mine is the group's private instance)
    public static Staat staat = Staat.SLAAPT;
    /** The stop the cage is at / heading for, its floor now. */
    public static int stop, doelStop, vloer = STOP_Y[0];
    static int spelers = 1, wachtT, stapT, haalT;
    static long nonce, sessie = System.nanoTime() & 0xFFFFFL;
    static final Map<String, UUID> LEVEND = new LinkedHashMap<>();
    static final Set<String> GEDAAN = new HashSet<>();
    @Nullable
    static UUID baas;
    static final Set<UUID> GEMELD = new HashSet<>();
    /** Gametests: skip DungeonRij (everyone in the mine counts as the group). */
    public static boolean TEST;

    private Kopermijn() {
    }

    static void registreer() {
        Dungeons.bron(() -> List.of(INSTANTIE));
        nl.juiced.guhs.world.TikWacht.post("Z7Kopermijn", e -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity().entityTags().contains(RUN_TAG) && !e.getEntity().entityTags().contains(runTag())) {
                e.setCanceled(true);   // a creature of an older run (a chunk saved mid-run, a restart)
            }
        });
        Haken.VERSLAGEN.add(v -> {
            for (var en : LEVEND.entrySet()) {
                if (en.getValue().equals(v.mob().getUUID())) {
                    GEDAAN.add(en.getKey());
                }
            }
        });
    }

    static String runTag() {
        return RUN_TAG + "_" + nonce;
    }

    // ==================================================================================================== Dungeon
    @Override
    public String id() {
        return MIJN;
    }

    @Override
    public DungeonType type() {
        return DungeonType.GROT;
    }

    @Override
    public Component naam() {
        return Component.translatable("vadsrijk.z7grot.naam");
    }

    @Override
    public Component onderTitel() {
        return Component.translatable("vadsrijk.z7grot.onder");
    }

    @Override
    public int zone() {
        return 7;
    }

    @Override
    public int minLv() {
        return Z7Toegang.MIJN_LV;
    }

    @Override
    public int maxLv() {
        return Z7KerkerRegistry.LV_BOORKOP;
    }

    @Override
    public boolean bevat(double x, double y, double z) {
        return inMijn(x, y, z);
    }

    @Override
    public boolean bezig() {
        return staat != Staat.SLAAPT;
    }

    @Override
    public void reset(ServerLevel sl) {
        resetRun(sl, null);
    }

    @Override
    public int clears(ServerPlayer p) {
        return GrotKerker.clears(p, MIJN);
    }

    @Override
    public void venster(ServerPlayer p, DungeonNet.Bouw b) {
        b.lijn(Component.translatable("vadsrijk.dungeon.baas", Component.translatable("vadsrijk.z7kerker.baas.boorkop")), 0xFF7A2A5A, true, false);
        b.lijn(Component.translatable("vadsrijk.z7kerker.baas.boorkop.onder").withStyle(ChatFormatting.ITALIC), 0xFF9A8094);
        b.kop(Component.translatable("vadsrijk.z7grot.venster.lift"));
        b.lijn(Component.translatable("vadsrijk.z7grot.venster.lift.uitleg"), 0xFF5A3A56);
        b.kop(Component.translatable("vadsrijk.dungeon.buit"));
        b.lijn(Component.translatable("vadsrijk.dungeon.buit.munten", 16000 + 90L * Z7KerkerRegistry.LV_BOORKOP), 0xFF5A3A56);
        b.lijn(Component.translatable("vadsrijk.z7grot.venster.stukken", Z7KerkerRegistry.LV_BOORKOP), 0xFF5A3A56);
        if (!Spelers.data(p).gezien.contains(GEHEIM)) {
            b.lijn(Component.translatable("vadsrijk.z7grot.venster.geheim"), 0xFF7A4AB0);
        }
    }

    // ==================================================================================================== who
    static List<ServerPlayer> inDeMijn(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && inMijn(p.getX(), p.getY(), p.getZ())) {
                l.add(p);
            }
        }
        return l;
    }

    /** The group's members in the mine (gametests: everyone in it). */
    static List<ServerPlayer> leden(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : inDeMijn(sl)) {
            if (TEST || DungeonRij.lid(p, MIJN) || (p.isCreative() && DungeonRij.instantie(MIJN) == null)) {
                l.add(p);
            }
        }
        return l;
    }

    static List<ServerPlayer> aanBoord(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : leden(sl)) {
            if (Liftkooi.aanBoord(p, vloer)) {
                l.add(p);
            }
        }
        return l;
    }

    static void zegAlle(ServerLevel sl, Component c) {
        for (ServerPlayer p : inDeMijn(sl)) {
            p.sendSystemMessage(c);
        }
    }

    // ==================================================================================================== the tick
    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || !sl.isLoaded(MIJN_BINNEN)) {
            return;
        }
        tick(sl);
    }

    public static void tick(ServerLevel sl) {
        long nu = sl.getGameTime();
        List<ServerPlayer> leden = leden(sl);
        if (staat == Staat.SLAAPT) {
            if (!leden.isEmpty() && (TEST || DungeonRij.magStarten(MIJN))) {
                start(sl, leden);
                if (!TEST) {
                    DungeonRij.gestart(MIJN);
                }
            }
            return;
        }
        if (nu % 2 == 0) {
            gevallen(sl, leden, nu);
        }
        if (nu % 10 == 0) {
            geheim(sl, leden);
            niveauCheck(sl, leden);
            ophalen(sl, leden);
            leiband(sl);
        }
        switch (staat) {
            case WACHT -> {
                List<ServerPlayer> boord = aanBoord(sl);
                if (!leden.isEmpty() && boord.size() >= leden.size()) {
                    if (++wachtT == 1) {
                        zegAlle(sl, Component.translatable(stop == 4 ? "vadsrijk.z7grot.lift.omhoog" : "vadsrijk.z7grot.lift.dicht").withStyle(ChatFormatting.GOLD));
                    }
                    if (wachtT >= 60) {
                        wachtT = 0;
                        Liftkooi.deur(sl, vloer, STOP_KANT[stop], -2);
                        doelStop = stop == 4 ? 0 : stop + 1;
                        staat = Staat.RIJDT;
                        stapT = 0;
                    }
                } else {
                    if (wachtT > 0) {
                        zegAlle(sl, Component.translatable("vadsrijk.z7grot.lift.wacht", boord.size(), leden.size()).withStyle(ChatFormatting.GRAY));
                    }
                    wachtT = 0;
                    if (nu % 100 == 0 && !leden.isEmpty()) {
                        for (ServerPlayer p : leden) {
                            p.sendOverlayMessage(Component.translatable("vadsrijk.z7grot.lift.instappen", boord.size(), leden.size()).withStyle(ChatFormatting.GOLD));
                        }
                    }
                }
            }
            case RIJDT -> rijd(sl);
            case GOLF -> {
                if (golfOver(sl) == 0) {
                    staat = Staat.WACHT;
                    wachtT = 0;
                    zegAlle(sl, Component.translatable(stop == 3 ? "vadsrijk.z7grot.golf.klaar.laatste" : "vadsrijk.z7grot.golf.klaar").withStyle(ChatFormatting.GREEN));
                    sl.playSound(null, SCHACHT_X + 0.5, vloer + 2, SCHACHT_Z + 0.5, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5f, 1.2f);
                } else if (nu % 100 == 0) {
                    for (ServerPlayer p : leden) {
                        p.sendOverlayMessage(Component.translatable("vadsrijk.z7grot.golf.over", golfOver(sl)).withStyle(ChatFormatting.RED));
                    }
                }
            }
            case BAAS -> {
                Boorkop b = baas(sl);
                if (b == null && GEDAAN.contains("baas")) {
                    staat = Staat.KLAAR;
                } else if (b == null && nu % 40 == 0 && sl.isLoaded(boorput())) {
                    spawnBaas(sl);
                }
            }
            case KLAAR -> {
                // the cage waits at the bottom: whoever steps in goes up (WACHT handles it once a member is aboard)
                if (!aanBoord(sl).isEmpty() && stop == 4) {
                    staat = Staat.WACHT;
                    wachtT = 0;
                }
            }
            default -> {
            }
        }
    }

    static void start(ServerLevel sl, List<ServerPlayer> leden) {
        if (!MijnBouw.gebouwd(sl)) {
            MijnBouw.bouw(sl, false);
        }
        nonce = (sessie << 20) + sl.getGameTime() % 1_000_000L;
        staat = Staat.WACHT;
        stop = 0;
        vloer = STOP_Y[0];
        wachtT = 0;
        LEVEND.clear();
        GEDAAN.clear();
        GEMELD.clear();
        baas = null;
        spelers = TEST ? Math.max(1, leden.size()) : DungeonRij.groepsGrootte(MIJN);
        Liftkooi.wisAlles(sl);
        Liftkooi.bouwOp(sl, 0, true);
        for (ServerPlayer p : leden) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z7grot.start").withStyle(ChatFormatting.GOLD));
            if (spelers > 1) {
                p.sendSystemMessage(Component.translatable("vadsrijk.grotkerker.start.groep", spelers).withStyle(ChatFormatting.GRAY));
            }
        }
        sl.playSound(null, MIJN_BINNEN, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.4f, 0.6f);
    }

    /** One step of the ride (every TICKS_PER_BLOK ticks); at the goal the stop opens. */
    static void rijd(ServerLevel sl) {
        if (++stapT < Liftkooi.TICKS_PER_BLOK) {
            return;
        }
        stapT = 0;
        int doelY = STOP_Y[doelStop];
        if (vloer == doelY) {
            aangekomen(sl);
            return;
        }
        int dy = doelY < vloer ? -1 : 1;
        Liftkooi.stap(sl, vloer, dy, aanBoord(sl));
        vloer += dy;
    }

    static void aangekomen(ServerLevel sl) {
        stop = doelStop;
        Liftkooi.deur(sl, vloer, -2, STOP_KANT[stop]);
        sl.playSound(null, SCHACHT_X + 0.5, vloer + 2, SCHACHT_Z + 0.5, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8f, 0.6f);
        for (ServerPlayer p : inDeMijn(sl)) {
            if (stop >= 1 && stop <= 4) {
                RijkScenes.titel(p, Component.translatable("vadsrijk.z7grot.stop." + stop).withStyle(ChatFormatting.GOLD),
                        Component.translatable("vadsrijk.z7grot.stop." + stop + ".onder"), 50, 0xE0884A);
            }
        }
        if (stop >= 1 && stop <= 3) {
            golf(sl, stop);
            staat = Staat.GOLF;
        } else if (stop == 4) {
            staat = GEDAAN.contains("baas") ? Staat.KLAAR : Staat.BAAS;
            if (staat == Staat.BAAS) {
                spawnBaas(sl);
            }
        } else {
            staat = GEDAAN.contains("baas") ? Staat.KLAAR : Staat.WACHT;
            if (GEDAAN.contains("baas")) {
                zegAlle(sl, Component.translatable("vadsrijk.z7grot.boven").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    // ==================================================================================================== the waves
    record Golflid(String naam, int lv, boolean elite) {
    }

    /** What comes out of stop s's gallery for a group of n (Ronde 18: a wave per stop, bigger with the group). */
    public static List<Golflid> golfVoor(int s, int n) {
        List<Golflid> l = new ArrayList<>();
        int extra = Math.max(0, Math.min(3, n - 1));
        switch (s) {
            case 1 -> {
                for (int i = 0; i < 2 + extra; i++) {
                    l.add(new Golflid("kopervonk", 66, false));
                }
                for (int i = 0; i < 2; i++) {
                    l.add(new Golflid("vonkje", 66, false));
                }
            }
            case 2 -> {
                for (int i = 0; i < 1 + (extra + 1) / 2; i++) {
                    l.add(new Golflid("automaat_boor", 67, false));
                }
                for (int i = 0; i < 2 + extra / 2 + 1; i++) {
                    l.add(new Golflid("stoomkever", 67, false));
                }
            }
            default -> {
                for (int i = 0; i < 2 + extra / 2; i++) {
                    l.add(new Golflid("stoomkever", 67, false));
                }
                for (int i = 0; i < 1 + (extra + 1) / 2; i++) {
                    l.add(new Golflid("kopervonk", 67, false));
                }
                l.add(new Golflid("automaat_boor", 68, true));
            }
        }
        return l;
    }

    static void golf(ServerLevel sl, int s) {
        List<BlockPos> plekken = MijnBouw.plekken(sl, s);
        if (plekken.isEmpty()) {
            BlockPos g = galerij(s);
            if (g != null) {
                plekken = List.of(g);
            }
        }
        List<Golflid> golf = golfVoor(s, spelers);
        int i = 0;
        for (Golflid g : golf) {
            BlockPos p = plekken.get((i * 7 + sl.getRandom().nextInt(3)) % plekken.size());
            Set<Affix> af = EnumSet.noneOf(Affix.class);
            if (g.elite()) {
                Affix[] alle = Affix.values();
                for (int a = 1; a < Math.min(3, spelers); a++) {
                    af.add(alle[sl.getRandom().nextInt(alle.length)]);
                }
            }
            String slot = "s" + s + "_" + i;
            VadsrijkMob m = Z7Mobs.zet(sl, g.naam(), p, g.lv(), g.elite(), af, "grot:" + MIJN + (g.elite() ? "#elite" : "#golf"), RUN_TAG, runTag());
            if (m != null) {
                m.zetLevenExtra(nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotKerker.LEVEN_PAK);   // 1.11.1: like the other caves
                Dubbel.merk(m, "z7grot:" + slot);
                LEVEND.put(slot, m.getUUID());
                nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx.zand(sl, m.position(), 1.0);
            } else {
                GEDAAN.add(slot);
            }
            i++;
        }
        zegAlle(sl, Component.translatable("vadsrijk.z7grot.golf.komt", golf.size()).withStyle(ChatFormatting.RED));
        sl.playSound(null, SCHACHT_X + 0.5, vloer + 2, SCHACHT_Z + 0.5, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.8f, 1.6f);
    }

    /** How many of this stop's wave are still standing (a lost one, out of the world, counts as beaten). */
    static int golfOver(ServerLevel sl) {
        int n = 0;
        for (var e : LEVEND.entrySet()) {
            if (!e.getKey().startsWith("s" + stop + "_") || GEDAAN.contains(e.getKey())) {
                continue;
            }
            Entity m = sl.getEntity(e.getValue());
            if (m instanceof VadsrijkMob v && !v.geplofd() && !v.isRemoved()) {
                n++;
            } else if (m == null && sl.isLoaded(galerij(stop))) {
                GEDAAN.add(e.getKey());
            }
        }
        return n;
    }

    /** A run creature that wandered into the shaft or out of the mine goes back to its gallery. */
    static void leiband(ServerLevel sl) {
        for (var e : LEVEND.entrySet()) {
            if (GEDAAN.contains(e.getKey()) || !(sl.getEntity(e.getValue()) instanceof VadsrijkMob m) || !e.getKey().startsWith("s")) {
                continue;
            }
            int s = e.getKey().charAt(1) - '0';
            BlockPos g = galerij(s);
            if (g != null && (!inMijn(m.getX(), m.getY(), m.getZ()) || m.getY() < STOP_Y[s] - 2)) {
                m.teleportTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5);
            }
        }
    }

    // ==================================================================================================== the boss
    @Nullable
    static Boorkop baas(ServerLevel sl) {
        if (baas != null && sl.getEntity(baas) instanceof Boorkop b && !b.isRemoved() && !b.geplofd()) {
            return b;
        }
        if (Dubbel.zoek(sl, "z7grot:baas") instanceof Boorkop b && !b.geplofd()) {
            baas = b.getUUID();
            return b;
        }
        return null;
    }

    @Nullable
    public static Boorkop spawnBaas(ServerLevel sl) {
        Boorkop b = Z7KerkerRegistry.BOORKOP.get().create(sl, EntitySpawnReason.SPAWNER);
        if (b == null) {
            return null;
        }
        BlockPos p = boorput().offset(0, 0, -8);
        b.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        b.stelIn(Z7KerkerRegistry.LV_BOORKOP, null, false, EnumSet.noneOf(Affix.class));
        b.zetThuis(Vec3.atBottomCenterOf(boorput()));
        b.vasteSpelers = Math.max(1, spelers);
        b.schaal(b.vasteSpelers);
        b.spawner = "grot:" + MIJN + "#baas";
        b.addTag(RUN_TAG);
        b.addTag(runTag());
        Dubbel.merk(b, "z7grot:baas");
        sl.addFreshEntity(b);
        baas = b.getUUID();
        for (ServerPlayer q : leden(sl)) {
            b.intro(q, Spelers.data(q).gezien.add("baas:grot_" + MIJN));
        }
        return b;
    }

    /** (Boorkop) Beaten: the clears, the meld, the cooldown, the way back up. */
    public static void baasVerslagen(ServerLevel sl, Boorkop b, List<ServerPlayer> wie) {
        GEDAAN.add("baas");
        baas = null;
        staat = Staat.KLAAR;
        Set<ServerPlayer> iedereen = new HashSet<>(wie);
        for (ServerPlayer p : iedereen) {
            int n = GrotKerker.clears(p, MIJN) + 1;
            Spelers.data(p).extra(GrotKerker.DATA).putInt(MIJN + ".clears", n);
            Z7Toegang.meld(p, "grot_klaar");
            p.sendSystemMessage(Component.translatable("vadsrijk.z7grot.klaar").withStyle(ChatFormatting.GOLD));
            RijkScenes.titel(p, Component.translatable("vadsrijk.grotkerker.titel.klaar").withStyle(ChatFormatting.GOLD),
                    Component.translatable("vadsrijk.grotkerker.titel.klaar.onder", n), 70, 0xFFD24A);
        }
        if (!TEST) {
            DungeonRij.klaar(sl, MIJN, iedereen);
        }
        zegAlle(sl, Component.translatable("vadsrijk.z7grot.terug").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    // ==================================================================================================== rules round the run
    /** Below lv 66 without the quest mark: not yet (put out by the door). */
    static void niveauCheck(ServerLevel sl, List<ServerPlayer> leden) {
        for (ServerPlayer p : leden) {
            if (!Z7Toegang.grot(p) && GEMELD.add(p.getUUID())) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7grot.te_laag", Z7Toegang.MIJN_LV).withStyle(ChatFormatting.RED));
                if (!TEST) {
                    DungeonRij.verlaat(p, MIJN);
                }
            }
        }
    }

    // ---- 113-kerkerfix: whoever falls down the shaft (out of the cage on purpose) is put out after 10 s -------------------
    public static int VAL_TICKS = 200;
    /** Who fell, and when (game time). */
    static final Map<UUID, Long> GEVALLEN = new java.util.HashMap<>();

    /** In the shaft's column (inside its walls)? */
    public static boolean inSchacht(double x, double z) {
        return Math.abs(x - (SCHACHT_X + 0.5)) <= SCHACHT_HALF + 0.5 && Math.abs(z - (SCHACHT_Z + 0.5)) <= SCHACHT_HALF + 0.5;
    }

    /** Fell: in the shaft below the cage's floor (the Boorput's floor is the cage's when it is down there). */
    public static boolean valt(ServerPlayer p) {
        return inSchacht(p.getX(), p.getZ()) && p.getY() < vloer - 1.5;
    }

    static void gevallen(ServerLevel sl, List<ServerPlayer> leden, long nu) {
        for (ServerPlayer p : leden) {
            if (!GEVALLEN.containsKey(p.getUUID()) && valt(p)) {
                GEVALLEN.put(p.getUUID(), nu);
                p.sendSystemMessage(Component.translatable("vadsrijk.z7grot.gevallen").withStyle(ChatFormatting.LIGHT_PURPLE));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, VAL_TICKS + 40, 0, false, false));
                p.resetFallDistance();
            }
        }
        for (var it = GEVALLEN.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            ServerPlayer p = sl.getPlayerByUUID(e.getKey()) instanceof ServerPlayer sp ? sp : null;
            if (p == null || !inMijn(p.getX(), p.getY(), p.getZ())) {
                it.remove();   // (gone already: logged out, fainted, left)
                continue;
            }
            p.resetFallDistance();
            if (nu - e.getValue() >= VAL_TICKS) {
                it.remove();
                eruit(sl, p);
            }
        }
    }

    /** Out of the cave: counts as leaving the run (the door system puts you on the stand spot in front of the door). */
    static void eruit(ServerLevel sl, ServerPlayer p) {
        p.removeEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
        if (!TEST && DungeonRij.lid(p, MIJN)) {
            DungeonRij.verlaat(p, MIJN);
        }
        if (inMijn(p.getX(), p.getY(), p.getZ())) {   // (not a member / tests: the safe spot in front of the door)
            BlockPos v = new BlockPos(SCHACHT_X, STOP_Y[0] + 4, DEUR_Z + 3);
            p.teleportTo(sl, v.getX() + 0.5, v.getY(), v.getZ() + 0.5, Set.of(), 0, p.getXRot(), true);
        }
    }

    private static final Map<UUID, Integer> BOVEN = new java.util.HashMap<>();

    /** A member higher up than the cage for 10 s (back in through the door) is fetched into it (not while it rides). */
    static void ophalen(ServerLevel sl, List<ServerPlayer> leden) {
        if (staat == Staat.RIJDT) {
            return;
        }
        for (ServerPlayer p : leden) {
            if (p.getY() > vloer + 4.5 && !Liftkooi.aanBoord(p, vloer) && !GEVALLEN.containsKey(p.getUUID())) {   // (+ on the cage's roof)
                int t = BOVEN.merge(p.getUUID(), 1, Integer::sum);
                if (t == 1) {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.z7grot.ophalen").withStyle(ChatFormatting.GOLD));
                }
                if (t >= 20) {
                    BOVEN.remove(p.getUUID());
                    p.teleportTo(sl, SCHACHT_X + 0.5, vloer + 1.05, SCHACHT_Z + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
                }
            } else {
                BOVEN.remove(p.getUUID());
            }
        }
    }

    /** 1.12.1: an active quest has the open meld objective {@code z7:eerste_guhrad}. */
    public static boolean wachtOpGeheim(ServerPlayer p) {
        for (nl.juiced.guhs.feature.vadsrijk.npc.Quest q : nl.juiced.guhs.feature.vadsrijk.npc.Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel d = q.doelen().get(i);
                if (d.type() == nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel.Type.MELD && d.doel().equals("z7:eerste_guhrad")
                        && !nl.juiced.guhs.feature.vadsrijk.npc.Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The secret room: once per player. */
    static void geheim(ServerLevel sl, List<ServerPlayer> leden) {
        for (ServerPlayer p : leden) {
            if (Math.abs(p.getX() - GUHRAD_KAMER.getX()) <= 7 && Math.abs(p.getZ() - GUHRAD_KAMER.getZ()) <= 7 && Math.abs(p.getY() - GUHRAD_KAMER.getY()) < 6) {
                gevonden(p);
            }
        }
    }

    public static boolean gevonden(ServerPlayer p) {
        if (!Spelers.data(p).gezien.add(GEHEIM)) {
            // 1.12.1: found before the quest was taken: the room still melds while the quest waits for it (no title/messages again)
            if (wachtOpGeheim(p)) {
                Z7Toegang.meld(p, "eerste_guhrad");
            }
            return false;
        }
        Z7Toegang.meld(p, "eerste_guhrad");
        RijkScenes.titel(p, Component.translatable("vadsrijk.z7grot.geheim.titel").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("vadsrijk.z7grot.geheim.onder"), 90, 0xFF7AC8);
        for (int i = 1; i <= 3; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z7grot.geheim." + i).withStyle(i == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 0.8f);
        return true;
    }

    // ==================================================================================================== reset
    public static void resetRun(ServerLevel sl, @Nullable String melding) {
        for (UUID u : LEVEND.values()) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        Boorkop b = baas(sl);
        if (b != null) {
            b.discard();
        }
        LEVEND.clear();
        GEDAAN.clear();
        GEVALLEN.clear();
        baas = null;
        if (staat != Staat.SLAAPT && sl.isLoaded(MIJN_BINNEN)) {
            Liftkooi.wisAlles(sl);
            Liftkooi.bouwOp(sl, 0, true);
        }
        staat = Staat.SLAAPT;
        stop = 0;
        vloer = STOP_Y[0];
        wachtT = 0;
        if (melding != null) {
            zegAlle(sl, Component.translatable(melding).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    public static String info() {
        return "kopermijn: " + staat + ", stop " + stop + " -> " + doelStop + ", vloer y " + vloer + ", groep " + spelers + ", levend " + LEVEND.size()
                + ", verslagen " + GEDAAN.size();
    }
}
