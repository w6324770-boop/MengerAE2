package dev.mengerae.storage;

import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;

/**
 * 虚拟无限流体存储：
 * <ul>
 * <li>对“已飞升”的流体，getAvailableStacks 恒报 {@link Long#MAX_VALUE}
 * （终端显示为 9.22E，即 9223372036854775807 mB）</li>
 * <li>提取永远成功（凭空生成），存入永远拒绝（仍走网络里的普通存储）</li>
 * </ul>
 */
public class InfiniteFluidStorage implements MEStorage {
    private final Supplier<? extends Set<AEFluidKey>> infiniteKeys;
    private final Component description;

    public InfiniteFluidStorage(Supplier<? extends Set<AEFluidKey>> infiniteKeys, Component description) {
        this.infiniteKeys = infiniteKeys;
        this.description = description;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        // 只出不进
        return 0;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        MEStorage.checkPreconditions(what, amount, mode, source);
        if (amount <= 0 || !(what instanceof AEFluidKey key)) {
            return 0;
        }
        return this.infiniteKeys.get().contains(key) ? amount : 0;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        for (AEFluidKey key : this.infiniteKeys.get()) {
            out.add(key, Long.MAX_VALUE);
        }
    }

    @Override
    public Component getDescription() {
        return this.description;
    }
}
