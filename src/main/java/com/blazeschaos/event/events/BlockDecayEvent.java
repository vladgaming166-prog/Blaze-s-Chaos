package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;

public final class BlockDecayEvent extends ChaosEvent {

    public BlockDecayEvent() {
        super("block-decay", "Block Decay");
    }

    @Override
    public void start(@NotNull GameInstance game) {
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (tick % Math.max(5, scaledInterval(game, settingInt("interval-ticks", 10))) != 0) {
            return;
        }
        ArenaBounds bounds = ArenaBounds.of(game);
        if (bounds == null) {
            return;
        }
        int count = scaledCount(game, settingInt("blocks-per-pulse", 18));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            int x = bounds.randomX();
            int z = bounds.randomZ();
            int y;
            if (!game.getAlivePlayers().isEmpty()) {
                Player near = game.getAlivePlayers().get(random.nextInt(game.getAlivePlayers().size()));
                y = near.getLocation().getBlockY() + random.nextInt(-2, 3);
                if (random.nextBoolean()) {
                    x = near.getLocation().getBlockX() + random.nextInt(-6, 7);
                    z = near.getLocation().getBlockZ() + random.nextInt(-6, 7);
                }
            } else {
                y = bounds.minY() + 8;
            }
            Block block = bounds.block(x, y, z);
            if (block.getType().isSolid() && block.getType() != Material.BEDROCK) {
                game.blockBatcher().enqueue(game.tempBlocks(), block, Material.AIR);
            }
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        if (settingBool("cleanup", true) && game.getInstanceWorld() != null) {
            game.tempBlocks().restoreAll(game.getInstanceWorld());
        }
    }
}
