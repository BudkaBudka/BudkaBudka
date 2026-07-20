package com.budkabudka.smpcorebuild.storage;

import com.budkabudka.smpcorebuild.model.BlockKey;
import com.budkabudka.smpcorebuild.model.BlockOwnership;
import com.budkabudka.smpcorebuild.model.ChunkClaim;
import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.model.ChunkMember;
import com.budkabudka.smpcorebuild.model.MemberLevel;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository {
    void open();

    void close();

    Optional<ChunkClaim> getClaim(ChunkKey key);

    void saveClaim(ChunkClaim claim);

    void deleteClaim(ChunkKey key);

    Optional<BlockOwnership> getOwnership(BlockKey key);

    void saveOwnership(BlockOwnership ownership);

    void deleteOwnership(BlockKey key);

    Optional<ChunkMember> getMember(ChunkKey key, UUID playerId);

    Collection<ChunkMember> getMembers(ChunkKey key);

    void saveMember(ChunkMember member);

    void deleteMember(ChunkKey key, UUID playerId);

    void deleteMembers(ChunkKey key);

    void setMemberLevel(ChunkKey key, UUID playerId, MemberLevel level);
}
