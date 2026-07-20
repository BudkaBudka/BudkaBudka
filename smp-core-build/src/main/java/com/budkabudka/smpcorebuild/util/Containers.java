package com.budkabudka.smpcorebuild.util;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Chest;

import java.util.EnumSet;
import java.util.Set;

public final class Containers {
    private static final Set<Material> EXTRA = EnumSet.of(
            Material.CHEST,
            Material.TRAPPED_CHEST,
            Material.BARREL,
            Material.HOPPER,
            Material.DROPPER,
            Material.DISPENSER,
            Material.FURNACE,
            Material.BLAST_FURNACE,
            Material.SMOKER,
            Material.BREWING_STAND,
            Material.LECTERN,
            Material.CHISELED_BOOKSHELF
    );

    private Containers() {
    }

    public static boolean isContainer(Block block) {
        if (block.getState() instanceof Container) {
            return true;
        }
        Material type = block.getType();
        if (EXTRA.contains(type) || Tag.SHULKER_BOXES.isTagged(type)) {
            return true;
        }
        return block.getBlockData() instanceof Chest;
    }
}
