package vn.liem.liemregen.hook;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import vn.liem.liemregen.model.RegenRegion;

/**
 * Cau noi WorldGuard. Implement that ({@link WorldGuardHookImpl}) import truc
 * tiep API WorldGuard nen chi duoc class-load khi WG co mat; neu khong co,
 * plugin dung {@link NoopWorldGuardHook}.
 */
public interface WorldGuardHook {

    boolean isAvailable();

    /** WorldGuard region co ton tai trong world khong (ke ca __global__). */
    boolean hasRegion(String worldName, String regionId);

    /**
     * Block co nam trong WG region da lien ket khong.
     *
     * <p>Luu y {@code __global__}: {@code GlobalProtectedRegion.contains()}
     * LUON tra false (min/max deu la BlockVector3.ZERO). WG khong dua vao
     * contains() ma chen global vao ApplicableRegionSet bang nhanh rieng.
     * Vi vay implement phai xu ly global thanh truong hop dac biet:
     * global ap dung cho MOI block trong world cua no.</p>
     */
    boolean isInsideLinkedRegion(RegenRegion region, Block block);

    /** WorldGuard co cho phep nguoi choi build tai vi tri nay khong. */
    boolean canBuild(Player player, Location location);
}
