package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/** Zone 8, the joust: registers the game on the core of slice spelen (id "steek"), and Heraut Trompetje as its leader. */
public final class Steekspel {
    public static final String ID = "steek", NPC = "z8_trompetje";
    public static final SpelSoort SOORT = new SpelSoort(ID, SteekPotje::new, 8, () -> SteekVeld.nu().midden(), 90,
            () -> Vec3.atBottomCenterOf(Z8WereldPlekken.plek("z8_lijst")), new int[] {5, 9, 12}, false, 60, 15, 0);
    private static boolean klaar;

    private Steekspel() {
    }

    public static synchronized void register() {
        if (klaar) {
            return;
        }
        klaar = true;
        Z8SpelKern.registreer(SOORT);
        Z8SpelKern.bijNpc(NPC, ID);
        QuestMotor.EXTRA.computeIfAbsent(NPC, k -> new CopyOnWriteArrayList<>()).add(new QuestMotor.ExtraOptie("vadsrijk.z8spelen.steek.optie.oud",
                p -> !Z8SpelKern.bezig(p) && SteekLadder.aantal(p) > 0, p -> {
                    SteekLadder.Ruiter r = SteekLadder.oude(p);
                    if (r != null) {
                        SteekPotje.GEVRAAGD.put(p.getUUID(), r);
                        p.sendSystemMessage(Component.translatable("vadsrijk.z8spelen.steek.ladder.oud", r.naam(p)));
                    }
                    Z8SpelKern.start(p, ID, false);
                }));
    }
}
