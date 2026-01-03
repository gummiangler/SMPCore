package io.github.gummiangler.smpcore.placeholder;

import io.github.gummiangler.smpcore.bounty.BountyService;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class BountyExpansion extends PlaceholderExpansion {
    private final BountyService bountyService;

    public BountyExpansion(BountyService bountyService) {
        this.bountyService = bountyService;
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
        if (!params.startsWith("bounty")) return "";
        int bounty = bountyService.getTotal(player.getUniqueId(), WorldUtils.getBaseWorldName(player.getWorld().getName()));
        if (bounty != 0) {
            return "§c§lWANTED: §r§e" + bounty + "$";
        }
        return "";
    }

}
