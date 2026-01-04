package io.github.gummiangler.smpcore.placeholder;

import io.github.gummiangler.smpcore.stats.PlayerStats;
import io.github.gummiangler.smpcore.stats.StatsManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CombatStatsExpansion extends PlaceholderExpansion {

    private final StatsManager statsManager;

    public CombatStatsExpansion(StatsManager statsManager) {
        this.statsManager = statsManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "stats";
    }

    @Override
    public @NotNull String getAuthor() {
        return "gummiangler";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.1";
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player != null && (params.equals("kills") || params.equals("deaths") || params.equals("playtime"))) {
            PlayerStats stats = statsManager.getOnlineStats(player.getUniqueId());
            if (stats == null) return "0";

            switch (params) {
                case "kills" -> {
                    return String.valueOf(stats.getKills());
                }
                case "deaths" -> {
                    return String.valueOf(stats.getDeaths());
                }
                case "playtime" -> {
                    return formatTime(stats.getTotalPlaytime());
                }
            }
        }

        try {
            if (params.startsWith("topkill_")) {
                int pos = Integer.parseInt(params.replace("topkill_", ""));
                return statsManager.getTopKillAtPosition(pos);
            }
            if (params.startsWith("topdeath_")) {
                int pos = Integer.parseInt(params.replace("topdeath_", ""));
                return statsManager.getTopDeathAtPosition(pos);
            }
        } catch (NumberFormatException e) {
            return "N/A";
        }

        return null;
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        return String.format("%dh %dm", hours, minutes);
    }
}