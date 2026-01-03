package io.github.gummiangler.smpcore.clan;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Clan {
    private final String name;
    private UUID leader;
    private final Set<UUID> members = new HashSet<>();
    private final Set<UUID> invites = new HashSet<>();

    public Clan(String name, UUID leader) {
        this.name = name;
        this.leader = leader;
        this.members.add(leader);
    }

    public String getName() {
        return name;
    }


    public UUID getLeader() {
        return leader;
    }

    public void setLeader(UUID newLeader) {
        leader = newLeader;
    }

    public Set<UUID> getMembers() {
        return members;
    }

    public Set<UUID> getInvites() {
        return invites;
    }

    public boolean isMember(UUID player) {
        return members.contains(player);
    }

    public boolean isInvited(UUID player) {
        return invites.contains(player);
    }

    public void addMember(UUID player) {
        members.add(player);
        invites.remove(player);
    }

    public void removeMember(UUID player) {
        members.remove(player);
    }

    public void invite(UUID player) {
        invites.add(player);
    }

    public void revokeInvite(UUID player) {
        invites.remove(player);
    }
}
