package nl.juiced.guhs.feature.guhscape.mob.model;

import java.util.Map;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;

/**
 * Guhscape golf 4: the loot of gevechtsdata.json is a description ("botten", "rauw rundvlees", kans "altijd" / "1/8"); this turns it
 * into a drop of the monster framework. Items that already exist keep their id; the others get the id they will probably have
 * ({@code guhs:gs_<description>}) with a vanilla stand-in until an owner makes them (the framework drops the stand-in then).
 */
final class GsModelLoot {
    /** description -> item id, vanilla stand-in, min, max */
    private record Soort(String id, String reserve, int min, int max) {
    }

    private static final Map<String, Soort> SOORTEN = Map.ofEntries(
            Map.entry("botten", new Soort("guhs:gs_botten", "minecraft:bone", 1, 1)),
            Map.entry("grote botten", new Soort("guhs:gs_grote_botten", "minecraft:bone", 1, 1)),
            Map.entry("drakenbotten", new Soort("guhs:gs_drakenbotten", "minecraft:bone", 1, 1)),
            Map.entry("munten", new Soort("guhs:gs_munten", "minecraft:gold_nugget", 3, 18)),
            Map.entry("rauwe kip", new Soort("guhs:gs_rauwe_kip", "minecraft:chicken", 1, 1)),
            Map.entry("veren", new Soort("guhs:gs_veer", "minecraft:feather", 5, 15)),
            Map.entry("rauw rundvlees", new Soort("guhs:gs_rauw_vlees", "minecraft:beef", 1, 1)),
            Map.entry("rauw berenvlees", new Soort("guhs:gs_rauw_berenvlees", "minecraft:beef", 1, 1)),
            Map.entry("rauw zwijnenvlees", new Soort("guhs:gs_rauw_zwijnenvlees", "minecraft:porkchop", 1, 1)),
            Map.entry("rauw rattenvlees", new Soort("guhs:gs_rauw_rattenvlees", "minecraft:rabbit", 1, 1)),
            Map.entry("koeienhuid", new Soort("guhs:gs_koeienhuid", "minecraft:leather", 1, 1)),
            Map.entry("berenvacht", new Soort("guhs:gs_berenvacht", "minecraft:leather", 1, 1)),
            Map.entry("buffelhuid", new Soort("guhs:gs_buffelhuid", "minecraft:leather", 1, 1)),
            Map.entry("krokodillenleer", new Soort("guhs:gs_krokodillenleer", "minecraft:leather", 1, 1)),
            Map.entry("groen drakenleer", new Soort("guhs:gs_groen_drakenleer", "minecraft:leather", 1, 1)),
            Map.entry("wolvenvacht", new Soort("guhs:gs_wolvenvacht", "minecraft:leather", 1, 1)),
            Map.entry("wol", new Soort("guhs:gs_wolpluk", "minecraft:white_wool", 1, 1)),
            Map.entry("mammoetwol", new Soort("guhs:gs_mammoetwol", "minecraft:white_wool", 2, 4)),
            Map.entry("banaan", new Soort("guhs:gs_banaan", "minecraft:apple", 1, 2)),
            Map.entry("bobbelslijm", new Soort("guhs:gs_bobbelslijm", "minecraft:slime_ball", 1, 2)),
            Map.entry("ijssplinter", new Soort("guhs:gs_ijssplinter", "minecraft:snowball", 1, 3)),
            Map.entry("as", new Soort("guhs:gs_as", "minecraft:gunpowder", 1, 1)),
            Map.entry("demonenas", new Soort("guhs:gs_demonenas", "minecraft:gunpowder", 1, 1)),
            Map.entry("erts", new Soort("guhs:gs_erts_ijzer", "minecraft:raw_iron", 1, 2)),
            Map.entry("steenbrokken", new Soort("guhs:gs_steenbrokken", "minecraft:cobblestone", 2, 5)),
            Map.entry("eenhoornhoorn", new Soort("guhs:gs_eenhoornhoorn", "minecraft:bone", 1, 1)),
            Map.entry("hoorn", new Soort("guhs:gs_hoorn", "minecraft:bone", 1, 1)),
            Map.entry("slagtand", new Soort("guhs:gs_slagtand", "minecraft:bone", 1, 1)),
            Map.entry("kikkerbil", new Soort("guhs:gs_kikkerbil", "minecraft:rabbit", 1, 1)),
            Map.entry("kraaltje", new Soort("guhs:gs_kraaltje", "minecraft:amethyst_shard", 1, 1)),
            Map.entry("kraaltjes", new Soort("guhs:gs_kraaltje", "minecraft:amethyst_shard", 2, 4)),
            Map.entry("lantaarnolie", new Soort("guhs:gs_lantaarnolie", "minecraft:honey_bottle", 1, 1)),
            Map.entry("reuzensleutel", new Soort("guhs:gs_reuzensleutel", "minecraft:tripwire_hook", 1, 1)),
            Map.entry("mossige sleutel", new Soort("guhs:gs_mossige_sleutel", "minecraft:tripwire_hook", 1, 1)),
            Map.entry("buidel", new Soort("guhs:gs_buidel", "minecraft:bundle", 1, 1)),
            Map.entry("speer", new Soort("guhs:gs_brons_speer", "minecraft:stick", 1, 1)),
            Map.entry("roosbloesemzaadje", new Soort("guhs:gs_zaad_roosbloesem", "minecraft:wheat_seeds", 1, 2)),
            Map.entry("blokken (roosbloesem)", new Soort("guhs:gs_roosbloesemblok", "minecraft:cherry_log", 2, 4)));

    private GsModelLoot() {
    }

    /** "altijd" -> 1, "1/8" -> 8; an unknown description: its guessed id, no stand-in. */
    @Nullable
    static GsMonsterSoort.Loot loot(String omschrijving, String kans) {
        if (omschrijving.isBlank()) {
            return null;
        }
        int k = 1;
        if (kans.contains("/")) {
            try {
                k = Math.max(1, Integer.parseInt(kans.substring(kans.indexOf('/') + 1).trim()));
            } catch (NumberFormatException e) {
                k = 1;
            }
        }
        Soort s = SOORTEN.get(omschrijving.toLowerCase(java.util.Locale.ROOT));
        if (s == null) {
            return new GsMonsterSoort.Loot("guhs:gs_" + GsModelData.slug(omschrijving), "minecraft:air", 1, 1, k);
        }
        return new GsMonsterSoort.Loot(s.id(), s.reserve(), s.min(), s.max(), k);
    }
}
