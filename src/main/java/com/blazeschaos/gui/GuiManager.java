package com.blazeschaos.gui;

import com.blazeschaos.BlazesChaosPlugin;
import com.blazeschaos.arena.Arena;
import com.blazeschaos.database.PlayerProgress;
import com.blazeschaos.database.PlayerStats;
import com.blazeschaos.event.ChaosEvent;
import com.blazeschaos.game.GameInstance;
import com.blazeschaos.game.GameModeType;
import com.blazeschaos.util.ColorUtil;
import com.blazeschaos.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vanilla chest GUI framework driven by InterfaceGUIs YAML (no resource-pack textures).
 */
public final class GuiManager implements Listener {

    private final BlazesChaosPlugin plugin;
    private final NamespacedKey actionKey;
    private final NamespacedKey itemKey;
    private final Map<UUID, Long> lastClick = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastMenu = new ConcurrentHashMap<>();
    private final Map<UUID, PendingConfirm> pending = new ConcurrentHashMap<>();

    public GuiManager(@NotNull BlazesChaosPlugin plugin) {
        this.plugin = plugin;
        this.actionKey = new NamespacedKey(plugin, "gui_action");
        this.itemKey = new NamespacedKey(plugin, "gui_item");
    }

    public void open(@NotNull Player player, @NotNull String menuId) {
        open(player, menuId, 0, lastMenu.get(player.getUniqueId()));
    }

    public void open(@NotNull Player player, @NotNull String menuId, int page, @Nullable String backMenu) {
        FileConfiguration yaml = plugin.configs().interfaceGui(menuId);
        if (yaml == null) {
            player.sendMessage(ColorUtil.parse("<red>GUI " + menuId + " is not configured.</red>"));
            return;
        }
        String permission = yaml.getString("permission", "");
        if (permission != null && !permission.isBlank() && !player.hasPermission(permission)) {
            plugin.lang().send(player, "general.no-permission");
            return;
        }
        int size = Math.min(54, Math.max(9, yaml.getInt("size", 54)));
        if (size % 9 != 0) {
            size = 54;
        }
        String title = plugin.placeholders().apply(player, yaml.getString("title", "<gold>Blaze's Chaos</gold>"));
        GuiHolder holder = new GuiHolder(menuId, player.getUniqueId(), page, backMenu);
        Inventory inventory = Bukkit.createInventory(holder, size, ColorUtil.parse(title));
        holder.bind(inventory);
        fill(player, inventory, yaml, page);
        lastMenu.put(player.getUniqueId(), menuId);
        player.openInventory(inventory);
        playSound(player, yaml.getString("open-sound", "UI_BUTTON_CLICK"), 0.6f, 1.2f);
    }

    public void openMain(@NotNull Player player) {
        open(player, "main-menu", 0, null);
    }

    private void fill(@NotNull Player player, @NotNull Inventory inventory,
                      @NotNull FileConfiguration yaml, int page) {
        ConfigurationSection filler = yaml.getConfigurationSection("filler");
        if (filler == null || filler.getBoolean("enabled", true)) {
            ItemStack fillerItem = buildItem(player, filler == null ? null : filler, "filler", "NONE");
            if (fillerItem.getType().isAir()) {
                fillerItem = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
            }
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                inventory.setItem(slot, fillerItem.clone());
            }
        }
        ConfigurationSection items = yaml.getConfigurationSection("items");
        if (items == null) {
            return;
        }
        for (String key : items.getKeys(false)) {
            ConfigurationSection section = items.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            if (!visible(player, section, page)) {
                continue;
            }
            int slot = section.getInt("slot", -1);
            if (slot < 0 || slot >= inventory.getSize()) {
                continue;
            }
            String action = section.getString("action", "NONE");
            inventory.setItem(slot, tag(buildItem(player, section, key, action), action, key));
        }
        fillDynamic(player, inventory, yaml.getString("id", yaml.getName()), page);
    }

    private void fillDynamic(@NotNull Player player, @NotNull Inventory inventory, @NotNull String menuId, int page) {
        String id = menuId.toLowerCase(Locale.ROOT).replace(".yml", "");
        if (id.contains("map-selector")) {
            fillMaps(player, inventory, page);
        } else if (id.contains("admin-panel")) {
            fillAdmin(player, inventory);
        } else if (id.contains("statistics") || id.contains("achievements")) {
            fillStatsLore(player, inventory);
        }
    }

    private void fillMaps(@NotNull Player player, @NotNull Inventory inventory, int page) {
        List<Arena> arenas = new ArrayList<>(plugin.arenaManager().all());
        int start = page * 21;
        int slotCursor = 10;
        for (int i = start; i < arenas.size() && slotCursor < 44; i++) {
            Arena arena = arenas.get(i);
            while (slotCursor % 9 == 0 || slotCursor % 9 == 8) {
                slotCursor++;
            }
            if (slotCursor >= inventory.getSize()) {
                break;
            }
            ItemStack item = new ItemBuilder(Material.GRASS_BLOCK)
                    .name("<aqua>" + arena.getDisplayName() + "</aqua>")
                    .lore(List.of(
                            "<gray>Id: <white>" + arena.getName() + "</white>",
                            "<gray>Ready: " + (arena.isReady() ? "<green>Yes" : "<red>No"),
                            "<gray>Players: <white>" + arena.getMinPlayers() + "-" + arena.getMaxPlayers(),
                            "",
                            "<yellow>Click to join this map</yellow>"
                    ))
                    .build();
            inventory.setItem(slotCursor, tag(item, "JOIN_ARENA:" + arena.getName(), "map_" + arena.getName()));
            slotCursor++;
        }
        plugin.buildManager().fillSavedMaps(player, inventory);
    }

    private void fillAdmin(@NotNull Player player, @NotNull Inventory inventory) {
        int games = plugin.gameManager().all().size();
        int playing = 0;
        for (GameInstance game : plugin.gameManager().all()) {
            if (game.getState().isActive()) {
                playing++;
            }
        }
        ItemStack overview = new ItemBuilder(Material.BOOK)
                .name("<gold>Active games</gold>")
                .lore(List.of(
                        "<gray>Instances: <white>" + games,
                        "<gray>Playing: <white>" + playing,
                        "<gray>Difficulty: <white>" + plugin.difficultyManager().get().name(),
                        "<gray>Online: <white>" + Bukkit.getOnlinePlayers().size()
                ))
                .build();
        if (inventory.getSize() > 4) {
            inventory.setItem(4, tag(overview, "NONE", "overview"));
        }
    }

    private void fillStatsLore(@NotNull Player player, @NotNull Inventory inventory) {
        PlayerStats stats = plugin.database().getStats(player.getUniqueId(), player.getName());
        PlayerProgress progress = plugin.database().progress(player.getUniqueId(), player.getName());
        ItemStack item = new ItemBuilder(Material.NETHER_STAR)
                .name("<gold>" + player.getName() + "</gold>")
                .lore(List.of(
                        "<gray>Games: <white>" + stats.games(),
                        "<gray>Wins: <green>" + stats.wins(),
                        "<gray>Losses: <red>" + progress.losses(),
                        "<gray>Eliminations: <white>" + stats.kills(),
                        "<gray>Deaths: <white>" + stats.deaths(),
                        "<gray>XP: <aqua>" + progress.xp() + " <gray>(Lv " + progress.level() + ")",
                        "<gray>Highest difficulty: <white>" + progress.highestDifficulty(),
                        "<gray>Best survival: <white>" + progress.bestRecordSeconds() + "s"
                ))
                .build();
        if (inventory.getSize() > 13) {
            inventory.setItem(13, tag(item, "NONE", "stats_card"));
        }
    }

    private boolean visible(@NotNull Player player, @NotNull ConfigurationSection section, int page) {
        String permission = section.getString("permission", "");
        if (permission != null && !permission.isBlank() && !player.hasPermission(permission)) {
            return false;
        }
        int minPage = section.getInt("page", 0);
        if (minPage > 0 && minPage != page) {
            return false;
        }
        if (section.getBoolean("op-only", false) && !player.isOp() && !player.hasPermission("blazechaos.admin")) {
            return false;
        }
        return true;
    }

    private @NotNull ItemStack buildItem(@NotNull Player player, @Nullable ConfigurationSection section,
                                         @NotNull String id, @NotNull String action) {
        if (section == null) {
            return new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        }
        Material material = materialOf(section.getString("material", "STONE"));
        String head = section.getString("head-texture", section.getString("skull-texture",
                section.getString("player-head", "")));
        ItemStack base;
        if (HeadItemUtil.isHeadMaterial(material) || (head != null && !head.isBlank())) {
            base = HeadItemUtil.playerHead(head);
        } else {
            base = new ItemStack(material);
        }
        String name = plugin.placeholders().apply(player, section.getString("name", "<white>" + id + "</white>"));
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList("lore")) {
            lore.add(plugin.placeholders().apply(player, line));
        }
        ItemBuilder builder = new ItemBuilder(base).name(name).lore(lore).glow(section.getBoolean("glow", false));
        if (section.getInt("amount", 1) > 1) {
            builder.amount(section.getInt("amount", 1));
        }
        return builder.build();
    }

    private @NotNull Material materialOf(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return Material.STONE;
        }
        try {
            return Material.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return Material.STONE;
        }
    }

    @NotNull ItemStack tag(@NotNull ItemStack item, @NotNull String action, @NotNull String id) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
            meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onClick(@NotNull InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof GuiHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!holder.playerId().equals(player.getUniqueId())) {
            player.closeInventory();
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        InventoryAction type = event.getAction();
        if (type == InventoryAction.MOVE_TO_OTHER_INVENTORY
                || type == InventoryAction.HOTBAR_SWAP
                || type == InventoryAction.HOTBAR_MOVE_AND_READD
                || type == InventoryAction.COLLECT_TO_CURSOR
                || type == InventoryAction.DROP_ALL_CURSOR
                || type == InventoryAction.DROP_ONE_CURSOR
                || type == InventoryAction.UNKNOWN) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastClick.put(player.getUniqueId(), now);
        if (last != null && now - last < 180L) {
            return;
        }
        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType().isAir() || item.getItemMeta() == null) {
            return;
        }
        String action = item.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        if (action == null || action.isBlank() || action.equalsIgnoreCase("NONE")) {
            return;
        }
        FileConfiguration yaml = plugin.configs().interfaceGui(holder.menuId());
        playSound(player, yaml == null ? "UI_BUTTON_CLICK" : yaml.getString("click-sound", "UI_BUTTON_CLICK"), 0.7f, 1.35f);
        handleAction(player, holder, action);
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        clear(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(@NotNull InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof GuiHolder) {
            event.setCancelled(true);
        }
    }

    private void handleAction(@NotNull Player player, @NotNull GuiHolder holder, @NotNull String raw) {
        String action = raw.trim();
        String arg = "";
        int colon = action.indexOf(':');
        if (colon > 0) {
            arg = action.substring(colon + 1);
            action = action.substring(0, colon);
        }
        action = action.toUpperCase(Locale.ROOT).replace('-', '_');
        switch (action) {
            case "CLOSE" -> player.closeInventory();
            case "BACK" -> {
                String back = holder.backMenu() == null ? "main-menu" : holder.backMenu();
                open(player, back, 0, "main-menu");
            }
            case "OPEN", "OPEN_MENU" -> open(player, arg.isBlank() ? "main-menu" : arg.toLowerCase(Locale.ROOT), 0, holder.menuId());
            case "OPEN_MAIN", "OPEN_MAIN_MENU" -> open(player, "main-menu", 0, null);
            case "OPEN_GAME_SELECTOR" -> open(player, "game-selector", 0, holder.menuId());
            case "OPEN_DIFFICULTY", "OPEN_DIFFICULTY_SELECTOR" -> open(player, "difficulty-selector", 0, holder.menuId());
            case "OPEN_MAP", "OPEN_MAP_SELECTOR" -> open(player, "map-selector", 0, holder.menuId());
            case "OPEN_SETTINGS" -> open(player, "settings", 0, holder.menuId());
            case "OPEN_STATISTICS" -> open(player, "statistics", 0, holder.menuId());
            case "OPEN_COSMETICS" -> open(player, "cosmetics", 0, holder.menuId());
            case "OPEN_BUILD", "OPEN_BUILD_MENU" -> open(player, "build-menu", 0, holder.menuId());
            case "OPEN_ADMIN", "OPEN_ADMIN_PANEL" -> {
                if (!player.hasPermission("blazechaos.admin")) {
                    plugin.lang().send(player, "general.no-permission");
                    return;
                }
                open(player, "admin-panel", 0, holder.menuId());
            }
            case "OPEN_ACHIEVEMENTS" -> open(player, "achievements", 0, holder.menuId());
            case "PAGE_NEXT" -> open(player, holder.menuId(), holder.page() + 1, holder.backMenu());
            case "PAGE_PREVIOUS", "PAGE_PREV" -> open(player, holder.menuId(), Math.max(0, holder.page() - 1), holder.backMenu());
            case "JOIN_SOLO" -> join(player, GameModeType.SOLO, null);
            case "JOIN_TEAMS" -> join(player, GameModeType.TEAMS, null);
            case "JOIN_MEGA" -> join(player, GameModeType.MEGA, null);
            case "JOIN_SOLO_SURVIVAL" -> {
                player.closeInventory();
                plugin.survivalObjectiveGui().open(player, null);
            }
            case "JOIN_BUILD", "BUILD_ENTER" -> {
                player.closeInventory();
                plugin.buildManager().enter(player);
            }
            case "JOIN_ARENA" -> {
                Arena arena = plugin.arenaManager().get(arg);
                player.closeInventory();
                plugin.gameManager().join(player, arena, GameModeType.SOLO);
            }
            case "SET_DIFFICULTY" -> {
                if (!player.hasPermission("blazechaos.admin")) {
                    plugin.lang().send(player, "general.no-permission");
                    return;
                }
                if (plugin.difficultyManager().set(arg)) {
                    player.sendMessage(ColorUtil.parse("<green>Difficulty set to <white>"
                            + plugin.difficultyManager().get().name() + "</white>.</green>"));
                }
                open(player, holder.menuId(), holder.page(), holder.backMenu());
            }
            case "FORCE_START" -> {
                if (!player.hasPermission("blazechaos.admin")) {
                    return;
                }
                GameInstance game = plugin.gameManager().getByPlayer(player);
                if (game != null) {
                    game.forceStart();
                }
                player.closeInventory();
            }
            case "STOP_GAME" -> {
                if (!player.hasPermission("blazechaos.admin")) {
                    return;
                }
                GameInstance game = plugin.gameManager().getByPlayer(player);
                if (game != null) {
                    game.stop("game.stopped");
                }
                player.closeInventory();
            }
            case "RELOAD" -> {
                if (!player.hasPermission("blazechaos.reload") && !player.hasPermission("blazechaos.admin")) {
                    plugin.lang().send(player, "general.no-permission");
                    return;
                }
                plugin.reloadPlugin();
                player.sendMessage(ColorUtil.parse("<green>Blaze's Chaos reloaded.</green>"));
            }
            case "FORCE_EVENT" -> {
                if (!player.hasPermission("blazechaos.admin")) {
                    return;
                }
                GameInstance game = plugin.gameManager().getByPlayer(player);
                ChaosEvent event = plugin.eventManager().get(arg);
                if (game != null && event != null) {
                    game.startChaosEvent(event);
                }
            }
            case "COMMAND" -> {
                player.closeInventory();
                player.performCommand(arg.startsWith("/") ? arg.substring(1) : arg);
            }
            case "BUILD_SAVE" -> plugin.buildManager().save(player);
            case "BUILD_RENAME" -> plugin.buildManager().promptRename(player);
            case "BUILD_DELETE" -> openConfirm(player, "BUILD_DELETE_CONFIRM", "Delete this map?");
            case "BUILD_DELETE_CONFIRM" -> plugin.buildManager().deleteCurrent(player);
            case "BUILD_EDIT" -> plugin.buildManager().enter(player);
            case "BUILD_PREVIEW" -> plugin.buildManager().preview(player);
            case "BUILD_VALIDATE" -> plugin.buildManager().validate(player);
            case "BUILD_SET_SPAWN" -> plugin.buildManager().setSpawn(player);
            case "BUILD_SET_BORDER" -> plugin.buildManager().setBorder(player);
            case "BUILD_UNDO" -> plugin.buildManager().undo(player);
            case "BUILD_REDO" -> plugin.buildManager().redo(player);
            case "BUILD_INFO" -> plugin.buildManager().info(player);
            case "BUILD_PUBLISH" -> plugin.buildManager().publish(player);
            case "CONFIRM" -> {
                PendingConfirm confirm = pending.remove(player.getUniqueId());
                if (confirm != null) {
                    handleAction(player, holder, confirm.action());
                }
            }
            case "CANCEL" -> {
                pending.remove(player.getUniqueId());
                open(player, holder.backMenu() == null ? "main-menu" : holder.backMenu());
            }
            default -> {
                if (action.startsWith("OPEN_")) {
                    open(player, action.substring(5).toLowerCase(Locale.ROOT).replace('_', '-'), 0, holder.menuId());
                }
            }
        }
    }

    private void openConfirm(@NotNull Player player, @NotNull String action, @NotNull String question) {
        pending.put(player.getUniqueId(), new PendingConfirm(action, question));
        open(player, "confirmation", 0, lastMenu.get(player.getUniqueId()));
    }

    private void join(@NotNull Player player, @NotNull GameModeType mode, @Nullable Arena arena) {
        player.closeInventory();
        if (mode.isBuildMode()) {
            plugin.buildManager().enter(player);
            return;
        }
        plugin.gameManager().join(player, arena, mode);
    }

    private void playSound(@NotNull Player player, @Nullable String name, float volume, float pitch) {
        if (name == null || name.isBlank() || name.equalsIgnoreCase("NONE")) {
            return;
        }
        try {
            player.playSound(player.getLocation(), Sound.valueOf(name.toUpperCase(Locale.ROOT)), volume, pitch);
        } catch (IllegalArgumentException ignored) {
        }
    }

    public void clear(@NotNull Player player) {
        lastClick.remove(player.getUniqueId());
        lastMenu.remove(player.getUniqueId());
        pending.remove(player.getUniqueId());
    }

    private record PendingConfirm(@NotNull String action, @NotNull String question) {
    }
}
