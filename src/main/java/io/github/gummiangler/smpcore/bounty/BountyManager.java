package io.github.gummiangler.smpcore.bounty;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;


public class BountyManager {
    private final Map<UUID, Map<String, Bounty>> playerBounties = new ConcurrentHashMap<>();
    private final Map<String, Set<UUID>> modifiedPlayers = new ConcurrentHashMap<>();
    private final Map<String, Set<UUID>> removedBounties = new ConcurrentHashMap<>();
    private final Map<String, Map<UUID, Set<UUID>>> removedContributors = new ConcurrentHashMap<>();
    private final Queue<Runnable> taskQueue = new LinkedList<>();
    private final Lock saveLock = new ReentrantLock();
    private boolean blocked = false;


    public Bounty getOrCreateBounty(String worldName, UUID target) {
        playerBounties.computeIfAbsent(target, k -> new ConcurrentHashMap<>());
        return playerBounties.get(target).computeIfAbsent(worldName, k -> new Bounty());

    }

    public Bounty getBounty(String worldName, UUID target) {
        Map<String, Bounty> bounties = playerBounties.get(target);
        return bounties != null ? bounties.get(worldName) : null;
    }

    public int getBountyTotal(String worldName, UUID target) {
        Bounty bounty = getBounty(worldName, target);
        return bounty != null ? bounty.getTotal() : 0;
    }

    public boolean hasBounty(String worldName, UUID target) {
        return getBounty(worldName, target) != null;
    }

    public int getContribution(String worldName, UUID target, UUID contributor) {
        Bounty bounty = getBounty(worldName, target);
        return bounty != null ? bounty.getContribution(contributor) : 0;
    }

    public void removeBounty(String worldName, UUID target) {
            Map<String, Bounty> bounties = playerBounties.get(target);
            if (bounties != null) {
                bounties.remove(worldName);
                makeRemovedPlayer(target, worldName);
            }
    }

    public void markModified(UUID target, UUID contributor, String worldName) {
        submit(() -> {
            synchronized (saveLock) {
                Optional.ofNullable(removedBounties.get(worldName)).ifPresent(set -> set.remove(target));
                Optional.ofNullable(removedContributors.get(worldName)).flatMap(map -> Optional.ofNullable(map.get(target))).ifPresent(set -> set.remove(contributor));
                modifiedPlayers.computeIfAbsent(worldName, k -> ConcurrentHashMap.newKeySet()).add(target);
            }
        });
    }

    public void makeRemovedPlayer(UUID target, String worldName) {
        submit(() -> {
            synchronized (saveLock) {
                Optional.ofNullable(modifiedPlayers.get(worldName)).ifPresent(set -> set.remove(target));
                Optional.ofNullable(removedContributors.get(worldName)).ifPresent(map -> map.remove(target));
                removedBounties.computeIfAbsent(worldName, k -> ConcurrentHashMap.newKeySet()).add(target);
            }
        });
    }

    public void markRemovedContributor(UUID target, UUID contributor, String worldName) {
        submit(() -> {
            synchronized (saveLock) {
                removedContributors.computeIfAbsent(worldName, w -> new ConcurrentHashMap<>()).computeIfAbsent(target, t -> ConcurrentHashMap.newKeySet()).add(contributor);
            }
        });
    }

    public Map<String, Set<UUID>> getModifiedPlayers() {
        return modifiedPlayers;
    }

    public Map<UUID, Map<String, Bounty>> getPlayerBounties(){
        return playerBounties;
    }

    public Map<String, Set<UUID>> getRemovedBounties() {
        return removedBounties;
    }

    public Map<String, Map<UUID, Set<UUID>>> getRemovedContributors() {
        return removedContributors;
    }

    public void clearAfterSave(){
        removedBounties.clear();
        removedContributors.clear();
        modifiedPlayers.clear();
    }

    public void putAllBounties(Map<UUID, Map<String, Bounty>> bountiesToAdd) {
        playerBounties.putAll(bountiesToAdd);
    }

    public Lock getSaveLock() {
        return saveLock;
    }

    public synchronized void submit(Runnable task) {
        if (blocked) {
            taskQueue.add(task);
        } else {
            task.run();
        }
    }

    public synchronized void block() {
        blocked = true;
    }

    public synchronized void unblockAndRunAll() {
        blocked = false;
        while (!taskQueue.isEmpty()) {
            Runnable task = taskQueue.poll();
            task.run();
        }
    }

    public Map<UUID, Map<String, Bounty>> snapshot() {
        Map<UUID, Map<String, Bounty>> deepCopy = new ConcurrentHashMap<>();
        for (Map.Entry<UUID, Map<String, Bounty>> entry : playerBounties.entrySet()) {
            Map<String, Bounty> innerCopy = new ConcurrentHashMap<>();
            for (Map.Entry<String, Bounty> innerEntry : entry.getValue().entrySet()) {
                innerCopy.put(innerEntry.getKey(), innerEntry.getValue().deepCopy());
            }
            deepCopy.put(entry.getKey(), innerCopy);
        }
        return deepCopy;
    }
}

