package com.skyblockplus.command;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.BiConsumer;

public final class UtilityCommands {
    private UtilityCommands() {
    }

    public static void registerCompatCommands(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang) {
        if (!config.isRegisterStandaloneUtilityCommands()) {
            return;
        }
        boolean essentialsPresent = config.isAutoDetectEssentials()
                && Bukkit.getPluginManager().getPlugin("Essentials") != null;
        if (essentialsPresent) {
            plugin.getLogger().info("EssentialsX detected: utility shortcuts remain accessible via /sb and GUI without overriding Essentials commands.");
            return;
        }

        CommandMap map = Bukkit.getCommandMap();
        registerIfAbsent(map, "pay", lang, (p, args) -> {
            if (args.length < 2) return;
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) { lang.sendMessage(p, "messages.player-not-found"); return; }
            try {
                plugin.getEconomyManager().payPlayer(p, target, Double.parseDouble(args[1]));
            } catch (NumberFormatException e) {
                lang.sendMessage(p, "messages.invalid-number");
            }
        });
        registerIfAbsent(map, "fly", lang, (p, args) -> plugin.getUtilityManager().toggleFly(p));
        registerIfAbsent(map, "heal", lang, (p, args) -> plugin.getUtilityManager().healPlayer(p));
        registerIfAbsent(map, "feed", lang, (p, args) -> plugin.getUtilityManager().feedPlayer(p));
        registerIfAbsent(map, "spawn", lang, (p, args) -> plugin.getUtilityManager().teleportSpawn(p));
        registerIfAbsent(map, "back", lang, (p, args) -> plugin.getUtilityManager().teleportBack(p));
        registerIfAbsent(map, "tpa", lang, (p, args) -> {
            if (args.length < 1) return;
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) { lang.sendMessage(p, "messages.player-not-found"); return; }
            plugin.getUtilityManager().sendTpa(p, target);
        });
        registerIfAbsent(map, "tpaccept", lang, (p, args) -> plugin.getUtilityManager().acceptTpa(p));
        registerIfAbsent(map, "sethome", lang, (p, args) -> plugin.getUtilityManager().setHome(p, args.length >= 1 ? args[0] : "home"));
        registerIfAbsent(map, "home", lang, (p, args) -> plugin.getUtilityManager().teleportHome(p, args.length >= 1 ? args[0] : "home"));
        registerIfAbsent(map, "ah", lang, (p, args) -> plugin.getGuiManager().openAuction(p, 0));
        registerIfAbsent(map, "shop", lang, (p, args) -> plugin.getGuiManager().openMarket(p, 0));
    }

    private static void registerIfAbsent(CommandMap map, String name, LangManager lang, BiConsumer<Player, String[]> handler) {
        if (map.getCommand(name) != null) {
            return;
        }
        Command cmd = new Command(name, "SkyBlock+ utility command", "/" + name, List.of()) {
            @Override
            public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String[] args) {
                if (!(sender instanceof Player p)) {
                    lang.sendMessage(sender, "messages.player-only");
                    return true;
                }
                handler.accept(p, args);
                return true;
            }
        };
        map.register("skyblockplus", cmd);
    }
}
