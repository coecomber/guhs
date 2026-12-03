package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeon;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonDeurData;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonNet;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonRij;
import nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonType;
import nl.juiced.guhs.feature.vadsrijk.dungeon.Dungeons;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.DiepsteGat;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Knipperlicht;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Stutreus;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.baas.Z10KerkerBaas;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

import static nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken.*;

/**
 * De Diepe Mijn, the dungeon of zone 10 (SPELEN10 4, lv 88-89, 1-5 players, ~20 minutes; USER: a copy far off the map, entered by the cage
 * behind the door in Schacht Nul: Z10KerkerPlekken): a {@link Dungeon} behind its door in Schacht
 * Nul (the generic door / window / queue / ready check / cooldown of {@link DungeonRij}: one group at a time, the others wait in De Put).
 * Its own run, part after part (the mine is the group's private instance; nothing in it is saved, a restart starts over):
 * <ol>
 *   <li><b>De Lampenkamer</b>: take a lamp from the rack (right-click); the note at the end; everyone on the platform of the big lorrie;</li>
 *   <li><b>De Lorrietrechter</b>: one big lorrie round the pillar down (a ride, {@link MijnRit}); checkpoint at the bottom;</li>
 *   <li><b>De Donkere Zaal</b>: {@link Knipperlicht}; cheered up: the gate west opens, checkpoint behind it;</li>
 *   <li><b>De Stuttengang</b> (creatures) to <b>De Steunzaal</b>: {@link Stutreus}; cheered up: the gate north, checkpoint;</li>
 *   <li><b>De Natte Gang</b>: water at the feet, Kristalkruipers; hold the three pumps (4 s each) to empty the shaft; then the
 *       <b>emmerlift</b> down (a ride); checkpoint at its foot;</li>
 *   <li><b>Het Diepste Gat</b>: {@link DiepsteGat} with Mijnkoning Kiezelbaard; cheered up: the clear, the chests, a bowl of soup for
 *       Kiezelbaard (the pot by his throne), the little map in the archive niche behind the throne (first clear), the <b>liftkooi</b> up
 *       and out, back to Schacht Nul.</li>
 * </ol>
 * <b>Wipe</b>: nobody of the group alive in the room of a started fight for 3 s: that part starts over (the boss fresh, the lamps on, the
 * props gone), wipe counter +1, no limit. Fainting wakes you at the group's checkpoint (never in an arena). Who stays behind a ride is
 * fetched after 10 s. Run creatures carry a run tag; older ones are refused when they load. Dev: {@code /guhs vadsrijk zone10kerker}.
 */
public final class DiepeMijn implements Dungeon {
    public enum Deel {
        SLAAPT, LAMPENKAMER, TRECHTER, DONKER, STUTTEN, STEUN, NAT, EMMER, GAT, KLAAR
    }

    public static final String ID = Z10Ids.KERKER, RUN_TAG = "guhs_zone10kerker", DATA = "zone10kerker";
    public static final int LV = 88, LV_BAAS = 89, POMP_KLIKKEN = 16, WIPE_TICKS = 60, OPHAAL_TICKS = 200;
    static final DiepeMijn INSTANTIE = new DiepeMijn();
    /** The door in Schacht Nul (z10-kerker VERZOEK: DungeonDeur.EXTRA; theme "koper" until the mine has its own). */
    public static final DungeonDeurData.Deur DEUR = new DungeonDeurData.Deur(ID, true, "koper", false,
            List.of(new int[] {5107, 34, DEUR_Z, 0}, new int[] {5108, 34, DEUR_Z, 0}, new int[] {5109, 34, DEUR_Z, 0}, new int[] {5107, 35, DEUR_Z, 0},
                    new int[] {5108, 35, DEUR_Z, 1}, new int[] {5109, 35, DEUR_Z, 0}, new int[] {5107, 36, DEUR_Z, 0}, new int[] {5108, 36, DEUR_Z, 0},
                    new int[] {5109, 36, DEUR_Z, 0}),
            DEUR_VOOR, 180f, DEUR_BINNEN, 180f);

    // ---- the run (one: the mine is the group's instance) ----------------------------------------------------------------------------
    public static Deel deel = Deel.SLAAPT;
    public static int cp, spelers = 1, wipes;
    static long nonce, sessie = System.nanoTime() & 0xFFFFFL;
    @Nullable
    static UUID baas, kiezel, wortels;
    static final UUID[] POMP_ID = new UUID[3];
    static final boolean[] GEPOMPT = new boolean[3];
    static final Map<UUID, int[]> POMP_KLIK = new HashMap<>();
    static final Map<String, UUID> LEVEND = new LinkedHashMap<>();
    static final Map<String, BlockPos> THUIS = new HashMap<>();
    static final Set<String> GEDAAN = new HashSet<>();
    static final Set<UUID> INTRO = new HashSet<>();
    static final Map<UUID, Integer> ACHTER = new HashMap<>();
    static boolean gevecht, kiezelWarm;
    static int leegT, wachtT;
    /** Gametests: skip DungeonRij (everyone in the mine counts as the group). */
    public static boolean TEST;

    private DiepeMijn() {
    }

    static void registreer() {
        Dungeons.bron(() -> List.of(INSTANTIE));
        nl.juiced.guhs.feature.vadsrijk.dungeon.DungeonDeur.EXTRA.add(DEUR);   // z10-kerker VERZOEK
        nl.juiced.guhs.world.TikWacht.post("Z10DiepeMijn", e -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity().entityTags().contains(RUN_TAG) && !e.getEntity().entityTags().contains(runTag())) {
                e.setCanceled(true);   // (a creature of an older run: a chunk saved mid-run, a restart)
            }
        });
        NeoForge.EVENT_BUS.addListener(DiepeMijn::klik);
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            if (e.isDismounting() && !e.getLevel().isClientSide() && e.getEntityBeingMounted() instanceof MijnRit r && !r.uit && !r.klaar() && !r.isRemoved()
                    && e.getEntityMounting().isAlive()) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.getVehicle() instanceof MijnRit r) {
                r.uit = true;
                p.stopRiding();
                neer(p, r.baan());
                r.discard();
            }
        });
        Flauwvallen.CHECKPOINT_KIEZER.add(p -> deel != Deel.SLAAPT && lid(p) && (in(p.getX(), p.getY(), p.getZ()) || inArena(p)) ? CHECKPOINTS.get(cp) : null);
    }

    public static String runTag() {
        return RUN_TAG + "_" + nonce;
    }

    // ==================================================================================================== Dungeon
    @Override
    public String id() {
        return ID;
    }

    @Override
    public DungeonType type() {
        return DungeonType.GROT;
    }

    @Override
    public Component naam() {
        return Component.translatable("vadsrijk.zone10kerker.naam");
    }

    @Override
    public Component onderTitel() {
        return Component.translatable("vadsrijk.zone10kerker.onder");
    }

    @Override
    public int zone() {
        return 10;
    }

    @Override
    public int minLv() {
        return LV;
    }

    @Override
    public int maxLv() {
        return LV_BAAS;
    }

    @Override
    public String aanbevolenSpelers() {
        return "vadsrijk.dungeon.spelers.groep";
    }

    @Override
    public boolean bevat(double x, double y, double z) {
        return in(x, y, z);
    }

    @Override
    public boolean bezig() {
        return deel != Deel.SLAAPT;
    }

    @Override
    public void reset(ServerLevel sl) {
        resetRun(sl, null);
    }

    @Override
    public int clears(ServerPlayer p) {
        return Spelers.data(p).extra(DATA).getIntOr("clears", 0);
    }

    @Override
    public void venster(ServerPlayer p, DungeonNet.Bouw b) {
        for (String id : Z10Ids.KERKER_BAZEN) {
            b.lijn(Component.translatable("vadsrijk.dungeon.baas", Component.translatable("vadsrijk.zone10kerker.baas." + id)), 0xFF5A3A2A, true, false);
            b.lijn(Component.translatable("vadsrijk.zone10kerker.baas." + id + ".onder").withStyle(ChatFormatting.ITALIC), 0xFF8A7464);
        }
        b.kop(Component.translatable("vadsrijk.zone10kerker.venster.route"));
        b.lijn(Component.translatable("vadsrijk.zone10kerker.venster.route.uitleg"), 0xFF5A3A2A);
        b.kop(Component.translatable("vadsrijk.dungeon.buit"));
        b.lijn(Component.translatable("vadsrijk.dungeon.buit.munten", 20000 + 110L * LV_BAAS), 0xFF5A3A2A);
        b.lijn(Component.translatable("vadsrijk.zone10kerker.venster.set"), 0xFF5A3A2A);
        if (!Questlog.vlag(p, Z10Ids.GEHEIMEN.get(2))) {
            b.lijn(Component.translatable("vadsrijk.zone10kerker.venster.geheim"), 0xFF7A4AB0);
        }
    }

    // ==================================================================================================== who
    public static boolean lid(ServerPlayer p) {
        return TEST || DungeonRij.lid(p, ID) || p.isCreative() && DungeonRij.instantie(ID) == null;
    }

    static List<ServerPlayer> inDeMijn(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && in(p.getX(), p.getY(), p.getZ())) {
                l.add(p);
            }
        }
        return l;
    }

    /** The group's members in the mine (gametests: everyone in it). */
    public static List<ServerPlayer> leden(ServerLevel sl) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : inDeMijn(sl)) {
            if (lid(p)) {
                l.add(p);
            }
        }
        return l;
    }

    /** May this player hold a loan item of this kind now? (the run is on, he is in it, and the part still needs it) */
    public static boolean magHouden(ServerPlayer p, String soort) {
        if (deel == Deel.SLAAPT || !lid(p) || !in(p.getX(), p.getY(), p.getZ()) && !(p.getVehicle() instanceof MijnRit)) {
            return false;
        }
        return switch (soort) {
            case "lamp" -> deel.ordinal() <= Deel.DONKER.ordinal();
            case "stut" -> deel == Deel.STEUN || deel == Deel.STUTTEN;
            case "soep" -> deel == Deel.KLAAR;
            default -> false;
        };
    }

    static void zegAlle(ServerLevel sl, Component c) {
        for (ServerPlayer p : inDeMijn(sl)) {
            p.sendSystemMessage(c);
        }
    }

    static void zeg(ServerLevel sl, String key, ChatFormatting kleur, Object... args) {
        zegAlle(sl, Component.translatable(key, args).withStyle(kleur));
    }

    // ==================================================================================================== the tick
    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null || TEST) {
            return;
        }
        if (server.getTickCount() % 20 == 7) {
            for (ServerPlayer p : sl.players()) {
                Z10KerkerToegang.bijDeGate(sl, p);
            }
        }
        if (!sl.isLoaded(DEUR_BINNEN) && !sl.isLoaded(AANKOMST)) {
            return;
        }
        tick(sl);
    }

    public static void tick(ServerLevel sl) {
        if (sl.getGameTime() % 5 == 0) {
            stap(sl);
        }
    }

    /** One step of the run (every 5 ticks; gametests call it directly). */
    public static void stap(ServerLevel sl) {
        long nu = sl.getGameTime();
        List<ServerPlayer> leden = leden(sl);
        if (deel == Deel.SLAAPT) {
            if (!leden.isEmpty() && (TEST || DungeonRij.magStarten(ID))) {
                start(sl, leden);
                if (!TEST) {
                    DungeonRij.gestart(ID);
                }
            }
            return;
        }
        if (!TEST && nu % 20 == 0) {
            DungeonRij.uitzetten(sl, INSTANTIE);
        }
        zorg(sl, leden);
        intro(sl, leden);
        delen(sl, leden);
        wipeWacht(sl, leden);
        if (nu % 20 == 0 || TEST) {
            achterblijvers(sl, leden);
            leiband(sl);
        }
    }

    static void start(ServerLevel sl, List<ServerPlayer> leden) {
        if (!MijnBouw.gebouwd(sl)) {
            MijnBouw.bouw(sl, false);
        }
        if (!MijnBouw.poortGebouwd(sl)) {
            MijnBouw.bouwPoort(sl, false);
        }
        nonce = (sessie << 20) + sl.getGameTime() % 1_000_000L;
        wegAlles(sl);
        MijnBouw.rust(sl);
        deel = Deel.LAMPENKAMER;
        cp = 0;
        wipes = 0;
        spelers = TEST ? Math.max(1, leden.size()) : DungeonRij.groepsGrootte(ID);
        for (ServerPlayer p : leden) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.start").withStyle(ChatFormatting.GOLD));
            if (spelers > 1) {
                p.sendSystemMessage(Component.translatable("vadsrijk.grotkerker.start.groep", spelers).withStyle(ChatFormatting.GRAY));
            }
            if (Spelers.data(p).gezien.add("zone10kerker:binnen")) {
                p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.binnen").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        }
        pak(sl, "lk");
    }

    /** The run's objects: the boss of the part, the pumps, Kiezelbaard and the roots (again when their chunk loads). */
    static void zorg(ServerLevel sl, List<ServerPlayer> leden) {
        switch (deel) {
            case DONKER -> zorgBaas(sl, Z10KerkerRegistry.KNIPPERLICHT.get(), DZ, DZ_R);
            case STUTTEN, STEUN -> {
                if (deel == Deel.STEUN || iemandBij(leden, S, 40)) {
                    zorgBaas(sl, Z10KerkerRegistry.STUTREUS.get(), S, S_R);
                }
                if (deel == Deel.STUTTEN && iemandBij(leden, S, S_R - 1)) {
                    deel = Deel.STEUN;
                }
                if (iemandBij(leden, STUTTENGANG, 18)) {
                    pak(sl, "sg");
                }
            }
            case NAT -> {
                zorgPompen(sl);
                if (iemandBij(leden, NATTE_GANG, 14)) {
                    pak(sl, "ng");
                }
            }
            case GAT, KLAAR -> {
                if (deel == Deel.GAT) {
                    zorgBaas(sl, Z10KerkerRegistry.DIEPSTE_GAT.get(), G, G_R);
                }
                zorgKiezel(sl);
            }
            default -> {
            }
        }
    }

    static boolean iemandBij(List<ServerPlayer> l, BlockPos b, double r) {
        for (ServerPlayer p : l) {
            if (p.distanceToSqr(b.getX() + .5, p.getY(), b.getZ() + .5) < r * r && Math.abs(p.getY() - b.getY()) < 8) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public static Z10KerkerBaas baas(ServerLevel sl) {
        return baas != null && sl.getEntity(baas) instanceof Z10KerkerBaas b && !b.isRemoved() ? b : null;
    }

    static void zorgBaas(ServerLevel sl, EntityType<? extends Z10KerkerBaas> type, BlockPos kamer, int straal) {
        Z10KerkerBaas b = baas(sl);
        if (b != null && b.getType() == type || !sl.isLoaded(kamer)) {
            return;
        }
        spawnBaas(sl, type, kamer, straal);
    }

    /** A fresh boss of this part (dev/tests too). */
    @Nullable
    public static Z10KerkerBaas spawnBaas(ServerLevel sl, EntityType<? extends Z10KerkerBaas> type, BlockPos kamer, int straal) {
        Z10KerkerBaas oud = baas(sl);
        if (oud != null && oud.geplofd()) {
            LEVEND.put("blij_" + oud.baasId(), oud.getUUID());   // (a cheered-up boss stays: Knipperlicht lights the mine; gone with the run)
        } else if (oud != null) {
            oud.discard();
        }
        Z10KerkerBaas b = type.create(sl, EntitySpawnReason.SPAWNER);
        if (b == null) {
            return null;
        }
        Vec3 m = Vec3.atBottomCenterOf(kamer);
        b.snapTo(m.x, m.y, m.z, 0, 0);
        b.stelIn(type == Z10KerkerRegistry.DIEPSTE_GAT.get() ? LV_BAAS : LV, null, false, EnumSet.noneOf(Affix.class));
        b.kamer(m, straal);
        b.vasteSpelers = Math.max(1, spelers);
        b.schaal(b.vasteSpelers);
        b.spawner = "zone10kerker:" + b.baasId();
        b.addTag(RUN_TAG);
        b.addTag(runTag());
        sl.addFreshEntity(b);
        baas = b.getUUID();
        gevecht = false;
        leegT = 0;
        return b;
    }

    /** The first time a member walks into the room of a boss of this run: its title card. */
    static void intro(ServerLevel sl, List<ServerPlayer> leden) {
        Z10KerkerBaas b = baas(sl);
        if (b == null || b.geplofd()) {
            return;
        }
        for (ServerPlayer p : leden) {
            if (b.zDoetMee(p) && INTRO.add(new UUID(p.getUUID().getMostSignificantBits(), b.getUUID().getLeastSignificantBits()))) {
                b.intro(p, Spelers.data(p).gezien.add("baas:zone10kerker_" + b.baasId()));
            }
        }
    }

    public static boolean inArena(Player p) {
        return p.level() instanceof ServerLevel sl && baas(sl) instanceof Z10KerkerBaas b && b.zDoetMee(p);
    }

    // ---- parts ------------------------------------------------------------------------------------------------------------------------
    static void delen(ServerLevel sl, List<ServerPlayer> leden) {
        for (ServerPlayer p : leden) {
            if (!(p.getVehicle() instanceof MijnRit) && inPoort(p.getX(), p.getY(), p.getZ()) && Math.abs(p.getX() - (KOOI_BOVEN.getX() + .5)) < 1.6
                    && Math.abs(p.getZ() - (KOOI_BOVEN.getZ() + .5)) < 1.6 && Math.abs(p.getY() - KOOI_BOVEN.getY()) < 1.5) {
                rij(sl, List.of(p), MijnBanen.AFDAAL);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 140, 0, false, false));
            }
        }
        switch (deel) {
            case LAMPENKAMER -> instappen(sl, leden, STATION, 3.2, MijnBanen.TRECHTER, Deel.TRECHTER, "lorrie");
            case NAT -> {
                if (alleGepompt()) {
                    instappen(sl, leden, EMMERLIFT, 2.4, MijnBanen.EMMER, Deel.EMMER, "emmer");
                }
            }
            case KLAAR -> {
                for (ServerPlayer p : leden) {
                    if (!(p.getVehicle() instanceof MijnRit) && Math.abs(p.getX() - (KOOI.getX() + .5)) < 1.6 && Math.abs(p.getZ() - (KOOI.getZ() + .5)) < 1.6
                            && p.getY() < KOOI.getY() + 2) {
                        rij(sl, List.of(p), MijnBanen.KOOI);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Everyone of the group on the platform: after 3 s the ride goes. */
    static void instappen(ServerLevel sl, List<ServerPlayer> leden, BlockPos plek, double r, int baan, Deel daarna, String soort) {
        List<ServerPlayer> erop = new ArrayList<>();
        for (ServerPlayer p : leden) {
            if (!(p.getVehicle() instanceof MijnRit) && Math.abs(p.getX() - (plek.getX() + .5)) < r && Math.abs(p.getZ() - (plek.getZ() + .5)) < r
                    && Math.abs(p.getY() - plek.getY()) < 2.5) {
                erop.add(p);
            }
        }
        if (erop.isEmpty()) {
            wachtT = 0;
            return;
        }
        if (erop.size() < leden.size()) {
            wachtT = 0;
            for (ServerPlayer p : erop) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker." + soort + ".wacht", erop.size(), leden.size()).withStyle(ChatFormatting.GOLD));
            }
            return;
        }
        if (++wachtT == 1) {
            for (ServerPlayer p : erop) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker." + soort + ".gaat").withStyle(ChatFormatting.GOLD));
            }
            sl.playSound(null, plek, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.5f, 0.6f);
        }
        if (wachtT >= 12) {
            wachtT = 0;
            rij(sl, erop, baan);
            deel = daarna;
        }
    }

    /** Puts these players in seats of a ride (one start time; seat 0 draws the vehicle). */
    public static List<MijnRit> rij(ServerLevel sl, List<ServerPlayer> wie, int baan) {
        List<MijnRit> l = new ArrayList<>();
        long start = sl.getGameTime() + 10;
        for (int i = 0; i < wie.size(); i++) {
            ServerPlayer p = wie.get(i);
            MijnRit z = Z10KerkerRegistry.RIT.get().create(sl, EntitySpawnReason.EVENT);
            if (z == null) {
                continue;
            }
            boolean eigen = baan == MijnBanen.KOOI || baan == MijnBanen.AFDAAL;
            float zij = eigen ? 0 : (i - (wie.size() - 1) / 2f) * 0.7f;
            z.zet(baan, start, zij, i == 0 || eigen);
            p.stopRiding();
            sl.addFreshEntity(z);
            p.teleportTo(sl, z.getX(), z.getY() + 0.2, z.getZ(), Set.of(), z.getYRot(), 0, true);
            if (!p.startRiding(z, true, true)) {
                z.discard();
                neer(p, baan);
                continue;
            }
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.rit." + MijnBanen.NAMEN[baan]).withStyle(ChatFormatting.GOLD));
            l.add(z);
        }
        return l;
    }

    /** Where a ride puts its rider down. */
    static BlockPos eind(int baan) {
        return switch (baan) {
            case MijnBanen.TRECHTER -> CHECKPOINTS.get(1);
            case MijnBanen.EMMER -> CHECKPOINTS.get(4);
            case MijnBanen.AFDAAL -> AANKOMST;
            default -> DEUR_VOOR;
        };
    }

    public static BlockPos ploeghuis() {
        BlockPos b = Z10WereldPlekken.plek("zone10_ploeghuis");
        return b != null ? b : DEUR_VOOR;
    }

    static void neer(ServerPlayer p, int baan) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        BlockPos b = eind(baan);
        sl.getChunk(b);
        p.teleportTo(sl, b.getX() + 0.5, b.getY() + 0.05, b.getZ() + 0.5, Set.of(), p.getYRot(), 0, true);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    /** (MijnRit) A rider arrived. */
    static void aangekomen(ServerPlayer p, MijnRit r) {
        r.uit = true;
        p.stopRiding();
        int baan = r.baan();
        if (baan == MijnBanen.KOOI) {
            MijnLeen.allesTerug(p);
            if (!TEST && DungeonRij.lid(p, ID)) {
                DungeonRij.verlaat(p, ID);
            }
            neer(p, baan);
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kooi.boven").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        if (baan == MijnBanen.AFDAAL) {
            neer(p, baan);
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone10kerker.naam").withStyle(ChatFormatting.GOLD),
                    Component.translatable("vadsrijk.zone10kerker.afdaal.onder"), 70, 0xE0B070);
            return;
        }
        neer(p, baan);
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        if (baan == MijnBanen.TRECHTER && cp < 1) {
            cp = 1;
            deel = Deel.DONKER;
            zeg(sl, "vadsrijk.zone10kerker.trechter.onder", ChatFormatting.GRAY);
        } else if (baan == MijnBanen.EMMER && cp < 4) {
            cp = 4;
            deel = Deel.GAT;
            zeg(sl, "vadsrijk.zone10kerker.emmer.onder", ChatFormatting.GRAY);
        }
        RijkScenes.titel(p, Component.translatable("vadsrijk.zone10kerker.deel." + (baan == MijnBanen.TRECHTER ? 2 : 5)).withStyle(ChatFormatting.GOLD),
                Component.translatable("vadsrijk.zone10kerker.deel." + (baan == MijnBanen.TRECHTER ? 2 : 5) + ".onder"), 50, 0xE0B070);
    }

    // ---- the pumps --------------------------------------------------------------------------------------------------------------------
    static final Z3Doel.Doelhouder HOUDER = new Z3Doel.Doelhouder() {
        @Override
        public boolean magRaken(Player p) {
            return p instanceof ServerPlayer sp && lid(sp);
        }

        @Override
        public void kapot(Z3Doel d, @Nullable LivingEntity bron) {
        }

        @Override
        public void gebruikt(Z3Doel d, ServerPlayer p) {
            DiepeMijn.gebruikt(d, p);
        }

        @Override
        public boolean bestaat() {
            return deel != Deel.SLAAPT;
        }
    };

    @Nullable
    static Z3Doel doel(ServerLevel sl, EntityType<Z3Doel> type, int nummer, Vec3 v) {
        if (!sl.isLoaded(BlockPos.containing(v))) {
            return null;
        }
        Z3Doel d = type.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) {
            return null;
        }
        d.koppel(HOUDER, nummer, LV, 1, v);
        d.zetRaakbaar(false);
        d.addTag(RUN_TAG);
        d.addTag(runTag());
        sl.addFreshEntity(d);
        return d;
    }

    static void zorgPompen(ServerLevel sl) {
        for (int i = 0; i < 3; i++) {
            if (POMP_ID[i] != null && sl.getEntity(POMP_ID[i]) != null) {
                continue;
            }
            Z3Doel d = doel(sl, Z10KerkerRegistry.POMP.get(), i, Vec3.atBottomCenterOf(POMPEN.get(i)).add(0.5, 0.5, 0));
            if (d != null) {
                d.kijk(90);
                d.zetStand(GEPOMPT[i] ? 1 : 0);
                POMP_ID[i] = d.getUUID();
            }
        }
    }

    public static boolean alleGepompt() {
        return GEPOMPT[0] && GEPOMPT[1] && GEPOMPT[2];
    }

    static void gebruikt(Z3Doel d, ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        if (d.getType() == Z10KerkerRegistry.POMP.get()) {
            pomp(sl, p, d.nummer);
        } else if (d.getType() == Z10KerkerRegistry.KIEZELBAARD.get()) {
            kiezelbaard(sl, p, d);
        }
    }

    /** A member holds a pump (one click every 4 ticks while right-click is held): 16 in a row = 4 s = pumped (dev/tests too). */
    public static boolean pomp(ServerLevel sl, ServerPlayer p, int i) {
        if (deel != Deel.NAT) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.pomp.nog_niet").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (GEPOMPT[i]) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.pomp.al").withStyle(ChatFormatting.GRAY));
            return false;
        }
        long nu = sl.getGameTime();
        int[] t = POMP_KLIK.computeIfAbsent(p.getUUID(), k -> new int[] {-1, 0, 0});
        if (t[0] != i || nu - t[2] > 12) {
            t[0] = i;
            t[1] = 0;
        }
        t[1]++;
        t[2] = (int) nu;
        if (POMP_ID[i] != null && sl.getEntity(POMP_ID[i]) instanceof Z3Doel d) {
            d.speel("pomp");
        }
        sl.playSound(null, POMPEN.get(i), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.7f, 0.8f + t[1] * 0.03f);
        if (t[1] < POMP_KLIKKEN) {
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.pomp.bezig", t[1] * 100 / POMP_KLIKKEN).withStyle(ChatFormatting.AQUA));
            return false;
        }
        t[1] = 0;
        gepompt(sl, i);
        return true;
    }

    public static void gepompt(ServerLevel sl, int i) {
        GEPOMPT[i] = true;
        if (POMP_ID[i] != null && sl.getEntity(POMP_ID[i]) instanceof Z3Doel d) {
            d.zetStand(1);
        }
        int klaar = (GEPOMPT[0] ? 1 : 0) + (GEPOMPT[1] ? 1 : 0) + (GEPOMPT[2] ? 1 : 0);
        int lagen = SCHACHT_Y2 - SCHACHT_Y1 + 1;
        MijnBouw.schacht(sl, lagen - Math.round(lagen * klaar / 3f));
        sl.playSound(null, new BlockPos(SCHACHT_X, SCHACHT_Y2, SCHACHT_Z), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.6f, 0.6f);
        zeg(sl, klaar < 3 ? "vadsrijk.zone10kerker.pomp.klaar" : "vadsrijk.zone10kerker.pomp.alles", klaar < 3 ? ChatFormatting.AQUA : ChatFormatting.GOLD, klaar);
        if (klaar < 3) {
            List<ServerPlayer> l = leden(sl);
            if (l.size() > 0 && hulpOver(sl, "ng_extra") < 3) {
                VadsrijkMob m = Z10KerkerMobs.zet(sl, Z10KerkerMobs.KRISTALKRUIPER, m(5108, 10, -3117 - klaar * 6), LV, "zone10kerker:natte_gang", RUN_TAG, runTag());
                if (m != null) {
                    LEVEND.put("ng_extra_" + klaar, m.getUUID());
                    THUIS.put("ng_extra_" + klaar, m.blockPosition());
                }
            }
        }
    }

    static int hulpOver(ServerLevel sl, String pre) {
        int n = 0;
        for (var e : LEVEND.entrySet()) {
            if (e.getKey().startsWith(pre) && sl.getEntity(e.getValue()) instanceof VadsrijkMob m && !m.geplofd()) {
                n++;
            }
        }
        return n;
    }

    // ---- Kiezelbaard ------------------------------------------------------------------------------------------------------------------
    static void zorgKiezel(ServerLevel sl) {
        if (kiezel == null || sl.getEntity(kiezel) == null) {
            Z3Doel d = doel(sl, Z10KerkerRegistry.KIEZELBAARD.get(), 0, Vec3.atBottomCenterOf(KIEZELBAARD));
            if (d != null) {
                d.kijk(TROON_HOEK - 90 + 180);
                d.zetStand(kiezelWarm ? 2 : deel == Deel.KLAAR ? 1 : 0);
                kiezel = d.getUUID();
            }
        }
        if (wortels == null || sl.getEntity(wortels) == null) {
            Z3Doel d = doel(sl, Z10KerkerRegistry.WORTELS.get(), 0, Vec3.atBottomCenterOf(G).add(0, 52, 0));
            if (d != null) {
                wortels = d.getUUID();
            }
        }
    }

    @Nullable
    public static Z3Doel kiezelbaard(ServerLevel sl) {
        return kiezel != null && sl.getEntity(kiezel) instanceof Z3Doel d ? d : null;
    }

    /** A line of Kiezelbaard for everyone in the mine (key under vadsrijk.zone10kerker.kiezelbaard.). */
    public static void kiezelbaardZegt(ServerLevel sl, String k) {
        zegAlle(sl, Component.translatable("vadsrijk.zone10kerker.kiezelbaard.naam").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
                .append(Component.translatable("vadsrijk.zone10kerker.kiezelbaard." + k).withStyle(ChatFormatting.WHITE)));
    }

    public static void kiezelbaardStaat(ServerLevel sl, boolean staat) {
        Z3Doel d = kiezelbaard(sl);
        if (d != null && !kiezelWarm) {
            d.zetStand(staat ? 1 : 0);
        }
    }

    /** (Het Diepste Gat, fase 3) He hacks along at the rim. */
    public static void kiezelbaardHakt(ServerLevel sl) {
        Z3Doel d = kiezelbaard(sl);
        if (d != null) {
            d.speel("klop");
            Vec3 v = Vec3.atBottomCenterOf(G).lerp(d.position(), 0.6);
            sl.sendParticles(ParticleTypes.CRIT, v.x, v.y + 0.5, v.z, 8, 0.3, 0.2, 0.3, 0.1);
            sl.playSound(null, BlockPos.containing(v), SoundEvents.STONE_HIT, SoundSource.NEUTRAL, 1.2f, 0.8f);
        }
    }

    static void kiezelbaard(ServerLevel sl, ServerPlayer p, Z3Doel d) {
        if (deel != Deel.KLAAR) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kiezelbaard.naam").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(": ")).append(Component.translatable("vadsrijk.zone10kerker.kiezelbaard.luister").withStyle(ChatFormatting.WHITE)));
            return;
        }
        if (!MijnLeen.neem(p, Z10KerkerRegistry.SOEP.get())) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kiezelbaard.naam").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(": ")).append(Component.translatable(kiezelWarm ? "vadsrijk.zone10kerker.kiezelbaard.warm" : "vadsrijk.zone10kerker.kiezelbaard.soep_waar")
                            .withStyle(ChatFormatting.WHITE)));
            return;
        }
        soep(sl, p, d);
    }

    /** A bowl of soup for Kiezelbaard: the grey falls from his beard (dev/tests too). */
    public static void soep(ServerLevel sl, ServerPlayer p, @Nullable Z3Doel d) {
        kiezelWarm = true;
        if (d != null) {
            d.zetStand(2);
            d.speel("open");
            sl.sendParticles(new DustParticleOptions(0xC8865A, 1.6f), d.getX(), d.getY() + 1.4, d.getZ(), 40, 0.5, 0.8, 0.5, 0.02);
        }
        sl.playSound(null, p.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1f, 0.8f);
        boolean eerste = Spelers.data(p).gezien.add("zone10kerker:soep");
        for (int i = 1; i <= 4; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kiezelbaard.naam").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(": ")).append(Component.translatable("vadsrijk.zone10kerker.kiezelbaard.dank." + i).withStyle(ChatFormatting.WHITE)));
        }
        if (eerste) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kiezelbaard.ploeghuis").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /** The little map from the oldest books, in the tin in the archive niche (once per player, after the clear; dev/tests too). */
    public static boolean kaartje(ServerPlayer p) {
        String vlag = Z10Ids.GEHEIMEN.get(2);
        if (Questlog.vlag(p, vlag)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kaartje.al").withStyle(ChatFormatting.GRAY));
            return false;
        }
        Questlog.zetVlag(p, vlag, true);
        RijkScenes.titel(p, Component.translatable("vadsrijk.zone10kerker.kaartje.titel").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("vadsrijk.zone10kerker.kaartje.onder"), 90, 0xB890F0);
        for (int i = 1; i <= 4; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.kaartje." + i).withStyle(i == 4 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.4f, 0.8f);
        return true;
    }

    // ---- clicks on the mine's blocks --------------------------------------------------------------------------------------------------
    static void klik(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(sl) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        BlockPos b = e.getPos();
        if (!in(b.getX() + .5, b.getY() + .5, b.getZ() + .5)) {
            return;
        }
        if (blok(sl, p, b)) {
            e.setCanceled(true);
        }
    }

    /** A right-click on a block of the mine; true = it was one of ours (dev/tests too). */
    public static boolean blok(ServerLevel sl, ServerPlayer p, BlockPos b) {
        if ((b.getX() == REK_X || b.getX() == REK_X - 1) && b.getZ() >= REK_Z1 && b.getZ() <= REK_Z2 && b.getY() >= REK_Y1 && b.getY() <= REK_Y2
                || b.equals(DZ_RESERVE)) {
            if (deel == Deel.SLAAPT || !lid(p) || deel.ordinal() > Deel.DONKER.ordinal()) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.lamp.niet").withStyle(ChatFormatting.GRAY));
            } else if (MijnLeen.geef(p, Z10KerkerRegistry.LAMP.get())) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.lamp.pak").withStyle(ChatFormatting.YELLOW));
                sl.playSound(null, b, SoundEvents.LANTERN_PLACE, SoundSource.PLAYERS, 1f, 1.2f);
            } else if (MijnLeen.heeft(p, Z10KerkerRegistry.LAMP.get())) {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.lamp.al").withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
        for (int i = 0; i < DZ_LAMPEN.size(); i++) {
            if (b.equals(DZ_LAMPEN.get(i)) || b.equals(DZ_LAMPEN.get(i).above())) {
                if (baas(sl) instanceof Knipperlicht k && !k.geplofd() && MijnLeen.inHand(p, Z10KerkerRegistry.LAMP.get())) {
                    k.steekAan(sl, p, i);
                } else if (!MijnBouw.lampAan(sl, i)) {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.lamp.hand").withStyle(ChatFormatting.GRAY));
                }
                return true;
            }
        }
        if (b.getX() >= STAPEL.getX() && b.getX() <= STAPEL.getX() + 1 && b.getZ() >= STAPEL.getZ() - 1 && b.getZ() <= STAPEL.getZ() && b.getY() >= STAPEL.getY()
                && b.getY() <= STAPEL.getY() + 1) {
            if (deel == Deel.STEUN || deel == Deel.STUTTEN) {
                if (MijnLeen.geef(p, Z10KerkerRegistry.STUT.get())) {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.stut.pak").withStyle(ChatFormatting.YELLOW));
                    sl.playSound(null, b, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1f, 1.0f);
                } else {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.stut.al").withStyle(ChatFormatting.GRAY));
                }
            } else {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.stut.niet").withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
        if (b.equals(BRIEF)) {
            for (int i = 1; i <= 3; i++) {
                p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.brief." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            }
            return true;
        }
        if (b.equals(SOEP) || b.equals(SOEP.below())) {
            if (deel == Deel.KLAAR) {
                if (MijnLeen.geef(p, Z10KerkerRegistry.SOEP.get())) {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.soep.pak").withStyle(ChatFormatting.YELLOW));
                    sl.playSound(null, b, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1f, 0.8f);
                }
            } else {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.soep.nog_niet").withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
        if (b.equals(ARCHIEF)) {
            if (deel == Deel.KLAAR || Z10KerkerToegang.klaar(p)) {
                kaartje(p);
            } else {
                p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.archief.dicht").withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
        return false;
    }

    // ---- the bosses -----------------------------------------------------------------------------------------------------------------------
    /** (a boss) Cheered up: the next part opens, the checkpoint moves; the last one is the clear. */
    public static void baasVerslagen(ServerLevel sl, Z10KerkerBaas b, List<ServerPlayer> wie) {
        if (deel == Deel.SLAAPT) {
            return;   // (a boss outside a run: dev, gametests)
        }
        gevecht = false;
        leegT = 0;
        if (b instanceof Knipperlicht) {
            cp = Math.max(cp, 2);
            deel = Deel.STUTTEN;
            MijnBouw.hek(sl, DZ_HEK_VAN, DZ_HEK_TOT, true);
            sl.playSound(null, DZ_HEK_VAN, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.6f);
            zeg(sl, "vadsrijk.zone10kerker.verder.1", ChatFormatting.GREEN);
        } else if (b instanceof Stutreus) {
            cp = Math.max(cp, 3);
            deel = Deel.NAT;
            MijnBouw.hek(sl, S_HEK_VAN, S_HEK_TOT, true);
            sl.playSound(null, S_HEK_VAN, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.6f);
            zeg(sl, "vadsrijk.zone10kerker.verder.2", ChatFormatting.GREEN);
        } else if (b instanceof DiepsteGat) {
            klaar(sl, wie);
        }
    }

    static void klaar(ServerLevel sl, List<ServerPlayer> wie) {
        deel = Deel.KLAAR;
        kiezelbaardStaat(sl, true);
        Set<ServerPlayer> iedereen = new LinkedHashSet<>(wie);
        iedereen.addAll(leden(sl));
        for (ServerPlayer p : iedereen) {
            int n = Spelers.data(p).extra(DATA).getIntOr("clears", 0) + 1;
            Spelers.data(p).extra(DATA).putInt("clears", n);
            boolean eerste = !Z10Stand.vlag(p, Z10Ids.VLAG_KERKER_KLAAR);
            Z10Stand.zet(p, Z10Ids.VLAG_KERKER_KLAAR, true);
            NpcApi.meld(p, Z10Ids.MELD, "kerker_klaar");
            MijnLeen.allesTerug(p);
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone10kerker.klaar.titel").withStyle(ChatFormatting.GOLD),
                    Component.translatable("vadsrijk.zone10kerker.klaar.onder", n), 80, 0xFFD24A);
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.klaar.1").withStyle(ChatFormatting.GOLD));
            p.sendSystemMessage(Component.translatable(eerste ? "vadsrijk.zone10kerker.klaar.eerste" : "vadsrijk.zone10kerker.klaar.2").withStyle(ChatFormatting.GRAY));
        }
        kiezelbaardZegt(sl, "einde");
        if (!TEST) {
            DungeonRij.klaar(sl, ID, iedereen);
        }
    }

    /** Every second: nobody of the group alive in the room of a started fight for 3 s = a wipe. */
    static void wipeWacht(ServerLevel sl, List<ServerPlayer> leden) {
        Z10KerkerBaas b = baas(sl);
        if (b == null || b.geplofd() || deel != Deel.DONKER && deel != Deel.STEUN && deel != Deel.GAT) {
            leegT = 0;
            return;
        }
        boolean iemand = false;
        for (ServerPlayer p : leden) {
            if (p.isAlive() && (b.zDoetMee(p) || deel == Deel.GAT && inGangen(p)) && !Flauwvallen.beschermd(p)) {
                iemand = true;
            }
        }
        if (iemand) {
            gevecht = true;
            leegT = 0;
            return;
        }
        if (gevecht && (leegT += 5) >= WIPE_TICKS) {
            wipe(sl);
        }
    }

    /** Het Diepste Gat: in a rail corridor pushing a cart (outside the fight's circle, but still in the fight; never the checkpoint). */
    static boolean inGangen(ServerPlayer p) {
        double dx = p.getX() - G_X, dz = p.getZ() - G_Z;
        BlockPos c = CHECKPOINTS.get(4);
        return dx * dx + dz * dz < 24 * 24 && Math.abs(p.getY() - G.getY()) < 4 && p.distanceToSqr(c.getX() + .5, c.getY(), c.getZ() + .5) > 4 * 4;
    }

    /** The fight starts over (dev/tests too). */
    public static void wipe(ServerLevel sl) {
        Z10KerkerBaas b = baas(sl);
        wipes++;
        gevecht = false;
        leegT = 0;
        String regel = b != null ? b.wipeKey() : null;
        if (b != null) {
            b.discard();
        }
        baas = null;
        if (deel == Deel.DONKER) {
            for (int i = 0; i < DZ_LAMPEN.size(); i++) {
                MijnBouw.lamp(sl, i, true);
            }
        } else if (deel == Deel.STEUN) {
            if (b instanceof Stutreus s) {
                for (BlockPos p : s.gestut) {
                    MijnBouw.stut(sl, p, true);
                }
            }
            MijnBouw.rust(sl);
            MijnBouw.hek(sl, DZ_HEK_VAN, DZ_HEK_TOT, true);
        } else if (deel == Deel.GAT) {
            MijnBouw.hek(sl, DZ_HEK_VAN, DZ_HEK_TOT, true);
            MijnBouw.hek(sl, S_HEK_VAN, S_HEK_TOT, true);
            MijnBouw.schacht(sl, 0);
            kiezelbaardStaat(sl, false);
        }
        if (deel == Deel.STEUN || deel == Deel.GAT) {
            for (int i = 0; i < DZ_LAMPEN.size(); i++) {
                MijnBouw.lamp(sl, i, true);
            }
            MijnBouw.licht(sl, true);
        }
        for (ServerPlayer p : inDeMijn(sl)) {
            RijkScenes.titel(p, Component.translatable("vadsrijk.zone10kerker.wipe").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.translatable("vadsrijk.zone10kerker.wipe.onder", wipes), 60, 0xFF6A6A);
            if (regel != null) {
                p.sendSystemMessage(Component.translatable(regel).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    // ---- creatures --------------------------------------------------------------------------------------------------------------------
    /** The creatures of a part (once per run), bigger with the group. */
    static void pak(ServerLevel sl, String welk) {
        if (!GEDAAN.add(welk)) {
            return;
        }
        int extra = Math.max(0, Math.min(3, spelers - 1));
        List<Object[]> l = new ArrayList<>();
        switch (welk) {
            case "lk" -> {
                l.add(new Object[] {Z10KerkerMobs.STOFMOT, m(5122, 26, -3055)});
                l.add(new Object[] {Z10KerkerMobs.STOFMOT, m(5138, 26, -3054)});
                for (int i = 0; i < extra; i++) {
                    l.add(new Object[] {Z10KerkerMobs.STOFMOT, m(5130 + i * 5, 26, -3057)});
                }
            }
            case "sg" -> {
                l.add(new Object[] {Z10KerkerMobs.BOORKEVER, m(5140, 17, -3087)});
                l.add(new Object[] {Z10KerkerMobs.ROTSROL, m(5132, 14, -3082)});
                l.add(new Object[] {Z10KerkerMobs.BOORKEVER, m(5125, 13, -3087)});
                for (int i = 0; i < extra; i++) {
                    l.add(new Object[] {i % 2 == 0 ? Z10KerkerMobs.ROTSROL : Z10KerkerMobs.BOORKEVER, m(5136 - i * 3, 15, -3082)});
                }
            }
            case "ng" -> {
                l.add(new Object[] {Z10KerkerMobs.KRISTALKRUIPER, m(5108, 10, -3121)});
                l.add(new Object[] {Z10KerkerMobs.KRISTALKRUIPER, m(5107, 10, -3129)});
                for (int i = 0; i < extra; i++) {
                    l.add(new Object[] {Z10KerkerMobs.KRISTALKRUIPER, m(5109, 10, -3118 - i * 4)});
                }
            }
            default -> {
            }
        }
        int i = 0;
        for (Object[] o : l) {
            BlockPos b = (BlockPos) o[1];
            VadsrijkMob m = Z10KerkerMobs.zet(sl, (String) o[0], b, LV, "zone10kerker:" + welk, RUN_TAG, runTag());
            if (m != null) {
                m.zetLevenExtra(nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotKerker.LEVEN_PAK);
                LEVEND.put(welk + "_" + i, m.getUUID());
                THUIS.put(welk + "_" + i, b);
            } else {
                GEDAAN.remove(welk);   // (the chunk is not there yet: again later)
            }
            i++;
        }
    }

    /** A run creature that wandered out of the mine goes back to its spot. */
    static void leiband(ServerLevel sl) {
        for (var e : LEVEND.entrySet()) {
            if (sl.getEntity(e.getValue()) instanceof VadsrijkMob m && !m.geplofd() && !in(m.getX(), m.getY(), m.getZ())) {
                BlockPos b = THUIS.get(e.getKey());
                if (b != null) {
                    m.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                }
            }
        }
    }

    /** A member left far behind a ride (back in by the door, a fall) is fetched to the checkpoint after 10 s. */
    static void achterblijvers(ServerLevel sl, List<ServerPlayer> leden) {
        BlockPos c = CHECKPOINTS.get(cp);
        for (ServerPlayer p : leden) {
            if (cp > 0 && !(p.getVehicle() instanceof MijnRit) && inMijn(p.getX(), p.getY(), p.getZ()) && p.getY() >= c.getY() + 7) {
                int t = ACHTER.merge(p.getUUID(), 20, Integer::sum);
                if (t == 20) {
                    p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.ophalen").withStyle(ChatFormatting.GOLD));
                }
                if (t >= OPHAAL_TICKS) {
                    ACHTER.remove(p.getUUID());
                    p.teleportTo(sl, c.getX() + 0.5, c.getY() + 0.05, c.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
                }
            } else {
                ACHTER.remove(p.getUUID());
            }
        }
    }

    // ==================================================================================================== reset
    static void wegAlles(ServerLevel sl) {
        for (UUID u : LEVEND.values()) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        for (UUID u : new UUID[] {baas, kiezel, wortels, POMP_ID[0], POMP_ID[1], POMP_ID[2]}) {
            Entity e = u == null ? null : sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        LEVEND.clear();
        THUIS.clear();
        GEDAAN.clear();
        INTRO.clear();
        ACHTER.clear();
        POMP_KLIK.clear();
        baas = kiezel = wortels = null;
        for (int i = 0; i < 3; i++) {
            POMP_ID[i] = null;
            GEPOMPT[i] = false;
        }
        kiezelWarm = false;
        gevecht = false;
        leegT = wachtT = 0;
    }

    public static void resetRun(ServerLevel sl, @Nullable String melding) {
        boolean was = deel != Deel.SLAAPT;
        wegAlles(sl);
        for (ServerPlayer p : sl.players()) {
            if (p.getVehicle() instanceof MijnRit r) {
                r.uit = true;
                p.stopRiding();
                r.discard();
            }
        }
        if (was) {
            MijnBouw.rust(sl);
        }
        deel = Deel.SLAAPT;
        cp = 0;
        if (melding != null) {
            zegAlle(sl, Component.translatable(melding).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    public static String info() {
        return "de diepe mijn: " + deel + ", checkpoint " + cp + ", groep " + spelers + ", wipes " + wipes + ", gepompt " + GEPOMPT[0] + "/" + GEPOMPT[1] + "/"
                + GEPOMPT[2] + ", wezens " + LEVEND.size() + ", baas " + (baas != null) + ", kiezelbaard warm " + kiezelWarm;
    }
}
