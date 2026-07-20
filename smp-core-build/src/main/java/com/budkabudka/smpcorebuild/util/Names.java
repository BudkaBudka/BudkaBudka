package com.budkabudka.smpcorebuild.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class Names {
    private Names() {
    }

    public static String of(UUID id) {
        if (id == null) {
            return "unknown";
        }
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            return online.getName();
        }
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name == null ? id.toString() : name;
    }
}
