package io.github.gummiangler.smpcore.essentials;

import io.github.gummiangler.smpcore.stats.TimerManager;
import net.ess3.api.events.AfkStatusChangeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class EssentialsAfkHandler implements Listener {

    @EventHandler
    public void onAfkStatusChange(AfkStatusChangeEvent event) {
        if (event.getCause() == AfkStatusChangeEvent.Cause.JOIN || event.getCause() == AfkStatusChangeEvent.Cause.QUIT) {
            return;
        }
        if (event.getValue()){
            TimerManager.stopTimer(event.getAffected().getBase());
        } else {
            TimerManager.startTimer(event.getAffected().getBase());
        }
    }
}
