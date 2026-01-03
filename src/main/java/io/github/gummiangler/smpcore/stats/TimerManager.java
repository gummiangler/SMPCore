package io.github.gummiangler.smpcore.stats;

import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TimerManager {

    private static final Map<UUID, Long> startTimes = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> accumulatedTimes = new ConcurrentHashMap<>();

    /**
     * Startet den Timer für einen Spieler.
     */
    public static void startTimer(Player player) {
        UUID playerId = player.getUniqueId();
        startTimes.computeIfAbsent(playerId, id -> System.currentTimeMillis());
    }

    /**
     * Stoppt den Timer und rechnet die Spielzeit auf.
     */
    public static void stopTimer(Player player) {
        UUID playerId = player.getUniqueId();
        Long startTime = startTimes.remove(playerId);
        if (startTime == null) return;

        long elapsed = System.currentTimeMillis() - startTime;
        accumulatedTimes.merge(playerId, elapsed, Long::sum);
    }

    /**
     * Gibt die gesamte Spielzeit für einen Spieler zurück (inkl. laufendem Timer).
     */
    public static long getElapsedTime(UUID playerId) {
        long accumulated = accumulatedTimes.getOrDefault(playerId, 0L);
        Long startTime = startTimes.get(playerId);
        return (startTime != null) ? accumulated + (System.currentTimeMillis() - startTime) : accumulated;
    }

    /**
     * Gibt eine Map aller Spieler-UUIDs mit ihrer jeweiligen Gesamtspielzeit zurück.
     */
    public static Map<UUID, Long> getAllPlayTimes() {
        Map<UUID, Long> totalPlayTimes = new HashMap<>();

        Set<UUID> allPlayerIds = new HashSet<>();
        allPlayerIds.addAll(accumulatedTimes.keySet());
        allPlayerIds.addAll(startTimes.keySet());

        for (UUID playerId : allPlayerIds) {
            totalPlayTimes.put(playerId, getElapsedTime(playerId));
        }

        return totalPlayTimes;
    }

    /**
     * Setzt den Timer für die angegebenen Spieler zurück.
     */
    public static void resetTimer(Collection<Player> players) {
        for (Player player : players) {
            UUID playerId = player.getUniqueId();
            startTimes.remove(playerId);
            accumulatedTimes.remove(playerId);
        }
    }

    /**
     * Prüft, ob der Timer für einen Spieler aktuell läuft.
     */
    public static boolean isTimerRunning(Player player) {
        return startTimes.containsKey(player.getUniqueId());
    }

    public static Map<UUID, Long> getStartTimes() {
        return Collections.unmodifiableMap(startTimes);
    }

    public static Map<UUID, Long> getAccumulatedTimes() {
        return Collections.unmodifiableMap(accumulatedTimes);
    }

    public static void setAccumulatedTime(UUID uuid, long time) {
        accumulatedTimes.put(uuid, time);
    }

}
