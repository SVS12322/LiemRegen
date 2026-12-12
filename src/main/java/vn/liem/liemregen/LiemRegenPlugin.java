package vn.liem.liemregen;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import vn.liem.liemregen.command.RegenCommand;
import vn.liem.liemregen.config.RegionStore;
import vn.liem.liemregen.config.Settings;
import vn.liem.liemregen.gui.GuiListener;
import vn.liem.liemregen.hook.NoopWorldGuardHook;
import vn.liem.liemregen.hook.PlaceholderHook;
import vn.liem.liemregen.hook.WorldGuardHook;
import vn.liem.liemregen.listener.BlockListener;
import vn.liem.liemregen.listener.PlayerListener;
import vn.liem.liemregen.regen.RegenManager;
import vn.liem.liemregen.wand.WandManager;

/**
 * LiemRegen — block tai tao theo vung.
 *
 * <p>Thu tu khoi tao quan trong:</p>
 * <ol>
 *   <li>settings + regionStore (doc regions.yml).</li>
 *   <li>WorldGuard hook — neu thieu WG dung Noop, khong crash.</li>
 *   <li>regenManager (hang doi block cho).</li>
 *   <li>registrer listener + command.</li>
 * </ol>
 *
 * <p>Khi disable: khoi phuc NGAY toan bo block dang cho truoc khi tat de map
 * khong bi lo hong.</p>
 */
public final class LiemRegenPlugin extends JavaPlugin {

    private Settings settings;
    private RegionStore regionStore;
    private WandManager wandManager;
    private RegenManager regenManager;
    private WorldGuardHook worldGuard;
    private BlockListener blockListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // regions.yml chi ghi neu chua co (khong de file da sua)
        if (!new java.io.File(getDataFolder(), "regions.yml").isFile()) {
            saveResource("regions.yml", false);
        }

        this.settings = new Settings(this);
        this.settings.load();

        this.regionStore = new RegionStore(this);
        this.regionStore.load();

        this.worldGuard = initWorldGuard();

        this.wandManager = new WandManager(this);
        this.regenManager = new RegenManager(this);
        this.regenManager.start();

        this.blockListener = new BlockListener(this);
        getServer().getPluginManager().registerEvents(blockListener, this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new GuiListener(this), this);

        PluginCommand cmd = getCommand("liemregen");
        if (cmd != null) {
            RegenCommand executor = new RegenCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        registerPlaceholder();

        // Luu regions.yml dinh ky 30 giay
        Bukkit.getScheduler().runTaskTimer(this, () -> regionStore.save(), 600L, 600L);

        getLogger().info("LiemRegen da bat. Vung: " + regionStore.size()
                + " | WorldGuard: " + (worldGuard.isAvailable() ? "co" : "khong"));
    }

    @Override
    public void onDisable() {
        // Khoi phuc NGAY toan bo block dang cho de map khong bi lo hong
        if (regenManager != null) {
            int restored = regenManager.restoreAllNow();
            if (restored > 0) {
                getLogger().info("Da khoi phuc " + restored + " block dang cho khi tat server.");
            }
            regenManager.stop();
        }
        if (regionStore != null) {
            regionStore.save();
        }
        HandlerList.unregisterAll(this);
    }

    /**
     * Khoi tao WorldGuard hook. Chi new {@link vn.liem.liemregen.hook.WorldGuardHookImpl}
     * khi WG co mat — class do import thang com.sk89q nen neu tao som se
     * NoClassDefFoundError tren server khong co WG.
     */
    private WorldGuardHook initWorldGuard() {
        var wgPlugin = Bukkit.getPluginManager().getPlugin("WorldGuard");
        if (wgPlugin == null || !wgPlugin.isEnabled()) {
            getLogger().info("WorldGuard khong co — bo qua tich hop.");
            return new NoopWorldGuardHook();
        }
        try {
            // goi qua factory: plugin chinh khong truc tiep tham chieu com.sk89q.*
            WorldGuardHook hook = vn.liem.liemregen.hook.WorldGuardHooks.create(wgPlugin);
            getLogger().info("Da ket noi WorldGuard.");
            return hook;
        } catch (Throwable t) {
            getLogger().warning("Khong khoi tao duoc WorldGuard hook: " + t);
            return new NoopWorldGuardHook();
        }
    }

    private void registerPlaceholder() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return;
        }
        try {
            new PlaceholderHook(this).register();
            getLogger().info("Da dang ky placeholder %liemregen_*%.");
        } catch (Throwable t) {
            getLogger().warning("Khong dang ky duoc PlaceholderAPI: " + t);
        }
    }

    /** Reload config + regions + restart regen task (KHONG khoi phuc block dang cho). */
    public void reloadAll() {
        settings.load();
        regionStore.load();
        regenManager.stop();
        regenManager.start();
        getLogger().info("Reload xong. Vung: " + regionStore.size());
    }

    public Settings settings() {
        return settings;
    }

    public RegionStore regionStore() {
        return regionStore;
    }

    public WandManager wandManager() {
        return wandManager;
    }

    public RegenManager regenManager() {
        return regenManager;
    }

    public WorldGuardHook worldGuard() {
        return worldGuard;
    }

    public BlockListener blockListener() {
        return blockListener;
    }
}
