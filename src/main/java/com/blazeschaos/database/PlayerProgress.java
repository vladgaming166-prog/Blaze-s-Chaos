package com.blazeschaos.database;

import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class PlayerProgress {

    private final UUID uuid;
    private String name;
    private int xp;
    private int level;
    private int losses;
    private int survivalSeconds;
    private int eventsSurvived;
    private int bestRecordSeconds;
    private @NotNull String highestDifficulty = "NONE";
    private final Set<String> achievements = new HashSet<>();

    public PlayerProgress(@NotNull UUID uuid, @NotNull String name) {
        this.uuid = uuid;
        this.name = name;
        this.level = 1;
    }

    public @NotNull UUID uuid() {
        return uuid;
    }

    public @NotNull String name() {
        return name;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    public int xp() {
        return xp;
    }

    public void setXp(int xp) {
        this.xp = Math.max(0, xp);
        this.level = 1 + this.xp / 100;
    }

    public void addXp(int amount) {
        setXp(this.xp + Math.max(0, amount));
    }

    public int level() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }

    public int losses() {
        return losses;
    }

    public void setLosses(int losses) {
        this.losses = Math.max(0, losses);
    }

    public void addLoss() {
        this.losses++;
    }

    public int survivalSeconds() {
        return survivalSeconds;
    }

    public void addSurvivalSeconds(int seconds) {
        this.survivalSeconds += Math.max(0, seconds);
        if (seconds > bestRecordSeconds) {
            this.bestRecordSeconds = seconds;
        }
    }

    public int eventsSurvived() {
        return eventsSurvived;
    }

    public void addEventsSurvived(int amount) {
        this.eventsSurvived += Math.max(0, amount);
    }

    public int bestRecordSeconds() {
        return bestRecordSeconds;
    }

    public void setBestRecordSeconds(int bestRecordSeconds) {
        this.bestRecordSeconds = Math.max(0, bestRecordSeconds);
    }

    public @NotNull String highestDifficulty() {
        return highestDifficulty;
    }

    public void setHighestDifficulty(@NotNull String difficulty) {
        this.highestDifficulty = difficulty.toUpperCase(Locale.ROOT);
    }

    public @NotNull Set<String> achievements() {
        return achievements;
    }

    public boolean unlockAchievement(@NotNull String id) {
        return achievements.add(id.toLowerCase(Locale.ROOT));
    }
}
