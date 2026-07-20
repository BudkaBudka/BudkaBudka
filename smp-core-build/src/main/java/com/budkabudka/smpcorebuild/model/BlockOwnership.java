package com.budkabudka.smpcorebuild.model;

import java.util.UUID;

public final class BlockOwnership {
    private final BlockKey key;
    private final UUID ownerId;
    private final long placedAt;

    public BlockOwnership(BlockKey key, UUID ownerId, long placedAt) {
        this.key = key;
        this.ownerId = ownerId;
        this.placedAt = placedAt;
    }

    public BlockKey key() {
        return key;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public long placedAt() {
        return placedAt;
    }
}
