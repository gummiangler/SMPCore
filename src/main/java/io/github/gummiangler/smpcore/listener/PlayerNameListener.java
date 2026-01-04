package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.database.PlayerNameDatabaseManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerNameListener implements Listener {
    public PlayerNameDatabaseManager pdb;

    public PlayerNameListener(PlayerNameDatabaseManager pdb) {
        this.pdb = pdb;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        pdb.setPlayerAsync(player.getUniqueId(), player.getName());
    }
}
