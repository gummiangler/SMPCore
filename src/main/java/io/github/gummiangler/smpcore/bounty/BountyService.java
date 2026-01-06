package io.github.gummiangler.smpcore.bounty;

import io.github.gummiangler.smpcore.database.BountyDatabaseManager;
import io.github.gummiangler.smpcore.economy.VaultManager;
import io.github.gummiangler.smpcore.economy.VaultResult;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class BountyService {
    private final BountyManager bountyManager;
    private final BountyDatabaseManager db;
    private final VaultManager vaultManager;

    public BountyService(BountyManager bountyManager, BountyDatabaseManager db, VaultManager vaultManager) {
        this.bountyManager = bountyManager;
        this.db = db;
        this.vaultManager = vaultManager;
    }

    public CompletableFuture<BountyResult> addBounty(Player sender, UUID targetUUID, int amount) {
        if (amount < 100) return CompletableFuture.completedFuture(BountyResult.AMOUNT_TOO_LOW);
        if (amount % 100 != 0) return CompletableFuture.completedFuture(BountyResult.INVALID_AMOUNT);
        if (sender.getUniqueId().equals(targetUUID)) return CompletableFuture.completedFuture(BountyResult.SELF_TARGET);

        VaultResult withdrawResult = vaultManager.withdraw(sender, amount);
        if (withdrawResult == VaultResult.INSUFFICIENT_FUNDS) return CompletableFuture.completedFuture(BountyResult.INSUFFICIENT_FUNDS);
        if (withdrawResult == VaultResult.ECONOMY_ERROR) return CompletableFuture.completedFuture(BountyResult.ECONOMY_ERROR);

        String worldKey = WorldUtils.getBaseWorldName(sender.getWorld().getName());
        Player targetPlayer = Bukkit.getPlayer(targetUUID);

        if (targetPlayer != null) {
            Bounty bounty = bountyManager.getBounty(targetUUID, worldKey);
            if (bounty == null) bounty = new Bounty();
            bounty.addContribution(sender.getUniqueId(), amount);
            bountyManager.cacheBounty(targetUUID, worldKey, bounty);
            return db.saveBountyAsync(targetUUID, worldKey, bounty).thenApply(v -> BountyResult.SUCCESS);
        } else {
            return db.loadBountyAsync(targetUUID, worldKey).thenCompose(b -> {
                Bounty bounty = (b != null) ? b : new Bounty();
                bounty.addContribution(sender.getUniqueId(), amount);
                return db.saveBountyAsync(targetUUID, worldKey, bounty).thenApply(v -> BountyResult.SUCCESS);
            });
        }
    }

    public CompletableFuture<BountyResult> reduceBounty(Player sender, UUID targetUUID, int amount) {
        if (amount < 100) return CompletableFuture.completedFuture(BountyResult.AMOUNT_TOO_LOW);
        if (amount % 100 != 0) return CompletableFuture.completedFuture(BountyResult.INVALID_AMOUNT);
        if (sender.getUniqueId().equals(targetUUID)) return CompletableFuture.completedFuture(BountyResult.SELF_TARGET);

        String worldKey = WorldUtils.getBaseWorldName(sender.getWorld().getName());
        Player targetPlayer = Bukkit.getPlayer(targetUUID);

        if (targetPlayer != null) {
            Bounty bounty = bountyManager.getBounty(targetUUID, worldKey);
            if (bounty == null) return CompletableFuture.completedFuture(BountyResult.NO_BOUNTY);

            int currentContrib = bounty.getContribution(sender.getUniqueId());
            if (currentContrib < amount) return CompletableFuture.completedFuture(BountyResult.AMOUNT_TOO_HIGH);

            bounty.reduceContribution(sender.getUniqueId(), amount);
            return db.saveBountyAsync(targetUUID, worldKey, bounty).thenApply(v -> {
                vaultManager.deposit(sender, amount);
                return BountyResult.SUCCESS;
            });
        } else {
            return db.loadBountyAsync(targetUUID, worldKey).thenCompose(b -> {
                if (b == null) return CompletableFuture.completedFuture(BountyResult.NO_BOUNTY);
                int currentContrib = b.getContribution(sender.getUniqueId());
                if (currentContrib < amount) return CompletableFuture.completedFuture(BountyResult.AMOUNT_TOO_HIGH);

                b.reduceContribution(sender.getUniqueId(), amount);
                return db.saveBountyAsync(targetUUID, worldKey, b).thenApply(v -> {
                    vaultManager.deposit(sender, amount);
                    return BountyResult.SUCCESS;
                });
            });
        }

    }

    public CompletableFuture<Integer> getTotalAsync(UUID targetUUID, String worldName) {
        Bounty cached = bountyManager.getBounty(targetUUID, worldName);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached.getTotal());
        }
        return db.getOfflineTotalAsync(targetUUID, worldName);
    }
}