package io.github.gummiangler.smpcore.database;

import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.stats.CombatStatsManager;
import io.github.gummiangler.smpcore.stats.PlayerStats;
import io.github.gummiangler.smpcore.stats.TimerManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;
import java.util.logging.Level;

public class StatsDatabaseManager {
    public Map<UUID, PlayerStats> lastData = new HashMap<>();
    public Map<UUID, PlayerStats> dataCache = new HashMap<>();

    /**
     * Kombiniert alle gesammelten Statistiken (Kills, Tode, Spielzeit)
     * aus den einzelnen Managern zu einer konsolidierten Map.
     */

    public static Map<UUID, PlayerStats> getCombinedPlayerStats() {
        Map<UUID, String> playerNames = SMPCore.getInstance().getPlayerNames();
        Set<UUID> allPlayerIds = new HashSet<>();
        allPlayerIds.addAll(TimerManager.getAccumulatedTimes().keySet());
        allPlayerIds.addAll(TimerManager.getStartTimes().keySet());
        allPlayerIds.addAll(CombatStatsManager.getAllDeaths().keySet());
        allPlayerIds.addAll(CombatStatsManager.getAllKills().keySet());

        Map<UUID, Long> allPlayTimes = TimerManager.getAllPlayTimes();

        Map<UUID, PlayerStats> combinedStats = new HashMap<>();

        for (UUID playerId : allPlayerIds) {
            String playerName = playerNames.get(playerId);
            if (playerName == null) playerName = playerId.toString();

            int playerKills = CombatStatsManager.getKills(playerId);
            int playerDeaths = CombatStatsManager.getDeaths(playerId);
            long playerPlayTime = allPlayTimes.getOrDefault(playerId, 0L);

            combinedStats.put(playerId, new PlayerStats(playerName, playerKills, playerPlayTime, playerDeaths));
        }

        return combinedStats;
    }

    /**
     * Lädt alle gespeicherten Statistiken aus der Datenbank und verteilt sie
     * auf die zuständigen Manager (CombatStatsManager, TimerManager).
     */

    public void loadAllPlayerStats(Connection connection) {
        String sql = "SELECT player_uuid, player_name, kills, deaths, playtime FROM player_stats";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            Map<UUID, PlayerStats> loadedStats = new HashMap<>();

            var resultSet = stmt.executeQuery();
            while (resultSet.next()) {
                UUID uuid = UUID.fromString(resultSet.getString("player_uuid"));
                String name = resultSet.getString("player_name");
                int kills = resultSet.getInt("kills");
                int deaths = resultSet.getInt("deaths");
                long playtime = resultSet.getLong("playtime");

                PlayerStats stats = new PlayerStats(name, kills, playtime, deaths);
                loadedStats.put(uuid, stats);

                SMPCore.getInstance().getPlayerNames().put(uuid, name);

                CombatStatsManager.setKills(uuid, kills);
                CombatStatsManager.setDeaths(uuid, deaths);

                TimerManager.setAccumulatedTime(uuid, playtime);

            }

            this.dataCache = loadedStats;
            this.lastData = new HashMap<>(loadedStats);

            SMPCore.getInstance().getLogger().info("Spielerstatistiken erfolgreich aus der Datenbank geladen.");

        } catch (Exception e) {
            SMPCore.getInstance().getLogger().log(Level.SEVERE, "Fehler beim Laden der Statistiken aus der Datenbank", e);
        }
    }

    /**
     * Speichert alle übergebenen Spielerstatistiken in die Datenbank.
     * Verwendet ein UPSERT-Statement (ON DUPLICATE KEY UPDATE), um bestehende Einträge zu aktualisieren.
     */

    public void saveAllPlayerStats(Connection connection, Map<UUID, PlayerStats> playerStatsMap) throws SQLException {
        String sql = "INSERT INTO player_stats (player_uuid, player_name, kills, deaths, playtime) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE " +
                "player_name = VALUES(player_name), " +
                "kills = VALUES(kills), " +
                "deaths = VALUES(deaths), " +
                "playtime = VALUES(playtime)";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (Map.Entry<UUID, PlayerStats> entry : playerStatsMap.entrySet()) {
                UUID uuid = entry.getKey();
                PlayerStats stats = entry.getValue();

                stmt.setString(1, uuid.toString());
                stmt.setString(2, stats.playerName());
                stmt.setInt(3, stats.kills());
                stmt.setInt(4, stats.deaths());
                stmt.setLong(5, stats.playTime());

                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }
}
