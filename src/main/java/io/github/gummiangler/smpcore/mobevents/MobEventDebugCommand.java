package io.github.gummiangler.smpcore.mobevents;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.gummiangler.smpcore.SMPCore;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class MobEventDebugCommand {
    private final SMPCore plugin;

    public MobEventDebugCommand(SMPCore plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> debugMobSpawnCommand() {
        return Commands.literal("debugmobspawn")
                .executes(ctx -> {
                    CommandSender sender = ctx.getSource().getSender();
                    Entity executor = ctx.getSource().getExecutor();
                    if (!(executor instanceof Player player)) {
                        sender.sendPlainMessage("Nur Spieler können diesen Debug Command ausführen!");
                        return Command.SINGLE_SUCCESS;
                    }
                    Location location = new SpawnLocationFinder().getSpawnLocation(player.getLocation());
                    new MobSpawner(plugin).spawnMobWave(location);
                    player.sendMessage("§cEVENT! §aEine Mob-Army ist gespawnt, sei schnell, durch das Killen des zeitlich limitierten Bosses kannst du seltenen Loot bekommen. Schau bei folgenden Koordinaten: §ex=" + location.getX() + ", y=" + location.getY() + ", z=" + location.getZ());
                    return Command.SINGLE_SUCCESS;

                })
                .build();
    }
}