package com.example.dailytask;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

public class PlayerDataManager {

    private final JavaPlugin plugin;
    private final File dataFolder;
    private final TaskConfig taskConfig;

    public PlayerDataManager(JavaPlugin plugin, TaskConfig taskConfig) {
        this.plugin = plugin;
        this.taskConfig = taskConfig;
        this.dataFolder = new File(plugin.getDataFolder(), "data");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    private File getPlayerFile(UUID uuid) {
        return new File(dataFolder, uuid + ".yml");
    }

    /**
     * Load a player's data, refreshing daily tasks if needed.
     */
    public PlayerTaskData loadPlayerData(UUID uuid, String playerName) {
        File file = getPlayerFile(uuid);
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        String today = LocalDate.now().toString();
        String lastRefresh = config.getString("lastRefresh", "");

        PlayerTaskData data;

        if (!today.equals(lastRefresh)) {
            // New day - assign fresh tasks
            data = createFreshData(uuid, playerName);
            savePlayerData(data);
        } else {
            data = loadExistingData(config, uuid, playerName);
        }

        return data;
    }

    private PlayerTaskData createFreshData(UUID uuid, String playerName) {
        String today = LocalDate.now().toString();
        List<String> taskIds = taskConfig.selectDailyTasks();
        Map<String, Integer> progress = new LinkedHashMap<>();
        for (String id : taskIds) {
            progress.put(id, 0);
        }

        PlayerTaskData data = new PlayerTaskData(playerName, today, taskIds, progress,
                new LinkedHashSet<>(), new LinkedHashSet<>());
        return data;
    }

    private PlayerTaskData loadExistingData(YamlConfiguration config, UUID uuid, String playerName) {
        String lastRefresh = config.getString("lastRefresh", "");
        List<String> taskIds = config.getStringList("taskIds");
        Set<String> completed = new LinkedHashSet<>(config.getStringList("completed"));
        Set<String> claimed = new LinkedHashSet<>(config.getStringList("claimed"));

        Map<String, Integer> progress = new LinkedHashMap<>();
        ConfigurationSection progressSection = config.getConfigurationSection("progress");
        if (progressSection != null) {
            for (String key : progressSection.getKeys(false)) {
                progress.put(key, progressSection.getInt(key, 0));
            }
        }

        // Ensure all task IDs have progress entries
        for (String id : taskIds) {
            progress.putIfAbsent(id, 0);
        }

        return new PlayerTaskData(playerName, lastRefresh, taskIds, progress, completed, claimed);
    }

    public void savePlayerData(PlayerTaskData data) {
        UUID uuid = data.getPlayerUuid();
        if (uuid == null) return;

        File file = getPlayerFile(uuid);
        YamlConfiguration config = new YamlConfiguration();

        config.set("playerName", data.getPlayerName());
        config.set("lastRefresh", data.getLastRefresh());
        config.set("taskIds", new ArrayList<>(data.getTaskIds()));
        config.set("completed", new ArrayList<>(data.getCompleted()));
        config.set("claimed", new ArrayList<>(data.getClaimed()));

        for (Map.Entry<String, Integer> entry : data.getProgress().entrySet()) {
            config.set("progress." + entry.getKey(), entry.getValue());
        }

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save player data for " + data.getPlayerName() + ": " + e.getMessage());
        }
    }

    /**
     * Force a daily refresh for a specific player (admin command).
     */
    public void forceRefresh(UUID uuid, String playerName) {
        PlayerTaskData data = createFreshData(uuid, playerName);
        savePlayerData(data);
    }

    /**
     * Get the current progress for a specific task for a player.
     */
    public int getProgress(PlayerTaskData data, String taskId) {
        return data.getProgress().getOrDefault(taskId, 0);
    }

    /**
     * Increment progress for a task. Returns the new progress value.
     */
    public int incrementProgress(PlayerTaskData data, String taskId) {
        int current = data.getProgress().getOrDefault(taskId, 0);
        int next = current + 1;
        data.getProgress().put(taskId, next);
        return next;
    }

    /**
     * Add a specific amount of progress. Returns the new progress value.
     */
    public int addProgress(PlayerTaskData data, String taskId, int amount) {
        int current = data.getProgress().getOrDefault(taskId, 0);
        int next = current + amount;
        data.getProgress().put(taskId, next);
        return next;
    }

    /**
     * Mark a task as completed.
     */
    public void markCompleted(PlayerTaskData data, String taskId) {
        data.getCompleted().add(taskId);
    }

    /**
     * Mark a task as claimed (reward given).
     */
    public void markClaimed(PlayerTaskData data, String taskId) {
        data.getClaimed().add(taskId);
    }

    /**
     * Check if a task is ready to be claimed (completed but not yet claimed).
     * In auto-claim mode, tasks are claimed immediately on completion.
     */
    public boolean isClaimable(PlayerTaskData data, String taskId) {
        Task task = taskConfig.getTask(taskId);
        if (task == null) return false;
        int progress = data.getProgress().getOrDefault(taskId, 0);
        return progress >= task.getCount()
                && !data.getClaimed().contains(taskId);
    }

    /**
     * Check if a task has been fully claimed.
     */
    public boolean isClaimed(PlayerTaskData data, String taskId) {
        return data.getClaimed().contains(taskId);
    }
}
