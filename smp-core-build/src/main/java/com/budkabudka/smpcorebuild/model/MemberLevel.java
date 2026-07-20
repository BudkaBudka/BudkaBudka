package com.budkabudka.smpcorebuild.model;

import java.util.Locale;
import java.util.Optional;

public enum MemberLevel {
    OWNER,
    BUILDER,
    CONTAINER,
    TRUSTED;

    public boolean canPlace() {
        return this == OWNER || this == BUILDER;
    }

    public boolean canBreakOwned() {
        return this == OWNER || this == BUILDER;
    }

    public boolean canOpenContainers() {
        return this == OWNER || this == BUILDER || this == CONTAINER;
    }

    public boolean canUseDoors() {
        return this != null;
    }

    public boolean canManageMembers() {
        return this == OWNER;
    }

    public boolean canUnclaim() {
        return this == OWNER;
    }

    public static Optional<MemberLevel> parseMemberLevel(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "builder", "build" -> Optional.of(BUILDER);
            case "container", "chest", "storage" -> Optional.of(CONTAINER);
            case "trusted", "trust", "guest" -> Optional.of(TRUSTED);
            default -> Optional.empty();
        };
    }
}
