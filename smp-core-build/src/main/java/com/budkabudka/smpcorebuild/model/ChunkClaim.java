package com.budkabudka.smpcorebuild.model;

import java.util.UUID;

public final class ChunkClaim {
    private final ChunkKey key;
    private final UUID ownerId;
    private ClaimStatus status;
    private int blockCount;
    private final long createdAt;
    private Long hardenedAt;

    public ChunkClaim(
            ChunkKey key,
            UUID ownerId,
            ClaimStatus status,
            int blockCount,
            long createdAt,
            Long hardenedAt
    ) {
        this.key = key;
        this.ownerId = ownerId;
        this.status = status;
        this.blockCount = blockCount;
        this.createdAt = createdAt;
        this.hardenedAt = hardenedAt;
    }

    public ChunkKey key() {
        return key;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public ClaimStatus status() {
        return status;
    }

    public int blockCount() {
        return blockCount;
    }

    public long createdAt() {
        return createdAt;
    }

    public Long hardenedAt() {
        return hardenedAt;
    }

    public void setStatus(ClaimStatus status) {
        this.status = status;
    }

    public void setBlockCount(int blockCount) {
        this.blockCount = blockCount;
    }

    public void setHardenedAt(Long hardenedAt) {
        this.hardenedAt = hardenedAt;
    }

    public void incrementBlocks() {
        blockCount++;
    }

    public void decrementBlocks() {
        if (blockCount > 0) {
            blockCount--;
        }
    }
}
