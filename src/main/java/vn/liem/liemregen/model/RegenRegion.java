package vn.liem.liemregen.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Mot vung tai tao.
 *
 * <p>Hai loai:
 * <ul>
 *   <li>{@link Kind#CUSTOM} — vung hop do LiemRegen tu tao tu hai diem wand.
 *       Co min/max cua rieng no.</li>
 *   <li>{@link Kind#WORLDGUARD} — tro thang toi mot region cua WorldGuard.
 *       Min/max duoc doc lai tu WorldGuard moi khi can (region co the doi).</li>
 * </ul></p>
 *
 * <p>{@code blocks} giu thoi gian khoi phuc rieng tung Material; {@code 0} nghia
 * la dung {@code default-regen-seconds} cua config.</p>
 */
public final class RegenRegion {

    public enum Kind {
        CUSTOM,
        WORLDGUARD
    }

    private final String id;
    private final Kind kind;
    private final String worldName;

    // CUSTOM only
    private int minX;
    private int minY;
    private int minZ;
    private int maxX;
    private int maxY;
    private int maxZ;

    // WORLDGUARD only
    private String wgRegionId;

    private final java.util.Map<Material, Integer> blocks = new java.util.concurrent.ConcurrentHashMap<>();

    public RegenRegion(String id, Kind kind, String worldName) {
        this.id = id;
        this.kind = kind;
        this.worldName = worldName;
    }

    public static RegenRegion custom(String id, String worldName,
                                     int x1, int y1, int z1, int x2, int y2, int z2) {
        RegenRegion r = new RegenRegion(id, Kind.CUSTOM, worldName);
        r.minX = Math.min(x1, x2);
        r.minY = Math.min(y1, y2);
        r.minZ = Math.min(z1, z2);
        r.maxX = Math.max(x1, x2);
        r.maxY = Math.max(y1, y2);
        r.maxZ = Math.max(z1, z2);
        return r;
    }

    public static RegenRegion worldGuard(String id, String worldName, String wgRegionId) {
        RegenRegion r = new RegenRegion(id, Kind.WORLDGUARD, worldName);
        r.wgRegionId = wgRegionId;
        return r;
    }

    public String id() {
        return id;
    }

    public Kind kind() {
        return kind;
    }

    public String worldName() {
        return worldName;
    }

    /** World co the chua load xong (Multiverse) — tra ve null neu chua co. */
    public World world() {
        return Bukkit.getWorld(worldName);
    }

    public boolean isCustom() {
        return kind == Kind.CUSTOM;
    }

    public String wgRegionId() {
        return wgRegionId;
    }

    public int minX() {
        return minX;
    }

    public int minY() {
        return minY;
    }

    public int minZ() {
        return minZ;
    }

    public int maxX() {
        return maxX;
    }

    public int maxY() {
        return maxY;
    }

    public int maxZ() {
        return maxZ;
    }

    public java.util.Map<Material, Integer> blocks() {
        return blocks;
    }

    public boolean hasBlock(Material material) {
        return blocks.containsKey(material);
    }

    /** Giay khoi phuc rieng; 0 = dung default. */
    public int timeFor(Material material) {
        Integer t = blocks.get(material);
        return t == null ? 0 : t;
    }

    public void setTime(Material material, int seconds) {
        blocks.put(material, Math.max(0, seconds));
    }

    /** Kiem tra toa do co nam trong hop custom khong (chi dung cho CUSTOM). */
    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public Location center() {
        World w = world();
        if (w == null) {
            return null;
        }
        return new Location(w,
                (minX + maxX) / 2.0 + 0.5,
                (minY + maxY) / 2.0 + 0.5,
                (minZ + maxZ) / 2.0 + 0.5);
    }

    /** So block the tich cua vung custom. */
    public long volume() {
        if (!isCustom()) {
            return 0;
        }
        long dx = (long) maxX - minX + 1;
        long dy = (long) maxY - minY + 1;
        long dz = (long) maxZ - minZ + 1;
        return dx * dy * dz;
    }

    /** Mo ta ngan de hien trong /lr list. */
    public String describeBounds() {
        if (isCustom()) {
            return "(" + minX + "," + minY + "," + minZ + ") → ("
                    + maxX + "," + maxY + "," + maxZ + ")";
        }
        return "WG:" + wgRegionId;
    }

    @Override
    public String toString() {
        return "RegenRegion{" + id + " kind=" + kind + " world=" + worldName + " " + describeBounds() + "}";
    }
}
