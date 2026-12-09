package nl.juiced.guhs.feature.guhscape.client;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;

/**
 * One line of the right-click menu ({@link GsContextMenu}): the action in white ("Hakken"), the target in its colour ("Boom";
 * colour it yourself, e.g. {@code Component.literal("Kip").withColor(0xFFFF00)}, else it is orange) and what a click does.
 */
public record GsMenuRegel(Component actie, @Nullable Component doel, Runnable doe) {
    /** The whole line as shown ("Hakken Boom"). */
    public Component tekst() {
        if (doel == null) {
            return actie;
        }
        Component d = doel.getStyle().getColor() == null ? doel.copy().withColor(GsContextMenu.DOEL_KLEUR) : doel;
        return actie.copy().append(" ").append(d);
    }
}
