package nl.juiced.guhs.feature.guhscape.muziek;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;

/**
 * Guhscape music: the tracks of Oud-Guhland (guhscape/muziek/MUZIEK.md), in the order of the music list. Each one is a streamed
 * OGG ({@code assets/guhs/sounds/guhscape/muziek/<id>.ogg}) with the sound event {@code guhs:guhscape.muziek.<id>}. The ids are the
 * file names (they stay); the shown titles are in lang ({@code guhscape.muziek.nummer.<id>}, following NAMEN.md) and the hint
 * for a locked one in {@code guhscape.muziek.hint.<id>}.
 * <p>
 * Unlocked from the start (MECHANIEK 15): the login tune and the Guhschool tune. The rest unlock by walking into their area
 * ({@link GsMuziekGebieden}) or later by a quest / boss ({@link GsMuziekServer#ontgrendel}).
 */
public enum GsMuziekNummer {
    INLOGGEN("inloggen", true),
    GUHSCHOOL("guhschool", true),
    KNABBELSTEDE("knabbelstede", false),
    DE_HOOFDSTAD("de_hoofdstad", false),
    BOS_EN_MIJNBERG("bos_en_mijnberg", false),
    DE_KUST("de_kust", false),
    HET_WOESTIJNRANDJE("het_woestijnrandje", false);

    public static final int AANTAL = values().length;

    private final String id;
    private final boolean standaardVrij;

    GsMuziekNummer(String id, boolean standaardVrij) {
        this.id = id;
        this.standaardVrij = standaardVrij;
    }

    public String id() {
        return id;
    }

    /** Unlocked for everyone from the start. */
    public boolean standaardVrij() {
        return standaardVrij;
    }

    /** The sound event's path (in namespace guhs). */
    public String geluid() {
        return "guhscape.muziek." + id;
    }

    public Component titel() {
        return Component.translatable("guhscape.muziek.nummer." + id);
    }

    public Component hint() {
        return Component.translatable("guhscape.muziek.hint." + id);
    }

    @Nullable
    public static GsMuziekNummer van(String id) {
        for (GsMuziekNummer n : values()) {
            if (n.id.equals(id)) {
                return n;
            }
        }
        return null;
    }
}
