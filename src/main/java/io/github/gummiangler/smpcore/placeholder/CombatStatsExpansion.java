package io.github.gummiangler.smpcore.placeholder;

import io.github.gummiangler.smpcore.stats.CombatStatsManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CombatStatsExpansion extends PlaceholderExpansion {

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
        return "1.0";
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (params.startsWith("topkill_")) {
            try {
                int position = Integer.parseInt(params.substring("topkill_".length()));
                return CombatStatsManager.getTopKillAtPosition(position);
            } catch (NumberFormatException e) {
                return "Ungültige Nummer";
            }
        }

        if (params.startsWith("topdeath_")) {
            try {
                int position = Integer.parseInt(params.substring("topdeath_".length()));
                return CombatStatsManager.getTopDeathAtPosition(position);
            } catch (NumberFormatException e) {
                return "Ungültige Nummer";
            }
        }
        return null;
    }

}
