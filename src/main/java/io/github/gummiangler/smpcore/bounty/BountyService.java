package io.github.gummiangler.smpcore.bounty;

import io.github.gummiangler.smpcore.economy.VaultManager;
import io.github.gummiangler.smpcore.economy.VaultResult;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.entity.Player;

import java.util.UUID;

public class BountyService {
    private final BountyManager bountyManager;
    private final VaultManager vaultManager;

    public BountyService(BountyManager bountyManager, VaultManager vaultManager) {
        this.bountyManager = bountyManager;
        this.vaultManager = vaultManager;
    }

    public BountyResult addBounty(Player sender, UUID targetUUID, int amount) {
        if (amount < 100) return BountyResult.AMOUNT_TOO_LOW;
        if (amount % 100 != 0) return BountyResult.INVALID_AMOUNT;

        UUID senderUUID = sender.getUniqueId();
        if (senderUUID.equals(targetUUID)) {
            return BountyResult.SELF_TARGET;
        }

        VaultResult withdrawResult = vaultManager.withdraw(sender, amount);

        switch (withdrawResult) {
            case INSUFFICIENT_FUNDS: return BountyResult.INSUFFICIENT_FUNDS;
            case ECONOMY_ERROR: return BountyResult.ECONOMY_ERROR;
        }

        String worldKey = WorldUtils.getBaseWorldName((sender.getWorld().getName()));

        Bounty bounty = bountyManager.getOrCreateBounty(worldKey, targetUUID);
        bounty.addContribution(senderUUID, amount);
        bountyManager.markModified(targetUUID, senderUUID, worldKey);
        return BountyResult.SUCCESS;
    }

    public BountyResult reduceBounty(Player sender, UUID targetUUID, int amount) {
        if (amount < 100) return BountyResult.AMOUNT_TOO_LOW;
        if (amount % 100 != 0) return BountyResult.INVALID_AMOUNT;

        if (sender.getUniqueId().equals(targetUUID)) {
            return BountyResult.SELF_TARGET;
        }

        String worldKey = WorldUtils.getBaseWorldName(sender.getWorld().getName());

        UUID senderUUID = sender.getUniqueId();

        Bounty bounty = bountyManager.getBounty(worldKey, targetUUID);
        if (bounty == null) return BountyResult.NO_BOUNTY;

        int currentContribution = bounty.getContribution(senderUUID);
        if (currentContribution < amount) return BountyResult.AMOUNT_TOO_HIGH;

        bounty.reduceContribution(senderUUID, amount);

        VaultResult depositResult = vaultManager.deposit(sender, amount);

        if (depositResult == VaultResult.ECONOMY_ERROR) {
            return BountyResult.ECONOMY_ERROR;
        }

        if (bounty.isEmpty()) {
            bountyManager.removeBounty(worldKey, targetUUID);
        } else if (currentContribution == amount) {
            bountyManager.markRemovedContributor(targetUUID, senderUUID, worldKey);
        } else {
            bountyManager.markModified(targetUUID, senderUUID, worldKey);
        }

        return BountyResult.SUCCESS;
    }

    public int getTotal(UUID targetUUID, String worldName) {
        return bountyManager.getBountyTotal(worldName, targetUUID);
    }

    public int getContribution(String worldName, UUID target, UUID contributor) {
        return bountyManager.getContribution(worldName, target, contributor);
    }

}
