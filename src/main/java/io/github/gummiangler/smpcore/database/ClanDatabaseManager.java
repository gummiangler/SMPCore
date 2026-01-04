package io.github.gummiangler.smpcore.database;

import com.zaxxer.hikari.HikariDataSource;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.clan.Clan;
import io.github.gummiangler.smpcore.clan.ClanResult;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class ClanDatabaseManager {
    private final SMPCore plugin;
    private final HikariDataSource dataSource;

    private final Map<String, Map<String, ClanData>> clanCache = new ConcurrentHashMap<>();
    private final Map<UUID, CachedPlayerClan> playerClanCache = new ConcurrentHashMap<>();

    public ClanDatabaseManager(SMPCore plugin, HikariDataSource dataSource) {
        this.plugin = plugin;
        this.dataSource = dataSource;
    }

    /**
     * Reines Daten-Objekt (DTO) für Thread-Safety
     */
    public record ClanData(String name, UUID leader, Set<UUID> members, Set<UUID> invites) {

        public static ClanData fromClan(Clan clan) {
            return new ClanData(
                    clan.getName(),
                    clan.getLeader(),
                    Set.copyOf(clan.getMembers()),
                    Set.copyOf(clan.getInvites())
            );
        }

        public Clan toClan() {
            Clan clan = new Clan(name, leader);
            members.forEach(uuid -> {
                if (!uuid.equals(leader)) {
                    clan.addMember(uuid);
                }
            });
            invites.forEach(clan::invite);
            return clan;
        }
    }

    /**
     * Cache-Eintrag für Spieler -> Clan Mapping
     */
    private record CachedPlayerClan(String worldKey, String clanName) {}

    public void executeClanSave(String worldKey, ClanData clanData) throws SQLException {
        Connection conn = dataSource.getConnection();
        try {
            conn.setAutoCommit(false);

            String clanSql = """
                    INSERT INTO clans (world, name, leader)
                    VALUES (?, ?, UUID_TO_BIN(?))
                    ON DUPLICATE KEY UPDATE leader = VALUES(leader);
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(clanSql)) {
                stmt.setString(1, worldKey);
                stmt.setString(2, clanData.name());
                stmt.setString(3, clanData.leader().toString());
                stmt.executeUpdate();
            }

            String deleteMembersSql = "DELETE FROM clan_members WHERE world = ? AND clan_name = ?";
            try (PreparedStatement stmt = conn.prepareStatement(deleteMembersSql)) {
                stmt.setString(1, worldKey);
                stmt.setString(2, clanData.name());
                stmt.executeUpdate();
            }

            if (!clanData.members().isEmpty()) {
                String membersSql = "INSERT INTO clan_members (world, clan_name, member_uuid) VALUES (?, ?, UUID_TO_BIN(?))";
                try (PreparedStatement stmt = conn.prepareStatement(membersSql)) {
                    for (UUID member : clanData.members()) {
                        stmt.setString(1, worldKey);
                        stmt.setString(2, clanData.name());
                        stmt.setString(3, member.toString());
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
            }

            String deleteInvitesSql = "DELETE FROM clan_invites WHERE world = ? AND clan_name = ?";
            try (PreparedStatement stmt = conn.prepareStatement(deleteInvitesSql)) {
                stmt.setString(1, worldKey);
                stmt.setString(2, clanData.name());
                stmt.executeUpdate();
            }

            if (!clanData.invites().isEmpty()) {
                String invitesSql = "INSERT INTO clan_invites (world, clan_name, invited_uuid) VALUES (?, ?, UUID_TO_BIN(?))";
                try (PreparedStatement stmt = conn.prepareStatement(invitesSql)) {
                    for (UUID invite : clanData.invites()) {
                        stmt.setString(1, worldKey);
                        stmt.setString(2, clanData.name());
                        stmt.setString(3, invite.toString());
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
            }

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
            conn.close();
        }
    }

    public ClanData executeClanQuery(String worldKey, String clanName) throws SQLException {
        String clanSql = "SELECT leader FROM clans WHERE world = ? AND name = ?";
        UUID leader = null;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(clanSql)) {
            stmt.setString(1, worldKey);
            stmt.setString(2, clanName);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    leader = UUID.fromString(rs.getString("leader"));
                } else {
                    return null;
                }
            }
        }

        Set<UUID> members = new HashSet<>();
        String membersSql = "SELECT BIN_TO_UUID(member_uuid) as uuid FROM clan_members WHERE world = ? AND clan_name = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(membersSql)) {
            stmt.setString(1, worldKey);
            stmt.setString(2, clanName);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    members.add(UUID.fromString(rs.getString("uuid")));
                }
            }
        }

        Set<UUID> invites = new HashSet<>();
        String invitesSql = "SELECT BIN_TO_UUID(invited_uuid) as uuid FROM clan_invites WHERE world = ? AND clan_name = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(invitesSql)) {
            stmt.setString(1, worldKey);
            stmt.setString(2, clanName);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    invites.add(UUID.fromString(rs.getString("uuid")));
                }
            }
        }

        return new ClanData(clanName, leader, members, invites);
    }

    public String executePlayerClanQuery(String worldKey, UUID playerUUID) throws SQLException {
        String sql = """
                SELECT c.name
                FROM clans c
                INNER JOIN clan_members cm ON c.world = cm.world AND c.name = cm.clan_name
                WHERE c.world = ? AND cm.member_uuid = UUID_TO_BIN(?)
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, worldKey);
            stmt.setString(2, playerUUID.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("name");
                }
            }
        }
        return null;
    }

    public void executeClanDelete(String worldKey, String clanName) throws SQLException {
        String sql = "DELETE FROM clans WHERE world = ? AND name = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, worldKey);
            stmt.setString(2, clanName);
            stmt.executeUpdate();
        }
    }

    public boolean executeClanNameExists(String worldKey, String clanName) throws SQLException {
        String sql = "SELECT 1 FROM clans WHERE world = ? AND name = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, worldKey);
            stmt.setString(2, clanName);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public ClanData getCachedClanData(String worldKey, String clanName) {
        Map<String, ClanData> worldClans = clanCache.get(worldKey);
        return (worldClans != null) ? worldClans.get(clanName) : null;
    }

    public void cacheClan(String worldKey, ClanData data) {
        clanCache.computeIfAbsent(worldKey, k -> new ConcurrentHashMap<>())
                .put(data.name(), data);
    }

    public void registerOnlinePlayer(UUID playerUUID, String worldKey, String clanName) {
        playerClanCache.put(playerUUID, new CachedPlayerClan(worldKey, clanName));
    }


    public void uncacheClan(String worldKey, String clanName) {
        Map<String, ClanData> worldClans = clanCache.get(worldKey);
        if (worldClans == null) return;

        ClanData removed = worldClans.remove(clanName);
        if (removed != null) {

            playerClanCache.entrySet().removeIf(entry ->
                    entry.getValue().clanName().equals(clanName) &&
                            entry.getValue().worldKey().equals(worldKey)
            );
        }
    }

    public void uncachePlayerClan(UUID playerUUID) {
        CachedPlayerClan cached = playerClanCache.remove(playerUUID);

        if (cached != null) {
            ClanData clanData = getCachedClanData(cached.worldKey(), cached.clanName());
            if (clanData != null) {
                boolean stillSomeoneOnline = Bukkit.getOnlinePlayers().stream()
                        .anyMatch(p -> {
                            CachedPlayerClan other = playerClanCache.get(p.getUniqueId());
                            return other != null &&
                                    other.clanName().equals(cached.clanName()) &&
                                    other.worldKey().equals(cached.worldKey());
                        });

                if (!stillSomeoneOnline) {
                    uncacheClan(cached.worldKey(), cached.clanName());
                }
            }
        }
    }

    public void saveClanAsync(String worldKey, ClanData clanData) {
        cacheClan(worldKey, clanData);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                executeClanSave(worldKey, clanData);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save clan async: " + clanData.name(), e);
            }
        });
    }


    public void loadAndCachePlayerClanAsync(UUID playerUUID, String worldKey) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String clanName = executePlayerClanQuery(worldKey, playerUUID);
                if (clanName != null) {
                    ClanData existing = getCachedClanData(worldKey, clanName);
                    if (existing == null) {
                        ClanData clanData = executeClanQuery(worldKey, clanName);
                        if (clanData != null) {
                            cacheClan(worldKey, clanData);
                        }
                    }
                    registerOnlinePlayer(playerUUID, worldKey, clanName);
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to load player clan async: " + playerUUID, e);
            }
        });
    }

    public void deleteClanAsync(String worldKey, String clanName) {
        uncacheClan(worldKey, clanName);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                executeClanDelete(worldKey, clanName);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete clan async: " + clanName, e);
            }
        });
    }

    public Clan getClanOfPlayer(String worldKey, UUID playerUUID) {
        CachedPlayerClan cached = playerClanCache.get(playerUUID);
        if (cached != null && cached.worldKey().equals(worldKey)) {
            ClanData data = getCachedClanData(worldKey, cached.clanName());
            if (data != null) {
                return data.toClan();
            }
        }
        return null;
    }

    public Clan getCachedClan(String worldKey, String clanName) {
        ClanData data = getCachedClanData(worldKey, clanName);
        return (data != null) ? data.toClan() : null;
    }

    public List<Player> getOnlineMembersByClanName(String worldKey, String clanName) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return new ArrayList<>();
        return data.members().stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public ClanResult createClan(String worldKey, String clanName, UUID leader) {
        if (clanName.length() > 5) return ClanResult.NAME_LENGTH;

        CachedPlayerClan playerClan = playerClanCache.get(leader);
        if (playerClan != null && playerClan.worldKey().equals(worldKey)) {
            return ClanResult.PLAYER_ALREADY_IN_CLAN;
        }

        try {
            if (executeClanNameExists(worldKey, clanName)) {
                return ClanResult.CLAN_NAME_TAKEN;
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to check clan name existence", e);
            return ClanResult.ERROR;
        }

        Clan clan = new Clan(clanName, leader);
        ClanData data = ClanData.fromClan(clan);
        saveClanAsync(worldKey, data);
        registerOnlinePlayer(leader, worldKey, clanName);
        return ClanResult.SUCCESS;
    }

    public ClanResult invitePlayerToClan(String worldKey, String clanName, UUID inviter, UUID target) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return ClanResult.CLAN_NOT_FOUND;
        if (!inviter.equals(data.leader())) return ClanResult.PLAYER_NOT_LEADER;
        if (data.members().contains(target)) return ClanResult.PLAYER_ALREADY_MEMBER;
        if (data.invites().contains(target)) return ClanResult.PLAYER_ALREADY_INVITED;

        Clan clan = data.toClan();
        clan.invite(target);
        saveClanAsync(worldKey, ClanData.fromClan(clan));
        return ClanResult.SUCCESS;
    }

    public ClanResult joinClan(String worldKey, String clanName, UUID player) {
        CachedPlayerClan playerClan = playerClanCache.get(player);
        if (playerClan != null && playerClan.worldKey().equals(worldKey)) {
            return ClanResult.PLAYER_ALREADY_IN_CLAN;
        }

        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return ClanResult.CLAN_NOT_FOUND;
        if (!data.invites().contains(player)) return ClanResult.PLAYER_NOT_INVITED;

        Clan clan = data.toClan();
        clan.addMember(player);
        saveClanAsync(worldKey, ClanData.fromClan(clan));
        registerOnlinePlayer(player, worldKey, clanName);
        return ClanResult.SUCCESS;
    }


    public ClanResult leaveClan(String worldKey, String clanName, UUID player) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return ClanResult.CLAN_NOT_FOUND;
        if (!data.members().contains(player)) return ClanResult.PLAYER_NOT_IN_CLAN;

        boolean isLeader = player.equals(data.leader());
        Clan clan = data.toClan();
        clan.removeMember(player);

        playerClanCache.remove(player);

        if (isLeader || clan.getMembers().isEmpty()) {
            deleteClanAsync(worldKey, clanName);
            return ClanResult.CLAN_DISBANDED;
        }

        saveClanAsync(worldKey, ClanData.fromClan(clan));

        checkAndUncacheEmptyClan(worldKey, clanName);

        return ClanResult.SUCCESS;
    }

    /**
     * Hilfsmethode: Prüft ob noch jemand aus dem Clan online ist,
     * ansonsten wird der Clan aus dem RAM entladen.
     */
    private void checkAndUncacheEmptyClan(String worldKey, String clanName) {
        boolean anyoneLeft = playerClanCache.values().stream()
                .anyMatch(cached -> cached.worldKey().equals(worldKey) && cached.clanName().equals(clanName));

        if (!anyoneLeft) {
            uncacheClan(worldKey, clanName);
        }
    }

    public ClanResult transferClanLeader(String worldKey, String clanName, UUID sender, UUID newLeader) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return ClanResult.CLAN_NOT_FOUND;
        if (!data.leader().equals(sender)) return ClanResult.PLAYER_NOT_LEADER;
        if (!data.members().contains(newLeader)) return ClanResult.TARGET_NOT_IN_CLAN;

        Clan clan = data.toClan();
        clan.setLeader(newLeader);
        saveClanAsync(worldKey, ClanData.fromClan(clan));
        return ClanResult.SUCCESS;
    }

    public ClanResult disbandClan(String worldKey, String clanName, UUID player) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return ClanResult.CLAN_NOT_FOUND;
        if (!player.equals(data.leader())) return ClanResult.PLAYER_NOT_LEADER;

        deleteClanAsync(worldKey, clanName);
        return ClanResult.SUCCESS;
    }

    public ClanResult revokeInviteFromClan(String worldKey, String clanName, UUID revoker, UUID target) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return ClanResult.CLAN_NOT_FOUND;
        if (!revoker.equals(data.leader())) return ClanResult.PLAYER_NOT_LEADER;
        if (!data.invites().contains(target)) return ClanResult.PLAYER_NOT_INVITED;

        Clan clan = data.toClan();
        clan.revokeInvite(target);
        saveClanAsync(worldKey, ClanData.fromClan(clan));
        return ClanResult.SUCCESS;
    }

    public void expireInviteFromClan(String worldKey, String clanName, UUID target) {
        ClanData data = getCachedClanData(worldKey, clanName);
        if (data == null) return;
        if (!data.invites().contains(target)) return;

        Clan clan = data.toClan();
        clan.revokeInvite(target);
        saveClanAsync(worldKey, ClanData.fromClan(clan));
    }
}