package com.blazeschaos.event.events;

import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class RandomEffectsEvent extends ChaosEvent {

    private static final List<PotionEffectType> POOL = List.of(
            PotionEffectType.SPEED, PotionEffectType.SLOWNESS, PotionEffectType.JUMP_BOOST,
            PotionEffectType.NAUSEA, PotionEffectType.BLINDNESS, PotionEffectType.LEVITATION,
            PotionEffectType.GLOWING, PotionEffectType.DARKNESS, PotionEffectType.WEAKNESS
    );

    public RandomEffectsEvent() {
        super("random-effects", "Random Effects");
    }

    @Override
    public void start(@NotNull GameInstance game) {
        apply(game);
    }

    @Override
    public void tick(@NotNull GameInstance game, int tick) {
        if (tick % Math.max(40, settingInt("refresh-ticks", 100)) == 0) {
            apply(game);
        }
    }

    private void apply(@NotNull GameInstance game) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : game.getAlivePlayers()) {
            PotionEffectType type = POOL.get(random.nextInt(POOL.size()));
            player.addPotionEffect(new PotionEffect(type, 120, random.nextInt(0, 2), false, true, true));
        }
    }

    @Override
    public void end(@NotNull GameInstance game) {
        for (Player player : game.getAlivePlayers()) {
            for (PotionEffectType type : POOL) {
                player.removePotionEffect(type);
            }
        }
    }
}
