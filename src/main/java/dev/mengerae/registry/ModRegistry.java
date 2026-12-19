package dev.mengerae.registry;

import java.util.function.Supplier;

import appeng.block.AEBaseBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.mengerae.MengerAE2;
import dev.mengerae.block.MengerPortBlock;
import dev.mengerae.blockentity.MengerPortBlockEntity;

public final class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MengerAE2.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MengerAE2.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MengerAE2.MODID);

    public static final DeferredBlock<MengerPortBlock> MENGER_PORT = BLOCKS.register("menger_port",
            () -> new MengerPortBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 8.0F)
                    .sound(SoundType.METAL)));

    // 用 AE2 的 AEBaseBlockItem：它会把 tooltip 委托给方块的 appendHoverText，
    // 普通 BlockItem（registerSimpleBlockItem）不会显示方块 tooltip。
    public static final DeferredItem<AEBaseBlockItem> MENGER_PORT_ITEM =
            ITEMS.register("menger_port", () -> new AEBaseBlockItem(MENGER_PORT.get(), new Item.Properties()));

    public static final Supplier<BlockEntityType<MengerPortBlockEntity>> MENGER_PORT_BE =
            BLOCK_ENTITIES.register("menger_port", () -> BlockEntityType.Builder
                    .of(MengerPortBlockEntity::new, MENGER_PORT.get())
                    .build(null));

    private ModRegistry() {
    }
}
