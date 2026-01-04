package io.github.gummiangler.smpcore.placeholder;

import io.github.gummiangler.smpcore.clan.Clan;
import io.github.gummiangler.smpcore.database.ClanDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ClanExpansion extends PlaceholderExpansion {
    private final ClanDatabaseManager clanManager;

    public ClanExpansion(ClanDatabaseManager clanManager) {
        this.clanManager = clanManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "smpclan";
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
        if (!params.startsWith("clan")) return "";
        Clan clan = clanManager.getClanOfPlayer(WorldUtils.getBaseWorldName(player.getWorld().getName()), player.getUniqueId());
        if (clan != null) {
            return "[" + clan.getName() + "]";
        }
        return "";
    }
}