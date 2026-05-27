package com.example.dailytask;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

public class DailyTaskCommand implements CommandExecutor, TabCompleter {

    private final DailyTask plugin;
    private final TaskConfig taskConfig;
    private final TaskListener taskListener;
    private final TaskGUI taskGUI;

    public DailyTaskCommand(DailyTask plugin, TaskConfig taskConfig,
                            TaskListener taskListener, TaskGUI taskGUI) {
        this.plugin = plugin;
        this.taskConfig = taskConfig;
        this.taskListener = taskListener;
        this.taskGUI = taskGUI;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player) {
                if (sender.hasPermission("dailytask.use")) {
                    taskGUI.openGUI(player);
                } else {
                    sender.sendMessage("§c你没有权限使用每日任务。");
                }
            } else {
                sendHelp(sender, label);
            }
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "open":
            case "gui":
                return handleOpen(sender);
            case "list":
                return handleList(sender);
            case "claim":
                return handleClaim(sender, args);
            case "reload":
                return handleReload(sender);
            case "admin":
                return handleAdmin(sender, args, label);
            case "help":
                sendHelp(sender, label);
                return true;
            default:
                // Treat unknown subcommand as task claim ID?
                if (sender instanceof Player player && sender.hasPermission("dailytask.use")) {
                    taskGUI.openGUI(player);
                } else {
                    sendHelp(sender, label);
                }
                return true;
        }
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage("§6==== DailyTask 每日任务 ====");
        sender.sendMessage("§e/" + label + " §7- 打开任务GUI");
        sender.sendMessage("§e/" + label + " list §7- 查看今日任务列表");
        sender.sendMessage("§e/" + label + " claim <任务ID> §7- 领取任务奖励");
        sender.sendMessage("");
        if (sender.hasPermission("dailytask.admin")) {
            sender.sendMessage("§c【管理员指令】");
            sender.sendMessage("§e/" + label + " reload §7- 重载任务配置");
            sender.sendMessage("§e/" + label + " admin reset <玩家> §7- 重置玩家每日任务");
            sender.sendMessage("§e/" + label + " admin give <玩家> <任务ID> §7- 给玩家一个任务");
            sender.sendMessage("§e/" + label + " admin progress <玩家> §7- 查看玩家任务进度");
        }
    }

    private boolean handleOpen(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c该指令只能由玩家使用。");
            return true;
        }
        if (!sender.hasPermission("dailytask.use")) {
            sender.sendMessage("§c你没有权限。");
            return true;
        }
        taskGUI.openGUI(player);
        return true;
    }

    private boolean handleList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c该指令只能由玩家使用。");
            return true;
        }
        if (!sender.hasPermission("dailytask.use")) {
            sender.sendMessage("§c你没有权限。");
            return true;
        }

        PlayerTaskData data = taskListener.getData(player);
        if (data == null) {
            sender.sendMessage("§c任务数据未加载，请重新登录。");
            return true;
        }

        player.sendMessage("§6==== 今日任务 ====");
        int index = 1;
        for (String taskId : data.getTaskIds()) {
            Task task = taskConfig.getTask(taskId);
            if (task == null) continue;

            int progress = data.getProgress().getOrDefault(taskId, 0);
            boolean claimed = data.getClaimed().contains(taskId);
            boolean completed = progress >= task.getCount();

            String status;
            if (claimed) {
                status = "§6[已领取]";
            } else if (completed) {
                status = "§a[可领取]";
            } else {
                status = "§7[进行中]";
            }

            // Rarity color
            String rarityColor = getRarityColor(task.getRarity());
            player.sendMessage(status + " " + rarityColor + index + ". "
                    + task.getName().replace('&', '§')
                    + " §7- " + task.getDescription());
            player.sendMessage("  §7进度: §e" + progress + "§7/§e" + task.getCount());

            if (completed && !claimed) {
                Component claimBtn = Component.text("  [点击领取]")
                        .color(NamedTextColor.GREEN)
                        .decorate(TextDecoration.UNDERLINED)
                        .clickEvent(ClickEvent.runCommand("/dt claim " + taskId));
                player.sendMessage(claimBtn);
            }
            index++;
        }
        return true;
    }

    private boolean handleClaim(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c该指令只能由玩家使用。");
            return true;
        }
        if (!sender.hasPermission("dailytask.use")) {
            sender.sendMessage("§c你没有权限。");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§c用法: /dt claim <任务ID>");
            sender.sendMessage("§7先用 /dt list 查看可领取的任务ID");
            return true;
        }

        String taskId = args[1];
        boolean success = taskListener.claimReward(player, taskId);
        if (success) {
            player.sendMessage("§6[每日任务] §a任务奖励已领取！");
        } else {
            player.sendMessage("§c无法领取: 任务未完成或已领取过。");
        }
        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("dailytask.admin")) {
            sender.sendMessage("§c你没有权限。");
            return true;
        }
        taskConfig.reload();
        sender.sendMessage("§a配置已重载！共加载 " + taskConfig.getAllTasks().size() + " 个任务。");
        return true;
    }

    private boolean handleAdmin(CommandSender sender, String[] args, String label) {
        if (!sender.hasPermission("dailytask.admin")) {
            sender.sendMessage("§c你没有权限。");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§c用法: /" + label + " admin <reset|give|progress> ...");
            return true;
        }

        switch (args[1].toLowerCase()) {
            case "reset":
                return handleAdminReset(sender, args);
            case "give":
                return handleAdminGive(sender, args);
            case "progress":
                return handleAdminProgress(sender, args);
            default:
                sender.sendMessage("§c未知管理子指令: " + args[1]);
                return true;
        }
    }

    private boolean handleAdminReset(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§c用法: /dt admin reset <玩家>");
            return true;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage("§c玩家不在线: " + args[2]);
            return true;
        }
        taskListener.refreshPlayer(target.getUniqueId(), target.getName());
        sender.sendMessage("§a已重置 " + target.getName() + " 的每日任务。");
        target.sendMessage("§6[每日任务] §e管理员已重置你的每日任务！");
        return true;
    }

    private boolean handleAdminGive(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage("§c用法: /dt admin give <玩家> <任务ID>");
            return true;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage("§c玩家不在线: " + args[2]);
            return true;
        }

        String taskId = args[3];
        Task task = taskConfig.getTask(taskId);
        if (task == null) {
            sender.sendMessage("§c任务不存在: " + taskId);
            return true;
        }

        PlayerTaskData data = taskListener.getData(target);
        if (data == null) {
            sender.sendMessage("§c玩家任务数据未加载。");
            return true;
        }

        if (data.getTaskIds().contains(taskId)) {
            sender.sendMessage("§c该玩家已经有这个任务了。");
            return true;
        }

        data.getTaskIds().add(taskId);
        data.getProgress().put(taskId, 0);
        sender.sendMessage("§a已给 " + target.getName() + " 添加任务: " + task.getName());
        target.sendMessage("§6[每日任务] §e管理员给你添加了一个额外任务: " + task.getName());
        return true;
    }

    private boolean handleAdminProgress(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§c用法: /dt admin progress <玩家>");
            return true;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage("§c玩家不在线: " + args[2]);
            return true;
        }

        PlayerTaskData data = taskListener.getData(target);
        if (data == null) {
            sender.sendMessage("§c玩家任务数据未加载。");
            return true;
        }

        sender.sendMessage("§6==== " + target.getName() + " 的任务进度 ====");
        sender.sendMessage("§7上次刷新: " + data.getLastRefresh());
        int index = 1;
        for (String taskId : data.getTaskIds()) {
            Task task = taskConfig.getTask(taskId);
            if (task == null) continue;

            int progress = data.getProgress().getOrDefault(taskId, 0);
            boolean claimed = data.getClaimed().contains(taskId);
            boolean completed = progress >= task.getCount();

            String status = claimed ? "§6✓" : (completed ? "§a●" : "§7○");
            sender.sendMessage(status + " " + index + ". §f" + task.getName()
                    + " §7[§e" + progress + "§7/§e" + task.getCount() + "§7]");
            index++;
        }
        return true;
    }

    private String getRarityColor(String rarity) {
        return switch (rarity.toLowerCase()) {
            case "normal" -> "§f";
            case "advanced" -> "§a";
            case "rare" -> "§b";
            case "rarer" -> "§d";
            case "epic" -> "§5";
            case "mythical" -> "§c§l";
            default -> "§7";
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command,
                                       String label, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("open", "list", "claim", "help"));
            if (sender.hasPermission("dailytask.admin")) {
                subs.addAll(List.of("reload", "admin"));
            }
            return filterStartsWith(subs, args[0]);
        }

        if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "claim":
                    return suggestTaskIdsForSender(sender);
                case "admin":
                    if (sender.hasPermission("dailytask.admin")) {
                        return filterStartsWith(List.of("reset", "give", "progress"), args[1]);
                    }
            }
        }

        if (args.length == 3) {
            if (args[0].equalsIgnoreCase("admin") &&
                    (args[1].equalsIgnoreCase("reset")
                            || args[1].equalsIgnoreCase("give")
                            || args[1].equalsIgnoreCase("progress"))) {
                return suggestOnlinePlayers(args[2]);
            }
        }

        if (args.length == 4) {
            if (args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("give")) {
                return filterStartsWith(new ArrayList<>(taskConfig.getAllTasks().keySet()), args[3]);
            }
        }

        return Collections.emptyList();
    }

    private List<String> suggestTaskIdsForSender(CommandSender sender) {
        if (!(sender instanceof Player player)) return Collections.emptyList();
        PlayerTaskData data = taskListener.getData(player);
        if (data == null) return Collections.emptyList();

        List<String> claimable = new ArrayList<>();
        for (String taskId : data.getTaskIds()) {
            if (!data.getClaimed().contains(taskId)) {
                Task task = taskConfig.getTask(taskId);
                if (task != null) {
                    int progress = data.getProgress().getOrDefault(taskId, 0);
                    if (progress >= task.getCount()) {
                        claimable.add(taskId);
                    }
                }
            }
        }
        return claimable;
    }

    private List<String> suggestOnlinePlayers(String partial) {
        List<String> names = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            names.add(p.getName());
        }
        return filterStartsWith(names, partial);
    }

    private List<String> filterStartsWith(List<String> options, String prefix) {
        List<String> result = new ArrayList<>();
        String lower = prefix.toLowerCase();
        for (String option : options) {
            if (option.toLowerCase().startsWith(lower)) {
                result.add(option);
            }
        }
        return result;
    }
}
