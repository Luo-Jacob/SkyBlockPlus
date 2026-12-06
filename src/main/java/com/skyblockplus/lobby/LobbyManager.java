package com.skyblockplus.lobby;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LobbyManager implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final DatabaseManager db;
    private Location lobbySpawn;

    public LobbyManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.db = db;
        loadLobbySpawn();
    }

    public void loadLobbySpawn() {
        String saved = null;
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT meta_value FROM server_meta WHERE meta_key='lobby_spawn'")) {
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) saved = rs.getString("meta_value");
            }
        } catch (SQLException ignored) {
        }

        if (saved != null) {
            String[] p = saved.split(";");
            if (p.length == 6) {
                World w = Bukkit.getWorld(p[0]);
                if (w != null) {
                    lobbySpawn = new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                            Double.parseDouble(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]));
                    return;
                }
            }
        }
        World w = Bukkit.getWorld(config.getLobbyWorld());
        if (w == null && !Bukkit.getWorlds().isEmpty()) {
            w = Bukkit.getWorlds().get(0);
        }
        if (w != null) {
            lobbySpawn = new Location(w, config.getLobbyX(), config.getLobbyY(), config.getLobbyZ(),
                    config.getLobbyYaw(), config.getLobbyPitch());
        }
    }

    public Location getLobbySpawn() {
        if (lobbySpawn == null || lobbySpawn.getWorld() == null) {
            loadLobbySpawn();
        }
        return lobbySpawn;
    }

    public void setLobby(Player admin) {
        Location loc = admin.getLocation().clone();
        this.lobbySpawn = loc;
        String val = loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";"
                + loc.getZ() + ";" + loc.getYaw() + ";" + loc.getPitch();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO server_meta (meta_key, meta_value) VALUES ('lobby_spawn', ?)")) {
            ps.setString(1, val);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(admin, "messages.lobby-set");
    }

    public void teleportLobby(Player player) {
        Location spawn = getLobbySpawn();
        if (spawn != null) {
            player.setWorldBorder(null);
            player.teleport(spawn);
        }
    }

    public boolean isInLobby(Location loc) {
        Location spawn = getLobbySpawn();
        int radius = config.getLobbyProtectRadius();
        if (spawn == null || loc == null || radius <= 0) return false;
        if (!spawn.getWorld().equals(loc.getWorld())) return false;
        return Math.abs(loc.getBlockX() - spawn.getBlockX()) <= radius
                && Math.abs(loc.getBlockZ() - spawn.getBlockZ()) <= radius;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!event.getPlayer().hasPermission("skyblockplus.admin") && isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!event.getPlayer().hasPermission("skyblockplus.admin") && isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player && isInLobby(event.getEntity().getLocation())) {
            if (plugin.getPvpArenaManager() != null && plugin.getPvpArenaManager().isInArena(event.getEntity().getLocation())) {
                return;
            }
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMobSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM
                && event.getEntity() instanceof Monster && isInLobby(event.getLocation())) {
            event.setCancelled(true);
        }
    }
}
