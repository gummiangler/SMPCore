package io.github.gummiangler.smpcore.stats;

import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.database.StatsDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class StatsManager implements Listener {
    private final SMPCore plugin;
    private final StatsDatabaseManager db;
    private final Map<UUID, PlayerStats> onlineCache = new ConcurrentHashMap<>();

    private List<String> cachedTopKills = new ArrayList<>();
    private List<String> cachedTopDeaths = new ArrayList<>();

    public StatsManager(SMPCore plugin, StatsDatabaseManager db) {
        this.plugin = plugin;
        this.db = db;

        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            if (!onlineCache.isEmpty()) db.saveStatsBatch(onlineCache);
        }, 1200L, 1200L);

        startLeaderboardUpdater();
    }

    private void startLeaderboardUpdater() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            this.cachedTopKills = db.fetchTopList("kills");
            this.cachedTopDeaths = db.fetchTopList("deaths");
        }, 200L, 1200L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!WorldUtils.getBaseWorldName(event.getPlayer().getWorld().getName()).equals("SMP")) return;
        handleJoin(event.getPlayer());
    }

    public void handleJoin(Player p) {
        db.loadSinglePlayerStatsAsync(p.getUniqueId(), p.getName()).thenAccept(stats -> {
            onlineCache.put(p.getUniqueId(), (stats != null) ? stats : new PlayerStats(p.getName(), 0, 0, 0));
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        if(!WorldUtils.getBaseWorldName(p.getWorld().getName()).equals("SMP")) return;
        handleQuit(p);
    }

    public void handleQuit(Player p) {
        UUID uuid = p.getUniqueId();
        PlayerStats stats = onlineCache.remove(uuid);
        if (stats != null) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> db.saveSinglePlayerStats(uuid, stats));
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player p = event.getPlayer();
        String fromWorld = WorldUtils.getBaseWorldName(event.getFrom().getName());
        String toWorld = WorldUtils.getBaseWorldName(p.getWorld().getName());
        if (fromWorld.equals(toWorld)) return;
        if (toWorld.equals("SMP")) {
            handleJoin(p);
        } else {
            handleQuit(p);
        }

    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!WorldUtils.getBaseWorldName(event.getPlayer().getWorld().getName()).equals("SMP")) return;
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();

        PlayerStats vStats = onlineCache.get(victim.getUniqueId());
        if (vStats != null) vStats.addDeath();

        if (killer != null && !killer.equals(victim)) {
            PlayerStats kStats = onlineCache.get(killer.getUniqueId());
            if (kStats != null) kStats.addKill();
        }
    }

    public void setPlayerAFK(UUID uuid, boolean afk) {
        PlayerStats stats = onlineCache.get(uuid);
        if (stats != null) {
            if (afk) stats.pauseTimer(); else stats.resumeTimer();
        }
    }

    public PlayerStats getOnlineStats(UUID uuid) {
        return onlineCache.get(uuid);
    }

    public String getTopKillAtPosition(int position) {
        return (position > 0 && position <= cachedTopKills.size()) ? cachedTopKills.get(position - 1) : "§7---";
    }

    public String getTopDeathAtPosition(int position) {
        return (position > 0 && position <= cachedTopDeaths.size()) ? cachedTopDeaths.get(position - 1) : "§7---";
    }
}