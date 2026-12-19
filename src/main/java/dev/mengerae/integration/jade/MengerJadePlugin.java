package dev.mengerae.integration.jade;

import dev.mengerae.block.MengerPortBlock;
import dev.mengerae.blockentity.MengerPortBlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade（玉）集成入口。仅当安装了 Jade 时由其插件扫描加载；
 * 未安装 Jade 时本类不会被加载，因此 compileOnly 依赖即可，无需打包。
 */
@WailaPlugin
public class MengerJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        // 服务端：把在线状态等数据写进同步 tag（按方块实体类注册）
        registration.registerBlockDataProvider(MengerPortJadeProvider.INSTANCE, MengerPortBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // 客户端：渲染 tooltip（按方块类注册）
        registration.registerBlockComponent(MengerPortJadeProvider.INSTANCE, MengerPortBlock.class);
    }
}
