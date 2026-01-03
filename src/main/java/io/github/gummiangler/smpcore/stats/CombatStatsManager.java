package io.github.gummiangler.smpcore.stats;

import io.github.gummiangler.smpcore.SMPCore;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class CombatStatsManager implements Listener {

    private static final ConcurrentMap<UUID, Integer> deaths = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> kills = new ConcurrentHashMap<>();

    /**
     * Event-Handler für Spieler-Tode.
     * Erhöht Tode des Opfers und ggf. Kills des Killers.
     */
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (event.getPlayer().getWorld().getName().contains("SMP2")) return;
        UUID victimUUID = event.getPlayer().getUniqueId();

        incrementDeaths(victimUUID);

        Entity causingEntity = event.getDamageSource().getCausingEntity();
        if (causingEntity instanceof Player killer && !killer.getUniqueId().equals(victimUUID)) {
            incrementKills(killer.getUniqueId());
        }
    }

    /**
     * Gibt die Anzahl der Kills eines Spielers zurück.
     */
    public static int getKills(UUID uuid) {
        return kills.getOrDefault(uuid, 0);
    }

    /**
     * Setzt die Anzahl der Kills eines Spielers.
     */
    public static void setKills(UUID uuid, int amount) {
        kills.put(uuid, amount);
    }

    /**
     * Erhöht die Killanzahl eines Spielers um 1.
     */
    public static void incrementKills(UUID uuid) {
        kills.merge(uuid, 1, Integer::sum);
    }

    /**
     * Gibt die Anzahl der Tode eines Spielers zurück.
     */
    public static int getDeaths(UUID uuid) {
        return deaths.getOrDefault(uuid, 0);
    }

    /**
     * Setzt die Anzahl der Tode eines Spielers.
     */
    public static void setDeaths(UUID uuid, int amount) {
        deaths.put(uuid, amount);
    }

    /**
     * Erhöht die Todesanzahl eines Spielers um 1.
     */
    public static void incrementDeaths(UUID uuid) {
        deaths.merge(uuid, 1, Integer::sum);
    }

    /**
     * Gibt die gesamte Kill-Tabelle zurück.
     */
    public static ConcurrentMap<UUID, Integer> getAllKills() {
        return kills;
    }

    /**
     * Gibt die gesamte Todes-Tabelle zurück.
     */
    public static ConcurrentMap<UUID, Integer> getAllDeaths() {
        return deaths;
    }


    public static String getTopKillAtPosition(int position) {
        return getString(position, kills);
    }

    public static String getTopDeathAtPosition(int position) {
        return getString(position, deaths);
    }

    @NotNull
    private static String getString(int position, ConcurrentMap<UUID, Integer> statMap) {
        if (position <= 0) return position + ". --- - ---";

        List<Map.Entry<UUID, Integer>> sorted = statMap.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .toList();

        if (position > sorted.size()) {
            return position + ". --- - ---";
        }

        Map.Entry<UUID, Integer> entry = sorted.get(position - 1);
        UUID uuid = entry.getKey();
        int value = entry.getValue();

        String name = SMPCore.getInstance().getPlayerNames().getOrDefault(uuid, "---");

        return position + ". " + name + " - " + value;
    }
}
