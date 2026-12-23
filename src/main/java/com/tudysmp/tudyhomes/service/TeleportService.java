package com.tudysmp.tudyhomes.service;

import com.tudysmp.tudyhomes.model.Home;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class TeleportService {

    private record PendingTeleport(Location startLocation, ScheduledTask task) {}

    private final JavaPlugin plugin;
    private final MessageService messageService;
    private final SoundService soundService;
    private final Map<UUID, PendingTeleport> pending = new ConcurrentHashMap<>();

    public TeleportService(JavaPlugin plugin, MessageService messageService, SoundService soundService) {
        this.plugin = plugin;
        this.messageService = messageService;
        this.soundService = soundService;
    }

    public void teleportToHome(Player player, Home home) {
        Location target = home.toLocation();
        if (target == null) {
            messageService.send(player, "world-not-loaded", Placeholder.unparsed("home", home.name()));
            soundService.play(player, "error");
            return;
        }

        UUID uuid = player.getUniqueId();
        if (pending.containsKey(uuid)) {
            messageService.send(player, "already-teleporting");
            soundService.play(player, "error");
            return;
        }

        int warmupSeconds = Math.max(0, plugin.getConfig().getInt("teleport.warmup-seconds", 3));
        String bypassPerm = plugin.getConfig().getString("teleport.bypass-permission", "tudyhomes.bypass.warmup");

        if (warmupSeconds == 0 || (bypassPerm != null && !bypassPerm.isBlank() && player.hasPermission(bypassPerm))) {
            executeTeleport(player, home, target);
            return;
        }

        Location startLoc = player.getLocation().clone();
        AtomicInteger remaining = new AtomicInteger(warmupSeconds);

        ScheduledTask task = player.getScheduler().runAtFixedRate(plugin, scheduledTask -> {
            if (!player.isOnline()) {
                cancelSilently(uuid);
                return;
            }

            if (plugin.getConfig().getBoolean("teleport.cancel-on-move", true) && hasMovedBlock(startLoc, player.getLocation())) {
                cancelWithMessage(player);
                return;
            }

            int sec = remaining.getAndDecrement();
            if (sec <= 0) {
                cancelSilently(uuid);
                executeTeleport(player, home, target);
                return;
            }

            messageService.send(
                    player,
                    "teleport-warmup",
                    Placeholder.unparsed("home", home.name()),
                    Placeholder.unparsed("seconds", String.valueOf(sec))
            );
            soundService.play(player, "teleport-tick");
        }, () -> pending.remove(uuid), 1L, 20L);

        if (task != null) {
            pending.put(uuid, new PendingTeleport(startLoc, task));
        }
    }

    public void checkMovement(Player player, Location to) {
        if (!plugin.getConfig().getBoolean("teleport.cancel-on-move", true)) {
            return;
        }
        PendingTeleport pt = pending.get(player.getUniqueId());
        if (pt != null && hasMovedBlock(pt.startLocation(), to)) {
            cancelWithMessage(player);
        }
    }

    public void cancelSilently(UUID uuid) {
        PendingTeleport pt = pending.remove(uuid);
        if (pt != null) {
            pt.task().cancel();
        }
    }

    private void cancelWithMessage(Player player) {
        PendingTeleport pt = pending.remove(player.getUniqueId());
        if (pt != null) {
            pt.task().cancel();
            messageService.send(player, "teleport-cancelled");
            soundService.play(player, "teleport-cancel");
        }
    }

    private void executeTeleport(Player player, Home home, Location target) {
        player.teleportAsync(target).thenAccept(success -> {
            if (Boolean.TRUE.equals(success) && player.isOnline()) {
                player.getScheduler().run(plugin, t -> {
                    messageService.send(player, "teleport-success", Placeholder.unparsed("home", home.name()));
                    soundService.play(player, "teleport-success");
                }, null);
            }
        });
    }

    private boolean hasMovedBlock(Location a, Location b) {
        if (a.getWorld() == null || b.getWorld() == null || !a.getWorld().equals(b.getWorld())) {
            return true;
        }
        return a.getBlockX() != b.getBlockX()
                || a.getBlockY() != b.getBlockY()
                || a.getBlockZ() != b.getBlockZ();
    }
}
