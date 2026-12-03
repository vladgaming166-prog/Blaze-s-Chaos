package com.blazeschaos.util;

import com.blazeschaos.BlazesChaosPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Soft ItemsAdder bridge for the Chaos Shard texture only.
 * Custom items are unavailable until ItemsAdderLoadDataEvent — recipes are refreshed then.
 */
public final class ItemsAdderHook {

    public static final String DEFAULT_ID = "blazeschaos:chaos_shard";

    private ItemsAdderHook() {
    }

    public static boolean available() {
        Plugin ia = Bukkit.getPluginManager().getPlugin("ItemsAdder");
        return ia != null && ia.isEnabled();
    }

    public static @NotNull String configuredId(@NotNull BlazesChaosPlugin plugin) {
        String id = plugin.getConfig().getString("solo-survival.shard-item.itemsadder-id", DEFAULT_ID);
        return id == null || id.isBlank() ? DEFAULT_ID : id.trim();
    }

    /**
     * @return ItemsAdder custom stack clone, or null if unavailable / not loaded yet
     */
    public static @Nullable ItemStack customStack(@NotNull String namespacedId) {
        if (!available() || namespacedId.isBlank()) {
            return null;
        }
        try {
            Class<?> customStack = Class.forName("dev.lone.itemsadder.api.CustomStack");
            Object stack = customStack.getMethod("getInstance", String.class).invoke(null, namespacedId);
            if (stack == null) {
                return null;
            }
            Object item = customStack.getMethod("getItemStack").invoke(stack);
            if (item instanceof ItemStack itemStack) {
                return itemStack.clone();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static boolean isCustomItem(@Nullable ItemStack stack, @NotNull String namespacedId) {
        if (stack == null || !available() || namespacedId.isBlank()) {
            return false;
        }
        try {
            Class<?> customStack = Class.forName("dev.lone.itemsadder.api.CustomStack");
            Object wrapped = customStack.getMethod("byItemStack", ItemStack.class).invoke(null, stack);
            if (wrapped == null) {
                return false;
            }
            Object id = customStack.getMethod("getNamespacedID").invoke(wrapped);
            return namespacedId.equalsIgnoreCase(String.valueOf(id));
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static @NotNull ItemStack chaosShardOrFallback(@NotNull BlazesChaosPlugin plugin,
                                                          @NotNull Material fallback) {
        ItemStack custom = customStack(configuredId(plugin));
        if (custom != null) {
            return custom;
        }
        return new ItemStack(fallback);
    }

    public static boolean shardReady(@NotNull BlazesChaosPlugin plugin) {
        return customStack(configuredId(plugin)) != null;
    }

    /**
     * ItemsAdder finishes loading items after its own onEnable. Refresh the shard recipe then.
     */
    public static void hookLoadEvent(@NotNull BlazesChaosPlugin plugin) {
        if (!available()) {
            plugin.getLogger().info("ItemsAdder not installed — Chaos Shard uses vanilla AMETHYST_SHARD.");
            return;
        }
        boolean hooked = false;
        for (String className : new String[]{
                "dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent",
                "dev.lone.itemsadder.api.Events.ItemsAdderFirstLoadEvent"
        }) {
            try {
                Class<?> raw = Class.forName(className);
                if (!Event.class.isAssignableFrom(raw)) {
                    continue;
                }
                @SuppressWarnings("unchecked")
                Class<? extends Event> type = (Class<? extends Event>) raw;
                Bukkit.getPluginManager().registerEvent(type, new Listener() {
                }, EventPriority.NORMAL, (listener, event) -> refreshShard(plugin, "ItemsAdder " + event.getEventName()), plugin, false);
                hooked = true;
                plugin.getLogger().info("Listening for " + className + " to apply Chaos Shard texture.");
            } catch (ClassNotFoundException ignored) {
            } catch (Throwable ex) {
                plugin.getLogger().warning("Could not hook " + className + ": " + ex.getMessage());
            }
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (shardReady(plugin)) {
                refreshShard(plugin, "delayed ItemsAdder check");
            } else if (available()) {
                plugin.getLogger().warning("ItemsAdder is enabled but " + configuredId(plugin)
                        + " is not in its registry yet. Extract BlazesChaos-ItemsAdder-Pack.zip into "
                        + "plugins/ItemsAdder/contents/ then run /iazip and /iareload.");
            }
        }, 80L);
        if (!hooked) {
            plugin.getLogger().warning("ItemsAdder load event not found — will retry the Chaos Shard shortly.");
        }
    }

    public static void refreshShard(@NotNull BlazesChaosPlugin plugin, @NotNull String reason) {
        if (plugin.survivalObjective() == null) {
            return;
        }
        boolean ready = shardReady(plugin);
        plugin.survivalObjective().registerRecipe();
        if (ready) {
            plugin.getLogger().info("Chaos Shard ItemsAdder item ready (" + configuredId(plugin) + ") via " + reason + ".");
        }
    }
}
