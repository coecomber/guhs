package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak.Schaak;

/**
 * Switches every game of zone 9 on and off ({@link #AAN}) and starts them by name: the quest action {@code z9_spel:<name>} (names of
 * {@code Z9Ids.SPELEN} plus the smaller ones below). Part B adds its names with {@link #voeg}.
 */
public final class Z9Spelen {
    private static final Map<String, Consumer<ServerPlayer>> STARTS = new LinkedHashMap<>();
    /** The parts; take a word out of this list to leave that game out (nothing else depends on it). */
    public static final Set<String> AAN = Set.of("ritten", "heg", "keuken", "bedjes", "kikker", "lelijk", "kast", "alice", "linksom", "praatjes", "schaak", "potjes");

    private Z9Spelen() {
    }

    /** A game by its name (part B). */
    public static void voeg(String naam, Consumer<ServerPlayer> start) {
        STARTS.put(naam, start);
    }

    public static Map<String, Consumer<ServerPlayer>> starts() {
        return Map.copyOf(STARTS);
    }

    /** True = there is such a game. */
    public static boolean start(ServerPlayer p, String naam) {
        Consumer<ServerPlayer> c = STARTS.get(naam);
        if (c != null) {
            c.accept(p);
        }
        return c != null;
    }

    static void init() {
        Z9Taak.init();
        Z9Vraag.init();
        QuestMotor.ACTIES.put(Z9Ids.ACTIE_SPEL, (p, arg) -> start(p, arg));
        deel("ritten", () -> {
            Z9Ritten.init();
            voeg("glijbaan", p -> Z9Ritten.roetsj(p, false));
            voeg("niesbaan", Z9Ritten::nies);
            voeg("kabel", Z9Ritten::kabel);
            voeg("katapult", Z9Ritten::katapult);
            voeg("wijzer", Z9Ritten::wijzer);
        });
        deel("heg", () -> {
            Z9Heg.init();
            voeg("dutje", Z9Heg::dutje);
        });
        deel("keuken", () -> {
            Z9Keuken.init();
            voeg("soep", Z9Keuken::soep);
        });
        deel("kikker", () -> {
            Z9Kikker.init();
            voeg("vangdebal", Z9Kikker::vang);
            voeg("kikkersprong", Z9Kikker::sprong);
            voeg("kus", Z9Kikker::kus);
        });
        deel("lelijk", () -> {
            Z9Lelijk.init();
            voeg("broeden", Z9Lelijk::broed);
            voeg("vleugels", Z9Lelijk::vleugels);
        });
        deel("kast", () -> {
            Z9Kast.init();
            voeg("klim", Z9Kast::klim);
        });
        deel("alice", () -> {
            Z9Alice.init();
            voeg("klein", Z9Alice::drink);
            voeg("thee", Z9Alice::thee);
        });
        deel("linksom", () -> {
            Z9Linksom.init();
            voeg("linksom", Z9Linksom::start);
        });
        deel("schaak", () -> {
            Schaak.init();
            voeg("schaak", Schaak::menu);
        });
        deel("potjes", nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Z9Potjes::init);
        deel("praatjes", () -> {
            Z9Praatjes.init();
            voeg("raad", Z9Praatjes::raad);
        });
        nl.juiced.guhs.world.TikWacht.post("Z9Spelen", e -> {
            if (AAN.contains("bedjes")) {
                Z9Bedjes.tick(e.getServer());
            }
            if (AAN.contains("lelijk")) {
                Z9Lelijk.tick(e.getServer());
            }
            if (AAN.contains("alice")) {
                Z9Alice.tick(e.getServer());
                Z9Alice.sleutelTick();
            }
            if (AAN.contains("schaak")) {
                Schaak.tick(e.getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> Z9Bedjes.weg());
        Z9SpelCommando.init();
    }

    private static void deel(String naam, Runnable r) {
        if (AAN.contains(naam)) {
            r.run();
        }
    }
}
