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
 * Water flood covering the entire WorldBorder playable area (no edge safe-zones).
 */
public final class FloodEvent extends ChaosEvent {

    private int currentY;
    private int tickCounter;
    private int riseInterval;
    private int columnOffset;
    private int targetY;

    public FloodEvent() {
        this("flood", "Water Flood");
    }

    public FloodEvent(@NotNull String id, @NotNull String displayName) {
        super(id, displayName);
    }

    @Override
    public void start(@NotNull GameInstance game) {
        tickCounter = 0;
        columnOffset = 0;
        riseInterval = scaledInterval(game, settingInt("rise-interval-ticks", 30));
        ArenaBounds bounds = ArenaBounds.of(game);
        int minY = Integer.MAX_VALUE;
        for (Player player : game.getAlivePlayers()) {
            minY = Math.min(minY, player.getLocation().getBlockY());
        }
        World world = game.getInstanceWorld();
        if (minY == Integer.MAX_VALUE && world != null) {
            minY = world.getMinHeight() + 5;
        }
        currentY = Math.max(world == null ? minY : world.getMinHeight() + 1, minY + settingInt("start-y-offset", -4));
        targetY = currentY + Math.max(4, scaledCount(game, settingInt("max-layers", 12)));
        if (bounds != null) {
            targetY = Math.min(targetY, bounds.maxY() - 4);
        }
        playCue(game, Sound.AMBIENT_UNDERWATER_ENTER);
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        ArenaBounds bounds = ArenaBounds.of(game);
        if (bounds == null) {
            return;
        }
        game.blockBatcher().setPerTick(settingInt("blocks-per-tick", 1200));
        tickCounter++;
        int speed = Math.max(4, (int) Math.round(riseInterval / Math.max(0.5, game.plugin().difficultyManager()
                .riseSpeedMultiplier() * game.plugin().difficultyManager().progressiveSpeed(game.getGameSeconds()))));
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
            if (block.getType().isAir() || block.getType() == Material.WATER) {
                game.blockBatcher().enqueue(game.tempBlocks(), block, Material.WATER);
            }
        });
        if (settingBool("particles", true)) {
            for (Player player : game.getAlivePlayers()) {
                player.spawnParticle(Particle.FALLING_WATER, player.getLocation().add(0, 1.5, 0), 8, 0.4, 0.4, 0.4, 0.01);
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

    private void playCue(@NotNull GameInstance game, @NotNull Sound sound) {
        if (!settingBool("sounds", true)) {
            return;
        }
        for (Player player : game.getPlayers()) {
            player.playSound(player.getLocation(), sound, 0.7f, 0.8f);
        }
    }
}
