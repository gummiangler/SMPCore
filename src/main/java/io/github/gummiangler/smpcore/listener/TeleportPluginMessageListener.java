package io.github.gummiangler.smpcore.listener;

import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;
import org.mvplugins.multiverse.core.MultiverseCoreApi;
import org.mvplugins.multiverse.core.teleportation.TeleportFailureReason;
import org.mvplugins.multiverse.core.utils.result.AsyncAttemptsAggregate;
import org.mvplugins.multiverse.core.world.LoadedMultiverseWorld;
import org.mvplugins.multiverse.core.world.MultiverseWorld;
import org.mvplugins.multiverse.external.vavr.control.Option;

import java.io.ByteArrayInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.IOException;

public class TeleportPluginMessageListener implements PluginMessageListener {
    private final SMPCore plugin;

    public TeleportPluginMessageListener(SMPCore plugin) {
        this.plugin = plugin;
    }´

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] message) {
            try {
                DataInput input = new DataInputStream(new ByteArrayInputStream(message));
                String targetWorldName = WorldUtils.getBaseWorldName(input.readUTF());
                handleTeleportMessage(player, targetWorldName);
            } catch (IOException e) {
                plugin.getLogger().severe("Fehler bei Plugin-Nachricht: " + e.getMessage());
            }
    }

    private void handleTeleportMessage(Player player, String targetWorldName) {
        if (targetWorldName.equals(WorldUtils.getBaseWorldName(player.getWorld().getName()))) {
            player.sendMessage(Component.text("Zum SMP teleportiert!"));
            return;
        }
        Option<LoadedMultiverseWorld> maybeWorld = MultiverseCoreApi.get()
                .getWorldManager()
                .getLoadedWorld(targetWorldName);
        if (maybeWorld.isEmpty()) {
            player.sendMessage(Component.text("Teleport zum SMP fehlgeschlagen! Möglicherweise befindest du dich auf einem anderen SMP als gewollt, wende dich an einen Admin."));
            plugin.getLogger().severe("Zielwelt nicht geladen! Multiverse Fehler aufgetreten!");
            return;
        }
        LoadedMultiverseWorld world = maybeWorld.get();
        teleportPlayerToWorld(player, world).onSuccess(result -> {
            player.sendMessage(Component.text("Zum SMP teleportiert!"));
        }).onFailure(result -> {
            plugin.getLogger().severe(result.toString());
            player.sendMessage(Component.text("Teleport zum SMP fehlgeschlagen! Möglicherweise befindest du dich auf einem anderen SMP als gewollt, wende dich an einen Admin."));
        });
    }

    public static AsyncAttemptsAggregate<Void, TeleportFailureReason> teleportPlayerToWorld(Player player, MultiverseWorld world) {
        Location spawnLocation = world.getSpawnLocation();
        return MultiverseCoreApi.get()
                .getSafetyTeleporter()
                .to(spawnLocation)
                .checkSafety(false)
                .teleportSingle(player);
    }

}
