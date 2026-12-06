package com.skyblockplus.command;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.lang.LangManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MenuCommand implements CommandExecutor, TabCompleter {
    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;

    public MenuCommand(SkyBlockPlusPlugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("skyblockplus.admin")) {
                lang.sendMessage(sender, "messages.no-permission");
                return true;
            }
            plugin.reloadPlugin();
            lang.sendMessage(sender, "messages.reload-done");
            return true;
        }
        if (!(sender instanceof Player p)) {
            lang.sendMessage(sender, "messages.player-only");
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("lang")) {
            String next = lang.togglePlayerLanguage(p);
            plugin.getEconomyManager().savePlayerLanguage(p.getUniqueId(), next);
            lang.sendMessage(p, "messages.lang-changed", lang.getRaw(next, "lang-name"));
            return true;
        }
        plugin.getGuiManager().openHub(p);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return List.of("lang", "reload");
        return List.of();
    }
}
