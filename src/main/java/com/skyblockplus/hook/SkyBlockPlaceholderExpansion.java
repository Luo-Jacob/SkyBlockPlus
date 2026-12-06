package com.skyblockplus.hook;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.island.Island;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SkyBlockPlaceholderExpansion extends PlaceholderExpansion {
    private final SkyBlockPlusPlugin plugin;

    public SkyBlockPlaceholderExpansion(SkyBlockPlusPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "skyblockplus";
    }

    @Override
    public @NotNull String getAuthor() {
        return "SkyBlockPlus";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        Island isl = plugin.getIslandManager().getIsland(player.getUniqueId());
        return switch (params.toLowerCase()) {
            case "level" -> String.valueOf(isl != null ? isl.getLevel() : 0);
            case "block_level" -> String.valueOf(isl != null ? isl.getBlockLevel() : 0);
            case "crystal_level" -> String.valueOf(isl != null ? isl.getCrystalLevel() : 0);
            case "worth" -> String.format("%.1f", isl != null ? isl.getWorth() : 0.0);
            case "island_name" -> isl != null ? isl.getName() : "-";
            case "role" -> isl != null ? isl.getRole(player.getUniqueId()).name() : "NONE";
            case "coins" -> String.format("%.1f", plugin.getEconomyManager().getCoins(player));
            case "crystals" -> String.valueOf(plugin.getEconomyManager().getCrystals(player.getUniqueId()));
            case "title" -> {
                String id = plugin.getUtilityManager().getEquippedTitleId(player.getUniqueId());
                var def = com.skyblockplus.essentials.UtilityManager.findTitle(id);
                yield def != null ? def.getDisplay("zh_CN") : "";
            }
            case "skill_total" -> String.valueOf(plugin.getSkillManager().getTotalSkillLevel(player.getUniqueId()));
            case "oneblock_count" -> String.valueOf(isl != null ? isl.getOneBlockCount() : 0);
            case "resource_reset" -> plugin.getResourceWorldManager().getRemainingResetFormatted("zh_CN");
            default -> "";
        };
    }
}
