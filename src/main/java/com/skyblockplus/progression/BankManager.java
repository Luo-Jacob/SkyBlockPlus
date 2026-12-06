package com.skyblockplus.progression;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.island.Island;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BankManager {
    public record BankLog(String playerName, String action, String currency, double amount, long timestamp) {}

    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final DatabaseManager db;

    public BankManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.db = db;
    }

    public double getCoinsLimit(Island island) {
        return config.getBaseBankLimit() * (island.getUpgradeLevel("BANK_LIMIT") + 1);
    }

    public boolean depositCoins(Player player, Island island, double amount) {
        if (amount <= 0) return false;
        double limit = getCoinsLimit(island);
        if (island.getBankCoins() + amount > limit) {
            lang.sendMessage(player, "messages.bank-limit-reached", limit);
            return false;
        }
        if (!plugin.getEconomyManager().withdrawCoins(player, amount)) {
            lang.sendMessage(player, "messages.not-enough-coins", amount);
            return false;
        }
        island.setBankCoins(island.getBankCoins() + amount);
        persistBank(island, player.getName(), "DEPOSIT", "COINS", amount);
        lang.sendMessage(player, "messages.bank-deposited", amount, "Coins");
        return true;
    }

    public boolean withdrawCoins(Player player, Island island, double amount) {
        if (amount <= 0 || island.getBankCoins() < amount) {
            lang.sendMessage(player, "messages.not-enough-coins", amount);
            return false;
        }
        island.setBankCoins(island.getBankCoins() - amount);
        plugin.getEconomyManager().depositCoins(player, amount);
        persistBank(island, player.getName(), "WITHDRAW", "COINS", amount);
        lang.sendMessage(player, "messages.bank-withdrawn", amount, "Coins");
        return true;
    }

    public boolean depositCrystals(Player player, Island island, int amount) {
        if (amount <= 0 || !plugin.getEconomyManager().withdrawCrystals(player.getUniqueId(), amount)) {
            lang.sendMessage(player, "messages.not-enough-crystals", amount);
            return false;
        }
        island.setBankCrystals(island.getBankCrystals() + amount);
        persistBank(island, player.getName(), "DEPOSIT", "CRYSTALS", amount);
        lang.sendMessage(player, "messages.bank-deposited", amount, "Crystals");
        return true;
    }

    public boolean withdrawCrystals(Player player, Island island, int amount) {
        if (amount <= 0 || island.getBankCrystals() < amount) {
            lang.sendMessage(player, "messages.not-enough-crystals", amount);
            return false;
        }
        island.setBankCrystals(island.getBankCrystals() - amount);
        plugin.getEconomyManager().addCrystals(player.getUniqueId(), amount);
        persistBank(island, player.getName(), "WITHDRAW", "CRYSTALS", amount);
        lang.sendMessage(player, "messages.bank-withdrawn", amount, "Crystals");
        return true;
    }

    public boolean depositExp(Player player, Island island, int amount) {
        int current = player.getTotalExperience();
        if (amount <= 0 || current < amount) {
            lang.sendMessage(player, "messages.not-enough-exp");
            return false;
        }
        player.giveExp(-amount);
        island.setBankExp(island.getBankExp() + amount);
        persistBank(island, player.getName(), "DEPOSIT", "EXP", amount);
        lang.sendMessage(player, "messages.bank-deposited", amount, "EXP");
        return true;
    }

    public boolean withdrawExp(Player player, Island island, int amount) {
        if (amount <= 0 || island.getBankExp() < amount) {
            lang.sendMessage(player, "messages.not-enough-exp");
            return false;
        }
        island.setBankExp(island.getBankExp() - amount);
        player.giveExp(amount);
        persistBank(island, player.getName(), "WITHDRAW", "EXP", amount);
        lang.sendMessage(player, "messages.bank-withdrawn", amount, "EXP");
        return true;
    }

    public List<BankLog> getRecentLogs(int islandId, int limit) {
        List<BankLog> logs = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT player_name, action, currency, amount, timestamp FROM island_bank_logs WHERE island_id=? ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, islandId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new BankLog(
                            rs.getString("player_name"),
                            rs.getString("action"),
                            rs.getString("currency"),
                            rs.getDouble("amount"),
                            rs.getLong("timestamp")
                    ));
                }
            }
        } catch (SQLException ignored) {
        }
        return logs;
    }

    private void persistBank(Island island, String actor, String action, String currency, double amount) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE islands SET bank_coins=?, bank_crystals=?, bank_exp=? WHERE id=?")) {
            ps.setDouble(1, island.getBankCoins());
            ps.setInt(2, island.getBankCrystals());
            ps.setInt(3, island.getBankExp());
            ps.setInt(4, island.getId());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO island_bank_logs (island_id, player_name, action, currency, amount, timestamp) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, island.getId());
            ps.setString(2, actor);
            ps.setString(3, action);
            ps.setString(4, currency);
            ps.setDouble(5, amount);
            ps.setLong(6, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }
}
