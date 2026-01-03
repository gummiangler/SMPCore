package io.github.gummiangler.smpcore.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.gummiangler.smpcore.economy.VaultManager;
import io.github.gummiangler.smpcore.economy.VaultResult;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class PayCommand {

    private final VaultManager vaultManager;

    public PayCommand(VaultManager vaultManager) {
        this.vaultManager = vaultManager;
    }

    public LiteralCommandNode<CommandSourceStack> payCommand() {
        return Commands.literal("pay")
                .then(Commands.argument("target", new SameWorldPlayerArgument())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01d))
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    Entity executor = ctx.getSource().getExecutor();
                                    if (!(executor instanceof Player player)) {
                                        sender.sendPlainMessage("Nur Spieler können diesen Command nutzen!");
                                        return Command.SINGLE_SUCCESS;
                                    }
                                    double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                    final Player target = ctx.getArgument("target", Player.class);

                                    VaultResult withdrawResult = vaultManager.withdraw(player, amount);

                                    if (withdrawResult == VaultResult.INSUFFICIENT_FUNDS) {
                                        player.sendPlainMessage("§cDu hast nicht genug Geld.");
                                        return Command.SINGLE_SUCCESS;
                                    } else if(withdrawResult == VaultResult.ECONOMY_ERROR) {
                                        player.sendPlainMessage("§cEin unerwarteter Fehler mit dem Economy-System ist aufgetreten. Wende dich an einen Admin.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    VaultResult depositResult = vaultManager.deposit(target, amount);
                                    if (depositResult == VaultResult.ECONOMY_ERROR) {
                                        VaultResult failedDepositResult = vaultManager.deposit(player, amount);
                                        if (failedDepositResult == VaultResult.ECONOMY_ERROR) {
                                            player.sendPlainMessage("§cFehler beim übertragen des Geldes. Der Betrag konnte nicht erstattet werden. Wende dich an einen Admin.");
                                        } else {
                                            player.sendPlainMessage("§cFehler beim übertragen des Geldes. Der Betrag wurde erstattet.");
                                        }
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    player.sendMessage("§aDu hast erfolgreich §e" + amount + "$ §aan §e" + target.getName() + " gesendet");
                                    target.sendMessage("§aDu hast §e" + amount + "$ §avon §e" + player.getName() + " erhalten");
                                    return Command.SINGLE_SUCCESS;
                }))).build();
    }
}
