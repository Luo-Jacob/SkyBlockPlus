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
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AuthListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final AuthManager auth;
    private final QQBindManager qq;
    private final Map<UUID, BukkitTask> qqRemindTasks = new ConcurrentHashMap<>();

    public AuthListener(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang,
                        AuthManager auth, QQBindManager qq) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.auth = auth;
        this.qq = qq;
    }

    private boolean isFrozen(Player p) {
        return !auth.isAuthenticated(p) || qq.isWaitingInLobby(p.getUniqueId());
    }

    public void onQqBoundOnline(UUID uuid) {
        BukkitTask task = qqRemindTasks.remove(uuid);
        if (task != null) task.cancel();
        Player p = Bukkit.getPlayer(uuid);
        if (p != null && p.isOnline()) {
            lang.sendMessage(p, "messages.qq-lobby-unlocked");
            auth.onJoin(p);
        }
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
            if (config.isQqKickOnJoin()) {
                qq.clearWaitingInLobby(uuid);
                int expireMinutes = Math.max(1, config.getQqCodeExpireSeconds() / 60);
                String msg = lang.formatLang(LangManager.ZH_CN, "messages.qq-kick-bind",
                        config.getQqGroupDisplay(), code, expireMinutes);
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, lang.component(msg));
            } else {
                qq.markWaitingInLobby(uuid);
            }
        } else {
            qq.clearWaitingInLobby(uuid);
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
        // Players' set bed or respawn anchor overrides the default Lobby respawn
        if (event.isBedSpawn() || event.isAnchorSpawn() || plugin.getLobbyManager() == null) return;
        org.bukkit.Location spawn = plugin.getLobbyManager().getLobbySpawn();
        if (spawn != null && spawn.getWorld() != null) {
            event.setRespawnLocation(spawn);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        boolean inUnusedDefaultWorld = !"world".equalsIgnoreCase(config.getLobbyWorld())
                && "world".equalsIgnoreCase(p.getWorld().getName());
        boolean shouldTeleportLobby = config.isLobbyTeleportFirstJoin()
                && (!config.isTeleportOnlyFirstJoin() || !p.hasPlayedBefore());
        if ((shouldTeleportLobby || inUnusedDefaultWorld || qq.isWaitingInLobby(p.getUniqueId())) && plugin.getLobbyManager() != null) {
            plugin.getLobbyManager().teleportLobby(p);
        }

        if (qq.isWaitingInLobby(p.getUniqueId())) {
            String code = qq.getOrCreateCode(p.getUniqueId(), p.getName());
            lang.sendMessage(p, "messages.qq-lobby-wait-prompt", config.getQqGroupDisplay(), code);
            BukkitTask existing = qqRemindTasks.remove(p.getUniqueId());
            if (existing != null) existing.cancel();
            BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (!p.isOnline() || !qq.isWaitingInLobby(p.getUniqueId())) {
                    BukkitTask t = qqRemindTasks.remove(p.getUniqueId());
                    if (t != null) t.cancel();
                    return;
                }
                String cur = qq.getOrCreateCode(p.getUniqueId(), p.getName());
                lang.sendMessage(p, "messages.qq-lobby-wait-prompt", config.getQqGroupDisplay(), cur);
            }, 200L, 200L);
            qqRemindTasks.put(p.getUniqueId(), task);
            return;
        }
        auth.onJoin(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        BukkitTask t = qqRemindTasks.remove(uuid);
        if (t != null) t.cancel();
        qq.clearWaitingInLobby(uuid);
        auth.onQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!isFrozen(event.getPlayer())) return;
        if (event.getTo() != null && (event.getFrom().getBlockX() != event.getTo().getBlockX()
                || event.getFrom().getBlockZ() != event.getTo().getBlockZ())) {
            event.setTo(event.getFrom().setDirection(event.getTo().getDirection()));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player p = event.getPlayer();
        if (!isFrozen(p)) return;
        if (qq.isWaitingInLobby(p.getUniqueId())) {
            event.setCancelled(true);
            String code = qq.getOrCreateCode(p.getUniqueId(), p.getName());
            lang.sendMessage(p, "messages.qq-lobby-wait-prompt", config.getQqGroupDisplay(), code);
            return;
        }
        String lower = event.getMessage().toLowerCase().trim();
        if (lower.startsWith("/login ") || lower.equals("/login")
                || lower.startsWith("/l ") || lower.equals("/l")
                || lower.startsWith("/register ") || lower.equals("/register")
                || lower.startsWith("/reg ") || lower.equals("/reg")) {
            return;
        }
        event.setCancelled(true);
        lang.sendMessage(p, "messages.auth-freeze-hint");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        if (!isFrozen(p)) return;
        event.setCancelled(true);
        if (qq.isWaitingInLobby(p.getUniqueId())) {
            String code = qq.getOrCreateCode(p.getUniqueId(), p.getName());
            lang.sendMessage(p, "messages.qq-lobby-wait-prompt", config.getQqGroupDisplay(), code);
        } else {
            lang.sendMessage(p, "messages.auth-freeze-hint");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (isFrozen(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (isFrozen(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (isFrozen(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        if (isFrozen(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isFrozen(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && isFrozen(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p && isFrozen(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p && isFrozen(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player p && isFrozen(p)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player p && isFrozen(p)) event.setCancelled(true);
    }
}
