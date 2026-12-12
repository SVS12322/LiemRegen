package vn.liem.liemregen.hook;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import vn.liem.liemregen.model.RegenRegion;

/**
 * Implement that, import thang API WorldGuard.
 *
 * <p>Class nay chi duoc new khi WorldGuard co mat — xem
 * {@code WorldGuardHooks.create()}.</p>
 *
 * <h2>__global__</h2>
 *
 * <p>{@code GlobalProtectedRegion} override {@code contains()} de LUON tra ve
 * {@code false}, va constructor dat {@code min = max = BlockVector3.ZERO}.
 * WorldGuard khong dung {@code contains()} de xac dinh global — no chen global
 * vao {@code ApplicableRegionSet} bang mot nhanh rieng trong
 * {@code RegionManager.getApplicableRegions}.</p>
 *
 * <p>Vi vay {@link #isInsideLinkedRegion} phai xu ly global thanh truong hop
 * dac biet: global ap dung cho MOI block trong world cua no. Khong lam vay
 * thi {@code wg.contains(x,y,z)} se luon false va tinh nang chet lang.</p>
 */
public final class WorldGuardHookImpl implements WorldGuardHook {

    private final RegionContainer container;
    private final WorldGuardPlugin wgPlugin;

    public WorldGuardHookImpl(RegionContainer container, WorldGuardPlugin wgPlugin) {
        this.container = container;
        this.wgPlugin = wgPlugin;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public boolean hasRegion(String worldName, String regionId) {
        org.bukkit.World bukkitWorld = org.bukkit.Bukkit.getWorld(worldName);
        if (bukkitWorld == null) {
            return false;
        }
        // __global__ luon ton tai ngam trong moi world co RegionManager
        if (ProtectedRegion.GLOBAL_REGION.equals(regionId)) {
            RegionManager manager = container.get(BukkitAdapter.adapt(bukkitWorld));
            return manager != null;
        }
        World weWorld = BukkitAdapter.adapt(bukkitWorld);
        RegionManager manager = container.get(weWorld);
        return manager != null && manager.hasRegion(regionId);
    }

    @Override
    public boolean isInsideLinkedRegion(RegenRegion region, Block block) {
        if (region.kind() != RegenRegion.Kind.WORLDGUARD) {
            return false;
        }
        if (!region.worldName().equals(block.getWorld().getName())) {
            return false;
        }
        String regionId = region.wgRegionId();

        // Global ap dung cho toan bo world — KHONG goi contains() (luon false).
        if (ProtectedRegion.GLOBAL_REGION.equals(regionId)) {
            RegionManager manager = container.get(BukkitAdapter.adapt(block.getWorld()));
            return manager != null;
        }

        RegionManager manager = container.get(BukkitAdapter.adapt(block.getWorld()));
        if (manager == null) {
            return false;
        }
        ProtectedRegion wg = manager.getRegion(regionId);
        if (wg == null) {
            return false;
        }
        // Cac region khac global dung contains() binh thuong.
        return wg.contains(BlockVector3.at(block.getX(), block.getY(), block.getZ()));
    }

    @Override
    public boolean canBuild(Player player, org.bukkit.Location location) {
        World weWorld = BukkitAdapter.adapt(location.getWorld());
        RegionQuery query = container.createQuery();
        Location weLoc = new Location(weWorld,
                location.getBlockX(), location.getBlockY(), location.getBlockZ());
        LocalPlayer local = wgPlugin.wrapPlayer(player);
        return query.testBuild(weLoc, local, Flags.BUILD, Flags.BLOCK_BREAK);
    }

    /** Tra ve cac region WG dang phu block — dung de debug. */
    public ApplicableRegionSet applicableAt(Block block) {
        RegionManager manager = container.get(BukkitAdapter.adapt(block.getWorld()));
        if (manager == null) {
            return null;
        }
        return manager.getApplicableRegions(
                BlockVector3.at(block.getX(), block.getY(), block.getZ()));
    }
}
