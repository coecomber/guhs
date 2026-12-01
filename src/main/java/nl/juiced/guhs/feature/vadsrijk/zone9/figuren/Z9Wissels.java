package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import java.util.List;
import java.util.Map;

/** Which figure looks different to a viewer once he has the closing line of its tale: bones of before and of after in one model. */
public final class Z9Wissels {
    /** @param sprookje the tale ({@code Z9Ids.SPROOKJES}); {@code voor} is hidden once its line is back, {@code na} until then */
    public record Wissel(String sprookje, List<String> voor, List<String> na) {
    }

    public static final Map<String, Wissel> ALLE = Map.of(
            "lelijk", new Wissel("lelijk", List.of("l_root"), List.of("m_root")),   // Het Lelijke Guhje -> Het Mooie Guhje
            "pietje", new Wissel("alice", List.of(), List.of("hoedje")),
            "guheizer", new Wissel("guheizer", List.of(), List.of("sok")),
            "hein", new Wissel("kikker", List.of("banden"), List.of()),   // the hoops round his heart are off
            "nogmeer", new Wissel("repel", List.of("stapel"), List.of("boterham")),
            "niks", new Wissel("guheizer", List.of("hand_l", "hand_r"), List.of("brei")),   // empty hangers -> knitting
            "noppes", new Wissel("guheizer", List.of("hand_l", "hand_r"), List.of("brei")));

    private Z9Wissels() {
    }
}
