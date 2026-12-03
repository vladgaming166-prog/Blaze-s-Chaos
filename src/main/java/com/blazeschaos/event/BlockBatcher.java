package com.blazeschaos.event;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Main-thread batched block edits. Never run world APIs off-thread.
 */
public final class BlockBatcher {

    private final Deque<Change> queue = new ArrayDeque<>();
    private int perTick = 800;

    public void setPerTick(int perTick) {
        this.perTick = Math.max(50, perTick);
    }

    public int perTick() {
        return perTick;
    }

    public int queued() {
        return queue.size();
    }

    public void enqueue(@NotNull TemporaryBlockStore store, @NotNull Block block, @NotNull Material material) {
        queue.addLast(new Change(store, block.getWorld(), block.getX(), block.getY(), block.getZ(), material));
    }

    public void enqueue(@NotNull TemporaryBlockStore store, @NotNull World world,
                        int x, int y, int z, @NotNull Material material) {
        queue.addLast(new Change(store, world, x, y, z, material));
    }

    public void tick() {
        int n = 0;
        while (n < perTick && !queue.isEmpty()) {
            Change change = queue.pollFirst();
            if (change == null) {
                break;
            }
            if (!change.world.isChunkLoaded(change.x >> 4, change.z >> 4)) {
                continue;
            }
            Block block = change.world.getBlockAt(change.x, change.y, change.z);
            if (block.getType() != change.material) {
                change.store.set(block, change.material);
            }
            n++;
        }
    }

    public void flush() {
        int safety = 0;
        while (!queue.isEmpty() && safety++ < 50) {
            tick();
        }
        queue.clear();
    }

    public void clear() {
        queue.clear();
    }

    private record Change(@NotNull TemporaryBlockStore store, @NotNull World world,
                          int x, int y, int z, @NotNull Material material) {
    }
}
