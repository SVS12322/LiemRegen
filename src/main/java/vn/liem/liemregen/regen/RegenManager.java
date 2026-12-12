package vn.liem.liemregen.regen;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitTask;
import vn.liem.liemregen.LiemRegenPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Quan ly hang doi block cho khoi phuc.
 *
 * <p>Toan bo thao tac dien ra tren main thread (schedule tu BlockBreakEvent,
 * tick tu scheduler, restoreAllNow tu onDisable). Vi vay khong can cau truc
 * concurrent: dung {@link PriorityQueue} sap theo {@code dueTick} + mot map
 * tra cuu de chong trung. Cac getter doc size tu test/PAPI duoc dong bo nhe
 * bang {@code synchronized} tren chinh instance nay.</p>
 *
 * <p>Ten class/method giu nguyen y nghia de de doc: {@code schedule},
 * {@code restoreAllNow}, {@code onChunkLoad}.</p>
 */
public final class RegenManager {

    private final LiemRegenPlugin plugin;

    /** PriorityQueue sap theo dueTick — block den han som nhat o dau. */
    private final PriorityQueue<PendingBlock> queue = new PriorityQueue<>(
            Comparator.comparingLong(PendingBlock::dueTick));

    /** world|xyz -> PendingBlock. Chong trung + tra cuu O(1). */
    private final Map<String, PendingBlock> pending = new HashMap<>();

    private BukkitTask task;
    private volatile long currentTick = 0;

    public RegenManager(LiemRegenPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    // ------------------------------------------------------------ schedule

    /**
     * Dat block vao trang thai cho khoi phuc.
     *
     * @param regionId     id vung quan ly
     * @param block        block vua bi pha (da thanh AIR luc nay)
     * @param originalData BlockData goc TRUOC khi pha
     * @param seconds      so giay khoi phuc
     */
    public synchronized void schedule(String regionId, Block block, BlockData originalData, int seconds) {
        if (queue.size() >= plugin.settings().maxPendingBlocks()) {
            forceRestoreOldest();
        }

        long due = currentTick + Math.max(1, seconds) * 20L;
        PendingBlock pb = new PendingBlock(regionId, block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ(), originalData, due);

        applyPlaceholder(block, originalData);

        PendingBlock old = pending.put(pb.worldPosKey(), pb);
        if (old != null) {
            queue.remove(old);
        }
        queue.add(pb);
    }

    /** Dat block tam: khong khi, da cuoi, hoac cay age 0 tuy config. */
    public void applyPlaceholder(Block block, BlockData originalData) {
        if (originalData instanceof Ageable && plugin.settings().cropPlaceholderAge0()) {
            BlockData crop = originalData.clone();
            ((Ageable) crop).setAge(0);
            block.setBlockData(crop, false);
            return;
        }
        Material placeholder = plugin.settings().placeholderBlock();
        block.setType(placeholder == null ? Material.AIR : placeholder, false);
    }

    // ------------------------------------------------------------ tick

    private void tick() {
        currentTick++;
        if (queue.isEmpty()) {
            return;
        }
        int budget = plugin.settings().maxRestoresPerTick();
        int done = 0;
        List<PendingBlock> deferred = new ArrayList<>();

        while (!queue.isEmpty() && done < budget) {
            PendingBlock head = queue.peek();
            if (head.dueTick() > currentTick) {
                break;
            }
            queue.poll();
            pending.remove(head.worldPosKey());
            if (!restore(head)) {
                deferred.add(head.withDue(currentTick + 20));
            }
            done++;
        }

        for (PendingBlock pb : deferred) {
            pending.put(pb.worldPosKey(), pb);
            queue.add(pb);
        }
    }

    /** Tra block ve BlockData goc. false neu chunk chua load. */
    private boolean restore(PendingBlock pb) {
        World world = Bukkit.getWorld(pb.worldName());
        if (world == null || !pb.isInLoadedChunk(world)) {
            return false;
        }
        pb.resolveBlock(world).setBlockData(pb.originalData().clone(), false);
        return true;
    }

    /** Khoi phuc som cac block cua chunk vua load. */
    public synchronized void onChunkLoad(World world, int chunkX, int chunkZ) {
        if (queue.isEmpty()) {
            return;
        }
        List<PendingBlock> hit = new ArrayList<>();
        for (PendingBlock pb : queue) {
            if (pb.worldName().equals(world.getName())
                    && (pb.x() >> 4) == chunkX && (pb.z() >> 4) == chunkZ) {
                hit.add(pb);
            }
        }
        for (PendingBlock pb : hit) {
            queue.remove(pb);
            pending.remove(pb.worldPosKey());
            pb.resolveBlock(world).setBlockData(pb.originalData().clone(), false);
        }
    }

    // ------------------------------------------------------------ shutdown

    /**
     * Khoi phuc NGAY toan bo block dang cho (goi khi onDisable).
     * Chunk chua load se bi bo qua — server dang tat, khong the load an toan.
     */
    public synchronized int restoreAllNow() {
        int count = 0;
        for (PendingBlock pb : queue) {
            World world = Bukkit.getWorld(pb.worldName());
            if (world == null) {
                continue;
            }
            Block block = world.getBlockAt(pb.x(), pb.y(), pb.z());
            block.setBlockData(pb.originalData().clone(), false);
            count++;
        }
        queue.clear();
        pending.clear();
        return count;
    }

    private void forceRestoreOldest() {
        PendingBlock pb = queue.poll();
        if (pb != null) {
            pending.remove(pb.worldPosKey());
            restore(pb);
        }
    }

    // ------------------------------------------------------------ query

    public synchronized int pendingCount() {
        return queue.size();
    }

    public synchronized int pendingCount(String regionId) {
        if (regionId == null) {
            return 0;
        }
        int n = 0;
        for (PendingBlock pb : queue) {
            if (pb.regionId().equals(regionId)) {
                n++;
            }
        }
        return n;
    }

    public synchronized boolean isPending(World world, int x, int y, int z) {
        return pending.containsKey(world.getName() + "|" + x + "|" + y + "|" + z);
    }

    /** Tong hop theo region — dung cho /lr list va status. */
    public synchronized Map<String, Integer> pendingByRegion() {
        Map<String, Integer> out = new HashMap<>();
        for (PendingBlock pb : queue) {
            out.merge(pb.regionId(), 1, Integer::sum);
        }
        return out;
    }
}
