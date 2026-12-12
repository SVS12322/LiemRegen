package vn.liem.liemregen.listener;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import vn.liem.liemregen.LiemRegenPlugin;
import vn.liem.liemregen.model.RegenRegion;
import vn.liem.liemregen.util.Msg;

/**
 * Bao ve vung va bat su kien pha block.
 *
 * <h2>Ghi de WorldGuard — co che</h2>
 *
 * <p>WorldGuard dang ky {@code BlockBreakEvent} o {@code EventPriority.HIGH}
 * voi {@code ignoreCancelled = true}. Nghia la: neu event da bi ai do huy
 * TRUOC HIGH, WorldGuard khong chay logic cua no — khong kiem tra flag, khong
 * gui message "Hey! Sorry, but you can't break that block here".</p>
 *
 * <p>Vi vay {@link #onBreakPreempt(BlockBreakEvent)} chay o
 * {@code LOWEST, ignoreCancelled = false}: neu block thuoc vung tai tao,
 * ta huy event ngay (ke ca khi cay chua chin) de WG bo qua. Sau do
 * {@link #onBreakHandle(BlockBreakEvent)} o {@code HIGHEST} moi xu ly that:
 * quyet dinh cho phep pha hay khong, dat placeholder, hen gio khoi phuc.</p>
 *
 * <p>Ket qua: nha cua xung quanh van bi {@code block-break: deny} chan tuyet
 * doi; chi cac block trong danh sach tai tao di xuyen qua.</p>
 */
public final class BlockListener implements Listener {

    private final LiemRegenPlugin plugin;

    public BlockListener(LiemRegenPlugin plugin) {
        this.plugin = plugin;
    }

    // ================================================================ BREAK

    /**
     * Buoc 1 — chay truoc WorldGuard de "vo hieu hoa" no cho block tai tao.
     * ignoreCancelled = false de thay ca event da bi plugin khac huy.
     *
     * <p>CHI huy khi block thuc su nam trong danh sach tai tao cua vung. Block
     * khac (vd. trong vung __global__ la nha cua) phai de WorldGuard xu ly —
     * neu huy som se vo tinh bo qua WG va bao ve sai.</p>
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onBreakPreempt(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("liemregen.bypass")) {
            return;
        }
        Block block = event.getBlock();
        RegenRegion region = regenRegionOf(block);
        if (region == null || !region.hasBlock(block.getType())) {
            return;
        }
        // Huy som -> WorldGuard (ignoreCancelled=true) bo qua, khong message.
        event.setCancelled(true);
    }

    /**
     * Buoc 2 — xu ly that o HIGHEST. Mo lai event de cho phep pha (neu hop le),
     * dat placeholder + hen gio trong tick ke tiep khi block da thuc su AIR.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onBreakHandle(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();

        if (player.hasPermission("liemregen.bypass")) {
            return;
        }

        RegenRegion region = regenRegionOf(block);

        if (region == null) {
            // Khong thuoc vung quan ly — de nguyen cho cac plugin khac (WG lo)
            return;
        }

        if (!region.hasBlock(block.getType())) {
            // Trong vung CUSTOM nhung block khong thuoc danh sach tai tao -> ta chan
            // va bao. Voi vung WORLDGUARD thi WG da tu chan + gui message, ta giu
            // im lang (chi dam bao event van bi huy).
            event.setCancelled(true);
            if (region.isCustom()) {
                Msg.send(player, plugin, "protected-break");
            }
            return;
        }

        // Cay chua chin -> khong cho thu hoach (neu bat config)
        if (isCropNotRipe(block)) {
            event.setCancelled(true);
            Msg.send(player, plugin, "not-ripe");
            return;
        }

        // Hop le: mo lai de Bukkit pha block + spawn drop vanilla (co Fortune)
        event.setCancelled(false);

        BlockData original = block.getBlockData().clone();
        int seconds = region.timeFor(block.getType());
        if (seconds <= 0) {
            seconds = plugin.settings().defaultRegenSeconds();
        }
        final String regionId = region.id();
        final int delay = seconds;
        final Block target = block;

        // tick ke tiep: block da thanh AIR, dat placeholder + hen gio
        plugin.getServer().getScheduler().runTask(plugin,
                () -> plugin.regenManager().schedule(regionId, target, original, delay));
    }

    // ================================================================ PLACE

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("liemregen.bypass")) {
            return;
        }
        RegenRegion region = findCustomRegionAt(event.getBlock());
        if (region == null) {
            // Vung WG: de WG tu xu ly (no da co flag block-place rieng)
            return;
        }
        if (!region.hasBlock(event.getBlock().getType())) {
            event.setCancelled(true);
            Msg.send(player, plugin, "protected-place");
        }
    }

    // ================================================================ FARMLAND / WATER / FIRE / PISTON / EXPLODE

    /** Chan nhay dam nat dat ruong (FARMLAND -> DIRT). */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.FARMLAND || event.getTo() != Material.DIRT) {
            return;
        }
        if (findCustomRegionAt(block) == null) {
            return;
        }
        if (event.getEntity() instanceof Player player && player.hasPermission("liemregen.bypass")) {
            return;
        }
        event.setCancelled(true);
    }

    /** Chan nuoc/lava chay vao vung custom tu ben ngoai. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLiquidFlow(BlockFromToEvent event) {
        RegenRegion to = findCustomRegionAt(event.getToBlock());
        if (to == null) {
            return;
        }
        RegenRegion from = findCustomRegionAt(event.getBlock());
        if (from == to) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (event.getPlayer().hasPermission("liemregen.bypass")) {
            return;
        }
        if (findCustomRegionAt(event.getBlock()) != null) {
            event.setCancelled(true);
            Msg.send(event.getPlayer(), plugin, "protected-place");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (event.getPlayer().hasPermission("liemregen.bypass")) {
            return;
        }
        if (findCustomRegionAt(event.getBlock()) != null) {
            event.setCancelled(true);
            Msg.send(event.getPlayer(), plugin, "protected-interact");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (findCustomRegionAt(event.getBlock()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent event) {
        if (event.getSource().getType() == Material.FIRE
                && findCustomRegionAt(event.getBlock()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block moved : event.getBlocks()) {
            if (findCustomRegionAt(moved.getRelative(event.getDirection())) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block moved : event.getBlocks()) {
            if (findCustomRegionAt(moved) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    /** No khong duoc pha block trong vung custom (tru block tai tao). */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(b -> {
            RegenRegion r = findCustomRegionAt(b);
            return r != null && !r.hasBlock(b.getType());
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(b -> {
            RegenRegion r = findCustomRegionAt(b);
            return r != null && !r.hasBlock(b.getType());
        });
    }

    // ================================================================ WAND

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = false)
    public void onWandInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (!plugin.wandManager().isWand(item)) {
            return;
        }
        Block clicked = event.getClickedBlock();
        if (clicked == null) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("liemregen.use") && !player.hasPermission("liemregen.admin")) {
            return;
        }
        event.setCancelled(true);
        if (action == Action.LEFT_CLICK_BLOCK) {
            plugin.wandManager().setPos1(player, clicked.getLocation());
        } else {
            plugin.wandManager().setPos2(player, clicked.getLocation());
        }
    }

    // ================================================================ helpers

    /**
     * Vung quan ly block nay.
     *
     * <p>Uu tien: vung CUSTOM (the tich nho nhat) trước, sau do vung WORLDGUARD.
     * Vung WG khong co the tich huu han nen khong the so sanh truc tiep — ta
     * xet rieng: neu block nam trong bat ky vung custom nao, tra ve vung custom
     * nho nhat; chi khi khong co custom moi xet toi WG.</p>
     *
     * <p>Tra ve null neu khong thuoc vung nao (de plugin khac xu ly).</p>
     */
    public RegenRegion regenRegionOf(Block block) {
        String world = block.getWorld().getName();
        int x = block.getX();
        int y = block.getY();
        int z = block.getZ();

        // 1. Vung custom: chon the tich nho nhat (vung long nhau)
        RegenRegion bestCustom = null;
        long bestVolume = Long.MAX_VALUE;
        for (RegenRegion r : plugin.regionStore().list()) {
            if (!r.isCustom() || !r.worldName().equals(world) || !r.contains(x, y, z)) {
                continue;
            }
            long vol = r.volume();
            if (vol < bestVolume) {
                bestVolume = vol;
                bestCustom = r;
            }
        }
        if (bestCustom != null) {
            return bestCustom;
        }

        // 2. Vung WorldGuard (ke ca __global__)
        for (RegenRegion r : plugin.regionStore().list()) {
            if (r.isCustom() || !r.worldName().equals(world)) {
                continue;
            }
            if (plugin.worldGuard().isInsideLinkedRegion(r, block)) {
                return r;
            }
        }
        return null;
    }

    private RegenRegion findCustomRegionAt(Block block) {
        return plugin.regionStore().findCustomAt(
                block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ());
    }

    private boolean isCropNotRipe(Block block) {
        if (!plugin.settings().onlyHarvestWhenRipe()) {
            return false;
        }
        if (!(block.getBlockData() instanceof Ageable ageable)) {
            return false;
        }
        return ageable.getAge() < ageable.getMaximumAge();
    }
}
