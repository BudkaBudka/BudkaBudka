package com.budkabudka.smpcorebuild.command;

import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.util.MessageService;
import com.budkabudka.smpcorebuild.util.Names;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class ClaimAdminCommand implements CommandExecutor, TabCompleter {
    private final ClaimService claims;
    private final MessageService messages;

    public ClaimAdminCommand(ClaimService claims, MessageService messages) {
        this.claims = claims;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(Component.text("Usage: /claimadmin <unclaim|setowner>", NamedTextColor.YELLOW));
            return true;
        }
        ChunkKey key = ChunkKey.from(player.getLocation());
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("unclaim")) {
            if (claims.getClaim(key).isEmpty()) {
                messages.send(player, "no-claim", Map.of());
                return true;
            }
            claims.unclaim(player.getUniqueId(), key, true);
            messages.send(player, "unclaimed", Map.of());
            return true;
        }
        if (sub.equals("setowner")) {
            if (args.length < 2) {
                player.sendMessage(Component.text("Usage: /claimadmin setowner <player>", NamedTextColor.YELLOW));
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            UUID targetId = target.getUniqueId();
            claims.adminSetOwner(key, targetId);
            messages.send(player, "set-owner", Map.of("player", Names.of(targetId)));
            return true;
        }
        player.sendMessage(Component.text("Usage: /claimadmin <unclaim|setowner>", NamedTextColor.YELLOW));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String option : List.of("unclaim", "setowner")) {
                if (option.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    completions.add(option);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("setowner")) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    completions.add(online.getName());
                }
            }
        }
        return completions;
    }
}
