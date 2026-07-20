package com.budkabudka.smpcorebuild.listener;

import com.budkabudka.smpcorebuild.model.BlockKey;
import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.util.MessageService;
import com.budkabudka.smpcorebuild.util.Names;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

import java.util.Map;
import java.util.UUID;

public final class BucketListener implements Listener {
    private final ClaimService claims;
    private final MessageService messages;

    public BucketListener(ClaimService claims, MessageService messages) {
        this.claims = claims;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEmpty(PlayerBucketEmptyEvent event) {
        Block block = event.getBlock();
        UUID playerId = event.getPlayer().getUniqueId();
        ChunkKey chunkKey = ChunkKey.from(block.getLocation());
        if (!claims.canPlace(playerId, chunkKey)) {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "bucket-denied", Map.of(
                    "owner", Names.of(claims.claimOwnerId(chunkKey))
            ));
            return;
        }
        // Record fluid placement like a block place for ownership / soft-claim progress.
        claims.handlePlace(playerId, BlockKey.from(block));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFill(PlayerBucketFillEvent event) {
        Block block = event.getBlock();
        ClaimService.BreakResult result = claims.handleBreak(
                event.getPlayer().getUniqueId(),
                BlockKey.from(block)
        );
        if (!result.allowed()) {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "break-denied", Map.of(
                    "owner", Names.of(result.deniedOwnerId())
            ));
        }
    }
}
