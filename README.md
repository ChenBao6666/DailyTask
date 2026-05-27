# DailyTask

每日任务插件，玩家完成各类动作触发进度累计，达成目标后自动执行指令发放奖励。每天午夜刷新一组全新任务。

**支持平台**: Luminol / Folia / Paper 1.21.x

## 功能

- **13 种任务触发类型**：挖掘、放置、钓鱼、合成、击杀、PVP、消耗、附魔、繁殖、驯服、剪毛、聊天、提交物品
- **6 级稀有度**：普通 / 进阶 / 稀有 / 罕见 / 史诗 / 传说，加权随机抽取
- **每日刷新**：每天自动刷新每个玩家的任务，时间可配置
- **箱子 GUI**：`/dt` 打开图形界面查看进度并领取奖励
- **进度实时追踪**：触发动作时发送进度消息
- **热重载**：`/dt reload` 无需重启服务端
- **Folia 兼容**：全程使用 GlobalRegionScheduler / PlayerScheduler

## 指令

| 指令 | 说明 | 权限 |
|------|------|------|
| `/dt` / `/dailytask` | 打开任务 GUI | `dailytask.use` (默认所有玩家) |
| `/dt list` | 文字列表查看今日任务和进度 | `dailytask.use` |
| `/dt claim <任务ID>` | 手动领取已完成任务的奖励 | `dailytask.use` |
| `/dt reload` | 热重载 tasks.yml 配置 | `dailytask.admin` (默认 OP) |
| `/dt admin reset <玩家>` | 重置玩家的每日任务 | `dailytask.admin` |
| `/dt admin give <玩家> <任务ID>` | 给玩家额外追加一个任务 | `dailytask.admin` |
| `/dt admin progress <玩家>` | 查看玩家当前任务进度 | `dailytask.admin` |

别名：`/dt`、`/dtask`

## 配置文件

`plugins/DailyTask/tasks.yml`

```yaml
settings:
  dailyTaskCount: 10      # 每个玩家每天分配几个任务
  refreshHour: 0          # 刷新时间（24小时制）
  autoClaim: true         # 完成后自动发奖励，false 则需手动 /dt claim
  rarityWeights:          # 稀有度抽取权重（越大越容易出现）
    normal: 50
    advanced: 30
    rare: 15
    rarer: 8
    epic: 4
    mythical: 2

tasks:
  lumberjack:                           # 任务 ID（唯一）
    name: "&f伐木工"                     # 显示名称
    rarity: normal                      # 稀有度
    description: "砍伐20个原木"           # 描述
    count: 20                           # 需要完成的数量
    type: blockBreak                    # 触发器类型
    item: OAK_LOG                       # 匹配的物品/方块（留空则不限）
    rewards:                            # 奖励指令列表
      - "ply give %player% eternal 320 完成每日任务: %name%"
    messages:
      progress: "&a进度: &e%progress%&7/&e%count%"
      complete: "&6[每日任务] &a恭喜完成 &e%name% &a！"
```

### 占位符

| 占位符 | 使用场景 | 说明 |
|--------|---------|------|
| `%player%` | rewards 指令 | 玩家名 |
| `%task_id%` | rewards 指令 | 任务内部 ID |
| `%task_name%` | rewards 指令 | 任务 ID（色码已去除） |
| `%name%` | messages / rewards 指令 | 任务显示名 |
| `%progress%` | messages | 当前进度 |
| `%count%` | messages | 目标数量 |
| `%description%` | messages | 任务描述 |

### 触发器类型一览

| 类型 | 说明 | 可选过滤字段 |
|------|------|------------|
| `blockBreak` | 破坏方块 | `item` (方块 Material 名) |
| `blockPlace` | 放置方块 | `item` |
| `fish` | 钓到鱼 | `item` (不填则任何鱼) |
| `craft` | 合成物品 | `item` |
| `kill` | 击杀生物 | `entity` (EntityType 名) |
| `killPlayer` | 击杀玩家 (PVP) | 无需过滤 |
| `consume` | 消耗/吃食物 | `item` |
| `enchant` | 附魔物品 | `item` |
| `breed` | 繁殖动物 | `entity` |
| `tame` | 驯服动物 | `entity` |
| `shear` | 剪毛 | `entity` |
| `chat` | 发送聊天消息 | 无需过滤 |
| `submit` | 提交物品 | `item` (Material 名) — 点击 GUI 提交背包物品 |

### 稀有度

| 稀有度 | 显示名 | 默认权重 |
|--------|--------|---------|
| `normal` | §f普通 | 50 |
| `advanced` | §a进阶 | 30 |
| `rare` | §b稀有 | 15 |
| `rarer` | §d罕见 | 8 |
| `epic` | §5史诗 | 4 |
| `mythical` | §c§l传说 | 2 |

### 玩家数据

`plugins/DailyTask/data/<uuid>.yml`

```yaml
playerName: "玩家名"
lastRefresh: "2026-05-27"
taskIds:             # 今日分配的任务 ID 列表
  - lumberjack
  - zombie_hunter
progress:            # 各任务当前进度
  lumberjack: 12
  zombie_hunter: 5
completed: []        # 已达到目标的任务
claimed: []          # 已发放奖励的任务
```

## 依赖

- Minecraft 1.21.x
- Luminol / Folia / Paper 服务端
- Java 21+

## 构建

使用 Maven：

```bash
mvn clean package
```

或手动编译：

```bash
javac -cp "<server-jar>:<libraries>/*" -d target/classes src/main/java/com/example/dailytask/*.java
cp src/main/resources/plugin.yml target/classes/
jar cf DailyTask.jar -C target/classes .
```

## 许可证

WTFPL
