package com.tudysmp.tudyhomes.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public record Home(
        String name,
        String worldName,
        String environment,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        long createdAt
) {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static Home fromLocation(String name, Location loc, long createdAt) {
        World world = loc.getWorld();
        String worldName = world != null ? world.getName() : "world";
        String env = world != null ? world.getEnvironment().name() : World.Environment.NORMAL.name();
        return new Home(
                name,
                worldName,
                env,
                loc.getX(),
                loc.getY(),
                loc.getZ(),
                loc.getYaw(),
                loc.getPitch(),
                createdAt
        );
    }

    public Location toLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(world, x, y, z, yaw, pitch);
    }

    public String formattedDate() {
        return Instant.ofEpochMilli(createdAt)
                .atZone(ZoneId.systemDefault())
                .format(DATE_FORMATTER);
    }
}
