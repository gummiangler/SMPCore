package io.github.gummiangler.smpcore.essentials;

import com.earth2me.essentials.CommandSource;
import com.earth2me.essentials.User;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.teleport.WarmupTeleport;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import net.ess3.api.IUser;
import net.ess3.api.events.TPARequestEvent;
import net.essentialsx.api.v2.events.TeleportRequestResponseEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class EssentialsTpaHandler implements Listener {
    private final SMPCore plugin;

    public EssentialsTpaHandler(SMPCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onTPARequest(TPARequestEvent event) {
        CommandSource requesterSource = event.getRequester();
        Player requesterPlayer = requesterSource.getPlayer();
        if (requesterPlayer == null) {
            return;
        }
        IUser targetUser = event.getTarget();
        Player targetPlayer = targetUser.getBase();
        if (targetPlayer == null) {
            return;
        }
        String requesterWorld = WorldUtils.getBaseWorldName(requesterPlayer.getWorld().getName());
        String targetWorld = WorldUtils.getBaseWorldName(targetPlayer.getWorld().getName());
        if (!requesterWorld.equals(targetWorld)) {
            event.setCancelled(true);
            requesterPlayer.sendMessage("§e" + targetPlayer.getName() + " §cbefindet sich nicht auf diesem SMP.");
        }
    }

    @EventHandler
    public void onTeleportRequestResponse(TeleportRequestResponseEvent event) {
        IUser iAccepter = event.getRequestee();
        IUser iRequester = event.getRequester();
        Player accepter = iAccepter.getBase();
        Player requester = iRequester.getBase();

        String accepterWorld = WorldUtils.getBaseWorldName(accepter.getWorld().getName());
        String requesterWorld = WorldUtils.getBaseWorldName(requester.getWorld().getName());
        if (event.isAccept()) {
            if (!accepterWorld.equals(requesterWorld)) {
                event.setCancelled(true);
                accepter.sendMessage("§cDu kannst diesen Teleport nicht akzeptieren, da ihr nicht mehr auf dem gleichen SMP seid!");
                safelyRemoveTpaRequest(iAccepter, iRequester.getName());
                return;
            }
            event.setCancelled(true);
            WarmupTeleport teleport = new WarmupTeleport(requester, accepter.getLocation(), 5, plugin);
            teleport.start();
            requester.sendMessage("§aTeleport wird gestartet...");
            accepter.sendMessage("§aTeleport-Anfrage akzeptiert, Teleport startet in wenigen Sekunden...");
            safelyRemoveTpaRequest(iAccepter, iRequester.getName());

        } else if (event.isDeny()) {
            if (!accepterWorld.equals(requesterWorld)) {
                event.setCancelled(true);
                safelyRemoveTpaRequest(iAccepter, iRequester.getName());
                accepter.sendMessage("§cDu kannst diesen Teleport nicht ablehnen, da ihr nicht auf dem gleichen SMP seid.");
            }
        }
    }

    public static void safelyRemoveTpaRequest(IUser user, String requesterName) {
        if (user instanceof User u) {
            u.removeTpaRequest(requesterName);
        }
    }
}