package nl.juiced.guhs.feature.vadskracht;

/**
 * (1.11 survival) A knoop that only wants to know whether its net runs: it gives nothing and asks nothing (a copper pipe that
 * glows, a gear that turns, a gauge). Its net tells it like a consumer ({@link VadsVerbruiker#vadsStroom}), but the hover
 * readout does not call it "switched off" and it never counts in the demand.
 */
public interface VadsKijker extends VadsKnoop {
    /** The net started or stopped. Called when the answer changes and once after load; only remember it. */
    void vadsStroom(boolean aan);
}
