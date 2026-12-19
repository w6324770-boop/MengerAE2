package dev.mengerae.storage;

import appeng.api.storage.IStorageMounts;
import appeng.api.storage.IStorageProvider;
import dev.mengerae.blockentity.MengerPortBlockEntity;

/**
 * 作为网格节点服务挂载到存储系统；节点掉线 / 断信道 / 旁边没有门格海绵时自动取消挂载。
 */
public class PortStorageProvider implements IStorageProvider {
    private final MengerPortBlockEntity port;

    public PortStorageProvider(MengerPortBlockEntity port) {
        this.port = port;
    }

    @Override
    public void mountInventories(IStorageMounts storageMounts) {
        if (this.port.isStorageActive()) {
            storageMounts.mount(this.port.getStorage(), this.port.getStoragePriority());
        }
    }
}
