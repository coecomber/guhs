package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeArena.Fase;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeArena.Sessie;

/**
 * The ritme-Mika's phases (the mechanics of the third phase of the boss in the model's notitie.md, OSRS-faithful in how it plays;
 * looks and names our own):
 * <ol>
 *   <li><b>Siphons</b> at 80 / 60 / 40 / 20 % of his Levenspunten ({@link #DREMPELS}): the slamming stops ("sifon_pauze") and
 *   {@link #sifonAantal} siphons rise from the sand. Turn every one of them ("Omdraaien Sifon": walk up to it, one tick) within
 *   {@link #sifonTijd} ticks: they drain him ("sifon_treffer", {@link #SIFON_SCHADE} of his max). Miss one: he claps in the middle
 *   ("sifon_schokgolf"), and the shockwave (1.8 s in) hits you wherever you stand ({@link RitmeNiveau#schade}). Then the song goes on.
 *   He can't be hit while the siphons stand.</li>
 *   <li><b>Enrage</b> at {@link #WOEDE_DEEL}: he shakes ("enrage", 2.4 s, no slams, can't be hit), heals {@link #WOEDE_HEAL} once
 *   and from then on trembles ("enrage_idle") while the song goes on, with red lightning every {@link #BLIKSEM_ELKE} ticks
 *   ("bliksem", strike 1.2 s in = 2 ticks: a shadow grows on your tile and next to it, gray then black) and the floor at the edge
 *   collapsing tile by tile ({@link #INSTORT_ELKE}: cracks first, a hole two ticks later). He can't be killed before his enrage:
 *   a killing blow before it starts the enrage instead.</li>
 *   <li><b>Far away</b> (out of reach of every cone, e.g. with a bow or a staff): on every slam a lightning shadow grows on your
 *   own tile ({@link RitmeNiveau#waarschuwing} ticks), so standing far away is never free either. One step dodges it.</li>
 * </ol>
 * The floor only collapses more than {@link RitmeKegel#MAX_UITWEG} tiles beyond the cones' reach, so the "always dodgeable" proof of
 * {@link RitmeKegel} still holds while it crumbles.
 */
public final class RitmeFasen {
    /** Siphon thresholds (share of his max Levenspunten), the enrage threshold and its one heal. */
    public static final double[] DREMPELS = {0.8, 0.6, 0.4, 0.2};
    public static final double WOEDE_DEEL = 0.05, WOEDE_HEAL = 0.2, SIFON_SCHADE = 0.05;
    /** Ticks of the enrage animation (2.4 s), of the siphon outcomes (treffer 1.2 s, schokgolf 2.4 s; shockwave at 1.8 s = 3 ticks). */
    public static final int WOEDE_TICKS = 4, TREFFER_TICKS = 2, SCHOKGOLF_TICKS = 4, SCHOKGOLF_RAAK = 3;
    /** Lightning: every this many ticks while enraged, struck 2 ticks after it starts (the animation's 1.2 s); collapse: every 2. */
    public static final int BLIKSEM_ELKE = 5, BLIKSEM_VOORAF = 2, INSTORT_ELKE = 2, INSTORT_VOORAF = 2, MAX_INSTORT = 70;
    /** Where the siphons rise (middle-relative x, z; the first n are used): spread over the plain, all on sand. */
    static final int[][] SIFON_PLEKKEN = {{-6, 1}, {6, 1}, {0, 5}, {-3, 9}, {3, 9}};

    /** A lightning strike on a tile: the shadow grows from {@code start}, it strikes at {@code raak}. */
    record Inslag(BlockPos tile, long start, long raak) {
    }

    private RitmeFasen() {
    }

    public static int sifonAantal(RitmeNiveau n) {
        return switch (n) {
            case MAKKELIJK -> 2;
            case MEDIUM -> 3;
            case MOEILIJK -> 4;
        };
    }

    public static int sifonTijd(RitmeNiveau n) {
        return switch (n) {
            case MAKKELIJK -> 25;
            case MEDIUM -> 25;
            case MOEILIJK -> 22;
        };
    }

    static int max(Sessie s) {
        return s.niveau.hp;
    }

    // =====================================================================================================================
    // entering a phase (checked every fight tick, before the beat)
    // =====================================================================================================================

    /** A threshold crossed: start that phase (true = the fight tick is taken by it). */
    static boolean controleer(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        RitmeMika m = s.mika;
        if (m == null || !m.levend()) {
            return false;
        }
        boolean sifon = false;
        while (s.drempel < DREMPELS.length && m.hp <= DREMPELS[s.drempel] * max(s)) {
            s.drempel++;   // (two crossed in one blow: one siphon phase)
            sifon = true;
        }
        if (sifon) {
            startSifons(level, s, p, nu);
            return true;
        }
        if (!s.woest && m.hp <= WOEDE_DEEL * max(s)) {
            startWoede(level, s, p, nu);
            return true;
        }
        return false;
    }

    /** No slams, no hits, siphons out. */
    private static void rust(ServerLevel level, Sessie s, ServerPlayer p) {
        RitmeArena.herstel(level, s, p);
        s.opruimen = -1;
        s.animMc = -1;
        if (s.mika != null) {
            s.mika.open = false;
            s.mika.stopTriggeredAnim("slag", null);
        }
    }

    /** Back to the song after a phase: the next slam one interval from now. */
    static void verder(Sessie s, long nu) {
        s.fase = Fase.VECHT;
        s.faseTick = nu;
        if (s.mika != null) {
            s.mika.open = true;
            s.mika.modus(s.woest ? RitmeMika.WOEDEND : RitmeMika.GEWOON);
        }
        s.volgende = nu + s.niveau.interval;
        s.kant = s.patroon.volgende();
        s.accent = s.patroon.eersteVanMaat();
        RitmeArena.planAnimatie(s, nu);
    }

    // =====================================================================================================================
    // siphons
    // =====================================================================================================================

    static void startSifons(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        rust(level, s, p);
        s.fase = Fase.SIFON;
        s.faseTick = nu;
        s.sifons.clear();
        s.sifonsOm.clear();
        s.uitkomstTot = -1;
        s.schokgolfOp = -1;
        BlockPos m = RitmeArena.midden(s.slot);
        BlockPos hier = GsTick.loper(p).tile;
        int nodig = sifonAantal(s.niveau);
        for (int[] pl : SIFON_PLEKKEN) {
            if (s.sifons.size() >= nodig) {
                break;
            }
            BlockPos t = m.offset(pl[0], 0, pl[1]);
            if (t.getX() == hier.getX() && t.getZ() == hier.getZ() || s.ingestort.contains(t)) {
                continue;   // (never on the player, never in a hole)
            }
            level.setBlock(t, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, 4), Block.UPDATE_CLIENTS);
            s.sifons.add(t);
        }
        s.sifonEinde = nu + sifonTijd(s.niveau);
        s.sifonTotaal = s.sifons.size();
        if (s.mika != null) {
            s.mika.modus(RitmeMika.SIFONS);
        }
        RitmeArena.geluidOp(level, s, SoundEvents.BEACON_POWER_SELECT, 1f, 0.6f);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.sifon.begin", s.sifons.size(), RitmeArena.tijd(sifonTijd(s.niveau)))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** "Omdraaien": this siphon is turned (false: not a standing siphon of this fight). */
    public static boolean draaiOm(ServerLevel level, Sessie s, ServerPlayer p, BlockPos pos) {
        if (s.fase != Fase.SIFON || s.uitkomstTot >= 0 || !s.sifons.contains(pos) || s.sifonsOm.contains(pos)) {
            return false;
        }
        s.sifonsOm.add(pos);
        level.setBlock(pos, Blocks.RESPAWN_ANCHOR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 0.8f, 1.3f);
        return true;
    }

    static void tickSifon(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        if (s.uitkomstTot < 0) {
            boolean alles = s.sifonsOm.size() >= s.sifons.size();
            if (!alles && nu < s.sifonEinde) {
                return;
            }
            weg(level, s);
            if (alles) {
                int schade = Math.max(1, (int) Math.round(max(s) * SIFON_SCHADE));
                if (s.mika != null) {
                    s.mika.speel(RitmeMika.SIFON_TREFFER);
                    s.mika.hp = Math.max(1, s.mika.hp - schade);
                    GsGevecht.splat(s.mika, schade, nl.juiced.guhs.feature.guhscape.kern.GsPayloads.SPLAT_RAAK, s.mika.hp, max(s));
                }
                s.uitkomstTot = nu + TREFFER_TICKS;
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.sifon.gelukt").withStyle(ChatFormatting.GREEN));
            } else {
                if (s.mika != null) {
                    s.mika.speel(RitmeMika.SIFON_SCHOKGOLF);
                }
                s.schokgolfOp = nu + SCHOKGOLF_RAAK;
                s.uitkomstTot = nu + SCHOKGOLF_TICKS;
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.sifon.mislukt").withStyle(ChatFormatting.RED));
            }
            return;
        }
        if (nu == s.schokgolfOp) {
            RitmeArena.geluidOp(level, s, SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 0.7f);
            s.schokgolfGeraakt++;
            if (RitmeArena.raakSpeler(level, s, p, s.niveau.schade(GsGevecht.maxHp(p)))) {
                return;   // (fainted: the fight starts over)
            }
        }
        if (nu >= s.uitkomstTot) {
            verder(s, nu);
        }
    }

    /** The siphons sink back (sand again). */
    static void weg(ServerLevel level, Sessie s) {
        for (BlockPos t : s.sifons) {
            if (level.getBlockState(t).is(Blocks.RESPAWN_ANCHOR)) {
                level.setBlock(t, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        s.sifons.clear();
    }

    // =====================================================================================================================
    // enrage: lightning and a crumbling floor
    // =====================================================================================================================

    static void startWoede(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        rust(level, s, p);
        s.fase = Fase.WOEDE;
        s.faseTick = nu;
        s.woest = true;
        if (s.mika != null) {
            s.mika.speel(RitmeMika.ENRAGE);
            int heal = (int) Math.round(max(s) * WOEDE_HEAL);
            s.mika.hp = Math.min(max(s), Math.max(1, s.mika.hp) + heal);
            GsGevecht.splat(s.mika, heal, nl.juiced.guhs.feature.guhscape.kern.GsPayloads.SPLAT_HEEL, s.mika.hp, max(s));
        }
        RitmeArena.geluidOp(level, s, SoundEvents.RAVAGER_ROAR, 1f, 1.4f);
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.ritme.woede").withStyle(ChatFormatting.DARK_RED));
    }

    static void tickWoede(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        if (nu - s.faseTick >= WOEDE_TICKS) {
            verder(s, nu);
            s.volgendeBliksem = nu + BLIKSEM_VOORAF;
            s.volgendeInstort = nu + 1;
        }
    }

    /** While enraged (every fight tick after the beat): lightning and the floor. */
    static void tickWoest(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        if (!s.woest) {
            return;
        }
        RandomSource r = level.getRandom();
        if (nu >= s.volgendeBliksem) {
            s.volgendeBliksem = nu + BLIKSEM_ELKE;
            if (s.mika != null) {
                s.mika.speel(RitmeMika.BLIKSEM);   // (strike 1.2 s in = 2 ticks: just when the shadows are black)
            }
            BlockPos hier = GsTick.loper(p).tile;
            inslag(s, hier, nu, nu + BLIKSEM_VOORAF);
            for (int i = 0; i < 2; i++) {
                BlockPos t = hier.offset(r.nextInt(7) - 3, 0, r.nextInt(7) - 3);
                if (staanplek(s, t)) {
                    inslag(s, t, nu, nu + BLIKSEM_VOORAF);
                }
            }
        }
        if (s.instortend != null && nu >= s.instortOp) {
            stort(level, s, p, s.instortend);
            s.instortend = null;
        }
        if (s.instortend == null && nu >= s.volgendeInstort && s.ingestort.size() < MAX_INSTORT) {
            s.volgendeInstort = nu + INSTORT_ELKE;
            BlockPos t = randTegel(s, r);
            if (t != null) {
                s.instortend = t;
                s.instortOp = nu + INSTORT_VOORAF;
                level.setBlock(t.below(), Blocks.SOUL_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);   // (the crack: dark, sinking sand)
                level.playSound(null, t, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.8f, 0.6f);
            }
        }
    }

    /** May the floor at this tile collapse: sand, more than MAX_UITWEG tiles beyond the cones' reach, not the start, a pillar, a siphon. */
    public static boolean magInstorten(int slot, BlockPos t) {
        BlockPos m = RitmeArena.midden(slot), a = RitmeArena.anker(slot);
        int dx = t.getX() - m.getX(), dz = t.getZ() - m.getZ();
        if (!RitmeArena.vloer(dx, dz) || RitmeArena.bezet(dx, dz) || (dx == 0 && dz == RitmeArena.START_Z)) {
            return false;
        }
        for (int[] sp : SIFON_PLEKKEN) {
            if (sp[0] == dx && sp[1] == dz) {
                return false;
            }
        }
        int x = t.getX() - a.getX(), z = t.getZ() - a.getZ();
        return !RitmeKegel.lijf(x, z) && Math.hypot(x, z - RitmeKegel.OZ) > RitmeKegel.BEREIK + RitmeKegel.MAX_UITWEG + 0.5;
    }

    private static BlockPos randTegel(Sessie s, RandomSource r) {
        BlockPos m = RitmeArena.midden(s.slot);
        for (int poging = 0; poging < 40; poging++) {
            BlockPos t = m.offset(r.nextInt(25) - 12, 0, r.nextInt(25) - 12);
            if (!s.ingestort.contains(t) && magInstorten(s.slot, t)) {
                return t;
            }
        }
        return null;
    }

    /** The tile falls away (a hole down to nothing); whoever stood on it is hurt and stumbles to the nearest sand. */
    static void stort(ServerLevel level, Sessie s, ServerPlayer p, BlockPos t) {
        for (int y = 1; y <= 4; y++) {
            level.setBlock(t.below(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        s.ingestort.add(t);
        level.playSound(null, t, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 1f, 0.5f);
        BlockPos hier = GsTick.loper(p).tile;
        if (hier.getX() == t.getX() && hier.getZ() == t.getZ()) {
            BlockPos naar = dichtsteVloer(s, t);
            if (naar != null) {
                RitmeArena.zetSpeler(p, naar);
            }
            RitmeArena.raakSpeler(level, s, p, s.niveau.schade(GsGevecht.maxHp(p)));
        }
    }

    private static BlockPos dichtsteVloer(Sessie s, BlockPos t) {
        for (int r = 1; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos q = t.offset(dx, 0, dz);
                    if (staanplek(s, q)) {
                        return q;
                    }
                }
            }
        }
        return null;
    }

    private static boolean staanplek(Sessie s, BlockPos t) {
        BlockPos m = RitmeArena.midden(s.slot);
        int dx = t.getX() - m.getX(), dz = t.getZ() - m.getZ();
        BlockPos a = RitmeArena.anker(s.slot);
        return RitmeArena.vloer(dx, dz) && !RitmeArena.bezet(dx, dz) && !s.ingestort.contains(t) && !s.sifons.contains(t)
                && !RitmeKegel.lijf(t.getX() - a.getX(), t.getZ() - a.getZ());
    }

    /** The holes filled again, the crack gone (a new attempt, the end). */
    static void vulVloer(ServerLevel level, Sessie s) {
        List<BlockPos> alle = new ArrayList<>(s.ingestort);
        if (s.instortend != null) {
            alle.add(s.instortend);
        }
        BlockPos m = RitmeArena.midden(s.slot);
        for (BlockPos t : alle) {
            for (int y = 2; y <= 4; y++) {
                level.setBlock(t.below(y), Blocks.SANDSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            int dx = t.getX() - m.getX(), dz = t.getZ() - m.getZ();
            level.setBlock(t.below(), RitmeArena.vloerBlok(dx, dz), Block.UPDATE_CLIENTS);
        }
        s.ingestort.clear();
        s.instortend = null;
    }

    // =====================================================================================================================
    // lightning strikes (enrage, and for whoever stands far away)
    // =====================================================================================================================

    static void inslag(Sessie s, BlockPos tile, long nu, long raak) {
        s.inslagen.add(new Inslag(tile.immutable(), nu, raak));
    }

    /** On a slam: the player out of reach of every cone gets a lightning shadow on their own tile (the slam's warning time). */
    static void verweg(Sessie s, ServerPlayer p, long nu) {
        BlockPos hier = GsTick.loper(p).tile, a = RitmeArena.anker(s.slot);
        int x = hier.getX() - a.getX(), z = hier.getZ() - a.getZ();
        if (RitmeKegel.welke(x, z) == null && !RitmeKegel.naast(x, z)) {
            inslag(s, hier, nu, nu + s.niveau.waarschuwing);
        }
    }

    /** Every fight tick, after everything else: shadows grow (gray, then black the last tick), strikes land. */
    static void tickInslagen(ServerLevel level, Sessie s, ServerPlayer p, long nu) {
        BlockPos hier = GsTick.loper(p).tile;
        DustParticleOptions rood = new DustParticleOptions(0xD81818, 1.6f);
        for (Inslag i : new ArrayList<>(s.inslagen)) {
            BlockPos grond = i.tile().below();
            if (nu >= i.raak()) {
                s.inslagen.remove(i);
                p.connection.send(new ClientboundBlockUpdatePacket(grond, level.getBlockState(grond)));
                for (int y = 0; y < 12; y++) {
                    level.sendParticles(rood, i.tile().getX() + 0.5, i.tile().getY() + y * 0.5, i.tile().getZ() + 0.5, 3, 0.1, 0.2, 0.1, 0);
                }
                level.playSound(null, i.tile(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.7f, 1.2f);
                if (hier.getX() == i.tile().getX() && hier.getZ() == i.tile().getZ()) {
                    s.bliksemGeraakt++;
                    if (RitmeArena.raakSpeler(level, s, p, s.niveau.schade(GsGevecht.maxHp(p)))) {
                        return;   // (fainted: everything was cleared)
                    }
                }
                continue;
            }
            BlockState schaduw = i.raak() - nu >= 2 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState();
            p.connection.send(new ClientboundBlockUpdatePacket(grond, schaduw));
        }
    }

    /** Pending strikes gone (their shadows back to sand for this player). */
    static void wisInslagen(ServerLevel level, Sessie s, ServerPlayer p) {
        if (p != null) {
            for (Inslag i : s.inslagen) {
                BlockPos g = i.tile().below();
                p.connection.send(new ClientboundBlockUpdatePacket(g, level.getBlockState(g)));
            }
        }
        s.inslagen.clear();
    }

    /** Everything of the phases undone (a new attempt or the end): siphons, holes, shadows, enrage, thresholds. */
    static void ruimOp(ServerLevel level, Sessie s, ServerPlayer p) {
        weg(level, s);
        s.sifonsOm.clear();
        vulVloer(level, s);
        wisInslagen(level, s, p);
        s.woest = false;
        s.drempel = 0;
        s.uitkomstTot = -1;
        s.schokgolfOp = -1;
    }
}
