package com.budkabudka.smpcorebuild.command;

import com.budkabudka.smpcorebuild.service.BypassService;
import com.budkabudka.smpcorebuild.util.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public final class ClaimBypassCommand implements CommandExecutor {
    private final BypassService bypassService;
    private final MessageService messages;

    public ClaimBypassCommand(BypassService bypassService, MessageService messages) {
        this.bypassService = bypassService;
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
        boolean enabled = bypassService.toggle(player.getUniqueId());
        messages.send(player, enabled ? "bypass-on" : "bypass-off", Map.of());
        return true;
    }
}
