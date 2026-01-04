package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.bounty.BountyManager;
import io.github.gummiangler.smpcore.database.BountyDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class BountyListener implements Listener {
    private final BountyManager manager;
    private final BountyDatabaseManager db;

    public BountyListener(BountyManager manager, BountyDatabaseManager db) {
        this.manager = manager;
        this.db = db;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String world = WorldUtils.getBaseWorldName(event.getPlayer().getWorld().getName());
        db.loadBountyAsync(event.getPlayer().getUniqueId(), world).thenAccept(b -> {
            if (b != null) manager.cacheBounty(event.getPlayer().getUniqueId(), world, b);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        String world = WorldUtils.getBaseWorldName(event.getPlayer().getWorld().getName());
        var bounty = manager.getBounty(event.getPlayer().getUniqueId(), world);
        if (bounty != null) {
            db.saveBountyAsync(event.getPlayer().getUniqueId(), world, bounty);
            manager.uncacheBounty(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        String oldBase = WorldUtils.getBaseWorldName(event.getFrom().getName());
        String newBase = WorldUtils.getBaseWorldName(player.getWorld().getName());

        if (oldBase.equals(newBase)) return;

        var oldBounty = manager.getBounty(uuid, oldBase);
        if (oldBounty != null) {
            db.saveBountyAsync(uuid, oldBase, oldBounty);
            manager.removeWorldCache(uuid, oldBase);
        }

        db.loadBountyAsync(uuid, newBase).thenAccept(b -> {
            if (b != null) {
                manager.cacheBounty(uuid, newBase, b);
            }
        });
    }
}