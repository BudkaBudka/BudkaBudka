package com.budkabudka.smpcorebuild.storage;

import com.budkabudka.smpcorebuild.model.BlockKey;
import com.budkabudka.smpcorebuild.model.BlockOwnership;
import com.budkabudka.smpcorebuild.model.ChunkClaim;
import com.budkabudka.smpcorebuild.model.ChunkKey;
import com.budkabudka.smpcorebuild.model.ChunkMember;
import com.budkabudka.smpcorebuild.model.ClaimStatus;
import com.budkabudka.smpcorebuild.model.MemberLevel;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class SqliteClaimRepository implements ClaimRepository {
    private final Plugin plugin;
    private final Map<ChunkKey, ChunkClaim> claimCache = new ConcurrentHashMap<>();
    private final Map<BlockKey, BlockOwnership> ownershipCache = new ConcurrentHashMap<>();
    private final Map<ChunkKey, Map<UUID, ChunkMember>> memberCache = new ConcurrentHashMap<>();
    private Connection connection;

    public SqliteClaimRepository(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void open() {
        try {
            File dbFile = new File(plugin.getDataFolder(), "claims.db");
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                throw new IllegalStateException("Could not create plugin data folder");
            }
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS chunk_claims (
                          world TEXT NOT NULL,
                          chunk_x INTEGER NOT NULL,
                          chunk_z INTEGER NOT NULL,
                          owner_uuid TEXT NOT NULL,
                          status TEXT NOT NULL,
                          block_count INTEGER NOT NULL,
                          created_at INTEGER NOT NULL,
                          hardened_at INTEGER,
                          PRIMARY KEY (world, chunk_x, chunk_z)
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS block_ownership (
                          world TEXT NOT NULL,
                          x INTEGER NOT NULL,
                          y INTEGER NOT NULL,
                          z INTEGER NOT NULL,
                          owner_uuid TEXT NOT NULL,
                          placed_at INTEGER NOT NULL,
                          PRIMARY KEY (world, x, y, z)
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS chunk_members (
                          world TEXT NOT NULL,
                          chunk_x INTEGER NOT NULL,
                          chunk_z INTEGER NOT NULL,
                          player_uuid TEXT NOT NULL,
                          level TEXT NOT NULL,
                          added_by TEXT NOT NULL,
                          added_at INTEGER NOT NULL,
                          PRIMARY KEY (world, chunk_x, chunk_z, player_uuid)
                        )
                        """);
            }
            loadAll();
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to open claims database", exception);
        }
    }

    private void loadAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            try (ResultSet rs = statement.executeQuery("SELECT * FROM chunk_claims")) {
                while (rs.next()) {
                    ChunkKey key = new ChunkKey(rs.getString("world"), rs.getInt("chunk_x"), rs.getInt("chunk_z"));
                    long hardened = rs.getLong("hardened_at");
                    boolean hardenedNull = rs.wasNull();
                    ChunkClaim claim = new ChunkClaim(
                            key,
                            UUID.fromString(rs.getString("owner_uuid")),
                            ClaimStatus.fromDb(rs.getString("status")),
                            rs.getInt("block_count"),
                            rs.getLong("created_at"),
                            hardenedNull ? null : hardened
                    );
                    claimCache.put(key, claim);
                }
            }
            try (ResultSet rs = statement.executeQuery("SELECT * FROM block_ownership")) {
                while (rs.next()) {
                    BlockKey key = new BlockKey(
                            rs.getString("world"),
                            rs.getInt("x"),
                            rs.getInt("y"),
                            rs.getInt("z")
                    );
                    ownershipCache.put(key, new BlockOwnership(
                            key,
                            UUID.fromString(rs.getString("owner_uuid")),
                            rs.getLong("placed_at")
                    ));
                }
            }
            try (ResultSet rs = statement.executeQuery("SELECT * FROM chunk_members")) {
                while (rs.next()) {
                    ChunkKey key = new ChunkKey(rs.getString("world"), rs.getInt("chunk_x"), rs.getInt("chunk_z"));
                    ChunkMember member = new ChunkMember(
                            key,
                            UUID.fromString(rs.getString("player_uuid")),
                            MemberLevel.valueOf(rs.getString("level")),
                            UUID.fromString(rs.getString("added_by")),
                            rs.getLong("added_at")
                    );
                    memberCache.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>())
                            .put(member.playerId(), member);
                }
            }
        }
    }

    @Override
    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.WARNING, "Failed to close claims database", exception);
            }
        }
    }

    @Override
    public Optional<ChunkClaim> getClaim(ChunkKey key) {
        return Optional.ofNullable(claimCache.get(key));
    }

    @Override
    public void saveClaim(ChunkClaim claim) {
        claimCache.put(claim.key(), claim);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO chunk_claims(world, chunk_x, chunk_z, owner_uuid, status, block_count, created_at, hardened_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT(world, chunk_x, chunk_z) DO UPDATE SET
                      owner_uuid=excluded.owner_uuid,
                      status=excluded.status,
                      block_count=excluded.block_count,
                      created_at=excluded.created_at,
                      hardened_at=excluded.hardened_at
                    """)) {
                statement.setString(1, claim.key().world());
                statement.setInt(2, claim.key().x());
                statement.setInt(3, claim.key().z());
                statement.setString(4, claim.ownerId().toString());
                statement.setString(5, claim.status().name());
                statement.setInt(6, claim.blockCount());
                statement.setLong(7, claim.createdAt());
                if (claim.hardenedAt() == null) {
                    statement.setNull(8, Types.BIGINT);
                } else {
                    statement.setLong(8, claim.hardenedAt());
                }
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save claim " + claim.key(), exception);
            }
        });
    }

    @Override
    public void deleteClaim(ChunkKey key) {
        claimCache.remove(key);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM chunk_claims WHERE world=? AND chunk_x=? AND chunk_z=?"
            )) {
                statement.setString(1, key.world());
                statement.setInt(2, key.x());
                statement.setInt(3, key.z());
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete claim " + key, exception);
            }
        });
    }

    @Override
    public Optional<BlockOwnership> getOwnership(BlockKey key) {
        return Optional.ofNullable(ownershipCache.get(key));
    }

    @Override
    public void saveOwnership(BlockOwnership ownership) {
        ownershipCache.put(ownership.key(), ownership);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO block_ownership(world, x, y, z, owner_uuid, placed_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON CONFLICT(world, x, y, z) DO UPDATE SET
                      owner_uuid=excluded.owner_uuid,
                      placed_at=excluded.placed_at
                    """)) {
                statement.setString(1, ownership.key().world());
                statement.setInt(2, ownership.key().x());
                statement.setInt(3, ownership.key().y());
                statement.setInt(4, ownership.key().z());
                statement.setString(5, ownership.ownerId().toString());
                statement.setLong(6, ownership.placedAt());
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save block ownership", exception);
            }
        });
    }

    @Override
    public void deleteOwnership(BlockKey key) {
        ownershipCache.remove(key);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM block_ownership WHERE world=? AND x=? AND y=? AND z=?"
            )) {
                statement.setString(1, key.world());
                statement.setInt(2, key.x());
                statement.setInt(3, key.y());
                statement.setInt(4, key.z());
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete block ownership", exception);
            }
        });
    }

    @Override
    public Optional<ChunkMember> getMember(ChunkKey key, UUID playerId) {
        Map<UUID, ChunkMember> members = memberCache.get(key);
        if (members == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(members.get(playerId));
    }

    @Override
    public Collection<ChunkMember> getMembers(ChunkKey key) {
        Map<UUID, ChunkMember> members = memberCache.get(key);
        if (members == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(members.values());
    }

    @Override
    public void saveMember(ChunkMember member) {
        memberCache.computeIfAbsent(member.chunkKey(), ignored -> new ConcurrentHashMap<>())
                .put(member.playerId(), member);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO chunk_members(world, chunk_x, chunk_z, player_uuid, level, added_by, added_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT(world, chunk_x, chunk_z, player_uuid) DO UPDATE SET
                      level=excluded.level,
                      added_by=excluded.added_by,
                      added_at=excluded.added_at
                    """)) {
                statement.setString(1, member.chunkKey().world());
                statement.setInt(2, member.chunkKey().x());
                statement.setInt(3, member.chunkKey().z());
                statement.setString(4, member.playerId().toString());
                statement.setString(5, member.level().name());
                statement.setString(6, member.addedBy().toString());
                statement.setLong(7, member.addedAt());
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save member", exception);
            }
        });
    }

    @Override
    public void deleteMember(ChunkKey key, UUID playerId) {
        Map<UUID, ChunkMember> members = memberCache.get(key);
        if (members != null) {
            members.remove(playerId);
        }
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM chunk_members WHERE world=? AND chunk_x=? AND chunk_z=? AND player_uuid=?"
            )) {
                statement.setString(1, key.world());
                statement.setInt(2, key.x());
                statement.setInt(3, key.z());
                statement.setString(4, playerId.toString());
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete member", exception);
            }
        });
    }

    @Override
    public void deleteMembers(ChunkKey key) {
        memberCache.remove(key);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM chunk_members WHERE world=? AND chunk_x=? AND chunk_z=?"
            )) {
                statement.setString(1, key.world());
                statement.setInt(2, key.x());
                statement.setInt(3, key.z());
                statement.executeUpdate();
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete members", exception);
            }
        });
    }

    @Override
    public void setMemberLevel(ChunkKey key, UUID playerId, MemberLevel level) {
        getMember(key, playerId).ifPresent(member -> {
            member.setLevel(level);
            saveMember(member);
        });
    }
}
