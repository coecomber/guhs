package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.List;

/**
 * Zone 8: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a z8_ quest in the log
 * (QuestlogScherm). The last two only after their moment: z8_mol once a mole quest is in your log, z8_burcht once hq05 is.
 */
public final class Z8Gids {
    public static final List<String> PAGINAS = List.of("z8_ridderrijk", "z8_ordes", "z8_legende", "z8_buitenposten", "z8_reizen", "z8_mol", "z8_burcht");

    private Z8Gids() {
    }

    /** @param log the questlog data as text (QuestlogScherm): only what is in there may be talked about */
    public static boolean zichtbaar(String pagina, String log) {
        return switch (pagina) {
            case "z8_mol" -> log.contains("z8_mol1_bel") || log.contains("z8_mol2_streep") || log.contains("z8_mol3_boven");
            case "z8_burcht" -> log.contains("z8_hq05_ronde_tafel");
            default -> true;
        };
    }
}
