package io.github.gummiangler.smpcore.clan;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class ClanManager {
    private final JavaPlugin plugin;
    private final Map<String, ClanWorld> clanWorlds = new HashMap<>();
    private final File folder;
    private final Set<String> dirtyWorlds = Collections.synchronizedSet(new HashSet<>());


    public ClanManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "clans");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().severe("Konnte Clan-Datenordner nicht erstellen: " + folder.getAbsolutePath());
        }
    }

    public void loadAll() {
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            plugin.getLogger().warning("Konnte Clan-Dateien im Ordner nicht lesen: " + folder.getAbsolutePath());
            return;
        }
        for (File file : files) {
            String worldName = file.getName().replaceFirst("\\.yml$", "");
            FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);

            ClanWorld cw = new ClanWorld(worldName);
            ConfigurationSection clansSec = cfg.getConfigurationSection("clans");
            if (clansSec != null) {
                for (String clanName : clansSec.getKeys(false)) {
                    ConfigurationSection clanSec = clansSec.getConfigurationSection(clanName);
                    if (clanSec == null) continue;
                    String leaderStr = clanSec.getString("leader");
                    if (leaderStr == null) continue;
                    UUID leader = UUID.fromString(leaderStr);

                    Clan clan = new Clan(clanName, leader);

                    clanSec.getStringList("members").stream()
                            .map(UUID::fromString)
                            .forEach(clan::addMember);

                    cw.addClan(clan);
                }
            }

            clanWorlds.put(worldName, cw);
        }
    }

    public void saveAllAsync() {
        Map<String, Map<String, Map<String, Object>>> snapshot = prepClansForSave();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            executeSave(snapshot);
        });
    }

    public void saveAllSync() {
        Map<String, Map<String, Map<String, Object>>> snapshot = prepClansForSave();
        executeSave(snapshot);
    }

    private Map<String, Map<String, Map<String, Object>>> prepClansForSave(){
        Map<String, Map<String, Map<String, Object>>> snapshot = new HashMap<>();

        for (String worldName : dirtyWorlds) {
            ClanWorld cw = clanWorlds.get(worldName);
            if (cw == null) continue;

            Map<String, Map<String, Object>> clanData = new HashMap<>();

            for (Clan clan : cw.getClans().values()) {
                Map<String, Object> data = new HashMap<>();
                data.put("leader", clan.getLeader().toString());
                data.put("members", clan.getMembers().stream().map(UUID::toString).collect(Collectors.toList()));
                clanData.put(clan.getName(), data);
            }

            snapshot.put(worldName, clanData);
        }

        dirtyWorlds.clear();
        return snapshot;
    }

    private void executeSave(Map<String, Map<String, Map<String, Object>>> snapshot){
        for (Map.Entry<String, Map<String, Map<String, Object>>> entry : snapshot.entrySet()) {
            String worldName = entry.getKey();
            File file = new File(folder, worldName + ".yml");
            FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            cfg.set("clans", null);

            for (Map.Entry<String, Map<String, Object>> clanEntry : entry.getValue().entrySet()) {
                String path = "clans." + clanEntry.getKey();
                Map<String, Object> data = clanEntry.getValue();

                cfg.set(path + ".leader", data.get("leader"));
                cfg.set(path + ".members", data.get("members"));
            }

            try {
                cfg.save(file);
            } catch (IOException e) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE, "Fehler beim Speichern von " + worldName + ".yml", e);
            }
        }
    }

    public ClanWorld getClanWorld(String worldName) {
        return clanWorlds.computeIfAbsent(worldName, ClanWorld::new);
    }

    public void removeClanWorld(String worldName) {
        clanWorlds.remove(worldName);
    }

    public Clan getClanOfPlayer(String worldName, UUID playerUUID) {
        ClanWorld cw = getClanWorld(worldName);
        return cw.getClanByPlayer(playerUUID);
    }

    public List<Player> getOnlineMembersByClanName(String worldName, String clanName){
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return new ArrayList<>();
        Set<UUID> members = clan.getMembers();
        List<Player> players = new ArrayList<>();
        for (UUID member : members) {
            Player player = Bukkit.getPlayer(member);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    /** Spieler Clan erstellen */
    public ClanResult createClan(String worldName, String clanName, UUID leader) {
        if (clanName.length() > 5) return ClanResult.NAME_LENGTH;
        ClanWorld cw = getClanWorld(worldName);
        if (cw.hasClan(clanName)) return ClanResult.CLAN_NAME_TAKEN;
        if (cw.getClanByPlayer(leader) != null) return ClanResult.PLAYER_ALREADY_IN_CLAN;
        cw.addClan(new Clan(clanName, leader));
        dirtyWorlds.add(worldName);
        return ClanResult.SUCCESS;
    }

    /** Spieler zu Clan einladen */
    public ClanResult invitePlayerToClan(String worldName, String clanName, UUID inviter, UUID target) {
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return ClanResult.CLAN_NOT_FOUND;
        if (!inviter.equals(clan.getLeader())) return ClanResult.PLAYER_NOT_LEADER;
        if (clan.isMember(target)) return ClanResult.PLAYER_ALREADY_MEMBER;
        if (clan.isInvited(target)) return ClanResult.PLAYER_ALREADY_INVITED;
        clan.invite(target);
        return ClanResult.SUCCESS;
    }


    /** Aufnahme annehmen */
    public ClanResult joinClan(String worldName, String clanName, UUID player) {
        ClanWorld cw = getClanWorld(worldName);
        if (cw.getClanByPlayer(player) != null)
            return ClanResult.PLAYER_ALREADY_IN_CLAN;
        Clan clan = cw.getClan(clanName);
        if (clan == null) return ClanResult.CLAN_NOT_FOUND;
        if (!clan.isInvited(player))
            return ClanResult.PLAYER_NOT_INVITED;
        clan.addMember(player);
        for (Clan otherClan : cw.getClans().values()) {
            if (!otherClan.getName().equals(clanName)) {
                otherClan.revokeInvite(player);
            }
        }
        dirtyWorlds.add(worldName);
        return ClanResult.SUCCESS;
    }


    /** Clan verlassen */
    public ClanResult leaveClan(String worldName, String clanName, UUID player) {
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return ClanResult.CLAN_NOT_FOUND;
        if (!clan.isMember(player)) return ClanResult.PLAYER_NOT_IN_CLAN;
        boolean isLeader = player.equals(clan.getLeader());
        clan.removeMember(player);
        if (isLeader || clan.getMembers().isEmpty()) {
            cw.removeClan(clanName);
            return ClanResult.CLAN_DISBANDED;
        }
        dirtyWorlds.add(worldName);
        return ClanResult.SUCCESS;
    }


    /** Leader wechseln (nur wenn neuer Leader Mitglied ist) */
    public ClanResult transferClanLeader(String worldName, String clanName, UUID sender, UUID newLeader) {
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return ClanResult.CLAN_NOT_FOUND;
        if (!clan.getLeader().equals(sender))
            return ClanResult.PLAYER_NOT_LEADER;
        if (!clan.isMember(newLeader))
            return ClanResult.PLAYER_NOT_IN_CLAN;
        clan.setLeader(newLeader);
        dirtyWorlds.add(worldName);
        return ClanResult.SUCCESS;
    }


    /** Clan auflösen */
    public ClanResult disbandClan(String worldName, String clanName, UUID player) {
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return ClanResult.CLAN_NOT_FOUND;
        if (!player.equals(clan.getLeader())) return ClanResult.PLAYER_NOT_LEADER;
        cw.removeClan(clan.getName());
        dirtyWorlds.add(worldName);
        return ClanResult.SUCCESS;
    }

    /** Einladung zurückziehen */
    public ClanResult revokeInviteFromClan(String worldName, String clanName, UUID revoker, UUID target) {
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return ClanResult.CLAN_NOT_FOUND;
        if (!revoker.equals(clan.getLeader())) return ClanResult.PLAYER_NOT_LEADER;
        if (!clan.isInvited(target)) return ClanResult.PLAYER_NOT_INVITED;
        clan.revokeInvite(target);
        return ClanResult.SUCCESS;
    }

    /** Ablauf Einladung  */
    public void expireInviteFromClan(String worldName, String clanName, UUID target) {
        ClanWorld cw = getClanWorld(worldName);
        Clan clan = cw.getClan(clanName);
        if (clan == null) return;
        if (!clan.isInvited(target)) return;
        clan.revokeInvite(target);
    }

    public void clearAllInvites() {
        for (ClanWorld cw : clanWorlds.values()) {
            for (Clan clan : cw.getClans().values()) {
                clan.getInvites().clear();
            }
        }
    }


}
