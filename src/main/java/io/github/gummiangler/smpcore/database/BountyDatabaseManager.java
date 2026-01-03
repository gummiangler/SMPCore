package io.github.gummiangler.smpcore.database;

import io.github.gummiangler.smpcore.bounty.Bounty;
import io.github.gummiangler.smpcore.bounty.BountyManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BountyDatabaseManager {
    private final BountyManager bountyManager;

    public BountyDatabaseManager(BountyManager bountyManager) {
        this.bountyManager = bountyManager;
    }

    /**
     * Speichert alle dirty Bounties und löscht alle als entfernt markierten Bounties.
     */
    public void saveBounties(Connection connection) throws SQLException {
        synchronized (bountyManager.getSaveLock()) {
            bountyManager.block();
            Map<UUID, Map<String, Bounty>> playerBounties = bountyManager.snapshot();
            Map<String, Map<UUID, Set<UUID>>> removedContributors = bountyManager.getRemovedContributors();
            Map<String, Set<UUID>> removedBounties = bountyManager.getRemovedBounties();
            Map<String, Set<UUID>> modifiedPlayers = bountyManager.getModifiedPlayers();
            Map<String, Map<UUID, Set<UUID>>> futureRemovedContributors = new ConcurrentHashMap<>();
            connection.setAutoCommit(false);
            try {

                String sqlDeleteContribution = "DELETE FROM bounty_contributions WHERE bounty_id = (SELECT id FROM bounties WHERE target_uuid = ? AND world_name = ?) AND contributor_uuid = ?";
                try (PreparedStatement stmtContrib = connection.prepareStatement(sqlDeleteContribution)) {
                    for (Map.Entry<String, Map<UUID, Set<UUID>>> entry : removedContributors.entrySet()) {
                        String worldName = entry.getKey();
                        for (Map.Entry<UUID, Set<UUID>> mapEntry : entry.getValue().entrySet()) {
                            UUID player = mapEntry.getKey();
                            for (UUID target : mapEntry.getValue()) {
                                stmtContrib.setString(1, player.toString());
                                stmtContrib.setString(2, worldName);
                                stmtContrib.setString(3, target.toString());
                                stmtContrib.addBatch();
                                futureRemovedContributors.computeIfAbsent(worldName, w -> new ConcurrentHashMap<>()).computeIfAbsent(target, t -> ConcurrentHashMap.newKeySet()).add(target);
                            }
                        }
                    }
                    stmtContrib.executeBatch();

                    Iterator<Map.Entry<String, Map<UUID, Set<UUID>>>> iter = bountyManager.getRemovedContributors().entrySet().iterator();
                    while (iter.hasNext()) {
                        Map.Entry<String, Map<UUID, Set<UUID>>> entry = iter.next();
                        String key = entry.getKey();
                        Map<UUID, Set<UUID>> valueA = entry.getValue();
                        Map<UUID, Set<UUID>> valueB = futureRemovedContributors.get(key);
                        if (valueA.equals(valueB)) {
                            iter.remove();
                        }
                    }
                }

                String sqlDeleteBounty = "DELETE FROM bounties WHERE target_uuid = ? AND world_name = ?";
                try (PreparedStatement stmtBounty = connection.prepareStatement(sqlDeleteBounty)) {
                    for (Map.Entry<String, Set<UUID>> entry : removedBounties.entrySet()) {
                        String worldName = entry.getKey();
                        for (UUID player : entry.getValue()) {
                            stmtBounty.setString(1, player.toString());
                            stmtBounty.setString(2, worldName);
                            stmtBounty.addBatch();
                        }
                    }
                    stmtBounty.executeBatch();
                }

                String sqlInsertBountyIgnore = "INSERT IGNORE INTO bounties (target_uuid, world_name) VALUES (?, ?)";
                String sqlInsertContribution = "INSERT INTO bounty_contributions (bounty_id, contributor_uuid, amount) " + "SELECT id, ?, ? FROM bounties WHERE target_uuid = ? AND world_name = ? " + "ON DUPLICATE KEY UPDATE amount = VALUES(amount)";
                try (PreparedStatement insertBountyStmt = connection.prepareStatement(sqlInsertBountyIgnore);
                     PreparedStatement stmtContribution = connection.prepareStatement(sqlInsertContribution)) {
                    for (Map.Entry<String, Set<UUID>> entry : modifiedPlayers.entrySet()) {
                        String worldName = entry.getKey();
                        for (UUID targetUuid : entry.getValue()) {
                            insertBountyStmt.setString(1, targetUuid.toString());
                            insertBountyStmt.setString(2, worldName);
                            insertBountyStmt.addBatch();
                            Bounty bounty = playerBounties.get(targetUuid).get(worldName);
                            for (Map.Entry<UUID, Integer> contribEntry : bounty.getContributors().entrySet()) {
                                stmtContribution.setString(1, contribEntry.getKey().toString());
                                stmtContribution.setInt(2, contribEntry.getValue());
                                stmtContribution.setString(3, targetUuid.toString());
                                stmtContribution.setString(4, worldName);
                                stmtContribution.addBatch();
                            }
                        }
                    }
                    insertBountyStmt.executeBatch();
                    stmtContribution.executeBatch();
                    connection.commit();

                    bountyManager.clearAfterSave();
                }
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                bountyManager.unblockAndRunAll();
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * Lädt alle Bounties, einschließlich ihrer Beiträge aus der Datenbank.
     * <p>
     * Diese Methode überschreibt alle aktuell gespeicherten Bounties im {@link BountyManager}.
     * Die Methode ist nicht threadsicher. Sie muss entweder synchron aufgerufen werden oder
     * sicherstellen, dass während des Ladevorgangs keine gleichzeitigen Lese- oder Schreiboperationen auf Bounty-Daten erfolgen.
     */

    public void loadAllFromDatabase(Connection connection) throws SQLException {
        Map<UUID, Map<String, Bounty>> result = new ConcurrentHashMap<>();

        String sql = """
        SELECT 
            b.id AS bounty_id,
            b.target_uuid,
            b.world_name,
            c.contributor_uuid,
            c.amount
        FROM bounties b
        LEFT JOIN bounty_contributions c ON b.id = c.bounty_id
    """;

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                UUID target = UUID.fromString(rs.getString("target_uuid"));
                String world = rs.getString("world_name");
                String contribStr = rs.getString("contributor_uuid");
                int amount = rs.getInt("amount");

                result.computeIfAbsent(target, k -> new ConcurrentHashMap<>());
                Map<String, Bounty> bounties = result.get(target);

                Bounty bounty = bounties.computeIfAbsent(world, k -> new Bounty());

                if (contribStr != null) {
                    try {
                        UUID contributor = UUID.fromString(contribStr);
                        bounty.addContribution(contributor, amount);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }

        bountyManager.putAllBounties(result);
    }

}
