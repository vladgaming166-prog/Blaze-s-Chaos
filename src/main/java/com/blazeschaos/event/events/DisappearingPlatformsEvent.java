package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;

public final class DisappearingPlatformsEvent extends ChaosEvent {

    public DisappearingPlatformsEvent() {
        super("disappearing-platforms", "Disappearing Platforms");
    }

    @Override
    public void start(@NotNull GameInstance game) {
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (tick % Math.max(10, scaledInterval(game, settingInt("interval-ticks", 25))) != 0) {
            return;
        }
        ArenaBounds bounds = ArenaBounds.of(game);
        if (bounds == null) {
            return;
        }
        int holes = scaledCount(game, settingInt("holes", 6));
        int radius = settingInt("hole-radius", 1);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < holes; i++) {
            int cx;
            int cz;
            int cy;
            if (!game.getAlivePlayers().isEmpty() && random.nextBoolean()) {
                Player p = game.getAlivePlayers().get(random.nextInt(game.getAlivePlayers().size()));
                cx = p.getLocation().getBlockX() + random.nextInt(-8, 9);
                cz = p.getLocation().getBlockZ() + random.nextInt(-8, 9);
                cy = p.getLocation().getBlockY() - 1;
            } else {
                cx = bounds.randomX();
                cz = bounds.randomZ();
                cy = bounds.minY() + 12;
            }
            for (int x = cx - radius; x <= cx + radius; x++) {
                for (int z = cz - radius; z <= cz + radius; z++) {
                    Block block = bounds.block(x, cy, z);
                    if (block.getType().isSolid() && block.getType() != Material.BEDROCK) {
                        game.blockBatcher().enqueue(game.tempBlocks(), block, Material.AIR);
                    }
                }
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
