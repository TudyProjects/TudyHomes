package com.tudysmp.tudyhomes.storage;

import com.tudysmp.tudyhomes.model.Home;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Çevrimiçi oyuncuların evlerini bellekte önbellekler; kalıcılık işlemlerini StorageProvider'a (asenkron) devreder.
 */
public final class HomeStorage {

    private final JavaPlugin plugin;
    private final StorageProvider provider;
    private final Map<UUID, Map<String, Home>> cache = new ConcurrentHashMap<>();

    public HomeStorage(JavaPlugin plugin, StorageProvider provider) {
        this.plugin = plugin;
        this.provider = provider;
    }

    public void loadPlayerAsync(UUID uuid) {
        provider.loadHomes(uuid).thenAccept(loaded -> {
            if (Bukkit.getPlayer(uuid) == null) {
                return;
            }
            cache.compute(uuid, (key, existing) -> {
                Map<String, Home> merged = new ConcurrentHashMap<>(loaded);
                if (existing != null) {
                    merged.putAll(existing);
                }
                return merged;
            });
        });
    }

    public void unloadPlayer(UUID uuid) {
        cache.remove(uuid);
    }

    public List<Home> getHomes(UUID uuid) {
        Map<String, Home> map = cache.get(uuid);
        if (map == null || map.isEmpty()) {
            return List.of();
        }
        List<Home> list = new ArrayList<>(map.values());
        list.sort(Comparator.comparingLong(Home::createdAt));
        return list;
    }

    public Home getHome(UUID uuid, String name) {
        Map<String, Home> map = cache.get(uuid);
        return map == null ? null : map.get(normalizeKey(name));
    }

    public int getHomeCount(UUID uuid) {
        Map<String, Home> map = cache.get(uuid);
        return map != null ? map.size() : 0;
    }

    public boolean saveHome(UUID uuid, Home home) {
        Map<String, Home> map = cache.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>());
        String key = normalizeKey(home.name());
        boolean existed = map.containsKey(key);
        map.put(key, home);
        provider.saveHome(uuid, key, home);
        return existed;
    }

    public Home deleteHome(UUID uuid, String name) {
        Map<String, Home> map = cache.get(uuid);
        if (map == null) {
            return null;
        }
        String key = normalizeKey(name);
        Home removed = map.remove(key);
        if (removed != null) {
            provider.deleteHome(uuid, key);
        }
        return removed;
    }

    public int getMaxHomes(Player player) {
        if (player.hasPermission("tudyhomes.limit.unlimited")) {
            return Integer.MAX_VALUE;
        }
        int max = plugin.getConfig().getInt("limits.default", 3);
        String prefix = plugin.getConfig().getString("limits.permission-prefix", "tudyhomes.limit.");
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (!info.getValue()) {
                continue;
            }
            String perm = info.getPermission().toLowerCase(Locale.ROOT);
            if (perm.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(perm.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return max;
    }

    public String formatLimit(int maxHomes) {
        return maxHomes == Integer.MAX_VALUE ? "∞" : String.valueOf(maxHomes);
    }

    private String normalizeKey(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
