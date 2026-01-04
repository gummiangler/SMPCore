package io.github.gummiangler.smpcore.essentials;

import io.github.gummiangler.smpcore.stats.StatsManager;
import net.ess3.api.events.AfkStatusChangeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.UUID;

public class EssentialsAfkHandler implements Listener {

    private final StatsManager statsManager;

    public EssentialsAfkHandler(StatsManager statsManager) {
        this.statsManager = statsManager;
    }

    @EventHandler
    public void onAfkStatusChange(AfkStatusChangeEvent event) {
        if (event.getCause() == AfkStatusChangeEvent.Cause.JOIN || event.getCause() == AfkStatusChangeEvent.Cause.QUIT) {
            return;
        }

        UUID uuid = event.getAffected().getBase().getUniqueId();

        boolean isAfk = event.getValue();

        statsManager.setPlayerAFK(uuid, isAfk);
    }
}