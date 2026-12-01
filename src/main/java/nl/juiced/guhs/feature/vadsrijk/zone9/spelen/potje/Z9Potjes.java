package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9Spelen;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/** Part B, on zone 8's game core: the rhythm games, the apples, the boards. The music stand starts the rhythm game that is nearest. */
public final class Z9Potjes {
    /** Where a music stand stands -> its game. */
    static final Map<String, Ritme9.Vloer> STANDAARD = Map.of("z9_09_koor_spel", Ritme9.KOOR, "z9_05_balzaal", Ritme9.DANS, "z9_13_spin", Ritme9.SPINNEN, "z9_vuur",
            Ritme9.VUURDANS);

    private Z9Potjes() {
    }

    public static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.MUZIEK, (p, pos, st) -> muziek(p, pos));
        SpelBlok.KLIKS.put(SpelBlok.Soort.BOOGREK, (p, pos, st) -> Appels.start(p));
        SpelBlok.KLIKS.put(SpelBlok.Soort.BORD, (p, pos, st) -> Borden.open(p, pos));
        Z9Spelen.voeg("koor", p -> ritme(p, Ritme9.KOOR));
        Z9Spelen.voeg("bal", p -> ritme(p, Ritme9.DANS));
        Z9Spelen.voeg("spin", p -> ritme(p, Ritme9.SPINNEN));
        Z9Spelen.voeg("dansen", p -> ritme(p, Ritme9.VUURDANS));
        Z9Spelen.voeg("appelschieten", Appels::start);
    }

    static void muziek(ServerPlayer p, BlockPos pos) {
        String id = Z9Plek.dichtst(Vec3.atBottomCenterOf(pos), 12, STANDAARD.keySet());
        if (id != null) {
            ritme(p, STANDAARD.get(id));
        }
    }

    /** May this one be played already? */
    public static boolean open(ServerPlayer p, Ritme9.Vloer v) {
        return switch (v.id()) {
            case "z9_koor" -> Z9Dag.vanaf(p, "z9_le1_koor");
            case "z9_spin" -> Z9Dag.vanaf(p, "z9_re1_draad");
            case "z9_vuur" -> Z9Dag.na(p, "z9_re1_draad");
            default -> true;
        };
    }

    public static boolean ritme(ServerPlayer p, Ritme9.Vloer v) {
        if (!open(p, v)) {
            Z9Taak.balk(p, "nog." + v.id());
            return false;
        }
        return Ritme9.start(p, v);
    }
}
