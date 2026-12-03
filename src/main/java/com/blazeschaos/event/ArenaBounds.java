package com.blazeschaos.event;

import com.blazeschaos.game.GameInstance;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Playable arena coverage — always the configured WorldBorder (square),
 * never a smaller inner circle that leaves edge safe-zones.
 */
public final class ArenaBounds {

    private final World world;
    private final int minX;
    private final int maxX;
    private final int minZ;
    private final int maxZ;
    private final int minY;
    private final int maxY;
    private final double centerX;
    private final double centerZ;
    private final double halfSize;

    private ArenaBounds(@NotNull World world, int minX, int maxX, int minZ, int maxZ, int minY, int maxY,
                        double centerX, double centerZ, double halfSize) {
        this.world = world;
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
        this.minY = minY;
        this.maxY = maxY;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.halfSize = halfSize;
    }

    public static @Nullable ArenaBounds of(@NotNull GameInstance game) {
        World world = game.getInstanceWorld();
        if (world == null) {
            return null;
        }
        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        if (center.getWorld() == null) {
            Location spawn = game.centerLocation();
            if (spawn != null) {
                center = spawn;
            }
        }
        double size = Math.max(16.0, border.getSize());
        double half = size / 2.0;
        int minX = (int) Math.floor(center.getX() - half) + 1;
        int maxX = (int) Math.floor(center.getX() + half) - 1;
        int minZ = (int) Math.floor(center.getZ() - half) + 1;
        int maxZ = (int) Math.floor(center.getZ() + half) - 1;
        if (maxX < minX) {
            minX = center.getBlockX() - 8;
            maxX = center.getBlockX() + 8;
        }
        if (maxZ < minZ) {
            minZ = center.getBlockZ() - 8;
            maxZ = center.getBlockZ() + 8;
        }
        return new ArenaBounds(world, minX, maxX, minZ, maxZ,
                world.getMinHeight() + 1, world.getMaxHeight() - 2,
                center.getX(), center.getZ(), half);
    }

    public @NotNull World world() {
        return world;
    }

    public int minX() {
        return minX;
    }

    public int maxX() {
        return maxX;
    }

    public int minZ() {
        return minZ;
    }

    public int maxZ() {
        return maxZ;
    }

    public int minY() {
        return minY;
    }

    public int maxY() {
        return maxY;
    }

    public int width() {
        return maxX - minX + 1;
    }

    public int depth() {
        return maxZ - minZ + 1;
    }

    public boolean contains(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    public boolean containsBorder(@NotNull Location location) {
        if (location.getWorld() != world) {
            return false;
        }
        return Math.abs(location.getX() - centerX) < halfSize - 0.5
                && Math.abs(location.getZ() - centerZ) < halfSize - 0.5;
    }

    public @NotNull Block block(int x, int y, int z) {
        return world.getBlockAt(x, y, z);
    }

    /**
     * Iterate every column in the WorldBorder square. Caller must stay on the main thread.
     */
    public void forEachColumn(@NotNull ColumnConsumer consumer) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                consumer.accept(x, z);
            }
        }
    }

    public void forEachColumnBatched(int offset, int limit, @NotNull ColumnConsumer consumer) {
        int index = 0;
        int remaining = limit;
        for (int x = minX; x <= maxX && remaining > 0; x++) {
            for (int z = minZ; z <= maxZ && remaining > 0; z++) {
                if (index++ < offset) {
                    continue;
                }
                consumer.accept(x, z);
                remaining--;
            }
        }
    }

    public int columnCount() {
        return width() * depth();
    }

    public int randomX() {
        return minX + (int) (Math.random() * Math.max(1, width()));
    }

    public int randomZ() {
        return minZ + (int) (Math.random() * Math.max(1, depth()));
    }

    @FunctionalInterface
    public interface ColumnConsumer {
        void accept(int x, int z);
    }
}
