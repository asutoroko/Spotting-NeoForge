# Spotting / 索敌 · NeoForge

[English](#english) | [简体中文](#简体中文)

---

<a id="english"></a>

## English

An unofficial NeoForge tactical spotting mod independently rewritten from the gameplay concept of [Nova Committee's Spotting](https://github.com/Nova-Committee/Spotting). Press **C** to spot the living entity or player under your crosshair — highlight targets through walls with threat-colored outlines, receive distance & compass callouts, and hear built-in **Chinese, English, and Japanese young-female voice lines** out of the box with zero external voice packs, microphones, or online TTS dependencies.

Licensed under the [MIT License](LICENSE). See [1.21.1/src/main/resources/CREDITS.txt](1.21.1/src/main/resources/CREDITS.txt) for audio credits.

### Version Status

| Minecraft | Mod Version | NeoForge | Java | Status | Artifact |
| --- | --- | --- | --- | --- | --- |
| **1.21.1** | **v1.1.1** | 21.1.268 | 21 | **Active / Recommended** | `spotting-neoforge-1.21.1-1.1.1.jar` |
| 26.1 | v1.0.0 | 26.1.0.19-beta | 25 | *Original initial state (not yet updated)* | `spotting-neoforge-26.1-1.0.0.jar` |

> **Note on Minecraft 26.1:** The `26.1` module is currently kept in its original `v1.0.0` state and has not yet been updated to `v1.1.x` due to limited time. All new voice lines, client configuration, threat-colored outlines, and tactical features below apply to **Minecraft 1.21.1 (`v1.1.1`)**.

---

### Highlights in Minecraft 1.21.1 · v1.1.1

#### 1. Built-in Trilingual Girl-Voice Callouts (276 Clips)
- **Complete 3-language voice pack**: **92 Chinese + 92 English + 92 Japanese** clean young-female voice callouts generated via [TTSMaker](https://ttsmaker.cn/), encoded as crisp 24 kHz mono Ogg/Vorbis with natural loudness normalization (no robotic radio distortion).
- **Modded creatures supported automatically**: Any non-vanilla living entity (`namespace != minecraft`) automatically uses the generic *"Monster spotted!"* / *"那里有怪物！"* / *"モンスターを発見！"* callout, while text notices still display the creature's localized species name (and custom name if present).
- **Smart language fallback**: Under `AUTO` mode, Chinese locales use Chinese, Japanese locales use Japanese, and **all other languages automatically fall back to English**.
- **Balanced, entity-following audio**: Your own callouts play head-relative at a calibrated, comfortable loudness so standing still, sprinting, or flying sound identical and never lag behind. Teammates' callouts track their live position in 3D stereo space and attenuate smoothly out to `voice_radius` (48 blocks by default).

| Target | English | Chinese | Japanese |
| --- | --- | --- | --- |
| Creeper | Creeper spotted! | 那里有苦力怕！ | クリーパーを発見！ |
| Any Modded Creature | Monster spotted! | 那里有怪物！ | モンスターを発見！ |

#### 2. Per-Player Voice & Feedback Config (`config/spotting-client.toml` + In-Game UI)
Every player can customize their own experience independently — either by editing `config/spotting-client.toml` or directly in-game via **Mods → Spotting → Config**:

| Option | Default | Description |
| --- | --- | --- |
| `voice_language` | `AUTO` | Choose callout voice country/language: `AUTO`, `ZH`, `EN`, `JA`, or `OFF` |
| `voice_volume` | `1.0` | Voice callout volume multiplier (`0.1` – `2.0`) |
| `voice_pitch` | `1.0` | Fine-tune voice pitch (`0.75` – `1.35`) |
| `notice_mode` | `CHAT` | Text notice display: `CHAT`, `ACTION_BAR`, `BOTH`, or `OFF` |
| `show_distance_and_direction` | `true` | Append relative distance in meters & 8-way compass bearing (`18m · NE`) |
| `colored_outline` | `true` | Color spotted outlines by threat tier when the target has no scoreboard team |
| `tactical_ping` | `true` | Play a subtle tactical confirmation chime on spot & soft click on cooldown |
| `swing_hand` | `true` | Swing main hand when pressing the spot key |

#### 3. Threat-Colored Outlines & Tactical Intel
- **Threat-tier outline & text colors**:
  - **Boss** (`c:bosses` tag or hostile with ≥ 100 max HP, e.g., Ender Dragon, Wither, Warden, modded bosses): **Bold Magenta** (`#D966FF`)
  - **Hostile**: **Red** (`#FF5555`)
  - **Neutral** (Wolf, Enderman, Piglin, Iron Golem, Bee): **Yellow** (`#FFDD55`) — **switches to Red in real time** if provoked while spotted!
  - **Friendly**: **Green** (`#55FF88`)
  - **Player**: **Cyan** (`#55EEFF`)
- **Non-destructive**: Purely client-side outline injection; never adds Glowing potion effects and **never overrides existing scoreboard team colors**.
- **Relative Distance & Compass**: Each teammate receives the distance and 8-way compass bearing calculated from **their own position** (e.g. `Alex spotted Creeper (18m · NE)`).
- **Cooldown HUD**: Pressing the spot key during cooldown displays a non-intrusive ActionBar countdown (`Spotting on cooldown (1.4s)`). Missing a target incurs **no cooldown**.

#### 4. Client Commands for Instant Voice Switching & Audition
- `/spotting voice` — Show current voice setting and active language.
- `/spotting voice <auto|zh|en|ja|off>` — Instantly switch voice nationality, persist to `spotting-client.toml`, and play a live sample.
- `/spotting preview [target]` — Audition any voice clip immediately (e.g. `/spotting preview creeper`, `/spotting preview ender_dragon`, `/spotting preview monster`).

#### 5. Persistent Advancements
Under the **Adventure** advancement tab, each player's successful spot count is persisted across deaths and restarts:
- **Keen Scout** (*Normal Task*): Successfully spot **100** targets.
- **All-Seeing Tactician** (*Challenge*, rewards 500 XP): Successfully spot **1,000** targets.

---

### Installation & Server Config

1. Download `spotting-neoforge-1.21.1-1.1.1.jar` from GitHub Releases, Modrinth, or `dist/1.21.1/`. Remove any older Spotting JAR first.
2. Put the JAR into your `mods` folder. For multiplayer, install **the exact same version on both server and all clients** (protocol `v3`).
3. Rebind the key anytime under **Options → Controls → Key Binds → Spotting** (default: **C**). Adjust voice volume via **Music & Sounds → Voice** or the in-game mod config.

Server settings are generated in `config/spotting-server.toml`:

| Field | Default | Meaning |
| --- | ---: | --- |
| `tracing_range` | `120.0` | Maximum line-of-sight range in blocks (`1.0` – `500.0`) |
| `spotting_cd` | `2` | Cooldown after a successful spot in seconds (`0` – `3600`) |
| `glowing_time` | `15` | Outline duration in seconds (`1` – `3600`) |
| `glowing_radius` | `500` | Viewer reception radius around the target in blocks (`1` – `500`) |
| `voice_radius` | `48` | Voice callout hearing radius around the spotter (`0` disables) |

### Building & Voice Tooling

- Build & run JUnit tests (requires JDK 21):
  ```powershell
  cd 1.21.1
  .\gradlew.bat test build
  ```
- Run headless GameTest server:
  ```powershell
  .\gradlew.bat -PgameTests runGameTestServer
  ```
- Regenerate or customize TTSMaker voice packs:
  1. `py tools/export-ttsmaker-scripts.py` — Exports ready-to-paste `zh.txt`, `en.txt`, `ja.txt` scripts (and short split parts) from `tools/voices.tsv`.
  2. Convert with 1000 ms paragraph pause on TTSMaker and place `zh.mp3`, `en.mp3`, `ja.mp3` (or `.wav`) in `.work/ttsmaker/`.
  3. `py tools/split-ttsmaker.py` — Automatically splits into 276 mono Vorbis clips and updates `sounds.json`.
  4. `py tools/check-voices.py <jar-path>` — Verifies all 276 packaged `.ogg` clips decode cleanly and are audible.

### Bug Reports & Contact

If you encounter any bugs, please contact: [cerquarti@163.com](mailto:cerquarti@163.com)

---

<a id="简体中文"></a>

## 简体中文

参照 [Nova Committee 的 Spotting](https://github.com/Nova-Committee/Spotting) 玩法独立重写的非官方 NeoForge 索敌模组。按 **C** 标记准星指向的生物或其他玩家——隔墙显示按威胁度着色的发光轮廓、附带距离与方位情报，并内置完整**中 / 英 / 日三语少女音播报**，无需外置语音包、Vocalized、麦克风或在线语音服务。

本项目遵循 [MIT 开源协议](LICENSE) 发布。音频署名见 [1.21.1/src/main/resources/CREDITS.txt](1.21.1/src/main/resources/CREDITS.txt)。

### 版本状态说明

| Minecraft | 模组版本 | NeoForge | Java | 当前状态 | 模组文件 |
| --- | --- | --- | --- | --- | --- |
| **1.21.1** | **v1.1.1** | 21.1.268 | 21 | **主力维护 / 推荐使用** | `spotting-neoforge-1.21.1-1.1.1.jar` |
| 26.1 | v1.0.0 | 26.1.0.19-beta | 25 | *原始初始状态（暂未更新）* | `spotting-neoforge-26.1-1.0.0.jar` |

> **关于 Minecraft 26.1 的说明**：`26.1` 目录目前保持在最初的原始状态（`v1.0.0`），暂时没有时间同步完善。以下所有新版三语少女音、客户端配置界面、威胁着色轮廓与指令功能均面向 **Minecraft 1.21.1（`v1.1.1`）**。

---

### Minecraft 1.21.1 · v1.1.1 核心特色

#### 1. 内置中 / 英 / 日全套少女音播报（共 276 条）
- **三语全覆盖**：通过 [TTSMaker](https://ttsmaker.cn/) 制作 **92 条中文 + 92 条英文 + 92 条日文** 清脆少女音播报（24 kHz 单声道 Ogg/Vorbis，采用自然人声响度标准化，去除旧版机械颤音滤镜）。
- **完美兼容其他模组生物**：凡非原版（`minecraft` 命名空间以外）的存活生物，语音一律统一播报为 **“那里有怪物！” / "Monster spotted!" / "モンスターを発見！"**；文字提示仍会自动显示该模组生物的本地化名称（有自定义命名时同时展示）。
- **智能语种回退**：在默认的 `AUTO` 模式下，简体/繁体/文言等中文语言使用中文播报，日语使用日文播报，**中、英、日以外的所有其他语言一律自动使用英语播报**。
- **均衡跟随音效**：自己触发索敌时采用随身柔和基准音量（无论静止、疾跑还是鞘翅高速飞行，音量完全一致且绝不滞后在原地）；附近队友的播报则每 tick 实时跟随队友位置并保留 3D 方向感，在 `voice_radius`（默认 48 格）内平滑衰减。

| 目标 | 中文 | 英文 | 日文 |
| --- | --- | --- | --- |
| 苦力怕 | 那里有苦力怕！ | Creeper spotted! | クリーパーを発見！ |
| 任意其他模组生物 | 那里有怪物！ | Monster spotted! | モンスターを発見！ |

#### 2. 客户端独立配置（`config/spotting-client.toml` + 游戏内可视化界面）
每位玩家可在联机时自由选择自己喜欢的播报国家与反馈风格，支持直接修改配置文件或在游戏内 **模组（Mods）→ 索敌 / Spotting → 配置（Config）** 中一键调节：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `voice_language` | `AUTO` | 选择播报语音国家：`AUTO`（跟随游戏语言）、`ZH`（强制中文）、`EN`（强制英文）、`JA`（强制日文）、`OFF`（静音） |
| `voice_volume` | `1.0` | 语音播报相对音量倍率（`0.1` ~ `2.0`） |
| `voice_pitch` | `1.0` | 少女音音调微调（`0.75` ~ `1.35`） |
| `notice_mode` | `CHAT` | 文字提示位置：`CHAT`（聊天栏）、`ACTION_BAR`（快捷栏上方）、`BOTH`（同时显示）、`OFF`（关闭） |
| `show_distance_and_direction` | `true` | 在提示中附加目标相对你的距离（米）与八方位方向（如 `18m · 东北`） |
| `colored_outline` | `true` | 目标没有计分板队伍时，按威胁等级为发光轮廓自动着色 |
| `tactical_ping` | `true` | 索敌成功与冷却时播放轻柔的战术确认提示音 |
| `swing_hand` | `true` | 按索敌键时挥动主手动作 |

#### 3. 威胁等级动态轮廓 + 战术距离方位情报
- **按威胁度智能着色（轮廓 + 文字同步）**：
  - **Boss**（含 `c:bosses` 标签或最大生命 ≥ 100 的敌对生物，如末影龙、凋灵、监守者及模组 Boss）：**醒目洋红/紫色**（`#D966FF`，文字加粗）
  - **敌对生物**：**红色**（`#FF5555`）
  - **中立生物**（狼、末影人、猪灵、铁傀儡、蜜蜂等）：**黄色**（`#FFDD55`）——若在标记期间被激怒，轮廓会**实时切换为红色**！
  - **友好生物**：**绿色**（`#55FF88`）
  - **其他玩家**：**青色**（`#55EEFF`）
- **无侵入渲染**：纯客户端轮廓附加，不给实体添加原版发光药水状态，也**绝不覆盖已有的计分板队伍颜色**。
- **因人而异的距离与方位**：每位范围内的队友都会看到**相对自己当前位置**的距离与八方位方向（例如：`欲见晓 发现了 苦力怕（18m · 东北）`）。
- **冷却轻提示**：冷却中按索敌键会在快捷栏上方提示剩余秒数（`索敌冷却中（1.4s）`），不刷屏聊天栏；瞄空不进入冷却。

#### 4. 客户端快捷指令（秒切配音国家 & 试听）
- `/spotting voice` — 查看当前语音配置与实际生效语种。
- `/spotting voice <auto|zh|en|ja|off>` — 游戏内即时切换配音国家并自动保存到配置文件，同时播放试听。
- `/spotting preview [生物ID]` — 随时试听任意生物的播报语音（例如 `/spotting preview creeper`、`/spotting preview ender_dragon`、`/spotting preview monster`）。

#### 5. 专属进度成就
位于原版 **冒险（Adventure）** 进度树下，玩家累计索敌次数支持跨死亡与重登持久化保存：
- **敏锐侦察兵**（普通成就）：累计成功索敌 **100** 次。
- **战场全知之眼**（挑战成就，奖励 500 经验）：累计成功索敌 **1000** 次。

---

### 安装与服务端配置

1. 从 GitHub Releases、Modrinth 或仓库的 `dist/1.21.1/` 获取 `spotting-neoforge-1.21.1-1.1.1.jar`，升级前先移除旧版 Spotting JAR。
2. 放入 `mods` 文件夹。联机时**服务端和所有客户端须安装同一版本**（网络协议升级为 `v3`）。
3. 可在「选项 → 控制 → 按键绑定 → 索敌」修改按键（默认 **C**），在「音乐和声音 → 声音 / Voice」或模组配置界面调整音量。

首次进入世界后会生成服务端配置 `config/spotting-server.toml`：

| 字段 | 默认值 | 含义 |
| --- | ---: | --- |
| `tracing_range` | `120.0` | 最远视线索敌距离，格（`1.0` ~ `500.0`） |
| `spotting_cd` | `2` | 索敌成功后冷却，秒（`0` ~ `3600`） |
| `glowing_time` | `15` | 发光轮廓持续时长，秒（`1` ~ `3600`） |
| `glowing_radius` | `500` | 目标周围的轮廓接收半径，格（`1` ~ `500`） |
| `voice_radius` | `48` | 按键者周围语音传播半径，格（`0` 关闭） |

### 开发构建与音频制作工具

- 运行单元测试并构建 `1.21.1`（需 JDK 21）：
  ```powershell
  cd 1.21.1
  .\gradlew.bat test build
  ```
- 运行无界面 GameTest 测试服：
  ```powershell
  .\gradlew.bat -PgameTests runGameTestServer
  ```
- 自定义/重制 TTSMaker 语音包：
  1. 运行 `py tools/export-ttsmaker-scripts.py` 从 `tools/voices.tsv` 导出三语待粘贴文本（含短分卷）。
  2. 在 TTSMaker 设置 **1000ms 段落停顿** 转换三语音频，放入 `.work/ttsmaker/`（命名为 `zh.mp3`、`en.mp3`、`ja.mp3` 或 `.wav`）。
  3. 运行 `py tools/split-ttsmaker.py` 自动按静音切分为 276 条单声道 Vorbis `.ogg` 并刷新 `sounds.json`。
  4. 运行 `py tools/check-voices.py <JAR路径>` 校验全部 276 条音频索引、声道、可解码性与响度。

### 问题反馈与联系

如果有任何 bug，请联系：[cerquarti@163.com](mailto:cerquarti@163.com)

---

## License / 开源协议

This project is open-sourced under the [MIT License](LICENSE).
本项目依据 [MIT 开源协议](LICENSE) 开源。
