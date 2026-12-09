package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.IdentityHashMap;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * Guhscape ui (client): JourneyMap's minimap (a dev-only runtime mod) off while the Guhscape interface shows, so it does not sit
 * on top of our own minimap; afterwards as it was. By reflection, in the same way as Among Guhs' {@code KaartBlok}; without
 * JourneyMap this quietly does nothing.
 */
final class GsJmStil {
    private static final Map<Object, Boolean> UIT = new IdentityHashMap<>();
    private static boolean kapot;

    private GsJmStil() {
    }

    static void tick(boolean actief) {
        if (!actief) {
            terug();
            return;
        }
        Object props = props();
        if (props == null) {
            return;
        }
        try {
            Object veld = props.getClass().getField("enabled").get(props);
            Object aan = veld.getClass().getMethod("get").invoke(veld);
            if (Boolean.TRUE.equals(aan)) {
                UIT.putIfAbsent(props, Boolean.TRUE);
                veld.getClass().getMethod("set", Boolean.class).invoke(veld, Boolean.FALSE);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            kapot = true;
        }
    }

    static void terug() {
        if (UIT.isEmpty()) {
            return;
        }
        for (Object props : UIT.keySet()) {
            try {
                Object veld = props.getClass().getField("enabled").get(props);
                veld.getClass().getMethod("set", Boolean.class).invoke(veld, Boolean.TRUE);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                kapot = true;
            }
        }
        UIT.clear();
    }

    @Nullable
    private static Object props() {
        if (kapot) {
            return null;
        }
        try {
            Class<?> ui = Class.forName("journeymap.client.ui.UIManager");
            Object manager = ui.getField("INSTANCE").get(null);
            Object minimap = manager == null ? null : ui.getMethod("getMiniMap").invoke(manager);
            return minimap == null ? null : minimap.getClass().getMethod("getCurrentMinimapProperties").invoke(minimap);
        } catch (ClassNotFoundException e) {
            kapot = true;
            return null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            kapot = true;
            return null;
        }
    }
}
