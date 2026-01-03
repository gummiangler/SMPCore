package io.github.gummiangler.smpcore.utils;


import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class WorldUtils {

    public static @NotNull List<String> getWorldsByBaseName(String baseWorldName) {
        if (baseWorldName.endsWith("_nether")) {
            baseWorldName = baseWorldName.substring(0, baseWorldName.length() - "_nether".length());

        } else if (baseWorldName.endsWith("_the_end")) {
            baseWorldName = baseWorldName.substring(0, baseWorldName.length() - "_the_end".length());
        }

        List<String> worldsToRegen = new ArrayList<>();
        worldsToRegen.add(baseWorldName);
        worldsToRegen.add(baseWorldName + "_nether");
        worldsToRegen.add(baseWorldName + "_the_end");
        return worldsToRegen;
    }

    public static @NotNull String getBaseWorldName(String worldName) {
        if (worldName.endsWith("_nether")) {
            return worldName.substring(0, worldName.length() - "_nether".length());
        } else if (worldName.endsWith("_the_end")) {
            return worldName.substring(0, worldName.length() - "_the_end".length());
        }
        return worldName;
    }


    public static @NotNull List<Player> getPlayersByBaseName(String worldName) {
        List<Player> players = new ArrayList<>();
        for (String world : getWorldsByBaseName(worldName)) {

            World w = Bukkit.getWorld(world);
            if (w != null) {
                players.addAll(w.getPlayers());
            }
        }
        return players;
    }

}
