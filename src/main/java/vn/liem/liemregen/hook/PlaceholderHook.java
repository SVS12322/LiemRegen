package vn.liem.liemregen.hook;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import vn.liem.liemregen.LiemRegenPlugin;

/**
 * Cau PlaceholderAPI. Softdepend — thieu PAPI van chay.
 *
 * <p>Placeholder cung cap:</p>
 * <ul>
 *   <li>{@code %liemregen_region%} — vung CUSTOM chua nguoi choi (hoac {@code -})</li>
 *   <li>{@code %liemregen_total_blocks%} — tong so block dang cho khoi phuc toan server</li>
 *   <li>{@code %liemregen_regions%} — tong so vung da cau hinh</li>
 *   <li>{@code %liemregen_pending_region%} — so block dang cho trong vung cua nguoi choi</li>
 * </ul>
 */
public final class PlaceholderHook extends me.clip.placeholderapi.expansion.PlaceholderExpansion {

    private final LiemRegenPlugin plugin;

    public PlaceholderHook(LiemRegenPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "liemregen";
    }

    @Override
    public String getAuthor() {
        return "Liem";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        return switch (params.toLowerCase(java.util.Locale.ROOT)) {
            case "total_blocks" -> String.valueOf(plugin.regenManager().pendingCount());
            case "regions" -> String.valueOf(plugin.regionStore().size());
            case "region" -> {
                if (player == null) {
                    yield "-";
                }
                Location loc = player.getLocation();
                var region = plugin.regionStore().findCustomAt(
                        loc.getWorld().getName(),
                        loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                yield region == null ? "-" : region.id();
            }
            case "pending_region" -> {
                if (player == null) {
                    yield "0";
                }
                Location loc = player.getLocation();
                var region = plugin.regionStore().findCustomAt(
                        loc.getWorld().getName(),
                        loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                yield region == null ? "0"
                        : String.valueOf(plugin.regenManager().pendingCount(region.id()));
            }
            default -> null;
        };
    }
}
