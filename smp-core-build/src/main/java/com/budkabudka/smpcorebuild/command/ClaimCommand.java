package com.budkabudka.smpcorebuild.command;

import com.budkabudka.smpcorebuild.model.ChunkClaim;
import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.model.ChunkMember;
import com.budkabudka.smpcorebuild.model.MemberLevel;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.storage.ClaimRepository;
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
import java.util.Optional;
import java.util.UUID;

public final class ClaimCommand implements CommandExecutor, TabCompleter {
    private final ClaimService claims;
    private final ClaimRepository repository;
    private final MessageService messages;

    public ClaimCommand(ClaimService claims, ClaimRepository repository, MessageService messages) {
        this.claims = claims;
        this.repository = repository;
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
            sendInfo(player);
            return true;
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "info" -> {
                sendInfo(player);
                yield true;
            }
            case "members" -> {
                sendMembers(player);
                yield true;
            }
            case "trust" -> {
                handleTrust(player, args);
                yield true;
            }
            case "untrust" -> {
                handleUntrust(player, args);
                yield true;
            }
            default -> {
                player.sendMessage(Component.text("Usage: /claim <info|trust|untrust|members>", NamedTextColor.YELLOW));
                yield true;
            }
        };
    }

    private void sendInfo(Player player) {
        ChunkKey key = ChunkKey.from(player.getLocation());
        Optional<ChunkClaim> claim = claims.getClaim(key);
        if (claim.isEmpty()) {
            messages.send(player, "claim-info-none", Map.of());
            return;
        }
        ChunkClaim c = claim.get();
        messages.send(player, "claim-info", Map.of(
                "owner", Names.of(c.ownerId()),
                "status", c.status().name(),
                "blocks", String.valueOf(c.blockCount())
        ));
        MemberLevel level = claims.accessLevel(player.getUniqueId(), key);
        if (level != null) {
            player.sendMessage(Component.text("Your access: " + level.name(), NamedTextColor.GRAY));
        }
    }

    private void sendMembers(Player player) {
        ChunkKey key = ChunkKey.from(player.getLocation());
        Optional<ChunkClaim> claim = claims.getClaim(key);
        if (claim.isEmpty()) {
            messages.send(player, "no-claim", Map.of());
            return;
        }
        player.sendMessage(Component.text("Members for " + key.display() + ":", NamedTextColor.GOLD));
        player.sendMessage(Component.text("- " + Names.of(claim.get().ownerId()) + " (OWNER)", NamedTextColor.YELLOW));
        for (ChunkMember member : repository.getMembers(key)) {
            player.sendMessage(Component.text(
                    "- " + Names.of(member.playerId()) + " (" + member.level().name() + ")",
                    NamedTextColor.GRAY
            ));
        }
    }

    private void handleTrust(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Component.text("Usage: /claim trust <player> [builder|container|trusted]", NamedTextColor.YELLOW));
            return;
        }
        ChunkKey key = ChunkKey.from(player.getLocation());
        if (claims.getClaim(key).isEmpty()) {
            messages.send(player, "no-claim", Map.of());
            return;
        }
        if (claims.accessLevel(player.getUniqueId(), key) != MemberLevel.OWNER) {
            messages.send(player, "not-owner", Map.of());
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target.getName() == null && !target.hasPlayedBefore() && !target.isOnline()) {
            messages.send(player, "player-not-found", Map.of());
            return;
        }
        UUID targetId = target.getUniqueId();
        if (targetId.equals(player.getUniqueId())) {
            messages.send(player, "cannot-trust-self", Map.of());
            return;
        }
        MemberLevel level = MemberLevel.BUILDER;
        if (args.length >= 3) {
            Optional<MemberLevel> parsed = MemberLevel.parseMemberLevel(args[2]);
            if (parsed.isEmpty()) {
                messages.send(player, "invalid-level", Map.of());
                return;
            }
            level = parsed.get();
        }
        boolean ok = claims.trust(player.getUniqueId(), key, targetId, level);
        if (!ok) {
            messages.send(player, "not-owner", Map.of());
            return;
        }
        messages.send(player, "trusted", Map.of(
                "player", Names.of(targetId),
                "level", level.name()
        ));
    }

    private void handleUntrust(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Component.text("Usage: /claim untrust <player>", NamedTextColor.YELLOW));
            return;
        }
        ChunkKey key = ChunkKey.from(player.getLocation());
        if (claims.accessLevel(player.getUniqueId(), key) != MemberLevel.OWNER) {
            messages.send(player, "not-owner", Map.of());
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        UUID targetId = target.getUniqueId();
        boolean ok = claims.untrust(player.getUniqueId(), key, targetId);
        if (!ok) {
            messages.send(player, "player-not-found", Map.of());
            return;
        }
        messages.send(player, "untrusted", Map.of("player", Names.of(targetId)));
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
            for (String option : List.of("info", "trust", "untrust", "members")) {
                if (option.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    completions.add(option);
                }
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    completions.add(online.getName());
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("trust")) {
            for (String level : List.of("builder", "container", "trusted")) {
                if (level.startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    completions.add(level);
                }
            }
        }
        return completions;
    }
}
