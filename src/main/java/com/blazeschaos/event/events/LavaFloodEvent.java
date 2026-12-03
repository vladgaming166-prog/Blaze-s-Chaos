package com.blazeschaos.event.events;

/** Distinct event id that uses the same full-arena lava flood mechanics. */
public final class LavaFloodEvent extends LavaRisingEvent {

    public LavaFloodEvent() {
        super("lava-flood", "Lava Flood");
    }
}
