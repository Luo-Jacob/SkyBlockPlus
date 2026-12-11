package com.skyblockplus.util;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AfkManager implements Listener {
    public enum AfkState {
        ACTIVE, WARN, KICK
    }

    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final Map<UUID, Long> lastActivity = new ConcurrentHashMap<>();
    private final Set<UUID> warned = ConcurrentHashMap.newKeySet();
    private BukkitTask checkTask;

    public AfkManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
    }

    public static AfkState evaluateAfkState(long idleMs, long timeoutMs, long warnBeforeMs) {
        if (idleMs >= timeoutMs) {
            return AfkState.KICK;
        }
        long effectiveWarnMs = Math.min(warnBeforeMs, timeoutMs / 2L);
        if (effectiveWarnMs > 0 && idleMs >= timeoutMs - effectiveWarnMs) {
            return AfkState.WARN;
        }
        return AfkState.ACTIVE;
    }

    public void markActive(UUID uuid) {
        if (uuid == null) return;
        lastActivity.put(uuid, System.currentTimeMillis());
        warned.remove(uuid);
    }

    public void startTask() {
        stopTask();
        long now = System.currentTimeMillis();
        for (Player online : Bukkit.getOnlinePlayers()) {
            lastActivity.putIfAbsent(online.getUniqueId(), now);
        }
        if (!config.isAfkEnabled()) return;

        checkTask = Bukkit.getScheduler().runTaskTimer(plugin, this::checkIdlePlayers, 100L, 100L);
    }

    public void stopTask() {
        if (checkTask != null) {
            checkTask.cancel();
            checkTask = null;
        }
    }

    private void checkIdlePlayers() {
        if (!config.isAfkEnabled()) return;
        long now = System.currentTimeMillis();
        long timeoutMs = config.getAfkTimeoutMinutes() * 60_000L;
        long warnBeforeMs = config.getAfkWarnBeforeSeconds() * 1000L;

        for (Player p : Bukkit.getOnlinePlayers()) {
            if ((config.isAfkBypassOps() && p.isOp())
                    || p.hasPermission("skyblockplus.afk.bypass")
                    || p.hasPermission("skyblockplus.admin")) {
                continue;
            }
            UUID uuid = p.getUniqueId();
            long last = lastActivity.computeIfAbsent(uuid, k -> now);
            long idleMs = Math.max(0L, now - last);
            AfkState state = evaluateAfkState(idleMs, timeoutMs, warnBeforeMs);
            if (state == AfkState.KICK) {
                lastActivity.remove(uuid);
                warned.remove(uuid);
                p.kick(lang.component(p, "messages.afk-kick-reason"));
            } else if (state == AfkState.WARN && warned.add(uuid)) {
                long remSec = Math.max(1L, (timeoutMs - idleMs + 999L) / 1000L);
                lang.sendMessage(p, "messages.afk-warning", remSec);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.0f);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        lastActivity.remove(uuid);
        warned.remove(uuid);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        boolean rotated = Math.abs(from.getYaw() - to.getYaw()) > 0.5f
                || Math.abs(from.getPitch() - to.getPitch()) > 0.5f;
        boolean movedBlock = from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ();
        if (rotated || (movedBlock && !from.getBlock().isLiquid() && !to.getBlock().isLiquid())) {
            markActive(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player p) {
            markActive(p.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemHeld(PlayerItemHeldEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        markActive(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p) {
            markActive(p.getUniqueId());
        }
    }
}
