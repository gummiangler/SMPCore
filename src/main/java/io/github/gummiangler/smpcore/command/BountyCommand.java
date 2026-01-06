package io.github.gummiangler.smpcore.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.gummiangler.smpcore.bounty.BountyResult;
import io.github.gummiangler.smpcore.bounty.BountyService;
import io.github.gummiangler.smpcore.database.PlayerNameDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;



import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class BountyCommand {
    private final BountyService bountyService;
    private final PlayerNameDatabaseManager playerdb;

    public BountyCommand(BountyService bountyService, PlayerNameDatabaseManager playerdb) {
        this.bountyService = bountyService;
        this.playerdb = playerdb;
    }

    public LiteralCommandNode<CommandSourceStack> bountyCommand() {
        return Commands.literal("bounty")
                .then(Commands.literal("add")
                        .then(Commands.argument("target", new ServerPlayerArgument())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(100))
                                        .executes(ctx -> {
                                            Player player = (Player) ctx.getSource().getExecutor();
                                            String targetName = ctx.getArgument("target", String.class);
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            Player onlineTarget = Bukkit.getPlayer(targetName);
                                            if (onlineTarget != null) {
                                                handleResult(player, targetName, onlineTarget.getUniqueId(), amount, false);
                                            } else {
                                                playerdb.getUUIDAsync(targetName).thenAccept(uuid -> {
                                                    if (uuid == null) player.sendMessage("§cSpieler nicht gefunden!");
                                                    else handleResult(player, targetName, uuid, amount, false);
                                                });
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))))
                .then(Commands.literal("reduce")
                        .then(Commands.argument("target", new ServerPlayerArgument())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(100))
                                        .executes(ctx -> {
                                            Player player = (Player) ctx.getSource().getExecutor();
                                            String targetName = ctx.getArgument("target", String.class);
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            Player onlineTarget = Bukkit.getPlayer(targetName);
                                            if (onlineTarget != null) {
                                                handleResult(player, targetName, onlineTarget.getUniqueId(), amount, true);
                                            } else {
                                                playerdb.getUUIDAsync(targetName).thenAccept(uuid -> {
                                                    if (uuid == null) player.sendMessage("§cSpieler nicht gefunden!");
                                                    else handleResult(player, targetName, uuid, amount, true);
                                                });
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))))
                .build();
    }

    private void handleResult(Player player, String targetName, UUID targetUUID, int amount, boolean isReduce) {
        //Hier wäre eine Unterschiedung zwischen Offline und Online Spielern noch sinnvoll, damit Online Spieler direkt aus dem Cache kriegen bei add/reduce bounty statt completable future delay

        var action = isReduce ? bountyService.reduceBounty(player, targetUUID, amount)
                : bountyService.addBounty(player, targetUUID, amount);

        action.thenCompose(result -> {
            if (result == BountyResult.SUCCESS) {
                return bountyService.getTotalAsync(targetUUID, WorldUtils.getBaseWorldName(player.getWorld().getName()))
                        .thenApply(total -> new Pair<>(result, total));
            }
            return CompletableFuture.completedFuture(new Pair<>(result, 0));
        }).thenAccept(pair -> {
            BountyResult result = pair.first();
            int total = pair.second();

            switch (result) {
                case SUCCESS -> player.sendMessage("§aErfolgreich! Neues Kopfgeld auf " + targetName + ": §e" + total + "$");
                case AMOUNT_TOO_LOW -> player.sendMessage("§cMindestens 100$!");
                case INSUFFICIENT_FUNDS -> player.sendMessage("§cZu vwenig Geld!");
                case NO_BOUNTY -> player.sendMessage("§cKein Kopfgeld vorhanden!");
                case AMOUNT_TOO_HIGH -> player.sendMessage("§cSo viel hast du nicht eingezahlt!");
                case SELF_TARGET -> player.sendMessage("§cNicht auf dich selbst!");
                default -> player.sendMessage("§cFehler aufgetreten.");
            }
        });
    }

    private record Pair<A, B>(A first, B second) {}
}