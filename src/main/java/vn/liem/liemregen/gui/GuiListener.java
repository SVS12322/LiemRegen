package vn.liem.liemregen.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import vn.liem.liemregen.LiemRegenPlugin;
import vn.liem.liemregen.model.RegenRegion;
import vn.liem.liemregen.util.Msg;

import java.util.Map;

/**
 * Xu ly click trong {@link RegionEditGui}.
 * <ul>
 *   <li>Chuot trai len mot block: xoa block khoi danh sach tai tao.</li>
 *   <li>Shift + chuot phai: them block dang cam vao danh sach.</li>
 * </ul>
 */
public final class GuiListener implements Listener {

    private final LiemRegenPlugin plugin;

    public GuiListener(LiemRegenPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof RegionEditGui gui)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        event.setCancelled(true);

        RegenRegion region = plugin.regionStore().get(gui.regionId());
        if (region == null) {
            player.closeInventory();
            return;
        }

        if (!player.hasPermission("liemregen.admin")) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) {
            return;
        }

        // Slot huong dan cuoi cung
        if (event.getRawSlot() == event.getInventory().getSize() - 1) {
            return;
        }

        ClickType click = event.getClick();

        if (click == ClickType.LEFT) {
            Material removed = clicked.getType();
            region.blocks().remove(removed);
            plugin.regionStore().markDirty();
            plugin.regionStore().save();
            Msg.send(player, plugin, "block-removed", Map.of(
                    "material", removed.name(),
                    "region", region.id()));
            gui.refresh(player);
            return;
        }

        if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand == null || hand.getType() == Material.AIR) {
                return;
            }
            Material material = hand.getType();
            if (region.hasBlock(material)) {
                Msg.send(player, plugin, "block-added", Map.of(
                        "material", material.name(),
                        "region", region.id(),
                        "time", timeLabel(region.timeFor(material))));
                return;
            }
            region.setTime(material, 0);
            plugin.regionStore().markDirty();
            plugin.regionStore().save();
            Msg.send(player, plugin, "block-added", Map.of(
                    "material", material.name(),
                    "region", region.id(),
                    "time", timeLabel(0)));
            gui.refresh(player);
        }
    }

    private String timeLabel(int seconds) {
        return seconds <= 0
                ? plugin.settings().defaultRegenSeconds() + "s (mặc định)"
                : seconds + "s";
    }
}
