package com.skyblockplus.progression;

import com.skyblockplus.island.Island;
import com.skyblockplus.island.IslandManager;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerFishEvent;

public class MissionListener implements Listener {
    private final IslandManager islands;
    private final MissionManager missions;

    public MissionListener(IslandManager islands, MissionManager missions) {
        this.islands = islands;
        this.missions = missions;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        Island island = islands.getIsland(p);
        if (island == null) return;
        Material type = event.getBlock().getType();
        if (type == Material.COBBLESTONE || type == Material.STONE) {
            missions.addProgress(island, "MINE_COBBLE_64", 1);
        } else if (type.name().endsWith("_ORE")) {
            missions.addProgress(island, "MINE_ORE_32", 1);
        } else if (type.name().endsWith("_LOG")) {
            missions.addProgress(island, "CHOP_WOOD_32", 1);
        } else if (event.getBlock().getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge()) {
            missions.addProgress(island, "HARVEST_CROPS_64", 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKill(EntityDeathEvent event) {
        if (event.getEntity() instanceof Monster && event.getEntity().getKiller() != null) {
            Island island = islands.getIsland(event.getEntity().getKiller());
            missions.addProgress(island, "KILL_MOBS_25", 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            Island island = islands.getIsland(event.getPlayer());
            missions.addProgress(island, "FISH_CATCH_12", 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (event.getWhoClicked() instanceof Player p) {
            Island island = islands.getIsland(p);
            missions.addProgress(island, "CRAFT_ITEMS_32", 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmelt(FurnaceExtractEvent event) {
        Island island = islands.getIsland(event.getPlayer());
        missions.addProgress(island, "SMELT_ORES_32", event.getItemAmount());
    }
}
