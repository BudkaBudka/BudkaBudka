package com.budkabudka.smpcorebuild.listener;

import com.budkabudka.smpcorebuild.model.BlockKey;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.util.MessageService;
import com.budkabudka.smpcorebuild.util.Names;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.Map;

public final class BlockPlaceListener implements Listener {
    private final ClaimService claims;
    private final MessageService messages;

    public BlockPlaceListener(ClaimService claims, MessageService messages) {
        this.claims = claims;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ClaimService.PlaceResult result = claims.handlePlace(
                event.getPlayer().getUniqueId(),
                BlockKey.from(event.getBlockPlaced())
        );
        if (!result.allowed()) {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "place-denied", Map.of(
                    "owner", Names.of(result.deniedOwnerId())
            ));
        }
    }
}
