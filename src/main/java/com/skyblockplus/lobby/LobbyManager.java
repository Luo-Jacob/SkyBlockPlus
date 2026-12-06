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
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerMoveEvent;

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
        saveLobbySpawn(admin.getLocation());
        lang.sendMessage(admin, "messages.lobby-set");
    }

    public void saveLobbySpawn(Location source) {
        Location loc = source.clone();
        this.lobbySpawn = loc;
        String val = loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";"
                + loc.getZ() + ";" + loc.getYaw() + ";" + loc.getPitch();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO server_meta (meta_key, meta_value) VALUES ('lobby_spawn', ?)")) {
            ps.setString(1, val);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        if (loc.getWorld() != null) {
            loc.getWorld().setSpawnLocation(loc);
        }
    }

    public void ensureBuiltOnStartup() {
        boolean alreadyBuilt = hasMetaFlag("lobby_built");
        if (alreadyBuilt || !config.isLobbyAutoBuildOnStartup()) {
            Location current = getLobbySpawn();
            if (current != null && current.getWorld() != null) {
                current.getWorld().setSpawnLocation(current);
            }
            return;
        }
        World w = Bukkit.getWorld(config.getLobbyWorld());
        if (w == null && !Bukkit.getWorlds().isEmpty()) {
            w = Bukkit.getWorlds().get(0);
        }
        if (w == null) return;

        Location center = new Location(w, config.getLobbyX(), config.getLobbyY(), config.getLobbyZ(),
                config.getLobbyYaw(), config.getLobbyPitch());
        Location spawn = PresetMapBuilder.buildLobby(center);
        saveLobbySpawn(spawn);
        setMetaFlag("lobby_built");

        if (plugin.getNpcManager() != null && plugin.getNpcManager().listNpcs().isEmpty()) {
            int cx = center.getBlockX();
            int cy = center.getBlockY();
            int cz = center.getBlockZ();
            plugin.getNpcManager().createNpc(new Location(w, cx + 6.5, cy + 1.5, cz + 6.5, 135f, 0f), NpcType.CREATE_ISLAND, null);
            plugin.getNpcManager().createNpc(new Location(w, cx - 6.5, cy + 1.5, cz + 6.5, -135f, 0f), NpcType.HUB, null);
            plugin.getNpcManager().createNpc(new Location(w, cx + 6.5, cy + 1.5, cz - 6.5, 45f, 0f), NpcType.MARKET, null);
            plugin.getNpcManager().createNpc(new Location(w, cx - 6.5, cy + 1.5, cz - 6.5, -45f, 0f), NpcType.PVP_ARENA, null);
        }
        plugin.getLogger().info("Auto-built preset Sanctuary Lobby in primary world '" + w.getName()
                + "' at " + spawn.getBlockX() + "," + spawn.getBlockY() + "," + spawn.getBlockZ());
    }

    private boolean hasMetaFlag(String key) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT meta_value FROM server_meta WHERE meta_key=?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    private void setMetaFlag(String key) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO server_meta (meta_key, meta_value) VALUES (?, '1')")) {
            ps.setString(1, key);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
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

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!event.getPlayer().hasPermission("skyblockplus.admin") && isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!event.getPlayer().hasPermission("skyblockplus.admin") && isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (isInLobby(event.getLocation())) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (isInLobby(event.getBlock().getLocation())) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (isInLobby(event.getBlock().getLocation())
                && (event.getPlayer() == null || !event.getPlayer().hasPermission("skyblockplus.admin"))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent event) {
        if (isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (isInLobby(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVoidFallRescue(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null || to.getY() >= 40.0) return;
        Location spawn = getLobbySpawn();
        if (spawn == null || spawn.getWorld() == null || !spawn.getWorld().equals(to.getWorld())) return;
        int checkRadius = Math.max(40, config.getLobbyProtectRadius() + 20);
        if (Math.abs(to.getBlockX() - spawn.getBlockX()) <= checkRadius
                && Math.abs(to.getBlockZ() - spawn.getBlockZ()) <= checkRadius) {
            Player p = event.getPlayer();
            p.setFallDistance(0f);
            p.teleport(spawn);
            lang.sendMessage(p, "messages.void-rescued");
        }
    }
}
