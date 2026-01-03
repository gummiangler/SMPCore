package io.github.gummiangler.smpcore.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.bounty.BountyResult;
import io.github.gummiangler.smpcore.bounty.BountyService;
import io.github.gummiangler.smpcore.database.PlayerNameDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public class BountyCommand {

    private final BountyService bountyService;
    private final SMPCore plugin;
    private final PlayerNameDatabaseManager playerdb;

    public BountyCommand(BountyService bountyService, SMPCore plugin, PlayerNameDatabaseManager playerdb) {
        this.bountyService = bountyService;
        this.plugin = plugin;
        this.playerdb = playerdb;
    }
    public LiteralCommandNode<CommandSourceStack> bountyCommand() {
        return Commands.literal("bounty")
                .then(Commands.literal("add")
                        .then(Commands.argument("target", new ServerPlayerArgument())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(100))
                                        .executes(ctx -> {
                                            CommandSender sender = ctx.getSource().getSender();
                                            Entity executor = ctx.getSource().getExecutor();
                                            if (!(executor instanceof Player player)) {
                                                sender.sendPlainMessage("Nur Spieler können diesen Command nutzen!");
                                                return Command.SINGLE_SUCCESS;
                                            }
                                            String targetName = ctx.getArgument("target", String.class);
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            Player maybePlayer = Bukkit.getPlayer(targetName);
                                            if(maybePlayer == null) {
                                                playerdb.getUUIDAsync(targetName).thenAccept(uuid -> {
                                                    if (uuid == null) player.sendMessage(targetName + " ist nicht auf diesem SMP!");
                                                    else executeBountyAddCommand(targetName, uuid, player, amount);
                                                });
                                            } else {
                                                executeBountyAddCommand(targetName, maybePlayer.getUniqueId(), player, amount);
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))))

                .then(Commands.literal("reduce")
                        .then(Commands.argument("target", new ServerPlayerArgument())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(100))
                                        .executes(ctx -> {
                                            CommandSender sender = ctx.getSource().getSender();
                                            Entity executor = ctx.getSource().getExecutor();
                                            if (!(executor instanceof Player player)) {
                                                sender.sendPlainMessage("Nur Spieler können diesen Command nutzen!");
                                                return Command.SINGLE_SUCCESS;
                                            }
                                            String targetName = ctx.getArgument("target", String.class);
                                            Optional<UUID> optionalUUID = SMPCore.getInstance().getUUID(targetName);
                                            if (optionalUUID.isEmpty()) {
                                                player.sendMessage(targetName + " ist nicht auf diesem SMP!");
                                                return Command.SINGLE_SUCCESS;
                                            }

                                            UUID targetUUID = optionalUUID.get();

                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            BountyResult bountyResult = bountyService.reduceBounty(player, targetUUID, amount);

                                            switch (bountyResult) {
                                                case AMOUNT_TOO_LOW -> player.sendMessage("§cDas eingegebene Kopfgeld ist zu niedrig, der Mindestwert liegt bei §e100$.");
                                                case INVALID_AMOUNT -> player.sendMessage("§cDu kannst Kopfgeld nur in 100er Schritten setzen.");
                                                case SELF_TARGET -> player.sendMessage("§cDu kannst dein eigenes Kopfgeld nicht reduzieren.");
                                                case NO_BOUNTY -> player.sendMessage("§cAuf §e" + targetName + " §cwurde kein Kopfgeld ausgesetzt. Erstelle eines mit §e/bounty add <player> <amount>");
                                                case AMOUNT_TOO_HIGH -> player.sendMessage("§cDein aktueller Beitrag zum Kopfgeld auf §e" + targetName + " §cbeträgt §e" + bountyService.getContribution(WorldUtils.getBaseWorldName(player.getWorld().getName()), targetUUID, player.getUniqueId()) + "$§c. Du kannst nicht mehr von diesem Beitrag reduzieren.");
                                                case ECONOMY_ERROR -> player.sendMessage("§cEin unerwarteter Fehler mit dem Economy-System ist aufgetreten. Wende dich an einen Admin");
                                                case SUCCESS -> player.sendMessage("§aDu hast erfolgreich deinen Beitrag um §e" + amount + "$ §afür §e" + targetName + " §areduziert. Insgesamt wurde nun ein Kopfgeld von §e" + bountyService.getTotal(targetUUID, WorldUtils.getBaseWorldName(player.getWorld().getName())) + "$ §aauf ihn gesetzt.");
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))))

                .build();
    }

    private void executeBountyAddCommand(String targetName, UUID targetUUID, Player player, Integer amount){
            BountyResult bountyResult = bountyService.addBounty(player, targetUUID, amount);
            switch (bountyResult) {
                case AMOUNT_TOO_LOW -> player.sendMessage("§cDas eingegebene Kopfgeld ist zu niedrig, der Mindestwert liegt bei §e100$.");
                case INVALID_AMOUNT -> player.sendMessage("§cDu kannst Kopfgeld nur in 100er Schritten setzen.");
                case SELF_TARGET -> player.sendMessage("§cDu kannst kein Kopfgeld auf dich selbst aussetzen.");
                case INSUFFICIENT_FUNDS -> player.sendMessage("§cDu hast nicht genug Geld um ein Kopfgeld von §e" + amount + "$ §czu setzen.");
                case ECONOMY_ERROR -> player.sendMessage("§cEin unerwarteter Fehler mit dem Economy-System ist aufgetreten. Wende dich an einen Admin");
                case SUCCESS -> player.sendMessage("§aDu hast erfolgreich ein Kopfgeld von §e" + amount + "$ §afür §e" + targetName + " §ahinzugefügt. Insgesamt wurde nun ein Kopfgeld von §e" + bountyService.getTotal(targetUUID, WorldUtils.getBaseWorldName(player.getWorld().getName())) + "$ §aauf ihn gesetzt.");
            }
    }
}


