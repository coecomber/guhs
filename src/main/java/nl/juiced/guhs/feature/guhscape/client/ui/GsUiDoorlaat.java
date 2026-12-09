package nl.juiced.guhs.feature.guhscape.client.ui;

/**
 * Guhscape ui: a marker for a Screen that is open while you PLAY Guhscape (e.g. kern's point-and-click screen, if kern uses a
 * Screen for its free cursor). With such a screen open the interface keeps working: a click on the interface is taken by the ui
 * (InputEvent.MouseButton.Pre, before the screen sees it); every other click goes on to the screen. Any other screen (chat,
 * pause, a shop) sits above the interface and gets all clicks. Without a screen (cursor released) it works the same.
 */
public interface GsUiDoorlaat {
}
