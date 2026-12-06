package com.skyblockplus.essentials;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.island.Island;
import com.skyblockplus.lang.LangManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

import java.util.List;

public class ScoreboardManager {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private BukkitTask task;

    public ScoreboardManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
    }

    public void start() {
        stop();
        if (!config.isScoreboardEnabled()) return;
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                updatePlayer(p);
            }
        }, 20L, config.getScoreboardUpdateTicks());
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void updatePlayer(Player p) {
        if (!config.isScoreboardEnabled()) return;
        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = sb.registerNewObjective("skyblockplus", Criteria.DUMMY, lang.component("&f✦ &b&lSkyBlock+ &f✦"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        String l = lang.resolveLanguage(p);
        boolean zh = LangManager.ZH_CN.equals(l);
        Island island = plugin.getIslandManager().getIsland(p);
        int level = island != null ? island.getLevel() : 0;
        double coins = plugin.getEconomyManager().getCoins(p);
        int crystals = plugin.getEconomyManager().getCrystals(p.getUniqueId());
        String dim = plugin.getUtilityManager().getColoredDimensionName(p.getWorld(), l);

        List<String> lines = zh ? List.of(
                "&7----------------",
                "&f岛屿等级: &bLv." + level,
                "&f金币: &6" + String.format("%.1f", coins),
                "&f水晶: &b" + crystals,
                "&f维度: " + dim,
                "&f在线: &a" + Bukkit.getOnlinePlayers().size(),
                "&8Shift+F 打开菜单"
        ) : List.of(
                "&7----------------",
                "&fIsland: &bLv." + level,
                "&fCoins: &6" + String.format("%.1f", coins),
                "&fCrystals: &b" + crystals,
                "&fWorld: " + dim,
                "&fOnline: &a" + Bukkit.getOnlinePlayers().size(),
                "&8Shift+F for Menu"
        );

        int score = lines.size();
        for (String line : lines) {
            String legacy = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection()
                    .serialize(lang.component(line));
            obj.getScore(legacy).setScore(score--);
        }
        p.setScoreboard(sb);
    }
}
