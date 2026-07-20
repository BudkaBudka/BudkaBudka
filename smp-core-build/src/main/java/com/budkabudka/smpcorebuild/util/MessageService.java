package com.budkabudka.smpcorebuild.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Map;

public final class MessageService {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final FileConfiguration config;

    public MessageService(FileConfiguration config) {
        this.config = config;
    }

    public void send(CommandSender sender, String path, Map<String, String> placeholders) {
        sender.sendMessage(prefix().append(component(path, placeholders)));
    }

    public void sendRaw(CommandSender sender, String path, Map<String, String> placeholders) {
        sender.sendMessage(component(path, placeholders));
    }

    public void showTitle(Player player, String titlePath, String subtitlePath, Map<String, String> placeholders) {
        Component title = parse(config.getString(titlePath, ""), placeholders);
        Component subtitle = parse(config.getString(subtitlePath, ""), placeholders);
        player.showTitle(Title.title(
                title,
                subtitle,
                Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));
    }

    public Component prefix() {
        return parse(config.getString("messages.prefix", ""), Map.of());
    }

    private Component component(String path, Map<String, String> placeholders) {
        return parse(config.getString("messages." + path, "<red>Missing message: " + path + "</red>"), placeholders);
    }

    private Component parse(String raw, Map<String, String> placeholders) {
        String value = raw == null ? "" : raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            value = value.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return MINI_MESSAGE.deserialize(value);
    }
}
