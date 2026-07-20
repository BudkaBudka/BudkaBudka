package com.budkabudka.smpcorebuild.service;

import com.budkabudka.smpcorebuild.model.ChunkClaim;
import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.model.ChunkMember;
import com.budkabudka.smpcorebuild.model.MemberLevel;
import com.budkabudka.smpcorebuild.storage.ClaimRepository;
import com.budkabudka.smpcorebuild.util.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class NotificationService {
    private final ClaimRepository repository;
    private final MessageService messages;

    public NotificationService(ClaimRepository repository, MessageService messages) {
        this.repository = repository;
        this.messages = messages;
    }

    public void notifyClaimed(ChunkClaim claim) {
        String ownerName = nameOf(claim.ownerId());
        Map<String, String> placeholders = Map.of(
                "owner", ownerName,
                "chunk", claim.key().display()
        );
        for (Player player : interestedPlayers(claim.key(), claim.ownerId())) {
            messages.showTitle(player, "titles.claimed.title", "titles.claimed.subtitle", placeholders);
        }
    }

    public void notifyUnclaimed(ChunkKey key, UUID ownerId, Set<UUID> formerMembers) {
        Map<String, String> placeholders = Map.of("chunk", key.display(), "owner", nameOf(ownerId));
        Set<UUID> targets = new HashSet<>(formerMembers);
        targets.add(ownerId);
        for (UUID id : targets) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && player.isOnline()) {
                messages.showTitle(player, "titles.unclaimed.title", "titles.unclaimed.subtitle", placeholders);
            }
        }
    }

    public void notifyTrusted(UUID actorId, UUID targetId, ChunkKey key, MemberLevel level) {
        Player target = Bukkit.getPlayer(targetId);
        if (target != null && target.isOnline()) {
            messages.send(target, "trusted-notify", Map.of(
                    "actor", nameOf(actorId),
                    "level", level.name(),
                    "chunk", key.display()
            ));
        }
    }

    public void notifyUntrusted(UUID actorId, UUID targetId, ChunkKey key) {
        Player target = Bukkit.getPlayer(targetId);
        if (target != null && target.isOnline()) {
            messages.send(target, "untrusted-notify", Map.of(
                    "actor", nameOf(actorId),
                    "chunk", key.display()
            ));
        }
    }

    public void notifyLevelChanged(UUID actorId, UUID targetId, ChunkKey key, MemberLevel level) {
        Player target = Bukkit.getPlayer(targetId);
        if (target != null && target.isOnline()) {
            messages.send(target, "level-changed-notify", Map.of(
                    "actor", nameOf(actorId),
                    "level", level.name(),
                    "chunk", key.display()
            ));
        }
    }

    private Set<Player> interestedPlayers(ChunkKey key, UUID ownerId) {
        Set<Player> players = new HashSet<>();
        Player owner = Bukkit.getPlayer(ownerId);
        if (owner != null && owner.isOnline()) {
            players.add(owner);
        }
        for (ChunkMember member : repository.getMembers(key)) {
            Player player = Bukkit.getPlayer(member.playerId());
            if (player != null && player.isOnline()) {
                players.add(player);
            }
        }
        return players;
    }

    private String nameOf(UUID id) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            return online.getName();
        }
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name == null ? id.toString() : name;
    }
}
