package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.database.ClanDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class ClanListener implements Listener {
    private final ClanDatabaseManager cdb;

    public ClanListener(ClanDatabaseManager cdb) {
        this.cdb = cdb;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
        cdb.loadAndCachePlayerClanAsync(player.getUniqueId(), worldKey);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cdb.uncachePlayerClan(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        String oldBase = WorldUtils.getBaseWorldName(event.getFrom().getName());
        String newBase = WorldUtils.getBaseWorldName(player.getWorld().getName());

        if (oldBase.equals(newBase)) return;

        cdb.uncachePlayerClan(uuid);
        cdb.loadAndCachePlayerClanAsync(uuid, newBase);
    }
}