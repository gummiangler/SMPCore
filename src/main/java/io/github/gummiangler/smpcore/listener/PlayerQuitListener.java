package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.database.HomeDatabaseManager;
import io.github.gummiangler.smpcore.stats.TimerManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerQuitListener implements Listener {
    private final HomeDatabaseManager hdb;

    public PlayerQuitListener(HomeDatabaseManager hdb) {
        this.hdb = hdb;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        String worldName =  player.getWorld().getName();
        TimerManager.stopTimer(event.getPlayer());

        hdb.deletePlayerHomeCache(uuid, WorldUtils.getBaseWorldName(worldName));
    }

}
