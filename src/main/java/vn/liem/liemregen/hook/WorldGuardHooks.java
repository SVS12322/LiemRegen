package vn.liem.liemregen.hook;

import org.bukkit.plugin.Plugin;

/**
 * Factory tao {@link WorldGuardHookImpl}. Class nay import thang API
 * WorldGuard/WorldEdit, nen CHI duoc class-load khi WorldGuard co mat.
 *
 * <p>{@code LiemRegenPlugin} goi qua class nay (khong truc tiep cham
 * {@code com.sk89q.*}), nho vay tren server khong co WorldGuard, plugin
 * chinh khong keo theo dependency nao cua WG.</p>
 */
public final class WorldGuardHooks {

    private WorldGuardHooks() {
    }

    /**
     * Tao hook. Nem exception neu WG loi; caller bat va fallback Noop.
     * Chi goi khi {@code wgPlugin != null && wgPlugin.isEnabled()}.
     */
    public static WorldGuardHook create(Plugin wgPlugin) {
        var wgInstance = com.sk89q.worldguard.WorldGuard.getInstance();
        var container = wgInstance.getPlatform().getRegionContainer();
        var wg = (com.sk89q.worldguard.bukkit.WorldGuardPlugin) wgPlugin;
        return new WorldGuardHookImpl(container, wg);
    }
}
