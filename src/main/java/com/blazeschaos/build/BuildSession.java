package com.blazeschaos.build;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

public final class BuildSession {

    public record Change(@NotNull Location location, @NotNull BlockData before, @NotNull BlockData after) {
    }

    private final UUID playerId;
    private final int plotIndex;
    private @Nullable String mapName;
    private final Deque<Change> undo = new ArrayDeque<>();
    private final Deque<Change> redo = new ArrayDeque<>();

    public BuildSession(@NotNull UUID playerId, int plotIndex) {
        this.playerId = playerId;
        this.plotIndex = plotIndex;
        this.mapName = "map-" + playerId.toString().substring(0, 8);
    }

    public @NotNull UUID playerId() {
        return playerId;
    }

    public int plotIndex() {
        return plotIndex;
    }

    public @Nullable String mapName() {
        return mapName;
    }

    public void setMapName(@NotNull String mapName) {
        this.mapName = mapName;
    }

    public void record(@NotNull Location location, @NotNull BlockData before, @NotNull BlockData after) {
        undo.addLast(new Change(location.clone(), before, after));
        while (undo.size() > 80) {
            undo.removeFirst();
        }
        redo.clear();
    }

    public @Nullable Change popUndo() {
        Change change = undo.pollLast();
        if (change != null) {
            redo.addLast(change);
        }
        return change;
    }

    public @Nullable Change popRedo() {
        Change change = redo.pollLast();
        if (change != null) {
            undo.addLast(change);
        }
        return change;
    }
}
