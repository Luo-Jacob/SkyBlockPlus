package com.skyblockplus.command;

import com.skyblockplus.auth.AuthManager;
import com.skyblockplus.lang.LangManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ChangePasswordCommand implements CommandExecutor {
    private final AuthManager auth;
    private final LangManager lang;

    public ChangePasswordCommand(AuthManager auth, LangManager lang) {
        this.auth = auth;
        this.lang = lang;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player p)) {
            lang.sendMessage(sender, "messages.player-only");
            return true;
        }
        if (args.length < 2) {
            p.sendMessage(lang.component("&eUsage: /changepassword <oldPassword> <newPassword>"));
            return true;
        }
        auth.changePassword(p, args[0], args[1]);
        return true;
    }
}
