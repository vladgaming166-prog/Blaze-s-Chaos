package com.blazeschaos.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

/**
 * Applies configurable player-head textures without resource packs.
 * Accepts a Mojang texture value, a textures.minecraft.net URL, a texture hash, or a player name.
 */
public final class HeadItemUtil {

    private HeadItemUtil() {
    }

    public static @NotNull ItemStack playerHead(@Nullable String textureOrName) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        if (textureOrName == null || textureOrName.isBlank()) {
            return item;
        }
        if (!(item.getItemMeta() instanceof SkullMeta meta)) {
            return item;
        }
        String raw = textureOrName.trim();
        try {
            if (looksLikeUsername(raw)) {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer(raw));
                item.setItemMeta(meta);
                return item;
            }
            PlayerProfile profile = Bukkit.createProfile(UUID.nameUUIDFromBytes(("bc-head:" + raw).getBytes(StandardCharsets.UTF_8)), "BlazeHead");
            profile.setProperty(new ProfileProperty("textures", toTextureValue(raw)));
            meta.setPlayerProfile(profile);
            item.setItemMeta(meta);
        } catch (Throwable ignored) {
        }
        return item;
    }

    public static boolean isHeadMaterial(@Nullable Material material) {
        return material == Material.PLAYER_HEAD || material == Material.PLAYER_WALL_HEAD;
    }

    private static boolean looksLikeUsername(@NotNull String raw) {
        return raw.length() <= 16 && raw.matches("[A-Za-z0-9_]+");
    }

    private static @NotNull String toTextureValue(@NotNull String raw) {
        if (raw.startsWith("eyJ") || raw.startsWith("eyJ0")) {
            return raw;
        }
        String url = raw;
        if (!raw.startsWith("http")) {
            url = "http://textures.minecraft.net/texture/" + raw;
        }
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unused")
    private static boolean validUrl(@NotNull String url) {
        try {
            URI.create(url);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
