package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.database.HomeDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class HomeListener implements Listener {
    private final HomeDatabaseManager hdb;

    public HomeListener(HomeDatabaseManager hdb) {
        this.hdb = hdb;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String world = WorldUtils.getBaseWorldName(player.getWorld().getName());
        hdb.loadAndCachePlayerHomeAsync(player.getUniqueId(), world);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hdb.uncachePlayerHome(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        String oldBase = WorldUtils.getBaseWorldName(event.getFrom().getName());
        String newBase = WorldUtils.getBaseWorldName(player.getWorld().getName());

        if (oldBase.equals(newBase)) return;

        hdb.uncachePlayerHome(uuid);
        hdb.loadAndCachePlayerHomeAsync(uuid, newBase);
    }

}
