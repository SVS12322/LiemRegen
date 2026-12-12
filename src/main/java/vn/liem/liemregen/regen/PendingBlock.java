package vn.liem.liemregen.regen;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;

import java.util.Objects;

/**
 * Mot block dang cho khoi phuc.
 *
 * <p>Giu day du {@link BlockData} goc de tra ve dung trang thai (lua chin,
 * huong dat...). {@code originalData} da clone nen khong phu thuoc block
 * trong world.</p>
 */
public final class PendingBlock {

    private final String regionId;
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;
    private final BlockData originalData;
    private final long dueTick;
    private final Material material;
    private final boolean wasCrop;
    private final int originalAge;

    public PendingBlock(String regionId, String worldName, int x, int y, int z,
                        BlockData originalData, long dueTick) {
        this.regionId = regionId;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.originalData = originalData.clone();
        this.dueTick = dueTick;
        this.material = originalData.getMaterial();
        this.wasCrop = originalData instanceof Ageable;
        this.originalAge = originalData instanceof Ageable ageable ? ageable.getAge() : -1;
    }

    /** Tao ban sao voi han moi (khi chunk chua load). */
    public PendingBlock withDue(long newDueTick) {
        return new PendingBlock(regionId, worldName, x, y, z, originalData, newDueTick);
    }

    public String regionId() {
        return regionId;
    }

    public String worldName() {
        return worldName;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public BlockData originalData() {
        return originalData;
    }

    public long dueTick() {
        return dueTick;
    }

    public Material material() {
        return material;
    }

    public boolean wasCrop() {
        return wasCrop;
    }

    public int originalAge() {
        return originalAge;
    }

    public String worldPosKey() {
        return worldName + "|" + x + "|" + y + "|" + z;
    }

    public boolean isInLoadedChunk(org.bukkit.World world) {
        return world.isChunkLoaded(x >> 4, z >> 4);
    }

    public Block resolveBlock(org.bukkit.World world) {
        return world.getBlockAt(x, y, z);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PendingBlock other)) {
            return false;
        }
        return x == other.x && y == other.y && z == other.z
                && worldName.equals(other.worldName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(worldName, x, y, z);
    }
}
