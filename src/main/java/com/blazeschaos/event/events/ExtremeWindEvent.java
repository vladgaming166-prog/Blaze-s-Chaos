package com.blazeschaos.event.events;

import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public final class ExtremeWindEvent extends ChaosEvent {

    private Vector wind;

    public ExtremeWindEvent() {
        super("extreme-wind", "Extreme Wind");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        double power = settingDouble("power", 0.35) * knockbackScale(game);
        double angle = Math.random() * Math.PI * 2;
        wind = new Vector(Math.cos(angle) * power, 0.02, Math.sin(angle) * power);
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (wind == null) {
            return;
        }
        for (Player player : game.getAlivePlayers()) {
            player.setVelocity(player.getVelocity().add(wind));
            if (tick % 8 == 0) {
                player.spawnParticle(Particle.CLOUD, player.getLocation(), 3, 0.4, 0.2, 0.4, 0.01);
            }
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        wind = null;
    }
}
