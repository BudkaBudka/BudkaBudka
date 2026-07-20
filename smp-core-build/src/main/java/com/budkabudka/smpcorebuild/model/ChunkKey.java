package com.budkabudka.smpcorebuild.model;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

public final class ChunkKey {
    private final String world;
    private final int x;
    private final int z;

    public ChunkKey(String world, int x, int z) {
        this.world = world;
        this.x = x;
        this.z = z;
    }

    public static ChunkKey from(Location location) {
        Chunk chunk = location.getChunk();
        return new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
    }

    public static ChunkKey from(Chunk chunk) {
        return new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
    }

    public String world() {
        return world;
    }

    public int x() {
        return x;
    }

    public int z() {
        return z;
    }

    public String display() {
        return world + " " + x + "," + z;
    }

    public boolean isIn(World bukkitWorld) {
        return bukkitWorld != null && bukkitWorld.getName().equals(world);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ChunkKey chunkKey)) {
            return false;
        }
        return x == chunkKey.x && z == chunkKey.z && Objects.equals(world, chunkKey.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, x, z);
    }

    @Override
    public String toString() {
        return display();
    }
}
