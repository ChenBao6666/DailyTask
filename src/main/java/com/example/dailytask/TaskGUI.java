package com.example.dailytask;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class TaskGUI implements Listener {

    private static final String TITLE = "每日任务";
    private static final int ROWS = 5; // 45 slots, 10 tasks in 2 rows of 5

    private static final LegacyComponentSerializer SERIALIZER =
            LegacyComponentSerializer.legacySection();

    private final JavaPlugin plugin;
    private final TaskConfig taskConfig;
    private final TaskListener taskListener;

    private final Map<Inventory, Map<Integer, String>> guiSlotMaps = new HashMap<>();

    private static final Map<String, Material> RARITY_ICONS = Map.of(
            "normal", Material.WHITE_WOOL,
            "advanced", Material.LIME_WOOL,
            "rare", Material.LIGHT_BLUE_WOOL,
            "rarer", Material.PURPLE_WOOL,
            "epic", Material.MAGENTA_WOOL,
            "mythical", Material.RED_WOOL
    );

    private static final Map<String, String> RARITY_NAMES = Map.of(
            "normal", "§f普通",
            "advanced", "§a进阶",
            "rare", "§b稀有",
            "rarer", "§d罕见",
            "epic", "§5史诗",
            "mythical", "§c§l传说"
    );

    private static final Map<String, String> TRIGGER_NAMES = Map.ofEntries(
            Map.entry("blockBreak", "§e挖掘方块"),
            Map.entry("blockPlace", "§e放置方块"),
            Map.entry("fish", "§e钓鱼"),
            Map.entry("craft", "§e合成物品"),
            Map.entry("kill", "§e击杀生物"),
            Map.entry("killPlayer", "§e击杀玩家(PVP)"),
            Map.entry("consume", "§e消耗物品"),
            Map.entry("enchant", "§e附魔"),
            Map.entry("breed", "§e繁殖动物"),
            Map.entry("tame", "§e驯服动物"),
            Map.entry("shear", "§e剪羊毛"),
            Map.entry("chat", "§e聊天"),
            Map.entry("submit", "§e提交物品")
    );

    // Chinese display names for all materials/entities
    private static final Map<String, String> ZH_NAMES = new HashMap<>();
    static {
        // Blocks
        ZH_NAMES.put("ACACIA_LOG", "金合欢原木");
        ZH_NAMES.put("ANCIENT_DEBRIS", "远古残骸");
        ZH_NAMES.put("ANDESITE", "安山岩");
        ZH_NAMES.put("ANVIL", "铁砧");
        ZH_NAMES.put("BASALT", "玄武岩");
        ZH_NAMES.put("BEACON", "信标");
        ZH_NAMES.put("BIRCH_LOG", "白桦原木");
        ZH_NAMES.put("BIRCH_PLANKS", "白桦木板");
        ZH_NAMES.put("BLACKSTONE", "黑石");
        ZH_NAMES.put("CALCITE", "方解石");
        ZH_NAMES.put("CHERRY_LOG", "樱花原木");
        ZH_NAMES.put("CHEST", "箱子");
        ZH_NAMES.put("CLAY", "粘土块");
        ZH_NAMES.put("COAL_ORE", "煤矿石");
        ZH_NAMES.put("COBBLED_DEEPSLATE", "深板岩圆石");
        ZH_NAMES.put("COBBLESTONE", "圆石");
        ZH_NAMES.put("COPPER_ORE", "铜矿石");
        ZH_NAMES.put("CRAFTING_TABLE", "工作台");
        ZH_NAMES.put("CRYING_OBSIDIAN", "哭泣黑曜石");
        ZH_NAMES.put("DARK_OAK_LOG", "深色橡木原木");
        ZH_NAMES.put("DEEPSLATE_COAL_ORE", "深层煤矿石");
        ZH_NAMES.put("DEEPSLATE_COPPER_ORE", "深层铜矿石");
        ZH_NAMES.put("DEEPSLATE_DIAMOND_ORE", "深层钻石矿石");
        ZH_NAMES.put("DEEPSLATE_EMERALD_ORE", "深层绿宝石矿石");
        ZH_NAMES.put("DEEPSLATE_IRON_ORE", "深层铁矿石");
        ZH_NAMES.put("DEEPSLATE_LAPIS_ORE", "深层青金石矿石");
        ZH_NAMES.put("DEEPSLATE_REDSTONE_ORE", "深层红石矿石");
        ZH_NAMES.put("DIAMOND_BLOCK", "钻石块");
        ZH_NAMES.put("DIAMOND_ORE", "钻石矿石");
        ZH_NAMES.put("DIORITE", "闪长岩");
        ZH_NAMES.put("DIRT", "泥土");
        ZH_NAMES.put("DISPENSER", "发射器");
        ZH_NAMES.put("DRIPSTONE_BLOCK", "滴水石块");
        ZH_NAMES.put("EMERALD_BLOCK", "绿宝石块");
        ZH_NAMES.put("EMERALD_ORE", "绿宝石矿石");
        ZH_NAMES.put("ENCHANTING_TABLE", "附魔台");
        ZH_NAMES.put("ENDER_CHEST", "末影箱");
        ZH_NAMES.put("END_STONE", "末地石");
        ZH_NAMES.put("FURNACE", "熔炉");
        ZH_NAMES.put("GLASS", "玻璃");
        ZH_NAMES.put("GLOWSTONE", "荧石");
        ZH_NAMES.put("GOLD_BLOCK", "金块");
        ZH_NAMES.put("GOLD_ORE", "金矿石");
        ZH_NAMES.put("GRANITE", "花岗岩");
        ZH_NAMES.put("GRAVEL", "沙砾");
        ZH_NAMES.put("HOPPER", "漏斗");
        ZH_NAMES.put("IRON_BLOCK", "铁块");
        ZH_NAMES.put("IRON_ORE", "铁矿石");
        ZH_NAMES.put("JUNGLE_LOG", "丛林原木");
        ZH_NAMES.put("LAPIS_ORE", "青金石矿石");
        ZH_NAMES.put("LODESTONE", "磁石");
        ZH_NAMES.put("MAGMA_BLOCK", "岩浆块");
        ZH_NAMES.put("MANGROVE_LOG", "红树原木");
        ZH_NAMES.put("MOSSY_COBBLESTONE", "苔石");
        ZH_NAMES.put("NETHERITE_BLOCK", "下界合金块");
        ZH_NAMES.put("NETHERRACK", "地狱岩");
        ZH_NAMES.put("NETHER_BRICKS", "下界砖块");
        ZH_NAMES.put("NETHER_GOLD_ORE", "下界金矿石");
        ZH_NAMES.put("NETHER_QUARTZ_ORE", "下界石英矿石");
        ZH_NAMES.put("OAK_LOG", "橡木原木");
        ZH_NAMES.put("OAK_PLANKS", "橡木木板");
        ZH_NAMES.put("OBSERVER", "侦测器");
        ZH_NAMES.put("OBSIDIAN", "黑曜石");
        ZH_NAMES.put("PISTON", "活塞");
        ZH_NAMES.put("PRISMARINE", "海晶石");
        ZH_NAMES.put("PRISMARINE_BRICKS", "海晶石砖");
        ZH_NAMES.put("PURPUR_BLOCK", "紫珀块");
        ZH_NAMES.put("REDSTONE_ORE", "红石矿石");
        ZH_NAMES.put("RED_SAND", "红沙");
        ZH_NAMES.put("RESPAWN_ANCHOR", "重生锚");
        ZH_NAMES.put("SAND", "沙子");
        ZH_NAMES.put("SANDSTONE", "砂岩");
        ZH_NAMES.put("SOUL_SAND", "灵魂沙");
        ZH_NAMES.put("SOUL_SOIL", "灵魂土");
        ZH_NAMES.put("SPRUCE_LOG", "云杉原木");
        ZH_NAMES.put("STICKY_PISTON", "粘性活塞");
        ZH_NAMES.put("TUFF", "凝灰岩");

        // Items
        ZH_NAMES.put("APPLE", "苹果");
        ZH_NAMES.put("BAKED_POTATO", "烤土豆");
        ZH_NAMES.put("BLAZE_ROD", "烈焰棒");
        ZH_NAMES.put("BONE", "骨头");
        ZH_NAMES.put("BOWL", "碗");
        ZH_NAMES.put("BREAD", "面包");
        ZH_NAMES.put("CARROT", "胡萝卜");
        ZH_NAMES.put("CHORUS_FRUIT", "紫颂果");
        ZH_NAMES.put("CLOCK", "时钟");
        ZH_NAMES.put("COAL", "煤炭");
        ZH_NAMES.put("COD", "生鳕鱼");
        ZH_NAMES.put("COMPASS", "指南针");
        ZH_NAMES.put("CONDUIT", "潮涌核心");
        ZH_NAMES.put("COOKED_BEEF", "牛排");
        ZH_NAMES.put("COOKED_CHICKEN", "熟鸡肉");
        ZH_NAMES.put("COOKED_COD", "熟鳕鱼");
        ZH_NAMES.put("COOKED_MUTTON", "熟羊肉");
        ZH_NAMES.put("COOKED_PORKCHOP", "熟猪排");
        ZH_NAMES.put("COOKED_RABBIT", "熟兔肉");
        ZH_NAMES.put("COOKED_SALMON", "熟鲑鱼");
        ZH_NAMES.put("COOKIE", "曲奇");
        ZH_NAMES.put("COPPER_INGOT", "铜锭");
        ZH_NAMES.put("DIAMOND", "钻石");
        ZH_NAMES.put("DIAMOND_AXE", "钻石斧");
        ZH_NAMES.put("DIAMOND_BOOTS", "钻石靴子");
        ZH_NAMES.put("DIAMOND_CHESTPLATE", "钻石胸甲");
        ZH_NAMES.put("DIAMOND_HELMET", "钻石头盔");
        ZH_NAMES.put("DIAMOND_LEGGINGS", "钻石护腿");
        ZH_NAMES.put("DIAMOND_PICKAXE", "钻石镐");
        ZH_NAMES.put("DIAMOND_SHOVEL", "钻石锹");
        ZH_NAMES.put("DIAMOND_SWORD", "钻石剑");
        ZH_NAMES.put("DRAGON_BREATH", "龙息");
        ZH_NAMES.put("DRAGON_EGG", "龙蛋");
        ZH_NAMES.put("DRAGON_HEAD", "龙头");
        ZH_NAMES.put("DRIED_KELP", "干海带");
        ZH_NAMES.put("ELYTRA", "鞘翅");
        ZH_NAMES.put("EMERALD", "绿宝石");
        ZH_NAMES.put("ENCHANTED_GOLDEN_APPLE", "附魔金苹果");
        ZH_NAMES.put("ENDER_PEARL", "末影珍珠");
        ZH_NAMES.put("END_CRYSTAL", "末影水晶");
        ZH_NAMES.put("FEATHER", "羽毛");
        ZH_NAMES.put("FLINT", "燧石");
        ZH_NAMES.put("GHAST_TEAR", "恶魂之泪");
        ZH_NAMES.put("GOLDEN_APPLE", "金苹果");
        ZH_NAMES.put("GOLDEN_CARROT", "金胡萝卜");
        ZH_NAMES.put("GOLD_INGOT", "金锭");
        ZH_NAMES.put("GUNPOWDER", "火药");
        ZH_NAMES.put("HEART_OF_THE_SEA", "海洋之心");
        ZH_NAMES.put("HONEY_BOTTLE", "蜂蜜瓶");
        ZH_NAMES.put("IRON_BOOTS", "铁靴子");
        ZH_NAMES.put("IRON_CHESTPLATE", "铁胸甲");
        ZH_NAMES.put("IRON_HELMET", "铁头盔");
        ZH_NAMES.put("IRON_INGOT", "铁锭");
        ZH_NAMES.put("IRON_LEGGINGS", "铁护腿");
        ZH_NAMES.put("IRON_PICKAXE", "铁镐");
        ZH_NAMES.put("IRON_SWORD", "铁剑");
        ZH_NAMES.put("LEATHER", "皮革");
        ZH_NAMES.put("MELON_SLICE", "西瓜片");
        ZH_NAMES.put("MUSHROOM_STEW", "蘑菇煲");
        ZH_NAMES.put("NAME_TAG", "命名牌");
        ZH_NAMES.put("NAUTILUS_SHELL", "鹦鹉螺壳");
        ZH_NAMES.put("NETHERITE_AXE", "下界合金斧");
        ZH_NAMES.put("NETHERITE_BOOTS", "下界合金靴子");
        ZH_NAMES.put("NETHERITE_CHESTPLATE", "下界合金胸甲");
        ZH_NAMES.put("NETHERITE_HELMET", "下界合金头盔");
        ZH_NAMES.put("NETHERITE_INGOT", "下界合金锭");
        ZH_NAMES.put("NETHERITE_LEGGINGS", "下界合金护腿");
        ZH_NAMES.put("NETHERITE_PICKAXE", "下界合金镐");
        ZH_NAMES.put("NETHERITE_SCRAP", "下界合金碎片");
        ZH_NAMES.put("NETHERITE_SHOVEL", "下界合金锹");
        ZH_NAMES.put("NETHERITE_SWORD", "下界合金剑");
        ZH_NAMES.put("NETHER_STAR", "下界之星");
        ZH_NAMES.put("NETHER_WART", "下界疣");
        ZH_NAMES.put("OAK_BOAT", "橡木船");
        ZH_NAMES.put("OAK_DOOR", "橡木门");
        ZH_NAMES.put("OAK_FENCE", "橡木栅栏");
        ZH_NAMES.put("OAK_SIGN", "橡木告示牌");
        ZH_NAMES.put("OAK_SLAB", "橡木台阶");
        ZH_NAMES.put("OAK_STAIRS", "橡木楼梯");
        ZH_NAMES.put("PHANTOM_MEMBRANE", "幻翼膜");
        ZH_NAMES.put("PRISMARINE_CRYSTALS", "海晶砂砾");
        ZH_NAMES.put("PRISMARINE_SHARD", "海晶碎片");
        ZH_NAMES.put("PUFFERFISH", "河豚");
        ZH_NAMES.put("PUMPKIN_PIE", "南瓜派");
        ZH_NAMES.put("SALMON", "生鲑鱼");
        ZH_NAMES.put("SCUTE", "海龟壳");
        ZH_NAMES.put("SHIELD", "盾牌");
        ZH_NAMES.put("SHULKER_SHELL", "潜影壳");
        ZH_NAMES.put("SLIME_BALL", "粘液球");
        ZH_NAMES.put("SPIDER_EYE", "蜘蛛眼");
        ZH_NAMES.put("STICK", "木棍");
        ZH_NAMES.put("STRING", "线");
        ZH_NAMES.put("SWEET_BERRIES", "甜浆果");
        ZH_NAMES.put("GLOW_BERRIES", "发光浆果");
        ZH_NAMES.put("BEETROOT", "甜菜根");
        ZH_NAMES.put("TNT_MINECART", "TNT矿车");
        ZH_NAMES.put("TORCH", "火把");
        ZH_NAMES.put("TOTEM_OF_UNDYING", "不死图腾");
        ZH_NAMES.put("TRIDENT", "三叉戟");
        ZH_NAMES.put("TROPICAL_FISH", "热带鱼");
        ZH_NAMES.put("WITHER_SKELETON_SKULL", "凋零骷髅头颅");
        ZH_NAMES.put("WOODEN_AXE", "木斧");
        ZH_NAMES.put("WOODEN_HOE", "木锄");
        ZH_NAMES.put("WOODEN_PICKAXE", "木镐");
        ZH_NAMES.put("WOODEN_SHOVEL", "木锹");
        ZH_NAMES.put("WOODEN_SWORD", "木剑");

        // Entities
        ZH_NAMES.put("BEE", "蜜蜂");
        ZH_NAMES.put("BLAZE", "烈焰人");
        ZH_NAMES.put("BREEZE", "旋风人");
        ZH_NAMES.put("CAT", "猫");
        ZH_NAMES.put("CAVE_SPIDER", "洞穴蜘蛛");
        ZH_NAMES.put("CHICKEN", "鸡");
        ZH_NAMES.put("COW", "牛");
        ZH_NAMES.put("CREEPER", "苦力怕");
        ZH_NAMES.put("DONKEY", "驴");
        ZH_NAMES.put("DROWNED", "溺尸");
        ZH_NAMES.put("ELDER_GUARDIAN", "远古守卫者");
        ZH_NAMES.put("ENDERMAN", "末影人");
        ZH_NAMES.put("ENDER_DRAGON", "末影龙");
        ZH_NAMES.put("EVOKER", "唤魔者");
        ZH_NAMES.put("FOX", "狐狸");
        ZH_NAMES.put("FROG", "青蛙");
        ZH_NAMES.put("GHAST", "恶魂");
        ZH_NAMES.put("GOAT", "山羊");
        ZH_NAMES.put("GUARDIAN", "守卫者");
        ZH_NAMES.put("HOGLIN", "疣猪兽");
        ZH_NAMES.put("HORSE", "马");
        ZH_NAMES.put("HUSK", "尸壳");
        ZH_NAMES.put("LLAMA", "羊驼");
        ZH_NAMES.put("MAGMA_CUBE", "岩浆怪");
        ZH_NAMES.put("MULE", "骡子");
        ZH_NAMES.put("PANDA", "熊猫");
        ZH_NAMES.put("PARROT", "鹦鹉");
        ZH_NAMES.put("PHANTOM", "幻翼");
        ZH_NAMES.put("PIG", "猪");
        ZH_NAMES.put("PIGLIN", "猪灵");
        ZH_NAMES.put("PIGLIN_BRUTE", "猪灵蛮兵");
        ZH_NAMES.put("PILLAGER", "掠夺者");
        ZH_NAMES.put("RABBIT", "兔子");
        ZH_NAMES.put("RAVAGER", "劫掠兽");
        ZH_NAMES.put("SHEEP", "绵羊");
        ZH_NAMES.put("SHULKER", "潜影贝");
        ZH_NAMES.put("SILVERFISH", "蠹虫");
        ZH_NAMES.put("SKELETON", "骷髅");
        ZH_NAMES.put("SLIME", "史莱姆");
        ZH_NAMES.put("SPIDER", "蜘蛛");
        ZH_NAMES.put("STRAY", "流浪者");
        ZH_NAMES.put("TRADER_LLAMA", "行商羊驼");
        ZH_NAMES.put("TURTLE", "海龟");
        ZH_NAMES.put("VINDICATOR", "卫道士");
        ZH_NAMES.put("WARDEN", "监守者");
        ZH_NAMES.put("WITCH", "女巫");
        ZH_NAMES.put("WITHER", "凋零");
        ZH_NAMES.put("WITHER_SKELETON", "凋零骷髅");
        ZH_NAMES.put("WOLF", "狼");
        ZH_NAMES.put("ZOGLIN", "僵尸疣猪兽");
        ZH_NAMES.put("ZOMBIE", "僵尸");
        ZH_NAMES.put("ZOMBIFIED_PIGLIN", "僵尸猪灵");
    }

    public TaskGUI(JavaPlugin plugin, TaskConfig taskConfig, TaskListener taskListener) {
        this.plugin = plugin;
        this.taskConfig = taskConfig;
        this.taskListener = taskListener;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void openGUI(Player player) {
        PlayerTaskData data = taskListener.getData(player);
        if (data == null) {
            player.sendMessage("§c你的任务数据尚未加载，请重新登录或联系管理员。");
            return;
        }

        Inventory gui = Bukkit.createInventory(null, ROWS * 9,
                Component.text(TITLE));

        Map<Integer, String> slotMap = new HashMap<>();

        // 10 tasks: row 2 (slots 10-14) + row 3 (slots 19-23), centered
        int[] slots = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
        int slotIdx = 0;
        for (String taskId : data.getTaskIds()) {
            if (slotIdx >= slots.length) break;
            Task task = taskConfig.getTask(taskId);
            if (task == null) continue;

            int progress = data.getProgress().getOrDefault(taskId, 0);
            boolean claimed = data.getClaimed().contains(taskId);
            boolean completed = progress >= task.getCount();

            int slot = slots[slotIdx];
            ItemStack icon = createTaskIcon(task, progress, claimed, completed);
            gui.setItem(slot, icon);
            slotMap.put(slot, taskId);
            slotIdx++;
        }

        // Info item at bottom center
        ItemStack infoItem = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = infoItem.getItemMeta();
        infoMeta.displayName(Component.text("§6每日任务说明")
                .decoration(TextDecoration.ITALIC, false));
        List<Component> infoLore = new ArrayList<>();
        infoLore.add(Component.text("§7完成每天随机分配的任务").decoration(TextDecoration.ITALIC, false));
        infoLore.add(Component.text("§7获取丰厚的奖励！").decoration(TextDecoration.ITALIC, false));
        infoLore.add(Component.text("§7任务每天 §c" + taskConfig.getRefreshHour() + ":00 §7刷新")
                .decoration(TextDecoration.ITALIC, false));
        infoLore.add(Component.empty());
        infoLore.add(Component.text("§a□ 绿色边框 = 可领取奖励").decoration(TextDecoration.ITALIC, false));
        infoLore.add(Component.text("§8□ 灰色边框 = 未完成").decoration(TextDecoration.ITALIC, false));
        infoLore.add(Component.text("§6★ 金色边框 = 已领取").decoration(TextDecoration.ITALIC, false));
        infoMeta.lore(infoLore);
        infoItem.setItemMeta(infoMeta);
        gui.setItem(40, infoItem);

        guiSlotMaps.put(gui, slotMap);
        player.openInventory(gui);
    }

    private ItemStack createTaskIcon(Task task, int progress, boolean claimed, boolean completed) {
        Material material = RARITY_ICONS.getOrDefault(task.getRarity(), Material.PAPER);
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        // Name with parsed & color codes
        String statusIcon;
        if (claimed) {
            statusIcon = "§6★ ";
        } else if (completed) {
            statusIcon = "§a✓ ";
        } else {
            statusIcon = "§8○ ";
        }
        String rarityLabel = RARITY_NAMES.getOrDefault(task.getRarity(), "§f" + task.getRarity());
        String taskNameConverted = task.getName().replace('&', '§');
        String combined = statusIcon + taskNameConverted + "  " + rarityLabel;
        meta.displayName(SERIALIZER.deserialize(combined)
                .decoration(TextDecoration.ITALIC, false));

        // Lore
        List<Component> lore = new ArrayList<>();
        lore.add(parseColors("§7" + task.getDescription()));
        lore.add(Component.empty());

        // Trigger type (Chinese)
        String triggerName = TRIGGER_NAMES.getOrDefault(task.getTriggerType(),
                "§7" + task.getTriggerType());
        lore.add(parseColors("§7类型: " + triggerName));

        // Target item/entity with Chinese display name
        if (task.getTriggerItem() != null) {
            String zhName = ZH_NAMES.getOrDefault(task.getTriggerItem(),
                    task.getTriggerItem().replace('_', ' ').toLowerCase());
            lore.add(parseColors("§7目标: §f" + zhName));
        }
        if (task.getTriggerEntity() != null) {
            String zhName = ZH_NAMES.getOrDefault(task.getTriggerEntity(),
                    task.getTriggerEntity().replace('_', ' ').toLowerCase());
            lore.add(parseColors("§7目标: §f" + zhName));
        }

        lore.add(Component.empty());

        // Progress bar
        lore.add(parseColors(buildProgressBar(progress, task.getCount(), claimed, completed)));
        lore.add(parseColors("§7进度: §e" + progress + "§7/§e" + task.getCount()));

        if (claimed) {
            lore.add(Component.empty());
            lore.add(Component.text("§6✔ 奖励已领取").decoration(TextDecoration.ITALIC, false));
        } else if (completed) {
            lore.add(Component.empty());
            lore.add(Component.text("§a点击领取奖励！").decoration(TextDecoration.ITALIC, false));
        } else if (task.getTriggerType().equalsIgnoreCase("submit")) {
            lore.add(Component.empty());
            lore.add(Component.text("§e点击提交物品！").decoration(TextDecoration.ITALIC, false));
        }

        meta.lore(lore);

        if (completed && !claimed) {
            meta.setEnchantmentGlintOverride(true);
        }

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Convert & color codes to Adventure Component using legacy serializer.
     */
    static Component parseColors(String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        return SERIALIZER.deserialize(text.replace('&', '§'))
                .decoration(TextDecoration.ITALIC, false);
    }

    private String buildProgressBar(int progress, int total, boolean claimed, boolean completed) {
        int barLength = 20;
        int filled = (int) ((progress / (double) total) * barLength);

        StringBuilder bar = new StringBuilder();
        if (claimed) {
            bar.append("§6");
        } else if (completed) {
            bar.append("§a");
        } else {
            bar.append("§7");
        }
        bar.append("[");

        for (int i = 0; i < barLength; i++) {
            if (i < filled) {
                if (claimed) {
                    bar.append("§6■");
                } else if (completed) {
                    bar.append("§a■");
                } else {
                    bar.append("§e■");
                }
            } else {
                bar.append("§8■");
            }
        }
        bar.append("§7]");
        return bar.toString();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() == null
                && event.getView().title().toString().contains(TITLE))) return;

        event.setCancelled(true);

        Inventory gui = event.getInventory();
        Map<Integer, String> slotMap = guiSlotMaps.get(gui);
        if (slotMap == null) return;

        int slot = event.getRawSlot();
        String taskId = slotMap.get(slot);
        if (taskId == null) return;

        Task task = taskConfig.getTask(taskId);
        if (task == null) return;

        PlayerTaskData data = taskListener.getData(player);
        if (data == null) return;

        // Submit-type tasks: consume items from inventory on click
        if (task.getTriggerType().equalsIgnoreCase("submit")
                && !data.getClaimed().contains(taskId)
                && data.getProgress().getOrDefault(taskId, 0) < task.getCount()) {

            boolean submitted = taskListener.submitItems(player, taskId);
            if (!submitted) {
                player.sendMessage("§c你没有足够的 §e" + task.getTriggerItem() + " §c可以提交！");
            }
            openGUI(player);
            return;
        }

        boolean success = taskListener.claimReward(player, taskId);
        if (success) {
            player.sendMessage("§6[每日任务] §a奖励已领取！");
        } else {
            if (data.getClaimed().contains(taskId)) {
                player.sendMessage("§c该任务奖励已经领取过了！");
            } else if (data.getProgress().getOrDefault(taskId, 0) < task.getCount()) {
                player.sendMessage("§c任务尚未完成！进度: §e"
                        + data.getProgress().getOrDefault(taskId, 0)
                        + "§7/§e" + task.getCount());
            }
        }

        openGUI(player);
    }

    public void cleanup(Inventory gui) {
        guiSlotMaps.remove(gui);
    }
}
