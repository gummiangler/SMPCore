package io.github.gummiangler.smpcore.database;

import com.zaxxer.hikari.HikariDataSource;
import io.github.gummiangler.smpcore.SMPCore;
import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class PlayerNameDatabaseManager {
    private final HikariDataSource dataSource;


    public PlayerNameDatabaseManager(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void executePlayerSave(UUID uuid, String name) throws SQLException {
        String sql = """
                    REPLACE INTO players(uuid, name)
                    VALUES (UUID_TO_BIN(?), ?);
                    """;
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setString(1, uuid.toString());
            statement.setString(2, name);
            statement.executeUpdate();
        }
    }

    public String executePlayerQuery(UUID uuid) throws SQLException {
        String sql = "SELECT name FROM players WHERE uuid = UUID_TO_BIN(?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                return resultSet.getString("name");
            } else {
                return null;
            }
        } catch (SQLException e) {
            SMPCore.getInstance().getLogger().log(Level.SEVERE, "Failed to execute player name query", e);
            throw e;
        }
    }

    public UUID executeUUIDQuery(String playerName) throws SQLException {
        String sql = "SELECT BIN_TO_UUID(uuid) AS uuid FROM players WHERE name = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerName);
            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                return UUID.fromString(resultSet.getString("uuid"));
            } else {
                return null;
            }
        } catch (SQLException e) {
            SMPCore.getInstance().getLogger().log(Level.SEVERE, "Failed to execute player UUID query", e);
            throw e;
        }
    }

    public CompletableFuture<String> getPlayerNameAsync(UUID uuid) {
        CompletableFuture<String> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(SMPCore.getInstance(), () -> {
            try {
                String name = executePlayerQuery(uuid);
                future.complete(name);
            } catch (SQLException e) {
                SMPCore.getInstance().getLogger().log(Level.SEVERE, "Failed to fetch player name async", e);
                future.complete(null);
            }
        });
        return future;
    }

    public CompletableFuture<UUID> getUUIDAsync(String name) {
        CompletableFuture<UUID> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskAsynchronously(SMPCore.getInstance(), () -> {
            try {
                UUID uuid = executeUUIDQuery(name);
                future.complete(uuid);
            } catch (SQLException e) {
                SMPCore.getInstance().getLogger().log(Level.SEVERE, "Failed to fetch player name async", e);
                future.complete(null);
            }
        });
        return future;
    }
}

