package io.github.gummiangler.smpcore.home;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.database.HomeDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.UUID;

public class HomeCommand {
    private final HomeDatabaseManager db;

    public HomeCommand(HomeDatabaseManager db) {
        this.db = db;
    }

    public LiteralCommandNode<CommandSourceStack> teleportHomeCommand() {
        return Commands.literal("home")
                .requires(sender -> sender.getSender().hasPermission("smp.home"))
                .executes(ctx -> {
                    CommandSender sender = ctx.getSource().getSender();
                    Entity executor = ctx.getSource().getExecutor();
                    if (!(executor instanceof Player player)) {
                        sender.sendPlainMessage("Only players can teleport home!");
                        return Command.SINGLE_SUCCESS;
                    }
                    db.teleportHome(player);
                    return Command.SINGLE_SUCCESS;
                }).build();
    }

    public LiteralCommandNode<CommandSourceStack> setHomeCommand() {
        return Commands.literal("sethome")
                .requires(sender -> sender.getSender().hasPermission("smp.home"))
                .executes(ctx -> {
                    CommandSender sender = ctx.getSource().getSender();
                    Entity executor = ctx.getSource().getExecutor();
                    if (!(executor instanceof Player player)) {
                        sender.sendPlainMessage("Only players can set a home!");
                        return Command.SINGLE_SUCCESS;
                    }
                    db.setPlayerHomeAsync(player.getUniqueId(), WorldUtils.getBaseWorldName(player.getWorld().getName()), player.getLocation());
                    player.sendMessage(Component.text("§aHome gesetzt!"));
                    return Command.SINGLE_SUCCESS;
                }).build();
    }

}
