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

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.logging.Level;

/**
 * Soft ItemsAdder bridge for {@code blazeschaos:chaos_shard} only.
 * Pack files are copied in {@link #installContentsPack} during onLoad so ItemsAdder
 * can see them when it scans {@code plugins/ItemsAdder/contents/} on enable.
 */
public final class ItemsAdderHook {

    public static final String DEFAULT_ID = "blazeschaos:chaos_shard";
    public static final String NAMESPACE = "blazeschaos";
    public static final String ITEM_ID = "chaos_shard";

    private static final String[] PACK_FILES = {
            "configs/chaos_shard.yml",
            "textures/item/chaos_shard.png"
    };

    private ItemsAdderHook() {
    }

    public static boolean available() {
        Plugin ia = Bukkit.getPluginManager().getPlugin("ItemsAdder");
        return ia != null && ia.isEnabled();
    }

    public static @NotNull String configuredId(@NotNull BlazesChaosPlugin plugin) {
        String id = plugin.getConfig() == null
                ? DEFAULT_ID
                : plugin.getConfig().getString("solo-survival.shard-item.itemsadder-id", DEFAULT_ID);
        if (id == null || id.isBlank()) {
            return DEFAULT_ID;
        }
        return id.trim();
    }

    /**
     * Copy the shard contents pack into ItemsAdder before it enables.
     * Call from {@code JavaPlugin#onLoad()} (softdepend = our onLoad runs after ItemsAdder onLoad,
     * but before any onEnable).
     */
    public static void installContentsPack(@NotNull BlazesChaosPlugin plugin) {
        Plugin ia = Bukkit.getPluginManager().getPlugin("ItemsAdder");
        File pluginsFolder = plugin.getDataFolder().getParentFile();
        File iaFolder = ia != null ? ia.getDataFolder() : new File(pluginsFolder, "ItemsAdder");
        if (ia == null && !iaFolder.isDirectory()) {
            plugin.getLogger().info("ItemsAdder not present — skip Chaos Shard contents install.");
            return;
        }
        File dest = new File(iaFolder, "contents/" + NAMESPACE);
        int copied = 0;
        for (String relative : PACK_FILES) {
            String resource = "itemsadder/" + NAMESPACE + "/" + relative;
            File out = new File(dest, relative);
            try (InputStream in = plugin.getResource(resource)) {
                if (in == null) {
                    plugin.getLogger().severe("Missing jar resource " + resource
                            + " — cannot install ItemsAdder Chaos Shard pack.");
                    continue;
                }
                File parent = out.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    plugin.getLogger().warning("Could not create " + parent.getAbsolutePath());
                    continue;
                }
                Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
                copied++;
            } catch (Exception ex) {
                plugin.getLogger().log(Level.SEVERE, "Failed to install " + resource, ex);
            }
        }
        plugin.getLogger().info("Installed Chaos Shard ItemsAdder pack (" + copied + "/" + PACK_FILES.length
                + " files) to " + dest.getAbsolutePath()
                + " — item id " + DEFAULT_ID);
        File yml = new File(dest, "configs/chaos_shard.yml");
        File png = new File(dest, "textures/item/chaos_shard.png");
        if (!yml.isFile() || !png.isFile()) {
            plugin.getLogger().severe("ItemsAdder pack incomplete. Expected:");
            plugin.getLogger().severe("  " + yml.getAbsolutePath());
            plugin.getLogger().severe("  " + png.getAbsolutePath());
        }
    }

    public static @Nullable ItemStack customStack(@NotNull String namespacedId) {
        if (!available() || namespacedId.isBlank()) {
            return null;
        }
        try {
            Class<?> customStack = Class.forName("dev.lone.itemsadder.api.CustomStack");
            if (hasIsInRegistry(customStack) && !isInRegistry(customStack, namespacedId)) {
                return null;
            }
            Object stack = customStack.getMethod("getInstance", String.class).invoke(null, namespacedId);
            if (stack == null) {
                return null;
            }
            Object item = customStack.getMethod("getItemStack").invoke(stack);
            if (item instanceof ItemStack itemStack) {
                return itemStack.clone();
            }
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            Bukkit.getLogger().log(Level.WARNING,
                    "[BlazesChaos] ItemsAdder CustomStack.getInstance(" + namespacedId + ") failed: "
                            + cause.getMessage(), cause);
        } catch (Throwable ex) {
            Bukkit.getLogger().log(Level.WARNING,
                    "[BlazesChaos] ItemsAdder API error for " + namespacedId + ": " + ex.getMessage(), ex);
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
        } catch (Throwable ex) {
            Bukkit.getLogger().log(Level.WARNING, "[BlazesChaos] ItemsAdder byItemStack failed: " + ex.getMessage());
        }
        return false;
    }

    public static @NotNull ItemStack chaosShardOrFallback(@NotNull BlazesChaosPlugin plugin,
                                                          @NotNull Material fallback) {
        String id = configuredId(plugin);
        ItemStack custom = customStack(id);
        if (custom != null) {
            return custom;
        }
        return new ItemStack(fallback);
    }

    public static boolean shardReady(@NotNull BlazesChaosPlugin plugin) {
        return customStack(configuredId(plugin)) != null;
    }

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
                }, EventPriority.NORMAL, (listener, event) -> refreshShard(plugin, event.getEventName()), plugin, false);
                hooked = true;
                plugin.getLogger().info("Listening for " + className + " to apply " + DEFAULT_ID + ".");
            } catch (ClassNotFoundException ignored) {
            } catch (Throwable ex) {
                plugin.getLogger().warning("Could not hook " + className + ": " + ex.getMessage());
            }
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> diagnoseAndRefresh(plugin), 40L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> diagnoseAndRefresh(plugin), 100L);
        if (!hooked) {
            plugin.getLogger().warning("ItemsAdder load event not found — will retry " + DEFAULT_ID + " shortly.");
        }
    }

    public static void diagnoseAndRefresh(@NotNull BlazesChaosPlugin plugin) {
        diagnose(plugin);
        refreshShard(plugin, "scheduled check");
    }

    public static void diagnose(@NotNull BlazesChaosPlugin plugin) {
        String id = configuredId(plugin);
        if (!id.equals(DEFAULT_ID)) {
            plugin.getLogger().warning("Configured ItemsAdder id is '" + id + "' but the shipped pack registers '"
                    + DEFAULT_ID + "'. These must match.");
        }
        if (!available()) {
            plugin.getLogger().warning("ItemsAdder is not enabled. " + id + " cannot be loaded.");
            return;
        }
        File dest = new File(plugin.getDataFolder().getParentFile(), "ItemsAdder/contents/" + NAMESPACE);
        File yml = new File(dest, "configs/chaos_shard.yml");
        File png = new File(dest, "textures/item/chaos_shard.png");
        plugin.getLogger().info("ItemsAdder pack files: yml=" + yml.isFile() + " png=" + png.isFile()
                + " dir=" + dest.getAbsolutePath());
        try {
            Class<?> customStack = Class.forName("dev.lone.itemsadder.api.CustomStack");
            boolean registered = isInRegistry(customStack, id);
            plugin.getLogger().info("ItemsAdder isInRegistry(" + id + ")=" + registered);
            Collection<?> ids = namespacedIds(customStack);
            if (ids == null) {
                plugin.getLogger().warning("ItemsAdder registry is not ready yet (getNamespacedIdsInRegistry returned null).");
            } else {
                plugin.getLogger().info("ItemsAdder registry size=" + ids.size());
                for (Object entry : ids) {
                    String value = String.valueOf(entry);
                    if (value.toLowerCase().contains("chaos") || value.toLowerCase().contains("blaze")) {
                        plugin.getLogger().info("  related registry id: " + value);
                    }
                }
                if (!registered) {
                    plugin.getLogger().warning(id + " is not registered. Use /iaget " + id
                            + " after /iazip. If it still fails, extract BlazesChaos-ItemsAdder-Pack.zip into "
                            + "plugins/ItemsAdder/contents/ (must produce contents/" + NAMESPACE + "/).");
                }
            }
            ItemStack stack = customStack(id);
            if (stack == null) {
                plugin.getLogger().warning("CustomStack.getInstance(" + id + ") returned null — using vanilla fallback.");
            } else {
                plugin.getLogger().info("Retrieved " + id + " as " + stack.getType() + " x" + stack.getAmount());
            }
        } catch (Throwable ex) {
            plugin.getLogger().log(Level.WARNING, "ItemsAdder diagnose failed", ex);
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

    private static boolean hasIsInRegistry(@NotNull Class<?> customStack) {
        try {
            customStack.getMethod("isInRegistry", String.class);
            return true;
        } catch (NoSuchMethodException ex) {
            return false;
        }
    }

    private static boolean isInRegistry(@NotNull Class<?> customStack, @NotNull String id) {
        try {
            Object result = customStack.getMethod("isInRegistry", String.class).invoke(null, id);
            return Boolean.TRUE.equals(result);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static @Nullable Collection<?> namespacedIds(@NotNull Class<?> customStack) {
        try {
            Object result = customStack.getMethod("getNamespacedIdsInRegistry").invoke(null);
            if (result instanceof Collection<?> collection) {
                return collection;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
