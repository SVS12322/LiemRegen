package vn.liem.liemregen.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import vn.liem.liemregen.model.RegenRegion;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nap/luu regions.yml va giu danh sach vung trong RAM.
 *
 * <p>Toan bo thao tac doc chay tren map {@link ConcurrentHashMap} nen listener
 * block co the tra cuu ma khong can lock. Ghi file gop vai lan/giay hoac khi
 * disable.</p>
 */
public final class RegionStore {

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, RegenRegion> regions = new ConcurrentHashMap<>();
    private volatile boolean dirty = false;

    public RegionStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "regions.yml");
    }

    // ---------------------------------------------------------------- load

    public void load() {
        regions.clear();
        if (!file.isFile()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("regions");
        if (root == null) {
            return;
        }
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            try {
                RegenRegion region = readRegion(id, s);
                if (region != null) {
                    regions.put(id.toLowerCase(Locale.ROOT), region);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Bo qua vung loi '" + id + "': " + e.getMessage());
            }
        }
        plugin.getLogger().info("Da nap " + regions.size() + " vung tu regions.yml");
    }

    private RegenRegion readRegion(String id, ConfigurationSection s) {
        String world = s.getString("world");
        if (world == null || world.isBlank()) {
            return null;
        }
        String type = s.getString("type", "custom").toLowerCase(Locale.ROOT);
        RegenRegion region;
        if ("worldguard".equals(type)) {
            String wg = s.getString("wg-region");
            if (wg == null || wg.isBlank()) {
                return null;
            }
            region = RegenRegion.worldGuard(id, world, wg);
        } else {
            int minX = s.getInt("min.x");
            int minY = s.getInt("min.y");
            int minZ = s.getInt("min.z");
            int maxX = s.getInt("max.x");
            int maxY = s.getInt("max.y");
            int maxZ = s.getInt("max.z");
            region = RegenRegion.custom(id, world, minX, minY, minZ, maxX, maxY, maxZ);
        }

        ConfigurationSection blocks = s.getConfigurationSection("blocks");
        if (blocks != null) {
            for (String matName : blocks.getKeys(false)) {
                Material m = Material.matchMaterial(matName.toUpperCase(Locale.ROOT));
                if (m == null) {
                    continue;
                }
                region.setTime(m, blocks.getInt(matName, 0));
            }
        }
        return region;
    }

    // ---------------------------------------------------------------- query

    public Map<String, RegenRegion> all() {
        return regions;
    }

    public List<RegenRegion> list() {
        return new ArrayList<>(regions.values());
    }

    public RegenRegion get(String id) {
        return id == null ? null : regions.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean exists(String id) {
        return get(id) != null;
    }

    public int size() {
        return regions.size();
    }

    // ---------------------------------------------------------------- mutate

    public boolean add(RegenRegion region) {
        if (region == null || exists(region.id())) {
            return false;
        }
        regions.put(region.id().toLowerCase(Locale.ROOT), region);
        dirty = true;
        return true;
    }

    public boolean remove(String id) {
        RegenRegion removed = regions.remove(id.toLowerCase(Locale.ROOT));
        if (removed != null) {
            dirty = true;
            return true;
        }
        return false;
    }

    public void markDirty() {
        dirty = true;
    }

    /**
     * Tim vung CUSTOM chua toa do (dung cho bao ve dat/pha).
     * Uu tien vung nho hon khi long nhau.
     */
    public RegenRegion findCustomAt(String worldName, int x, int y, int z) {
        RegenRegion best = null;
        long bestVolume = Long.MAX_VALUE;
        for (RegenRegion r : regions.values()) {
            if (!r.isCustom() || !r.worldName().equals(worldName)) {
                continue;
            }
            if (!r.contains(x, y, z)) {
                continue;
            }
            long vol = r.volume();
            if (vol < bestVolume) {
                bestVolume = vol;
                best = r;
            }
        }
        return best;
    }

    /** Moi vung custom chua toa do (de kiem tra block co trong bat ky vung nao). */
    public List<RegenRegion> findAllCustomAt(String worldName, int x, int y, int z) {
        List<RegenRegion> out = new ArrayList<>();
        for (RegenRegion r : regions.values()) {
            if (r.isCustom() && r.worldName().equals(worldName) && r.contains(x, y, z)) {
                out.add(r);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- save

    public synchronized void save() {
        if (!dirty) {
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        // sap xep cho de doc
        List<RegenRegion> sorted = list();
        sorted.sort((a, b) -> a.id().compareToIgnoreCase(b.id()));
        for (RegenRegion r : sorted) {
            String base = "regions." + r.id() + ".";
            yaml.set(base + "world", r.worldName());
            yaml.set(base + "type", r.isCustom() ? "custom" : "worldguard");
            if (r.isCustom()) {
                yaml.set(base + "min.x", r.minX());
                yaml.set(base + "min.y", r.minY());
                yaml.set(base + "min.z", r.minZ());
                yaml.set(base + "max.x", r.maxX());
                yaml.set(base + "max.y", r.maxY());
                yaml.set(base + "max.z", r.maxZ());
            } else {
                yaml.set(base + "wg-region", r.wgRegionId());
            }
            if (!r.blocks().isEmpty()) {
                java.util.List<Material> mats = new ArrayList<>(r.blocks().keySet());
                mats.sort(java.util.Comparator.comparing(Enum::name));
                for (Material m : mats) {
                    yaml.set(base + "blocks." + m.name(), r.timeFor(m));
                }
            }
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            yaml.save(file);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().warning("Khong ghi duoc regions.yml: " + e.getMessage());
        }
    }
}
