package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class ExplosiveBlocksEvent extends ChaosEvent {

    public ExplosiveBlocksEvent() {
        super("explosive-blocks", "Explosive Blocks");
    }

    @Override
    public void start(@NotNull GameInstance game) {
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (tick % Math.max(10, scaledInterval(game, settingInt("interval-ticks", 30))) != 0) {
            return;
        }
        ArenaBounds bounds = ArenaBounds.of(game);
        List<Player> alive = game.getAlivePlayers();
        if (bounds == null || alive.isEmpty()) {
            return;
        }
        int count = scaledCount(game, settingInt("count", 3));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            Player target = alive.get(random.nextInt(alive.size()));
            Block block = target.getLocation().add(random.nextInt(-5, 6), random.nextInt(-1, 2), random.nextInt(-5, 6)).getBlock();
            if (!block.getType().isSolid() || block.getType() == Material.BEDROCK) {
                continue;
            }
            game.tempBlocks().record(block);
            block.setType(Material.AIR, false);
            TNTPrimed tnt = block.getWorld().spawn(block.getLocation().add(0.5, 0.2, 0.5), TNTPrimed.class);
            tnt.setFuseTicks(settingInt("fuse-ticks", 35));
            tnt.setYield((float) (settingDouble("power", 2.2) * explosionScale(game)));
            game.trackEntity(tnt);
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
    }
}
