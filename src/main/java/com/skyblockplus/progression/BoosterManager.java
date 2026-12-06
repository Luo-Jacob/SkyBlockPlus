package com.skyblockplus.progression;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.island.Island;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.SQLException;

public class BoosterManager {
    private static final long DURATION_MS = 30 * 60 * 1000L;

    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;
    private final DatabaseManager db;

    public BoosterManager(SkyBlockPlusPlugin plugin, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.lang = lang;
        this.db = db;
    }

    public boolean activate(Player player, Island island, BoosterType type) {
        if (island == null) {
            lang.sendMessage(player, "messages.island-none");
            return false;
        }
        if (!plugin.getEconomyManager().withdrawCrystals(player.getUniqueId(), type.getCrystalCost())) {
            lang.sendMessage(player, "messages.not-enough-crystals", type.getCrystalCost());
            return false;
        }
        long base = Math.max(System.currentTimeMillis(), island.getBoosters().getOrDefault(type.name(), 0L));
        long nextExpiry = base + DURATION_MS;
        island.getBoosters().put(type.name(), nextExpiry);
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO island_boosters (island_id, booster_key, expires_at) VALUES (?, ?, ?)")) {
            ps.setInt(1, island.getId());
            ps.setString(2, type.name());
            ps.setLong(3, nextExpiry);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        if (type == BoosterType.FLY) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (island.isMember(p.getUniqueId())) {
                    plugin.getIslandManager().updateFlightForPlayer(p, island);
                }
            }
        }
        lang.sendMessage(player, "messages.booster-activated",
                lang.format(player, "boosters." + type.name()),
                island.getBoosterRemainingMinutes(type.name()));
        return true;
    }
}
