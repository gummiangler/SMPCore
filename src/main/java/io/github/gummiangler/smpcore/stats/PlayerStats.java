package io.github.gummiangler.smpcore.stats;

public class PlayerStats {
    private final String playerName;
    private int kills;
    private int deaths;

    private long totalTimeBeforeCurrentSession;
    private long lastStartTime;
    private boolean isPaused;

    public PlayerStats(String playerName, int kills, int deaths, long playtime) {
        this.playerName = playerName;
        this.kills = kills;
        this.deaths = deaths;
        this.totalTimeBeforeCurrentSession = playtime;
        this.lastStartTime = System.currentTimeMillis();
        this.isPaused = false;
    }

    public void pauseTimer() {
        if (!isPaused) {
            totalTimeBeforeCurrentSession += (System.currentTimeMillis() - lastStartTime);
            isPaused = true;
        }
    }

    public void resumeTimer() {
        if (isPaused) {
            lastStartTime = System.currentTimeMillis();
            isPaused = false;
        }
    }

    public long getTotalPlaytime() {
        if (isPaused) {
            return totalTimeBeforeCurrentSession;
        }
        return totalTimeBeforeCurrentSession + (System.currentTimeMillis() - lastStartTime);
    }

    public void addKill() { this.kills++; }
    public void addDeath() { this.deaths++; }
    public String getPlayerName() { return playerName; }
    public int getKills() { return kills; }
    public int getDeaths() { return deaths; }
}