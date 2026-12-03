package com.blazeschaos.event.events;

import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.jetbrains.annotations.NotNull;

/**
 * Meta-event: starts a combined compatible chaos pair. Actual pairing is
 * handled by GameInstance combined-chaos logic; this event also forces a second wave.
 */
public final class DoubleChaosEvent extends ChaosEvent {

    public DoubleChaosEvent() {
        super("double-chaos", "Double Chaos");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        game.forceCombinedChaos();
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
    }

    @Override
    public void end(@NotNull GameInstance game) {
    }
}
