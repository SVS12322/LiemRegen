package vn.liem.liemregen.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;
import java.util.Locale;

/** Doc config.yml thanh cac gia tri typed. Khong giu reference toi FileConfiguration. */
public final class Settings {

    private final JavaPlugin plugin;

    private volatile int defaultRegenSeconds = 60;
    private volatile Material placeholderBlock = Material.AIR;
    private volatile boolean cropPlaceholderAge0 = true;
    private volatile boolean onlyHarvestWhenRipe = true;
    private volatile int maxRestoresPerTick = 40;
    private volatile int maxPendingBlocks = 8000;
    private volatile boolean restoreOnDisable = true;
    private volatile String timezone = "Asia/Ho_Chi_Minh";
    private volatile boolean debug = false;

    private volatile Material wandMaterial = Material.GOLDEN_AXE;
    private volatile String wandName = "LiemRegen Wand";
    private volatile List<String> wandLore = List.of();

    private volatile String prefix = "";

    public Settings(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        defaultRegenSeconds = Math.max(1, cfg.getInt("default-regen-seconds", 60));
        placeholderBlock = parseMaterial(cfg.getString("placeholder-block", "AIR"), Material.AIR);
        cropPlaceholderAge0 = cfg.getBoolean("crop-placeholder-age-0", true);
        onlyHarvestWhenRipe = cfg.getBoolean("only-harvest-when-ripe", true);
        maxRestoresPerTick = Math.max(1, cfg.getInt("max-restores-per-tick", 40));
        maxPendingBlocks = Math.max(1, cfg.getInt("max-pending-blocks", 8000));
        restoreOnDisable = cfg.getBoolean("restore-on-disable", true);
        timezone = cfg.getString("timezone", "Asia/Ho_Chi_Minh");
        debug = cfg.getBoolean("debug", false);

        wandMaterial = parseMaterial(cfg.getString("wand.material", "GOLDEN_AXE"), Material.GOLDEN_AXE);
        wandName = cfg.getString("wand.name", "LiemRegen Wand");
        wandLore = List.copyOf(cfg.getStringList("wand.lore"));

        prefix = cfg.getString("messages.prefix", "&f");
    }

    private static Material parseMaterial(String raw, Material fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        Material m = Material.matchMaterial(raw.trim().toUpperCase(Locale.ROOT));
        return m == null ? fallback : m;
    }

    public int defaultRegenSeconds() {
        return defaultRegenSeconds;
    }

    public Material placeholderBlock() {
        return placeholderBlock;
    }

    public boolean cropPlaceholderAge0() {
        return cropPlaceholderAge0;
    }

    public boolean onlyHarvestWhenRipe() {
        return onlyHarvestWhenRipe;
    }

    public int maxRestoresPerTick() {
        return maxRestoresPerTick;
    }

    public int maxPendingBlocks() {
        return maxPendingBlocks;
    }

    public boolean restoreOnDisable() {
        return restoreOnDisable;
    }

    public String timezone() {
        return timezone;
    }

    public boolean debug() {
        return debug;
    }

    public Material wandMaterial() {
        return wandMaterial;
    }

    public String wandName() {
        return wandName;
    }

    public List<String> wandLore() {
        return wandLore;
    }

    public String prefix() {
        return prefix;
    }

    public File dataFolder() {
        return plugin.getDataFolder();
    }
}
