package nl.juiced.guhs.feature.vadsrijk.klassen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;
import nl.juiced.guhs.feature.vadsrijk.kern.Aanvalstempo;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.Vaardigheden;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;

/**
 * g-klassen: the balance knobs per class, in {@code config/guhs-vadsrijk-balans.toml} (server side, written with the defaults
 * the first time). Change them live with {@code /guhs vadsrijk balans <klasse> <sleutel> <waarde>} (also writes the file),
 * {@code balans toon}, {@code balans herlaad}; an edited file is picked up by itself within 5 seconds (no restart).
 * <p>Per class ({@code [knuffelridder]}, {@code [pluisjager]}, {@code [vadsmagier]}):
 * <ul>
 *   <li>{@code schade}: all damage the class deals (basic attacks and skills), x;</li>
 *   <li>{@code skillschade}: skill damage on top of that (everything that isn't a basic attack), x;</li>
 *   <li>{@code vads}, {@code verdediging}: max Vads / Verdediging while that class is active, x;</li>
 *   <li>{@code cooldowns}, {@code energie}: skill cooldowns / energy costs, x;</li>
 *   <li>{@code melee_reductie}: flat damage reduction (0..0.9) while this class is active with a melee weapon in the hand
 *   (Knuffelridder 0.20: melee is tougher);</li>
 *   <li>{@code vads_per_klasselevel}: extra max Vads per class level above 1 (Knuffelridder 4).</li>
 * </ul>
 * {@code [algemeen]}: {@code xp_schaal_generiek}, {@code xp_schaal_klasse} (the two xp curves, x).
 */
public final class KlasseBalans {
    public static final String BESTAND = "guhs-vadsrijk-balans.toml";
    public static final String ALGEMEEN = "algemeen";
    public static final List<String> SLEUTELS = List.of("schade", "skillschade", "vads", "verdediging", "cooldowns", "energie", "melee_reductie",
            "vads_per_klasselevel");
    public static final List<String> ALGEMEEN_SLEUTELS = List.of("xp_schaal_generiek", "xp_schaal_klasse");
    /** g-int: g-balans' kern {@code Balans} section in the same file ({@code [mobs] schade}, default 1.3). */
    public static final String MOBS = "mobs";
    public static final List<String> MOBS_SLEUTELS = List.of("schade", "leven", "leven_hoog", "versie");
    /**
     * 1101-balans: the version of the defaults in {@code [mobs]}. A file without {@code versie} (or a lower one) was written by an
     * older release: on load, every key still at that release's default moves to the new default (a value an op changed by hand
     * stays), then the file is written again with {@code versie = }{@link #MOBS_VERSIE}. 1 = 1.10.0 (schade 1.3, no leven),
     * 2 = 1.10.1 (schade 1.69, leven 1.4), 3 = 1.10.2 (schade 2.028, leven 1.75, new section {@code [bazen]}),
     * 4 = 1.10.3 ({@code [bazen] leven} 1.25 -> 1.9), 5 = 1.10.3 schade-audit ({@code [bazen] leven} 1.9 -> 3.4; the new
     * section {@code [gevecht]} needs no migration: it starts at its defaults), 6 = 1.10.18 ({@code [bazen] leven} 3.4 -> 3.74,
     * {@code [bazen] schade} 1.2 -> 1.4), 7 = balans-bazen (new keys {@code [bazen] leven_vanaf_zone4} 5.0 / {@code enrage_vanaf_zone4}
     * 2.0 and {@code [gevecht] ster_schade} 0.25: nothing to move, the bump only writes the new keys into the file), 8 = 1.11.1 (the new key {@code [mobs] leven_hoog} 0.03).
     */
    public static final int MOBS_VERSIE = 8;
    /** 1102-balans: bosses + boss helpers ({@code [bazen] leven} x1.25 max Vads, {@code [bazen] schade} x1.2 final damage of bosses). */
    public static final String BAZEN = "bazen";
    public static final List<String> BAZEN_SLEUTELS = List.of("leven", "schade", "leven_vanaf_zone4", "enrage_vanaf_zone4");
    /** 1.10.3 schade-audit: how much of a player's stacked offensive stats counts ({@code [gevecht]}; pushed to kern Balans.zetGevecht). */
    public static final String GEVECHT = "gevecht";
    public static final List<String> GEVECHT_SLEUTELS = List.of("hoofd_rendement", "kritiekschade_rendement", "elementschade_rendement",
            "aanvalssnelheid_rendement", "kritiek_max", "ster_schade");
    /** I-MOUNTS: the mount knobs ({@code [rijdieren]}; pushed to economie's {@code RijdierSoort.Balans}). */
    public static final String RIJDIEREN = "rijdieren";
    public static final List<String> RIJDIEREN_SLEUTELS = List.of("snelheid", "sprong", "groei_snelheid", "groei_sprong");
    /** T-ITEMS: the itemisatie-2.0 knobs ({@code [items]}; pushed to {@code items.ItemsBalans}). */
    public static final String ITEMS = "items";
    /** U-TAPIJT: the flying carpet's feel ({@code [tapijt]}; pushed to tapijt.TapijtBalans, keys: TapijtBalans.SLEUTELS). */
    public static final String TAPIJT = "tapijt";
    /** U-OPSLAGVIP: the price curve of bought storage expansions ({@code [opslag]}; pushed to opslag.OpslagBalans). */
    public static final String OPSLAG = "opslag";

    private static final Map<String, Map<String, Double>> WAARDEN = new LinkedHashMap<>();
    private static long gelezen = Long.MIN_VALUE;
    private static int tik;
    /** Tests: never read/write the file. */
    static boolean zonderBestand;

    private KlasseBalans() {
    }

    /** The default of a key for a class. */
    public static double standaard(String klasse, String sleutel) {
        if (ITEMS.equals(klasse)) {
            return nl.juiced.guhs.feature.vadsrijk.items.ItemsBalans.standaard(sleutel);   // T-ITEMS
        }
        if (TAPIJT.equals(klasse)) {
            return nl.juiced.guhs.feature.vadsrijk.tapijt.TapijtBalans.standaard(sleutel);   // U-TAPIJT
        }
        if (OPSLAG.equals(klasse)) {
            return nl.juiced.guhs.feature.vadsrijk.opslag.OpslagBalans.standaard(sleutel);   // U-OPSLAGVIP
        }
        if (GEVECHT.equals(klasse)) {   // 1.10.3 schade-audit
            return switch (sleutel) {
                case "hoofd_rendement" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.HOOFD_RENDEMENT_STANDAARD;
                case "kritiek_max" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.KRITIEK_MAX_STANDAARD;
                case "ster_schade" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.STER_SCHADE_STANDAARD;   // balans-bazen
                default -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.PROCENT_RENDEMENT_STANDAARD;
            };
        }
        if (BAZEN.equals(klasse)) {   // 1102-balans
            return switch (sleutel) {
                case "leven" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_STANDAARD;
                case "leven_vanaf_zone4" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_ZONE4_STANDAARD;   // balans-bazen
                case "enrage_vanaf_zone4" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_ENRAGE_ZONE4_STANDAARD;
                default -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_SCHADE_STANDAARD;
            };
        }
        return switch (sleutel) {
            case "melee_reductie" -> Klassen.RIDDER.equals(klasse) ? 0.20 : 0;
            case "vads_per_klasselevel" -> Klassen.RIDDER.equals(klasse) ? 4 : 0;
            case "groei_snelheid" -> nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort.GROEI_SNELHEID;
            case "groei_sprong" -> nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort.GROEI_SPRONG;
            case "schade" -> MOBS.equals(klasse) ? nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_STANDAARD : 1.0;
            case "leven" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_STANDAARD;   // 1101-balans
            case "leven_hoog" -> nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_HOOG_STANDAARD;   // 1.11.1
            case "versie" -> MOBS_VERSIE;
            default -> 1.0;
        };
    }

    private static List<String> secties() {
        List<String> l = new ArrayList<>();
        l.add(ALGEMEEN);
        l.add(MOBS);
        l.add(BAZEN);   // 1102-balans
        l.add(GEVECHT);   // 1.10.3 schade-audit
        l.add(RIJDIEREN);
        l.add(ITEMS);   // T-ITEMS
        l.add(TAPIJT);   // U-TAPIJT
        l.add(OPSLAG);   // U-OPSLAGVIP
        for (var k : Klassen.alle()) {
            l.add(k.id());
        }
        return l;
    }

    private static List<String> sleutels(String sectie) {
        return ALGEMEEN.equals(sectie) ? ALGEMEEN_SLEUTELS : MOBS.equals(sectie) ? MOBS_SLEUTELS
                : BAZEN.equals(sectie) ? BAZEN_SLEUTELS   // 1102-balans
                : GEVECHT.equals(sectie) ? GEVECHT_SLEUTELS   // 1.10.3 schade-audit
                : RIJDIEREN.equals(sectie) ? RIJDIEREN_SLEUTELS
                : TAPIJT.equals(sectie) ? nl.juiced.guhs.feature.vadsrijk.tapijt.TapijtBalans.SLEUTELS   // U-TAPIJT
                : OPSLAG.equals(sectie) ? nl.juiced.guhs.feature.vadsrijk.opslag.OpslagBalans.SLEUTELS   // U-OPSLAGVIP
                : ITEMS.equals(sectie) ? nl.juiced.guhs.feature.vadsrijk.items.ItemsBalans.SLEUTELS : SLEUTELS;   // T-ITEMS
    }

    public static synchronized double get(String klasse, String sleutel) {
        Map<String, Double> m = WAARDEN.get(klasse);
        Double v = m == null ? null : m.get(sleutel);
        return v != null ? v : standaard(klasse, sleutel);
    }

    /** Null when it worked, else what's wrong (unknown class/key). Writes the file when {@code opslaan}. */
    @Nullable
    public static synchronized String zet(String klasse, String sleutel, double waarde, boolean opslaan) {
        if (!secties().contains(klasse)) {
            return "onbekende klasse: " + klasse + " (" + String.join(", ", secties()) + ")";
        }
        if (!sleutels(klasse).contains(sleutel)) {
            return "onbekende sleutel: " + sleutel + " (" + String.join(", ", sleutels(klasse)) + ")";
        }
        WAARDEN.computeIfAbsent(klasse, x -> new LinkedHashMap<>()).put(sleutel, waarde);
        pasToe();
        if (opslaan) {
            schrijf();
        }
        return null;
    }

    /** Back to all defaults (tests). */
    public static synchronized void standaardAlles() {
        WAARDEN.clear();
        pasToe();
    }

    private static void pasToe() {
        Levels.SCHAAL_GENERIEK = Math.max(0.05, get(ALGEMEEN, "xp_schaal_generiek"));
        Levels.SCHAAL_KLASSE = Math.max(0.05, get(ALGEMEEN, "xp_schaal_klasse"));
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetMobSchade(get(MOBS, "schade"));
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetMobLeven(get(MOBS, "leven"));   // 1101-balans
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetMobLevenHoog(get(MOBS, "leven_hoog"));   // 1.11.1
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetBazenLeven(get(BAZEN, "leven"));   // 1102-balans
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetBazenSchade(get(BAZEN, "schade"));
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetGevecht(get(GEVECHT, "hoofd_rendement"), get(GEVECHT, "kritiekschade_rendement"),
                get(GEVECHT, "elementschade_rendement"), get(GEVECHT, "aanvalssnelheid_rendement"), get(GEVECHT, "kritiek_max"));   // 1.10.3 schade-audit
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetSterSchade(get(GEVECHT, "ster_schade"));   // balans-bazen
        nl.juiced.guhs.feature.vadsrijk.kern.Balans.zetBazenZone4(get(BAZEN, "leven_vanaf_zone4"), get(BAZEN, "enrage_vanaf_zone4"));
        nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort.Balans.zet(get(RIJDIEREN, "snelheid"), get(RIJDIEREN, "sprong"),
                get(RIJDIEREN, "groei_snelheid"), get(RIJDIEREN, "groei_sprong"));
        nl.juiced.guhs.feature.vadsrijk.items.ItemsBalans.zet(k -> get(ITEMS, k));   // T-ITEMS
        nl.juiced.guhs.feature.vadsrijk.tapijt.TapijtBalans.zet(k -> get(TAPIJT, k));   // U-TAPIJT
        nl.juiced.guhs.feature.vadsrijk.opslag.OpslagBalans.zet(k -> get(OPSLAG, k));   // U-OPSLAGVIP
    }

    // ---- the file ---------------------------------------------------------------------------------------------------------

    static Path pad() {
        return FMLPaths.CONFIGDIR.get().resolve(BESTAND);
    }

    /** Reads the file (writes it with the defaults when it isn't there). Returns a short report. */
    public static synchronized String laad() {
        if (zonderBestand) {
            return "zonder bestand";
        }
        Path p = pad();
        try {
            if (!Files.exists(p)) {
                schrijf();
                return "nieuw bestand met standaardwaarden: " + p;
            }
            WAARDEN.clear();
            String sectie = null;
            int n = 0;
            for (String regel : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                String r = regel.strip();
                int h = r.indexOf('#');
                if (h >= 0) {
                    r = r.substring(0, h).strip();
                }
                if (r.isEmpty()) {
                    continue;
                }
                if (r.startsWith("[") && r.endsWith("]")) {
                    sectie = r.substring(1, r.length() - 1).strip().replace("\"", "");
                    continue;
                }
                int is = r.indexOf('=');
                if (sectie == null || is < 0) {
                    continue;
                }
                String sl = r.substring(0, is).strip();
                try {
                    double v = Double.parseDouble(r.substring(is + 1).strip());
                    if (secties().contains(sectie) && sleutels(sectie).contains(sl)) {
                        WAARDEN.computeIfAbsent(sectie, x -> new LinkedHashMap<>()).put(sl, v);
                        n++;
                    }
                } catch (NumberFormatException e) {
                    LogUtils.getLogger().warn("Vadsrijk balans: '{}' in [{}] is geen getal", regel, sectie);
                }
            }
            String migratie = migreer();   // 1101-balans (+ 1102: versie 3)
            pasToe();
            gelezen = Files.getLastModifiedTime(p).toMillis();
            if (migratie != null) {
                schrijf();
                LogUtils.getLogger().info("Vadsrijk balans: {}", migratie);
                return n + " waarden gelezen uit " + p + "; " + migratie;
            }
            return n + " waarden gelezen uit " + p;
        } catch (IOException e) {
            LogUtils.getLogger().warn("Vadsrijk balans: could not read {}", p, e);
            return "kon " + p + " niet lezen: " + e.getMessage();
        }
    }

    /**
     * 1101-balans: bring {@code [mobs]} of an older file to the current defaults (see {@link #MOBS_VERSIE}); only values still at the
     * old default move. Null = nothing to do. Works on WAARDEN only (the caller writes the file).
     */
    @Nullable
    static String migreer() {
        Map<String, Double> m = WAARDEN.computeIfAbsent(MOBS, x -> new LinkedHashMap<>());
        int versie = (int) Math.round(m.getOrDefault("versie", 1.0));
        if (versie >= MOBS_VERSIE) {
            return null;
        }
        List<String> l = new ArrayList<>();
        if (versie < 2) {   // 1.10.0 -> 1.10.1
            Double schade = m.get("schade");
            if (schade == null || Math.abs(schade - nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_OUD) < 1e-9) {
                m.put("schade", nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_V2);
                l.add("[mobs] schade " + (schade == null ? "-" : schade) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_V2);
            } else {
                l.add("[mobs] schade " + schade + " blijft (met de hand gezet)");
            }
            if (!m.containsKey("leven")) {
                m.put("leven", nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_V2);
                l.add("[mobs] leven -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_V2);
            }
        }
        if (versie < 3) {   // 1102-balans: 1.10.1 -> 1.10.2 (mobs x1.2 damage, x1.25 HP; bosses via the new [bazen])
            Double schade = m.get("schade");
            if (schade == null || Math.abs(schade - nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_V2) < 1e-9) {
                m.put("schade", nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_STANDAARD);
                l.add("[mobs] schade " + (schade == null ? "-" : schade) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_SCHADE_STANDAARD);
            } else {
                l.add("[mobs] schade " + schade + " blijft (met de hand gezet)");
            }
            Double leven = m.get("leven");
            if (leven == null || Math.abs(leven - nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_V2) < 1e-9) {
                m.put("leven", nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_STANDAARD);
                l.add("[mobs] leven " + (leven == null ? "-" : leven) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.MOB_LEVEN_STANDAARD);
            } else {
                l.add("[mobs] leven " + leven + " blijft (met de hand gezet)");
            }
            Map<String, Double> bz = WAARDEN.computeIfAbsent(BAZEN, x -> new LinkedHashMap<>());
            bz.putIfAbsent("leven", nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V3);   // (1.10.3: then versie 4 takes it to 1.9, versie 5 to 3.4)
            bz.putIfAbsent("schade", nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_SCHADE_V5);   // (versie 6 takes it to 1.4)
            l.add("[bazen] leven=" + bz.get("leven") + " schade=" + bz.get("schade"));
        }
        if (versie < 4) {   // 1.10.3: bosses +50 % HP ([bazen] leven 1.25 -> 1.9), only when still at the 1.10.2 default
            Map<String, Double> bz = WAARDEN.computeIfAbsent(BAZEN, x -> new LinkedHashMap<>());
            Double leven = bz.get("leven");
            if (leven == null || Math.abs(leven - nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V3) < 1e-9) {
                bz.put("leven", nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V4);
                l.add("[bazen] leven " + (leven == null ? "-" : leven) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V4);
            } else {
                l.add("[bazen] leven " + leven + " blijft (met de hand gezet)");
            }
        }
        if (versie < 5) {   // 1.10.3 schade-audit: [bazen] leven 1.9 -> 3.4, only when still at the versie-4 default
            Map<String, Double> bz = WAARDEN.computeIfAbsent(BAZEN, x -> new LinkedHashMap<>());
            Double leven = bz.get("leven");
            if (leven == null || Math.abs(leven - nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V4) < 1e-9) {
                bz.put("leven", nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V5);
                l.add("[bazen] leven " + (leven == null ? "-" : leven) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V5);
            } else {
                l.add("[bazen] leven " + leven + " blijft (met de hand gezet)");
            }
        }
        if (versie < 6) {   // 1.10.18: [bazen] leven 3.4 -> 3.74, schade 1.2 -> 1.4, each only when still at the versie-5 default
            Map<String, Double> bz = WAARDEN.computeIfAbsent(BAZEN, x -> new LinkedHashMap<>());
            Double leven = bz.get("leven"), schade = bz.get("schade");
            if (leven == null || Math.abs(leven - nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_V5) < 1e-9) {
                bz.put("leven", nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_STANDAARD);
                l.add("[bazen] leven " + (leven == null ? "-" : leven) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_LEVEN_STANDAARD);
            } else {
                l.add("[bazen] leven " + leven + " blijft (met de hand gezet)");
            }
            if (schade == null || Math.abs(schade - nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_SCHADE_V5) < 1e-9) {
                bz.put("schade", nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_SCHADE_STANDAARD);
                l.add("[bazen] schade " + (schade == null ? "-" : schade) + " -> " + nl.juiced.guhs.feature.vadsrijk.kern.Balans.BAZEN_SCHADE_STANDAARD);
            } else {
                l.add("[bazen] schade " + schade + " blijft (met de hand gezet)");
            }
        }
        if (versie < 7) {   // balans-bazen: only new keys (they start at their defaults); the rewrite puts them in the file
            l.add("[bazen] leven_vanaf_zone4=" + get(BAZEN, "leven_vanaf_zone4") + " enrage_vanaf_zone4=" + get(BAZEN, "enrage_vanaf_zone4")
                    + ", [gevecht] ster_schade=" + get(GEVECHT, "ster_schade"));
        }
        if (versie < 8) {   // 1.11.1: only a new key
            l.add("[mobs] leven_hoog=" + get(MOBS, "leven_hoog"));
        }
        m.put("versie", (double) MOBS_VERSIE);
        return "migratie [mobs] versie " + versie + " -> " + MOBS_VERSIE + ": " + String.join(", ", l);
    }

    /** Tests: take these raw [mobs] values as if read from an old file (nothing else), migrate, apply; returns the report. */
    @Nullable
    public static synchronized String testMigreer(Map<String, Double> mobs) {
        WAARDEN.clear();
        WAARDEN.put(MOBS, new LinkedHashMap<>(mobs));
        String r = migreer();
        pasToe();
        return r;
    }

    private static void schrijf() {
        if (zonderBestand) {
            return;
        }
        StringBuilder b = new StringBuilder();
        b.append("# Guhs Het Vadsrijk: balans per klasse. Live aanpassen: /guhs vadsrijk balans <klasse> <sleutel> <waarde>\n");
        b.append("# (of dit bestand bewerken: binnen 5 seconden opnieuw gelezen; /guhs vadsrijk balans herlaad kan ook).\n");
        b.append("# schade/skillschade/vads/verdediging/cooldowns/energie zijn vermenigvuldigers (1.0 = normaal).\n");
        b.append("# melee_reductie = minder schade (0.20 = 20 %) zolang deze klasse actief is met een melee-wapen.\n");
        b.append("# vads_per_klasselevel = extra max Vads per klasseniveau boven 1.\n");
        b.append("# [mobs] schade = vermenigvuldiger op de klappen van gewone wezens en elites (geen bazen); 2.028 = +102,8 %.\n");
        b.append("# [mobs] leven = vermenigvuldiger op de max Vads van gewone wezens en elites (geen bazen); 1.75 = +75 %.\n");
        b.append("# [mobs] leven_hoog = extra max Vads van wezens en elites in zone 3-7 per level boven 30 (0.03 = +3 % per level; geen bazen).\n");   // 1.11.1
        b.append("# [mobs] versie = niet aanpassen (de mod zet hiermee oude standaardwaarden om bij een update).\n");
        b.append("# [bazen] leven = vermenigvuldiger op de max Vads van alle bazen en baas-hulpjes (kerker-, zone- en raidbazen); 3.4 = +240 %.\n");   // 1102-balans
        b.append("# [bazen] schade = vermenigvuldiger op de eindschade van bazen (na Verdediging); 1.2 = +20 %. Hulpjes slaan via [mobs] schade.\n");
        b.append("# [bazen] leven_vanaf_zone4 = extra vermenigvuldiger (bovenop leven) op de max Vads van alle bazen vanaf zone 4 (zone-, kerker-,\n");   // balans-bazen
        b.append("# grot- en raidbazen; geen hulpjes); 5.0 = x5. enrage_vanaf_zone4 = hun enrage-/woedetijd x dit getal (2.0 = twee keer zo laat).\n");
        b.append("# [gevecht] = hoeveel van gestapelde aanvalsstats van spelers meetelt: hoofd_rendement = deel van Kracht/Behendigheid/\n");   // 1.10.3 schade-audit
        b.append("# Wijsheid BOVEN het balansmodel (14 + 3,2 x klasselevel); *_rendement = deel van Kritiekschade/Elementschade/\n");
        b.append("# Aanvalssnelheid BOVEN de eigen basis van je klasse (0.4 = 40 %; 1.0 = alles telt); kritiek_max = maximale Kritiek %.\n");
        b.append("# ster_schade = extra wapenschade van een +10 wapen bij de smid (0.25 = x1,25; was x1,55); lagere sterren naar verhouding.\n");   // balans-bazen
        b.append("# [rijdieren] snelheid/sprong = vermenigvuldigers op alle rijdieren; groei_snelheid = extra snelheid per rijdierlevel\n");
        b.append("# (0.015 = +1,5 %), groei_sprong = extra sprongkracht per rijdierlevel (0.01 = ongeveer +0,07 blok).\n");
        b.append("# [items] = itemisatie 2.0: budget_* = vermenigvuldiger op alles wat een stuk in dat vak geeft; pity, Vertrouwd,\n");   // T-ITEMS
        b.append("# doorgroeien, overvadsen en de maxima van de nieuwe stats. Uitleg: NOTITIES_T_ITEMS.md.\n");
        b.append("# [tapijt] = het gevoel van het vliegend tapijt (vaart, uitglijden, drift, zweefhoogte...); uitleg per getal in\n");   // U-TAPIJT
        b.append("# tapijt/TapijtBalans.java. Live: /guhs vadsrijk tapijt tune <sleutel> <waarde>.\n");
        b.append("# [opslag] = gekochte opslag-uitbreidingen: max_koopbaar = hoeveel per opslag te koop zijn (rest = Binnenkort!),\n");   // U-OPSLAGVIP
        b.append("# prijs van de n-de (n = 0, 1, ...) = <knapzak|bank>_basis x <knapzak|bank>_factor^n brons.\n");
        for (String s : secties()) {
            b.append('\n').append('[').append(s).append("]\n");
            for (String k : sleutels(s)) {
                b.append(k).append(" = ").append(String.format(Locale.ROOT, "%s", get(s, k))).append('\n');
            }
        }
        Path p = pad();
        try {
            Files.createDirectories(p.getParent());
            Files.writeString(p, b.toString(), StandardCharsets.UTF_8);
            gelezen = Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            LogUtils.getLogger().warn("Vadsrijk balans: could not write {}", p, e);
        }
    }

    /** Every 5 s: re-read the file when it changed on disk. */
    static void tick() {
        if (zonderBestand || ++tik % 100 != 0) {
            return;
        }
        try {
            Path p = pad();
            if (Files.exists(p) && Files.getLastModifiedTime(p).toMillis() != gelezen) {
                LogUtils.getLogger().info("Vadsrijk balans: {}", laad());
            }
        } catch (IOException e) {
            // ignore: next time
        }
    }

    /** All values, one line per section. */
    public static synchronized List<String> toon() {
        List<String> l = new ArrayList<>();
        for (String s : secties()) {
            StringBuilder b = new StringBuilder("[" + s + "] ");
            for (String k : sleutels(s)) {
                b.append(k).append('=').append(String.format(Locale.ROOT, "%.2f", get(s, k))).append(' ');
            }
            l.add(b.toString().strip());
        }
        return l;
    }

    // ---- the hooks --------------------------------------------------------------------------------------------------------

    static boolean basisaanval(@Nullable String skill) {
        return skill == null || skill.startsWith("basis") || skill.equals("kettingbolt");
    }

    /** Is the weapon you hold now (and may use) a melee weapon? */
    static boolean melee(ServerPlayer p) {
        Uitrusting u = Spelers.wapen(p);
        return u != null && Aanvalstempo.schadeSoort(u.basisType()) == Schade.Soort.MELEE;
    }

    /** The damage factor on a hit (attacker's class multipliers, defender's melee reduction). Pure for the tests. */
    public static double klapFactor(@Nullable String bronKlasse, @Nullable String skill, @Nullable String doelKlasse, boolean doelMelee) {
        double f = 1;
        if (bronKlasse != null) {
            f *= get(bronKlasse, "schade");
            if (!basisaanval(skill)) {
                f *= get(bronKlasse, "skillschade");
            }
        }
        if (doelKlasse != null && doelMelee) {
            f *= 1 - Math.max(0, Math.min(0.9, get(doelKlasse, "melee_reductie")));
        }
        return f;
    }

    static void installeer() {
        pasToe();
        Spelers.STATS_NA.add(KlasseBalans::stats);
        Schade.VOOR_KLAP.add((k, n) -> {
            String bron = k.bron() instanceof ServerPlayer bp ? Spelers.klasse(bp).id() : null;
            String doel = null;
            boolean melee = false;
            if (k.doel() instanceof ServerPlayer dp && k.soort() != Schade.Soort.WAAR) {
                doel = Spelers.klasse(dp).id();
                melee = melee(dp);
            }
            return bron == null && doel == null ? n : n * klapFactor(bron, k.skillId(), doel, melee);
        });
        Vaardigheden.COOLDOWN_MOD.add((p, v) -> {
            double f = get(Spelers.klasse(p).id(), "cooldowns");
            return f == 1 ? null : (float) f;
        });
        Vaardigheden.ENERGIE_MOD.add((p, v) -> {
            double f = get(Spelers.klasse(p).id(), "energie");
            return f == 1 ? null : (float) f;
        });
    }

    /** Vads per class level, then the vads/verdediging multipliers of the active class. */
    static void stats(ServerPlayer p, Stats s) {
        String k = Spelers.klasse(p).id();
        double perLv = get(k, "vads_per_klasselevel");
        if (perLv != 0) {
            s.plus(Stat.VADS, perLv * (Spelers.level(p, k) - 1));
        }
        double v = get(k, "vads"), d = get(k, "verdediging");
        if (v != 1) {
            s.zet(Stat.VADS, s.get(Stat.VADS) * v);
        }
        if (d != 1) {
            s.zet(Stat.VERDEDIGING, s.get(Stat.VERDEDIGING) * d);
        }
    }
}
