package com.blazeschaos.cosmetics;

import com.blazeschaos.BlazesChaosPlugin;
import com.blazeschaos.database.PlayerStats;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Vanilla-only victory / elimination cosmetics. Never grants gameplay advantages.
 */
public final class CosmeticEffectManager {

    private final BlazesChaosPlugin plugin;

    public CosmeticEffectManager(@NotNull BlazesChaosPlugin plugin) {
        this.plugin = plugin;
    }

    public void playVictory(@NotNull Player player) {
        play(player, selected(player, "victory"), "cosmetics.victory", Particle.TOTEM_OF_UNDYING,
                Sound.UI_TOAST_CHALLENGE_COMPLETE);
    }

    public void playElimination(@NotNull Player player) {
        play(player, selected(player, "elimination"), "cosmetics.elimination", Particle.SMOKE,
                Sound.ENTITY_WITHER_SPAWN);
    }

    public @Nullable String selected(@NotNull Player player, @NotNull String category) {
        PlayerStats stats = plugin.database().getStats(player.getUniqueId(), player.getName());
        String prefix = category.toLowerCase(Locale.ROOT) + ":";
        for (String entry : stats.selectedCosmetics()) {
            if (entry.startsWith(prefix)) {
                return entry.substring(prefix.length());
            }
        }
        return plugin.getConfig().getString("cosmetics." + category + ".default", "default");
    }

    private void play(@NotNull Player player, @Nullable String id, @NotNull String path,
                      @NotNull Particle fallbackParticle, @NotNull Sound fallbackSound) {
        if (!plugin.getConfig().getBoolean("cosmetics.enabled", true)) {
            return;
        }
        ConfigurationSection section = plugin.getConfig().getConfigurationSection(path + ".effects." + (id == null ? "default" : id));
        Location loc = player.getLocation().add(0, 1, 0);
        Particle particle = fallbackParticle;
        Sound sound = fallbackSound;
        int count = 40;
        if (section != null) {
            try {
                particle = Particle.valueOf(section.getString("particle", fallbackParticle.name()).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
            try {
                sound = Sound.valueOf(section.getString("sound", fallbackSound.name()).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
            count = Math.max(1, section.getInt("count", count));
        }
        try {
            if (particle == Particle.DUST) {
                player.getWorld().spawnParticle(particle, loc, count, 0.6, 0.8, 0.6, 0.02,
                        new Particle.DustOptions(Color.fromRGB(255, 80, 40), 1.2f));
            } else {
                player.getWorld().spawnParticle(particle, loc, count, 0.6, 0.8, 0.6, 0.08);
            }
        } catch (Throwable ignored) {
            player.getWorld().spawnParticle(Particle.FLAME, loc, count, 0.4, 0.5, 0.4, 0.02);
        }
        player.playSound(loc, sound, 1.0f, 1.0f);
    }
}
