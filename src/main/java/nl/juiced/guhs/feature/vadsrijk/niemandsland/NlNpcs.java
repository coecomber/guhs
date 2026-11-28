package nl.juiced.guhs.feature.vadsrijk.niemandsland;

import static nl.juiced.guhs.entity.GuhClothes.*;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef.Gedrag;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;

/**
 * The guhs of no-man's-land between the Zijdeland and Vadswatt (round 3, slice leven): a caravan guh and its campfire guard, the
 * bridge keeper, the fisher, the sleeping guh on the picnic blanket, a joker at the lookout tower and five travellers on their way to
 * the Piep Paradijs (spyglass, cart-pulling gloves, stick with a knapzak). Texts: tools/features/vadsrijk_nl_leven.py.
 */
public final class NlNpcs {
    private static boolean klaar;

    private NlNpcs() {
    }

    private static void npc(String id, float yaw, GuhVariant v, Gedrag g, @Nullable String rol, float maat, GuhClothes... kleren) {
        BlockPos plek = NlPlekken.NPC.get(id);
        if (plek == null) {
            throw new IllegalStateException("no spot for npc " + id);
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, rol, maat));
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        NpcPlekken.NPC.putAll(NlPlekken.NPC);
        QuestPlek.POI.putAll(NlPlekken.POI);
        npc("nl_karavaanguh", 90, GuhVariant.BOERINNEGUH, Gedrag.STAAN, null, 1.05f, HANDDOEK_TULBAND, CAMPINGMARKT_HALSDOEK, CAMPINGMARKT_RUGZAK);
        npc("nl_karavaanwacht", 270, GuhVariant.CHOCO, Gedrag.STAAN, "kampwacht", 1.05f, HANDDOEK_TULBAND, KNIGHT_ARMOUR);
        npc("nl_brugwachter", 90, GuhVariant.OPA_GUH, Gedrag.STAAN, null, 1.1f, POLICE_CAP, SAFETY_VEST);
        npc("nl_visser", 0, GuhVariant.VISGUH, Gedrag.ZITTEN, null, 1f, VISSERSHOEDJE, VISVEST, VIS_AAN_DE_HAAK);
        npc("nl_slaper", 90, GuhVariant.NORMAL, Gedrag.ZITTEN, null, 0.95f, SLAAPMUTSJE, PYJAMA_PAKJE);
        npc("nl_kampvuurguh", 90, GuhVariant.MINT, Gedrag.ZITTEN, null, 1f, FEESTHOEDJE, SLINGER_SJAALTJE);
        npc("nl_reiziger_1", 0, GuhVariant.SNOW, Gedrag.SLENTER, null, 1f, SAFARI_HOEDJE, SAFARI_VERREKIJKER, CAMPINGMARKT_RUGZAK);
        npc("nl_reiziger_2", 90, GuhVariant.CHOCO, Gedrag.SLENTER, null, 1.05f, BOERDERIJ_HOEDJE, OVERALLS, GUH_BACKPACK);
        npc("nl_reiziger_3", 180, GuhVariant.NORMAL, Gedrag.SLENTER, null, 0.95f, CAMPINGMARKT_HOEDJE, DOOLHOF_RUGZAKJE, DOOLHOF_KOMPAS);
        npc("nl_reiziger_4", 270, GuhVariant.BLOESEMGUH, Gedrag.SLENTER, null, 1f, ZONNEHOEDJE, KNUS_SJAALTJE, CAMPINGMARKT_RUGZAK);
        npc("nl_reiziger_5", 0, GuhVariant.OPA_GUH, Gedrag.SLENTER, null, 1f, BOSWACHTERSHOED, WINTER_SCARF, GUH_BACKPACK);
        npc("nl_pluimmeester", 180, GuhVariant.CHOCO, Gedrag.STAAN, null, 1.1f, JOCKEY_PET, JOCKEY_JASJE, SAFARI_VERREKIJKER);
        npc("nl_reiziger_6", 270, GuhVariant.MINT, Gedrag.ZITTEN, null, 1f, DOOLHOF_HOEDJE, DOOLHOF_KOMPAS, CAMPINGMARKT_RUGZAK);
        npc("nl_reiziger_7", 270, GuhVariant.GOLDEN, Gedrag.ZITTEN, null, 1f, HANDDOEK_TULBAND, CAMPINGMARKT_HALSDOEK, GUH_BACKPACK);
    }
}
