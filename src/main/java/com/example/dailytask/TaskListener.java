package com.example.dailytask;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TaskListener implements Listener {

    private final JavaPlugin plugin;
    private final TaskConfig taskConfig;
    private final PlayerDataManager dataManager;

    // Cache player data to avoid disk I/O on every event
    private final Map<UUID, PlayerTaskData> dataCache = new HashMap<>();

    public TaskListener(JavaPlugin plugin, TaskConfig taskConfig, PlayerDataManager dataManager) {
        this.plugin = plugin;
        this.taskConfig = taskConfig;
        this.dataManager = dataManager;
    }

    // --- Cache management ---

    public void cachePlayer(UUID uuid, String name) {
        dataCache.put(uuid, dataManager.loadPlayerData(uuid, name));
    }

    public void uncachePlayer(UUID uuid) {
        PlayerTaskData data = dataCache.remove(uuid);
        if (data != null) {
            dataManager.savePlayerData(data);
        }
    }

    public void saveAll() {
        for (Map.Entry<UUID, PlayerTaskData> entry : dataCache.entrySet()) {
            dataManager.savePlayerData(entry.getValue());
        }
    }

    public PlayerTaskData getData(Player player) {
        return dataCache.get(player.getUniqueId());
    }

    public void refreshPlayer(UUID uuid, String name) {
        dataManager.forceRefresh(uuid, name);
        dataCache.put(uuid, dataManager.loadPlayerData(uuid, name));
    }

    // --- Event handlers ---

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        String blockType = event.getBlock().getType().name();
        processTrigger(player, data, "blockBreak", blockType, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        String blockType = event.getBlockPlaced().getType().name();
        processTrigger(player, data, "blockPlace", blockType, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;

        Player player = event.getPlayer();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        Item caught = (Item) event.getCaught();
        String itemType = caught != null ? caught.getItemStack().getType().name() : null;
        processTrigger(player, data, "fish", itemType, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        PlayerTaskData data = getData(player);
        if (data == null) return;

        String itemType = event.getRecipe().getResult().getType().name();
        int amount = event.getRecipe().getResult().getAmount();

        // Determine actual crafted amount (shift-click may craft multiple)
        int crafted = amount;
        ItemStack cursor = event.getCursor();
        if (cursor != null && cursor.getType() != Material.AIR) {
            if (cursor.isSimilar(event.getRecipe().getResult())) {
                crafted = amount; // approximate for simplicity
            }
        }

        for (int i = 0; i < crafted; i++) {
            processTrigger(player, data, "craft", itemType, null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        PlayerTaskData data = getData(killer);
        if (data == null) return;

        String entityType = event.getEntity().getType().name();
        processTrigger(killer, data, "kill", null, entityType);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;

        PlayerTaskData data = getData(killer);
        if (data == null) return;

        processTrigger(killer, data, "killPlayer", null, "PLAYER");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        String itemType = event.getItem().getType().name();
        processTrigger(player, data, "consume", itemType, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        String itemType = event.getItem().getType().name();
        processTrigger(player, data, "enchant", itemType, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player player)) return;

        PlayerTaskData data = getData(player);
        if (data == null) return;

        String entityType = event.getEntity().getType().name();
        processTrigger(player, data, "breed", null, entityType);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTame(EntityTameEvent event) {
        if (!(event.getOwner() instanceof Player player)) return;

        PlayerTaskData data = getData(player);
        if (data == null) return;

        String entityType = event.getEntity().getType().name();
        processTrigger(player, data, "tame", null, entityType);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        Player player = event.getPlayer();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        String entityType = event.getEntity().getType().name();
        processTrigger(player, data, "shear", null, entityType);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PlayerTaskData data = getData(player);
        if (data == null) return;

        processTrigger(player, data, "chat", null, null);
    }

    // --- Core trigger logic ---

    private void processTrigger(Player player, PlayerTaskData data,
                                String triggerType, String itemName, String entityName) {
        // Submit tasks are handled via GUI click, not events
        if (triggerType.equalsIgnoreCase("submit")) return;

        boolean changed = false;

        for (String taskId : data.getTaskIds()) {
            Task task = taskConfig.getTask(taskId);
            if (task == null) continue;
            if (!task.getTriggerType().equalsIgnoreCase(triggerType)) continue;

            // Skip already claimed tasks
            if (data.getClaimed().contains(taskId)) continue;

            // Check item/entity filter if specified
            if (itemName != null && !task.matchesItem(itemName)) continue;
            if (entityName != null && !task.matchesEntity(entityName)) continue;

            // Skip if already at target count
            int current = data.getProgress().getOrDefault(taskId, 0);
            if (current >= task.getCount()) continue;

            int newProgress = dataManager.incrementProgress(data, taskId);
            changed = true;

            // Send progress message
            String progressMsg = task.formatMessage(task.getProgressMessage(), newProgress);
            if (progressMsg != null && !progressMsg.isEmpty()) {
                player.sendMessage(translateColors(progressMsg));
            }

            // Check completion
            if (newProgress >= task.getCount()) {
                dataManager.markCompleted(data, taskId);

                String completeMsg = task.formatMessage(task.getCompleteMessage(), newProgress);
                if (completeMsg != null && !completeMsg.isEmpty()) {
                    player.sendMessage(translateColors(completeMsg));
                }

                if (taskConfig.isAutoClaim()) {
                    grantRewards(player, task);
                    dataManager.markClaimed(data, taskId);
                }
            }
        }

        if (changed) {
            dataManager.savePlayerData(data);
        }
    }

    /**
     * Submit items from player inventory for a submit-type task.
     * Returns true if any items were submitted.
     */
    public boolean submitItems(Player player, String taskId) {
        PlayerTaskData data = getData(player);
        if (data == null) return false;

        Task task = taskConfig.getTask(taskId);
        if (task == null) return false;

        if (!task.getTriggerType().equalsIgnoreCase("submit")) return false;
        if (data.getClaimed().contains(taskId)) return false;

        int current = data.getProgress().getOrDefault(taskId, 0);
        int needed = task.getCount() - current;
        if (needed <= 0) return false;

        org.bukkit.Material mat = org.bukkit.Material.getMaterial(task.getTriggerItem());
        if (mat == null) {
            plugin.getLogger().warning("Invalid submit item for task " + taskId + ": " + task.getTriggerItem());
            return false;
        }

        // Count how many the player has
        int has = 0;
        for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == mat) {
                has += item.getAmount();
            }
        }

        int toSubmit = Math.min(needed, has);
        if (toSubmit <= 0) return false;

        // Remove items from inventory
        int remaining = toSubmit;
        for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
            if (remaining <= 0) break;
            if (item != null && item.getType() == mat) {
                int take = Math.min(remaining, item.getAmount());
                item.setAmount(item.getAmount() - take);
                remaining -= take;
            }
        }

        int newProgress = dataManager.addProgress(data, taskId, toSubmit);

        // Send progress message
        String progressMsg = task.formatMessage(task.getProgressMessage(), newProgress);
        if (progressMsg != null && !progressMsg.isEmpty()) {
            player.sendMessage(translateColors(progressMsg));
        }

        player.sendMessage("§6[每日任务] §7已提交 §e" + toSubmit + " §7个物品，进度: §e"
                + newProgress + "§7/§e" + task.getCount());

        // Check completion
        if (newProgress >= task.getCount()) {
            dataManager.markCompleted(data, taskId);

            String completeMsg = task.formatMessage(task.getCompleteMessage(), newProgress);
            if (completeMsg != null && !completeMsg.isEmpty()) {
                player.sendMessage(translateColors(completeMsg));
            }

            if (taskConfig.isAutoClaim()) {
                grantRewards(player, task);
                dataManager.markClaimed(data, taskId);
            }
        }

        dataManager.savePlayerData(data);
        return true;
    }

    /**
     * Translate & color codes to § for legacy string messages.
     */
    private static String translateColors(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    /**
     * Execute all reward commands for a task.
     */
    public void grantRewards(Player player, Task task) {
        for (String cmd : task.getRewards()) {
            String processed = cmd.replace("%player%", player.getName())
                    .replace("%task_id%", task.getId())
                    .replace("%task_name%", task.getId());

            // Use GlobalRegionScheduler for Folia compatibility
            Bukkit.getGlobalRegionScheduler().execute(plugin, () -> {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed);
            });
        }

        plugin.getLogger().info("Player " + player.getName()
                + " claimed rewards for task " + task.getId());
    }

    /**
     * Claim a specific task reward manually. Returns true if successful.
     */
    public boolean claimReward(Player player, String taskId) {
        PlayerTaskData data = getData(player);
        if (data == null) return false;

        Task task = taskConfig.getTask(taskId);
        if (task == null) return false;

        if (data.getClaimed().contains(taskId)) return false;

        int progress = data.getProgress().getOrDefault(taskId, 0);
        if (progress < task.getCount()) return false;

        grantRewards(player, task);
        dataManager.markClaimed(data, taskId);
        dataManager.savePlayerData(data);

        String completeMsg = task.formatMessage(task.getCompleteMessage(), progress);
        if (completeMsg != null && !completeMsg.isEmpty()) {
            player.sendMessage(translateColors(completeMsg));
        }
        return true;
    }
}
