package com.blazeschaos.game;

import com.blazeschaos.BlazesChaosPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Set;

/**
 * 15 / 20 minute match pacing. Keeps Solo Survival and PvP games playable
 * for the full clock instead of collapsing in the first few minutes.
 */
public final class MatchPacing {

    public enum Phase {
        EARLY, MID, LATE, FINAL
    }

    private static final Set<String> EARLY_BLOCKED = Set.of(
            "lava-flood", "lava-rising", "rising-void", "meteor-shower", "tnt-rain",
            "explosive-blocks", "random-explosions", "volcano", "wither-curse",
            "disappearing-platforms", "falling-anvils", "anvil-rain",
            "random-fireballs", "lava-geysers", "double-chaos"
    );

    private static final Set<String> MID_BLOCKED = Set.of(
            "rising-void", "lava-flood", "disappearing-platforms"
    );

    private static final Set<String> TERRAIN = Set.of(
            "flood", "water-flood", "lava-rising", "lava-flood", "ice-age",
            "frozen-arena", "block-decay", "disappearing-platforms", "rising-void"
    );

    private MatchPacing() {
    }

    public static int durationMinutes(@NotNull BlazesChaosPlugin plugin) {
        int minutes = plugin.getConfig().getInt("match.duration-minutes", 20);
        return Math.max(10, Math.min(45, minutes));
    }

    public static int durationSeconds(@NotNull BlazesChaosPlugin plugin) {
        int fromMatch = durationMinutes(plugin) * 60;
        int win = plugin.getConfig().getInt("solo-survival.win-time-seconds", fromMatch);
        return Math.max(60, Math.max(fromMatch, win > 0 ? win : fromMatch));
    }

    public static int surviveSeconds(@NotNull BlazesChaosPlugin plugin) {
        int win = plugin.getConfig().getInt("solo-survival.win-time-seconds", -1);
        if (win > 0) {
            return win;
        }
        return durationSeconds(plugin);
    }

    public static void setDurationMinutes(@NotNull BlazesChaosPlugin plugin, int minutes) {
        int value = minutes <= 17 ? 15 : 20;
        plugin.getConfig().set("match.duration-minutes", value);
        int seconds = value * 60;
        plugin.getConfig().set("solo-survival.win-time-seconds", seconds);
        plugin.getConfig().set("solo-survival.survive-seconds", seconds);
        int last = deathmatchLastSeconds(plugin);
        plugin.getConfig().set("settings.deathmatch-after-seconds", Math.max(60, seconds - last));
        plugin.saveConfig();
    }

    public static int deathmatchLastSeconds(@NotNull BlazesChaosPlugin plugin) {
        return Math.max(60, plugin.getConfig().getInt("match.deathmatch-last-seconds", 180));
    }

    public static int deathmatchAfterSeconds(@NotNull BlazesChaosPlugin plugin) {
        int duration = surviveSeconds(plugin);
        return Math.max(duration / 2, duration - deathmatchLastSeconds(plugin));
    }

    public static int lives(@NotNull BlazesChaosPlugin plugin) {
        int configured = plugin.getConfig().getInt("solo-survival.lives",
                plugin.getConfig().getInt("match.lives", 3));
        return Math.max(1, Math.min(10, configured));
    }

    public static int restorePerTick(@NotNull BlazesChaosPlugin plugin) {
        return Math.max(80, plugin.getConfig().getInt("match.restore-per-tick", 500));
    }

    public static int maxTempBlocks(@NotNull BlazesChaosPlugin plugin) {
        return Math.max(2000, plugin.getConfig().getInt("match.max-temp-blocks", 40000));
    }

    public static int maxTrackedEntities(@NotNull BlazesChaosPlugin plugin) {
        return Math.max(16, plugin.getConfig().getInt("match.max-tracked-entities", 80));
    }

    public static int carePackageSeconds(@NotNull BlazesChaosPlugin plugin) {
        return Math.max(0, plugin.getConfig().getInt("match.care-package-seconds", 180));
    }

    public static int refillLootPercent(@NotNull BlazesChaosPlugin plugin) {
        return Math.max(0, Math.min(95, plugin.getConfig().getInt("match.refill-loot-at-percent", 50)));
    }

    public static boolean phaseAnnouncements(@NotNull BlazesChaosPlugin plugin) {
        return plugin.getConfig().getBoolean("match.phase-announcements", true);
    }

    public static @NotNull Phase phase(int elapsedSeconds, int durationSeconds) {
        if (durationSeconds <= 0) {
            return Phase.EARLY;
        }
        double progress = elapsedSeconds / (double) durationSeconds;
        if (progress >= 0.75) {
            return Phase.FINAL;
        }
        if (progress >= 0.50) {
            return Phase.LATE;
        }
        if (progress >= 0.25) {
            return Phase.MID;
        }
        return Phase.EARLY;
    }

    public static double intervalMultiplier(@NotNull Phase phase) {
        return switch (phase) {
            case EARLY -> 1.35;
            case MID -> 1.0;
            case LATE -> 0.78;
            case FINAL -> 0.55;
        };
    }

    public static boolean isTerrainEvent(@NotNull String id) {
        return TERRAIN.contains(id.toLowerCase(Locale.ROOT));
    }

    public static boolean shouldBlockEvent(@NotNull BlazesChaosPlugin plugin, @NotNull String id,
                                           @NotNull Phase phase) {
        if (!plugin.getConfig().getBoolean("match.early-lethal-block", true)) {
            return false;
        }
        String key = id.toLowerCase(Locale.ROOT);
        return switch (phase) {
            case EARLY -> EARLY_BLOCKED.contains(key);
            case MID -> MID_BLOCKED.contains(key);
            case LATE, FINAL -> false;
        };
    }

    public static @NotNull String formatClock(int seconds) {
        int safe = Math.max(0, seconds);
        int minutes = safe / 60;
        int rem = safe % 60;
        return minutes + ":" + (rem < 10 ? "0" : "") + rem;
    }

    public static @NotNull String phaseDisplay(@NotNull Phase phase) {
        return switch (phase) {
            case EARLY -> "Early";
            case MID -> "Mid";
            case LATE -> "Late";
            case FINAL -> "Final";
        };
    }
}
