package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape combat (contract golf 3): the prayers (MECHANIEK 5.10, names SKILLS 7).
 * <ul>
 *   <li>Prayer points = the Gebed level when full; refilled at an altar or by a potion.</li>
 *   <li>Switching (a click on a prayer or the quick prayer orb) is an input: it is worked off in phase 1 of the NEXT game tick, in the
 *   order the clicks came in ({@link GsGevechtTick#invoer}).</li>
 *   <li>Drain (phase 4a, the same tick, after the inputs): {@code teller += sum of the drain of every prayer that is on AND was
 *   already on before this tick}; while {@code teller > 60 + 2 * prayer bonus}: one point off. A prayer switched on in this very
 *   tick does not drain: that is OSRS flicking. Click off + on in one tick (or on just before the hit and off after) and the prayer
 *   protects without ever costing a point.</li>
 *   <li>Protection prayers block 100 % of a monster's hits of that kind (not ONWEERBAAR); the check is at landing.</li>
 *   <li>One prayer per group: attack, strength, defence, ranged, magic, overhead; melee and ranged/magic boosts exclude each other;
 *   the combined ones exclude all five groups.</li>
 * </ul>
 */
public final class GsGebeden {
    public enum Groep { AAN, KR, VERD, BOOG, MAG, HOOFD, GEEN, COMBI }

    public enum Gebed {
        DIKKE_VACHT("dikke_vacht", 1, 1, Groep.VERD, 1, 1, 1.05, 1, 1, 1),
        KNABBELKRACHT("knabbelkracht", 4, 1, Groep.KR, 1, 1.05, 1, 1, 1, 1),
        SCHERP_SNORRETJE("scherp_snorretje", 7, 1, Groep.AAN, 1.05, 1, 1, 1, 1, 1),
        ARENDSOOGJE("arendsoogje", 8, 1, Groep.BOOG, 1, 1, 1, 1.05, 1.05, 1),
        MOMPELTJE("mompeltje", 9, 1, Groep.MAG, 1, 1, 1, 1, 1, 1.05),
        STENEN_VACHT("stenen_vacht", 10, 3, Groep.VERD, 1, 1, 1.10, 1, 1, 1),
        OERKNABBEL("oerknabbel", 13, 3, Groep.KR, 1, 1.10, 1, 1, 1, 1),
        VLUGGE_POOTJES("vlugge_pootjes", 16, 3, Groep.AAN, 1.10, 1, 1, 1, 1, 1),
        SNEL_HERSTEL("snel_herstel", 19, 1, Groep.GEEN, 1, 1, 1, 1, 1, 1),
        SNELLE_GENEZING("snelle_genezing", 22, 2, Groep.GEEN, 1, 1, 1, 1, 1, 1),
        HOU_VAST("hou_vast", 25, 2, Groep.GEEN, 1, 1, 1, 1, 1, 1),
        HAVIKSBLIK("haviksblik", 26, 3, Groep.BOOG, 1, 1, 1, 1.10, 1.10, 1),
        DIEP_GEMOMPEL("diep_gemompel", 27, 3, Groep.MAG, 1, 1, 1, 1, 1, 1.10),
        IJZEREN_VACHT("ijzeren_vacht", 28, 6, Groep.VERD, 1, 1, 1.15, 1, 1, 1),
        REUZENKNABBEL("reuzenknabbel", 31, 6, Groep.KR, 1, 1.15, 1, 1, 1, 1),
        BLIKSEMPOOTJES("bliksempootjes", 34, 6, Groep.AAN, 1.15, 1, 1, 1, 1, 1),
        SCHERM_TOVERIJ("scherm_toverij", 37, 12, Groep.HOOFD, 1, 1, 1, 1, 1, 1),
        SCHERM_PIJLEN("scherm_pijlen", 40, 12, Groep.HOOFD, 1, 1, 1, 1, 1, 1),
        SCHERM_KLAPPEN("scherm_klappen", 43, 12, Groep.HOOFD, 1, 1, 1, 1, 1, 1),
        VALKENBLIK("valkenblik", 44, 6, Groep.BOOG, 1, 1, 1, 1.15, 1.15, 1),
        OEROUD_GEMOMPEL("oeroud_gemompel", 45, 6, Groep.MAG, 1, 1, 1, 1, 1, 1.15),
        LAATSTE_PRUTTEL("laatste_pruttel", 46, 3, Groep.HOOFD, 1, 1, 1, 1, 1, 1),
        OPKIKKER("opkikker", 49, 6, Groep.HOOFD, 1, 1, 1, 1, 1, 1),
        RIDDERHART("ridderhart", 60, 24, Groep.COMBI, 1.15, 1.18, 1.20, 1, 1, 1),
        VADSHEILIGHEID("vadsheiligheid", 70, 24, Groep.COMBI, 1.20, 1.23, 1.25, 1, 1, 1),
        SCHERPSCHUTTERSHART("scherpschuttershart", 74, 24, Groep.COMBI, 1, 1, 1.25, 1.20, 1.23, 1),
        WIJSHEID_HERTOG("wijsheid_hertog", 77, 24, Groep.COMBI, 1, 1, 1.25, 1, 1, 1.25);

        public static final int AANTAL = values().length;
        public final String id;
        public final int level, drain;
        public final Groep groep;
        public final double aan, kr, verd, boogA, boogK, mag;

        Gebed(String id, int level, int drain, Groep groep, double aan, double kr, double verd, double boogA, double boogK, double mag) {
            this.id = id;
            this.level = level;
            this.drain = drain;
            this.groep = groep;
            this.aan = aan;
            this.kr = kr;
            this.verd = verd;
            this.boogA = boogA;
            this.boogK = boogK;
            this.mag = mag;
        }

        public long bit() {
            return 1L << ordinal();
        }

        public Component naam() {
            return Component.translatable("gui.guhs.guhscape.gevecht.gebed." + id);
        }

        public static Gebed van(int i) {
            return i >= 0 && i < AANTAL ? values()[i] : null;
        }
    }

    private GsGebeden() {
    }

    /** Do these two exclude each other? */
    public static boolean botst(Gebed a, Gebed b) {
        if (a == b || a.groep == Groep.GEEN || b.groep == Groep.GEEN) {
            return false;
        }
        if (a.groep == b.groep) {
            return true;
        }
        if (a.groep == Groep.HOOFD || b.groep == Groep.HOOFD) {
            return false;
        }
        if (a.groep == Groep.COMBI || b.groep == Groep.COMBI) {
            return true;
        }
        boolean aMelee = a.groep == Groep.AAN || a.groep == Groep.KR, bMelee = b.groep == Groep.AAN || b.groep == Groep.KR;
        boolean aAfst = a.groep == Groep.BOOG || a.groep == Groep.MAG, bAfst = b.groep == Groep.BOOG || b.groep == Groep.MAG;
        return (aMelee && bAfst) || (aAfst && bMelee) || (aAfst && bAfst);
    }

    // ---- reading --------------------------------------------------------------------------------------------------------------

    public static int max(ServerPlayer p) {
        return GsSkills.level(p, GsSkill.GEBED);
    }

    public static int punten(ServerPlayer p) {
        GsGevechtData d = GsGevechtData.van(p);
        return d.gebedPunten < 0 ? max(p) : Math.min(d.gebedPunten, max(p));
    }

    public static boolean actief(ServerPlayer p, Gebed g) {
        return GsGevechtData.van(p).gebedAan(g.ordinal());
    }

    /** Contract: does an active protection prayer block monster hits of this kind? */
    public static boolean beschermt(ServerPlayer p, GsAanvalType type) {
        return switch (type) {
            case MAGIE -> actief(p, Gebed.SCHERM_TOVERIJ);
            case BOOG -> actief(p, Gebed.SCHERM_PIJLEN);
            case STEEK, HAK, PLET -> actief(p, Gebed.SCHERM_KLAPPEN);
            case ONWEERBAAR -> false;
        };
    }

    /** The factor of the active prayers for: 0 aanval, 1 kracht, 2 verdediging, 3 boog accuracy, 4 boog damage, 5 magie. */
    public static double factor(ServerPlayer p, int soort) {
        long a = GsGevechtData.van(p).actief;
        double f = 1.0;
        for (Gebed g : Gebed.values()) {
            if ((a & g.bit()) != 0) {
                double x = switch (soort) {
                    case 0 -> g.aan;
                    case 1 -> g.kr;
                    case 2 -> g.verd;
                    case 3 -> g.boogA;
                    case 4 -> g.boogK;
                    default -> g.mag;
                };
                f = Math.max(f, x);
            }
        }
        return f;
    }

    /** Why this player can't use this prayer, or null. */
    static String weigering(ServerPlayer p, Gebed g) {
        GsGevechtData d = GsGevechtData.van(p);
        if (max(p) < g.level) {
            return "te_laag";
        }
        if (g == Gebed.RIDDERHART && GsSkills.level(p, GsSkill.VERDEDIGING) < 65 || g == Gebed.VADSHEILIGHEID && GsSkills.level(p, GsSkill.VERDEDIGING) < 70) {
            return "verd_te_laag";
        }
        if (g == Gebed.SCHERPSCHUTTERSHART && !d.boekSchutter || g == Gebed.WIJSHEID_HERTOG && !d.boekHertog) {
            return "boek";
        }
        return null;
    }

    // ---- switching (phase 1) --------------------------------------------------------------------------------------------------

    /** A click on a prayer: on (switching the conflicting ones off) or off. */
    static void wissel(ServerPlayer p, Gebed g, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        if (d.gebedAan(g.ordinal())) {
            d.actief &= ~g.bit();
        } else {
            zetAan(p, d, g, nu, true);
        }
        d.laatsteWissel = nu;
        d.vuil = true;
    }

    private static boolean zetAan(ServerPlayer p, GsGevechtData d, Gebed g, long nu, boolean melden) {
        String nee = weigering(p, g);
        if (nee != null) {
            if (melden) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.gebed_" + nee, g.naam(), g.level));
            }
            return false;
        }
        if (punten(p) <= 0) {
            if (melden) {
                GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.gebed_leeg");
            }
            return false;
        }
        for (Gebed o : Gebed.values()) {
            if (botst(g, o)) {
                d.actief &= ~o.bit();
            }
        }
        d.actief |= g.bit();
        d.aanSinds[g.ordinal()] = nu;
        return true;
    }

    /** The quick prayer orb: something on -> all off; else every chosen quick prayer on. */
    static void snel(ServerPlayer p, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        if (d.actief != 0) {
            d.actief = 0;
        } else if (d.snelGebeden == 0) {
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.snel_leeg");
        } else {
            for (Gebed g : Gebed.values()) {
                if ((d.snelGebeden & g.bit()) != 0) {
                    zetAan(p, d, g, nu, false);
                }
            }
        }
        d.laatsteWissel = nu;
        d.vuil = true;
    }

    /** Choose / unchoose a quick prayer (conflicting chosen ones are unchosen). */
    static void kiesSnel(ServerPlayer p, Gebed g) {
        GsGevechtData d = GsGevechtData.van(p);
        if ((d.snelGebeden & g.bit()) != 0) {
            d.snelGebeden &= ~g.bit();
        } else if (weigering(p, g) == null) {
            for (Gebed o : Gebed.values()) {
                if (botst(g, o)) {
                    d.snelGebeden &= ~o.bit();
                }
            }
            d.snelGebeden |= g.bit();
        }
        d.vuil = true;
    }

    public static void allesUit(ServerPlayer p) {
        GsGevechtData d = GsGevechtData.van(p);
        if (d.actief != 0) {
            d.actief = 0;
            d.vuil = true;
        }
    }

    /** Points back (an altar: full; a potion: +n). */
    public static void herstel(ServerPlayer p, int n) {
        GsGevechtData d = GsGevechtData.van(p);
        d.gebedPunten = Math.min(max(p), punten(p) + Math.max(0, n));
        d.vuil = true;
    }

    // ---- drain (phase 4a) -----------------------------------------------------------------------------------------------------

    /** The drain of this tick: only prayers that were already on before this tick count. Returns the points lost. */
    static int drain(ServerPlayer p, GsGevechtData d, long nu) {
        if (d.actief == 0) {
            return 0;
        }
        int som = 0;
        for (Gebed g : Gebed.values()) {
            if ((d.actief & g.bit()) != 0 && d.aanSinds[g.ordinal()] < nu) {
                som += g.drain;
            }
        }
        d.gebedTeller += som;
        int w = GsFormules.weerstand(GsUitrusting.bonus(p, GsItemStats.GEBED));
        int punten = punten(p), weg = 0;
        while (d.gebedTeller > w && punten > 0) {
            d.gebedTeller -= w;
            punten--;
            weg++;
        }
        if (weg > 0) {
            d.gebedPunten = punten;
            d.vuil = true;
        }
        if (punten <= 0) {
            d.gebedPunten = 0;
            d.actief = 0;
            d.vuil = true;
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.gebed_op");
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
        return weg;
    }

    /** For the game tests: one prayer on right now, as if clicked in phase 1 of this tick. */
    public static void zetVoorTest(ServerPlayer p, Gebed g, boolean aan) {
        GsGevechtData d = GsGevechtData.van(p);
        if (aan) {
            zetAan(p, d, g, GsTick.nu(), false);
        } else {
            d.actief &= ~g.bit();
        }
    }
}
