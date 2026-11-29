package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import static nl.juiced.guhs.entity.GuhClothes.*;

import java.util.List;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef.Gedrag;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;

/**
 * The residents of Het Piep Paradijs: ten pieppiepmuisjes (Oma Piep, Burgemuis Kaasje, ...), the Blubs of the shore with their little
 * choir, and the guhs with the babies of the Kraamkamer. Names, lines and quests: tools/features/vadsrijk_pp_leven.py.
 * A mouse's accessories come from its clothes (client.PpNpcRenderer ACC), its fur from the variant.
 */
public final class PpNpcs {
    /** The choir, in note order (do..sol). */
    public static final List<String> KOOR = List.of("pp_koor_do", "pp_koor_re", "pp_koor_mi", "pp_koor_fa", "pp_koor_sol");
    private static boolean klaar;

    private PpNpcs() {
    }

    private static void guh(String id, float yaw, GuhVariant v, Gedrag g, float maat, GuhClothes... kleren) {
        BlockPos plek = PpLevenPlekken.NPC.get(id);
        if (plek == null) {
            throw new IllegalStateException("no spot for npc " + id);
        }
        Npcs.voegToe(new NpcDef(id, plek, yaw, v, List.of(kleren), g, null, maat));
    }

    private static void muis(String id, float yaw, GuhVariant v, Gedrag g, float maat, GuhClothes... kleren) {
        guh(id, yaw, v, g, maat, kleren);
        Npcs.soort(id, PpRegistry.MUIS);
    }

    private static void blub(String id, float yaw, GuhVariant v, Gedrag g, float maat, GuhClothes... kleren) {
        guh(id, yaw, v, g, maat, kleren);
        Npcs.soort(id, PpRegistry.BLUB);
    }

    public static synchronized void init() {
        if (klaar) {
            return;
        }
        klaar = true;
        NpcPlekken.NPC.putAll(PpLevenPlekken.NPC);
        QuestPlek.POI.putAll(PpLevenPlekken.POI);
        // outside, in front of the hidden entrance: not one of the residents (no quest, no published spot)
        Npcs.voegToe(new NpcDef(PpKijker.ID, PpKijker.PLEK, PpKijker.WEST, GuhVariant.NORMAL, List.of(SAFARI_HOEDJE, CAMPINGMARKT_RUGZAK), Gedrag.STAAN, null, 1.05f));
        Npcs.soort(PpKijker.ID, PpRegistry.KIJKER);
        muis("pp_oma_piep", 180, GuhVariant.SNOW, Gedrag.ZITTEN, 1.15f, THEEMUTSJE, BIEB_LEESBRIL, KNUS_SJAALTJE);
        muis("pp_kaasje", 180, GuhVariant.NORMAL, Gedrag.STAAN, 1.2f, MONOCLE, BURGEMEESTERSSJERP);
        muis("pp_poortmuis", 270, GuhVariant.CHOCO, Gedrag.STAAN, 1f, STRAW_HAT);
        muis("pp_molenaar", 180, GuhVariant.SNOW, Gedrag.STAAN, 1f, BAKKERSMUTSJE, BAKKERSSCHORTJE);
        muis("pp_kaasboer", 0, GuhVariant.NORMAL, Gedrag.STAAN, 1f, STRAW_HAT, BAKKERSSCHORTJE);
        muis("pp_theemuis", 0, GuhVariant.MINT, Gedrag.SLENTER, 1f, THEEMUTSJE, BAKKERSSCHORTJE);
        muis("pp_wortelmuis", 180, GuhVariant.CHOCO, Gedrag.SLENTER, 1f, STRAW_HAT, KNUS_SJAALTJE);
        muis("pp_paddenmuis", 180, GuhVariant.CHOCO, Gedrag.STAAN, 1f, OORSTRIKJE_MINT);
        muis("pp_lampenmuis", 0, GuhVariant.GOLDEN, Gedrag.SLENTER, 1f, OORSTRIKJE_GEEL, BIEB_LEESBRIL);
        muis("pp_babymuis", 180, GuhVariant.NORMAL, Gedrag.ZITTEN, 0.6f, OORSTRIKJE_ROZE);
        blub("pp_zangmeester", 180, GuhVariant.MINT, Gedrag.STAAN, 1.2f);
        GuhVariant[] kleur = {GuhVariant.NORMAL, GuhVariant.GOLDEN, GuhVariant.MINT, GuhVariant.SNOW, GuhVariant.CHOCO};
        for (int i = 0; i < KOOR.size(); i++) {
            blub(KOOR.get(i), 0, kleur[i], Gedrag.STAAN, 0.85f);
        }
        blub("pp_badmeester", 180, GuhVariant.SNOW, Gedrag.STAAN, 1.05f);
        blub("pp_visblub", 90, GuhVariant.CHOCO, Gedrag.STAAN, 1f);
        guh("pp_kraamzuster", 180, GuhVariant.SNOW, Gedrag.SLENTER, 1f, DOCTOR_COAT, OORSTRIKJE_ROZE);
        guh("pp_babyguh", 180, GuhVariant.NORMAL, Gedrag.ZITTEN, 0.42f, ROMPERTJE);
        guh("pp_babyguh2", 180, GuhVariant.CHOCO, Gedrag.SLENTER, 0.42f, ROMPERTJE, OORSTRIKJE_GEEL);
        guh("pp_fruitguh", 180, GuhVariant.NORMAL, Gedrag.SLENTER, 1f, STRAW_HAT, TUINSCHORTJE);
        guh("pp_imker", 90, GuhVariant.GOLDEN, Gedrag.STAAN, 1f, BOERDERIJ_HOEDJE, OVERALLS);
        guh("pp_bloemenguh", 180, GuhVariant.BLOESEMGUH, Gedrag.SLENTER, 1f, TUINHOEDJE, TUINSCHORTJE);
        guh("pp_vakantieguh", 270, GuhVariant.CHOCO, Gedrag.ZITTEN, 1.05f, ZONNEHOEDJE, SUNGLASSES, ZWEMBAND);
        guh("pp_herder", 90, GuhVariant.SNOW, Gedrag.SLENTER, 1f, WOLKENMUTS, WOLKENKRAAG);
    }
}
