package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/** Zone 8, the soapbox race: registers the game on the core of slice spelen (id "zeepkist"), and Baas Badkuip as its leader. */
public final class Zeepkist {
    public static final String ID = "zeepkist", NPC = "z8_badkuip";
    /** Stars (ticks): 75 / 66 / 60 seconds. */
    public static final int[] STERREN = {75 * 20, 66 * 20, 60 * 20};
    public static final SpelSoort SOORT = new SpelSoort(ID, ZeepkistPotje::new, 8, Zeepkist::midden, 320, Zeepkist::veilig, STERREN, true, 400, 700, 0);
    private static boolean klaar;

    private Zeepkist() {
    }

    private static Vec3 midden() {
        Zeepkistbaan z = Zeepkistbaan.nu();
        return z.baan.midden(z.baan.lengte * 0.5);
    }

    /** Beside the finish (never on the track). */
    private static Vec3 veilig() {
        Zeepkistbaan z = Zeepkistbaan.nu();
        if (Zeepkistbaan.TEST != null) {
            return z.baan.op(z.baan.lengte, 0);
        }
        BlockPos b = nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken.plek("z8_finish");
        return b == null ? z.baan.op(z.baan.lengte, 0) : Vec3.atBottomCenterOf(b);
    }

    public static synchronized void register() {
        if (klaar) {
            return;
        }
        klaar = true;
        Zeepkistbaan.register();
        Z8SpelKern.registreer(SOORT);
        Z8SpelKern.bijNpc(NPC, ID);
        List<QuestMotor.ExtraOptie> l = QuestMotor.EXTRA.computeIfAbsent(NPC, k -> new CopyOnWriteArrayList<>());
        l.add(new QuestMotor.ExtraOptie("vadsrijk.z8spelen.zeepkist.optie.geest",
                p -> !Z8SpelKern.bezig(p) && Geesten.get(p.level().getServer()).eigen(p.getUUID()) != null, p -> start(p, ZeepkistPotje.Modus.GEEST)));
        l.add(new QuestMotor.ExtraOptie("vadsrijk.z8spelen.zeepkist.optie.week",
                p -> !Z8SpelKern.bezig(p) && Geesten.get(p.level().getServer()).week() != null, p -> start(p, ZeepkistPotje.Modus.WEEK)));
    }

    /** Starts a race against a ghost (or with the bots). */
    public static boolean start(ServerPlayer p, ZeepkistPotje.Modus m) {
        ZeepkistPotje.MODUS.put(p.getUUID(), m);
        boolean ok = Z8SpelKern.start(p, ID, false);
        if (ok && m != ZeepkistPotje.Modus.BOTS && Z8SpelKern.potje(p) instanceof ZeepkistPotje w && w.fase() == nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje.Fase.INSCHRIJVEN) {
            w.begin();   // (a ghost race is alone: no waiting for friends)
        }
        return ok;
    }
}
