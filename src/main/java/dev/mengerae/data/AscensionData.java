package dev.mengerae.data;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;

/**
 * 已“飞升”为无限的流体列表。
 * 保存到主世界的数据存储中，整个存档（跨维度）共享。
 */
public class AscensionData extends SavedData {
    private static final String DATA_NAME = "mengerae_ascension";

    public static final SavedData.Factory<AscensionData> FACTORY =
            new SavedData.Factory<>(AscensionData::new, AscensionData::load, null);

    private final Set<AEFluidKey> infinite = new LinkedHashSet<>();

    public static AscensionData get(ServerLevel anyLevel) {
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public boolean isInfinite(AEFluidKey key) {
        return this.infinite.contains(key);
    }

    public Set<AEFluidKey> keys() {
        return this.infinite;
    }

    public void addInfinite(AEFluidKey key) {
        if (this.infinite.add(key)) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        for (AEFluidKey key : this.infinite) {
            list.add(key.toTagGeneric(registries));
        }
        tag.put("infinite_fluids", list);
        return tag;
    }

    public static AscensionData load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new AscensionData();
        var list = tag.getList("infinite_fluids", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var key = AEKey.fromTagGeneric(registries, list.getCompound(i));
            if (key instanceof AEFluidKey fluidKey) {
                data.infinite.add(fluidKey);
            }
        }
        return data;
    }
}
