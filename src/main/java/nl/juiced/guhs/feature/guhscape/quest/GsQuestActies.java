package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * The quests' clicks in the world (kern's {@code GsPayloads.Klik} with an action starting with {@code q_}; one line in
 * GsKlikken): walk up to the thing (straight next to it, as for trees), face it, do it. Spinning repeats while there is wool.
 */
public final class GsQuestActies {
    /** Game ticks per ball of wool. */
    static final int SPIN_TICKS = 3;

    private GsQuestActies() {
    }

    /** A {@code q_*} click: the action replaces what the player was doing (examining only tells). */
    public static void klik(ServerPlayer p, ServerLevel level, String actie, @Nullable Entity e, BlockPos pos) {
        GsQuestPlekken.Soort s = GsQuestPlekken.soort(pos);
        switch (actie) {
            case "q_ei" -> {
                if (s == GsQuestPlekken.Soort.NEST) {
                    BlockPos voet = GsQuestPlekken.nestVoet(pos, level);
                    GsTick.vervang(p, new NaarBlok(voet, x -> GsBoerderij.raapEi(x, level, voet)));
                }
            }
            case "q_nest_onderzoek" -> {
                if (s == GsQuestPlekken.Soort.NEST) {
                    GsBoerderij.onderzoekNest(p, level, GsQuestPlekken.nestVoet(pos, level));
                }
            }
            case "q_trechter" -> {
                if (s == GsQuestPlekken.Soort.TRECHTER) {
                    GsTick.vervang(p, new NaarBlok(pos, GsBoerderij::doeInTrechter));
                }
            }
            case "q_hendel" -> {
                if (s == GsQuestPlekken.Soort.HENDEL) {
                    GsTick.vervang(p, new NaarBlok(pos, x -> GsBoerderij.hendel(x, level, pos)));
                }
            }
            case "q_schep" -> {
                if (s == GsQuestPlekken.Soort.MEELBAK) {
                    GsTick.vervang(p, new NaarBlok(pos, GsBoerderij::schep));
                }
            }
            case "q_spin" -> {
                if (s == GsQuestPlekken.Soort.SPINNEWIEL) {
                    GsTick.vervang(p, new Spin(pos));
                }
            }
            case "q_schaar" -> {
                if (s == GsQuestPlekken.Soort.SPIJKER) {
                    GsTick.vervang(p, new NaarBlok(pos, GsBoerderij::pakSchaar));
                }
            }
            case "q_schiet" -> {
                if (s == GsQuestPlekken.Soort.OEFENSCHIJF) {
                    GsTick.vervang(p, new PijlenpikkerQuest.Schiet(pos));
                }
            }
            case "q_pluk" -> {
                if (GsQuestPlekken.isGraan(level, pos)) {
                    GsTick.vervang(p, new NaarBlok(pos, x -> GsBoerderij.pluk(x, level, pos)));
                }
            }
            case "q_melk" -> {
                if (e != null && GsBoerderij.isKoe(e) && isOnze(e)) {
                    final Entity koe = e;
                    GsTick.vervang(p, new NaarDier(koe, x -> GsBoerderij.melk(x, koe)));
                }
            }
            case "q_scheer" -> {
                if (e != null && GsBoerderij.isSchaap(e) && isOnze(e)) {
                    final Entity schaap = e;
                    GsTick.vervang(p, new NaarDier(schaap, x -> GsBoerderij.scheer(x, schaap)));
                }
            }
            case "q_dier_onderzoek" -> {
                if (e != null && GsBoerderij.isKoe(e)) {
                    GsBoerderij.onderzoekKoe(p, e);
                } else if (e != null && GsBoerderij.isSchaap(e)) {
                    Entity schaap = e;
                    GsBericht.stuur(p, GsBoerderij.isWolkje(schaap) ? T("wol.wolkje_onderzoek", "Schaap Wolkje. Een extra wollig schaap. Er zit vast een schaap in.")
                            : GsBoerderij.geschoren(schaap) ? T("wol.kaal_onderzoek", "Een kaal schaap. Het kijkt je verwijtend aan.")
                            : T("wol.schaap_onderzoek", "Een wollig schaap. Het denkt aan niks. Het is er goed in."));
                }
            }
            case "q_onderzoek" -> {
                if (s != null) {
                    GsBericht.stuur(p, onderzoek(s));
                } else if (GsQuestPlekken.inVeld(pos)) {
                    GsBericht.stuur(p, T("onderzoek.graan", "Graan. Het wiegt in de wind. Er is geen wind."));
                }
            }
            default -> {
            }
        }
    }

    /** The town's animals, the proefveld's, and (golf 4 samenvoeg) every model koe / ram of Oud-Guhland. */
    static boolean isOnze(Entity e) {
        return e.entityTags().contains(GsStad.TAG) || e.entityTags().contains("gs_q_dier")
                || e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster;
    }

    static net.minecraft.network.chat.Component onderzoek(GsQuestPlekken.Soort s) {
        return switch (s) {
            case NEST -> T("onderzoek.nest", "Een nest van stro. Kippen vinden het een paleis.");
            case TRECHTER -> T("onderzoek.trechter", "De trechter van de molen. Boven graan erin, onder meel eruit. Zo gaat dat al driehonderd jaar.");
            case HENDEL -> T("onderzoek.hendel", "Een hendel. Hij wil overgehaald worden. Dat zie je zo.");
            case MEELBAK -> T("onderzoek.meelbak", "De meelbak. Er stuift een wolkje meel op als je ernaar kijkt.");
            case SPINNEWIEL -> T("onderzoek.spinnewiel", "Een spinnewiel. Het snort als je er wol in doet.");
            case SPIJKER -> T("onderzoek.spijker", "Een spijker naast de deur. Hier hangt de schapenschaar, of hij hangt er niet.");
            case OEFENSCHIJF -> T("onderzoek.schijf", "Een oefenschijf op een hooibaal. Er zitten al gaatjes in, maar niet in het midden.");
        };
    }

    // =====================================================================================================================
    // the actions
    // =====================================================================================================================

    /** Walk straight next to a block, face it, then do the thing once. */
    public record NaarBlok(BlockPos doel, Consumer<ServerPlayer> doe) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, doel) || naastHoog(t, doel), doel, doel);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(doel));
            p.swing(InteractionHand.MAIN_HAND, true);
            doe.accept(p);
            return Stand.KLAAR;
        }
    }

    /** Next to it, the thing one or two blocks up (a hopper on the bin, a lever on the wall, a target on its post). */
    static boolean naastHoog(BlockPos t, BlockPos doel) {
        int dx = Math.abs(t.getX() - doel.getX()), dz = Math.abs(t.getZ() - doel.getZ());
        return dx + dz == 1 && doel.getY() - t.getY() >= 0 && doel.getY() - t.getY() <= 2;
    }

    /** Walk straight next to an animal (it may wander: the path is planned again when it moves), then do the thing once. */
    public record NaarDier(Entity dier, Consumer<ServerPlayer> doe) implements GsActie {
        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (dier.isRemoved() || dier.level() != p.level()) {
                return Stand.KLAAR;
            }
            BlockPos daar = dier.blockPosition();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, daar) || GsPad.afstand(t, daar) == 1 && Math.abs(t.getY() - daar.getY()) <= 1, daar, daar);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(dier.position().add(0, 0.5, 0));
            p.swing(InteractionHand.MAIN_HAND, true);
            doe.accept(p);
            return Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    /** "Spinnen": walk to the wheel, then a ball every {@link #SPIN_TICKS} ticks while you have tufts. */
    public static final class Spin implements GsActie {
        private final BlockPos wiel;
        private long volgende = -1;

        public Spin(BlockPos wiel) {
            this.wiel = wiel;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> GsPad.naast(t, wiel), wiel, wiel);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(wiel));
            if (volgende < 0) {
                if (!GsBoerderij.kanSpinnen(p)) {
                    GsBericht.stuur(p, T("wol.geen_pluk", "Je hebt geen wol om te spinnen. Scheer eerst een schaap."));
                    return Stand.KLAAR;
                }
                volgende = tick + 1;
            }
            if (tick < volgende) {
                return Stand.BEZIG;
            }
            p.swing(InteractionHand.MAIN_HAND, true);
            if (!GsBoerderij.spinEen(p)) {
                return Stand.KLAAR;
            }
            volgende = tick + SPIN_TICKS;
            return GsBoerderij.kanSpinnen(p) ? Stand.BEZIG : Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }
}
