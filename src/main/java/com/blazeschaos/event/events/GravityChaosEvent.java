package com.blazeschaos.event.events;

import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public final class GravityChaosEvent extends ChaosEvent {

    private boolean low;

    public GravityChaosEvent() {
        super("gravity-chaos", "Gravity Chaos");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        low = true;
        apply(game);
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (tick % Math.max(40, settingInt("swap-interval-ticks", 80)) == 0) {
            low = !low;
            apply(game);
        }
        if (!low) {
            for (Player player : game.getAlivePlayers()) {
                player.setVelocity(player.getVelocity().add(new Vector(0, -0.08, 0)));
            }
        }
    }

    private void apply(@NotNull GameInstance game) {
        double gravity = low ? settingDouble("low-gravity", 0.04) : settingDouble("high-gravity", 0.12);
        for (Player player : game.getAlivePlayers()) {
            AttributeInstance attr = player.getAttribute(Attribute.GRAVITY);
            if (attr != null) {
                attr.setBaseValue(gravity);
            }
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        for (Player player : game.getAlivePlayers()) {
            AttributeInstance attr = player.getAttribute(Attribute.GRAVITY);
            if (attr != null) {
                attr.setBaseValue(0.08);
            }
        }
    }
}
