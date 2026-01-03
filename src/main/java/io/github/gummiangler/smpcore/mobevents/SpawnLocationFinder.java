package io.github.gummiangler.smpcore.mobevents;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.Random;

public class SpawnLocationFinder {
    private static final Random rand = new Random();
    private final int simulationDistance = 10;
    private final int minDistance = 32;
    private final int maxChunkDistance = simulationDistance - 2;
    private final int maxAttempts = 30;

    public Location getSpawnLocation(Location playerLocation) {
        if (playerLocation == null) {
            return null;
        }
        World world = playerLocation.getWorld();
        int centerX = playerLocation.getBlockX();
        int centerZ = playerLocation.getBlockZ();
        int maxDistance = maxChunkDistance * 16;

        for (int i = 0; i < maxAttempts; i++) {
            double angle = rand.nextDouble() * 2 * Math.PI;
            double distance = minDistance + rand.nextDouble() * (maxDistance - minDistance);

            int x = centerX + (int) (Math.cos(angle) * distance);
            int z = centerZ + (int) (Math.sin(angle) * distance);

            int y = world.getHighestBlockYAt(x, z);

            Material blockBelow = world.getBlockAt(x, y - 1, z).getType();
            if (blockBelow == Material.WATER || blockBelow == Material.LAVA) {
                continue;
            }
            return new Location(world, x, y + 1, z);
        }

        return new Location(world,centerX + 32, centerZ + 32, world.getHighestBlockYAt(centerX + 32, centerZ + 32) + 1);
    }
}
