package io.github.gummiangler.smpcore.placeholder;

import io.github.gummiangler.smpcore.bounty.BountyManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class BountyExpansion extends PlaceholderExpansion {
    private final BountyManager bountyManager;

    public BountyExpansion(BountyManager bountyManager) {
        this.bountyManager = bountyManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "smpbounty";
    }

    @Override
    public @NotNull String getAuthor() {
        return "gummiangler";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        if (!params.equalsIgnoreCase("bounty_total")) return "";

        String worldName = WorldUtils.getBaseWorldName(player.getWorld().getName());

        int total = bountyManager.getBountyTotal(player.getUniqueId(), worldName);

        if (total > 0) {
            return "§c§lWANTED: §r§e" + total + "$";
        }

        return "";
    }

}
