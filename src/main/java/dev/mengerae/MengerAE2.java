package dev.mengerae;

import appeng.api.AECapabilities;
import appeng.api.ids.AECreativeTabIds;
import appeng.blockentity.AEBaseBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import dev.mengerae.blockentity.MengerPortBlockEntity;
import dev.mengerae.config.MengerConfig;
import dev.mengerae.registry.ModRegistry;

@Mod(MengerAE2.MODID)
public class MengerAE2 {
    public static final String MODID = "mengerae";

    public MengerAE2(IEventBus modEventBus, ModContainer modContainer) {
        ModRegistry.BLOCKS.register(modEventBus);
        ModRegistry.ITEMS.register(modEventBus);
        ModRegistry.BLOCK_ENTITIES.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, MengerConfig.SPEC);

        // 向 AE2 声明：本方块实体会暴露 IInWorldGridNodeHost，线缆据此发现并连接节点
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,
                    ModRegistry.MENGER_PORT_BE.get(),
                    (be, side) -> be);
            // 告知 AE2 基类本方块对应的 BE 类/类型（扳手拆卸、掉落保留设置等依赖它）
            ModRegistry.MENGER_PORT.get().setBlockEntity(
                    MengerPortBlockEntity.class, ModRegistry.MENGER_PORT_BE.get(), null, null);
            // 代表物品：自定义名称 / 内存卡用
            AEBaseBlockEntity.registerBlockEntityItem(
                    ModRegistry.MENGER_PORT_BE.get(), ModRegistry.MENGER_PORT_ITEM.get());
        });

        // 加入 AE2 主创造标签 → JEI 才会收录本物品及其配方
        modEventBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == AECreativeTabIds.MAIN) {
                event.accept(ModRegistry.MENGER_PORT_ITEM.get());
            }
        });
    }
}
