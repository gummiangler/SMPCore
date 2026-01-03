package io.github.gummiangler.smpcore.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.entity.Player;

public class VaultManager {
    private final Economy economy;

    public VaultManager(Economy economy) {
        this.economy = economy;
    }


    public VaultResult withdraw(Player player, double amount) {
        if (amount <= 0) {
            return VaultResult.INVALID_AMOUNT;
        }
        if (economy.getBalance(player) < amount) {
            return VaultResult.INSUFFICIENT_FUNDS;
        }
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        if (response.type == EconomyResponse.ResponseType.SUCCESS) {
            return VaultResult.SUCCESS;
        } else {
            return VaultResult.ECONOMY_ERROR;
        }
    }

    public VaultResult deposit(Player player, double amount) {
        if (amount <= 0) {
            return VaultResult.INVALID_AMOUNT;
        }
        EconomyResponse response = economy.depositPlayer(player, amount);
        if (response.type == EconomyResponse.ResponseType.SUCCESS) {
            return VaultResult.SUCCESS;
        } else {
           return VaultResult.ECONOMY_ERROR;
        }
    }

    public double getBalance(Player player) {
        return economy.getBalance(player);
    }
}
