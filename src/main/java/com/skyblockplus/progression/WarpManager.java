package com.skyblockplus.progression;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.island.Island;
import com.skyblockplus.island.IslandFlag;
import com.skyblockplus.island.IslandRole;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class WarpManager {
    public record IslandWarp(int id, int islandId, String name, String world, double x, double y, double z,
                             float yaw, float pitch, boolean isPublic) {
        public Location toLocation() {
            World w = Bukkit.getWorld(world);
            return w == null ? null : new Location(w, x, y, z, yaw, pitch);
        }
    }

    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final DatabaseManager db;

    public WarpManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.db = db;
    }

    public List<IslandWarp> getIslandWarps(int islandId) {
        List<IslandWarp> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM island_warps WHERE island_id=? ORDER BY id ASC")) {
            ps.setInt(1, islandId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readWarp(rs));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    public List<IslandWarp> getPublicWarps() {
        List<IslandWarp> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM island_warps WHERE is_public=1 ORDER BY id DESC")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readWarp(rs));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    private IslandWarp readWarp(ResultSet rs) throws SQLException {
        return new IslandWarp(
                rs.getInt("id"),
                rs.getInt("island_id"),
                rs.getString("warp_name"),
                rs.getString("world"),
                rs.getDouble("x"),
                rs.getDouble("y"),
                rs.getDouble("z"),
                rs.getFloat("yaw"),
                rs.getFloat("pitch"),
                rs.getInt("is_public") == 1
        );
    }

    public boolean createWarp(Player player, Island island, String warpName) {
        if (island == null) {
            lang.sendMessage(player, "messages.island-none");
            return false;
        }
        if (!island.getRole(player.getUniqueId()).isAtLeast(IslandRole.ADMIN)) {
            lang.sendMessage(player, "messages.protection-denied", "ADMIN");
            return false;
        }
        int limit = config.getBaseWarpLimit() + island.getUpgradeLevel("WARP_LIMIT") * 2;
        if (getIslandWarps(island.getId()).size() >= limit) {
            lang.sendMessage(player, "messages.island-warp-limit", limit);
            return false;
        }
        Location loc = player.getLocation();
        Island at = plugin.getIslandManager().getIslandAt(loc);
        if (at == null || at.getId() != island.getId()) {
            lang.sendMessage(player, "messages.protection-denied", "INSIDE_ISLAND");
            return false;
        }
        try (PreparedStatement ps = db.getConnection().prepareStatement("""
                INSERT OR REPLACE INTO island_warps (island_id, warp_name, world, x, y, z, yaw, pitch, is_public)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)
                """)) {
            ps.setInt(1, island.getId());
            ps.setString(2, warpName);
            ps.setString(3, loc.getWorld().getName());
            ps.setDouble(4, loc.getX());
            ps.setDouble(5, loc.getY());
            ps.setDouble(6, loc.getZ());
            ps.setFloat(7, loc.getYaw());
            ps.setFloat(8, loc.getPitch());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.island-warp-created", warpName);
        return true;
    }

    public void deleteWarp(Player player, Island island, String warpName) {
        if (island == null || !island.getRole(player.getUniqueId()).isAtLeast(IslandRole.ADMIN)) {
            lang.sendMessage(player, "messages.protection-denied", "ADMIN");
            return;
        }
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM island_warps WHERE island_id=? AND warp_name=?")) {
            ps.setInt(1, island.getId());
            ps.setString(2, warpName);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.island-warp-deleted", warpName);
    }

    public void teleportWarp(Player player, IslandWarp warp) {
        Island island = plugin.getIslandManager().getIsland(warp.islandId());
        if (island == null) return;
        if (island.isBanned(player.getUniqueId())) {
            lang.sendMessage(player, "messages.island-player-banned");
            return;
        }
        if (!island.isMember(player.getUniqueId()) && island.getSetting(IslandFlag.LOCKED)
                && !player.hasPermission("skyblockplus.admin")) {
            lang.sendMessage(player, "messages.island-locked");
            return;
        }
        Location loc = warp.toLocation();
        if (loc != null) {
            if (plugin.getUtilityManager() != null) {
                plugin.getUtilityManager().recordBackLocation(player);
            }
            player.teleport(loc);
            plugin.getIslandManager().syncPlayerWorldBorder(player, island);
        }
    }

    public void rateIsland(Player player, int islandId, int stars) {
        int clamped = Math.max(1, Math.min(5, stars));
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO island_ratings (island_id, player_uuid, stars) VALUES (?, ?, ?)")) {
            ps.setInt(1, islandId);
            ps.setString(2, player.getUniqueId().toString());
            ps.setInt(3, clamped);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.island-rated", clamped);
    }

    public double getAverageRating(int islandId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT AVG(stars) AS avg_stars FROM island_ratings WHERE island_id=?")) {
            ps.setInt(1, islandId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Math.round(rs.getDouble("avg_stars") * 10.0) / 10.0;
                }
            }
        } catch (SQLException ignored) {
        }
        return 0.0;
    }
}
