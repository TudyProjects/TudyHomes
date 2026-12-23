package com.tudysmp.tudyhomes.command;

import com.tudysmp.tudyhomes.TudyHomesPlugin;
import com.tudysmp.tudyhomes.gui.HomesGuiService;
import com.tudysmp.tudyhomes.model.Home;
import com.tudysmp.tudyhomes.service.MessageService;
import com.tudysmp.tudyhomes.service.SoundService;
import com.tudysmp.tudyhomes.service.TeleportService;
import com.tudysmp.tudyhomes.storage.HomeStorage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class HomeCommandHandler implements TabExecutor {

    private static final Pattern VALID_NAME = Pattern.compile("^[a-zA-Z0-9_-]{1,24}$");

    private final TudyHomesPlugin plugin;
    private final HomeStorage homeStorage;
    private final HomesGuiService guiService;
    private final TeleportService teleportService;
    private final MessageService messageService;
    private final SoundService soundService;

    public HomeCommandHandler(
            TudyHomesPlugin plugin,
            HomeStorage homeStorage,
            HomesGuiService guiService,
            TeleportService teleportService,
            MessageService messageService,
            SoundService soundService
    ) {
        this.plugin = plugin;
        this.homeStorage = homeStorage;
        this.guiService = guiService;
        this.teleportService = teleportService;
        this.messageService = messageService;
        this.soundService = soundService;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);

        if ("tudyhomes".equals(cmd)) {
            return handleAdmin(sender, args);
        }

        if (!(sender instanceof Player player)) {
            messageService.send(sender, "only-players");
            return true;
        }

        return switch (cmd) {
            case "sethome" -> handleSetHome(player, args);
            case "delhome" -> handleDelHome(player, args);
            case "homes" -> {
                guiService.openHomesMenu(player, 0);
                yield true;
            }
            case "home" -> handleHome(player, args);
            default -> false;
        };
    }

    private boolean handleAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("tudyhomes.admin")) {
            messageService.send(sender, "no-permission");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadPluginConfigs();
            messageService.send(sender, "reloaded");
            return true;
        }
        sender.sendMessage(messageService.parse("<aqua>Kullanım: <white>/tudyhomes reload</white></aqua>"));
        return true;
    }

    private boolean handleSetHome(Player player, String[] args) {
        if (args.length < 1) {
            messageService.send(player, "sethome-usage");
            soundService.play(player, "error");
            return true;
        }

        String name = args[0].trim();
        if (!VALID_NAME.matcher(name).matches()) {
            messageService.send(player, "invalid-home-name");
            soundService.play(player, "error");
            return true;
        }

        Home existing = homeStorage.getHome(player.getUniqueId(), name);
        int currentCount = homeStorage.getHomeCount(player.getUniqueId());
        int maxHomes = homeStorage.getMaxHomes(player);

        if (existing == null && currentCount >= maxHomes) {
            messageService.send(
                    player,
                    "home-limit-reached",
                    Placeholder.unparsed("current", String.valueOf(currentCount)),
                    Placeholder.unparsed("limit", homeStorage.formatLimit(maxHomes))
            );
            soundService.play(player, "error");
            return true;
        }

        long createdAt = existing != null ? existing.createdAt() : System.currentTimeMillis();
        Home home = Home.fromLocation(name, player.getLocation(), createdAt);
        boolean updated = homeStorage.saveHome(player.getUniqueId(), home);
        int newCount = homeStorage.getHomeCount(player.getUniqueId());

        if (updated) {
            messageService.send(player, "home-updated", Placeholder.unparsed("home", home.name()));
        } else {
            messageService.send(
                    player,
                    "home-set",
                    Placeholder.unparsed("home", home.name()),
                    Placeholder.unparsed("current", String.valueOf(newCount)),
                    Placeholder.unparsed("limit", homeStorage.formatLimit(maxHomes))
            );
        }
        soundService.play(player, "home-set");
        return true;
    }

    private boolean handleDelHome(Player player, String[] args) {
        if (args.length < 1) {
            messageService.send(player, "delhome-usage");
            soundService.play(player, "error");
            return true;
        }

        String name = args[0].trim();
        Home removed = homeStorage.deleteHome(player.getUniqueId(), name);
        if (removed == null) {
            messageService.send(player, "home-not-found", Placeholder.unparsed("home", name));
            soundService.play(player, "error");
            return true;
        }

        messageService.send(player, "home-deleted", Placeholder.unparsed("home", removed.name()));
        soundService.play(player, "home-delete");
        return true;
    }

    private boolean handleHome(Player player, String[] args) {
        if (args.length == 0) {
            guiService.openHomesMenu(player, 0);
            return true;
        }

        String name = args[0].trim();
        Home home = homeStorage.getHome(player.getUniqueId(), name);
        if (home == null) {
            messageService.send(player, "home-not-found", Placeholder.unparsed("home", name));
            soundService.play(player, "error");
            return true;
        }

        teleportService.teleportToHome(player, home);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);

        if ("tudyhomes".equals(cmd)) {
            if (args.length == 1 && sender.hasPermission("tudyhomes.admin")) {
                return filterPrefix(List.of("reload"), args[0]);
            }
            return List.of();
        }

        if (!(sender instanceof Player player)) {
            return List.of();
        }

        if (args.length == 1) {
            if ("delhome".equals(cmd) || "home".equals(cmd)) {
                List<String> names = homeStorage.getHomes(player.getUniqueId()).stream()
                        .map(Home::name)
                        .toList();
                return filterPrefix(names, args[0]);
            }
            if ("sethome".equals(cmd)) {
                int nextNum = homeStorage.getHomeCount(player.getUniqueId()) + 1;
                return filterPrefix(List.of(String.valueOf(nextNum), "ev" + nextNum), args[0]);
            }
        }

        return List.of();
    }

    private List<String> filterPrefix(List<String> candidates, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String c : candidates) {
            if (c.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(c);
            }
        }
        return result;
    }
}
