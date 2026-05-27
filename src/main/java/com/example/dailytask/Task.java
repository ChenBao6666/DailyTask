package com.example.dailytask;

import java.util.Collections;
import java.util.List;

/**
 * Immutable data object representing a task definition from tasks.yml.
 */
public class Task {

    private final String id;
    private final String name;
    private final String rarity;
    private final String description;
    private final int count;
    private final String triggerType;
    private final String triggerItem;
    private final String triggerEntity;
    private final List<String> rewards;
    private final String progressMessage;
    private final String completeMessage;

    public Task(String id, String name, String rarity, String description,
                int count, String triggerType, String triggerItem,
                String triggerEntity, List<String> rewards,
                String progressMessage, String completeMessage) {
        this.id = id;
        this.name = name;
        this.rarity = rarity != null ? rarity : "normal";
        this.description = description;
        this.count = count;
        this.triggerType = triggerType;
        this.triggerItem = triggerItem != null ? triggerItem.toUpperCase() : null;
        this.triggerEntity = triggerEntity != null ? triggerEntity.toUpperCase() : null;
        this.rewards = List.copyOf(rewards);
        this.progressMessage = progressMessage;
        this.completeMessage = completeMessage;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getRarity() { return rarity; }
    public String getDescription() { return description; }
    public int getCount() { return count; }
    public String getTriggerType() { return triggerType; }
    public String getTriggerItem() { return triggerItem; }
    public String getTriggerEntity() { return triggerEntity; }
    public List<String> getRewards() { return Collections.unmodifiableList(rewards); }
    public String getProgressMessage() { return progressMessage; }
    public String getCompleteMessage() { return completeMessage; }

    /**
     * Format a message string with placeholders replaced.
     */
    public String formatMessage(String template, int progress) {
        if (template == null || template.isEmpty()) return null;
        return template
                .replace("%name%", name)
                .replace("%progress%", String.valueOf(progress))
                .replace("%count%", String.valueOf(count))
                .replace("%description%", description);
    }

    /**
     * Check if the given item/block material matches this task's target item.
     * If this task has no triggerItem, any item matches (general task).
     */
    public boolean matchesItem(String materialName) {
        if (triggerItem == null || triggerItem.isEmpty()) return true;
        return triggerItem.equalsIgnoreCase(materialName);
    }

    /**
     * Check if the given entity type matches this task's target entity.
     * If this task has no triggerEntity, any entity matches (general kill-all task).
     */
    public boolean matchesEntity(String entityTypeName) {
        if (triggerEntity == null || triggerEntity.isEmpty()) return true;
        return triggerEntity.equalsIgnoreCase(entityTypeName);
    }
}
