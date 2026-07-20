package com.budkabudka.smpcorebuild.listener;

import com.budkabudka.smpcorebuild.model.BlockKey;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.util.MessageService;
import com.budkabudka.smpcorebuild.util.Names;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.Map;

public final class BlockBreakListener implements Listener {
    private final ClaimService claims;
    private final MessageService messages;

    public BlockBreakListener(ClaimService claims, MessageService messages) {
        this.claims = claims;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        ClaimService.BreakResult result = claims.handleBreak(
                event.getPlayer().getUniqueId(),
                BlockKey.from(event.getBlock())
        );
        if (!result.allowed()) {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "break-denied", Map.of(
                    "owner", Names.of(result.deniedOwnerId())
            ));
        }
    }
}
