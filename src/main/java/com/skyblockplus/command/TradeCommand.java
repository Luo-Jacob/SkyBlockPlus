package com.skyblockplus.command;

import com.skyblockplus.essentials.TradeManager;
import com.skyblockplus.lang.LangManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TradeCommand implements CommandExecutor, TabCompleter {
    private final TradeManager trade;
    private final LangManager lang;

    public TradeCommand(TradeManager trade, LangManager lang) {
        this.trade = trade;
        this.lang = lang;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            lang.sendMessage(sender, "messages.player-only");
            return true;
        }
        if (args.length < 1) {
            lang.sendMessage(p, "messages.trade-usage");
            return true;
        }
        if (args[0].equalsIgnoreCase("accept")) {
            trade.acceptRequest(p);
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            lang.sendMessage(p, "messages.player-not-found");
            return true;
        }
        trade.sendRequest(p, target);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1 && "accept".startsWith(args[0].toLowerCase())) {
            return null; // Let Bukkit complete online player names as well
        }
        return null;
    }
}
