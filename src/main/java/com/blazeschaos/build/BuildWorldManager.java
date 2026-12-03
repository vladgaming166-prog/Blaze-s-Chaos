package com.blazeschaos.build;

import com.blazeschaos.BlazesChaosPlugin;
import com.blazeschaos.arena.Arena;
import com.blazeschaos.util.ColorUtil;
import com.blazeschaos.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Isolated Build Your Own Map plots, persistent YAML maps, and publish-into-arena support.
 */
public final class BuildWorldManager implements Listener {

    public static final String WORLD_NAME = "blaze_build";

    private final BlazesChaosPlugin plugin;
    private final Map<UUID, BuildSession> sessions = new ConcurrentHashMap<>();
    private final Map<Integer, UUID> plotOwners = new ConcurrentHashMap<>();
    private final Set<UUID> renameWait = ConcurrentHashMap.newKeySet();
    private final Set<Material> allowed;

    public BuildWorldManager(@NotNull BlazesChaosPlugin plugin) {
        this.plugin = plugin;
        this.allowed = loadAllowed();
    }

    private @NotNull Set<Material> loadAllowed() {
        Set<Material> set = new HashSet<>();
        List<String> names = plugin.getConfig().getStringList("build.allowed-blocks");
        if (names.isEmpty()) {
            for (Material material : Material.values()) {
                if (material.isBlock() && !material.isAir() && material.isItem() && !material.name().contains("COMMAND")) {
                    set.add(material);
                }
            }
            return set;
        }
        for (String name : names) {
            try {
                set.add(Material.valueOf(name.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return set;
    }

    public boolean isBuilding(@NotNull Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    public boolean enter(@NotNull Player player) {
        if (sessions.containsKey(player.getUniqueId())) {
            teleportToPlot(player, sessions.get(player.getUniqueId()));
            giveTools(player);
            player.sendMessage(ColorUtil.parse("<green>Returned to your build plot.</green>"));
            return true;
        }
        World world = ensureWorld();
        if (world == null) {
            player.sendMessage(ColorUtil.parse("<red>Could not create the build world.</red>"));
            return false;
        }
        int plot = nextFreePlot();
        plotOwners.put(plot, player.getUniqueId());
        BuildSession session = new BuildSession(player.getUniqueId(), plot);
        sessions.put(player.getUniqueId(), session);
        preparePlot(world, plot);
        teleportToPlot(player, session);
        player.setGameMode(GameMode.CREATIVE);
        giveTools(player);
        player.sendMessage(ColorUtil.parse("<gradient:#00ff88:#00aa55>Build Your Own Map</gradient> <gray>—</gray> isolated plot ready."));
        return true;
    }

    public void leave(@NotNull Player player) {
        BuildSession session = sessions.remove(player.getUniqueId());
        if (session != null) {
            plotOwners.remove(session.plotIndex(), player.getUniqueId());
        }
        renameWait.remove(player.getUniqueId());
        player.getInventory().clear();
        player.setGameMode(GameMode.SURVIVAL);
        plugin.lobbyManager().teleport(player);
        player.sendMessage(ColorUtil.parse("<yellow>Left Build Your Own Map.</yellow>"));
    }

    public @Nullable World ensureWorld() {
        World existing = Bukkit.getWorld(WORLD_NAME);
        if (existing != null) {
            return existing;
        }
        WorldCreator creator = new WorldCreator(WORLD_NAME);
        creator.type(WorldType.FLAT);
        creator.generateStructures(false);
        creator.generatorSettings("{\"layers\":[{\"block\":\"bedrock\",\"height\":1},{\"block\":\"dirt\",\"height\":3},{\"block\":\"grass_block\",\"height\":1}],\"biome\":\"minecraft:plains\"}");
        World world = creator.createWorld();
        if (world != null) {
            world.setSpawnLocation(0, 65, 0);
            world.setAutoSave(true);
            world.setPVP(false);
            world.setSpawnFlags(false, false);
        }
        return world;
    }

    private int nextFreePlot() {
        int index = 0;
        while (plotOwners.containsKey(index)) {
            index++;
        }
        return index;
    }

    public int plotSize() {
        return Math.max(16, plugin.getConfig().getInt("build.plot-size", 64));
    }

    public int plotGap() {
        return Math.max(8, plugin.getConfig().getInt("build.plot-gap", 32));
    }

    public int originX(int plot) {
        int stride = plotSize() + plotGap();
        return (plot % 8) * stride;
    }

    public int originZ(int plot) {
        int stride = plotSize() + plotGap();
        return (plot / 8) * stride;
    }

    public boolean insidePlot(int plot, @NotNull Location location) {
        if (location.getWorld() == null || !WORLD_NAME.equals(location.getWorld().getName())) {
            return false;
        }
        int minX = originX(plot);
        int minZ = originZ(plot);
        int maxX = minX + plotSize() - 1;
        int maxZ = minZ + plotSize() - 1;
        int x = location.getBlockX();
        int z = location.getBlockZ();
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    private void preparePlot(@NotNull World world, int plot) {
        int minX = originX(plot);
        int minZ = originZ(plot);
        int size = plotSize();
        int y = 64;
        for (int x = minX; x < minX + size; x++) {
            for (int z = minZ; z < minZ + size; z++) {
                world.getBlockAt(x, 60, z).setType(Material.BEDROCK, false);
                world.getBlockAt(x, 61, z).setType(Material.DIRT, false);
                world.getBlockAt(x, 62, z).setType(Material.DIRT, false);
                world.getBlockAt(x, 63, z).setType(Material.DIRT, false);
                if (world.getBlockAt(x, y, z).getType().isAir()) {
                    world.getBlockAt(x, y, z).setType(Material.GRASS_BLOCK, false);
                }
            }
        }
    }

    private void teleportToPlot(@NotNull Player player, @NotNull BuildSession session) {
        World world = ensureWorld();
        if (world == null) {
            return;
        }
        int size = plotSize();
        Location spawn = new Location(world, originX(session.plotIndex()) + size / 2.0 + 0.5, 65.1,
                originZ(session.plotIndex()) + size / 2.0 + 0.5);
        player.teleport(spawn);
        WorldBorder border = Bukkit.createWorldBorder();
        border.setCenter(spawn);
        border.setSize(size);
        border.setWarningDistance(2);
        player.setWorldBorder(border);
    }

    private void giveTools(@NotNull Player player) {
        player.getInventory().clear();
        List<String> tools = plugin.getConfig().getStringList("build.starting-tools");
        if (tools.isEmpty()) {
            tools = List.of("GOLDEN_AXE", "STONE", "OAK_PLANKS", "GLASS", "OAK_LOG", "COBBLESTONE");
        }
        int slot = 0;
        for (String name : tools) {
            try {
                Material material = Material.valueOf(name.toUpperCase(Locale.ROOT));
                player.getInventory().setItem(slot++, new ItemStack(material, material.isBlock() ? 64 : 1));
            } catch (IllegalArgumentException ignored) {
            }
        }
        player.getInventory().setItem(8, new ItemBuilder(Material.NETHER_STAR)
                .name("<gradient:#00ff88:#00aa55>Build Menu</gradient>")
                .lore(List.of("<gray>Right-click to open map tools</gray>"))
                .build());
    }

    public void save(@NotNull Player player) {
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            player.sendMessage(ColorUtil.parse("<red>You are not in a build plot.</red>"));
            return;
        }
        File file = mapFile(player.getUniqueId(), session.mapName());
        YamlConfiguration yaml = capture(session);
        yaml.set("owner", player.getUniqueId().toString());
        yaml.set("owner-name", player.getName());
        yaml.set("name", session.mapName());
        yaml.set("validated", false);
        yaml.set("published", false);
        try {
            file.getParentFile().mkdirs();
            yaml.save(file);
            player.sendMessage(ColorUtil.parse("<green>Map saved as <white>" + session.mapName() + "</white>.</green>"));
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to save map", ex);
            player.sendMessage(ColorUtil.parse("<red>Could not save the map.</red>"));
        }
    }

    private @NotNull YamlConfiguration capture(@NotNull BuildSession session) {
        World world = ensureWorld();
        YamlConfiguration yaml = new YamlConfiguration();
        int minX = originX(session.plotIndex());
        int minZ = originZ(session.plotIndex());
        int size = plotSize();
        int minY = 61;
        int maxY = Math.min(world.getMaxHeight() - 1, plugin.getConfig().getInt("build.max-build-y", 120));
        List<String> blocks = new ArrayList<>();
        for (int x = minX; x < minX + size; x++) {
            for (int z = minZ; z < minZ + size; z++) {
                for (int y = minY; y <= maxY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType().isAir() || block.getType() == Material.BEDROCK) {
                        continue;
                    }
                    int dx = x - minX;
                    int dz = z - minZ;
                    blocks.add(dx + "," + y + "," + dz + ";" + block.getBlockData().getAsString());
                }
            }
        }
        yaml.set("size", size);
        yaml.set("blocks", blocks);
        yaml.set("spawn-x", size / 2.0);
        yaml.set("spawn-y", 65.0);
        yaml.set("spawn-z", size / 2.0);
        yaml.set("border-size", (double) size);
        return yaml;
    }

    public void promptRename(@NotNull Player player) {
        if (!isBuilding(player)) {
            return;
        }
        renameWait.add(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(ColorUtil.parse("<yellow>Type the new map name in chat.</yellow>"));
    }

    public void deleteCurrent(@NotNull Player player) {
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null || session.mapName() == null) {
            return;
        }
        File file = mapFile(player.getUniqueId(), session.mapName());
        if (file.exists() && !file.delete()) {
            player.sendMessage(ColorUtil.parse("<red>Could not delete the map file.</red>"));
            return;
        }
        player.sendMessage(ColorUtil.parse("<yellow>Deleted map <white>" + session.mapName() + "</white>.</yellow>"));
    }

    public void preview(@NotNull Player player) {
        teleportToPlot(player, requireSession(player));
        player.sendMessage(ColorUtil.parse("<aqua>Previewing your plot.</aqua>"));
    }

    public boolean validate(@NotNull Player player) {
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            player.sendMessage(ColorUtil.parse("<red>Enter a build plot first.</red>"));
            return false;
        }
        List<String> issues = validationIssues(session);
        if (issues.isEmpty()) {
            player.sendMessage(ColorUtil.parse("<green>Map validation passed. You can publish it.</green>"));
            return true;
        }
        player.sendMessage(ColorUtil.parse("<red>Validation failed:</red>"));
        for (String issue : issues) {
            player.sendMessage(ColorUtil.parse("<gray>- " + issue + "</gray>"));
        }
        return false;
    }

    private @NotNull List<String> validationIssues(@NotNull BuildSession session) {
        List<String> issues = new ArrayList<>();
        World world = ensureWorld();
        int minX = originX(session.plotIndex());
        int minZ = originZ(session.plotIndex());
        int size = plotSize();
        int solid = 0;
        boolean hasSpawnFloor = false;
        int spawnX = minX + size / 2;
        int spawnZ = minZ + size / 2;
        for (int x = minX; x < minX + size; x++) {
            for (int z = minZ; z < minZ + size; z++) {
                for (int y = 61; y <= 120; y++) {
                    Material type = world.getBlockAt(x, y, z).getType();
                    if (!type.isAir() && type != Material.BEDROCK) {
                        solid++;
                    }
                    if (x == spawnX && z == spawnZ && y == 64 && type.isSolid()) {
                        hasSpawnFloor = true;
                    }
                }
            }
        }
        int minBlocks = plugin.getConfig().getInt("build.validation.min-blocks", 32);
        if (solid < minBlocks) {
            issues.add("Not enough blocks (" + solid + "/" + minBlocks + ")");
        }
        if (!hasSpawnFloor) {
            issues.add("Spawn center needs a solid floor at grass level");
        }
        return issues;
    }

    public void setSpawn(@NotNull Player player) {
        BuildSession session = requireSession(player);
        if (session == null) {
            return;
        }
        if (!insidePlot(session.plotIndex(), player.getLocation())) {
            player.sendMessage(ColorUtil.parse("<red>Stand inside your plot to set spawn.</red>"));
            return;
        }
        saveMeta(player, "spawn-x", player.getLocation().getX() - originX(session.plotIndex()));
        saveMeta(player, "spawn-y", player.getLocation().getY());
        saveMeta(player, "spawn-z", player.getLocation().getZ() - originZ(session.plotIndex()));
        player.sendMessage(ColorUtil.parse("<green>Plot spawn set.</green>"));
    }

    public void setBorder(@NotNull Player player) {
        BuildSession session = requireSession(player);
        if (session == null) {
            return;
        }
        double size = Math.max(16, plugin.getConfig().getDouble("build.default-border", plotSize()));
        saveMeta(player, "border-size", size);
        WorldBorder border = Bukkit.createWorldBorder();
        border.setCenter(player.getLocation());
        border.setSize(size);
        player.setWorldBorder(border);
        player.sendMessage(ColorUtil.parse("<green>WorldBorder set to " + (int) size + ".</green>"));
    }

    public void undo(@NotNull Player player) {
        BuildSession session = requireSession(player);
        if (session == null) {
            return;
        }
        BuildSession.Change change = session.popUndo();
        if (change == null) {
            player.sendMessage(ColorUtil.parse("<red>Nothing to undo.</red>"));
            return;
        }
        change.location().getBlock().setBlockData(change.before(), false);
        player.sendMessage(ColorUtil.parse("<yellow>Undo.</yellow>"));
    }

    public void redo(@NotNull Player player) {
        BuildSession session = requireSession(player);
        if (session == null) {
            return;
        }
        BuildSession.Change change = session.popRedo();
        if (change == null) {
            player.sendMessage(ColorUtil.parse("<red>Nothing to redo.</red>"));
            return;
        }
        change.location().getBlock().setBlockData(change.after(), false);
        player.sendMessage(ColorUtil.parse("<yellow>Redo.</yellow>"));
    }

    public void info(@NotNull Player player) {
        BuildSession session = requireSession(player);
        if (session == null) {
            return;
        }
        player.sendMessage(ColorUtil.parse("<gold>Map:</gold> <white>" + session.mapName() + "</white>"));
        player.sendMessage(ColorUtil.parse("<gold>Plot:</gold> <white>#" + session.plotIndex()
                + " (" + plotSize() + "x" + plotSize() + ")</white>"));
    }

    public void publish(@NotNull Player player) {
        if (!validate(player)) {
            return;
        }
        save(player);
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        String arenaName = ("custom-" + player.getName() + "-" + session.mapName())
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "-");
        if (arenaName.length() > 32) {
            arenaName = arenaName.substring(0, 32);
        }
        Arena arena = plugin.arenaManager().get(arenaName);
        if (arena == null) {
            arena = plugin.arenaManager().create(arenaName);
        }
        World world = ensureWorld();
        int size = plotSize();
        Location spawn = new Location(world, originX(session.plotIndex()) + size / 2.0 + 0.5, 65.1,
                originZ(session.plotIndex()) + size / 2.0 + 0.5);
        arena.setDisplayName(session.mapName());
        arena.setWorldName(WORLD_NAME);
        arena.setTemplateWorldName(WORLD_NAME);
        arena.setSpawn(spawn);
        arena.setLobby(spawn);
        arena.setSpectator(spawn.clone().add(0, 8, 0));
        arena.setCenter(spawn);
        arena.setBorderSize(size);
        arena.setCustomMapId(player.getUniqueId() + "/" + session.mapName());
        arena.setMinPlayers(plugin.getConfig().getInt("settings.min-players", 2));
        arena.setMaxPlayers(plugin.getConfig().getInt("settings.max-players", 24));
        arena.setAllowMultipleModes(true);
        arena.setAvailableModes(List.of(
                com.blazeschaos.game.GameModeType.SOLO,
                com.blazeschaos.game.GameModeType.TEAMS,
                com.blazeschaos.game.GameModeType.MEGA,
                com.blazeschaos.game.GameModeType.SOLO_SURVIVAL
        ));
        arena.tryMarkReady();
        plugin.arenaManager().saveArena(arena);
        markPublished(player, session.mapName());
        player.sendMessage(ColorUtil.parse("<green>Published map as arena <white>" + arenaName + "</white>.</green>"));
    }

    public void pasteInto(@NotNull World world, @NotNull Arena arena) {
        if (!arena.isCustomMap()) {
            return;
        }
        File file = mapFileFromId(arena.getCustomMapId());
        if (file == null || !file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<String> blocks = yaml.getStringList("blocks");
        int originX = world.getSpawnLocation().getBlockX() - yaml.getInt("size", plotSize()) / 2;
        int originZ = world.getSpawnLocation().getBlockZ() - yaml.getInt("size", plotSize()) / 2;
        int i = 0;
        for (String entry : blocks) {
            int sep = entry.indexOf(';');
            if (sep < 0) {
                continue;
            }
            String[] xyz = entry.substring(0, sep).split(",");
            if (xyz.length != 3) {
                continue;
            }
            try {
                int x = originX + Integer.parseInt(xyz[0]);
                int y = Integer.parseInt(xyz[1]);
                int z = originZ + Integer.parseInt(xyz[2]);
                BlockData data = Bukkit.createBlockData(entry.substring(sep + 1));
                world.getBlockAt(x, y, z).setBlockData(data, false);
            } catch (IllegalArgumentException ignored) {
            }
            i++;
            if (i > 25000) {
                break;
            }
        }
    }

    public void fillSavedMaps(@NotNull Player player, @NotNull Inventory inventory) {
        File dir = new File(plugin.getDataFolder(), "maps/" + player.getUniqueId());
        File[] files = dir.listFiles((d, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        int slot = 28;
        for (File file : files) {
            if (slot >= Math.min(43, inventory.getSize())) {
                break;
            }
            String name = file.getName().replace(".yml", "");
            ItemStack item = new ItemBuilder(Material.FILLED_MAP)
                    .name("<green>" + name + "</green>")
                    .lore(List.of("<gray>Your saved map", "<yellow>Use the build menu to edit</yellow>"))
                    .build();
            inventory.setItem(slot++, item);
        }
    }

    public @NotNull File mapsFolder() {
        File folder = new File(plugin.getDataFolder(), "maps");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Could not create maps folder");
        }
        return folder;
    }

    private @NotNull File mapFile(@NotNull UUID uuid, @Nullable String name) {
        String safe = (name == null ? "untitled" : name).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "-");
        File dir = new File(mapsFolder(), uuid.toString());
        if (!dir.exists() && !dir.mkdirs()) {
            plugin.getLogger().warning("Could not create player map folder");
        }
        return new File(dir, safe + ".yml");
    }

    private @Nullable File mapFileFromId(@Nullable String id) {
        if (id == null || !id.contains("/")) {
            return null;
        }
        String[] parts = id.split("/", 2);
        try {
            return mapFile(UUID.fromString(parts[0]), parts[1]);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void markPublished(@NotNull Player player, @Nullable String name) {
        File file = mapFile(player.getUniqueId(), name);
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("published", true);
        yaml.set("validated", true);
        try {
            yaml.save(file);
        } catch (IOException ignored) {
        }
    }

    private void saveMeta(@NotNull Player player, @NotNull String key, @NotNull Object value) {
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        File file = mapFile(player.getUniqueId(), session.mapName());
        YamlConfiguration yaml = file.exists() ? YamlConfiguration.loadConfiguration(file) : capture(session);
        yaml.set(key, value);
        try {
            file.getParentFile().mkdirs();
            yaml.save(file);
        } catch (IOException ignored) {
        }
    }

    private @Nullable BuildSession requireSession(@NotNull Player player) {
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            player.sendMessage(ColorUtil.parse("<red>You are not in a build plot.</red>"));
        }
        return session;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(@NotNull BlockPlaceEvent event) {
        Player player = event.getPlayer();
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            if (event.getBlock().getWorld().getName().equals(WORLD_NAME) && !player.hasPermission("blazechaos.admin")) {
                event.setCancelled(true);
            }
            return;
        }
        if (!insidePlot(session.plotIndex(), event.getBlock().getLocation())) {
            event.setCancelled(true);
            player.sendMessage(ColorUtil.parse("<red>You can only build inside your plot.</red>"));
            return;
        }
        int limit = plugin.getConfig().getInt("build.block-limit", 20000);
        if (limit > 0 && countSolid(session) >= limit) {
            event.setCancelled(true);
            player.sendMessage(ColorUtil.parse("<red>Block limit reached.</red>"));
            return;
        }
        if (!allowed.isEmpty() && !allowed.contains(event.getBlockPlaced().getType())
                && !player.hasPermission("blazechaos.admin")) {
            event.setCancelled(true);
            player.sendMessage(ColorUtil.parse("<red>That block is not allowed here.</red>"));
            return;
        }
        session.record(event.getBlock().getLocation(), event.getBlockReplacedState().getBlockData(),
                event.getBlockPlaced().getBlockData());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(@NotNull BlockBreakEvent event) {
        Player player = event.getPlayer();
        BuildSession session = sessions.get(player.getUniqueId());
        if (session == null) {
            if (event.getBlock().getWorld().getName().equals(WORLD_NAME) && !player.hasPermission("blazechaos.admin")) {
                event.setCancelled(true);
            }
            return;
        }
        if (!insidePlot(session.plotIndex(), event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        session.record(event.getBlock().getLocation(), event.getBlock().getBlockData(), Material.AIR.createBlockData());
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (sessions.containsKey(player.getUniqueId())) {
            leave(player);
        }
    }

    @EventHandler
    public void onChat(@NotNull AsyncPlayerChatEvent event) {
        if (!renameWait.remove(event.getPlayer().getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        String name = event.getMessage().replaceAll("[^A-Za-z0-9 _-]", "").trim();
        if (name.isBlank()) {
            event.getPlayer().sendMessage(ColorUtil.parse("<red>Invalid map name.</red>"));
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            BuildSession session = sessions.get(event.getPlayer().getUniqueId());
            if (session != null) {
                session.setMapName(name);
                event.getPlayer().sendMessage(ColorUtil.parse("<green>Map renamed to <white>" + name + "</white>.</green>"));
            }
        });
    }

    @EventHandler
    public void onInteract(@NotNull org.bukkit.event.player.PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.NETHER_STAR) {
            return;
        }
        if (!isBuilding(event.getPlayer())) {
            return;
        }
        event.setCancelled(true);
        plugin.guiManager().open(event.getPlayer(), "build-menu");
    }

    private int countSolid(@NotNull BuildSession session) {
        World world = ensureWorld();
        int minX = originX(session.plotIndex());
        int minZ = originZ(session.plotIndex());
        int size = plotSize();
        int count = 0;
        for (int x = minX; x < minX + size; x += 2) {
            for (int z = minZ; z < minZ + size; z += 2) {
                for (int y = 65; y <= 90; y += 2) {
                    if (!world.getBlockAt(x, y, z).getType().isAir()) {
                        count += 8;
                    }
                }
            }
        }
        return count;
    }
}
