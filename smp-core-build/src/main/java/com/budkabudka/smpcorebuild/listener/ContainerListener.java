package com.budkabudka.smpcorebuild.listener;

import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.util.Containers;
import com.budkabudka.smpcorebuild.util.MessageService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;

public final class ContainerListener implements Listener {
    private final ClaimService claims;
    private final MessageService messages;

    public ContainerListener(ClaimService claims, MessageService messages) {
        this.claims = claims;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!event.getAction().isRightClick()) {
            return;
        }
        if (!Containers.isContainer(event.getClickedBlock())) {
            return;
        }
        ChunkKey key = ChunkKey.from(event.getClickedBlock().getLocation());
        if (!claims.canOpenContainer(event.getPlayer().getUniqueId(), key)) {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "container-denied", Map.of());
        }
    }
}
