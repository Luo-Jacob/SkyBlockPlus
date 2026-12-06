package com.skyblockplus.essentials;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.island.Island;
import com.skyblockplus.lang.LangManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public class ChatListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;

    public ChatListener(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        plugin.getEconomyManager().ensurePlayerRow(p);
        plugin.getScoreboardManager().updatePlayer(p);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        // Team Chat Routing
        if (plugin.getIslandManager().isTeamChatEnabled(p.getUniqueId())) {
            Island isl = plugin.getIslandManager().getIsland(p);
            if (isl != null) {
                event.setCancelled(true);
                String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
                Component msg = lang.component("&b[Team] &f" + p.getName() + "&7: &f" + plain);
                for (UUID memberUuid : isl.getMembers().keySet()) {
                    Player mp = Bukkit.getPlayer(memberUuid);
                    if (mp != null) mp.sendMessage(msg);
                }
                return;
            }
        }

        if (!config.isChatEnabled()) return;
        // Skip overriding chat format if EssentialsChat is installed & active
        if (config.isAutoDetectEssentials() && Bukkit.getPluginManager().getPlugin("EssentialsChat") != null) {
            return;
        }

        String l = lang.resolveLanguage(p);
        StringBuilder prefix = new StringBuilder();
        if (config.isChatShowDimension()) {
            prefix.append("[").append(plugin.getUtilityManager().getColoredDimensionName(p.getWorld(), l)).append("&r] ");
        }
        if (config.isChatShowIslandLevel()) {
            Island isl = plugin.getIslandManager().getIsland(p);
            int lvl = isl != null ? isl.getLevel() : 0;
            prefix.append("&8[&bLv.").append(lvl).append("&8] ");
        }
        if (config.isChatShowTitle()) {
            String title = plugin.getUtilityManager().getEquippedTitleDisplay(p);
            if (!title.isEmpty()) {
                prefix.append(title).append(" ");
            }
        }
        Component prefixComp = lang.component(prefix.toString());
        event.renderer((source, sourceDisplayName, message, viewer) ->
                prefixComp.append(sourceDisplayName).append(lang.component("&7: &f")).append(message));
    }
}
