package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Categorie;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Ding;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.Staat;

/**
 * The Ambachten in the Verkenningsboek (VOORSTEL §4: "per zone een Ambachtspagina ... telt niet mee in het zonepercentage, maar krijgt
 * een eigen Ambachtsboek %"): its own page {@code zone_ambachten} (sorted after the zones) with the spots found per zone, the fish,
 * the honey kinds and the recipes made; 100 % = the title "Ambachtskenner" + munten. Also the ambacht titles (A2: titles go home):
 * Leerling at lv 15, Gezel at lv 32 per ambacht (1.10.4: the old 25/50 on the new tier scale; shown outside the dimension by the
 * titles feature).
 */
public final class AmbachtBoek {
    public static final String T = "vadsrijk.ambacht.boek.";
    public static final Voltooiing.ZoneBoek BOEK = new Voltooiing.ZoneBoek("zone_ambachten", T + "titel", "vr_ambachtskenner", 20000, AmbachtBoek::bouw);
    public static final int LEERLING = 15, GEZEL = 32;

    private AmbachtBoek() {
    }

    static void registreer() {
        Voltooiing.registreer(BOEK);
        for (Ambacht a : Ambacht.values()) {
            titel(a, "leerling", LEERLING);
            titel(a, "gezel", GEZEL);
        }
        Meesterschap.registreer();   // U-AMBACHT2: Meester-<ambacht> at the cap, Grootmeester with all four (1.10.4)
    }

    public static String titelId(Ambacht a, String soort) {
        return "vr_amb_" + a.id + "_" + soort;
    }

    private static void titel(Ambacht a, String soort, int level) {
        String id = titelId(a, soort);
        if (Titels.van(id) == null) {
            Titels.registreer(new Titels.Titel(id, "gui.guhs.titels.naam." + id, level >= GEZEL ? ChatFormatting.GOLD : ChatFormatting.YELLOW, a.icoon,
                    p -> AmbachtData.level(p, a) >= level));
        }
    }

    static List<Categorie> bouw() {
        List<Categorie> l = new ArrayList<>();
        for (int zone : AmbachtPlekken.zones()) {   // U-AMBACHT2: zones 4 + 5; z8: only the numbers that are used
            List<Ding> d = new ArrayList<>();
            for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
                if (g.zone() == zone) {
                    String id = g.id();
                    d.add(new Ding(id, "vadsrijk.ambacht.groep." + id, "", T + "hint.plek", g.soort().naamKey(), id.contains("druipmeer") || id.contains("ijsgrot")
                            || PiepHaken.is(g),
                            p -> switch (PlekGids.staat(p, g)) {   // 1.11.6: been there = busy (one harvest to go)
                                case PlekGids.KLAAR -> Staat.KLAAR;
                                case PlekGids.GEWEEST -> Staat.BEZIG;
                                default -> Staat.NIETS;
                            }, null));
                }
            }
            l.add(new Categorie("plekken_" + zone, T + "cat.plekken." + zone, switch (zone) {
                case 1 -> "minecraft:iron_pickaxe";
                case 2 -> "minecraft:amethyst_shard";
                case 3 -> "minecraft:honeycomb";
                case 4 -> "minecraft:brain_coral";
                case 5 -> "minecraft:feather";
                case PiepHaken.ZONE -> "minecraft:pink_petals";
                case 8 -> "minecraft:shield";
                case 9 -> "minecraft:book";
                case 10 -> "minecraft:lantern";   // z10: De Holle Berg
                case 11 -> "minecraft:pink_tulip";   // z11: Het Keizerrijk
                default -> "minecraft:string";   // 1.10.4: zone 6 (Het Zijdeland)
            }, d, zone == PiepHaken.ZONE));   // (the secret Paradise is shown, but never counts for the 100 %)
        }
        List<Ding> vissen = new ArrayList<>(), honing = new ArrayList<>(), recepten = new ArrayList<>();
        for (Materialen.Materiaal m : Materialen.ALLE.values()) {
            if (m.vis()) {
                String id = m.id();
                vissen.add(new Ding(id, m.naamKey(), "", T + "hint.vis." + (m.wanneer().isEmpty() ? "altijd" : m.wanneer()), "vadsrijk.ambacht.tier." + m.tier(),
                        m.paradijs(), p -> AmbachtData.heeft(p, "vissen", id) ? Staat.KLAAR : Staat.NIETS, null, m.paradijs()));
            }
        }
        for (String h : AmbachtPlekken.honingSoorten()) {
            boolean pp = Materialen.ALLE.get(h).paradijs();
            honing.add(new Ding(h, "item.guhs.vr_amb_" + h, "", T + "hint.honing", "", pp,
                    p -> AmbachtData.heeft(p, "honing", h) ? Staat.KLAAR : Staat.NIETS, null, pp));
        }
        for (Recepten.Recept r : Recepten.ALLE.values()) {
            String id = r.id();
            recepten.add(new Ding(id, r.naamKey(), "", T + "hint.recept", r.ambacht().naamKey(), PiepHaken.recept(r),
                    p -> AmbachtData.heeft(p, "gemaakt", id) ? Staat.KLAAR : PiepHaken.recept(r) && !PiepHaken.kent(p) ? Staat.NIETS
                            : AmbachtData.level(p, r.ambacht()) >= r.level() ? Staat.BEZIG : Staat.NIETS, null, PiepHaken.recept(r)));
        }
        l.add(new Categorie("vissen", T + "cat.vissen", "minecraft:cod", vissen));
        l.add(new Categorie("honing", T + "cat.honing", "minecraft:honey_bottle", honing));
        l.add(new Categorie("recepten", T + "cat.recepten", "minecraft:writable_book", recepten));
        return l;
    }

    @SuppressWarnings("unused")
    private static boolean binnen(ServerPlayer p) {
        return true;
    }
}
