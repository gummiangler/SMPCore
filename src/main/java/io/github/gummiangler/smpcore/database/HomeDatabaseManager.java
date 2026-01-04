package io.github.gummiangler.smpcore.database;

import com.zaxxer.hikari.HikariDataSource;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.teleport.WarmupTeleport;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class HomeDatabaseManager {
    private final SMPCore plugin;
    private final HikariDataSource dataSource;

    private final Map<UUID, Map<String, HomeData>> homeCache = new ConcurrentHashMap<>();

    public HomeDatabaseManager(SMPCore plugin, HikariDataSource dataSource) {
        this.plugin = plugin;
        this.dataSource = dataSource;
    }

    /**
     * Reines Daten-Objekt (DTO), um Bukkit-Abhängigkeiten aus asynchronen Tasks fernzuhalten.
     */
    public record HomeData(String worldName, double x, double y, double z, float yaw, float pitch) {

        public static HomeData fromLocation(Location loc) {
            return new HomeData(
                    loc.getWorld().getName(),
                    loc.getX(),
                    loc.getY(),
                    loc.getZ(),
                    loc.getYaw(),
                    loc.getPitch()
            );
        }

        public Location toLocation() {
            World world = Bukkit.getWorld(this.worldName);
            if (world == null) return null;
            return new Location(world, x, y, z, yaw, pitch);
        }
    }

    public void executeHomeSave(UUID uuid, String worldKey, HomeData homeData) throws SQLException {
        String sql = """
                INSERT INTO player_homes (uuid, worldkey, world, x, y, z, yaw, pitch)
                VALUES (UUID_TO_BIN(?), ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                x = VALUES(x),
                y = VALUES(y),
                z = VALUES(z),
                yaw = VALUES(yaw),
                pitch = VALUES(pitch);
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, worldKey);
            statement.setString(3, homeData.worldName());
            statement.setDouble(4, Math.round(homeData.x() * 10.0) / 10.0);
            statement.setDouble(5, Math.round(homeData.y() * 10.0) / 10.0);
            statement.setDouble(6, Math.round(homeData.z() * 10.0) / 10.0);
            statement.setFloat(7, Math.round(homeData.yaw() * 10f) / 10f);
            statement.setFloat(8, Math.round(homeData.pitch() * 10f) / 10f);
            statement.executeUpdate();
        }
    }

    public HomeData executeHomeQuery(UUID uuid, String worldKey) throws SQLException {
        String sql = "SELECT world, x, y, z, yaw, pitch FROM player_homes WHERE uuid = UUID_TO_BIN(?) AND worldkey = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, worldKey);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return new HomeData(
                            resultSet.getString("world"),
                            resultSet.getDouble("x"),
                            resultSet.getDouble("y"),
                            resultSet.getDouble("z"),
                            resultSet.getFloat("yaw"),
                            resultSet.getFloat("pitch")
                    );
                }
            }
        }
        return null;
    }


    public HomeData getCachedHomeData(UUID uuid, String worldKey) {
        Map<String, HomeData> playerHomes = homeCache.get(uuid);
        return (playerHomes != null) ? playerHomes.get(worldKey) : null;
    }

    public void cachePlayerHome(UUID uuid, String worldKey, HomeData data) {
        homeCache.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>()).put(worldKey, data);
    }

    public void deletePlayerHomeCache(UUID uuid, String worldKey) {
        Optional.ofNullable(homeCache.get(uuid)).ifPresent(map -> map.remove(worldKey));
    }


    /**
     * Speichert ein Home asynchron und aktualisiert den Cache.
     */
    public void setPlayerHomeAsync(UUID uuid, String worldKey, Location location) {
        HomeData data = HomeData.fromLocation(location);
        cachePlayerHome(uuid, worldKey, data);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                executeHomeSave(uuid, worldKey, data);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save player home async for " + uuid, e);
            }
        });
    }

    /**
     * Lädt ein Home aus der Datenbank in den Cache (Asynchron).
     */
    public void loadAndCachePlayerHomeAsync(UUID uuid, String worldKey) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HomeData data = executeHomeQuery(uuid, worldKey);
                if (data != null) {
                    cachePlayerHome(uuid, worldKey, data);
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to fetch player home async for " + uuid, e);
            }
        });
    }

    /**
     * Teleportiert den Spieler zu seinem Home mit Warmup.
     * Nutzt den Cache und wandelt HomeData sicher in eine Location um.
     */
    public void teleportHome(Player player) {
        String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
        HomeData data = getCachedHomeData(player.getUniqueId(), worldKey);

        if (data == null) {
            player.sendMessage(Component.text("§cDu hast noch kein Home!"));
            return;
        }

        Location location = data.toLocation();

        if (location == null || location.getWorld() == null) {
            player.sendMessage(Component.text("§cFehler: Die Welt deines Homes ist nicht geladen!"));
            return;
        }

        new WarmupTeleport(player, location, 5, plugin).start();
    }
}