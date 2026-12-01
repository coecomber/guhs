package nl.juiced.guhs.feature.vadsrijk.zone8.wereld;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;

/**
 * Every position of zone 8 "Het Ridderrijk" (tiles tx 71..90, tz -13..1; local = world). The ids are FINAL (guhs_vw_tools/Z8_IDS.md),
 * the story uses the same ids. The COORDINATES are PROVISIONAL (z8-contract: from the renders, not snapped, y guessed) until the
 * wereld slice's generator (tools/vadsrijk/zone8/poi8.py) writes this file from the real map; nobody else edits it. Look spots up by
 * id ({@link #plek}), never copy a number. The zone's border is only {@code VadsrijkZones.zoneVan(x, y, z) == Zone.Z8}.
 */
public final class Z8WereldPlekken {
    /** True once poi8.py wrote this file from the real map. */
    public static final boolean GEBOUWD = false;
    public static final int MIN_LEVEL = 74, MAX_LEVEL = 82;

    /** An area: box (x/z), biome id ("vadsrijk_" + biome), advised level band, town (safe)? First match wins; the last one is the zone. */
    public record Gebied(String id, int x1, int z1, int x2, int z2, String biome, int minLevel, int maxLevel, boolean stad) {
        public boolean bevat(double x, double z) {
            return x >= x1 && x < x2 + 1 && z >= z1 && z < z2 + 1;
        }

        public String naamKey() {
            return "vadsrijk.kern.gebied." + id;
        }
    }

    /** (x from 4672: the end of the Saffraanweg, playable while the zone is closed, stays nameless until the world is built.) */
    public static final List<Gebied> GEBIEDEN = List.of(
            new Gebied("z8_hertenburcht", 4672, -690, 4830, -510, "ridderrijk_hert", 74, 76, true),
            new Gebied("z8_zwanenburcht", 5470, -765, 5655, -560, "ridderrijk_zwaan", 74, 76, true),
            new Gebied("z8_berenburcht", 4745, -172, 4950, 62, "ridderrijk_beer", 74, 76, true),
            new Gebied("z8_dassenburcht", 5575, -345, 5725, -195, "ridderrijk_das", 74, 76, true),
            new Gebied("z8_toernooiveld", 5045, -500, 5300, -286, "ridderrijk_veld", 74, 76, true),
            new Gebied("z8_driesprong", 5135, -285, 5250, -205, "ridderrijk_veld", 74, 76, true),
            new Gebied("z8_kroonheuvel", 5270, -350, 5400, -255, "ridderrijk_kroonheuvel", 78, 80, false),
            new Gebied("z8_jachtbos", 5255, -145, 5430, -60, "ridderrijk_jachtbos", 78, 80, false),
            new Gebied("z8_hertenbos", 4672, -832, 4990, -420, "ridderrijk_hertenbos", 74, 76, false),
            new Gebied("z8_dassenland", 5440, -558, 5823, -60, "ridderrijk_dassenland", 80, 82, false),
            new Gebied("z8_kust", 4672, -59, 5823, 127, "ridderrijk_kust", 76, 78, false),
            new Gebied("z8_velden", 4830, -419, 5460, -60, "ridderrijk_velden", 76, 78, false),
            new Gebied("z8_rijk", 4672, -832, 5823, 127, "ridderrijk", 74, 82, false));

    public static final Map<String, BlockPos> ALLE = Map.ofEntries(
            Map.entry("z8_akker_1", new BlockPos(5047, 70, -277)),
            Map.entry("z8_akker_2", new BlockPos(4958, 70, -298)),
            Map.entry("z8_akker_3", new BlockPos(5089, 70, -176)),
            Map.entry("z8_akker_4", new BlockPos(5018, 70, -176)),
            Map.entry("z8_akker_5", new BlockPos(5295, 70, -216)),
            Map.entry("z8_akker_6", new BlockPos(5286, 70, -160)),
            Map.entry("z8_akker_7", new BlockPos(4923, 70, -344)),
            Map.entry("z8_akker_8", new BlockPos(5434, 70, -480)),
            Map.entry("z8_akkers", new BlockPos(4960, 70, -290)),
            Map.entry("z8_atelier", new BlockPos(5204, 68, -240)),
            Map.entry("z8_bakker", new BlockPos(5184, 68, -236)),
            Map.entry("z8_bank", new BlockPos(5176, 68, -244)),
            Map.entry("z8_bastion_o", new BlockPos(4910, 80, 34)),
            Map.entry("z8_bastion_w", new BlockPos(4790, 80, 34)),
            Map.entry("z8_beer", new BlockPos(4850, 104, -104)),
            Map.entry("z8_beer_poort", new BlockPos(4852, 104, -158)),
            Map.entry("z8_beer_zaal", new BlockPos(4850, 106, -108)),
            Map.entry("z8_beker", new BlockPos(5180, 75, -388)),
            Map.entry("z8_brie_tafel", new BlockPos(5186, 64, -428)),
            Map.entry("z8_das", new BlockPos(5650, 76, -270)),
            Map.entry("z8_das_achter", new BlockPos(5704, 76, -270)),
            Map.entry("z8_das_arena", new BlockPos(5225, 64, -368)),
            Map.entry("z8_das_poort", new BlockPos(5610, 76, -270)),
            Map.entry("z8_das_thee", new BlockPos(5646, 84, -264)),
            Map.entry("z8_das_tuin", new BlockPos(5612, 76, -250)),
            Map.entry("z8_das_was", new BlockPos(5690, 76, -240)),
            Map.entry("z8_driesprong", new BlockPos(5190, 68, -248)),
            Map.entry("z8_finish", new BlockPos(5338, 71, -419)),
            Map.entry("z8_grensheuvel", new BlockPos(5722, 76, -556)),
            Map.entry("z8_hals", new BlockPos(5560, 118, -610)),
            Map.entry("z8_haven", new BlockPos(4850, 65, -12)),
            Map.entry("z8_herberg", new BlockPos(5200, 68, -256)),
            Map.entry("z8_hert", new BlockPos(4740, 88, -600)),
            Map.entry("z8_hert_poort", new BlockPos(4799, 80, -559)),
            Map.entry("z8_hert_poort_west", new BlockPos(4668, 80, -598)),
            Map.entry("z8_hert_schietvloer", new BlockPos(4722, 120, -616)),
            Map.entry("z8_hert_top", new BlockPos(4764, 165, -628)),
            Map.entry("z8_hert_zaal", new BlockPos(4716, 150, -630)),
            Map.entry("z8_jachtbos", new BlockPos(5325, 70, -128)),
            Map.entry("z8_jachtbos_mand", new BlockPos(5352, 70, -104)),
            Map.entry("z8_kampvuur_beer", new BlockPos(4858, 104, -150)),
            Map.entry("z8_kampvuur_driesprong", new BlockPos(5194, 68, -244)),
            Map.entry("z8_kampvuur_grensheuvel", new BlockPos(5716, 76, -550)),
            Map.entry("z8_kampvuur_hert", new BlockPos(4792, 80, -566)),
            Map.entry("z8_kampvuur_zwaan", new BlockPos(5500, 66, -526)),
            Map.entry("z8_katrol_1", new BlockPos(4812, 66, -40)),
            Map.entry("z8_katrol_2", new BlockPos(4816, 80, -62)),
            Map.entry("z8_katrol_3", new BlockPos(4820, 92, -86)),
            Map.entry("z8_kettingbrug", new BlockPos(4850, 78, 34)),
            Map.entry("z8_keuken", new BlockPos(4830, 80, -70)),
            Map.entry("z8_kroonruine", new BlockPos(5330, 68, -283)),
            Map.entry("z8_kroonruine_luik", new BlockPos(5330, 68, -300)),
            Map.entry("z8_lange_baan", new BlockPos(4764, 165, -624)),
            Map.entry("z8_lange_baan_eind", new BlockPos(5090, 76, -470)),
            Map.entry("z8_lijst", new BlockPos(5114, 64, -351)),
            Map.entry("z8_lijstbaan_o", new BlockPos(5158, 64, -351)),
            Map.entry("z8_lijstbaan_w", new BlockPos(5070, 64, -351)),
            Map.entry("z8_lintjeskraam", new BlockPos(5164, 75, -470)),
            Map.entry("z8_markt", new BlockPos(5190, 68, -240)),
            Map.entry("z8_modder_1", new BlockPos(5450, 66, -350)),
            Map.entry("z8_modder_2", new BlockPos(5310, 70, -140)),
            Map.entry("z8_modder_3", new BlockPos(5712, 76, -270)),
            Map.entry("z8_mol_boven", new BlockPos(5114, 64, -351)),
            Map.entry("z8_mol_deur", new BlockPos(5035, 68, -505)),
            Map.entry("z8_mol_gang", new BlockPos(5035, 52, -490)),
            Map.entry("z8_mol_heuvel", new BlockPos(5035, 73, -500)),
            Map.entry("z8_mol_kalender", new BlockPos(5041, 59, -546)),
            Map.entry("z8_mol_kijkbuis", new BlockPos(5035, 60, -535)),
            Map.entry("z8_mol_stamp_1", new BlockPos(5060, 72, -490)),
            Map.entry("z8_mol_stamp_2", new BlockPos(5082, 72, -470)),
            Map.entry("z8_mol_stamp_3", new BlockPos(5100, 72, -450)),
            Map.entry("z8_mol_zaal", new BlockPos(5035, 59, -540)),
            Map.entry("z8_nl_schildknaap", new BlockPos(4490, 67, -670)),
            Map.entry("z8_nl_tapijtrust", new BlockPos(4420, 68, -697)),
            Map.entry("z8_opstelplaats", new BlockPos(5596, 70, -290)),
            Map.entry("z8_parade", new BlockPos(5225, 64, -442)),
            Map.entry("z8_pension", new BlockPos(5330, 74, -760)),
            Map.entry("z8_pension_kamer3", new BlockPos(5338, 74, -766)),
            Map.entry("z8_poortboog", new BlockPos(4575, 70, -642)),
            Map.entry("z8_post", new BlockPos(5180, 68, -256)),
            Map.entry("z8_post_boomhut", new BlockPos(4770, 74, -398)),
            Map.entry("z8_post_boomhut_top", new BlockPos(4770, 108, -402)),
            Map.entry("z8_post_boot", new BlockPos(5752, 64, -662)),
            Map.entry("z8_post_honing", new BlockPos(4965, 76, -254)),
            Map.entry("z8_post_kapel", new BlockPos(4896, 72, -668)),
            Map.entry("z8_post_schildwacht", new BlockPos(5606, 70, -456)),
            Map.entry("z8_post_thee", new BlockPos(5366, 64, -676)),
            Map.entry("z8_post_tol", new BlockPos(5474, 67, -326)),
            Map.entry("z8_post_wacht", new BlockPos(5046, 89, -54)),
            Map.entry("z8_raam_babbel", new BlockPos(5196, 68, -232)),
            Map.entry("z8_reus", new BlockPos(5140, 84, -770)),
            Map.entry("z8_rij_van_eer", new BlockPos(5180, 75, -470)),
            Map.entry("z8_riviermond", new BlockPos(5374, 63, -66)),
            Map.entry("z8_ronde_tafel", new BlockPos(5330, 30, -300)),
            Map.entry("z8_schietbaan", new BlockPos(5135, 64, -442)),
            Map.entry("z8_schietbaan_1", new BlockPos(5123, 64, -430)),
            Map.entry("z8_schietbaan_2", new BlockPos(5129, 64, -430)),
            Map.entry("z8_schietbaan_3", new BlockPos(5135, 64, -430)),
            Map.entry("z8_schietbaan_4", new BlockPos(5141, 64, -430)),
            Map.entry("z8_schietbaan_5", new BlockPos(5147, 64, -430)),
            Map.entry("z8_schrijftafel", new BlockPos(5566, 72, -676)),
            Map.entry("z8_scorebord", new BlockPos(5180, 64, -426)),
            Map.entry("z8_smidse", new BlockPos(5172, 68, -238)),
            Map.entry("z8_stal", new BlockPos(5212, 68, -250)),
            Map.entry("z8_steiger", new BlockPos(5514, 64, -576)),
            Map.entry("z8_stilleboom", new BlockPos(4790, 80, -545)),
            Map.entry("z8_strand", new BlockPos(5180, 64, 40)),
            Map.entry("z8_taart_midden", new BlockPos(5180, 64, -405)),
            Map.entry("z8_tent_beer", new BlockPos(5140, 75, -380)),
            Map.entry("z8_tent_das", new BlockPos(5204, 75, -384)),
            Map.entry("z8_tent_hert", new BlockPos(5156, 75, -426)),
            Map.entry("z8_tent_zwaan", new BlockPos(5204, 75, -426)),
            Map.entry("z8_terugportaal", new BlockPos(5190, 68, -226)),
            Map.entry("z8_tolbrug", new BlockPos(5438, 70, -342)),
            Map.entry("z8_tribune_beer", new BlockPos(5114, 74, -300)),
            Map.entry("z8_tribune_das", new BlockPos(5225, 72, -332)),
            Map.entry("z8_tribune_hert", new BlockPos(5135, 72, -478)),
            Map.entry("z8_tribune_zwaan", new BlockPos(5225, 72, -478)),
            Map.entry("z8_tuin_1", new BlockPos(5490, 64, -640)),
            Map.entry("z8_tuin_2", new BlockPos(5510, 64, -770)),
            Map.entry("z8_tuin_3", new BlockPos(5640, 64, -740)),
            Map.entry("z8_tuin_4", new BlockPos(5650, 64, -620)),
            Map.entry("z8_vaandel_beer_1", new BlockPos(4848, 108, -156)),
            Map.entry("z8_vaandel_hert_1", new BlockPos(4796, 84, -562)),
            Map.entry("z8_vaandel_zwaan_1", new BlockPos(5524, 70, -574)),
            Map.entry("z8_valkenklif", new BlockPos(5424, 82, -780)),
            Map.entry("z8_valkplatform", new BlockPos(5135, 72, -470)),
            Map.entry("z8_veld", new BlockPos(5180, 75, -455)),
            Map.entry("z8_vijfde_vaandel", new BlockPos(5176, 75, -470)),
            Map.entry("z8_vliegbaan_1", new BlockPos(4764, 150, -628)),
            Map.entry("z8_vliegbaan_2", new BlockPos(4726, 110, -596)),
            Map.entry("z8_vliegbaan_3", new BlockPos(4756, 110, -584)),
            Map.entry("z8_vuurtoren", new BlockPos(4850, 66, -14)),
            Map.entry("z8_vuurtoren_top", new BlockPos(4850, 110, -14)),
            Map.entry("z8_weegschaal", new BlockPos(4577, 70, -640)),
            Map.entry("z8_zeephelling", new BlockPos(5180, 70, -537)),
            Map.entry("z8_zeepkist_start", new BlockPos(5192, 113, -550)),
            Map.entry("z8_zwaan", new BlockPos(5560, 68, -670)),
            Map.entry("z8_zwaan_bad", new BlockPos(5552, 72, -690)),
            Map.entry("z8_zwaan_brug", new BlockPos(5521, 66, -570)),
            Map.entry("z8_zwaan_oever", new BlockPos(5508, 66, -532)),
            Map.entry("z8_zwaan_rond", new BlockPos(5560, 64, -770)),
            Map.entry("z8_zwaan_staart", new BlockPos(5560, 66, -752)),
            Map.entry("z8_zwaan_zaal", new BlockPos(5560, 72, -680)),
            Map.entry("z8_zwaard", new BlockPos(5060, 75, -650)),
            Map.entry("z8_zwaard_rij", new BlockPos(5064, 75, -656)));

    /** The arrival spot (travel map, logging in again, /tp). */
    public static final BlockPos DRIESPRONG = ALLE.get("z8_driesprong");

    private Z8WereldPlekken() {
    }

    @Nullable
    public static BlockPos plek(@Nullable String id) {
        return id == null ? null : ALLE.get(id);
    }

    /** The area at x/z (first match), or null outside the boxes. */
    @Nullable
    public static Gebied gebied(double x, double z) {
        for (Gebied g : GEBIEDEN) {
            if (g.bevat(x, z)) {
                return g;
            }
        }
        return null;
    }
}
