package com.budkabudka.smpcorebuild.command;

import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.util.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public final class UnclaimCommand implements CommandExecutor {
    private final ClaimService claims;
    private final MessageService messages;

    public UnclaimCommand(ClaimService claims, MessageService messages) {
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
        ChunkKey key = ChunkKey.from(player.getLocation());
        if (claims.getClaim(key).isEmpty()) {
            messages.send(player, "no-claim", Map.of());
            return true;
        }
        boolean ok = claims.unclaim(player.getUniqueId(), key, false);
        if (!ok) {
            messages.send(player, "not-owner", Map.of());
            return true;
        }
        messages.send(player, "unclaimed", Map.of());
        return true;
    }
}
