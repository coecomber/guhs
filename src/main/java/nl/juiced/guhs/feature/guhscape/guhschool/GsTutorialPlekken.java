package nl.juiced.guhs.feature.guhscape.guhschool;

import static nl.juiced.guhs.feature.guhscape.guhschool.GsTT.T;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergPlekken;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRots;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRune;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/**
 * WHERE the Guhschool's skill objects are, in ONE list ({@link #PLEKKEN}: what goes on which anchor of the island; the anchors' own
 * positions are GsGuhschoolData.ANKER_*), so the tutorial moves to a new world by changing anchors only. Placed with the slices' own
 * APIs, never copies of them:
 * <ul>
 *   <li>skills-berg: {@link GsBergPlekken#zetRots} (copper, tin, the krabbelsteen heap), {@link GsBergPlekken#zetStation} (oven,
 *   anvil, potter's wheel), {@link GsBergPlekken#zetAltaar} (the Zucht altar);</li>
 *   <li>skills-bos: the pond's fishing group and the snare field ({@link #vijverDoos}, {@link #strikveld}, read by GsBosWereld.definieer);
 *   the cooking fire is the island's own lit campfire, the trees are kern trees;</li>
 *   <li>skills-dorp: place GS in DorpPlekken (two vegetable patches, the practice stall, the practice chest, the mini course; built by
 *   DorpBouw.bouw(GS)), positions from {@link #moestuin}, {@link #kraam}, {@link #kist}, {@link #parcours};</li>
 *   <li>kern: a chicken pen as the rat pen (TODO gevecht: the real kelderrat).</li>
 * </ul>
 * Also the tutorial's own STAND-IN actions for what the combat slice brings later ({@link Oefen}: hitting a straw dummy, shooting a
 * target, casting at Gerrit, praying at the altar; and reading the spell book, picking a herb), the rat-kill report, and the eat report.
 */
public final class GsTutorialPlekken {
    /** One skill object: what, on which anchor. */
    public record Plek(String wat, String anker) {
    }

    public static final List<Plek> PLEKKEN = List.of(
            new Plek("rots_koper", "mijn_koper_1"), new Plek("rots_koper", "mijn_koper_2"), new Plek("rots_koper", "mijn_koper_5"),
            new Plek("rots_tin", "mijn_tin_3"), new Plek("rots_tin", "mijn_tin_4"),
            new Plek("oven", "smeden_oven"), new Plek("aambeeld", "smeden_aambeeld"), new Plek("wiel", "ambacht_pottenbak"),
            new Plek("rots_krabbel", "runen_steenhoop"), new Plek("altaar_zucht", "runen_altaar"),
            new Plek("visgroep", "vissen_plek"), new Plek("jaagveld", "jagen_hol"), new Plek("rattenhok", "rattenhok_midden"),
            new Plek("moestuin", "landbouw_vak_1"), new Plek("moestuin", "landbouw_vak_2"), new Plek("kraam", "dieverij_kraam"),
            new Plek("kist", "dieverij_kist"), new Plek("parcours", "parcours_start"),
            new Plek("oefenpop", "oefenveld_pop_1"), new Plek("oefenpop", "oefenveld_pop_2"), new Plek("oefenpop", "oefenveld_pop_3"),
            new Plek("oefenpop", "oefenveld_pop_4"), new Plek("oefenpop", "oefenveld_pop_5"),
            new Plek("schijf", "schietbaan_doel_1"), new Plek("schijf", "schietbaan_doel_2"), new Plek("schijf", "schietbaan_doel_3"),
            new Plek("magiepop", "magie_pop"), new Plek("boek", "magie_boek"), new Plek("gebedsaltaar", "gebed_altaar"), new Plek("kruidenbed", "kruiden_bed"));
    /** The ids of the GS vegetable patches in DorpPlekken (per player state in DorpSpelerData). */
    public static final List<String> MOESTUINEN = List.of("gs_moestuin_1", "gs_moestuin_2");
    /** The stand-ins' halves: stand box (scene, around the anchor) the menu reacts to. */
    static final int POP_HOOG = 3;

    private GsTutorialPlekken() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> ratDood(e));
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent e) -> eetHaak());
    }

    // =====================================================================================================================
    // positions for the slices (client-safe: anchors are plain numbers)
    // =====================================================================================================================

    private static BlockPos a(String id) {
        BlockPos p = GsGuhschool.anker(id);
        return p == null ? BlockPos.ZERO : p;
    }

    /** The pond box for the fishing spots (x0, z0, x1, z1; world). */
    public static int[] vijverDoos() {
        BlockPos v = a("vissen_plek");
        return new int[] {v.getX() - 8, v.getZ() - 5, v.getX() + 8, v.getZ() + 8};
    }

    /** The snare field (world box). */
    public static AABB strikveld() {
        BlockPos h = a("jagen_hol");
        return new AABB(h.getX() - 7, h.getY() - 3, h.getZ() - 6, h.getX() + 7, h.getY() + 4, h.getZ() + 7);
    }

    /** Vegetable patch {@code i} (0, 1): the soil's min and max (world), from the anchor on the patch (2 wide, 4 deep). */
    public static BlockPos[] moestuin(int i) {
        BlockPos v = a("landbouw_vak_" + (i + 1));
        return new BlockPos[] {v.offset(0, -1, -1), v.offset(1, -1, 2)};
    }

    /** The practice stall's counter middle (customers stand south of it). */
    public static BlockPos kraam() {
        return a("dieverij_kraam");
    }

    public static Direction kraamKant() {
        return Direction.SOUTH;
    }

    public static BlockPos kist() {
        return a("dieverij_kist");
    }

    /** The mini course's start tile (the course runs west: Behendigheid.MINI). */
    public static BlockPos parcours() {
        return a("parcours_start");
    }

    // =====================================================================================================================
    // placing (with the island: GsGuhschool.bouw)
    // =====================================================================================================================

    /** Puts the skill objects on the anchors of an island at {@code o}; the slices' fixed places only for the real island. */
    static void zet(ServerLevel level, BlockPos o, boolean echt) {
        for (Plek pl : PLEKKEN) {
            BlockPos p = opEiland(o, pl.anker());
            if (p == null) {
                continue;
            }
            switch (pl.wat()) {
                case "rots_koper" -> GsBergPlekken.zetRots(level, p, GsRots.KOPER);
                case "rots_tin" -> GsBergPlekken.zetRots(level, p, GsRots.TIN);
                case "rots_krabbel" -> GsBergPlekken.zetRots(level, p, GsRots.KRABBEL);
                case "oven" -> GsBergPlekken.zetStation(level, p, GsRecept.Station.OVEN, Direction.SOUTH);
                case "aambeeld" -> GsBergPlekken.zetStation(level, p, GsRecept.Station.AAMBEELD, Direction.EAST);
                case "wiel" -> GsBergPlekken.zetStation(level, p, GsRecept.Station.WIEL, Direction.EAST);
                case "altaar_zucht" -> {
                    GsBergPlekken.zetAltaar(level, p, GsRune.ZUCHT);
                    level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);   // (the island's crystal on top)
                }
                case "rattenhok" -> {
                    if (echt) {
                        GsWereldData d = GsWereldData.van(level);
                        if (d.hokken.stream().noneMatch(h -> h.midden.equals(p))) {
                            d.hokken.add(new GsWereldData.Hok(p, 4, 3));   // TODO gevecht: the real kelderrat spawn instead of chickens
                            d.vuil();
                        }
                    }
                }
                default -> {
                }
            }
        }
        if (echt) {
            nl.juiced.guhs.feature.guhscape.skill.dorp.DorpBouw.bouw(level, nl.juiced.guhs.feature.guhscape.skill.dorp.DorpPlekken.Plaats.GS);
        }
    }

    /** What a key-block check may also find there now (our skill objects replaced the island's props), or null. */
    @Nullable
    static String vervanging(int sx, int sy, int sz) {
        for (Plek pl : PLEKKEN) {
            BlockPos s = scene(pl.anker());
            if (s != null && s.getX() == sx && s.getY() == sy && s.getZ() == sz) {
                return switch (pl.wat()) {
                    case "oven", "aambeeld", "wiel" -> "guhs:gs_oven|guhs:gs_aambeeld|guhs:gs_pottenbakkerswiel";
                    case "altaar_zucht" -> "guhs:gs_runenaltaar";
                    default -> null;
                };
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos scene(String anker) {
        for (int i = 0; i < GsGuhschoolData.ANKER_ID.length; i++) {
            if (GsGuhschoolData.ANKER_ID[i].equals(anker)) {
                int[] a = GsGuhschoolData.ANKER_PLEK[i];
                return new BlockPos(a[0], a[1], a[2]);
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos opEiland(BlockPos o, String anker) {
        BlockPos s = scene(anker);
        return s == null ? null : o.offset(s);
    }

    /** Every few seconds while someone is on the island: the "rats" of the pen get their name (TODO gevecht: real kelderratten). */
    static void onderhoud(ServerLevel level) {
        BlockPos h = GsGuhschool.anker("rattenhok_midden");
        if (h == null || !level.isLoaded(h)) {
            return;
        }
        for (GsKip k : level.getEntitiesOfClass(GsKip.class, new AABB(h).inflate(8, 3, 8), k -> !k.hasCustomName())) {
            k.setCustomName(T("rat.naam", "Kelderrat"));
        }
    }

    // =====================================================================================================================
    // report hooks
    // =====================================================================================================================

    /** A "rat" of the pen died: its attacker gets the report (TODO gevecht: GsVechter.gsDood of the real kelderrat). */
    private static void ratDood(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof GsKip k) || k.level().isClientSide()) {
            return;
        }
        BlockPos h = GsGuhschool.anker("rattenhok_midden");
        if (h == null || !new AABB(h).inflate(8, 3, 8).contains(k.position())) {
            return;
        }
        ServerPlayer p = GsTutorial.spelerVan(k, k.doelwit);
        if (p != null) {
            GsTutorial.meld(p, "rat");
        }
    }

    private static boolean eetGekoppeld;

    /** GsInventaris.eetHaak gets a link in the chain: "eten" for the tutorial (the hook that was there keeps working). */
    static synchronized void eetHaak() {
        if (eetGekoppeld) {
            return;
        }
        eetGekoppeld = true;
        var oud = GsInventaris.eetHaak;
        GsInventaris.eetHaak = (p, st) -> {
            oud.accept(p, st);
            GsTutorial.meld(p, "eten");
        };
    }

    // =====================================================================================================================
    // the stand-ins (menu lines from GsGuhschoolClient; payload Klik "tut_<soort>")
    // =====================================================================================================================

    /** Which stand-in thing this block is part of ("oefenpop", "schijf", "magiepop", "boek", "gebedsaltaar", "kruidenbed"), or null. */
    @Nullable
    public static String soortOp(BlockPos b) {
        for (Plek pl : PLEKKEN) {
            BlockPos a = GsGuhschool.anker(pl.anker());
            if (a == null) {
                continue;
            }
            boolean raak = switch (pl.wat()) {
                case "oefenpop", "magiepop" -> b.getX() == a.getX() && b.getZ() == a.getZ() && b.getY() >= a.getY() && b.getY() <= a.getY() + POP_HOOG - 1;
                case "schijf" -> b.getX() == a.getX() && b.getZ() == a.getZ() && b.getY() >= a.getY() && b.getY() <= a.getY() + 1;
                case "boek" -> b.equals(a);
                case "gebedsaltaar" -> Math.abs(b.getX() - a.getX()) <= 1 && b.getZ() >= a.getZ() - 1 && b.getZ() <= a.getZ()
                        && b.getY() >= a.getY() - 1 && b.getY() <= a.getY() + 1;
                case "kruidenbed" -> b.getX() >= a.getX() - 1 && b.getX() <= a.getX() + 2 && b.getZ() >= a.getZ() - 1 && b.getZ() <= a.getZ() + 2
                        && b.getY() >= a.getY() - 1 && b.getY() <= a.getY();
                default -> false;
            };
            if (raak) {
                return pl.wat();
            }
        }
        return null;
    }

    /** A stand-in menu click: walk there, then do it. */
    static void klik(ServerPlayer p, String soort, BlockPos pos) {
        if (soortOp(pos) == null || !soort.equals(soortOp(pos))) {
            return;
        }
        GsTick.vervang(p, new Oefen(soort, pos.immutable()));
    }

    /** One stand-in action. TODO gevecht: oefenpop / schijf / magiepop / gebedsaltaar become the real combat, prayer and magic. */
    public static final class Oefen implements GsActie {
        final String soort;
        final BlockPos pos;
        private long klaarOp = -1;

        Oefen(String soort, BlockPos pos) {
            this.soort = soort;
            this.pos = pos;
        }

        /** The block on the ground (feet level) the thing stands on. */
        private BlockPos voet() {
            for (Plek pl : PLEKKEN) {
                BlockPos a = GsGuhschool.anker(pl.anker());
                if (pl.wat().equals(soort) && a != null && Math.abs(a.getX() - pos.getX()) <= 2 && Math.abs(a.getZ() - pos.getZ()) <= 2) {
                    return a;
                }
            }
            return pos;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            BlockPos doel = voet();
            if (klaarOp < 0) {
                BlockPos stand = "schijf".equals(soort) ? GsGuhschool.anker("schietbaan_stand") : null;
                GsBeweging.Uitkomst u = stand != null
                        ? GsBeweging.naar(p, t -> GsPad.afstand(t, stand) <= 3, stand, soort)
                        : GsBeweging.naar(p, t -> !t.equals(doel) && GsPad.afstand(t, doel) <= ("kruidenbed".equals(soort) ? 3 : 1), doel, soort);
                if (u == GsBeweging.Uitkomst.ONDERWEG) {
                    return Stand.BEZIG;
                }
                if (u == GsBeweging.Uitkomst.VAST) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                    return Stand.KLAAR;
                }
                GsTick.loper(p).kijkNaar(Vec3.atCenterOf(doel.above()));
                if (!GsTutorial.bezig(p)) {
                    GsBericht.stuur(p, T("oefen.alleen_les", "Dat is alleen voor de les."));
                    return Stand.KLAAR;
                }
                if (!begin(p)) {
                    return Stand.KLAAR;
                }
                klaarOp = tick + 2;
                p.swing(InteractionHand.MAIN_HAND, true);
                return Stand.BEZIG;
            }
            if (tick < klaarOp) {
                return Stand.BEZIG;
            }
            klaar(p);
            return Stand.KLAAR;
        }

        /** The start: what it costs (an arrow, two runes); false = can't. */
        private boolean begin(ServerPlayer p) {
            switch (soort) {
                case "schijf" -> {
                    Item pijl = GsTutorial.item("gs_brons_pijl");
                    if (pijl == null || GsInventaris.aantal(p, pijl) == 0 || !GsTutorial.items(1, "gs_gewoon_kortboog", "gs_eiken_kortboog").ok(p)) {
                        GsBericht.stuur(p, T("oefen.geen_pijl", "Je hebt een boog en pijlen nodig. Schutter Mikmis heeft ze."));
                        return false;
                    }
                    GsInventaris.verwijder(p, pijl, 1);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8f, 1.1f);
                }
                case "magiepop" -> {
                    Item zucht = GsTutorial.item("gs_zucht_rune"), pruttel = GsTutorial.item("gs_pruttel_rune");
                    if (zucht == null || pruttel == null || GsInventaris.aantal(p, zucht) == 0 || GsInventaris.aantal(p, pruttel) == 0) {
                        GsBericht.stuur(p, T("oefen.geen_runen", "Voor een Zuchtprik heb je een zuchtrune en een pruttelrune nodig."));
                        return false;
                    }
                    GsInventaris.verwijder(p, zucht, 1);
                    GsInventaris.verwijder(p, pruttel, 1);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6f, 1.4f);
                }
                case "oefenpop" -> p.level().playSound(null, pos, SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.8f, 1.0f);
                case "gebedsaltaar" -> p.level().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.8f);
                default -> {
                }
            }
            return true;
        }

        private void klaar(ServerPlayer p) {
            switch (soort) {
                case "oefenpop" -> {
                    GsSkills.geefXp(p, GsSkill.AANVALLEN, 4);
                    GsSkills.geefXp(p, GsSkill.LEVENSPUNTEN, 1.33);
                    p.level().playSound(null, pos, SoundEvents.GRASS_HIT, SoundSource.BLOCKS, 1f, 0.9f);
                    GsBericht.stuur(p, T("oefen.pop", "Je geeft de strooien pop een tik. Hij kijkt je aan."));
                    GsTutorial.meld(p, "pop");
                }
                case "schijf" -> {
                    GsSkills.geefXp(p, GsSkill.BOOGSCHIETEN, 4);
                    p.level().playSound(null, pos, SoundEvents.ARROW_HIT, SoundSource.BLOCKS, 1f, 1f);
                    GsBericht.stuur(p, T("oefen.schijf", "Je pijl zoeft naar de schijf. Raak!"));
                    GsTutorial.meld(p, "schot");
                }
                case "magiepop" -> {
                    GsSkills.geefXp(p, GsSkill.MAGIE, 5.5);
                    if (p.level() instanceof ServerLevel sl) {
                        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 12, 0.3, 0.4, 0.3, 0.02);
                    }
                    GsBericht.stuur(p, T("oefen.magie", "Een zuchtje wind blaast tegen Gerrit. Hij wiebelt. Hij brandt niet."));
                    GsTutorial.meld(p, "spreuk");
                }
                case "gebedsaltaar" -> {
                    GsBericht.stuur(p, T("oefen.bidden", "Je bidt bij het altaar. Je voelt je weer helemaal vol. Zoals een kopje thee."));
                    GsTutorial.meld(p, "altaar");
                }
                case "boek" -> {
                    GsBericht.stuur(p, T("oefen.boek", "Bladzijde één: Zuchtprik. Eén zuchtrune, één pruttelrune. Er zit een schroeiplek op de bladzijde."));
                    GsTutorial.meld(p, "boek");
                }
                case "kruidenbed" -> {
                    if (GsTutorial.items(1, "gs_vuil_bermkruid", "gs_bermkruid").ok(p)) {
                        GsBericht.stuur(p, T("oefen.kruid_al", "Je hebt al een kruid. Tuinvrouw Onkruid wil dat de rest blijft staan."));
                    } else if (GsTutorial.geef(p, "gs_vuil_bermkruid", 1)) {
                        p.level().playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.8f, 1.2f);
                        GsBericht.stuur(p, T("oefen.kruid", "Je plukt een vies kruidje uit het bedje."));
                    }
                }
                default -> {
                }
            }
        }
    }

    /** The menu verb of a stand-in (lang). */
    public static Component werkwoord(String soort) {
        return switch (soort) {
            case "oefenpop" -> T("actie.slaan", "Slaan");
            case "schijf" -> T("actie.schieten", "Schieten-op");
            case "magiepop" -> T("actie.betoveren", "Betoveren");
            case "boek" -> T("actie.lezen", "Lezen");
            case "gebedsaltaar" -> T("actie.bidden", "Bidden-bij");
            default -> T("actie.plukken", "Plukken");
        };
    }

    /** The menu name of a stand-in thing. */
    public static Component naam(String soort) {
        return switch (soort) {
            case "oefenpop" -> T("ding.oefenpop", "Oefenpop");
            case "schijf" -> T("ding.schijf", "Schietschijf");
            case "magiepop" -> T("ding.gerrit", "Gerrit de oefenpop");
            case "boek" -> T("ding.boek", "Spreukenboek");
            case "gebedsaltaar" -> T("ding.altaar", "Altaar");
            default -> T("ding.kruidenbed", "Kruidenbedje");
        };
    }
}
