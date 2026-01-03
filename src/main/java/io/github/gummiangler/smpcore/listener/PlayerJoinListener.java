package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.database.HomeDatabaseManager;
import io.github.gummiangler.smpcore.database.PlayerNameDatabaseManager;
import io.github.gummiangler.smpcore.stats.TimerManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Level;

public class PlayerJoinListener implements Listener {
    SMPCore plugin;
    private final PlayerNameDatabaseManager pdb;
    private final HomeDatabaseManager hdb;

    public PlayerJoinListener(PlayerNameDatabaseManager pdb, SMPCore plugin, HomeDatabaseManager hdb) {
        this.pdb = pdb;
        this.plugin = plugin;
        this.hdb = hdb;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event){
        Player player = event.getPlayer();
        TimerManager.startTimer(player);
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        String worldName =  player.getWorld().getName();
        hdb.loadAndCachePlayerHomeAsync(uuid, WorldUtils.getBaseWorldName(worldName));
        try {
            pdb.executePlayerSave(uuid, name);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save player to database on join", e);
        }
    }
}
