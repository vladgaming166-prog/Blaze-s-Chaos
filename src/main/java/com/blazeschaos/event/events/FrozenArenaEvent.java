package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

public final class FrozenArenaEvent extends ChaosEvent {

    private int columnOffset;

    public FrozenArenaEvent() {
        super("frozen-arena", "Frozen Arena");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        columnOffset = 0;
        for (Player player : game.getAlivePlayers()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, getDurationSeconds() * 20, 1, false, false, true));
        }
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        ArenaBounds bounds = ArenaBounds.of(game);
        if (bounds == null) {
            return;
        }
        int batch = settingInt("columns-per-tick", 80);
        int yBase = game.getAlivePlayers().isEmpty()
                ? bounds.minY() + 10
                : game.getAlivePlayers().getFirst().getLocation().getBlockY();
        bounds.forEachColumnBatched(columnOffset, batch, (x, z) -> {
            for (int dy = -1; dy <= 1; dy++) {
                Block block = bounds.block(x, yBase + dy, z);
                if (block.getType().isSolid() && block.getType() != Material.PACKED_ICE
                        && block.getType() != Material.BEDROCK) {
                    game.blockBatcher().enqueue(game.tempBlocks(), block, Material.PACKED_ICE);
                }
                Block water = bounds.block(x, yBase + dy, z);
                if (water.getType() == Material.WATER) {
                    game.blockBatcher().enqueue(game.tempBlocks(), water, Material.ICE);
                }
            }
        });
        columnOffset += batch;
        if (columnOffset >= bounds.columnCount()) {
            columnOffset = 0;
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        for (Player player : game.getAlivePlayers()) {
            player.removePotionEffect(PotionEffectType.SLOWNESS);
        }
        if (settingBool("cleanup", true) && game.getInstanceWorld() != null) {
            game.tempBlocks().restoreAll(game.getInstanceWorld());
        }
    }
}
