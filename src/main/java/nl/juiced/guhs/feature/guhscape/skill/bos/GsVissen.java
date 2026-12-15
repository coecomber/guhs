package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

/**
 * Guhscape Vissen, level 1-40 (the river Knabbel at Knabbelstede). Fishing spots ({@link GsVisplek}) are bubbling places on the water
 * that move now and then; each kind of spot has two methods (MECHANIEK 4.3: a roll every 5 ticks, 4.1 chance per fish, the best fish
 * you may catch is tried first). The fish names of the river are our own (Grondeltje, Knabbelvoorn, Stekelbaarsje, Knijpkreeftje,
 * Modderpaling); garnalen/forel/snoek/zalm follow SKILLS.md.
 */
public final class GsVissen {
    /** Ticks per roll (MECHANIEK 4.3). */
    public static final int ROL_TICKS = 5;

    /** A fish: Vissen level, base XP, chance laag/hoog in 256ths (4.1), the raw item. */
    public enum Vis {
        GARNALEN("garnalen", 1, 10, 48, 256),
        GRONDEL("grondel", 5, 20, 40, 220),
        VOORN("voorn", 10, 30, 32, 192),
        STEKELBAARS("stekelbaars", 15, 40, 24, 128),
        FOREL("forel", 20, 50, 32, 192),
        SNOEK("snoek", 25, 60, 16, 96),
        ZALM("zalm", 30, 70, 16, 96),
        KNIJPKREEFT("knijpkreeft", 35, 80, 8, 96),
        PALING("paling", 40, 90, 10, 80);

        public final String id;
        public final int level, laag, hoog;
        public final double xp;

        Vis(String id, int level, double xp, int laag, int hoog) {
            this.id = id;
            this.level = level;
            this.xp = xp;
            this.laag = laag;
            this.hoog = hoog;
        }

        public Item rauw() {
            return GsBosItems.GERECHTEN.get(id).rauw().get();
        }

        public GsEis eis() {
            return new GsEis(GsSkill.VISSEN, level);
        }
    }

    /** A way of fishing: the tool, the bait used per fish (or none), the fish it can give (low to high). */
    public enum Methode {
        NETTEN("netten", () -> GsBosItems.KLEIN_NET.get(), null, Vis.GARNALEN, Vis.STEKELBAARS),
        AASVISSEN("aasvissen", () -> GsBosItems.HENGEL.get(), () -> GsBosItems.AAS.get(), Vis.GRONDEL, Vis.VOORN),
        VLIEGVISSEN("vliegvissen", () -> GsBosItems.VLIEGVISHENGEL.get(), () -> GsBosItems.VEER.get(), Vis.FOREL, Vis.ZALM),
        SNOEKVISSEN("aasvissen", () -> GsBosItems.HENGEL.get(), () -> GsBosItems.AAS.get(), Vis.SNOEK),
        KOOIEN("kooien", () -> GsBosItems.KREEFTENKOOI.get(), null, Vis.KNIJPKREEFT),
        PALINGVISSEN("aasvissen", () -> GsBosItems.HENGEL.get(), () -> GsBosItems.AAS.get(), Vis.PALING);

        /** The verb in the menu (lang gui.guhs.guhscape.bos.actie.&lt;werkwoord&gt;). */
        public final String werkwoord;
        public final Supplier<Item> gereedschap;
        @Nullable
        public final Supplier<Item> aas;
        public final List<Vis> vissen;

        Methode(String werkwoord, Supplier<Item> gereedschap, @Nullable Supplier<Item> aas, Vis... vissen) {
            this.werkwoord = werkwoord;
            this.gereedschap = gereedschap;
            this.aas = aas;
            this.vissen = List.of(vissen);
        }

        /** The lowest level that catches anything here. */
        public GsEis eis() {
            return vissen.get(0).eis();
        }
    }

    /** The kinds of fishing spot: two methods each (the first is the left-click one). */
    public enum PlekSoort {
        NET_AAS("net_aas", Methode.NETTEN, Methode.AASVISSEN),
        VLIEG("vlieg", Methode.VLIEGVISSEN, Methode.SNOEKVISSEN),
        KOOI("kooi", Methode.KOOIEN, Methode.PALINGVISSEN);

        public final String id;
        public final List<Methode> methodes;

        PlekSoort(String id, Methode... m) {
            this.id = id;
            this.methodes = List.of(m);
        }

        public static PlekSoort van(int i) {
            return values()[Math.max(0, Math.min(values().length - 1, i))];
        }
    }

    private GsVissen() {
    }

    /** The fish this player may try with this method now, best first. */
    static List<Vis> kandidaten(Methode m, int lv) {
        List<Vis> l = new ArrayList<>();
        for (int i = m.vissen.size() - 1; i >= 0; i--) {
            if (m.vissen.get(i).level <= lv) {
                l.add(m.vissen.get(i));
            }
        }
        return l;
    }

    /** "Netten" / "Aasvissen" at a spot: walk to the bank beside it, then a roll every 5 ticks until the spot moves or the bag is full. */
    public static final class VisActie implements GsActie {
        private final GsVisplek plek;
        private final Methode methode;
        private BlockPos tile;
        private boolean begonnen;

        public VisActie(GsVisplek plek, Methode methode) {
            this.plek = plek;
            this.methode = methode;
            this.tile = plek.tile();
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (plek.isRemoved() || !plek.tile().equals(tile) || plek.level() != p.level()) {
                GsTick.loper(p).kijkNaar(null);
                return Stand.KLAAR;   // (the fish moved on: you just stop, as in the genre)
            }
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, tile), tile, tile);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(Vec3.atCenterOf(tile).add(0, -0.4, 0));
            if (!begonnen) {
                String fout = kanNiet(p);
                if (fout != null) {
                    GsBericht.stuur(p, GsBericht.alsTekst(fout));
                    return Stand.KLAAR;
                }
                begonnen = true;
                l.actieBegin = tick;
                l.rolTimer = Math.max(tick + 1, l.rolTimer);
                GsBericht.stuur(p, "gui.guhs.guhscape.bos.vissen.begin." + methode.werkwoord);
            }
            if ((tick - l.actieBegin) % ROL_TICKS == 0) {
                p.swing(InteractionHand.MAIN_HAND, true);
                p.level().playSound(null, tile, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.25f, 1.1f + p.getRandom().nextFloat() * 0.3f);
            }
            if (tick < l.rolTimer) {
                return Stand.BEZIG;
            }
            l.rolTimer = tick + ROL_TICKS;
            String fout = kanNiet(p);
            if (fout != null) {
                GsBericht.stuur(p, GsBericht.alsTekst(fout));
                l.kijkNaar(null);
                return Stand.KLAAR;
            }
            int lv = nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.VISSEN);
            for (Vis v : kandidaten(methode, lv)) {
                if (p.getRandom().nextDouble() < GsEis.kans(v.laag, v.hoog, lv)) {
                    vang(p, v);
                    break;
                }
            }
            return Stand.BEZIG;
        }

        /** Why this player can't fish here now (lang key), or null. */
        @Nullable
        private String kanNiet(ServerPlayer p) {
            if (!methode.eis().heeft(p)) {
                return "gui.guhs.guhscape.bos.vissen.te_laag." + methode.vissen.get(0).id;
            }
            if (GsInventaris.aantal(p, methode.gereedschap.get()) <= 0) {
                return "gui.guhs.guhscape.bos.vissen.geen_gereedschap." + methode.name().toLowerCase();
            }
            if (methode.aas != null && GsInventaris.aantal(p, methode.aas.get()) <= 0) {
                return "gui.guhs.guhscape.bos.vissen.geen_aas." + methode.name().toLowerCase();
            }
            if (!GsInventaris.heeftRuimte(p)) {
                return "gui.guhs.guhscape.inventaris_vol";
            }
            return null;
        }

        private void vang(ServerPlayer p, Vis v) {
            if (methode.aas != null && !GsInventaris.verwijder(p, methode.aas.get(), 1)) {
                return;
            }
            if (!GsInventaris.voegToe(p, new ItemStack(v.rauw()))) {
                return;
            }
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.bos.vissen.vang." + v.id));
            GsSkills.geefXp(p, GsSkill.VISSEN, v.xp);
            p.level().playSound(null, tile, SoundEvents.FISH_SWIM, SoundSource.PLAYERS, 0.4f, 1.2f);
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }
}
