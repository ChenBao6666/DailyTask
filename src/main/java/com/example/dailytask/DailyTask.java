package com.example.dailytask;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

public final class DailyTask extends JavaPlugin implements Listener {

    private TaskConfig taskConfig;
    private PlayerDataManager dataManager;
    private TaskListener taskListener;
    private TaskGUI taskGUI;

    @Override
    public void onEnable() {
        // Create data folder
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        // Save default configs
        saveResource("tasks.yml", false);

        // Initialize components
        taskConfig = new TaskConfig(this);
        dataManager = new PlayerDataManager(this, taskConfig);
        taskListener = new TaskListener(this, taskConfig, dataManager);
        taskGUI = new TaskGUI(this, taskConfig, taskListener);

        // Register events
        getServer().getPluginManager().registerEvents(taskListener, this);
        getServer().getPluginManager().registerEvents(taskGUI, this);
        getServer().getPluginManager().registerEvents(this, this);

        // Register command
        DailyTaskCommand cmdExecutor = new DailyTaskCommand(this, taskConfig, taskListener, taskGUI);
        var cmd = getCommand("dailytask");
        if (cmd != null) {
            cmd.setExecutor(cmdExecutor);
            cmd.setTabCompleter(cmdExecutor);
        }

        // Cache online players (for /reload scenarios)
        for (var player : Bukkit.getOnlinePlayers()) {
            taskListener.cachePlayer(player.getUniqueId(), player.getName());
        }

        // Schedule midnight task refresh check (runs every minute)
        scheduleRefreshCheck();

        getLogger().info("DailyTask plugin enabled! Loaded "
                + taskConfig.getAllTasks().size() + " tasks.");
    }

    @Override
    public void onDisable() {
        // Save all cached player data
        taskListener.saveAll();
        getLogger().info("DailyTask plugin disabled!");
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        // Load player data on the player's region scheduler for Folia compatibility
        player.getScheduler().run(this, task -> {
            taskListener.cachePlayer(player.getUniqueId(), player.getName());
            PlayerTaskData data = taskListener.getData(player);
            if (data != null) {
                getLogger().info("Loaded " + data.getTaskIds().size()
                        + " daily tasks for " + player.getName());
            }
        }, null);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        var player = event.getPlayer();
        taskListener.uncachePlayer(player.getUniqueId());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        // Cleanup GUI slot maps
        Inventory inv = event.getInventory();
        taskGUI.cleanup(inv);
    }

    /**
     * Schedule a periodic check for daily task refresh.
     * On Folia, we use GlobalRegionScheduler to check every minute.
     */
    private void scheduleRefreshCheck() {
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(this, task -> {
            checkAndRefreshAllPlayers();
        }, 60L, 1200L); // Initial delay 3s (60 ticks), then every 60s
    }

    private void checkAndRefreshAllPlayers() {
        int refreshHour = taskConfig.getRefreshHour();
        int currentHour = LocalTime.now().getHour();

        // Only check near the refresh hour (within the first 2 minutes)
        if (currentHour != refreshHour) return;

        String today = LocalDate.now().toString();

        for (var player : Bukkit.getOnlinePlayers()) {
            PlayerTaskData data = taskListener.getData(player);
            if (data == null) continue;

            if (!today.equals(data.getLastRefresh())) {
                taskListener.refreshPlayer(player.getUniqueId(), player.getName());
                player.sendMessage("§6[每日任务] §a你的每日任务已刷新！");
                getLogger().info("Refreshed daily tasks for " + player.getName());
            }
        }
    }
}
