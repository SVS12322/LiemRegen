package vn.liem.liemregen.listener;

import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import vn.liem.liemregen.LiemRegenPlugin;

/**
 * Xu ly vong doi: wand bien mat khi quit/drop, block cho hoi phuc khi chunk load,
 * va nhan dien world moi (Multiverse load world bat dong bo sau khi plugin enable).
 */
public final class PlayerListener implements Listener {

    private final LiemRegenPlugin plugin;

    public PlayerListener(LiemRegenPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.wandManager().handleQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.wandManager().isWand(event.getItemDrop().getItemStack())) {
            plugin.wandManager().handleDrop(event.getPlayer());
            // Xoa luon item vua drop de khong ai nhat duoc
            event.getItemDrop().remove();
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                var p = event.getPlayer();
                if (p.isOnline()) {
                    plugin.wandManager().removeAllWands(p);
                    // giu vi tri da chon de van co the /lr create
                }
            });
        }
    }

    /** Chunk vua load -> khoi phuc som cac block dang cho cua chunk do. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        plugin.regenManager().onChunkLoad(
                event.getWorld(), event.getChunk().getX(), event.getChunk().getZ());
    }

    /**
     * World load sau khi plugin enable (Multiverse load bat dong bo) — chi log
     * de xac nhan plugin da thay world. Khong can lam gi them vi moi truy van
     * world deu dong (lazy qua Bukkit.getWorld).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldLoad(WorldLoadEvent event) {
        if (plugin.settings().debug()) {
            plugin.getLogger().info("World load: " + event.getWorld().getName());
        }
    }
}
