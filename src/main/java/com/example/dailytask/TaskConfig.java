package com.example.dailytask;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.*;
import java.util.logging.Level;

public class TaskConfig {

    private final JavaPlugin plugin;
    private File tasksFile;
    private FileConfiguration tasksConfig;

    private final Map<String, Task> allTasks = new LinkedHashMap<>();
    private int dailyTaskCount = 3;
    private int refreshHour = 0;
    private boolean autoClaim = true;
    private final Map<String, Integer> rarityWeights = new LinkedHashMap<>();

    // Rarity -> list of task IDs with that rarity
    private final Map<String, List<String>> tasksByRarity = new LinkedHashMap<>();

    public TaskConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        allTasks.clear();
        tasksByRarity.clear();
        rarityWeights.clear();

        tasksFile = new File(plugin.getDataFolder(), "tasks.yml");
        if (!tasksFile.exists()) {
            plugin.saveResource("tasks.yml", false);
        }
        tasksConfig = YamlConfiguration.loadConfiguration(tasksFile);

        // Load settings
        ConfigurationSection settings = tasksConfig.getConfigurationSection("settings");
        if (settings != null) {
            dailyTaskCount = settings.getInt("dailyTaskCount", 3);
            refreshHour = settings.getInt("refreshHour", 0);
            autoClaim = settings.getBoolean("autoClaim", true);

            ConfigurationSection weights = settings.getConfigurationSection("rarityWeights");
            if (weights != null) {
                for (String key : weights.getKeys(false)) {
                    rarityWeights.put(key.toLowerCase(), weights.getInt(key, 10));
                }
            }
        }

        // Load tasks
        ConfigurationSection tasksSection = tasksConfig.getConfigurationSection("tasks");
        if (tasksSection != null) {
            for (String taskId : tasksSection.getKeys(false)) {
                try {
                    ConfigurationSection t = tasksSection.getConfigurationSection(taskId);
                    if (t == null) continue;

                    String name = t.getString("name", taskId);
                    String rarity = t.getString("rarity", "normal");
                    String description = t.getString("description", "");
                    int count = t.getInt("count", 1);
                    String triggerType = t.getString("type", "");
                    String triggerItem = t.getString("item", null);
                    String triggerEntity = t.getString("entity", null);
                    List<String> rewards = t.getStringList("rewards");
                    String progressMsg = t.getString("messages.progress", "");
                    String completeMsg = t.getString("messages.complete", "");

                    Task task = new Task(taskId, name, rarity, description, count,
                            triggerType, triggerItem, triggerEntity, rewards,
                            progressMsg, completeMsg);

                    allTasks.put(taskId, task);
                    tasksByRarity.computeIfAbsent(rarity.toLowerCase(), k -> new ArrayList<>()).add(taskId);

                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING,
                            "Failed to load task '" + taskId + "': " + e.getMessage());
                }
            }
        }

        plugin.getLogger().info("Loaded " + allTasks.size() + " tasks across "
                + tasksByRarity.size() + " rarity tiers.");
    }

    public void reload() {
        load();
    }

    public Task getTask(String id) {
        return allTasks.get(id);
    }

    public Map<String, Task> getAllTasks() {
        return Collections.unmodifiableMap(allTasks);
    }

    public int getDailyTaskCount() {
        return dailyTaskCount;
    }

    public int getRefreshHour() {
        return refreshHour;
    }

    public boolean isAutoClaim() {
        return autoClaim;
    }

    public Map<String, Integer> getRarityWeights() {
        return Collections.unmodifiableMap(rarityWeights);
    }

    /**
     * Randomly select N task IDs for a player's daily tasks using rarity weighting.
     */
    public List<String> selectDailyTasks() {
        if (allTasks.isEmpty()) {
            return Collections.emptyList();
        }

        // Build a weighted pool
        List<String> weightedPool = new ArrayList<>();
        for (Task task : allTasks.values()) {
            int weight = rarityWeights.getOrDefault(task.getRarity().toLowerCase(), 10);
            for (int i = 0; i < weight; i++) {
                weightedPool.add(task.getId());
            }
        }

        Random random = new Random();
        Set<String> selected = new LinkedHashSet<>();
        int count = Math.min(dailyTaskCount, allTasks.size());
        int maxAttempts = count * 50; // prevent infinite loop

        while (selected.size() < count && maxAttempts-- > 0) {
            String picked = weightedPool.get(random.nextInt(weightedPool.size()));
            selected.add(picked);
        }

        return new ArrayList<>(selected);
    }
}
