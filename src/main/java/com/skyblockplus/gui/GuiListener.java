package com.skyblockplus.gui;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

import java.util.function.Consumer;

public class GuiListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;

    public GuiListener(SkyBlockPlusPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getRawSlot() < 0 || event.getRawSlot() >= GuiHolder.SIZE) {
            return;
        }
        Consumer<InventoryClickEvent> action = holder.getAction(event.getRawSlot());
        if (action != null) {
            if (config.isPlaySounds()) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.15f);
            }
            action.accept(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof GuiHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (!config.isShiftFOpenMenu()) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isSneaking()) {
            event.setCancelled(true);
            if (plugin.getGuiManager() != null) {
                plugin.getGuiManager().openHub(player);
            }
        }
    }
}
