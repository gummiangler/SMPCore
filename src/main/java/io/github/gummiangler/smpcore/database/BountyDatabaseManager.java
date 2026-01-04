package io.github.gummiangler.smpcore.database;

import com.zaxxer.hikari.HikariDataSource;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.bounty.Bounty;
import org.bukkit.Bukkit;

import java.sql.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class BountyDatabaseManager {
    private final SMPCore plugin;
    private final HikariDataSource dataSource;

    public BountyDatabaseManager(SMPCore plugin, HikariDataSource dataSource) {
        this.plugin = plugin;
        this.dataSource = dataSource;
    }

    public CompletableFuture<Bounty> loadBountyAsync(UUID target, String worldName) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = """
                SELECT BIN_TO_UUID(c.contributor_uuid) as contrib_uuid, c.amount 
                FROM bounties b 
                JOIN bounty_contributions c ON b.id = c.bounty_id 
                WHERE b.target_uuid = UUID_TO_BIN(?) AND b.world_name = ?
                """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, target.toString());
                ps.setString(2, worldName);
                ResultSet rs = ps.executeQuery();

                Bounty bounty = new Bounty();
                boolean hasData = false;
                while (rs.next()) {
                    hasData = true;
                    bounty.addContribution(UUID.fromString(rs.getString("contrib_uuid")), rs.getInt("amount"));
                }
                return hasData ? bounty : null;
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not load bounty", e);
                return null;
            }
        });
    }

    public void saveBountyAsync(UUID target, String worldName, Bounty bounty) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    String insBounty = "INSERT IGNORE INTO bounties (target_uuid, world_name) VALUES (UUID_TO_BIN(?), ?)";
                    try (PreparedStatement ps = conn.prepareStatement(insBounty)) {
                        ps.setString(1, target.toString());
                        ps.setString(2, worldName);
                        ps.executeUpdate();
                    }

                    String delContrib = "DELETE FROM bounty_contributions WHERE bounty_id = (SELECT id FROM bounties WHERE target_uuid = UUID_TO_BIN(?) AND world_name = ?)";
                    try (PreparedStatement ps = conn.prepareStatement(delContrib)) {
                        ps.setString(1, target.toString());
                        ps.setString(2, worldName);
                        ps.executeUpdate();
                    }

                    if (!bounty.isEmpty()) {
                        String insContrib = "INSERT INTO bounty_contributions (bounty_id, contributor_uuid, amount) " +
                                "SELECT id, UUID_TO_BIN(?), ? FROM bounties WHERE target_uuid = UUID_TO_BIN(?) AND world_name = ?";
                        try (PreparedStatement ps = conn.prepareStatement(insContrib)) {
                            for (var entry : bounty.getContributors().entrySet()) {
                                ps.setString(1, entry.getKey().toString());
                                ps.setInt(2, entry.getValue());
                                ps.setString(3, target.toString());
                                ps.setString(4, worldName);
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                    } else {
                        String delBounty = "DELETE FROM bounties WHERE target_uuid = UUID_TO_BIN(?) AND world_name = ?";
                        try (PreparedStatement ps = conn.prepareStatement(delBounty)) {
                            ps.setString(1, target.toString());
                            ps.setString(2, worldName);
                            ps.executeUpdate();
                        }
                    }
                    conn.commit();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save bounty async", e);
            }
        });
    }

    public CompletableFuture<Integer> getOfflineTotalAsync(UUID target, String worldName) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = """
            SELECT SUM(amount) FROM bounty_contributions c
            JOIN bounties b ON c.bounty_id = b.id
            WHERE b.target_uuid = UUID_TO_BIN(?) AND b.world_name = ?
            """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, target.toString());
                ps.setString(2, worldName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not fetch total for " + target, e);
            }
            return 0;
        });
    }
}