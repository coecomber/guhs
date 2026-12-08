package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11TintBlok.Soort;

/**
 * Zone 11 kleur: the grey and the freed palette per land (BOUWPLAN11 4.1 and 5), pure, so the gametests can check them. A colour is ARGB;
 * alpha 0 = this face is not drawn (the overlay trick: the face is cut out, so a zero-alpha tint discards it). The textures are greyscale (or
 * already coloured for the blossom and flower specks), the tint multiplies.
 * <p>Tint layers: grass 0 grass, 1 dirt, 2 flower specks; dirt 0; leaves 0 twigs, 1 leaves, 2 blossom; flower 0 stem, 1 petals; crop 0 stalk,
 * 1 grain; plaster 0; roof 0; pipe 0 metal, 1 blossom.
 */
public final class Z11Palet {
    public static final int WEG = 0x00FFFFFF;
    /** Index = ring - 1. Land I grey-beige, II grey stone, III grey plaster with black roofs, IV dark grey, Burcht grey-black. */
    static final int[] GRIJS_GRAS = {0xA9A595, 0xA19E96, 0x96948F, 0x75736F, 0x5E5C5E};
    static final int[] GROEN_GRAS = {0x7CC35A, 0x86C75E, 0x7DBE5E, 0x6DB65A, 0x92CF6A};
    static final int[] GRIJS_AARDE = {0x9A948A, 0x8E8A84, 0x86837F, 0x66645F, 0x55535A};
    static final int[] BRUIN_AARDE = {0xA07650, 0x9C7650, 0x9A7452, 0x8E6C4C, 0xA07858};
    static final int[] GRIJS_TAK = {0xD2CCC0, 0xC4C0B8, 0xB8B6B2, 0x8E8C88, 0x76747A};
    static final int[] GRIJS_PLEISTER = {0xB6B2AC, 0xA8A6A2, 0x9E9EA0, 0x6C6C70, 0x58585E};
    static final int[] GRIJS_DAK = {0x6A686A, 0x5E5E62, 0x36363C, 0x2C2C30, 0x262628};
    static final int[] GRIJS_BUIS = {0x9A9CA0, 0x8E9094, 0x8A8C90, 0x6A6C70, 0x5A5C60};
    /** The houses' own colours (vr_zone11_verf kleur 0..15). */
    public static final int[] HUIS = {0xF4A6C0, 0xD9544D, 0xF2D25A, 0x6E9BD8, 0x7CC46A, 0xB79AE0, 0xF29A4A, 0xF2E6CC, 0x9FE0C8, 0xA8D8F0, 0xF4B49A,
            0xD46A9A, 0xA8784E, 0xF6F4F0, 0x4E6AA8, 0xA8B060};
    /** The roofs' own colours (kleur 0..7): red, pink, dark red, orange, yellow, blue, green, brown. */
    public static final int[] DAK = {0xB8403A, 0xE07AA0, 0x8E2E2E, 0xD8783A, 0xE0B840, 0x4E6EA8, 0x5E9A4E, 0x8A5A3A};
    /** Flowers (vorm 0..3): pink, yellow, white, light blue. Crops: wheat, carrot, tomato, beet. */
    public static final int[] BLOEM = {0xFF8FC8, 0xFFE04A, 0xFFFFFF, 0xA8B8FF}, GEWAS = {0xF2C94C, 0xF08A3A, 0xE04848, 0x9A5AC8};

    private Z11Palet() {
    }

    private static int a(int rgb) {
        return 0xFF000000 | rgb;
    }

    /**
     * The tint of layer {@code laag} of a block of this kind in ring {@code ring} (1..5) with colour / shape {@code k} (kleur or vorm; 0 when
     * the block has neither), grey or freed.
     */
    public static int kleur(Soort s, int ring, int k, int laag, boolean vrij) {
        int i = Math.max(1, Math.min(5, ring)) - 1;
        return switch (s) {
            case GRAS -> switch (laag) {
                case 0 -> a(vrij ? GROEN_GRAS[i] : GRIJS_GRAS[i]);
                case 1 -> a(vrij ? BRUIN_AARDE[i] : GRIJS_AARDE[i]);
                default -> vrij ? 0xFFFFFFFF : WEG;
            };
            case AARDE -> a(vrij ? BRUIN_AARDE[i] : GRIJS_AARDE[i]);
            case BLAD -> switch (laag) {
                case 0 -> a(vrij ? 0x8C6E50 : GRIJS_TAK[i]);
                case 1 -> vrij ? a(i == 3 ? 0x4E9E36 : 0x62B23E) : WEG;
                default -> vrij ? 0xFFFFFFFF : WEG;
            };
            case BLOEM -> laag == 0 ? a(vrij ? 0x58A83A : 0x9C988E) : a(vrij ? BLOEM[k & 3] : 0xB4B0B4);
            case GEWAS -> laag == 0 ? a(vrij ? 0x74B446 : 0xA29D90) : vrij ? a(GEWAS[k & 3]) : WEG;
            case VERF -> a(vrij ? HUIS[k & 15] : GRIJS_PLEISTER[i]);
            case DAK, DAK_PLAAT -> a(vrij ? DAK[k & 7] : GRIJS_DAK[i]);
            case LEIDING -> laag == 0 ? a(vrij ? 0xB8B0A8 : GRIJS_BUIS[i]) : vrij ? 0xFFFFFFFF : WEG;
        };
    }

    /** How many tint layers this kind has. */
    public static int lagen(Soort s) {
        return switch (s) {
            case GRAS, BLAD -> 3;
            case BLOEM, GEWAS, LEIDING -> 2;
            default -> 1;
        };
    }

    /** The colour of gate n's ring (ster light blue, wijsvinger lilac, kaas gold, duim orange). */
    public static final int[] RINGKLEUR = {0x8FD8FF, 0xC9A0FF, 0xFFD34A, 0xFF9A3A};
}
