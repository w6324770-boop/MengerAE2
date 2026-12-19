package dev.mengerae.blockentity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.IStorageProvider;
import appeng.api.util.AECableType;
import appeng.blockentity.AEBaseBlockEntity;
import dev.mengerae.config.MengerConfig;
import dev.mengerae.data.AscensionData;
import dev.mengerae.registry.ModRegistry;
import dev.mengerae.storage.InfiniteFluidStorage;
import dev.mengerae.storage.PortStorageProvider;

/**
 * 继承 AE2 的 AEBaseBlockEntity，使本方块被 AE2 识别为"机器"：
 * 扳手（含 Shift）快速拆卸、内存卡、自定义名称等均由基类提供。
 * 网格节点生命周期仍自行管理（照 AENetworkedBlockEntity 的模式）。
 */
public class MengerPortBlockEntity extends AEBaseBlockEntity implements IActionHost, IInWorldGridNodeHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(MengerPortBlockEntity.class);
    private static final IActionSource ACTION_SOURCE = IActionSource.empty();
    /**
     * 门格海绵的方块注册 id（已从 AnvilCraft 1.6.1 官方 jar 的 blockstates 核实）。
     * 用注册名而不是 instanceof 内部类，避免 AnvilCraft 更新后类路径变化导致 NoClassDefFoundError。
     */
    private static final ResourceLocation MENGER_SPONGE_ID = ResourceLocation.parse("anvilcraft:menger_sponge");

    private final IManagedGridNode mainNode = GridHelper.createManagedNode(this, new NodeListener())
            .setFlags(GridFlags.REQUIRE_CHANNEL)
            // 关键：标记为世界中可发现的节点，AE2 线缆才能连接（漏掉这个线缆就连不上）
            .setInWorldNode(true)
            .setIdlePowerUsage(MengerConfig.IDLE_POWER.get())
            .addService(IStorageProvider.class, new PortStorageProvider(this))
            .setTagName("mengerae_node");

    private final InfiniteFluidStorage storage = new InfiniteFluidStorage(
            this::infiniteKeys,
            Component.translatable("block.mengerae.menger_port"));

    private boolean spongeNearby = false;
    /** ManagedGridNode 是一次性的，二次 create() 会抛异常 → 加守卫 */
    private boolean nodeCreated = false;
    private long tickCount = 0;

    public MengerPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.MENGER_PORT_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------
    // 生命周期（与 AE2 AENetworkedBlockEntity 相同的模式）
    // ------------------------------------------------------------------

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (this.level != null && !this.level.isClientSide) {
            GridHelper.onFirstTick(this, MengerPortBlockEntity::onFirstTick);
        }
    }

    private void onFirstTick() {
        if (this.nodeCreated || this.mainNode.isReady()) {
            return;
        }
        this.nodeCreated = true;
        this.spongeNearby = computeSpongeNearby();
        this.mainNode.create(getLevel(), getBlockPos());
        refreshMount();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        this.mainNode.destroy();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.mainNode.destroy();
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.mainNode.saveToNBT(tag);
    }

    /**
     * 注意：AEBaseBlockEntity.loadAdditional 是 final，持久化 NBT 的读取入口是 loadTag。
     */
    @Override
    public void loadTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadTag(tag, registries);
        this.mainNode.loadFromNBT(tag);
    }

    /** 本方块用原版立方体模型，不需要 AE2 的自定义 ModelData。 */
    @Override
    public ModelData getModelData() {
        return ModelData.EMPTY;
    }

    // ------------------------------------------------------------------
    // 对外接口
    // ------------------------------------------------------------------

    public InfiniteFluidStorage getStorage() {
        return this.storage;
    }

    public int getStoragePriority() {
        return MengerConfig.STORAGE_PRIORITY.get();
    }

    public boolean isStorageActive() {
        if (this.level == null || this.level.isClientSide) {
            return false;
        }
        if (!this.mainNode.isReady() || !this.mainNode.isActive()) {
            return false;
        }
        return !MengerConfig.REQUIRE_SPONGE.get() || this.spongeNearby;
    }

    /** 设备是否在线：节点已就绪且激活（接入网格、有信道、有电）。供 Jade 显示。 */
    public boolean isOnline() {
        return this.mainNode.isReady() && this.mainNode.isActive();
    }

    /** 实时判定是否紧邻门格海绵。供 Jade 显示。 */
    public boolean isSpongeNearby() {
        return computeSpongeNearby();
    }

    /** 暴露所连网格，供 Jade 读取网络库存进度。 */
    @Nullable
    public IGrid getGrid() {
        return this.mainNode.getGrid();
    }

    public void onNeighborChanged() {
        boolean now = computeSpongeNearby();
        if (now != this.spongeNearby) {
            this.spongeNearby = now;
            setChanged();
            refreshMount();
        }
    }

    public void refreshMount() {
        if (!this.mainNode.isReady()) {
            return;
        }
        try {
            IStorageProvider.requestUpdate(this.mainNode);
        } catch (IllegalStateException e) {
            // 节点处于极小的创建窗口（网格尚未挂上），忽略即可；后续状态变化会再次刷新
            LOGGER.debug("refreshMount skipped: grid not ready yet");
        }
    }

    @Nullable
    @Override
    public IGridNode getActionableNode() {
        return this.mainNode.getNode();
    }

    // ------------------------------------------------------------------
    // IInWorldGridNodeHost：让 AE2 线缆能发现并连接本方块
    // ------------------------------------------------------------------

    @Override
    public IGridNode getGridNode(Direction side) {
        return this.mainNode.getNode();
    }

    @Override
    public AECableType getCableConnectionType(Direction side) {
        return AECableType.SMART;
    }

    // ------------------------------------------------------------------
    // 每刻扫描：网络中某流体攒够阈值 → 飞升为无限
    // ------------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, MengerPortBlockEntity be) {
        be.tickCount++;
        int interval = Math.max(1, MengerConfig.SCAN_INTERVAL_TICKS.get());
        if (be.tickCount % interval == 0) {
            try {
                be.scan();
            } catch (Throwable t) {
                // 单个接口的异常不能连累整个服务端 tick（否则就是崩服）
                LOGGER.error("MengerAE2: scan failed at {}", be.getBlockPos(), t);
            }
        }
    }

    private void scan() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        var grid = this.mainNode.getGrid();
        if (grid == null || !this.mainNode.isActive()) {
            return;
        }

        this.spongeNearby = computeSpongeNearby();
        if (MengerConfig.REQUIRE_SPONGE.get() && !this.spongeNearby) {
            return;
        }

        var data = AscensionData.get(serverLevel);
        IStorageService storageService = grid.getStorageService();
        // 网络缓存库存（每刻最多更新一次，足够用于扫描）
        KeyCounter cached = storageService.getCachedInventory();

        // 黑名单：永不自动献祭的流体（按流体 id 匹配，忽略组件差异）
        Set<ResourceLocation> blacklist = new HashSet<>();
        for (String id : MengerConfig.SACRIFICE_BLACKLIST.get()) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null) {
                blacklist.add(rl);
            }
        }

        long threshold = MengerConfig.ASCEND_THRESHOLD_MB.get();
        List<AEFluidKey> candidates = null;
        for (var entry : cached) {
            if (entry.getLongValue() < threshold) {
                continue;
            }
            if (entry.getKey() instanceof AEFluidKey fluidKey
                    && !data.isInfinite(fluidKey)
                    && !blacklist.contains(fluidKey.getId())) {
                if (candidates == null) {
                    candidates = new ArrayList<>();
                }
                candidates.add(fluidKey);
            }
        }
        if (candidates == null) {
            return;
        }

        // 每轮只飞升一种流体：多个接口出现在同一 tick 时，同种流体不会被重复献祭
        AEFluidKey key = candidates.get(0);
        if (MengerConfig.CONSUME_ON_ASCEND.get()) {
            var network = storageService.getInventory();
            long had = network.extract(key, threshold, Actionable.SIMULATE, ACTION_SOURCE);
            if (had < threshold) {
                // 网络数量刚被别的操作动过，留到下一轮扫描再献祭
                return;
            }
            network.extract(key, threshold, Actionable.MODULATE, ACTION_SOURCE);
        }
        data.addInfinite(key);
        refreshMount();
        storageService.invalidateCache();
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private boolean computeSpongeNearby() {
        Level level = getLevel();
        if (level == null || !MengerConfig.REQUIRE_SPONGE.get()) {
            return true;
        }
        // 懒查找：注册表在 mod 构造期尚未填充，不能做成 static 字段
        var spongeOpt = BuiltInRegistries.BLOCK.getOptional(MENGER_SPONGE_ID);
        if (spongeOpt.isEmpty()) {
            return false; // 方块不存在（未安装铁砧工艺或 id 变了）
        }
        var sponge = spongeOpt.get();
        for (Direction direction : Direction.values()) {
            if (level.getBlockState(getBlockPos().relative(direction)).getBlock() == sponge) {
                return true;
            }
        }
        return false;
    }

    private Set<AEFluidKey> infiniteKeys() {
        if (this.level instanceof ServerLevel serverLevel) {
            return AscensionData.get(serverLevel).keys();
        }
        return Set.of();
    }

    private static class NodeListener implements IGridNodeListener<MengerPortBlockEntity> {
        @Override
        public void onSaveChanges(MengerPortBlockEntity owner, IGridNode node) {
            owner.setChanged();
        }

        @Override
        public void onStateChanged(MengerPortBlockEntity owner, IGridNode node, State state) {
            // 通电 / 信道 / 网格状态变化都可能影响挂载条件
            owner.refreshMount();
        }
    }
}
