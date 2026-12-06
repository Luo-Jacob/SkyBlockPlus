package com.skyblockplus.island;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Island {
    private final int id;
    private final int gridIndex;
    private String name;
    private UUID ownerUuid;
    private IslandTemplate template;
    private final int centerX;
    private final int centerZ;
    private String homeWorld;
    private double homeX;
    private double homeY;
    private double homeZ;
    private float homeYaw;
    private float homePitch;
    private double worth;
    private int blockLevel;
    private int crystalLevel;
    private String borderColor;
    private double bankCoins;
    private int bankCrystals;
    private int bankExp;
    private boolean endPortalClaimed;
    private int oneBlockCount;
    private long lastRegenTime;
    private final long createdAt;

    private final Map<UUID, IslandRole> members = new ConcurrentHashMap<>();
    private final Map<UUID, String> memberNames = new ConcurrentHashMap<>();
    private final Map<UUID, String> coops = new ConcurrentHashMap<>();
    private final Map<UUID, String> bans = new ConcurrentHashMap<>();
    private final Map<IslandFlag, IslandRole> protectionFlags = new ConcurrentHashMap<>();
    private final Map<IslandFlag, Boolean> settingFlags = new ConcurrentHashMap<>();
    private final Map<String, Integer> upgrades = new ConcurrentHashMap<>();
    private final Map<String, Long> boosters = new ConcurrentHashMap<>();
    private final Map<String, Integer> missionProgress = new ConcurrentHashMap<>();
    private final Set<String> missionClaimed = ConcurrentHashMap.newKeySet();

    public Island(int id, int gridIndex, String name, UUID ownerUuid, IslandTemplate template,
                  int centerX, int centerZ, String homeWorld, double homeX, double homeY, double homeZ,
                  float homeYaw, float homePitch, double worth, int blockLevel, int crystalLevel, String borderColor,
                  double bankCoins, int bankCrystals, int bankExp, long lastRegenTime, long createdAt) {
        this.id = id;
        this.gridIndex = gridIndex;
        this.name = name;
        this.ownerUuid = ownerUuid;
        this.template = template;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.homeWorld = homeWorld;
        this.homeX = homeX;
        this.homeY = homeY;
        this.homeZ = homeZ;
        this.homeYaw = homeYaw;
        this.homePitch = homePitch;
        this.worth = worth;
        this.blockLevel = Math.max(0, blockLevel);
        this.crystalLevel = Math.max(0, crystalLevel);
        this.borderColor = borderColor;
        this.bankCoins = bankCoins;
        this.bankCrystals = bankCrystals;
        this.bankExp = bankExp;
        this.lastRegenTime = lastRegenTime;
        this.createdAt = createdAt;

        for (IslandFlag flag : IslandFlag.values()) {
            if (flag.getType() == IslandFlag.Type.PROTECTION) {
                protectionFlags.put(flag, flag.getDefaultRole());
            } else {
                settingFlags.put(flag, flag.getDefaultSetting());
            }
        }
    }

    public int getId() { return id; }
    public int getGridIndex() { return gridIndex; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public UUID getOwnerUuid() { return ownerUuid; }
    public void setOwnerUuid(UUID ownerUuid) { this.ownerUuid = ownerUuid; }
    public IslandTemplate getTemplate() { return template; }
    public void setTemplate(IslandTemplate template) { this.template = template; }
    public int getCenterX() { return centerX; }
    public int getCenterZ() { return centerZ; }
    public String getHomeWorld() { return homeWorld; }
    public double getHomeX() { return homeX; }
    public double getHomeY() { return homeY; }
    public double getHomeZ() { return homeZ; }
    public float getHomeYaw() { return homeYaw; }
    public float getHomePitch() { return homePitch; }

    public void setHome(Location loc) {
        if (loc.getWorld() != null) {
            this.homeWorld = loc.getWorld().getName();
        }
        this.homeX = loc.getX();
        this.homeY = loc.getY();
        this.homeZ = loc.getZ();
        this.homeYaw = loc.getYaw();
        this.homePitch = loc.getPitch();
    }

    public Location getHomeLocation() {
        World w = Bukkit.getWorld(homeWorld);
        if (w == null) return null;
        return new Location(w, homeX, homeY, homeZ, homeYaw, homePitch);
    }

    public double getWorth() { return worth; }
    public void setWorth(double worth) { this.worth = worth; }
    public int getBlockLevel() { return blockLevel; }
    public void setBlockLevel(int blockLevel) { this.blockLevel = Math.max(0, blockLevel); }
    public int getCrystalLevel() { return crystalLevel; }
    public void setCrystalLevel(int crystalLevel) { this.crystalLevel = Math.max(0, crystalLevel); }
    public int getLevel() { return blockLevel + crystalLevel; }
    public void setLevel(int blockLevel) { this.blockLevel = Math.max(0, blockLevel); }
    public String getBorderColor() { return borderColor; }
    public void setBorderColor(String borderColor) { this.borderColor = borderColor; }
    public double getBankCoins() { return bankCoins; }
    public void setBankCoins(double bankCoins) { this.bankCoins = bankCoins; }
    public int getBankCrystals() { return bankCrystals; }
    public void setBankCrystals(int bankCrystals) { this.bankCrystals = bankCrystals; }
    public int getBankExp() { return bankExp; }
    public void setBankExp(int bankExp) { this.bankExp = bankExp; }
    public boolean isEndPortalClaimed() { return endPortalClaimed; }
    public void setEndPortalClaimed(boolean endPortalClaimed) { this.endPortalClaimed = endPortalClaimed; }
    public int getOneBlockCount() { return oneBlockCount; }
    public void setOneBlockCount(int oneBlockCount) { this.oneBlockCount = Math.max(0, oneBlockCount); }
    public int incrementOneBlockCount() { return ++this.oneBlockCount; }
    public long getLastRegenTime() { return lastRegenTime; }
    public void setLastRegenTime(long lastRegenTime) { this.lastRegenTime = lastRegenTime; }
    public long getCreatedAt() { return createdAt; }

    public Map<UUID, IslandRole> getMembers() { return members; }
    public Map<UUID, String> getMemberNames() { return memberNames; }
    public Map<UUID, String> getCoops() { return coops; }
    public Map<UUID, String> getBans() { return bans; }
    public Map<IslandFlag, IslandRole> getProtectionFlags() { return protectionFlags; }
    public Map<IslandFlag, Boolean> getSettingFlags() { return settingFlags; }
    public Map<String, Integer> getUpgrades() { return upgrades; }
    public Map<String, Long> getBoosters() { return boosters; }
    public Map<String, Integer> getMissionProgress() { return missionProgress; }
    public Set<String> getMissionClaimed() { return missionClaimed; }

    public IslandRole getRole(UUID uuid) {
        if (uuid.equals(ownerUuid)) return IslandRole.OWNER;
        IslandRole memberRole = members.get(uuid);
        if (memberRole != null) return memberRole;
        if (coops.containsKey(uuid)) return IslandRole.COOP;
        return IslandRole.VISITOR;
    }

    public boolean isMember(UUID uuid) {
        return uuid.equals(ownerUuid) || members.containsKey(uuid);
    }

    public boolean isBanned(UUID uuid) {
        return bans.containsKey(uuid);
    }

    public boolean hasPermission(UUID uuid, IslandFlag flag) {
        if (flag.getType() != IslandFlag.Type.PROTECTION) {
            return getSetting(flag);
        }
        IslandRole role = getRole(uuid);
        if (role == IslandRole.VISITOR) {
            return false; // Visitors only have movement permission on islands
        }
        IslandRole required = protectionFlags.getOrDefault(flag, flag.getDefaultRole());
        return role.isAtLeast(required);
    }

    public boolean getSetting(IslandFlag flag) {
        return settingFlags.getOrDefault(flag, flag.getDefaultSetting());
    }

    public int getUpgradeLevel(String key) {
        return upgrades.getOrDefault(key, 0);
    }

    public boolean isBoosterActive(String key) {
        Long exp = boosters.get(key);
        return exp != null && exp > System.currentTimeMillis();
    }

    public long getBoosterRemainingMinutes(String key) {
        Long exp = boosters.get(key);
        if (exp == null || exp <= System.currentTimeMillis()) return 0;
        return Math.max(1, (exp - System.currentTimeMillis()) / 60000L);
    }

    public int getRadius(int baseRadius) {
        int sizeLevel = getUpgradeLevel("ISLAND_SIZE");
        return baseRadius + sizeLevel * 16;
    }

    public boolean isWithinBounds(int blockX, int blockZ, int baseRadius) {
        int radius = getRadius(baseRadius);
        return Math.abs(blockX - centerX) <= radius && Math.abs(blockZ - centerZ) <= radius;
    }
}
