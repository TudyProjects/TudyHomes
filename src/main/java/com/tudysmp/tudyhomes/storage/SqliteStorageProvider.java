package com.tudysmp.tudyhomes.storage;

import com.tudysmp.tudyhomes.model.Home;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class SqliteStorageProvider implements StorageProvider {

    private final SqliteDatabase database;

    public SqliteStorageProvider(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public CompletableFuture<Void> init() {
        return database.run(conn -> {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS tudyhomes_homes (
                            player_uuid TEXT NOT NULL,
                            home_key    TEXT NOT NULL,
                            home_name   TEXT NOT NULL,
                            world       TEXT NOT NULL,
                            environment TEXT NOT NULL,
                            x           REAL NOT NULL,
                            y           REAL NOT NULL,
                            z           REAL NOT NULL,
                            yaw         REAL NOT NULL,
                            pitch       REAL NOT NULL,
                            created_at  INTEGER NOT NULL,
                            PRIMARY KEY (player_uuid, home_key)
                        )""");
                st.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS idx_tudyhomes_player_home ON tudyhomes_homes(player_uuid, home_key)");
                st.executeUpdate("CREATE INDEX IF NOT EXISTS idx_tudyhomes_world ON tudyhomes_homes(world)");
            }
        });
    }

    @Override
    public CompletableFuture<Map<String, Home>> loadHomes(UUID playerId) {
        return database.supply(conn -> {
            Map<String, Home> homes = new HashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT home_key, home_name, world, environment, x, y, z, yaw, pitch, created_at "
                            + "FROM tudyhomes_homes WHERE player_uuid = ?")) {
                ps.setString(1, playerId.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        homes.put(rs.getString("home_key"), new Home(
                                rs.getString("home_name"),
                                rs.getString("world"),
                                rs.getString("environment"),
                                rs.getDouble("x"),
                                rs.getDouble("y"),
                                rs.getDouble("z"),
                                rs.getFloat("yaw"),
                                rs.getFloat("pitch"),
                                rs.getLong("created_at")
                        ));
                    }
                }
            }
            return homes;
        });
    }

    @Override
    public CompletableFuture<Void> saveHome(UUID playerId, String homeKey, Home home) {
        return database.run(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO tudyhomes_homes
                        (player_uuid, home_key, home_name, world, environment, x, y, z, yaw, pitch, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT(player_uuid, home_key) DO UPDATE SET
                        home_name = excluded.home_name,
                        world = excluded.world,
                        environment = excluded.environment,
                        x = excluded.x,
                        y = excluded.y,
                        z = excluded.z,
                        yaw = excluded.yaw,
                        pitch = excluded.pitch""")) {
                ps.setString(1, playerId.toString());
                ps.setString(2, homeKey);
                ps.setString(3, home.name());
                ps.setString(4, home.worldName());
                ps.setString(5, home.environment());
                ps.setDouble(6, home.x());
                ps.setDouble(7, home.y());
                ps.setDouble(8, home.z());
                ps.setFloat(9, home.yaw());
                ps.setFloat(10, home.pitch());
                ps.setLong(11, home.createdAt());
                ps.executeUpdate();
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteHome(UUID playerId, String homeKey) {
        return database.run(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM tudyhomes_homes WHERE player_uuid = ? AND home_key = ?")) {
                ps.setString(1, playerId.toString());
                ps.setString(2, homeKey);
                ps.executeUpdate();
            }
        });
    }

    @Override
    public void shutdown() {
        database.close();
    }
}
