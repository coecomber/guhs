package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.BlubLook;

/**
 * Het Piep Paradijs (piep-wezens): every creature that lives in the basin: which model/textures/animations it wears (the mod's own
 * critters, plus the four new creatures and the rare variants), where it lives, how it moves and what it sounds like. The album row
 * ({@link PpAlbum}) has the same id. One prop class ({@link PpDier}) plays them all.
 */
public enum PpSoort {
    // the first tier: Pieppiepmuisjes
    MUISJE(new Look("pieppiepmuisje", "pieppiepmuisje", "idle", "walk", "blij", "zit", 1f, 0.5f, 0.4f, l("idle", "eet", "zit", "piep"),
            e("pieppiepmuisje")), Gedrag.MUIS, "entity.pieppiepmuisje.ambient", 1.1f),
    // the second tier: Blubs, guhs and baby guhs
    BLUB(new Look(BlubLook.MODEL, BlubLook.ANIM, "idle", "walk", "blij", "slaap", 0.7f, 0.6f, 0.6f, l("idle", "idle", "squish"),
            e("blubguh/blauw_0_35", "blubguh/blauw_1_35", "blubguh/blauw_2_35", "blubguh/blauw_0_25", "blubguh/blauw_1_45", "blubguh/blauw_2_20")),
            Gedrag.LOOP, "blubguh.blij", 1f),
    GUH(new Look("vadsrijk/piep/guh", "guh", "animation.guh.idle", "animation.guh.walk", "animation.guh.happy", "animation.guh.emote_slapen", 1f, 0.95f, 0.95f,
            l("animation.guh.idle", "animation.guh.sit", "animation.guh.idle"), e("guh", "guh_bloesemguh", "guh_choco")), Gedrag.LOOP, "entity.guh.happy", 1f),
    BABYGUH(new Look("creche_babyguh", "guh", "animation.guh.idle", "animation.guh.walk", "animation.guh.happy", "animation.guh.emote_slapen", 0.42f, 0.45f, 0.45f,
            l("animation.guh.idle", "animation.guh.sit"), e("creche_babyguh")), Gedrag.LOOP, "entity.guh.happy", 1.7f),
    // the third tier: fluffies
    PLUISVINKJE(new Look("pluisvinkje", "pluisvinkje", "animation.pluisvinkje.idle", "animation.pluisvinkje.hop", "animation.pluisvinkje.blij",
            "animation.pluisvinkje.idle", 1f, 0.45f, 0.45f, l("animation.pluisvinkje.idle", "animation.pluisvinkje.peck"), e("pluisvinkje")), Gedrag.VOGEL,
            "vogels.pluisvinkje", 1f),
    PLUISEGELTJE(new Look("pluisegeltje", "pluisegeltje", "idle", "walk", "blij", "opgerold", 1f, 0.5f, 0.45f, l("idle", "eet", "zit"), e("pluisegeltje")),
            Gedrag.LOOP, "landdiertjes.egeltje", 1f),
    PLUISEEKHOORNTJE(new Look("pluiseekhoorntje", "pluiseekhoorntje", "idle", "walk", "blij", "zit", 1f, 0.5f, 0.55f, l("idle", "eet", "zit", "graaf"),
            e("pluiseekhoorntje")), Gedrag.LOOP, "landdiertjes.eekhoorntje", 1f),
    GUH_KONIJNTJE(new Look("guh_konijntje", "guh_konijntje", "idle", "walk", "blij", "zit", 0.9f, 0.5f, 0.6f, l("idle", "eet", "zit", "binky"),
            e("guh_konijntje", "guh_konijntje_choco", "guh_konijntje_grijs", "guh_konijntje_roze", "guh_konijntje_wit")), Gedrag.LOOP, "landdiertjes.konijntje", 1f),
    HERTGUHTJE(new Look("vadsrijk/piep/hertguhtje", "guh", "animation.guh.idle", "animation.guh.walk", "animation.guh.happy", "animation.guh.emote_slapen", 0.9f, 0.9f,
            1f, l("animation.guh.idle", "animation.guh.idle", "animation.guh.sit"), e("guh_hertguhtje")), Gedrag.LOOP, "entity.guh.happy", 0.9f),
    LIEVEHEERSBEESTJE(new Look("lieveheersbeestje", "lieveheersbeestje", "zit", "walk", "helpen", "zit", 0.8f, 0.45f, 0.35f, l("zit"), e("lieveheersbeestje")),
            Gedrag.LOOP, "waterdiertjes.lieveheersbeestje_zoem", 1f),
    KNABBELVLINDERTJE(new Look("knabbelvlindertje", "knabbelvlindertje", "fly", "fly", "fly", "zit", 0.8f, 0.45f, 0.4f, l("fly"),
            e("knabbelvlindertje_kaasgeel", "knabbelvlindertje_lila", "knabbelvlindertje_mint", "knabbelvlindertje_roze")), Gedrag.VLINDER, "vogels.fladder", 1.5f),
    KIKKERGUH(new Look("kikkerguh", "kikkerguh", "animation.kikkerguh.idle", "animation.kikkerguh.hop", "animation.kikkerguh.croak", "animation.kikkerguh.idle",
            0.5f, 0.5f, 0.5f, l("animation.kikkerguh.idle", "animation.kikkerguh.croak"), e("kikkerguh_geel", "kikkerguh_mint", "kikkerguh_roze")), Gedrag.OEVER,
            "minecraft:entity.frog.ambient", 1.3f),
    // water friends
    SCHILLY(new Look("schilly", "schilly", "idle", "walk", "blij", "kruip", 0.8f, 0.8f, 0.5f, l("idle", "kruip"), e("schilly")), Gedrag.SLOOM,
            "minecraft:entity.turtle.ambient_land", 1.2f),
    POEPSCHILLY(new Look("poepschilly", "poepschilly", "idle", "walk", "blij", "kruip", 0.8f, 0.8f, 0.5f, l("idle", "kruip"), e("poepschilly")), Gedrag.SLOOM,
            "entity.poepschilly.plop", 1f),
    GUHXOLOTL(new Look("guhxolotl", "guhxolotl", "idle", "swim", "blij", "idle", 1f, 0.6f, 0.4f, l("idle"),
            e("guhxolotl_choco", "guhxolotl_mint", "guhxolotl_roze", "guhxolotl_wit")), Gedrag.ONDIEP, "waterdiertjes.guhxolotl_blub", 1f),
    GUH_EENDJE(new Look("guh_eendje", "guh_eendje", "zwem", "zwem", "blij", "idle", 1f, 0.55f, 0.6f, l("zwem"), e("guh_eendje", "guh_eendje_kuiken")), Gedrag.EEND,
            "waterdiertjes.eendje_kwak", 1f),
    KOI(new Look("koi", "koi", "drijf", "zwem", "hap", "drijf", 0.9f, 0.7f, 0.5f, l("drijf"), e("koi_blauw", "koi_driekleur", "koi_goud", "koi_roodwit", "koi_roze")),
            Gedrag.VIS, "waterdiertjes.guhxolotl_blub", 1.4f),
    KNABBELKOI(new Look("koi", "koi", "drijf", "zwem", "hap", "drijf", 1.15f, 0.8f, 0.6f, l("drijf"), e("knabbelkoi")), Gedrag.VIS,
            "waterdiertjes.guhxolotl_blub", 1.1f),
    STERRENVISJE(new Look("sterrenvisje", "sterrenvisje", "zwem", "zwem", "zwem", "zwem", 0.9f, 0.55f, 0.45f, l("zwem"),
            e("sterrenvisje_geel", "sterrenvisje_lila", "sterrenvisje_munt", "sterrenvisje_roze")), Gedrag.VIS, "waterdiertjes.glimguhtje_ting", 1.3f),
    WOLKENSCHAAPJE(new Look("wolkenschaapje", "wolkenschaapje", "drijf", "zweef", "blij", "drijf", 1f, 0.9f, 0.9f, l("drijf"), e("wolkenschaapje")), Gedrag.ZWEEF,
            "wolkenschaapje.bleh", 1f),
    // the four new creatures
    PLUISEENHOORNTJE(new Look("vadsrijk/piep/pluiseenhoorntje", "vadsrijk/piep/pluiseenhoorntje", "idle", "loop", "blij", "slaap", 1f, 0.9f, 1.3f,
            l("idle", "eet", "idle"), p("pluiseenhoorntje")), Gedrag.EENHOORN, "minecraft:entity.horse.ambient", 1.7f),
    BELLENDRAAKJE(new Look("vadsrijk/piep/bellendraakje", "vadsrijk/piep/bellendraakje", "idle", "hop", "blij", "slaap", 0.85f, 0.8f, 1.2f, l("idle"),
            p("bellendraakje")), Gedrag.DRAAK, "beroepen.bubbel", 1.2f),
    GLIMFEETJE(new Look("vadsrijk/piep/glimfeetje", "vadsrijk/piep/glimfeetje", "idle", "vlieg", "blij", "slaap", 0.75f, 0.6f, 0.65f, l("idle"), p("glimfeetje")),
            Gedrag.FEE, "minecraft:block.amethyst_block.chime", 1.6f),
    PLONSJE(new Look("vadsrijk/piep/plonsje", "vadsrijk/piep/plonsje", "idle", "zwem", "blij", "onder", 1.1f, 1.3f, 2.1f, l("idle"), p("plonsje")), Gedrag.PLONS,
            "minecraft:entity.dolphin.ambient", 1.3f),
    // the rare variants (bonus rows)
    GOUDEN_MUISJE(new Look("pieppiepmuisje", "pieppiepmuisje", "idle", "walk", "blij", "zit", 1.05f, 0.5f, 0.4f, l("idle", "eet", "zit", "piep"), p("muisje_goud")),
            Gedrag.MUIS, "entity.pieppiepmuisje.ambient", 1.3f),
    REGENBOOG_BLUB(new Look(BlubLook.MODEL, BlubLook.ANIM, "idle", "walk", "blij", "slaap", 0.7f, 0.6f, 0.6f, l("idle", "squish"), p("blub_regenboog")), Gedrag.LOOP,
            "blubguh.glinster", 1f),
    BABY_EENHOORNTJE(new Look("vadsrijk/piep/pluiseenhoorntje", "vadsrijk/piep/pluiseenhoorntje", "idle", "loop", "blij", "slaap", 0.55f, 0.6f, 0.75f,
            l("idle", "eet"), p("baby_eenhoorntje")), Gedrag.EENHOORN, "minecraft:entity.horse.ambient", 2f);

    /** How it moves ({@link PpBewoners}). */
    public enum Gedrag {
        /** Strolls about near home, pauses with a little action. */
        LOOP,
        /** The same, and curious: runs up to a player who stands still. */
        MUIS,
        /** The same, very slow (the turtles). */
        SLOOM,
        /** Hops along the bank. */
        OEVER,
        /** Hops, and now and then flies to another spot. */
        VOGEL,
        /** Flutters round home. */
        VLINDER,
        /** Floats just above the ground. */
        ZWEEF,
        /** A mother duck with a line of ducklings. */
        EEND,
        /** Swims under the surface. */
        VIS,
        /** Swims in shallow water, near the bank. */
        ONDIEP,
        EENHOORN, DRAAK, FEE, PLONS;

        public boolean water() {
            return this == EEND || this == VIS || this == ONDIEP || this == PLONS;
        }
    }

    /**
     * @param model   GeckoLib model (geckolib/models/entity/&lt;model&gt;.geo.json)
     * @param anim    GeckoLib animation file
     * @param idle    standing still, {@code loop} = moving, {@code blij} = petted (a one-shot), {@code slaap} = at night
     * @param rust    the little actions while it pauses
     * @param tex     texture paths (one is picked per animal)
     */
    public record Look(String model, String anim, String idle, String loop, String blij, String slaap, float schaal, float breedte, float hoogte, List<String> rust,
            List<String> tex) {
    }

    public final Look look;
    public final Gedrag gedrag;
    /** The sound when petted (and now and then by itself): "namespace:path" or a guhs sound. */
    public final String geluid;
    public final float toon;

    PpSoort(Look look, Gedrag gedrag, String geluid, float toon) {
        this.look = look;
        this.gedrag = gedrag;
        this.geluid = geluid;
        this.toon = toon;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String naamKey() {
        return "vadsrijk.pp_wezens.soort." + id();
    }

    public boolean zeldzaam() {
        return this == GOUDEN_MUISJE || this == REGENBOOG_BLUB || this == BABY_EENHOORNTJE;
    }

    /** Bones of its model that are never drawn (the Blub's other stages and clothes). */
    public String[] verborgen() {
        return look.model().equals(BlubLook.MODEL) ? BlubLook.VERBORGEN : GEEN;
    }

    /** Drawn with a full-bright glow layer ("&lt;texture&gt;_glowmask"). */
    public boolean gloeit() {
        return this == GLIMFEETJE || this == STERRENVISJE;
    }

    public boolean doorzichtig() {
        return this == GLIMFEETJE;
    }

    /** Leaves flowers where it walks (client particles only). */
    public boolean bloemen() {
        return gedrag == Gedrag.EENHOORN;
    }

    public int variant(RandomSource r) {
        return this == GUH_EENDJE ? 0 : r.nextInt(look.tex().size());
    }

    private static final String[] GEEN = {};
    private static final Map<String, PpSoort> PER_ID = Stream.of(values()).collect(Collectors.toMap(PpSoort::id, Function.identity()));

    @Nullable
    public static PpSoort van(@Nullable String id) {
        return id == null ? null : PER_ID.get(id);
    }

    private static List<String> l(String... s) {
        return List.of(s);
    }

    /** Existing critter textures (textures/entity/...). */
    private static List<String> e(String... s) {
        return Stream.of(s).map(t -> "textures/entity/" + t + ".png").toList();
    }

    /** Our own textures (textures/vadsrijk/piep/...). */
    private static List<String> p(String s) {
        return List.of("textures/vadsrijk/piep/" + s + ".png");
    }
}
