# MengerAE2 / 门格 ME

让铁砧工艺（AnvilCraft）的门格海绵接入应用能源（AE2）网络：

- 新方块 **ME 门格接口**（`mengerae:menger_port`）：紧邻门格海绵放置并接入 ME 网络
- 每 20 刻扫描一次网络库存：某种**流体**在网络中累计达到 **12800 mB（即终端里的 12.8 kB）**时，
  先把这部分流体从网络中抽走（献祭给门格海绵，可配置），然后该流体**永久转为无限**
- 无限流体在终端中显示为 **9.22E**（= `Long.MAX_VALUE` = 9223372036854775807 mB），可凭空提取
- 无限存储默认不接收存入（只出不进）、优先级默认 -1（网络里的真实流体耗尽后才动用无限）

适配：**Minecraft 1.21.1 · NeoForge 21.1.x · AE2 19.x · AnvilCraft 1.6.x（NeoForge）**

## 环境与构建

1. 安装 JDK 21 与 Gradle 8.9+（手机/PC 均可，建议在 PC 上构建）
2. **构建前必改** `gradle.properties`：
   - `ae2_version`：去 https://modrinth.com/mod/applied-energistics-2/versions?g=1.21.1 查最新 19.x 填入
   - `anvilcraft_version`：去 https://modrinth.com/mod/anvilcraft/versions?g=1.21.1 查 1.6.x 填入
   - `neo_version`：可换成 21.1.x 最新补丁
   - 若 Modrinth maven 拉不到，改用 `build.gradle` 里注释掉的 CurseMaven 坐标
3. 构建产物：`gradle build` → `build/libs/MengerAE2-<版本>.jar`

本地测试运行时，请把 AE2、铁砧工艺（会自带 AnvilLib）的 jar 放进 `run/mods` 目录。

## 游戏内使用

1. 合成接口：4× 门格海绵 + 2× AE2 存储总线 + 1× 工程处理器（见 `data/mengerae/recipe/menger_port.json`）
2. 把接口贴着**门格海绵**放置（默认必须紧邻，可用配置关闭）
3. 用 ME 线缆接入网络，保证有信道与供电（默认 2 AE/t）
4. 往网络里灌某种流体，攒到 12.8 kB 的下一轮扫描（默认 1 秒）后自动飞升
5. 终端里该流体变为 9.22E，可无限提取

## 配置（`config/mengerae-common.toml`）

| 配置 | 默认 | 说明 |
| --- | --- | --- |
| `ascendThresholdMb` | `12800` | 飞升阈值，单位 mB（1000 mB = 终端 1 B） |
| `sacrificeBlacklist` | `[]` | **永不自动献祭的流体 ID 列表**，如 `["minecraft:lava", "minecraft:water"]` |
| `consumeOnAscend` | `true` | 飞升时是否先从网络抽走阈值数量的流体 |
| `scanIntervalTicks` | `20` | 扫描间隔（刻） |
| `storagePriority` | `-1` | 无限存储挂载优先级，越低越靠后被动用 |
| `idlePowerUsage` | `2.0` | 节点空闲能耗 AE/t |
| `requireSpongeNeighbor` | `true` | 是否必须紧邻门格海绵才工作 |

## 已知边界（设计取舍，注意平衡）

- 已飞升的流体**不要再往网络里存入**：任何真实存量与 9.22E 相加会溢出成负数显示（无害但难看）
- 飞升列表按存档保存（主世界 `data/mengerae_ascension.dat`），跨维度共享；删除该文件可重置
- 多个接口共享同一份飞升列表，同种流体不会重复献祭
- AE2 的“无限”就是 `Long.MAX_VALUE`：提取速度仍受 ME 网络信道、接口与总线吞吐限制
- 铁砧工艺更新极快：若编译报 `dev.dubhe.anvilcraft.block.MengerSpongeBlock` 找不到，
  对照其 GitHub `releases/1.21/1.6` 分支确认类名与门格海绵注册 id（`anvilcraft:menger_sponge`）

## 目录结构

```
src/main/java/dev/mengerae/
  MengerAE2.java            模组入口
  config/MengerConfig.java  配置（ModConfigSpec）
  registry/ModRegistry.java 方块 / 物品 / 方块实体注册
  block/MengerPortBlock.java        接口方块（含服务端 ticker、tooltip）
  blockentity/MengerPortBlockEntity.java  网格节点生命周期 + 飞升扫描
  storage/InfiniteFluidStorage.java   9.22E 虚拟存储（只出不进）
  storage/PortStorageProvider.java    存储挂载服务
  data/AscensionData.java             飞升流体持久化（SavedData）
src/main/resources/
  META-INF/neoforge.mods.toml         依赖声明（neoforge / ae2 / anvilcraft）
  assets/mengerae/...                 语言、模型、贴图
  data/mengerae/...                   配方、战利品表
```

## 许可

MIT。铁砧工艺为 LGPL-3.0（本附属仅通过方块注册名 `anvilcraft:menger_sponge` 判断，不引用其内部类、未复制其代码）。
