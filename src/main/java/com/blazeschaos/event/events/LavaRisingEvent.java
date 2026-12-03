package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Lava flood covering the entire WorldBorder — no edge safe-zones.
 */
public class LavaRisingEvent extends ChaosEvent {

    private int currentY;
    private int tickCounter;
    private int riseInterval;
    private int targetY;

    public LavaRisingEvent() {
        this("lava-rising", "Lava Flood");
    }

    public LavaRisingEvent(@NotNull String id, @NotNull String displayName) {
        super(id, displayName);
    }

    @Override
    public void start(@NotNull GameInstance game) {
        tickCounter = 0;
        riseInterval = scaledInterval(game, settingInt("rise-interval-ticks", 40));
        ArenaBounds bounds = ArenaBounds.of(game);
        int minY = Integer.MAX_VALUE;
        for (Player player : game.getAlivePlayers()) {
            minY = Math.min(minY, player.getLocation().getBlockY());
        }
        World world = game.getInstanceWorld();
        if (minY == Integer.MAX_VALUE && world != null) {
            minY = world.getMinHeight() + 5;
        }
        currentY = minY + settingInt("start-y-offset", -6);
        if (world != null) {
            currentY = Math.max(world.getMinHeight() + 1, currentY);
        }
        targetY = currentY + Math.max(3, scaledCount(game, settingInt("max-layers", 10)));
        if (bounds != null) {
            targetY = Math.min(targetY, bounds.maxY() - 6);
        }
        if (settingBool("sounds", true)) {
            for (Player player : game.getPlayers()) {
                player.playSound(player.getLocation(), Sound.BLOCK_LAVA_AMBIENT, 0.8f, 0.6f);
            }
        }
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        ArenaBounds bounds = ArenaBounds.of(game);
        if (bounds == null) {
            return;
        }
        game.blockBatcher().setPerTick(settingInt("blocks-per-tick", 900));
        tickCounter++;
        int speed = Math.max(5, (int) Math.round(riseInterval / Math.max(0.5,
                game.plugin().difficultyManager().riseSpeedMultiplier()
                        * game.plugin().difficultyManager().progressiveSpeed(game.getGameSeconds()))));
        if (tickCounter % speed != 0) {
            return;
        }
        if (currentY >= targetY) {
            return;
        }
        currentY++;
        int y = currentY;
        bounds.forEachColumn((x, z) -> {
            Block block = bounds.block(x, y, z);
            if (block.getType().isAir() || block.isLiquid()) {
                game.blockBatcher().enqueue(game.tempBlocks(), block, Material.LAVA);
            }
        });
        if (settingBool("particles", true)) {
            for (Player player : game.getAlivePlayers()) {
                player.spawnParticle(Particle.LAVA, player.getLocation(), 4, 0.3, 0.2, 0.3, 0.01);
            }
        }
        double dmg = settingDouble("damage", 1.0) * damageScale(game);
        if (dmg > 0) {
            for (Player player : game.getAlivePlayers()) {
                Block at = player.getLocation().getBlock();
                if (at.getType() == Material.LAVA || at.getRelative(0, -1, 0).getType() == Material.LAVA) {
                    player.damage(dmg);
                }
            }
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        if (settingBool("cleanup", true)) {
            World world = game.getInstanceWorld();
            if (world != null) {
                game.tempBlocks().restoreAll(world);
            }
        }
        game.blockBatcher().clear();
    }
}
