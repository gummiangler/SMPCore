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
    private final Map<UUID, Map<String, Location>> homeCache = new ConcurrentHashMap<>();


    public HomeDatabaseManager(SMPCore plugin, HikariDataSource dataSource) {
        this.plugin = plugin;
        this.dataSource = dataSource;
    }

    public void executeHomeSave(UUID uuid, String worldKey, Location location) throws SQLException {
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
            statement.setString(3, location.getWorld().getName());
            statement.setDouble(4, Math.round(location.getX() * 10.0) / 10.0);
            statement.setDouble(5, Math.round(location.getY() * 10.0) / 10.0);
            statement.setDouble(6, Math.round(location.getZ() * 10.0) / 10.0);
            statement.setFloat(7, Math.round(location.getYaw() * 10f) / 10f);
            statement.setFloat(8, Math.round(location.getPitch() * 10f) / 10f);
            statement.executeUpdate();
        }
    }

    public Location executeHomeQuery(UUID uuid, String worldKey) throws SQLException {
        String sql = "SELECT world, x, y, z, yaw, pitch FROM player_homes WHERE uuid = UUID_TO_BIN(?) AND worldkey = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, worldKey);
            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                String worldName = resultSet.getString("world");
                double x = resultSet.getDouble("x");
                double y = resultSet.getDouble("y");
                double z = resultSet.getDouble("z");
                float yaw = resultSet.getFloat("yaw");
                float pitch = resultSet.getFloat("pitch");

                World world = Bukkit.getWorld(worldName);
                return new Location(world, x, y, z, yaw, pitch);
            } else {
                return null;
            }
        }
    }

    public Location getCachedPlayerHome(UUID uuid, String worldKey) {
        return Optional.ofNullable(homeCache.get(uuid))
                .map(map -> map.get(worldKey))
                .orElse(null);
    }


    public void setPlayerHomeAsync(UUID uuid, String worldKey, Location location) {
        cachePlayerHome(uuid, worldKey, location);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                executeHomeSave(uuid, worldKey, location);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save player home async", e);
            }
        });
    }

    public void loadAndCachePlayerHomeAsync(UUID uuid, String worldKey) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Location location = executeHomeQuery(uuid, worldKey);
                if (location != null) {
                    cachePlayerHome(uuid, worldKey, location);
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to fetch player home async", e);

            }
        });
    }

    public void cachePlayerHome(UUID uuid, String worldKey, Location location){
        homeCache.computeIfAbsent(uuid, key -> new ConcurrentHashMap<>()).put(worldKey, location);
    }

    public void deletePlayerNameCache(UUID uuid, String worldKey) {
        Optional.ofNullable(homeCache.get(uuid)).ifPresent(map -> map.remove(worldKey));
    }

    /**
     * Teleportiert den Spieler zu seinem Home mit Warmup (5 Sekunden).
     */
    public void teleportHome(Player player) {
        Location location = getCachedPlayerHome(player.getUniqueId(), WorldUtils.getBaseWorldName(player.getWorld().getName()));
        if (location == null) {
            player.sendMessage(Component.text("§cDu hast noch kein Home!"));
        } else {
            new WarmupTeleport(player, location, 5, plugin).start();
        }
    }

}

//    public CompletableFuture<Location> getPlayerHomeAsync(UUID uuid, String worldKey) {
//        Location cached = Optional.ofNullable(homeCache.get(uuid))
//                .map(map -> map.get(worldKey))
//                .orElse(null);
//        if (cached != null) {
//            return CompletableFuture.completedFuture(cached);
//        }
//
//        CompletableFuture<Location> future = new CompletableFuture<>();
//        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
//            try {
//                Location location = executeHomeQuery(uuid, worldKey);
//                if (location != null) {
//                    cachePlayerHome(uuid, worldKey, location);
//                }
//                future.complete(location);
//            } catch (SQLException e) {
//                plugin.getLogger().log(Level.SEVERE, "Failed to fetch player home async", e);
//                future.complete(null);
//            }
//        });
//        return future;
//    }


