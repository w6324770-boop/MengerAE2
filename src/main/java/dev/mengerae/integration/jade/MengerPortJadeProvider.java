package dev.mengerae.integration.jade;

import appeng.api.networking.IGrid;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.KeyCounter;
import dev.mengerae.blockentity.MengerPortBlockEntity;
import dev.mengerae.config.MengerConfig;
import dev.mengerae.data.AscensionData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * 门格接口的 Jade 显示：设备是否在线、门格海绵是否贴合、已飞升流体数量；
 * 按住 Shift 额外显示飞升阈值与最接近阈值的流体进度（用于诊断"判定"是否生效）。
 */
public class MengerPortJadeProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    public static final MengerPortJadeProvider INSTANCE = new MengerPortJadeProvider();
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("mengerae", "menger_port");

    private MengerPortJadeProvider() {
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof MengerPortBlockEntity port)) {
            return;
        }
        if (!(accessor.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        tag.putBoolean("online", port.isOnline());
        tag.putBoolean("sponge", port.isSpongeNearby());
        tag.putBoolean("mounted", port.isStorageActive());
        var data = AscensionData.get(serverLevel);
        tag.putInt("ascended", data.keys().size());
        long threshold = MengerConfig.ASCEND_THRESHOLD_MB.get();
        tag.putLong("threshold", threshold);

        // 找到网络里最接近阈值、尚未飞升的流体，便于玩家判断献祭进度
        IGrid grid = port.getGrid();
        if (grid != null) {
            KeyCounter inv = grid.getStorageService().getCachedInventory();
            long best = 0L;
            String bestId = "";
            for (var entry : inv) {
                if (entry.getKey() instanceof AEFluidKey fluidKey && !data.isInfinite(fluidKey)) {
                    long amount = entry.getLongValue();
                    if (amount > best) {
                        best = amount;
                        bestId = fluidKey.getId().toString();
                    }
                }
            }
            tag.putLong("topAmount", best);
            tag.putString("topFluid", bestId);
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();
        boolean online = tag.getBoolean("online");
        tooltip.add(Component.translatable(online ? "jade.mengerae.online" : "jade.mengerae.offline")
                .withStyle(online ? ChatFormatting.GREEN : ChatFormatting.RED));

        boolean sponge = tag.getBoolean("sponge");
        tooltip.add(Component.translatable(sponge ? "jade.mengerae.sponge_yes" : "jade.mengerae.sponge_no")
                .withStyle(sponge ? ChatFormatting.GRAY : ChatFormatting.YELLOW));

        tooltip.add(Component.translatable("jade.mengerae.ascended", tag.getInt("ascended"))
                .withStyle(ChatFormatting.AQUA));

        if (accessor.showDetails()) {
            long threshold = tag.getLong("threshold");
            tooltip.add(Component.translatable("jade.mengerae.threshold", threshold)
                    .withStyle(ChatFormatting.DARK_GRAY));
            String topFluid = tag.getString("topFluid");
            if (!topFluid.isEmpty()) {
                tooltip.add(Component.translatable("jade.mengerae.progress",
                        topFluid, tag.getLong("topAmount"), threshold)
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }
}
