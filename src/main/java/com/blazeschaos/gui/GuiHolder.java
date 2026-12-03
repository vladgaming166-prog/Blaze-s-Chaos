package com.blazeschaos.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class GuiHolder implements InventoryHolder {

    private final String menuId;
    private final UUID playerId;
    private final int page;
    private final @Nullable String backMenu;
    private @Nullable Inventory inventory;

    public GuiHolder(@NotNull String menuId, @NotNull UUID playerId, int page, @Nullable String backMenu) {
        this.menuId = menuId;
        this.playerId = playerId;
        this.page = Math.max(0, page);
        this.backMenu = backMenu;
    }

    public @NotNull String menuId() {
        return menuId;
    }

    public @NotNull UUID playerId() {
        return playerId;
    }

    public int page() {
        return page;
    }

    public @Nullable String backMenu() {
        return backMenu;
    }

    public void bind(@NotNull Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
