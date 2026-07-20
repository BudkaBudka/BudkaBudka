package com.budkabudka.smpcorebuild.service;

import com.budkabudka.smpcorebuild.model.BlockKey;
import com.budkabudka.smpcorebuild.model.BlockOwnership;
import com.budkabudka.smpcorebuild.model.ChunkClaim;
import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.model.ChunkMember;
import com.budkabudka.smpcorebuild.model.ClaimStatus;
import com.budkabudka.smpcorebuild.model.MemberLevel;
import com.budkabudka.smpcorebuild.storage.ClaimRepository;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class ClaimService {
    private final ClaimRepository repository;
    private final BypassService bypassService;
    private final NotificationService notifications;
    private final int softThreshold;
    private final long softTimeoutMillis;
    private final boolean bypassRecordsOwnership;

    public ClaimService(
            ClaimRepository repository,
            BypassService bypassService,
            NotificationService notifications,
            FileConfiguration config
    ) {
        this.repository = repository;
        this.bypassService = bypassService;
        this.notifications = notifications;
        this.softThreshold = Math.max(1, config.getInt("soft-claim-block-threshold", 5));
        this.softTimeoutMillis = Math.max(1, config.getLong("soft-claim-timeout-seconds", 600)) * 1000L;
        this.bypassRecordsOwnership = config.getBoolean("bypass-records-ownership", false);
    }

    public Optional<ChunkClaim> getClaim(ChunkKey key) {
        expireSoftClaimIfNeeded(key);
        return repository.getClaim(key);
    }

    public MemberLevel accessLevel(UUID playerId, ChunkKey key) {
        Optional<ChunkClaim> claim = getClaim(key);
        if (claim.isEmpty()) {
            return null;
        }
        if (claim.get().ownerId().equals(playerId)) {
            return MemberLevel.OWNER;
        }
        return repository.getMember(key, playerId).map(ChunkMember::level).orElse(null);
    }

    public boolean canPlace(UUID playerId, ChunkKey key) {
        if (bypassService.isBypassing(playerId)) {
            return true;
        }
        Optional<ChunkClaim> claim = getClaim(key);
        if (claim.isEmpty()) {
            return true;
        }
        MemberLevel level = accessLevel(playerId, key);
        return level != null && level.canPlace();
    }

    public boolean canBreak(UUID playerId, BlockKey blockKey) {
        if (bypassService.isBypassing(playerId)) {
            return true;
        }
        Optional<BlockOwnership> ownership = repository.getOwnership(blockKey);
        if (ownership.isEmpty()) {
            return true; // natural / pre-plugin terrain
        }
        if (ownership.get().ownerId().equals(playerId)) {
            return true;
        }
        MemberLevel level = accessLevel(playerId, blockKey.toChunkKey());
        return level != null && level.canBreakOwned();
    }

    public boolean canOpenContainer(UUID playerId, ChunkKey key) {
        if (bypassService.isBypassing(playerId)) {
            return true;
        }
        Optional<ChunkClaim> claim = getClaim(key);
        if (claim.isEmpty()) {
            return true;
        }
        MemberLevel level = accessLevel(playerId, key);
        return level != null && level.canOpenContainers();
    }

    public UUID claimOwnerId(ChunkKey key) {
        return getClaim(key).map(ChunkClaim::ownerId).orElse(null);
    }

    public UUID blockOwnerId(BlockKey key) {
        return repository.getOwnership(key).map(BlockOwnership::ownerId).orElse(null);
    }

    public PlaceResult handlePlace(UUID playerId, BlockKey blockKey) {
        ChunkKey chunkKey = blockKey.toChunkKey();
        boolean bypassing = bypassService.isBypassing(playerId);
        if (bypassing && !bypassRecordsOwnership) {
            return PlaceResult.allowedNoRecord();
        }
        if (!canPlace(playerId, chunkKey)) {
            return PlaceResult.denied(claimOwnerId(chunkKey));
        }

        long now = System.currentTimeMillis();
        Optional<ChunkClaim> existing = getClaim(chunkKey);
        boolean hardenedNow = false;
        ChunkClaim claim;

        if (existing.isEmpty()) {
            claim = new ChunkClaim(chunkKey, playerId, ClaimStatus.SOFT, 0, now, null);
        } else {
            claim = existing.get();
        }

        repository.saveOwnership(new BlockOwnership(blockKey, playerId, now));
        claim.incrementBlocks();

        if (claim.status() == ClaimStatus.SOFT && claim.blockCount() >= softThreshold) {
            claim.setStatus(ClaimStatus.HARD);
            claim.setHardenedAt(now);
            hardenedNow = true;
        }

        repository.saveClaim(claim);
        if (hardenedNow) {
            notifications.notifyClaimed(claim);
        }
        return PlaceResult.allowed(claim, hardenedNow);
    }

    public BreakResult handleBreak(UUID playerId, BlockKey blockKey) {
        if (!canBreak(playerId, blockKey)) {
            return BreakResult.denied(blockOwnerId(blockKey));
        }

        Optional<BlockOwnership> ownership = repository.getOwnership(blockKey);
        if (ownership.isEmpty()) {
            return BreakResult.allowed(false);
        }

        repository.deleteOwnership(blockKey);
        ChunkKey chunkKey = blockKey.toChunkKey();
        Optional<ChunkClaim> claimOpt = repository.getClaim(chunkKey);
        if (claimOpt.isEmpty()) {
            return BreakResult.allowed(false);
        }

        ChunkClaim claim = claimOpt.get();
        claim.decrementBlocks();
        if (claim.blockCount() <= 0) {
            Set<UUID> members = new HashSet<>();
            for (ChunkMember member : repository.getMembers(chunkKey)) {
                members.add(member.playerId());
            }
            UUID ownerId = claim.ownerId();
            repository.deleteMembers(chunkKey);
            repository.deleteClaim(chunkKey);
            notifications.notifyUnclaimed(chunkKey, ownerId, members);
            return BreakResult.allowed(true);
        }

        repository.saveClaim(claim);
        return BreakResult.allowed(false);
    }

    public boolean trust(UUID actorId, ChunkKey key, UUID targetId, MemberLevel level) {
        Optional<ChunkClaim> claim = getClaim(key);
        if (claim.isEmpty() || !claim.get().ownerId().equals(actorId)) {
            return false;
        }
        if (actorId.equals(targetId)) {
            return false;
        }
        Optional<ChunkMember> existing = repository.getMember(key, targetId);
        if (existing.isPresent()) {
            MemberLevel previous = existing.get().level();
            existing.get().setLevel(level);
            repository.saveMember(existing.get());
            if (previous != level) {
                notifications.notifyLevelChanged(actorId, targetId, key, level);
            }
            return true;
        }
        ChunkMember member = new ChunkMember(key, targetId, level, actorId, System.currentTimeMillis());
        repository.saveMember(member);
        notifications.notifyTrusted(actorId, targetId, key, level);
        return true;
    }

    public boolean untrust(UUID actorId, ChunkKey key, UUID targetId) {
        Optional<ChunkClaim> claim = getClaim(key);
        if (claim.isEmpty() || !claim.get().ownerId().equals(actorId)) {
            return false;
        }
        if (repository.getMember(key, targetId).isEmpty()) {
            return false;
        }
        repository.deleteMember(key, targetId);
        notifications.notifyUntrusted(actorId, targetId, key);
        return true;
    }

    public boolean unclaim(UUID actorId, ChunkKey key, boolean admin) {
        Optional<ChunkClaim> claimOpt = getClaim(key);
        if (claimOpt.isEmpty()) {
            return false;
        }
        ChunkClaim claim = claimOpt.get();
        if (!admin && !claim.ownerId().equals(actorId)) {
            return false;
        }
        Set<UUID> members = new HashSet<>();
        for (ChunkMember member : repository.getMembers(key)) {
            members.add(member.playerId());
        }
        UUID ownerId = claim.ownerId();
        repository.deleteMembers(key);
        repository.deleteClaim(key);
        // Keep block ownership so builds remain personal-break protected until broken.
        notifications.notifyUnclaimed(key, ownerId, members);
        return true;
    }

    public void adminSetOwner(ChunkKey key, UUID newOwnerId) {
        long now = System.currentTimeMillis();
        ChunkClaim claim = repository.getClaim(key).orElse(
                new ChunkClaim(key, newOwnerId, ClaimStatus.HARD, 0, now, now)
        );
        ChunkClaim updated = new ChunkClaim(
                key,
                newOwnerId,
                ClaimStatus.HARD,
                claim.blockCount(),
                claim.createdAt(),
                claim.hardenedAt() == null ? now : claim.hardenedAt()
        );
        repository.saveClaim(updated);
        repository.deleteMember(key, newOwnerId);
        notifications.notifyClaimed(updated);
    }

    private void expireSoftClaimIfNeeded(ChunkKey key) {
        Optional<ChunkClaim> claimOpt = repository.getClaim(key);
        if (claimOpt.isEmpty()) {
            return;
        }
        ChunkClaim claim = claimOpt.get();
        if (claim.status() != ClaimStatus.SOFT) {
            return;
        }
        if (System.currentTimeMillis() - claim.createdAt() <= softTimeoutMillis) {
            return;
        }
        if (claim.blockCount() >= softThreshold) {
            claim.setStatus(ClaimStatus.HARD);
            claim.setHardenedAt(System.currentTimeMillis());
            repository.saveClaim(claim);
            notifications.notifyClaimed(claim);
            return;
        }
        // Soft expired: drop claim reservation but keep ownership on placed blocks.
        Set<UUID> members = new HashSet<>();
        for (ChunkMember member : repository.getMembers(key)) {
            members.add(member.playerId());
        }
        UUID ownerId = claim.ownerId();
        repository.deleteMembers(key);
        repository.deleteClaim(key);
        notifications.notifyUnclaimed(key, ownerId, members);
    }

    public record PlaceResult(boolean allowed, boolean recorded, boolean hardened, UUID deniedOwnerId, ChunkClaim claim) {
        static PlaceResult denied(UUID ownerId) {
            return new PlaceResult(false, false, false, ownerId, null);
        }

        static PlaceResult allowedNoRecord() {
            return new PlaceResult(true, false, false, null, null);
        }

        static PlaceResult allowed(ChunkClaim claim, boolean hardened) {
            return new PlaceResult(true, true, hardened, null, claim);
        }
    }

    public record BreakResult(boolean allowed, boolean unclaimed, UUID deniedOwnerId) {
        static BreakResult denied(UUID ownerId) {
            return new BreakResult(false, false, ownerId);
        }

        static BreakResult allowed(boolean unclaimed) {
            return new BreakResult(true, unclaimed, null);
        }
    }
}
