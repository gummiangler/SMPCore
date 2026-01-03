package io.github.gummiangler.smpcore.stats;

/**
 * Datensatz zur Speicherung von Spielerstatistiken.
 * Enthält Spielername, Kills, Spielzeit und Tode.
 */
public record PlayerStats(String playerName, int kills, long playTime, int deaths) {}
