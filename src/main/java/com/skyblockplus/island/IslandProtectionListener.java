package com.skyblockplus.island;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Openable;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleEntityCollisionEvent;
import org.bukkit.event.world.PortalCreateEvent;

import java.util.concurrent.ThreadLocalRandom;

public class IslandProtectionListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final IslandManager islands;

    public IslandProtectionListener(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, IslandManager islands) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.islands = islands;
    }

    public boolean isStrictVisitor(Player player, Location loc) {
        if (player == null || loc == null || loc.getWorld() == null || !islands.isSkyBlockWorld(loc.getWorld())) {
            return false;
        }
        if (player.hasPermission("skyblockplus.admin")) {
            return false;
        }
        Island island = islands.getIslandAt(loc);
        return island == null || island.getRole(player.getUniqueId()) == IslandRole.VISITOR;
    }

    private boolean checkFlag(Player player, Location loc, IslandFlag flag) {
        if (player == null || !islands.isSkyBlockWorld(loc.getWorld())) {
            return true;
        }
        if (player.hasPermission("skyblockplus.admin")) {
            return true;
        }
        Island island = islands.getIslandAt(loc);
        if (island == null) {
            lang.sendMessage(player, "messages.visitor-denied");
            return false;
        }
        if (island.getRole(player.getUniqueId()) == IslandRole.VISITOR) {
            lang.sendMessage(player, "messages.visitor-denied");
            return false;
        }
        if (!island.hasPermission(player.getUniqueId(), flag)) {
            lang.sendMessage(player, "messages.protection-denied", lang.format(player, "flags." + flag.name()));
            return false;
        }
        return true;
    }

    // Bug Audit Fix: also protect against visitors placing/breaking via Minecart/TNT/Fluid or Bucket Empty/Fill
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!checkFlag(event.getPlayer(), event.getBlock().getLocation(), IslandFlag.BLOCK_PLACE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!checkFlag(event.getPlayer(), event.getBlock().getLocation(), IslandFlag.BLOCK_BREAK)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!checkFlag(event.getPlayer(), event.getBlock().getLocation(), IslandFlag.BLOCK_BREAK)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!checkFlag(event.getPlayer(), event.getBlock().getLocation(), IslandFlag.BLOCK_PLACE)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        Location checkLoc = block != null ? block.getLocation() : player.getLocation();
        if (!islands.isSkyBlockWorld(checkLoc.getWorld())) return;

        // Strict Visitor Lockdown: visitors may only move, no block/item/crop interaction whatsoever
        if (isStrictVisitor(player, checkLoc)) {
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK || event.getAction() == Action.LEFT_CLICK_BLOCK
                    || event.getAction() == Action.PHYSICAL) {
                event.setCancelled(true);
                if (event.getAction() != Action.PHYSICAL) {
                    lang.sendMessage(player, "messages.visitor-denied");
                }
                return;
            }
        }
        if (block == null) return;
        if (block.getState() instanceof Container) {
            if (!checkFlag(player, block.getLocation(), IslandFlag.CONTAINER_ACCESS)) {
                event.setCancelled(true);
            }
            return;
        }
        if (block.getBlockData() instanceof Openable) {
            if (!checkFlag(player, block.getLocation(), IslandFlag.DOOR_USE)) {
                event.setCancelled(true);
            }
            return;
        }
        Material type = block.getType();
        if (type == Material.LEVER || type.name().contains("BUTTON") || type.name().contains("PRESSURE_PLATE")
                || type == Material.REPEATER || type == Material.COMPARATOR || type == Material.DAYLIGHT_DETECTOR) {
            if (!checkFlag(player, block.getLocation(), IslandFlag.REDSTONE_USE)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (isStrictVisitor(event.getPlayer(), event.getRightClicked().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(event.getPlayer(), "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (isStrictVisitor(event.getPlayer(), event.getRightClicked().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (isStrictVisitor(event.getPlayer(), event.getRightClicked().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(event.getPlayer(), "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        if (event.getRemover() instanceof Player p && isStrictVisitor(p, event.getEntity().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(p, "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVehicleEnter(VehicleEnterEvent event) {
        if (event.getEntered() instanceof Player p && isStrictVisitor(p, event.getVehicle().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(p, "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        if (event.getAttacker() instanceof Player p && isStrictVisitor(p, event.getVehicle().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(p, "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVisitorFish(PlayerFishEvent event) {
        if (isStrictVisitor(event.getPlayer(), event.getPlayer().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(event.getPlayer(), "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVisitorProjectile(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Player p && isStrictVisitor(p, p.getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(p, "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!islands.isSkyBlockWorld(event.getEntity().getWorld())) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }
        if (attacker == null) return;
        if (event.getEntity() instanceof Player) {
            if (!checkFlag(attacker, event.getEntity().getLocation(), IslandFlag.PVP)) {
                event.setCancelled(true);
            }
        } else if (event.getEntity() instanceof Animals) {
            if (!checkFlag(attacker, event.getEntity().getLocation(), IslandFlag.ANIMAL_DAMAGE)) {
                event.setCancelled(true);
            }
        } else if (event.getEntity() instanceof Monster) {
            if (!checkFlag(attacker, event.getEntity().getLocation(), IslandFlag.MONSTER_DAMAGE)) {
                event.setCancelled(true);
            }
        } else if (isStrictVisitor(attacker, event.getEntity().getLocation())) {
            event.setCancelled(true);
            lang.sendMessage(attacker, "messages.visitor-denied");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVehicleCollide(VehicleEntityCollisionEvent event) {
        if (event.getEntity() instanceof Player p && isStrictVisitor(p, event.getVehicle().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player p && isStrictVisitor(p, p.getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && islands.isSkyBlockWorld(p.getWorld())) {
            if (!checkFlag(p, event.getItem().getLocation(), IslandFlag.ITEM_PICKUP)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Player p = event.getPlayer();
        if (islands.isSkyBlockWorld(p.getWorld())) {
            if (!checkFlag(p, p.getLocation(), IslandFlag.ITEM_DROP)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!islands.isSkyBlockWorld(event.getLocation().getWorld())) return;
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return;
        Island island = islands.getIslandAt(event.getLocation());
        if (island == null) return;
        if (event.getEntity() instanceof Animals && !island.getSetting(IslandFlag.ANIMAL_SPAWN)) {
            event.setCancelled(true);
        } else if (event.getEntity() instanceof Monster && !island.getSetting(IslandFlag.MONSTER_SPAWN)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockSpread(BlockSpreadEvent event) {
        if (!islands.isSkyBlockWorld(event.getBlock().getWorld())) return;
        if (event.getNewState().getType() == Material.FIRE) {
            Island island = islands.getIslandAt(event.getBlock().getLocation());
            if (island != null && !island.getSetting(IslandFlag.FIRE_SPREAD)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (!islands.isSkyBlockWorld(event.getLocation().getWorld())) return;
        Island island = islands.getIslandAt(event.getLocation());
        if (island == null || !island.getSetting(IslandFlag.MOB_GRIEFING)) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent event) {
        if (!islands.isSkyBlockWorld(event.getBlock().getWorld())) return;
        Island island = islands.getIslandAt(event.getBlock().getLocation());
        if (island != null && !island.getSetting(IslandFlag.LEAF_DECAY)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null) return;
        Player player = event.getPlayer();
        if (!islands.isSkyBlockWorld(to.getWorld())) {
            if (!player.isCollidable()) player.setCollidable(true);
            return;
        }
        syncVisitorCollision(player, to);

        // Void Teleport Protection (IridiumSkyblock-inspired enhancement)
        if (to.getY() < to.getWorld().getMinHeight() + 2) {
            Island at = islands.getIslandAt(to);
            Island targetIsland = at != null ? at : islands.getIsland(player);
            if (targetIsland != null && (targetIsland.getSetting(IslandFlag.VOID_TELEPORT)
                    || targetIsland.getUpgradeLevel("VOID_PROTECTION") > 0)) {
                player.setFallDistance(0f);
                islands.teleportHome(player, targetIsland);
                lang.sendMessage(player, "messages.void-saved");
                return;
            }
        }

        // Entering another island check (ban/lock + border/flight sync)
        if (event.getFrom().getBlockX() >> 4 != to.getBlockX() >> 4
                || event.getFrom().getBlockZ() >> 4 != to.getBlockZ() >> 4) {
            Island at = islands.getIslandAt(to);
            if (at != null) {
                if (at.isBanned(player.getUniqueId()) && !player.hasPermission("skyblockplus.admin")) {
                    event.setCancelled(true);
                    lang.sendMessage(player, "messages.island-player-banned");
                    return;
                }
                if (!at.isMember(player.getUniqueId()) && !at.getCoops().containsKey(player.getUniqueId())
                        && at.getSetting(IslandFlag.LOCKED) && !player.hasPermission("skyblockplus.admin")) {
                    event.setCancelled(true);
                    lang.sendMessage(player, "messages.island-locked");
                    return;
                }
                islands.syncPlayerWorldBorder(player, at);
                islands.updateFlightForPlayer(player, at);
            }
        }
    }

    // Upgraded Cobblestone Generator Ore Spawning
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCobbleForm(BlockFormEvent event) {
        if (!islands.isSkyBlockWorld(event.getBlock().getWorld())) return;
        Material formed = event.getNewState().getType();
        if (formed != Material.COBBLESTONE && formed != Material.STONE) return;
        Island island = islands.getIslandAt(event.getBlock().getLocation());
        if (island == null) return;
        int oreLevel = island.getUpgradeLevel("ORE_GENERATOR");
        if (oreLevel <= 0) return;

        int roll = ThreadLocalRandom.current().nextInt(100);
        Material replacement = null;
        if (roll < 3 * oreLevel) {
            int tier = ThreadLocalRandom.current().nextInt(100);
            if (tier < 35) replacement = Material.COAL_ORE;
            else if (tier < 60) replacement = Material.COPPER_ORE;
            else if (tier < 80) replacement = Material.IRON_ORE;
            else if (tier < 92 && oreLevel >= 2) replacement = Material.GOLD_ORE;
            else if (tier < 97 && oreLevel >= 3) replacement = Material.REDSTONE_ORE;
            else if (oreLevel >= 4) replacement = Material.DIAMOND_ORE;
            else if (oreLevel >= 5 && tier >= 98) replacement = Material.EMERALD_ORE;
        }
        if (replacement != null) {
            event.getNewState().setType(replacement);
        }
    }

    // Crop Growth Upgrade & Farming Booster
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropGrow(BlockGrowEvent event) {
        if (!islands.isSkyBlockWorld(event.getBlock().getWorld())) return;
        Island island = islands.getIslandAt(event.getBlock().getLocation());
        if (island == null) return;
        int cropLevel = island.getUpgradeLevel("CROP_GROWTH");
        boolean boost = island.isBoosterActive("FARMING");
        if (cropLevel > 0 || boost) {
            if (event.getNewState().getBlockData() instanceof org.bukkit.block.data.Ageable ageable) {
                int bonus = (cropLevel > 0 ? 1 : 0) + (boost ? 1 : 0);
                ageable.setAge(Math.min(ageable.getMaximumAge(), ageable.getAge() + bonus));
                event.getNewState().setBlockData(ageable);
            }
        }
    }

    // Spawner Booster & Upgrade
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerSpawn(SpawnerSpawnEvent event) {
        if (!islands.isSkyBlockWorld(event.getLocation().getWorld())) return;
        Island island = islands.getIslandAt(event.getLocation());
        if (island == null) return;
        if (island.getUpgradeLevel("SPAWNER_RATE") > 0 || island.isBoosterActive("SPAWNER")) {
            if (event.getSpawner() != null) {
                int reduction = island.getUpgradeLevel("SPAWNER_RATE") * 30 + (island.isBoosterActive("SPAWNER") ? 80 : 0);
                event.getSpawner().setDelay(Math.max(40, event.getSpawner().getDelay() - reduction));
            }
        }
    }

    // Double EXP Booster
    @EventHandler
    public void onPlayerExp(PlayerExpChangeEvent event) {
        Player p = event.getPlayer();
        if (!islands.isSkyBlockWorld(p.getWorld())) return;
        Island island = islands.getIslandAt(p.getLocation());
        if (island != null && island.isBoosterActive("EXP")) {
            event.setAmount(event.getAmount() * 2);
        }
    }

    // Sync Nether/End portal travel to island center in target dimension (respecting Nether > 100 unlock & borders)
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        Player p = event.getPlayer();
        if (!islands.isSkyBlockWorld(p.getWorld())) return;
        Island island = islands.getIslandAt(p.getLocation());
        if (island == null) return;
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            World nether = Bukkit.getWorld(config.getNetherName());
            if (nether != null && !p.getWorld().equals(nether)) {
                int req = config.getNetherUnlockLevel();
                if (island.getLevel() <= req && !p.hasPermission("skyblockplus.admin")) {
                    event.setCancelled(true);
                    lang.sendMessage(p, "messages.nether-locked-level", req, island.getLevel());
                    return;
                }
                event.setTo(new Location(nether, island.getCenterX() + 0.5, config.getSpawnY() + 1.1, island.getCenterZ() + 0.5));
            } else {
                World ow = Bukkit.getWorld(config.getOverworldName());
                if (ow != null) {
                    event.setTo(new Location(ow, island.getCenterX() + 0.5, config.getSpawnY() + 1.1, island.getCenterZ() + 0.5));
                }
            }
            Bukkit.getScheduler().runTask(plugin, () -> islands.syncPlayerWorldBorder(p, island));
        } else if (event.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            World end = Bukkit.getWorld(config.getEndName());
            if (end != null && !p.getWorld().equals(end)) {
                event.setTo(new Location(end, island.getCenterX() + 0.5, config.getSpawnY() + 1.1, island.getCenterZ() + 0.5));
            } else {
                World ow = Bukkit.getWorld(config.getOverworldName());
                if (ow != null) {
                    event.setTo(new Location(ow, island.getCenterX() + 0.5, config.getSpawnY() + 1.1, island.getCenterZ() + 0.5));
                }
            }
            Bukkit.getScheduler().runTask(plugin, () -> islands.syncPlayerWorldBorder(p, island));
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player p = event.getPlayer();
        if (!islands.isSkyBlockWorld(p.getWorld())) {
            p.setWorldBorder(null);
            p.setCollidable(true);
            return;
        }
        syncVisitorCollision(p, p.getLocation());
        Island at = islands.getIslandAt(p.getLocation());
        if (at == null) at = islands.getIsland(p);
        if (at != null) {
            islands.syncPlayerWorldBorder(p, at);
            islands.updateFlightForPlayer(p, at);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() != null) {
            syncVisitorCollision(event.getPlayer(), event.getTo());
        }
    }

    @EventHandler
    public void onPortalCreate(PortalCreateEvent event) {
        if (islands.isSkyBlockWorld(event.getWorld()) && event.getReason() == PortalCreateEvent.CreateReason.NETHER_PAIR) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        syncVisitorCollision(p, p.getLocation());
        Island at = islands.getIslandAt(p.getLocation());
        if (at != null) {
            islands.syncPlayerWorldBorder(p, at);
            islands.updateFlightForPlayer(p, at);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.getPlayer().setCollidable(true);
    }

    private void syncVisitorCollision(Player player, Location loc) {
        boolean shouldCollide = !isStrictVisitor(player, loc);
        if (player.isCollidable() != shouldCollide) {
            player.setCollidable(shouldCollide);
        }
    }
}
