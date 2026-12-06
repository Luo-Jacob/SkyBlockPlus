package com.skyblockplus.command;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.island.Island;
import com.skyblockplus.lang.LangManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VisitCommand implements CommandExecutor, TabCompleter {
    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;

    public VisitCommand(SkyBlockPlusPlugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            lang.sendMessage(sender, "messages.player-only");
            return true;
        }
        if (args.length == 0) {
            plugin.getGuiManager().openVisitIslands(p, 0);
            return true;
        }
        Island target = plugin.getIslandManager().findIslandByQuery(args[0]);
        if (target == null) {
            lang.sendMessage(p, "messages.player-not-found");
            return true;
        }
        plugin.getIslandManager().visitIsland(p, target);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        return null;
    }
}
