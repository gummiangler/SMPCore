package io.github.gummiangler.smpcore.bounty;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BountyManager {
    private final Map<UUID, Map<String, Bounty>> playerBounties = new ConcurrentHashMap<>();

    public Bounty getBounty(UUID target, String worldName) {
        Map<String, Bounty> worldMap = playerBounties.get(target);
        return (worldMap != null) ? worldMap.get(worldName) : null;
    }

    public void cacheBounty(UUID target, String worldName, Bounty bounty) {
        playerBounties.computeIfAbsent(target, k -> new ConcurrentHashMap<>()).put(worldName, bounty);
    }

    /**
     * Entfernt gezielt die Bounty einer bestimmten Welt-Gruppe aus dem Cache.
     * Hilfreich beim Wechsel zwischen Welt-Gruppen (z.B. SMP1 -> SMP2).
     */
    public void removeWorldCache(UUID target, String worldName) {
        Map<String, Bounty> worldMap = playerBounties.get(target);
        if (worldMap != null) {
            worldMap.remove(worldName);
            // Wenn der Spieler gar keine Bounties mehr im Cache hat (in keiner Welt),
            // löschen wir den Eintrag komplett, um RAM zu sparen.
            if (worldMap.isEmpty()) {
                playerBounties.remove(target);
            }
        }
    }

    /**
     * Entfernt alle Daten für diesen Spieler
     */
    public void uncacheBounty(UUID target) {
        playerBounties.remove(target);
    }

    public int getBountyTotal(UUID target, String worldName) {
        Bounty bounty = getBounty(target, worldName);
        return bounty != null ? bounty.getTotal() : 0;
    }

    public int getContribution(UUID target, UUID contributor, String worldName) {
        Bounty bounty = getBounty(target, worldName);
        return bounty != null ? bounty.getContribution(contributor) : 0;
    }
}