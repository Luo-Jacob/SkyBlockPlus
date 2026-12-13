package com.skyblockplus.essentials;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.island.Island;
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
import java.util.concurrent.ConcurrentHashMap;

public class UtilityManager {
    public record TitleDef(String id, String displayZh, String displayEn,
                           int requiredIslandLevel, double coinCost, int crystalCost) {
        public String getDisplay(String lang) {
            return LangManager.ZH_CN.equals(lang) ? displayZh : displayEn;
        }
    }

    public static final List<TitleDef> TITLES = List.of(
            new TitleDef("ISLAND_PIONEER", "&a[空岛拓荒者]", "&a[Island Pioneer]", 0, 0, 0),
            new TitleDef("STAR_FARMER", "&e[星辰农夫]", "&e[Star Farmer]", 0, 500, 0),
            new TitleDef("SKY_ENGINEER", "&b[天空工程师]", "&b[Sky Engineer]", 0, 800, 0),
            new TitleDef("RESOURCE_EXPLORER", "&2[资源探索者]", "&2[Resource Explorer]", 51, 0, 0),
            new TitleDef("ARCANE_MAGE", "&d[虚空魔导士]", "&d[Void Mage]", 0, 0, 10),
            new TitleDef("NETHER_CONQUEROR", "&c[炼狱征服者]", "&c[Nether Conqueror]", 101, 0, 0),
            new TitleDef("ISLAND_TYCOON", "&6[空岛大亨]", "&6[Sky Tycoon]", 0, 5000, 0),
            new TitleDef("END_SOVEREIGN", "&5[末地主宰]", "&5[End Sovereign]", 201, 0, 0),
            new TitleDef("CRYSTAL_LORD", "&b[晶体领主]", "&b[Crystal Lord]", 0, 0, 25),
            new TitleDef("SKYBLOCK_LEGEND", "&6&l[空岛传奇]", "&6&l[SkyBlock Legend]", 300, 0, 0)
    );

    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final DatabaseManager db;
    private final Map<UUID, Location> backLocations = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> pendingTpa = new ConcurrentHashMap<>();
    private final Map<UUID, String> activeTitles = new ConcurrentHashMap<>();
    private final Map<UUID, Long> healCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> feedCooldowns = new ConcurrentHashMap<>();

    public UtilityManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.db = db;
    }

    public void recordBackLocation(Player player) {
        backLocations.put(player.getUniqueId(), player.getLocation().clone());
    }

    public void teleportBack(Player player) {
        Location loc = backLocations.get(player.getUniqueId());
        if (loc == null) {
            lang.sendMessage(player, "messages.back-none");
            return;
        }
        Location cur = player.getLocation().clone();
        player.teleport(loc);
        backLocations.put(player.getUniqueId(), cur);
        lang.sendMessage(player, "messages.back-teleported");
    }

    public void teleportSpawn(Player player) {
        recordBackLocation(player);
        player.setWorldBorder(null);
        if (plugin.getLobbyManager() != null && plugin.getLobbyManager().getLobbySpawn() != null) {
            plugin.getLobbyManager().teleportLobby(player);
        } else {
            World main = Bukkit.getWorlds().get(0);
            player.teleport(main.getSpawnLocation());
        }
        lang.sendMessage(player, "messages.spawn-teleported");
    }

    private boolean isBlockedInPvpArena(Player player) {
        if (!player.hasPermission("skyblockplus.admin")
                && plugin.getPvpArenaManager() != null
                && plugin.getPvpArenaManager().isInArena(player.getLocation())) {
            lang.sendMessage(player, "messages.pvp-disabled-utility");
            return true;
        }
        return false;
    }

    public void toggleFly(Player player) {
        if (!player.hasPermission("skyblockplus.fly")) {
            lang.sendMessage(player, "messages.no-permission");
            return;
        }
        if (isBlockedInPvpArena(player)) return;
        if (!config.isFlyInResourceWorld() && !player.hasPermission("skyblockplus.admin")
                && plugin.getResourceWorldManager() != null
                && plugin.getResourceWorldManager().isResourceWorld(player.getWorld())) {
            lang.sendMessage(player, "messages.fly-disabled-resource");
            return;
        }
        boolean next = !player.getAllowFlight();
        player.setAllowFlight(next);
        if (!next) player.setFlying(false);
        lang.sendMessage(player, "messages.fly-toggled", lang.format(player, next ? "gui.status-on" : "gui.status-off"));
    }

    public void healPlayer(Player player) {
        if (!player.hasPermission("skyblockplus.heal")) {
            lang.sendMessage(player, "messages.no-permission");
            return;
        }
        if (isBlockedInPvpArena(player)) return;
        if (!checkCooldown(player, healCooldowns, config.getHealCooldownSeconds())) return;
        player.setHealth(player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.setFireTicks(0);
        lang.sendMessage(player, "messages.healed");
    }

    public void feedPlayer(Player player) {
        if (!player.hasPermission("skyblockplus.heal")) {
            lang.sendMessage(player, "messages.no-permission");
            return;
        }
        if (isBlockedInPvpArena(player)) return;
        if (!checkCooldown(player, feedCooldowns, config.getFeedCooldownSeconds())) return;
        player.setFoodLevel(20);
        player.setSaturation(20f);
        lang.sendMessage(player, "messages.fed");
    }

    private boolean checkCooldown(Player player, Map<UUID, Long> map, int seconds) {
        if (seconds <= 0 || player.hasPermission("skyblockplus.admin")) return true;
        long now = System.currentTimeMillis();
        Long last = map.get(player.getUniqueId());
        if (last != null) {
            long rem = (last + seconds * 1000L - now) / 1000L;
            if (rem > 0) {
                lang.sendMessage(player, "messages.utility-cooldown", rem);
                return false;
            }
        }
        map.put(player.getUniqueId(), now);
        return true;
    }

    public void openWorkbench(Player player) {
        if (!player.hasPermission("skyblockplus.workbench")) {
            lang.sendMessage(player, "messages.no-permission");
            return;
        }
        player.openWorkbench(null, true);
    }

    public void openEnderChest(Player player) {
        if (!player.hasPermission("skyblockplus.workbench")) {
            lang.sendMessage(player, "messages.no-permission");
            return;
        }
        player.openInventory(player.getEnderChest());
    }

    public void openTrash(Player player) {
        player.openInventory(Bukkit.createInventory(null, 36, lang.component(player, "utilities.trash")));
    }

    public void setHome(Player player, String name) {
        Location loc = player.getLocation();
        try (PreparedStatement ps = db.getConnection().prepareStatement("""
                INSERT OR REPLACE INTO player_homes (player_uuid, home_name, world, x, y, z, yaw, pitch)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, name.toLowerCase());
            ps.setString(3, loc.getWorld().getName());
            ps.setDouble(4, loc.getX());
            ps.setDouble(5, loc.getY());
            ps.setDouble(6, loc.getZ());
            ps.setFloat(7, loc.getYaw());
            ps.setFloat(8, loc.getPitch());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.home-set", name);
    }

    public void teleportHome(Player player, String name) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM player_homes WHERE player_uuid=? AND home_name=?")) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, name.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    World w = Bukkit.getWorld(rs.getString("world"));
                    if (w != null) {
                        recordBackLocation(player);
                        player.teleport(new Location(w, rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"),
                                rs.getFloat("yaw"), rs.getFloat("pitch")));
                        lang.sendMessage(player, "messages.home-teleported", name);
                        return;
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.home-not-found");
    }

    public void sendTpa(Player sender, Player target) {
        pendingTpa.put(target.getUniqueId(), sender.getUniqueId());
        lang.sendMessage(sender, "messages.tpa-sent", target.getName());
        lang.sendMessage(target, "messages.tpa-received", sender.getName());
    }

    public void acceptTpa(Player target) {
        UUID requesterUuid = pendingTpa.remove(target.getUniqueId());
        if (requesterUuid == null) {
            lang.sendMessage(target, "messages.tpa-none");
            return;
        }
        Player requester = Bukkit.getPlayer(requesterUuid);
        if (requester == null || !requester.isOnline()) {
            lang.sendMessage(target, "messages.player-not-found");
            return;
        }
        recordBackLocation(requester);
        requester.teleport(target.getLocation());
        lang.sendMessage(target, "messages.tpa-accepted");
        lang.sendMessage(requester, "messages.tpa-accepted");
    }

    public boolean hasUnlockedTitle(Player player, TitleDef title) {
        if (title.requiredIslandLevel() == 0 && title.coinCost() <= 0 && title.crystalCost() <= 0) {
            return true;
        }
        if (player.hasPermission("skyblockplus.admin")) {
            return true;
        }
        if (title.requiredIslandLevel() > 0) {
            Island isl = plugin.getIslandManager().getIsland(player);
            if (isl != null && isl.getLevel() >= title.requiredIslandLevel()) {
                return true;
            }
        }
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT 1 FROM player_titles WHERE player_uuid=? AND title_id=?")) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, title.id());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ignored) {
        }
        return false;
    }

    public void grantTitle(UUID playerUuid, String titleId) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR IGNORE INTO player_titles (player_uuid, title_id) VALUES (?, ?)")) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, titleId);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public static TitleDef findTitle(String id) {
        if (id == null) return null;
        for (TitleDef t : TITLES) {
            if (t.id().equalsIgnoreCase(id)) return t;
        }
        return null;
    }

    public void unlockOrEquipTitle(Player player, TitleDef title) {
        if (title == null) {
            equipTitle(player, null);
            return;
        }
        if (hasUnlockedTitle(player, title)) {
            equipTitle(player, title);
            return;
        }
        if (title.requiredIslandLevel() > 0) {
            lang.sendMessage(player, "messages.title-locked-level", title.requiredIslandLevel());
            return;
        }
        if (title.coinCost() > 0) {
            if (!plugin.getEconomyManager().withdrawCoins(player, title.coinCost())) {
                lang.sendMessage(player, "messages.not-enough-coins", title.coinCost());
                return;
            }
        }
        if (title.crystalCost() > 0) {
            if (!plugin.getEconomyManager().withdrawCrystals(player.getUniqueId(), title.crystalCost())) {
                lang.sendMessage(player, "messages.not-enough-crystals", title.crystalCost());
                return;
            }
        }
        grantTitle(player.getUniqueId(), title.id());
        equipTitle(player, title);
        lang.sendMessage(player, "messages.title-unlocked", title.getDisplay(lang.resolveLanguage(player)));
    }

    public String getEquippedTitleId(UUID uuid) {
        return activeTitles.computeIfAbsent(uuid, this::loadTitle);
    }

    public void equipTitle(Player player, TitleDef title) {
        String id = title == null ? "" : title.id();
        activeTitles.put(player.getUniqueId(), id);
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE players SET active_title=? WHERE uuid=?")) {
            ps.setString(1, id);
            ps.setString(2, player.getUniqueId().toString());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        if (title == null) {
            lang.sendMessage(player, "messages.title-cleared");
        } else {
            lang.sendMessage(player, "messages.title-equipped", title.getDisplay(lang.resolveLanguage(player)));
        }
    }

    public String getEquippedTitleDisplay(Player player) {
        String id = activeTitles.computeIfAbsent(player.getUniqueId(), this::loadTitle);
        if (id == null || id.isEmpty()) return "";
        String l = lang.resolveLanguage(player);
        for (TitleDef t : TITLES) {
            if (t.id().equals(id)) return t.getDisplay(l);
        }
        return "";
    }

    private String loadTitle(UUID uuid) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT active_title FROM players WHERE uuid=?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("active_title");
            }
        } catch (SQLException ignored) {
        }
        return "";
    }

    public String getColoredDimensionName(World world, String language) {
        if (world == null) return "";
        if (world.getName().equalsIgnoreCase(config.getPvpArenaWorldName())) {
            return lang.getRaw(language, "dimensions.pvp");
        }
        if (world.getName().equalsIgnoreCase(config.getLobbyWorld())) {
            return lang.getRaw(language, "dimensions.lobby");
        }
        if (world.getName().toLowerCase().contains("skyblock")) {
            return lang.getRaw(language, "dimensions.skyblock");
        }
        return switch (world.getEnvironment()) {
            case NETHER -> lang.getRaw(language, "dimensions.nether");
            case THE_END -> lang.getRaw(language, "dimensions.end");
            default -> lang.getRaw(language, "dimensions.overworld");
        };
    }
}
