package com.skyblockplus.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class ConfigManager {
    private final JavaPlugin plugin;
    private FileConfiguration config;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        if (plugin != null) {
            plugin.saveDefaultConfig();
            reload();
        }
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public FileConfiguration raw() {
        return config;
    }

    public void setAndSave(String path, Object value) {
        if (plugin == null) return;
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
        this.config = plugin.getConfig();
    }

    public String getDefaultLanguage() { return config.getString("language.default", "auto"); }
    public boolean isAllowPlayerLanguageSwitch() { return config.getBoolean("language.allow-player-switch", true); }
    public boolean isPlaySounds() { return config.getBoolean("gui.play-sounds", true); }
    public boolean isShiftFOpenMenu() { return config.getBoolean("gui.shift-f-open-menu", true); }
    public boolean isGiveMenuItem() { return config.getBoolean("gui.give-menu-item", true); }

    // Auth
    public boolean isAuthEnabled() { return config.getBoolean("auth.enabled", true); }
    public int getMinPasswordLength() { return Math.max(4, config.getInt("auth.min-password-length", 6)); }
    public int getMaxPasswordLength() { return Math.max(8, config.getInt("auth.max-password-length", 32)); }
    public int getLoginTimeoutSeconds() { return Math.max(15, config.getInt("auth.login-timeout-seconds", 120)); }
    public int getSessionResumeSeconds() { return Math.max(0, config.getInt("auth.session-resume-seconds", 600)); }
    public int getMaxFailedAttempts() { return Math.max(1, config.getInt("auth.max-failed-attempts", 5)); }
    public boolean isTeleportOnlyFirstJoin() { return config.getBoolean("auth.teleport-only-first-join", true); }

    // Utilities
    public boolean isFlyInResourceWorld() { return config.getBoolean("utilities.fly-in-resource-world", false); }
    public int getHealCooldownSeconds() { return Math.max(0, config.getInt("utilities.heal-cooldown-seconds", 60)); }
    public int getFeedCooldownSeconds() { return Math.max(0, config.getInt("utilities.feed-cooldown-seconds", 60)); }

    // QQ Bind
    public boolean isQqBindEnabled() { return config.getBoolean("qq-bind.enabled", true); }
    public boolean isQqBindOfflineOnly() { return config.getBoolean("qq-bind.offline-only", true); }
    public boolean isQqKickOnJoin() { return config.getBoolean("qq-bind.kick-on-join", true); }
    public boolean isQqBypassOps() { return config.getBoolean("qq-bind.bypass-ops", true); }
    public long getQqGroupId() { return config.getLong("qq-bind.group-id", 1139200529L); }
    public String getQqGroupDisplay() { return config.getString("qq-bind.group-display", "1139200529"); }
    public int getQqCodeExpireSeconds() { return Math.max(60, config.getInt("qq-bind.code-expire-seconds", 600)); }
    public int getMaxAccountsPerQq() { return Math.max(1, config.getInt("qq-bind.max-accounts-per-qq", 2)); }
    public boolean isQqDebugLog() { return config.getBoolean("qq-bind.debug-log", true); }
    public String getQqHttpHost() { return config.getString("qq-bind.http-host", "0.0.0.0"); }
    public int getQqHttpPort() { return config.getInt("qq-bind.http-port", 28080); }
    public String getQqHttpPath() { return config.getString("qq-bind.http-path", "/onebot/event"); }
    public String getQqHttpSecret() { return config.getString("qq-bind.http-secret", ""); }
    public String getOneBotApiUrl() { return config.getString("qq-bind.onebot-api-url", "http://127.0.0.1:3000"); }
    public String getOneBotApiToken() { return config.getString("qq-bind.onebot-api-token", ""); }

    // Lobby
    public String getLobbyWorld() { return config.getString("lobby.world", "skyblock_lobby"); }
    public double getLobbyX() { return config.getDouble("lobby.x", 0.5); }
    public double getLobbyY() { return config.getDouble("lobby.y", 100.0); }
    public double getLobbyZ() { return config.getDouble("lobby.z", 0.5); }
    public float getLobbyYaw() { return (float) config.getDouble("lobby.yaw", 0.0); }
    public float getLobbyPitch() { return (float) config.getDouble("lobby.pitch", 0.0); }
    public int getLobbyProtectRadius() { return Math.max(0, config.getInt("lobby.protect-radius", 64)); }
    public boolean isLobbyTeleportFirstJoin() { return config.getBoolean("lobby.teleport-first-join", true); }
    public boolean isLobbyAutoBuildOnStartup() { return config.getBoolean("lobby.auto-build-on-startup", true); }

    // Worlds
    public String getOverworldName() { return config.getString("worlds.overworld", "skyblock_world"); }
    public String getNetherName() { return config.getString("worlds.nether", "skyblock_nether"); }
    public String getEndName() { return config.getString("worlds.end", "skyblock_end"); }
    public boolean isCreateWorldsOnStartup() { return config.getBoolean("worlds.create-on-startup", true); }

    // Island
    public int getIslandSpacing() { return Math.max(100, config.getInt("island.spacing", 400)); }
    public int getBaseRadius() { return Math.max(16, config.getInt("island.base-radius", 32)); }
    public int getSpawnY() { return config.getInt("island.spawn-y", 100); }
    public int getBaseTeamLimit() { return Math.max(1, config.getInt("island.base-team-limit", 4)); }
    public int getBaseWarpLimit() { return Math.max(1, config.getInt("island.base-warp-limit", 3)); }
    public double getBaseBankLimit() { return Math.max(1000.0, config.getDouble("island.base-bank-limit", 100000.0)); }
    public int getMaxIslandsPerPlayer() { return Math.max(1, config.getInt("island.max-islands-per-player", 2)); }
    public int getCrystalLevelBaseCost() { return Math.max(1, config.getInt("island.crystal-level-base-cost", 2)); }
    public int getCrystalLevelStepCost() { return Math.max(0, config.getInt("island.crystal-level-step-cost", 1)); }
    public int getNetherUnlockLevel() { return Math.max(0, config.getInt("island.nether-unlock-level", 100)); }
    public int getEndPortalUnlockLevel() { return Math.max(0, config.getInt("island.end-portal-unlock-level", 200)); }
    public String getDefaultBorderColor() { return config.getString("island.default-border-color", "BLUE"); }
    public boolean isVoidTeleportDefault() { return config.getBoolean("island.void-teleport-default", true); }
    public int getRegenCooldownSeconds() { return Math.max(0, config.getInt("island.regen-cooldown-seconds", 300)); }
    public boolean isGiveTechGuideOnCreate() { return config.getBoolean("island.give-tech-guide-on-create", true); }

    // Resource World
    public boolean isResourceWorldEnabled() { return config.getBoolean("resource-world.enabled", true); }
    public String getResourceWorldName() { return config.getString("resource-world.world-name", "skyblock_resource"); }
    public int getResourceWorldRequiredLevel() { return Math.max(0, config.getInt("resource-world.required-island-level", 50)); }
    public double getResourceWorldBorderSize() { return Math.max(100.0, config.getDouble("resource-world.border-size", 10000.0)); }
    public int getResourceWorldResetDays() { return Math.max(1, config.getInt("resource-world.reset-interval-days", 7)); }

    // Crates
    public boolean isCratesEnabled() { return config.getBoolean("crates.enabled", true); }

    // PvP Arena
    public boolean isPvpArenaEnabled() { return config.getBoolean("pvp-arena.enabled", true); }
    public boolean isPvpAutoBuildOnStartup() { return config.getBoolean("pvp-arena.auto-build-on-startup", true); }
    public String getPvpArenaWorldName() { return config.getString("pvp-arena.world-name", "skyblock_pvp"); }
    public int getPvpArenaRadius() { return Math.max(5, config.getInt("pvp-arena.radius", 40)); }
    public boolean isPvpArenaKeepInventory() { return config.getBoolean("pvp-arena.keep-inventory", true); }
    public boolean isPvpFairKitEnabled() { return config.getBoolean("pvp-arena.fair-kit-enabled", false); }
    public double getPvpKillRewardCoins() { return Math.max(0.0, config.getDouble("pvp-arena.kill-reward-coins", 50.0)); }
    public int getPvpKillRewardCrystals() { return Math.max(0, config.getInt("pvp-arena.kill-reward-crystals", 1)); }
    public int getPvpKillCooldownSeconds() { return Math.max(0, config.getInt("pvp-arena.kill-cooldown-seconds", 120)); }

    // Economy
    public boolean isPreferVault() { return config.getBoolean("economy.prefer-vault", true); }
    public double getStartingCoins() { return config.getDouble("economy.starting-coins", 500.0); }
    public int getStartingCrystals() { return config.getInt("economy.starting-crystals", 10); }
    public double getPayTaxRate() { return Math.max(0.0, Math.min(0.9, config.getDouble("economy.pay-tax-rate", 0.05))); }
    public double getPayMinAmount() { return Math.max(0.01, config.getDouble("economy.pay-min-amount", 1.0)); }

    // Daily Checkin
    public boolean isDailyCheckinEnabled() { return config.getBoolean("daily-checkin.enabled", true); }
    public double getCheckinRewardCoins() { return config.getDouble("daily-checkin.reward-coins", 100.0); }
    public double getCheckinStreakBonusCoins() { return config.getDouble("daily-checkin.streak-bonus-coins", 20.0); }
    public double getCheckinMaxStreakBonusCoins() { return config.getDouble("daily-checkin.max-streak-bonus-coins", 200.0); }
    public int getCheckinRewardCrystals() { return config.getInt("daily-checkin.reward-crystals", 2); }

    // Auction & Market
    public boolean isAuctionEnabled() { return config.getBoolean("auction.enabled", true); }
    public int getAuctionDurationHours() { return Math.max(1, config.getInt("auction.duration-hours", 168)); }
    public int getAuctionMaxListings() { return Math.max(1, config.getInt("auction.max-listings", 10)); }
    public double getAuctionMinBidIncrementPercent() { return config.getDouble("auction.min-bid-increment-percent", 0.10); }
    public double getAuctionMinBidIncrementFlat() { return config.getDouble("auction.min-bid-increment-flat", 10.0); }
    public double getAuctionTaxRate() { return Math.max(0.0, config.getDouble("auction.tax-rate", 0.05)); }
    public boolean isMarketEnabled() { return config.getBoolean("market.enabled", true); }

    // Scoreboard & Chat
    public boolean isScoreboardEnabled() { return config.getBoolean("scoreboard.enabled", true); }
    public int getScoreboardUpdateTicks() { return Math.max(10, config.getInt("scoreboard.update-ticks", 20)); }
    public boolean isChatEnabled() { return config.getBoolean("chat.enabled", true); }
    public boolean isChatShowDimension() { return config.getBoolean("chat.show-dimension", true); }
    public boolean isChatShowTitle() { return config.getBoolean("chat.show-title", true); }
    public boolean isChatShowIslandLevel() { return config.getBoolean("chat.show-island-level", true); }

    // Essentials Compat
    public boolean isAutoDetectEssentials() { return config.getBoolean("essentials-compat.auto-detect-essentials", true); }
    public boolean isRegisterStandaloneUtilityCommands() { return config.getBoolean("essentials-compat.register-standalone-utility-commands", true); }

    // SkyTech
    public boolean isSkyTechEnabled() { return config.getBoolean("skytech.enabled", true); }
    public int getSkyTechTickIntervalTicks() { return Math.max(5, config.getInt("skytech.tick-interval-ticks", 20)); }
    public boolean isSkyTechRequireResearch() { return config.getBoolean("skytech.require-research", true); }
    public boolean isCoalGeneratorConsumesFuel() { return config.getBoolean("skytech.coal-generator-consumes-fuel", false); }

    // Backup
    public boolean isBackupEnabled() { return config.getBoolean("backup.enabled", true); }
    public int getBackupIntervalHours() { return Math.max(1, config.getInt("backup.interval-hours", 24)); }
    public int getBackupKeepCount() { return Math.max(1, config.getInt("backup.keep-count", 7)); }

    // Performance
    public boolean isClearDropsEnabled() { return config.getBoolean("performance.clear-drops-enabled", true); }
    public int getClearDropsIntervalMinutes() { return Math.max(1, config.getInt("performance.clear-drops-interval-minutes", 10)); }
    public int getMaxMobsPerChunk() { return Math.max(0, config.getInt("performance.max-mobs-per-chunk", 40)); }

    // AFK Protection
    public boolean isAfkEnabled() { return config.getBoolean("afk.enabled", true); }
    public int getAfkTimeoutMinutes() { return Math.max(1, config.getInt("afk.timeout-minutes", 15)); }
    public int getAfkWarnBeforeSeconds() { return Math.max(0, config.getInt("afk.warn-before-seconds", 60)); }
    public boolean isAfkBypassOps() { return config.getBoolean("afk.bypass-ops", true); }
}
