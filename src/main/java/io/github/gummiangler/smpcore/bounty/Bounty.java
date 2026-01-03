package io.github.gummiangler.smpcore.bounty;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Bounty {
    private final Map<UUID, Integer> contributors = new ConcurrentHashMap<>();

    public Bounty() {}

    public int getTotal() {
        return contributors.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getContribution(UUID player) {
        return contributors.getOrDefault(player, 0);
    }

    public void addContribution(UUID player, int amount) {
        contributors.merge(player, amount, Integer::sum);
    }

    public void reduceContribution(UUID player, int amount) {
        contributors.computeIfPresent(player, (key, current) -> {
            int updated = current - amount;
            return updated <= 0 ? null : updated;
        });
    }

    public boolean isEmpty() {
        return getTotal() == 0;
    }

    public Map<UUID, Integer> getContributors() {
        return Collections.unmodifiableMap(contributors);
    }

    public Bounty deepCopy() {
        Bounty copy = new Bounty();
        copy.contributors.putAll(this.contributors);
        return copy;
    }

}

