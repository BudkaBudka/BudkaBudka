# SmpCoreBuild

Core SMP building protection for Paper/Spigot.

## Rules

1. **Chunk claims** — first player to place blocks in a chunk soft-claims it; after enough placements it hard-claims.
2. **Block ownership** — player-placed blocks can only be broken by the owner, claim owner, or builders.
3. **Natural terrain** — unowned/worldgen blocks stay breakable for everyone.
4. **Members** — owners can trust others as `BUILDER`, `CONTAINER`, or `TRUSTED`.
5. **Auto-unclaim** — when the last owned block in a claim is removed, the claim releases.
6. **Admin bypass** — `/claimbypass` for ops/event builds (does not record ownership by default).

## Soft → hard claim

| Setting | Default |
|---|---|
| `soft-claim-block-threshold` | 5 blocks |
| `soft-claim-timeout-seconds` | 600 (10 minutes) |

While soft, others cannot place in the chunk. If the threshold is not met before timeout, the reservation expires (placed blocks keep personal break protection).

## Member levels

| Level | Build | Containers | Doors (future) |
|---|---|---|---|
| `OWNER` | yes | yes | yes |
| `BUILDER` | yes | yes | yes |
| `CONTAINER` | no | yes | yes |
| `TRUSTED` | no | no | yes |

## Commands

| Command | Permission | Description |
|---|---|---|
| `/claim` / `/claim info` | `smpclaim.use` | Show claim info |
| `/claim members` | `smpclaim.use` | List members |
| `/claim trust <player> [builder\|container\|trusted]` | `smpclaim.use` | Add/update member (owner) |
| `/claim untrust <player>` | `smpclaim.use` | Remove member (owner) |
| `/unclaim` | `smpclaim.use` | Release your claim |
| `/claimbypass` | `smpclaim.bypass` | Toggle protection bypass |
| `/claimadmin unclaim` | `smpclaim.admin` | Force unclaim |
| `/claimadmin setowner <player>` | `smpclaim.admin` | Assign claim owner |

## Notifications

- **Title**: chunk claimed / chunk unclaimed
- **Chat**: trust, untrust, and level changes

## Build

Requirements: Java 21, Maven, Paper 1.21+

```bash
cd smp-core-build
mvn -q package
```

Jar output: `target/SmpCoreBuild.jar`

Drop into `plugins/` and restart.

## Storage

SQLite database at `plugins/SmpCoreBuild/claims.db` with in-memory caches and async writes.

## Phase 2 (not yet)

- Explosion protection
- Piston edge checks
- Falling block landing
- Door/interact trusts for `TRUSTED`
