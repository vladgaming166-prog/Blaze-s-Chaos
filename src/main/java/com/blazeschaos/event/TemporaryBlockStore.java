package com.blazeschaos.event;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Records original block states so chaos events can restore the arena.
 * Main-thread only.
 */
public final class TemporaryBlockStore {

    private final Map<Long, BlockData> originals = new LinkedHashMap<>();

    public void record(@NotNull Block block) {
        long key = pack(block.getX(), block.getY(), block.getZ());
        originals.putIfAbsent(key, block.getBlockData().clone());
    }

    public void set(@NotNull Block block, @NotNull Material material) {
        record(block);
        block.setType(material, false);
    }

    public void set(@NotNull Block block, @NotNull BlockData data) {
        record(block);
        block.setBlockData(data, false);
    }

    public int size() {
        return originals.size();
    }

    public void clear() {
        originals.clear();
    }

    /**
     * Restore up to {@code max} blocks; returns remaining unrestored count.
     */
    public int restoreBatch(@NotNull World world, int max) {
        int done = 0;
        Iterator<Map.Entry<Long, BlockData>> iterator = originals.entrySet().iterator();
        while (iterator.hasNext() && done < max) {
            Map.Entry<Long, BlockData> entry = iterator.next();
            int x = unpackX(entry.getKey());
            int y = unpackY(entry.getKey());
            int z = unpackZ(entry.getKey());
            if (world.isChunkLoaded(x >> 4, z >> 4)) {
                world.getBlockAt(x, y, z).setBlockData(entry.getValue(), false);
            }
            iterator.remove();
            done++;
        }
        return originals.size();
    }

    public void restoreAll(@NotNull World world) {
        restoreBatch(world, Integer.MAX_VALUE);
    }

    public @NotNull List<long[]> keysSnapshot() {
        List<long[]> out = new ArrayList<>();
        for (Long key : originals.keySet()) {
            out.add(new long[]{key});
        }
        return out;
    }

    public static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    public static int unpackX(long key) {
        int x = (int) (key >> 38) & 0x3FFFFFF;
        if ((x & 0x2000000) != 0) {
            x |= ~0x3FFFFFF;
        }
        return x;
    }

    public static int unpackZ(long key) {
        int z = (int) (key >> 12) & 0x3FFFFFF;
        if ((z & 0x2000000) != 0) {
            z |= ~0x3FFFFFF;
        }
        return z;
    }

    public static int unpackY(long key) {
        int y = (int) (key & 0xFFF);
        if ((y & 0x800) != 0) {
            y |= ~0xFFF;
        }
        return y;
    }
}
