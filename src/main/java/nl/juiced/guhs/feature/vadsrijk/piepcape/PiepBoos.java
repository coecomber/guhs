package nl.juiced.guhs.feature.vadsrijk.piepcape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.blub.BlubGuhEntity;
import nl.juiced.guhs.feature.blub.BlubSnoes;
import nl.juiced.guhs.feature.piep.PoepschillyEntity;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * The Piepcape's joke: guhs, Blubs and (Poep)schillies HATE pieppiepmuisje fur. Guhs are always passive; this is the one
 * intentional exception, only while somebody wears the cape ({@link Piepcape#draagt}), and it is never dangerous.
 * <ul>
 *   <li><b>Cheap</b>: one scan every {@link #SCAN} ticks per cape WEARER (not per mob per tick): the piep animals within
 *   {@link #ZIEN} blocks become angry at that player for {@link #VERGEET} ticks; the next scan refreshes it while the cape stays on
 *   and they stay near. Cape off / far away: they calm down by themselves within ~3 s. Their goals only look at the map
 *   ({@link #BOOS}, empty = nothing to do).</li>
 *   <li><b>Wild</b> ones run at the player and give little headbutts ({@link Kopstoot}): a push and half a heart at home (never below
 *   2 hearts; in the Vadsrijk, where Vads is your life, only the push).</li>
 *   <li><b>Tame</b> ones (yours or anybody's) only glare at the player ({@link Kijk}); a right-click on any angry one does nothing but
 *   "..... BOOS! PIEPPIEP!!!!!" (no menus, no petting, no feeding).</li>
 *   <li><b>Sounds</b>: the first guh to notice a wearer gives the peacock warning call (guh lore: guhs make peacock sounds when they
 *   see danger and want to warn the others), up to two guhs around answer; once per wearer per {@link #ALARM_RUST} ticks. Headbutts
 *   and the BOOS line: an angry squeak.</li>
 *   <li>Clients learn who is angry at whom ({@link PiepcapePayloads.Boos}): guhs get angry eyebrows, every angry one an angry
 *   particle now and then.</li>
 * </ul>
 */
public final class PiepBoos {
    /** Ticks between the wearer scans. */
    public static final int SCAN = 20;
    /** A wearer is noticed within this range (blocks; 6 up/down). */
    public static final double ZIEN = 14;
    /** How long an angry animal stays angry without a refresh (ticks). */
    public static final int VERGEET = 60;
    /** Ticks between two headbutts of one animal. */
    public static final int KOPSTOOT_RUST = 30;
    /** The peacock alarm: once per wearer per this many ticks. */
    public static final int ALARM_RUST = 20 * 30;
    /** At home a headbutt takes half a heart, never below this health. */
    public static final float MIN_LEVEN = 4f;

    /** Angry at {@code speler} until server tick {@code tot}. */
    public record Boos(UUID speler, int spelerId, long tot, boolean tam) {
    }

    /** Server thread only. Weak: an unloaded animal simply drops out. */
    private static final Map<Mob, Boos> BOOS = new WeakHashMap<>();
    private static final Map<Mob, Long> STOOT = new WeakHashMap<>();
    private static final Map<UUID, Long> ALARM = new HashMap<>();
    private static final Map<UUID, Long> GEZEGD = new HashMap<>();
    /** The answering peacock calls (delayed a little). */
    private record Antwoord(Mob guh, long op) {
    }

    private static final List<Antwoord> ANTWOORDEN = new ArrayList<>();
    /** Set by the client: is this animal angry at this player (the synced state)? */
    public static volatile BiPredicate<Entity, Player> KLIENT = (e, p) -> false;

    private PiepBoos() {
    }

    static void register() {
        nl.juiced.guhs.world.TikWacht.post("PiepBoos.tick", PiepBoos::tick);
        NeoForge.EVENT_BUS.addListener(PiepBoos::doelen);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PiepBoos::klik);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            ALARM.remove(e.getEntity().getUUID());
            GEZEGD.remove(e.getEntity().getUUID());
        });
        nl.juiced.guhs.network.GuhActionPayload.BOOS = (guh, p) -> p instanceof ServerPlayer sp && blokkeer(guh, sp);
    }

    // ---- who --------------------------------------------------------------------------------------------------------------------

    /** The kinds that hate the cape: plain guhs (no minigame/NPC stand-ins), Blubs, Schillies and Poepschillies. */
    public static boolean isPiepdierSoort(Entity e) {
        return e instanceof GuhEntity g ? g.getClass() == GuhEntity.class : e instanceof BlubGuhEntity || e instanceof PoepschillyEntity;
    }

    /** ...and this one may react now (not a hidden guh of the hide-and-seek game, not a story copy, has its AI). */
    public static boolean isPiepdier(Entity e) {
        if (!isPiepdierSoort(e) || !(e instanceof Mob m) || m.isNoAi() || !m.isAlive()) {
            return false;
        }
        if (e instanceof GuhEntity g) {
            return g.getHiddenBy() == null && !nl.juiced.guhs.feature.verhaal.VerhaalGuhs.isKopieOveral(g);
        }
        return true;
    }

    public static boolean isTam(Entity e) {
        return e instanceof TamableAnimal t && t.isTame() || e instanceof OwnableEntity o && o.getOwnerReference() != null;
    }

    /** May this wearer be noticed by this animal? (a wild Blub only exists for you once you helped Snoes) */
    static boolean ziet(Mob m, ServerPlayer p) {
        return !(m instanceof BlubGuhEntity b) || BlubSnoes.zichtbaar(b, p);
    }

    static long nu(MinecraftServer s) {
        return s.getTickCount();
    }

    // ---- the state -----------------------------------------------------------------------------------------------------------------

    @Nullable
    public static Boos boos(Mob m) {
        Boos b = BOOS.get(m);
        MinecraftServer s = m.level().getServer();
        return b == null || s == null || b.tot() < nu(s) ? null : b;
    }

    /** Is this animal angry at this player right now (server: the map; client: the synced state)? */
    public static boolean boosOp(Entity e, Player p) {
        if (e.level().isClientSide()) {
            return KLIENT.test(e, p);
        }
        Boos b = e instanceof Mob m ? boos(m) : null;
        return b != null && b.speler().equals(p.getUUID());
    }

    public static int aantalBoos() {
        return BOOS.size();
    }

    /** Dev/tests: everybody calm again. */
    public static void kalmeerAlles() {
        for (Mob m : new ArrayList<>(BOOS.keySet())) {
            stuur(m, null, 0);
        }
        BOOS.clear();
        ALARM.clear();
        ANTWOORDEN.clear();
    }

    /** Makes {@code m} angry at {@code p} (or keeps it angry). Returns true when it was not angry at this player yet. */
    static boolean maakBoos(Mob m, ServerPlayer p, long nu) {
        Boos oud = BOOS.get(m);
        boolean nieuw = oud == null || oud.tot() < nu || !oud.speler().equals(p.getUUID());
        Boos b = new Boos(p.getUUID(), p.getId(), nu + VERGEET, isTam(m));
        BOOS.put(m, b);
        stuur(m, b, VERGEET);
        return nieuw;
    }

    private static void stuur(Mob m, @Nullable Boos b, int ticks) {
        PiepcapePayloads.stuurRond(m, new PiepcapePayloads.Boos(m.getId(), b == null ? -1 : b.spelerId(), b == null ? 0 : ticks));
    }

    // ---- the scan ------------------------------------------------------------------------------------------------------------------

    static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        long nu = nu(s);
        if (!ANTWOORDEN.isEmpty()) {
            antwoorden(nu);
        }
        if (nu % SCAN == 0) {
            scan(s, nu);
        }
    }

    /** One pass: every wearer makes the piep animals around angry; then the angry ones that were not refreshed calm down. */
    public static void scan(MinecraftServer s, long nu) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isAlive() && Piepcape.draagt(p)) {
                merk(p, nu);
            }
        }
        Iterator<Map.Entry<Mob, Boos>> it = BOOS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Mob, Boos> en = it.next();
            Mob m = en.getKey();
            if (m.isRemoved() || !m.isAlive() || en.getValue().tot() < nu) {
                it.remove();
                stuur(m, null, 0);
                continue;
            }
            if (m.level() instanceof ServerLevel sl && m.getRandom().nextInt(2) == 0) {
                sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.25, m.getZ(), 1, 0.2, 0.1, 0.2, 0);
            }
        }
    }

    /** The animals around one wearer. */
    static void merk(ServerPlayer p, long nu) {
        ServerLevel sl = p.level();
        List<Mob> rond = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(ZIEN, 6, ZIEN), m -> isPiepdier(m) && ziet(m, p));
        if (rond.isEmpty()) {
            return;
        }
        List<GuhEntity> nieuweGuhs = new ArrayList<>();
        for (Mob m : rond) {
            Boos oud = boos(m);
            if (oud == null && !isTam(m) && !m.hasLineOfSight(p)) {
                continue;   // (a wild one only notices you when it can see you; once angry it keeps track)
            }
            if (maakBoos(m, p, nu) && m instanceof GuhEntity g) {
                nieuweGuhs.add(g);
            }
        }
        if (!nieuweGuhs.isEmpty() && nu >= ALARM.getOrDefault(p.getUUID(), 0L)) {
            ALARM.put(p.getUUID(), nu + ALARM_RUST);
            alarm(p, nieuweGuhs, rond, nu);
        }
    }

    /** The first guh gives the peacock warning call; up to two other guhs around answer a moment later. */
    static void alarm(ServerPlayer p, List<GuhEntity> nieuw, List<Mob> rond, long nu) {
        GuhEntity eerste = nieuw.stream().min(Comparator.comparingDouble(g -> g.distanceToSqr(p))).orElseThrow();
        speel(eerste, Piepcape.PAUW_ALARM.get(), 1.6f, 1f);
        int n = 0;
        for (Mob m : rond) {
            if (m != eerste && m instanceof GuhEntity g && n < 2) {
                ANTWOORDEN.add(new Antwoord(g, nu + 14 + n * 16L + g.getRandom().nextInt(6)));
                n++;
            }
        }
    }

    private static void antwoorden(long nu) {
        Iterator<Antwoord> it = ANTWOORDEN.iterator();
        while (it.hasNext()) {
            Antwoord a = it.next();
            if (a.op() <= nu) {
                it.remove();
                if (a.guh().isAlive() && !a.guh().isRemoved()) {
                    speel(a.guh(), Piepcape.PAUW_ANTWOORD.get(), 1.3f, 0.95f + a.guh().getRandom().nextFloat() * 0.15f);
                }
            }
        }
    }

    static void speel(Mob m, SoundEvent geluid, float volume, float pitch) {
        m.level().playSound(null, m.getX(), m.getY(), m.getZ(), geluid, SoundSource.NEUTRAL, volume, pitch);
    }

    // ---- the goals ---------------------------------------------------------------------------------------------------------------------

    /** Every piep animal that joins a server level gets the two goals once (they do nothing while nobody wears the cape). */
    static void doelen(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof Mob m) || !isPiepdierSoort(m)) {
            return;
        }
        for (var w : m.goalSelector.getAvailableGoals()) {
            if (w.getGoal() instanceof Kopstoot) {
                return;
            }
        }
        m.goalSelector.addGoal(0, new Kopstoot(m));
        m.goalSelector.addGoal(0, new Kijk(m));
    }

    /** The player a wild angry animal goes after, or null. */
    @Nullable
    static ServerPlayer doelVan(Mob m, boolean tam) {
        if (BOOS.isEmpty()) {
            return null;
        }
        Boos b = boos(m);
        if (b == null || b.tam() != tam || !(m.level() instanceof ServerLevel sl)) {
            return null;
        }
        if (!isPiepdier(m) || isTam(m) != tam) {
            return null;
        }
        Entity e = sl.getEntity(b.spelerId());
        return e instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && p.distanceToSqr(m) < 24 * 24 ? p : null;
    }

    /** A wild angry animal: runs at the player and gives small headbutts. */
    public static final class Kopstoot extends Goal {
        private final Mob m;
        @Nullable
        private ServerPlayer doel;
        private int pad;

        Kopstoot(Mob m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (m.isPassenger() || m.isVehicle() || m.isLeashed()) {
                return false;
            }
            doel = doelVan(m, false);
            return doel != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            pad = 0;
        }

        @Override
        public void stop() {
            doel = null;
            m.getNavigation().stop();
        }

        @Override
        public void tick() {
            ServerPlayer p = doel;
            if (p == null) {
                return;
            }
            m.getLookControl().setLookAt(p, 30f, 30f);
            double reik = m.getBbWidth() * 0.5 + p.getBbWidth() * 0.5 + 0.8;
            double d = m.distanceToSqr(p);
            if (--pad <= 0) {
                pad = 8;
                m.getNavigation().moveTo(p, d > 36 ? 1.35 : 1.2);
            }
            if (d <= reik * reik && Math.abs(m.getY() - p.getY()) < 1.6) {
                kopstoot(m, p);
            }
        }

        /** Dev/tests: the player it goes after now. */
        @Nullable
        public ServerPlayer doel() {
            return doel;
        }
    }

    /** One headbutt (with its own cooldown): a push, an angry squeak; at home half a heart (never dangerous). */
    static boolean kopstoot(Mob m, ServerPlayer p) {
        long nu = nu(p.level().getServer());
        if (nu < STOOT.getOrDefault(m, 0L)) {
            return false;
        }
        STOOT.put(m, nu + KOPSTOOT_RUST);
        m.swing(InteractionHand.MAIN_HAND);
        if (m instanceof GuhEntity g) {
            g.triggerAnim("action", "happy");   // (a hop)
        }
        p.knockback(0.55, m.getX() - p.getX(), m.getZ() - p.getZ());
        p.hurtMarked = true;
        if (!Vadsrijk.in(p) && !p.isCreative() && p.getHealth() > MIN_LEVEN) {
            p.hurtServer(p.level(), m.damageSources().generic(), 1.0f);
        }
        speel(m, Piepcape.BOZE_PIEP.get(), 1f, 0.9f + m.getRandom().nextFloat() * 0.25f);
        p.level().sendParticles(ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 2, 0.25, 0.1, 0.25, 0);
        return true;
    }

    /** A tame angry animal: glares at the player (head tracking; the client adds the angry face). */
    public static final class Kijk extends Goal {
        private final Mob m;
        @Nullable
        private ServerPlayer doel;

        Kijk(Mob m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            doel = doelVan(m, true);
            return doel != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            doel = null;
        }

        @Override
        public void tick() {
            if (doel != null) {
                m.getLookControl().setLookAt(doel.getX(), doel.getEyeY(), doel.getZ(), 40f, 40f);
            }
        }
    }

    // ---- clicks --------------------------------------------------------------------------------------------------------------------

    /** Server: does a click of {@code p} on this animal only get the BOOS line? (angry at them, or they wear the cape right now) */
    public static boolean blokkeer(Entity e, ServerPlayer p) {
        return isPiepdier(e) && (boosOp(e, p) || Piepcape.draagt(p));
    }

    /** Any right-click on an angry piep animal: no menu, no petting, no feeding: only "..... BOOS! PIEPPIEP!!!!!". */
    static void klik(PlayerInteractEvent.EntityInteract e) {
        Entity t = e.getTarget();
        Player p = e.getEntity();
        if (!isPiepdierSoort(t)) {
            return;
        }
        boolean blok = p.level().isClientSide() ? KLIENT.test(t, p) : p instanceof ServerPlayer sp && blokkeer(t, sp);
        if (!blok) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (p instanceof ServerPlayer sp && t instanceof Mob m) {
            zegBoos(m, sp);
        }
    }

    /** The answer (at most twice a second per player): the line above the hotbar, an angry squeak, angry particles. */
    public static boolean zegBoos(Mob m, ServerPlayer p) {
        long nu = nu(p.level().getServer());
        if (nu < GEZEGD.getOrDefault(p.getUUID(), 0L)) {
            return false;
        }
        GEZEGD.put(p.getUUID(), nu + 10);
        maakBoos(m, p, nu);
        p.sendOverlayMessage(Component.translatable("vadsrijk.piepcape.boos", m.getDisplayName()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        speel(m, Piepcape.BOZE_PIEP.get(), 1f, 0.85f + m.getRandom().nextFloat() * 0.2f);
        p.level().sendParticles(ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 3, 0.3, 0.15, 0.3, 0);
        m.getLookControl().setLookAt(p, 40f, 40f);
        return true;
    }

    /** The client's click (PiepcapePayloads.Klik): checked here again. */
    static void klikVanKlient(ServerPlayer p, int entityId) {
        Entity t = p.level().getEntity(entityId);
        if (t instanceof Mob m && p.distanceToSqr(m) < 10 * 10 && blokkeer(m, p)) {
            zegBoos(m, p);
        }
    }

    /** Tests: the set of animals angry right now. */
    static Set<Mob> boze() {
        return new HashSet<>(BOOS.keySet());
    }
}
