package com.budkabudka.smpcorebuild.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BypassService {
    private final Set<UUID> bypassing = ConcurrentHashMap.newKeySet();

    public boolean toggle(UUID playerId) {
        if (bypassing.contains(playerId)) {
            bypassing.remove(playerId);
            return false;
        }
        bypassing.add(playerId);
        return true;
    }

    public boolean isBypassing(UUID playerId) {
        return bypassing.contains(playerId);
    }

    public void clear(UUID playerId) {
        bypassing.remove(playerId);
    }
}
