package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class RisingVoidEvent extends ChaosEvent {

    private int currentY;
    private int tickCounter;

    public RisingVoidEvent() {
        super("rising-void", "Rising Void");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        tickCounter = 0;
        int minY = Integer.MAX_VALUE;
        for (Player player : game.getAlivePlayers()) {
            minY = Math.min(minY, player.getLocation().getBlockY());
        }
        ArenaBounds bounds = ArenaBounds.of(game);
        currentY = bounds == null ? minY - 8 : Math.max(bounds.minY(), minY - 8);
        for (Player player : game.getPlayers()) {
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 0.5f, 0.4f);
        }
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        ArenaBounds bounds = ArenaBounds.of(game);
        if (bounds == null) {
            return;
        }
        tickCounter++;
        int interval = scaledInterval(game, settingInt("rise-interval-ticks", 35));
        if (tickCounter % Math.max(5, interval) != 0) {
            return;
        }
        currentY++;
        if (currentY >= bounds.maxY() - 8) {
            return;
        }
        int y = currentY;
        bounds.forEachColumn((x, z) -> {
            Block block = bounds.block(x, y, z);
            if (block.getType().isSolid() && block.getType() != Material.BEDROCK) {
                game.blockBatcher().enqueue(game.tempBlocks(), block, Material.AIR);
            }
        });
        for (Player player : game.getAlivePlayers()) {
            if (player.getLocation().getBlockY() <= currentY) {
                player.damage(settingDouble("void-damage", 4.0) * damageScale(game));
            }
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        if (settingBool("cleanup", true) && game.getInstanceWorld() != null) {
            game.tempBlocks().restoreAll(game.getInstanceWorld());
        }
        game.blockBatcher().clear();
    }
}
