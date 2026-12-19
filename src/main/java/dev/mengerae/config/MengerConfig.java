package dev.mengerae.config;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class MengerConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.LongValue ASCEND_THRESHOLD_MB = BUILDER
            .comment("网络中某种流体累计达到该数量（单位 mB，1000 mB = 1 B）后转为无限。默认 12800 mB = 12.8 kB",
                    "Fluid amount (in mB) at which it ascends to infinite. Default 12800 mB = 12.8 kB")
            .defineInRange("ascendThresholdMb", 12800L, 1L, Long.MAX_VALUE / 4);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> SACRIFICE_BLACKLIST = BUILDER
            .comment("永不自动献祭为无限的流体 ID 列表（写成 \"命名空间:流体名\"，按流体种类匹配、忽略组件差异）",
                    "例如：[\"minecraft:lava\", \"minecraft:water\"]（改完需重启游戏生效）",
                    "Fluid IDs that are never auto-sacrificed to become infinite, e.g. [\"minecraft:lava\", \"minecraft:water\"]")
            .defineListAllowEmpty("sacrificeBlacklist", List.of(), () -> "",
                    o -> o instanceof String s && ResourceLocation.tryParse(s) != null);

    public static final ModConfigSpec.BooleanValue CONSUME_ON_ASCEND = BUILDER
            .comment("转为无限时，是否先把网络中该阈值数量的流体抽走（献祭给门格海绵）",
                    "Whether to consume the threshold amount from the network when a fluid ascends")
            .define("consumeOnAscend", true);

    public static final ModConfigSpec.IntValue SCAN_INTERVAL_TICKS = BUILDER
            .comment("扫描网络流体数量的间隔（单位：刻）", "Scan interval in ticks")
            .defineInRange("scanIntervalTicks", 20, 1, 1200);

    public static final ModConfigSpec.IntValue STORAGE_PRIORITY = BUILDER
            .comment("无限流体存储的优先级，数值越低越靠后被动用（默认 -1：先消耗真实流体，耗尽才用无限的）",
                    "Mount priority of the infinite storage; lower priority is used last")
            .defineInRange("storagePriority", -1, Integer.MIN_VALUE, Integer.MAX_VALUE);

    public static final ModConfigSpec.DoubleValue IDLE_POWER = BUILDER
            .comment("接口节点的空闲能耗（AE/t）", "Idle power usage of the port node (AE/t)")
            .defineInRange("idlePowerUsage", 2.0D, 0.0D, 10000.0D);

    public static final ModConfigSpec.BooleanValue REQUIRE_SPONGE = BUILDER
            .comment("接口是否必须紧邻门格海绵方块才工作", "Whether the port must touch a Menger Sponge block to work")
            .define("requireSpongeNeighbor", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private MengerConfig() {
    }
}
