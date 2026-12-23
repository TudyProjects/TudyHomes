package com.tudysmp.tudyhomes;

import com.tudysmp.tudyhomes.command.HomeCommandHandler;
import com.tudysmp.tudyhomes.gui.HomesGuiService;
import com.tudysmp.tudyhomes.listener.HomesListener;
import com.tudysmp.tudyhomes.service.MessageService;
import com.tudysmp.tudyhomes.service.SoundService;
import com.tudysmp.tudyhomes.service.TeleportService;
import com.tudysmp.tudyhomes.storage.HomeStorage;
import com.tudysmp.tudyhomes.storage.StorageFactory;
import com.tudysmp.tudyhomes.storage.StorageProvider;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class TudyHomesPlugin extends JavaPlugin {

    private StorageProvider storageProvider;
    private MessageService messageService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        this.messageService = new MessageService(this);
        SoundService soundService = new SoundService(this);

        this.storageProvider = StorageFactory.create(this, "data/tudyhomes.db");
        HomeStorage homeStorage = new HomeStorage(this, storageProvider);
        storageProvider.init().thenRun(() -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                homeStorage.loadPlayerAsync(online.getUniqueId());
            }
        });

        TeleportService teleportService = new TeleportService(this, messageService, soundService);
        HomesGuiService guiService = new HomesGuiService(this, homeStorage, messageService, soundService);

        getServer().getPluginManager().registerEvents(
                new HomesListener(homeStorage, guiService, teleportService, messageService, soundService),
                this
        );

        HomeCommandHandler commandHandler = new HomeCommandHandler(
                this, homeStorage, guiService, teleportService, messageService, soundService
        );
        for (String cmdName : List.of("sethome", "delhome", "homes", "home", "tudyhomes")) {
            PluginCommand command = getCommand(cmdName);
            if (command != null) {
                command.setExecutor(commandHandler);
                command.setTabCompleter(commandHandler);
            }
        }

                new com.tudysmp.tudyhomes.util.UpdateChecker(this).checkAsync();
getComponentLogger().info(Component.text("TudyHomes başarıyla yüklendi! (Depolama: SQLite)", NamedTextColor.GREEN));
    }

    @Override
    public void onDisable() {
        if (storageProvider != null) {
            storageProvider.shutdown();
        }
    }

    public void reloadPluginConfigs() {
        reloadConfig();
        if (messageService != null) {
            messageService.reload();
        }
    }
}
