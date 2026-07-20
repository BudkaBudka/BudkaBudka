package com.budkabudka.smpcorebuild;

import com.budkabudka.smpcorebuild.command.ClaimAdminCommand;
import com.budkabudka.smpcorebuild.command.ClaimBypassCommand;
import com.budkabudka.smpcorebuild.command.ClaimCommand;
import com.budkabudka.smpcorebuild.command.UnclaimCommand;
import com.budkabudka.smpcorebuild.listener.BlockBreakListener;
import com.budkabudka.smpcorebuild.listener.BlockPlaceListener;
import com.budkabudka.smpcorebuild.listener.BucketListener;
import com.budkabudka.smpcorebuild.listener.ContainerListener;
import com.budkabudka.smpcorebuild.service.BypassService;
import com.budkabudka.smpcorebuild.service.ClaimService;
import com.budkabudka.smpcorebuild.service.NotificationService;
import com.budkabudka.smpcorebuild.storage.ClaimRepository;
import com.budkabudka.smpcorebuild.storage.SqliteClaimRepository;
import com.budkabudka.smpcorebuild.util.MessageService;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SmpCoreBuildPlugin extends JavaPlugin {
    private ClaimRepository repository;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        repository = new SqliteClaimRepository(this);
        repository.open();

        MessageService messages = new MessageService(getConfig());
        BypassService bypassService = new BypassService();
        NotificationService notifications = new NotificationService(repository, messages);
        ClaimService claims = new ClaimService(repository, bypassService, notifications, getConfig());

        getServer().getPluginManager().registerEvents(new BlockPlaceListener(claims, messages), this);
        getServer().getPluginManager().registerEvents(new BlockBreakListener(claims, messages), this);
        getServer().getPluginManager().registerEvents(new ContainerListener(claims, messages), this);
        getServer().getPluginManager().registerEvents(new BucketListener(claims, messages), this);

        ClaimCommand claimCommand = new ClaimCommand(claims, repository, messages);
        register("claim", claimCommand, claimCommand);
        register("unclaim", new UnclaimCommand(claims, messages), null);
        register("claimbypass", new ClaimBypassCommand(bypassService, messages), null);
        ClaimAdminCommand adminCommand = new ClaimAdminCommand(claims, messages);
        register("claimadmin", adminCommand, adminCommand);

        getLogger().info("SmpCoreBuild enabled.");
    }

    @Override
    public void onDisable() {
        if (repository != null) {
            repository.close();
        }
        getLogger().info("SmpCoreBuild disabled.");
    }

    private void register(String name, org.bukkit.command.CommandExecutor executor, org.bukkit.command.TabCompleter tabCompleter) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command missing from plugin.yml: " + name);
            return;
        }
        command.setExecutor(executor);
        if (tabCompleter != null) {
            command.setTabCompleter(tabCompleter);
        }
    }
}
