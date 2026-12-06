package com.skyblockplus.progression;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.island.Island;
import com.skyblockplus.island.IslandRole;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.SQLException;

public class UpgradeManager {
    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;
    private final DatabaseManager db;

    public UpgradeManager(SkyBlockPlusPlugin plugin, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.lang = lang;
        this.db = db;
    }

    public boolean upgrade(Player player, Island island, UpgradeType type) {
        if (island == null) {
            lang.sendMessage(player, "messages.island-none");
            return false;
        }
        if (!island.getRole(player.getUniqueId()).isAtLeast(IslandRole.ADMIN)) {
            lang.sendMessage(player, "messages.protection-denied", "ADMIN");
            return false;
        }
        int current = island.getUpgradeLevel(type.name());
        if (current >= type.getMaxLevel()) {
            lang.sendMessage(player, "messages.upgrade-max");
            return false;
        }
        double coins = type.getCoinCost(current);
        int crystals = type.getCrystalCost(current);
        if (plugin.getEconomyManager().getCoins(player) < coins) {
            lang.sendMessage(player, "messages.not-enough-coins", coins);
            return false;
        }
        if (plugin.getEconomyManager().getCrystals(player.getUniqueId()) < crystals) {
            lang.sendMessage(player, "messages.not-enough-crystals", crystals);
            return false;
        }
        plugin.getEconomyManager().withdrawCoins(player, coins);
        plugin.getEconomyManager().withdrawCrystals(player.getUniqueId(), crystals);

        int next = current + 1;
        island.getUpgrades().put(type.name(), next);
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO island_upgrades (island_id, upgrade_key, level) VALUES (?, ?, ?)")) {
            ps.setInt(1, island.getId());
            ps.setString(2, type.name());
            ps.setInt(3, next);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        if (type == UpgradeType.ISLAND_SIZE) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                Island at = plugin.getIslandManager().getIslandAt(p.getLocation());
                if (at != null && at.getId() == island.getId()) {
                    plugin.getIslandManager().syncPlayerWorldBorder(p, island);
                }
            }
        }
        lang.sendMessage(player, "messages.upgrade-success", lang.format(player, "upgrades." + type.name()), next);
        return true;
    }
}
