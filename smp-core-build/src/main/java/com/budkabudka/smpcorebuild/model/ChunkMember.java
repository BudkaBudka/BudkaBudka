package com.budkabudka.smpcorebuild.model;

import java.util.UUID;

public final class ChunkMember {
    private final ChunkKey chunkKey;
    private final UUID playerId;
    private MemberLevel level;
    private final UUID addedBy;
    private final long addedAt;

    public ChunkMember(ChunkKey chunkKey, UUID playerId, MemberLevel level, UUID addedBy, long addedAt) {
        this.chunkKey = chunkKey;
        this.playerId = playerId;
        this.level = level;
        this.addedBy = addedBy;
        this.addedAt = addedAt;
    }

    public ChunkKey chunkKey() {
        return chunkKey;
    }

    public UUID playerId() {
        return playerId;
    }

    public MemberLevel level() {
        return level;
    }

    public void setLevel(MemberLevel level) {
        this.level = level;
    }

    public UUID addedBy() {
        return addedBy;
    }

    public long addedAt() {
        return addedAt;
    }
}
