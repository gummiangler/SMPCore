package io.github.gummiangler.smpcore.database;

import com.zaxxer.hikari.HikariDataSource;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.stats.PlayerStats;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class StatsDatabaseManager {
    private final SMPCore plugin;
    private final HikariDataSource dataSource;

    public StatsDatabaseManager(SMPCore plugin, HikariDataSource dataSource) {
        this.plugin = plugin;
        this.dataSource = dataSource;
    }

    /**
     * Lädt die Stats eines einzelnen Spielers beim Join (Async)
     */
    public CompletableFuture<PlayerStats> loadSinglePlayerStatsAsync(UUID uuid, String defaultName) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT kills, deaths, playtime FROM player_stats WHERE player_uuid = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, uuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return new PlayerStats(
                            defaultName,
                            rs.getInt("kills"),
                            rs.getInt("deaths"),
                            rs.getLong("playtime")
                    );
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Fehler beim Laden der Stats für " + uuid, e);
            }
            return null;
        });
    }

    /**
     * Batch-Update für alle Online-Spieler (wird jede Minute aufgerufen)
     */
    public void saveStatsBatch(Map<UUID, PlayerStats> onlineCache) {
        String sql = "INSERT INTO player_stats (player_uuid, player_name, kills, deaths, playtime) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE " +
                "player_name = VALUES(player_name), kills = VALUES(kills), " +
                "deaths = VALUES(deaths), playtime = VALUES(playtime)";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (Map.Entry<UUID, PlayerStats> entry : onlineCache.entrySet()) {
                PlayerStats s = entry.getValue();
                stmt.setString(1, entry.getKey().toString());
                stmt.setString(2, s.getPlayerName());
                stmt.setInt(3, s.getKills());
                stmt.setInt(4, s.getDeaths());
                stmt.setLong(5, s.getTotalPlaytime());
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Fehler beim Batch-Update der Statistiken", e);
        }
    }

    /**
     * Einzel-Save (beim Quit)
     */
    public void saveSinglePlayerStats(UUID uuid, PlayerStats stats) {
        saveStatsBatch(Map.of(uuid, stats));
    }

    public List<String> fetchTopList(String column) {
        List<String> list = new ArrayList<>();
        String sql = "SELECT player_name, " + column + " FROM player_stats ORDER BY " + column + " DESC LIMIT 10";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            int pos = 1;
            while (rs.next()) {
                list.add("§e" + pos + ". §f" + rs.getString("player_name") + " §7- §e" + rs.getInt(column));
                pos++;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Fehler beim Laden der Top-Liste für " + column);
        }
        return list;
    }
}