package com.skyblockplus.auth;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.*;

import java.util.UUID;

public class AuthListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final AuthManager auth;
    private final QQBindManager qq;

    public AuthListener(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang,
                        AuthManager auth, QQBindManager qq) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.auth = auth;
        this.qq = qq;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        UUID uuid = event.getUniqueId();
        String name = event.getName();
        boolean isOp = Bukkit.getOfflinePlayer(uuid).isOp()
                || Bukkit.getOperators().stream().anyMatch(op ->
                        uuid.equals(op.getUniqueId()) || (op.getName() != null && op.getName().equalsIgnoreCase(name)));
        if (qq.requiresQQBind(uuid, name, Bukkit.getOnlineMode(), isOp)) {
            String code = qq.getOrCreateCode(uuid, name);
            int expireMinutes = Math.max(1, config.getQqCodeExpireSeconds() / 60);
            String msg = lang.formatLang(LangManager.ZH_CN, "messages.qq-kick-bind",
                    config.getQqGroupDisplay(), code, expireMinutes);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, lang.component(msg));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawnLocation(org.spigotmc.event.player.PlayerSpawnLocationEvent event) {
        if (!event.getPlayer().hasPlayedBefore()
                && config.isLobbyTeleportFirstJoin()
                && plugin.getLobbyManager() != null) {
            org.bukkit.Location spawn = plugin.getLobbyManager().getLobbySpawn();
            if (spawn != null && spawn.getWorld() != null) {
                event.setSpawnLocation(spawn);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        if (event.isBedSpawn() || event.isAnchorSpawn() || plugin.getLobbyManager() == null) return;
        org.bukkit.Location spawn = plugin.getLobbyManager().getLobbySpawn();
        if (spawn == null || spawn.getWorld() == null) return;
        Player p = event.getPlayer();
        boolean inPvp = plugin.getPvpArenaManager() != null && plugin.getPvpArenaManager().isInArena(p.getLocation());
        if (inPvp || p.getWorld().equals(spawn.getWorld())) {
            event.setRespawnLocation(spawn);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        boolean shouldTeleportLobby = config.isLobbyTeleportFirstJoin()
                && (!config.isTeleportOnlyFirstJoin() || !p.hasPlayedBefore());
        if (shouldTeleportLobby && plugin.getLobbyManager() != null) {
            plugin.getLobbyManager().teleportLobby(p);
        }
        auth.onJoin(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        auth.onQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (auth.isAuthenticated(event.getPlayer())) return;
        if (event.getTo() != null && (event.getFrom().getBlockX() != event.getTo().getBlockX()
                || event.getFrom().getBlockZ() != event.getTo().getBlockZ())) {
            event.setTo(event.getFrom().setDirection(event.getTo().getDirection()));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (auth.isAuthenticated(event.getPlayer())) return;
        String lower = event.getMessage().toLowerCase().trim();
        if (lower.startsWith("/login ") || lower.equals("/login")
                || lower.startsWith("/l ") || lower.equals("/l")
                || lower.startsWith("/register ") || lower.equals("/register")
                || lower.startsWith("/reg ") || lower.equals("/reg")) {
            return;
        }
        event.setCancelled(true);
        lang.sendMessage(event.getPlayer(), "messages.auth-freeze-hint");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!auth.isAuthenticated(event.getPlayer())) {
            event.setCancelled(true);
            lang.sendMessage(event.getPlayer(), "messages.auth-freeze-hint");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!auth.isAuthenticated(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!auth.isAuthenticated(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!auth.isAuthenticated(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        if (!auth.isAuthenticated(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!auth.isAuthenticated(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && !auth.isAuthenticated(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p && !auth.isAuthenticated(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p && !auth.isAuthenticated(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player p && !auth.isAuthenticated(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player p && !auth.isAuthenticated(p)) event.setCancelled(true);
    }
}
