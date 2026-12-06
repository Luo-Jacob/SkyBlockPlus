package com.skyblockplus.command;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.tech.TechItem;
import com.skyblockplus.tech.TechRegistry;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SkyTechCommand implements CommandExecutor, TabCompleter {
    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;

    public SkyTechCommand(SkyBlockPlusPlugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("guide")) {
            if (!(sender instanceof Player p)) {
                lang.sendMessage(sender, "messages.player-only");
                return true;
            }
            if (args.length >= 2 && args[1].equalsIgnoreCase("book")) {
                ItemStack book = plugin.getTechManager().createGuideBook(p);
                if (book != null) p.getInventory().addItem(book);
                return true;
            }
            plugin.getGuiManager().openTechCategories(p);
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && args.length >= 3) {
            if (!sender.hasPermission("skyblockplus.admin")) {
                lang.sendMessage(sender, "messages.no-permission");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            TechItem item = TechRegistry.get(args[2].toUpperCase());
            if (target == null || item == null) {
                lang.sendMessage(sender, "messages.player-not-found");
                return true;
            }
            int amt = 1;
            if (args.length >= 4) {
                try { amt = Math.max(1, Integer.parseInt(args[3])); } catch (NumberFormatException ignored) {}
            }
            target.getInventory().addItem(plugin.getTechManager().createTechItem(item, lang.resolveLanguage(target), amt));
            return true;
        }

        if (sender instanceof Player p) {
            plugin.getGuiManager().openTechCategories(p);
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return List.of("guide", "give");
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            List<String> ids = new ArrayList<>();
            String pfx = args[2].toUpperCase();
            for (TechItem item : TechRegistry.getAll()) {
                if (item.id().startsWith(pfx)) ids.add(item.id());
            }
            return ids;
        }
        return null;
    }
}
