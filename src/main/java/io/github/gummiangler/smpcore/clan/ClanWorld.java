package io.github.gummiangler.smpcore.clan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClanWorld {
    private final String worldName;
    private final Map<String, Clan> clans = new HashMap<>();

    public ClanWorld(String worldName) {
        this.worldName = worldName;
    }

    public String getWorldName() {
        return worldName;
    }

    public Clan getClan(String name) {
        return clans.get(name);
    }

    public boolean hasClan(String name) {
        return clans.containsKey(name);
    }

    public void addClan(Clan clan) {
        clans.put(clan.getName(), clan);
    }

    public void removeClan(String name) {
        clans.remove(name);
    }

    public Map<String, Clan> getClans() {
        return clans;
    }

    public Clan getClanByPlayer(UUID player) {
        for (Clan clan : clans.values()) {
            if (clan.isMember(player)) {
                return clan;
            }
        }
        return null;
    }
}
