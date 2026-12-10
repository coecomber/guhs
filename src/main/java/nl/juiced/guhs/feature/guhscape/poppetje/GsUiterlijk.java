package nl.juiced.guhs.feature.guhscape.poppetje;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import nl.juiced.guhs.entity.GuhClothes;

/**
 * How your guh-poppetje looks in Guhscape (cosmetic only): a fur colour, an ear shape and a starter outfit, each an index into
 * {@link #VACHTEN}, {@link #OREN} and {@link #OUTFITS}. Saved by id (not by number) in {@link GsPoppetjeData}, so the lists may
 * grow or be reordered later.
 * <ul>
 *   <li><b>Vacht</b>: an existing guh variant texture (they all share the base guh's UV layout); the poppetje is always drawn as
 *   a NORMAL guh, so no variant bones (necks, wings, tails) come along, only the colour.</li>
 *   <li><b>Oortjes</b>: the base model's own two ear bones, scaled / turned (the model has no separate ear shapes for the base
 *   guh; the variant ears of e.g. the Duinguh use their own texture).</li>
 *   <li><b>Outfit</b>: existing guh clothes ({@link GuhClothes}), drawn by the guh renderer's clothes layer.</li>
 * </ul>
 */
public record GsUiterlijk(int vacht, int oren, int outfit) {
    /** A fur colour: id (also the lang key), the swatch colour (RGB) and the guh texture (textures/entity/&lt;tex&gt;.png). */
    public record Vacht(String id, int kleur, String tex) {
    }

    /** A starter outfit: id (lang key) and the clothes it puts on. */
    public record Outfit(String id, List<GuhClothes> kleren) {
    }

    public static final List<Vacht> VACHTEN = List.of(
            new Vacht("lila", 0xD6B6EC, "guh"),
            new Vacht("roze", 0xFFB6D6, "guh_pluisguh"),
            new Vacht("wit", 0xF4F0F4, "guh_snow"),
            new Vacht("karamel", 0xD8A46A, "guh_sam_guh"),
            new Vacht("choco", 0x966852, "guh_choco"),
            new Vacht("grijs", 0xA8A8B8, "guh_mager"),
            new Vacht("mint", 0xA8E6C8, "guh_mint"),
            new Vacht("honing", 0xFFD47A, "guh_golden"),
            new Vacht("hemel", 0xE0EEFF, "guh_wolk"),
            new Vacht("nacht", 0x5A5470, "guh_starry"));

    public static final int RONDJES = 0, PUNTJES = 1, FLAPOORTJES = 2, MUIZENOREN = 3;
    public static final List<String> OREN = List.of("rondjes", "puntjes", "flapoortjes", "muizenoren");

    public static final List<Outfit> OUTFITS = List.of(
            new Outfit("boerenkiel", List.of(GuhClothes.BOSWACHTERSJAS, GuhClothes.BOERDERIJ_ZAKDOEK)),
            new Outfit("schildknaap", List.of(GuhClothes.KNIGHT_ARMOUR, GuhClothes.KNUS_SJAALTJE)),
            new Outfit("kokkie", List.of(GuhClothes.CHEF_HAT, GuhClothes.CHEF_JACKET)),
            new Outfit("tovenaartje", List.of(GuhClothes.WIZARD_HAT, GuhClothes.WIZARD_ROBE)),
            new Outfit("zwerver", List.of(GuhClothes.SAFARI_VESTJE, GuhClothes.CAMPINGMARKT_RUGZAK)));

    /** Lila, round ears, the farmer's smock. */
    public static final GsUiterlijk STANDAARD = new GsUiterlijk(0, 0, 0);

    public static final StreamCodec<RegistryFriendlyByteBuf, GsUiterlijk> STREAM_CODEC = StreamCodec.ofMember((u, b) -> {
        b.writeVarInt(u.vacht);
        b.writeVarInt(u.oren);
        b.writeVarInt(u.outfit);
    }, b -> new GsUiterlijk(b.readVarInt(), b.readVarInt(), b.readVarInt()).geldig());

    /** Every index inside its list (wraps around, so arrows can just add or subtract one). */
    public GsUiterlijk geldig() {
        return new GsUiterlijk(Math.floorMod(vacht, VACHTEN.size()), Math.floorMod(oren, OREN.size()), Math.floorMod(outfit, OUTFITS.size()));
    }

    public GsUiterlijk metVacht(int v) {
        return new GsUiterlijk(v, oren, outfit).geldig();
    }

    public GsUiterlijk metOren(int o) {
        return new GsUiterlijk(vacht, o, outfit).geldig();
    }

    public GsUiterlijk metOutfit(int o) {
        return new GsUiterlijk(vacht, oren, o).geldig();
    }

    public Vacht vachtSoort() {
        return VACHTEN.get(Math.floorMod(vacht, VACHTEN.size()));
    }

    public String orenId() {
        return OREN.get(Math.floorMod(oren, OREN.size()));
    }

    public Outfit outfitSoort() {
        return OUTFITS.get(Math.floorMod(outfit, OUTFITS.size()));
    }

    public static GsUiterlijk willekeurig(RandomSource r) {
        return new GsUiterlijk(r.nextInt(VACHTEN.size()), r.nextInt(OREN.size()), r.nextInt(OUTFITS.size()));
    }

    // --- by id (saving) -----------------------------------------------------------------------------------------------------

    public static int vachtIndex(String id) {
        for (int i = 0; i < VACHTEN.size(); i++) {
            if (VACHTEN.get(i).id().equals(id)) {
                return i;
            }
        }
        return 0;
    }

    public static int orenIndex(String id) {
        int i = OREN.indexOf(id);
        return Math.max(0, i);
    }

    public static int outfitIndex(String id) {
        for (int i = 0; i < OUTFITS.size(); i++) {
            if (OUTFITS.get(i).id().equals(id)) {
                return i;
            }
        }
        return 0;
    }
}
