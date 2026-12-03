package com.blazeschaos.event.events;

import com.blazeschaos.event.ArenaBounds;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Lethal anvil rain. A successful hit eliminates the player regardless of armor.
 */
public final class FallingAnvilsEvent extends ChaosEvent {

    private int tickCounter;
    private final List<FallingBlock> spawned = new ArrayList<>();

    public FallingAnvilsEvent() {
        this("falling-anvils", "Anvil Rain");
    }

    public FallingAnvilsEvent(@NotNull String id, @NotNull String displayName) {
        super(id, displayName);
    }

    @Override
    public void start(@NotNull GameInstance game) {
        tickCounter = 0;
        spawned.clear();
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        int interval = scaledInterval(game, settingInt("interval-ticks", 20));
        tickCounter++;
        if (tickCounter % Math.max(5, interval) != 0) {
            return;
        }
        int amount = Math.max(1, scaledCount(game, settingInt("amount", 4)));
        List<Player> alive = game.getAlivePlayers();
        if (alive.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        ArenaBounds bounds = ArenaBounds.of(game);
        for (int i = 0; i < amount; i++) {
            Location loc;
            if (settingBool("cover-arena", true) && bounds != null && random.nextBoolean()) {
                loc = new Location(bounds.world(), bounds.randomX() + 0.5,
                        Math.min(bounds.maxY() - 2, alive.getFirst().getLocation().getBlockY() + random.nextInt(10, 18)),
                        bounds.randomZ() + 0.5);
            } else {
                Player target = alive.get(random.nextInt(alive.size()));
                loc = target.getLocation().add(random.nextInt(-4, 5), random.nextInt(10, 18), random.nextInt(-4, 5));
            }
            if (loc.getWorld() == null) {
                continue;
            }
            FallingBlock anvil = loc.getWorld().spawnFallingBlock(loc, Material.ANVIL.createBlockData());
            anvil.setHurtEntities(true);
            anvil.setDropItem(false);
            anvil.getPersistentDataContainer().set(lethalKey(game), PersistentDataType.BYTE, (byte) 1);
            game.trackEntity(anvil);
            spawned.add(anvil);
        }
        spawned.removeIf(block -> block == null || !block.isValid());
    }

    @Override
    public void onPlayerDamage(@NotNull GameInstance game, @NotNull Player victim,
                               @NotNull EntityDamageEvent event) {
        if (!isLethalAnvil(game, event)) {
            return;
        }
        event.setDamage(10_000);
        event.setCancelled(false);
        if (game.isAlive(victim.getUniqueId()) && !game.isInGrace(victim.getUniqueId())) {
            game.eliminate(victim, null);
        }
    }

    private boolean isLethalAnvil(@NotNull GameInstance game, @NotNull EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALLING_BLOCK) {
            return true;
        }
        if (event instanceof EntityDamageByEntityEvent byEntity) {
            Entity damager = byEntity.getDamager();
            if (damager instanceof FallingBlock falling) {
                return falling.getBlockData().getMaterial() == Material.ANVIL
                        || falling.getPersistentDataContainer().has(lethalKey(game), PersistentDataType.BYTE);
            }
        }
        return false;
    }

    private @NotNull NamespacedKey lethalKey(@NotNull GameInstance game) {
        return new NamespacedKey(game.plugin(), "lethal_anvil");
    }

    @Override
    public void end(@NotNull GameInstance game) {
        Iterator<FallingBlock> iterator = spawned.iterator();
        while (iterator.hasNext()) {
            FallingBlock block = iterator.next();
            if (block != null && block.isValid()) {
                block.remove();
            }
            iterator.remove();
        }
        spawned.clear();
        World world = game.getInstanceWorld();
        if (world != null && settingBool("cleanup", true)) {
            ArenaBounds bounds = ArenaBounds.of(game);
            if (bounds != null) {
                bounds.forEachColumn((x, z) -> {
                    for (int y = bounds.minY(); y <= bounds.maxY(); y += 4) {
                        Block b = bounds.block(x, y, z);
                        if (isAnvil(b.getType())) {
                            game.tempBlocks().set(b, Material.AIR);
                        }
                    }
                });
            }
        }
    }

    private boolean isAnvil(@NotNull Material type) {
        return type == Material.ANVIL || type == Material.CHIPPED_ANVIL || type == Material.DAMAGED_ANVIL;
    }
}
