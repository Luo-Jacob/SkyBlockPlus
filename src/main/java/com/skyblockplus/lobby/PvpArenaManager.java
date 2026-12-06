package com.skyblockplus.lobby;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PvpArenaManager implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final DatabaseManager db;
    private Location arenaSpawn;
    private final Map<String, Long> killCooldowns = new ConcurrentHashMap<>();

    public PvpArenaManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.db = db;
        loadArenaSpawn();
    }

    public void loadArenaSpawn() {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT meta_value FROM server_meta WHERE meta_key='pvp_arena_spawn'")) {
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String[] p = rs.getString("meta_value").split(";");
                    if (p.length == 6) {
                        World w = Bukkit.getWorld(p[0]);
                        if (w != null) {
                            arenaSpawn = new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                                    Double.parseDouble(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public Location getArenaSpawn() {
        if (arenaSpawn == null || arenaSpawn.getWorld() == null) {
            loadArenaSpawn();
        }
        return arenaSpawn;
    }

    public void setArenaSpawn(Player admin) {
        saveArenaSpawn(admin.getLocation());
        lang.sendMessage(admin, "messages.pvp-set");
    }

    public void saveArenaSpawn(Location source) {
        Location loc = source.clone();
        this.arenaSpawn = loc;
        String val = loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";"
                + loc.getZ() + ";" + loc.getYaw() + ";" + loc.getPitch();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO server_meta (meta_key, meta_value) VALUES ('pvp_arena_spawn', ?)")) {
            ps.setString(1, val);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public void ensureBuiltOnStartup() {
        if (!config.isPvpArenaEnabled() || !config.isPvpAutoBuildOnStartup() || hasMetaFlag("pvp_built")) {
            return;
        }
        Location lobby = plugin.getLobbyManager() != null ? plugin.getLobbyManager().getLobbySpawn() : null;
        World w = lobby != null && lobby.getWorld() != null ? lobby.getWorld() : Bukkit.getWorld(config.getLobbyWorld());
        if (w == null && !Bukkit.getWorlds().isEmpty()) {
            w = Bukkit.getWorlds().get(0);
        }
        if (w == null) return;

        int baseX = lobby != null ? lobby.getBlockX() : (int) config.getLobbyX();
        int baseY = lobby != null ? Math.max(64, lobby.getBlockY() - 1) : Math.max(64, (int) config.getLobbyY());
        int baseZ = lobby != null ? lobby.getBlockZ() : (int) config.getLobbyZ();
        Location center = new Location(w, baseX + config.getPvpOffsetX(), baseY, baseZ + config.getPvpOffsetZ());
        Location spawn = PresetMapBuilder.buildPvpArena(center);
        saveArenaSpawn(spawn);
        setMetaFlag("pvp_built");
        plugin.getLogger().info("Auto-built preset PvP Colosseum Arena in primary world '" + w.getName()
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

    public boolean isInArena(Location loc) {
        Location spawn = getArenaSpawn();
        int radius = config.getPvpArenaRadius();
        if (!config.isPvpArenaEnabled() || spawn == null || loc == null || loc.getWorld() == null) return false;
        if (!spawn.getWorld().equals(loc.getWorld())) return false;
        return Math.abs(loc.getBlockX() - spawn.getBlockX()) <= radius
                && Math.abs(loc.getBlockZ() - spawn.getBlockZ()) <= radius;
    }

    public void teleportToArena(Player player) {
        if (!config.isPvpArenaEnabled()) return;
        Location spawn = getArenaSpawn();
        if (spawn == null) {
            lang.sendMessage(player, "messages.pvp-not-set");
            return;
        }
        if (plugin.getUtilityManager() != null) {
            plugin.getUtilityManager().recordBackLocation(player);
        }
        player.setWorldBorder(null);
        if (!player.hasPermission("skyblockplus.admin")
                && player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
        player.teleport(spawn);
        lang.sendMessage(player, "messages.pvp-teleported");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!event.getPlayer().hasPermission("skyblockplus.admin") && isInArena(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!event.getPlayer().hasPermission("skyblockplus.admin") && isInArena(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        if (!isInArena(victim.getLocation())) return;

        if (config.isPvpArenaKeepInventory()) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setKeepLevel(true);
            event.setDroppedExp(0);
        }

        Player killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            String key = killer.getUniqueId() + ":" + victim.getUniqueId();
            long now = System.currentTimeMillis();
            long cooldownMs = config.getPvpKillCooldownSeconds() * 1000L;
            Long last = killCooldowns.get(key);
            if (last == null || now - last >= cooldownMs) {
                killCooldowns.put(key, now);
                double coins = config.getPvpKillRewardCoins();
                int crystals = config.getPvpKillRewardCrystals();
                if (coins > 0) plugin.getEconomyManager().depositCoins(killer, coins);
                if (crystals > 0) plugin.getEconomyManager().addCrystals(killer.getUniqueId(), crystals);
                killer.playSound(killer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
                lang.sendMessage(killer, "messages.pvp-kill-reward", victim.getName(), coins, crystals);
            }
        }
    }
}
