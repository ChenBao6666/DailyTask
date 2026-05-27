package com.example.dailytask;

import org.bukkit.Bukkit;

import java.util.*;

/**
 * Holds a player's daily task state: which tasks are active, progress, etc.
 * Mutable by design - updated by PlayerDataManager.
 */
public class PlayerTaskData {

    private String playerName;
    private String lastRefresh;
    private List<String> taskIds;
    private final Map<String, Integer> progress;
    private final Set<String> completed;
    private final Set<String> claimed;

    public PlayerTaskData(String playerName, String lastRefresh,
                          List<String> taskIds, Map<String, Integer> progress,
                          Set<String> completed, Set<String> claimed) {
        this.playerName = playerName;
        this.lastRefresh = lastRefresh;
        this.taskIds = new ArrayList<>(taskIds);
        this.progress = progress;
        this.completed = completed;
        this.claimed = claimed;
    }

    public String getPlayerName() { return playerName; }
    public void setPlayerName(String name) { this.playerName = name; }

    public String getLastRefresh() { return lastRefresh; }
    public void setLastRefresh(String lastRefresh) { this.lastRefresh = lastRefresh; }

    public List<String> getTaskIds() { return taskIds; }

    public Map<String, Integer> getProgress() { return progress; }

    public Set<String> getCompleted() { return completed; }
    public Set<String> getClaimed() { return claimed; }

    public UUID getPlayerUuid() {
        return Bukkit.getOfflinePlayer(playerName).getUniqueId();
    }

    /**
     * Check if a task is completed (progress >= required count).
     */
    public boolean isTaskCompleted(String taskId, int requiredCount) {
        return progress.getOrDefault(taskId, 0) >= requiredCount;
    }
}
