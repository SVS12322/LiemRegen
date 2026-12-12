package vn.liem.liemregen.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import vn.liem.liemregen.LiemRegenPlugin;
import vn.liem.liemregen.model.RegenRegion;
import vn.liem.liemregen.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GUI quan ly block cua mot vung — /lr edit <ten>.
 *
 * <p>Moi slot chua mot Material trong danh sach tai tao. Chuot trai = xoa block.
 * Shift + chuot phai (cam item) = them block dang cam (xu ly trong listener).
 * Holder rieng de phan biet voi inventory khac.</p>
 */
public final class RegionEditGui implements InventoryHolder {

    private final LiemRegenPlugin plugin;
    private final String regionId;
    private Inventory inventory;

    public RegionEditGui(LiemRegenPlugin plugin, String regionId) {
        this.plugin = plugin;
        this.regionId = regionId;
    }

    public String regionId() {
        return regionId;
    }

    public void open(Player player) {
        RegenRegion region = plugin.regionStore().get(regionId);
        if (region == null) {
            player.closeInventory();
            return;
        }
        String title = plugin.getConfig().getString("messages.gui-title", "Vung: %region%")
                .replace("%region%", region.id());
        int rows = 6;
        inventory = Bukkit.createInventory(this, rows * 9,
                net.kyori.adventure.text.Component.text(Text.strip(title)));
        fill(player, region);
        player.openInventory(inventory);
    }

    public void refresh(Player player) {
        RegenRegion region = plugin.regionStore().get(regionId);
        if (region == null || inventory == null) {
            return;
        }
        inventory.clear();
        fill(player, region);
    }

    private void fill(Player player, RegenRegion region) {
        int slot = 0;
        for (Map.Entry<Material, Integer> e : region.blocks().entrySet()) {
            if (slot >= inventory.getSize()) {
                break;
            }
            Material material = e.getKey();
            int seconds = e.getValue();
            int effective = seconds <= 0 ? plugin.settings().defaultRegenSeconds() : seconds;

            ItemStack icon = new ItemStack(material);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                String name = "&#47F8FF" + material.name();
                meta.setDisplayName(Text.color(name));
                List<String> lore = new ArrayList<>();
                lore.add(Text.color("&7Thời gian khôi phục: &f" + effective + "s"
                        + (seconds <= 0 ? " &8(mặc định)" : "")));
                lore.add(Text.color(plugin.getConfig().getString(
                        "messages.gui-click-remove", "&cChuot trai: xoa block nay")));
                meta.setLore(lore);
                icon.setItemMeta(meta);
            }
            inventory.setItem(slot++, icon);
        }

        // Slot cuoi: huong dan
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = info.getItemMeta();
        if (infoMeta != null) {
            infoMeta.setDisplayName(Text.color("&#FFD700&lHướng dẫn"));
            List<String> lore = new ArrayList<>();
            lore.add(Text.color("&7Vùng: &f" + region.id()));
            lore.add(Text.color("&7World: &f" + region.worldName()));
            lore.add(Text.color("&7Số block: &f" + region.blocks().size()));
            lore.add(Text.color(plugin.getConfig().getString(
                    "messages.gui-shift-add",
                    "&aShift + chuot phai (cam item): them block dang cam")));
            infoMeta.setLore(lore);
            info.setItemMeta(infoMeta);
        }
        inventory.setItem(inventory.getSize() - 1, info);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
