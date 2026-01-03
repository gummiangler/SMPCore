package io.github.gummiangler.smpcore.teleport;

import io.github.gummiangler.smpcore.SMPCore;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WarmupTeleport {
    private static final Map<UUID, WarmupTeleport> activeTeleports = new HashMap<>();


    private final Player player;
    private final Location target;
    private final Location startLocation;
    private final double startHealth;
    private final int warmupSeconds;
    private int secondsLeft;
    private final SMPCore plugin;

    public WarmupTeleport(Player player, Location target, int warmupSeconds, SMPCore plugin) {
        this.player = player;
        this.target = target;
        this.startLocation = player.getLocation();
        this.startHealth = player.getHealth();
        this.warmupSeconds = warmupSeconds;
        this.secondsLeft = warmupSeconds;
        this.plugin = plugin;
    }

    public void start() {
        UUID uuid = player.getUniqueId();
        if (activeTeleports.containsKey(uuid)) {
            player.sendMessage(Component.text("§cDu teleportierst dich bereits!"));
            return;
        }
        activeTeleports.put(uuid, this);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    activeTeleports.remove(uuid);
                    cancel();
                    return;
                }

                if (player.isDead()) {
                    activeTeleports.remove(uuid);
                    cancel();
                    return;
                }
                if (hasMoved()) {
                    player.sendActionBar(Component.text("§cTeleport abgebrochen: Du hast dich bewegt!"));
                    activeTeleports.remove(uuid);
                    cancel();
                    return;
                }

                if (hasTakenDamage()) {
                    player.sendActionBar(Component.text("§cTeleport abgebrochen: Du hast Schaden genommen!"));
                    activeTeleports.remove(uuid);
                    cancel();
                    return;
                }

                if (secondsLeft <= 0) {
                    player.teleport(target);
                    player.sendActionBar(Component.text("§aTeleportiert!"));
                    activeTeleports.remove(uuid);
                    cancel();
                    return;
                }

                player.sendActionBar(Component.text("§eTeleport in §6" + secondsLeft + " §eSekunden..."));
                secondsLeft--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private boolean hasMoved() {
        Location current = player.getLocation();

        if (!current.getWorld().equals(startLocation.getWorld())) {
            return true;
        }

        return current.distance(startLocation) > 0.1;
    }


    private boolean hasTakenDamage() {
        return player.getHealth() + 0.1 < startHealth;
    }

}
