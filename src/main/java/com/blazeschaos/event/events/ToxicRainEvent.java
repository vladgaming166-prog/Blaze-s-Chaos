package com.blazeschaos.event.events;

import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

public final class ToxicRainEvent extends ChaosEvent {

    public ToxicRainEvent() {
        super("toxic-rain", "Toxic Rain");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        if (game.getInstanceWorld() != null) {
            game.getInstanceWorld().setStorm(true);
        }
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (tick % 20 != 0) {
            return;
        }
        double damage = settingDouble("damage", 1.5) * damageScale(game);
        for (Player player : game.getAlivePlayers()) {
            if (player.getLocation().getBlock().getLightFromSky() > 8) {
                player.damage(damage);
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60, 0, false, true, true));
                player.spawnParticle(Particle.FALLING_SPORE_BLOSSOM, player.getEyeLocation(), 6, 0.4, 0.4, 0.4, 0.01);
            }
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        if (game.getInstanceWorld() != null) {
            game.getInstanceWorld().setStorm(false);
        }
        for (Player player : game.getAlivePlayers()) {
            player.removePotionEffect(PotionEffectType.POISON);
        }
    }
}
