package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * The actions of skills-berg, on the kern's game tick (GsActie, all ZWAK: any click stops them):
 * <ul>
 *   <li>{@link Mijn}: next to a rock, a roll every N ticks (N by the best pickaxe you carry, MECHANIEK.md 4.2); one ore, then the rock
 *   is empty for everybody until it comes back ({@link GsBerg#leeg});</li>
 *   <li>{@link Open}: next to a station, the make screen opens ({@link #scherm}); the choice comes back as {@link #maakGekozen};</li>
 *   <li>{@link Maak}: one make per {@code ticks} until the count is done or you run out (oven, anvil, wheel, kiln, barrel, chisel);</li>
 *   <li>{@link Runen}: next to an altar, ALL krabbelsteen becomes runes at once (more per stone at higher levels), then busy 4 ticks.</li>
 * </ul>
 */
public final class GsBergActies {
    /** The station whose screen a player has open (so a "Maak" from the client is only accepted for that station). */
    private static final Map<UUID, Open> OPEN = new HashMap<>();
    /** XP messages: the message key prefix. */
    static final String B = "gui.guhs.guhscape.berg.";

    private GsBergActies() {
    }

    // =====================================================================================================================
    // helpers
    // =====================================================================================================================

    static int aantal(ServerPlayer p, String id) {
        return GsBergItems.item(id).map(i -> GsInventaris.aantal(p, i)).orElse(0);
    }

    static boolean draagt(ServerPlayer p, String id) {
        if (aantal(p, id) > 0) {
            return true;
        }
        for (ItemStack s : GsBerg.gedragen.apply(p)) {
            if (id.equals(GsBergItems.id(s))) {
                return true;
            }
        }
        return false;
    }

    /** The best pickaxe you carry (bag or worn) that your Mijnbouw level allows, or null. */
    @Nullable
    public static GsRots.Houweel besteHouweel(ServerPlayer p) {
        int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.MIJNBOUW);
        GsRots.Houweel best = null;
        List<ItemStack> alles = new ArrayList<>(GsInventaris.vakken(p));
        alles.addAll(GsBerg.gedragen.apply(p));
        for (ItemStack s : alles) {
            GsRots.Houweel h = GsRots.Houweel.van(GsBergItems.id(s));
            if (h != null && h.level <= lv && (best == null || h.ticks < best.ticks)) {
                best = h;
            }
        }
        return best;
    }

    /** Do you carry a pickaxe at all (also one you can't use yet)? For the message. */
    @Nullable
    static GsRots.Houweel eenHouweel(ServerPlayer p) {
        for (ItemStack s : GsInventaris.vakken(p)) {
            GsRots.Houweel h = GsRots.Houweel.van(GsBergItems.id(s));
            if (h != null) {
                return h;
            }
        }
        return null;
    }

    /** The name of an item id: its lang key, falling back to a made-up "Bronzen dolk" (another agent's item without a name yet). */
    static Component itemNaam(String id) {
        String rest = id.startsWith("gs_") ? id.substring(3) : id;
        int i = rest.indexOf('_');
        String tekst = i > 0 ? GsBergItems.bijvoeglijk(rest.substring(0, i)) + " " + rest.substring(i + 1).replace('_', ' ') : rest;
        return Component.translatableWithFallback("item.guhs." + id, tekst);
    }

    /** "een Bronzen staaf" / "15 Bronzen pijlpunten" for messages. */
    static Component wat(String id, int n) {
        MutableComponent c = itemNaam(id).copy();
        return n > 1 ? Component.literal(n + " ").append(c) : c;
    }

    private static void geluid(ServerPlayer p, BlockPos waar, SoundEvent s, float volume, float toon) {
        p.level().playSound(null, waar, s, SoundSource.PLAYERS, volume, toon);
    }

    // =====================================================================================================================
    // mining
    // =====================================================================================================================

    /** "Mijnen": walk next to the rock, then a roll every pickaxe-ticks until you get an ore (the rock is then empty). */
    public static final class Mijn implements GsActie {
        private final BlockPos rots;
        private boolean begonnen;

        public Mijn(BlockPos rots) {
            this.rots = rots.immutable();
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            BlockState st = p.level().getBlockState(rots);
            if (!(st.getBlock() instanceof GsBergBlokken.Rots) || !st.getValue(GsBergBlokken.Rots.VOL)) {
                if (!begonnen) {
                    GsBericht.stuur(p, B + "rots_leeg");
                }
                return Stand.KLAAR;   // (somebody else got the last ore: you simply stop)
            }
            GsRots soort = st.getValue(GsBergBlokken.Rots.SOORT);
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, rots), rots, rots);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(Vec3.atCenterOf(rots));
            int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.MIJNBOUW);
            GsRots.Houweel h = besteHouweel(p);
            if (!begonnen) {
                if (lv < soort.level) {
                    GsBericht.stuur(p, Component.translatable(B + "te_laag_rots", soort.level));
                    return Stand.KLAAR;
                }
                if (h == null) {
                    GsRots.Houweel ander = eenHouweel(p);
                    GsBericht.stuur(p, ander != null ? Component.translatable(B + "houweel_te_zwaar", ander.level) : Component.translatable(B + "geen_houweel"));
                    return Stand.KLAAR;
                }
                if (!GsInventaris.heeftRuimte(p)) {
                    GsBericht.stuur(p, B + "vol");
                    return Stand.KLAAR;
                }
                begonnen = true;
                l.actieBegin = tick;
                l.rolTimer = Math.max(tick + 1, l.rolTimer);   // (first roll next tick; re-clicking never rolls sooner, 4.4)
                GsBericht.stuur(p, B + "mijnen_begin");
            }
            if (h == null) {
                return Stand.KLAAR;   // (the pickaxe was dropped meanwhile)
            }
            if ((tick - l.actieBegin) % 2 == 0) {
                p.swing(InteractionHand.MAIN_HAND, true);
                geluid(p, rots, SoundEvents.STONE_HIT, 0.9f, 0.7f + p.getRandom().nextFloat() * 0.3f);
            }
            if (tick < l.rolTimer) {
                return Stand.BEZIG;
            }
            l.rolTimer = tick + h.ticks;
            if (p.getRandom().nextDouble() >= soort.kans(lv)) {
                return Stand.BEZIG;
            }
            String erts = soort == GsRots.EDELSTEEN ? GsRots.edelsteen(p.getRandom().nextDouble()) : soort.erts;
            if (!GsInventaris.voegToe(p, GsBergItems.stapel(erts, 1))) {
                return Stand.KLAAR;
            }
            GsBericht.stuur(p, Component.translatable(soort == GsRots.EDELSTEEN ? B + "edelsteen_gekregen" : B + "erts_gekregen", itemNaam(erts)));
            GsSkills.geefXp(p, GsSkill.MIJNBOUW, soort.xp);
            if (soort != GsRots.KLEI && soort != GsRots.KRABBEL && p.getRandom().nextInt(256) == 0) {
                String extra = GsRots.edelsteen(p.getRandom().nextDouble());   // (a knipoog: a gem in the rubble now and then)
                if (GsInventaris.voegToe(p, GsBergItems.stapel(extra, 1))) {
                    GsBericht.stuur(p, Component.translatable(B + "edelsteen_gevonden", itemNaam(extra)));
                }
            }
            if (soort.raaktLeeg() && p.level() instanceof ServerLevel sl) {
                GsBerg.leeg(sl, rots, soort);
                l.kijkNaar(null);
                return Stand.KLAAR;
            }
            if (!GsInventaris.heeftRuimte(p)) {
                GsBericht.stuur(p, B + "vol");
                return Stand.KLAAR;
            }
            return Stand.BEZIG;   // (krabbelsteen: on until the bag is full)
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    // =====================================================================================================================
    // stations: open the screen, make
    // =====================================================================================================================

    /** "Smelten"/"Smeden"/"Vormen"/"Bakken": walk next to the station, then its screen opens (the barrel starts right away). */
    public record Open(Station station, BlockPos pos) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, pos), pos, pos);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(pos));
            if (station == Station.WATERTON) {
                GsRecept r = GsRecepten.van("nat_klei");
                if (aantal(p, "gs_klei") <= 0) {
                    GsBericht.stuur(p, B + "geen_klei");
                    return Stand.KLAAR;
                }
                GsTick.plan(p, new Maak(r, pos, Integer.MAX_VALUE));
                return Stand.KLAAR_DOOR;
            }
            OPEN.put(p.getUUID(), this);
            GsUiPayloads.stuur(p, scherm(p, station, pos));
            return Stand.KLAAR;
        }
    }

    /** The make screen of a station for this player: every recipe, with what it needs and what you carry. */
    public static GsBergPayloads.Scherm scherm(ServerPlayer p, Station station, BlockPos pos) {
        List<GsBergPayloads.Optie> opties = new ArrayList<>();
        List<String> groepen = new ArrayList<>();
        for (GsRecept r : GsRecepten.van(station)) {
            if (!groepen.contains(r.groep())) {
                groepen.add(r.groep());
            }
            opties.add(optie(p, r));
        }
        String eerste = groepen.isEmpty() ? "" : groepen.get(0);
        if (station == Station.AAMBEELD) {
            // the best metal you have bars of and may smith (else the first you have bars of)
            String metHeb = null;
            for (int t = 0; t < GsBergItems.METALEN.length; t++) {
                String m = GsBergItems.METALEN[t];
                if (aantal(p, "gs_staaf_" + m) > 0) {
                    if (metHeb == null) {
                        metHeb = m;
                    }
                    if (nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.SMEDEN) >= GsRecepten.TIER_LEVEL[t]) {
                        eerste = m;
                    }
                }
            }
            if (!groepen.contains(eerste) || aantal(p, "gs_staaf_" + eerste) == 0) {
                eerste = metHeb != null ? metHeb : "brons";
            }
        } else if (station == Station.OVEN) {
            boolean mal = aantal(p, "gs_mal_ring") + aantal(p, "gs_mal_ketting") + aantal(p, "gs_mal_amulet") + aantal(p, "gs_mal_symbool") > 0;
            boolean staaf = aantal(p, "gs_staaf_goud") + aantal(p, "gs_staaf_zilver") > 0;
            eerste = mal && staaf ? "sieraden" : "staven";
        }
        return new GsBergPayloads.Scherm(station.id, pos, Component.translatable(B + "scherm." + station.id), groepen, eerste, opties);
    }

    static GsBergPayloads.Optie optie(ServerPlayer p, GsRecept r) {
        List<GsBergPayloads.Eis> eisen = new ArrayList<>();
        int kan = Integer.MAX_VALUE;
        for (GsRecept.Stuk s : r.in()) {
            int heb = aantal(p, s.item());
            eisen.add(new GsBergPayloads.Eis(GsBergItems.stapel(s.item(), 1), itemNaam(s.item()), s.n(), heb));
            kan = Math.min(kan, heb / s.n());
        }
        for (String g : r.gereedschap()) {
            boolean heb = draagt(p, g);
            eisen.add(new GsBergPayloads.Eis(GsBergItems.stapel(g, 1), itemNaam(g), 1, heb ? 1 : 0));
            if (!heb) {
                kan = 0;
            }
        }
        ItemStack icoon = GsBergItems.stapel(r.uit(), 1);
        boolean bestaat = !icoon.isEmpty();
        int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, r.skill());
        if (!bestaat || lv < r.level()) {
            kan = 0;
        }
        return new GsBergPayloads.Optie(r.id(), r.groep(), icoon, itemNaam(r.uit()), r.uitAantal(), r.level(), lv, eisen, bestaat,
                kan == Integer.MAX_VALUE ? 0 : kan);
    }

    /** The client chose a recipe in the screen (only for the station that was opened, and only when you still stand next to it). */
    public static void maakGekozen(ServerPlayer p, String recept, int aantal) {
        Open o = OPEN.remove(p.getUUID());
        GsRecept r = GsRecepten.van(recept);
        if (o == null || r == null || r.station() != o.station() || aantal <= 0) {
            return;
        }
        if (GsPad.afstand(GsTick.loper(p).tile, o.pos()) > 2) {
            return;
        }
        GsTick.vervang(p, new Maak(r, o.pos(), aantal));
    }

    /** Closing the screen without a choice (or any new click) forgets the station. */
    public static void vergeet(ServerPlayer p) {
        OPEN.remove(p.getUUID());
    }

    /** Can you make this once now? Null = yes, else the message why not. */
    @Nullable
    static Component waaromNiet(ServerPlayer p, GsRecept r) {
        if (GsBergItems.item(r.uit()).isEmpty()) {
            return Component.translatable(B + "bestaat_nog_niet");
        }
        if (nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, r.skill()) < r.level()) {
            return Component.translatable(B + "te_laag", r.level(), Component.translatable("guhscape.skill." + r.skill().id()));
        }
        for (String g : r.gereedschap()) {
            if (!draagt(p, g)) {
                return Component.translatable(B + "geen_gereedschap", itemNaam(g));
            }
        }
        for (GsRecept.Stuk s : r.in()) {
            if (aantal(p, s.item()) < s.n()) {
                return Component.translatable(B + "te_weinig", wat(s.item(), s.n()));
            }
        }
        return null;
    }

    /** Makes {@code over} of a recipe at a station ({@code pos}; null = the chisel, anywhere), one per {@code ticks}. */
    public static final class Maak implements GsActie {
        private final GsRecept r;
        @Nullable
        private final BlockPos pos;
        private int over;
        private boolean begonnen;
        private long volgende;
        private int gemaakt;

        public Maak(GsRecept r, @Nullable BlockPos pos, int aantal) {
            this.r = r;
            this.pos = pos == null ? null : pos.immutable();
            this.over = aantal;
        }

        public int gemaakt() {
            return gemaakt;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (pos != null) {
                GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, pos), pos, pos);
                if (u == GsBeweging.Uitkomst.ONDERWEG) {
                    return Stand.BEZIG;
                }
                if (u == GsBeweging.Uitkomst.VAST) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                    return Stand.KLAAR;
                }
                GsTick.loper(p).kijkNaar(Vec3.atCenterOf(pos));
            }
            if (!begonnen) {
                Component nee = waaromNiet(p, r);
                if (nee != null) {
                    GsBericht.stuur(p, nee);
                    return Stand.KLAAR;
                }
                begonnen = true;
                volgende = tick + r.ticks() - 1;
                GsTick.loper(p).actieBegin = tick;
            }
            if ((tick - GsTick.loper(p).actieBegin) % 2 == 0) {
                p.swing(InteractionHand.MAIN_HAND, true);
                BlockPos waar = pos != null ? pos : p.blockPosition();
                switch (r.station()) {
                    case AAMBEELD -> geluid(p, waar, SoundEvents.ANVIL_USE, 0.35f, 1.1f + p.getRandom().nextFloat() * 0.2f);
                    case OVEN, POTTENOVEN -> geluid(p, waar, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 0.8f, 1f);
                    case WATERTON -> geluid(p, waar, SoundEvents.BUCKET_FILL, 0.4f, 1.3f);
                    case WIEL -> geluid(p, waar, SoundEvents.MUD_HIT, 0.6f, 1f);
                    case BEITEL -> geluid(p, waar, SoundEvents.AMETHYST_BLOCK_HIT, 0.6f, 1.2f);
                }
            }
            if (tick < volgende) {
                return Stand.BEZIG;
            }
            Component nee = waaromNiet(p, r);
            if (nee != null) {
                if (gemaakt == 0) {
                    GsBericht.stuur(p, nee);
                }
                return Stand.KLAAR;
            }
            for (GsRecept.Stuk s : r.in()) {
                GsInventaris.verwijder(p, GsBergItems.item(s.item()).orElseThrow(), s.n());
            }
            int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, r.skill());
            if (p.getRandom().nextDouble() < GsRecepten.faalKans(r, lv, draagt(p, "gs_smeltring"))) {
                GsBericht.stuur(p, r.station() == Station.BEITEL ? Component.translatable(B + "gruis", itemNaam(r.uit()))
                        : Component.translatable(B + "ijzer_mislukt"));
            } else {
                Item uit = GsBergItems.item(r.uit()).orElseThrow();
                if (!GsInventaris.voegToe(p, new ItemStack(uit, r.uitAantal()))) {
                    for (GsRecept.Stuk s : r.in()) {   // (can't happen for one-in-one-out, but never eat the materials)
                        GsInventaris.voegToe(p, GsBergItems.stapel(s.item(), s.n()));
                    }
                    return Stand.KLAAR;
                }
                if (r.xp() > 0) {
                    GsSkills.geefXp(p, r.skill(), r.xp());
                }
                String soort = r.station() == Station.OVEN && r.groep().equals("sieraden") ? "sieraad" : r.station().id;
                GsBericht.stuur(p, Component.translatable(B + "gemaakt." + soort, wat(r.uit(), r.uitAantal())));
            }
            gemaakt++;
            over--;
            volgende = tick + r.ticks();
            return over > 0 ? Stand.BEZIG : Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    /** Item on item: the chisel on a rough gem cuts all gems of that kind (true = handled). */
    public static boolean gebruikOp(ServerPlayer p, int a, int b) {
        String ia = GsBergItems.id(GsInventaris.vak(p, a)), ib = GsBergItems.id(GsInventaris.vak(p, b));
        String ruw = "gs_beitel".equals(ia) ? ib : "gs_beitel".equals(ib) ? ia : null;
        if (ruw == null) {
            return false;
        }
        GsRecept r = GsRecepten.slijpVoor(ruw);
        if (r == null) {
            return false;
        }
        GsTick.vervang(p, new Maak(r, null, Integer.MAX_VALUE));
        return true;
    }

    // =====================================================================================================================
    // runes
    // =====================================================================================================================

    /** "Runen-maken": walk next to the altar; all krabbelsteen at once becomes runes (1 tick), then 4 ticks busy (the glow). */
    public static final class Runen implements GsActie {
        private final BlockPos altaar;
        private int bezig = -1;

        public Runen(BlockPos altaar) {
            this.altaar = altaar.immutable();
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (bezig >= 0) {
                return ++bezig >= 4 ? Stand.KLAAR : Stand.BEZIG;
            }
            BlockState st = p.level().getBlockState(altaar);
            if (!(st.getBlock() instanceof GsBergBlokken.Altaar)) {
                return Stand.KLAAR;
            }
            GsRune rune = st.getValue(GsBergBlokken.Altaar.RUNE);
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, altaar), altaar, altaar);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(altaar));
            int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.RUNENMAKEN);
            if (lv < rune.level) {
                GsBericht.stuur(p, Component.translatable(B + "te_laag", rune.level, Component.translatable("guhscape.skill.runenmaken")));
                return Stand.KLAAR;
            }
            int n = aantal(p, "gs_krabbelsteen");
            if (n <= 0) {
                GsBericht.stuur(p, B + "geen_krabbelsteen");
                return Stand.KLAAR;
            }
            int per = rune.perSteen(lv);
            GsInventaris.verwijder(p, GsBergItems.eigen("gs_krabbelsteen"), n);
            GsInventaris.voegToe(p, new ItemStack(GsBergItems.eigen(rune.item()), n * per));
            GsSkills.geefXp(p, GsSkill.RUNENMAKEN, n * rune.xp);
            GsBericht.stuur(p, Component.translatable(B + "runen_gemaakt", n * per, itemNaam(rune.item())));
            p.swing(InteractionHand.MAIN_HAND, true);
            geluid(p, altaar, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.2f);
            if (p.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANT, altaar.getX() + 0.5, altaar.getY() + 1.2, altaar.getZ() + 0.5, 40, 0.4, 0.4, 0.4, 0.6);
                sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
            }
            bezig = 0;
            return Stand.BEZIG;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }
}
