package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.List;

/**
 * Zone 8: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a z8_ quest in the log
 * (QuestlogScherm). Empty (z8-contract): the verhaal slice adds z8_ridderrijk, z8_ordes, z8_legende, z8_buitenposten, z8_reizen,
 * z8_burcht (the last one only after hq04: VERHAAL 11).
 */
public final class Z8Gids {
    public static final List<String> PAGINAS = List.of();

    private Z8Gids() {
    }
}
