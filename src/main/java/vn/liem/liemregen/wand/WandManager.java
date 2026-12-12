package vn.liem.liemregen.wand;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import vn.liem.liemregen.LiemRegenPlugin;
import vn.liem.liemregen.util.Msg;
import vn.liem.liemregen.util.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Quan ly wand chon diem va vi tri A/B tam thoi trong RAM.
 *
 * <p>Wand dung {@link PersistentDataContainer} voi key rieng, khong the trung
 * voi bat ky item nao khac (khac han WorldEdit wooden axe). Khi tao vung xong
 * hoac player quit/drop, wand bi xoa khoi tui.</p>
 */
public final class WandManager {

    private final LiemRegenPlugin plugin;
    private final NamespacedKey wandKey;
    private final NamespacedKey pos1Key;
    private final NamespacedKey pos2Key;

    /** Vi tri tam theo UUID — chi luu trong RAM, khong can persist. */
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();

    public WandManager(LiemRegenPlugin plugin) {
        this.plugin = plugin;
        this.wandKey = new NamespacedKey(plugin, "wand");
        this.pos1Key = new NamespacedKey(plugin, "pos1");
        this.pos2Key = new NamespacedKey(plugin, "pos2");
    }

    // ---------------------------------------------------------------- wand item

    /** Tao ItemStack wand theo config. */
    public ItemStack createWand() {
        Material material = plugin.settings().wandMaterial();
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(plugin.settings().wandName()));
            List<String> lore = new ArrayList<>();
            for (String line : plugin.settings().wandLore()) {
                lore.add(Text.color(line));
            }
            meta.setLore(lore);
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(wandKey, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer();
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }

    /** Tra wand cho player, giu nguyen vi tri A/B da chon (neu co). */
    public void giveWand(Player player) {
        ItemStack wand = createWand();
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(wand);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
        Msg.send(player, plugin, "wand-given");
    }

    // ---------------------------------------------------------------- pos

    public void setPos1(Player player, Location location) {
        Location loc = location.getBlock().getLocation();
        pos1.put(player.getUniqueId(), loc);
        Msg.send(player, plugin, "wand-pos1", Map.of(
                "x", String.valueOf(loc.getBlockX()),
                "y", String.valueOf(loc.getBlockY()),
                "z", String.valueOf(loc.getBlockZ())));
    }

    public void setPos2(Player player, Location location) {
        Location loc = location.getBlock().getLocation();
        pos2.put(player.getUniqueId(), loc);
        Msg.send(player, plugin, "wand-pos2", Map.of(
                "x", String.valueOf(loc.getBlockX()),
                "y", String.valueOf(loc.getBlockY()),
                "z", String.valueOf(loc.getBlockZ())));
    }

    public Location getPos1(Player player) {
        return pos1.get(player.getUniqueId());
    }

    public Location getPos2(Player player) {
        return pos2.get(player.getUniqueId());
    }

    public boolean hasBoth(Player player) {
        return pos1.containsKey(player.getUniqueId()) && pos2.containsKey(player.getUniqueId());
    }

    public void clearPositions(Player player) {
        pos1.remove(player.getUniqueId());
        pos2.remove(player.getUniqueId());
    }

    // ---------------------------------------------------------------- cleanup

    /** Xoa toan bo wand cua player khoi tui (dung sau khi tao vung / khi quit). */
    public int removeAllWands(Player player) {
        int removed = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isWand(contents[i])) {
                contents[i] = null;
                removed++;
            }
        }
        player.getInventory().setContents(contents);
        return removed;
    }

    /** Goi khi player quit: xoa vi tri tam + wand con sot. */
    public void handleQuit(Player player) {
        clearPositions(player);
        removeAllWands(player);
    }

    /** Goi khi player drop wand: xoa vi tri tam (tranh dung lai wand cua nguoi khac). */
    public void handleDrop(Player player) {
        clearPositions(player);
    }
}
