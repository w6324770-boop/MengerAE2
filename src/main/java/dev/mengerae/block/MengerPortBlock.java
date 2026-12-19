package dev.mengerae.block;

import java.util.List;

import appeng.block.AEBaseEntityBlock;
import dev.mengerae.blockentity.MengerPortBlockEntity;
import dev.mengerae.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * ME 门格接口：紧邻门格海绵放置并接入 ME 网络后，
 * 把网络中攒够阈值的流体“献祭”给门格海绵，使其永久变为无限。
 *
 * 继承 AE2 的 AEBaseEntityBlock，使方块被视为 AE 机器（扳手快速拆卸等）。
 */
public class MengerPortBlock extends AEBaseEntityBlock<MengerPortBlockEntity> {

    public MengerPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MengerPortBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MengerPortBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModRegistry.MENGER_PORT_BE.get() || level.isClientSide) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<MengerPortBlockEntity>) MengerPortBlockEntity::serverTick;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
            BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MengerPortBlockEntity port) {
            port.onNeighborChanged();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mengerae.menger_port.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.mengerae.menger_port.2").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.mengerae.menger_port.3").withStyle(ChatFormatting.RED));
    }
}
