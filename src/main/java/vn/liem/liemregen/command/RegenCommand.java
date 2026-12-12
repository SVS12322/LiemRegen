package vn.liem.liemregen.command;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import vn.liem.liemregen.LiemRegenPlugin;
import vn.liem.liemregen.gui.RegionEditGui;
import vn.liem.liemregen.model.RegenRegion;
import vn.liem.liemregen.util.Msg;
import vn.liem.liemregen.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /lr <subcommand> — toan bo lenh quan tri.
 */
public final class RegenCommand implements CommandExecutor, TabCompleter {

    private final LiemRegenPlugin plugin;

    public RegenCommand(LiemRegenPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "wand" -> cmdWand(sender);
            case "create" -> cmdCreate(sender, args);
            case "linkwg" -> cmdLinkWg(sender, args);
            case "delete", "remove" -> cmdDelete(sender, args);
            case "addblock" -> cmdAddBlock(sender, args);
            case "removeblock", "delblock" -> cmdRemoveBlock(sender, args);
            case "settime" -> cmdSetTime(sender, args);
            case "edit" -> cmdEdit(sender, args);
            case "list" -> cmdList(sender);
            case "reload" -> cmdReload(sender);
            case "help" -> help(sender);
            default -> help(sender);
        }
        return true;
    }

    // ---------------------------------------------------------------- wand

    private void cmdWand(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.color("&cChi nguoi choi moi dung duoc."));
            return;
        }
        if (!player.hasPermission("liemregen.use") && !player.hasPermission("liemregen.admin")) {
            Msg.send(player, plugin, "no-permission");
            return;
        }
        plugin.wandManager().giveWand(player);
    }

    // ---------------------------------------------------------------- create

    private void cmdCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.color("&cChi nguoi choi moi dung duoc."));
            return;
        }
        if (!player.hasPermission("liemregen.admin")) {
            Msg.send(player, plugin, "no-permission");
            return;
        }
        if (args.length < 2) {
            Msg.send(player, plugin, "invalid-usage");
            return;
        }
        String name = args[1].toLowerCase(Locale.ROOT);

        Location p1 = plugin.wandManager().getPos1(player);
        Location p2 = plugin.wandManager().getPos2(player);
        if (p1 == null || p2 == null) {
            Msg.send(player, plugin, "need-both-pos");
            return;
        }
        if (!p1.getWorld().getName().equals(p2.getWorld().getName())) {
            Msg.send(player, plugin, "need-both-pos");
            return;
        }
        if (plugin.regionStore().exists(name)) {
            Msg.send(player, plugin, "region-exists", Map.of("region", name));
            return;
        }

        RegenRegion region = RegenRegion.custom(name, p1.getWorld().getName(),
                p1.getBlockX(), p1.getBlockY(), p1.getBlockZ(),
                p2.getBlockX(), p2.getBlockY(), p2.getBlockZ());
        plugin.regionStore().add(region);
        plugin.regionStore().save();

        // Xoa wand + vi tri tam
        plugin.wandManager().removeAllWands(player);
        plugin.wandManager().clearPositions(player);

        Msg.send(player, plugin, "region-created", Map.of(
                "region", name,
                "blocks", String.valueOf((int) region.volume())));
    }

    // ---------------------------------------------------------------- linkwg

    private void cmdLinkWg(CommandSender sender, String[] args) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        if (!plugin.worldGuard().isAvailable()) {
            sender.sendMessage(Text.color("&cWorldGuard chua san sang."));
            return;
        }
        if (args.length < 2) {
            Msg.send(sender, plugin, "invalid-usage");
            return;
        }
        String wgName = args[1];
        String worldName;
        if (args.length >= 3) {
            worldName = args[2];
        } else if (sender instanceof Player player) {
            worldName = player.getWorld().getName();
        } else {
            sender.sendMessage(Text.color("&cTu console phai chi ro world: /lr linkwg <name> <world>"));
            return;
        }

        if (!plugin.worldGuard().hasRegion(worldName, wgName)) {
            sender.sendMessage(Text.color(plugin.getConfig().getString("messages.wg-not-found", "&cKhong tim thay WG region.")
                    .replace("%wg%", wgName).replace("%world%", worldName)));
            return;
        }

        // ID trong LiemRegen = chinh ten WG region, khong them prefix.
        // Ten la duy nhat trong 1 world; neu world khac trung ten thi
        // nguoi dung dat alias rieng bang /lr create.
        String id = wgName.toLowerCase(Locale.ROOT);
        if (plugin.regionStore().exists(id)) {
            sender.sendMessage(Text.color(plugin.getConfig().getString("messages.region-exists", "&cDa ton tai.")
                    .replace("%region%", id)));
            return;
        }
        RegenRegion region = RegenRegion.worldGuard(id, worldName, wgName);
        plugin.regionStore().add(region);
        plugin.regionStore().save();
        sender.sendMessage(Text.color(plugin.getConfig().getString("messages.region-linked", "&aDa lien ket.")
                .replace("%wg%", wgName).replace("%world%", worldName)));

        // __global__ phu toan bo world -> canh bao ro: moi block NGOAI danh sach
        // tai tao trong world nay se bi bao ve (khong pha duoc).
        if ("__global__".equals(wgName)) {
            sender.sendMessage(Text.color("&e&lLuu y: &e__global__ phu TOAN BO world &f" + worldName
                    + "&e. Moi block ngoài danh sách tái tạo sẽ bị chặn phá."));
            sender.sendMessage(Text.color("&7Nếu chỉ muốn bảo vệ một khu, dùng "
                    + "&f/lr wand&7 + &f/lr create <tên> thay vì __global__."));
        }
    }

    // ---------------------------------------------------------------- delete

    private void cmdDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        if (args.length < 2) {
            Msg.send(sender, plugin, "invalid-usage");
            return;
        }
        String name = args[1];
        if (!plugin.regionStore().remove(name)) {
            Msg.send(sender, plugin, "region-not-found", Map.of("region", name));
            return;
        }
        plugin.regionStore().save();
        Msg.send(sender, plugin, "region-deleted", Map.of("region", name));
    }

    // ---------------------------------------------------------------- addblock

    private void cmdAddBlock(CommandSender sender, String[] args) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        if (args.length < 3) {
            Msg.send(sender, plugin, "invalid-usage");
            return;
        }
        RegenRegion region = plugin.regionStore().get(args[1]);
        if (region == null) {
            Msg.send(sender, plugin, "region-not-found", Map.of("region", args[1]));
            return;
        }
        Material material = Material.matchMaterial(args[2].toUpperCase(Locale.ROOT));
        if (material == null || !material.isBlock()) {
            Msg.send(sender, plugin, "invalid-material", Map.of("input", args[2]));
            return;
        }
        int seconds = 0;
        if (args.length >= 4) {
            try {
                seconds = Integer.parseInt(args[3]);
                if (seconds < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                Msg.send(sender, plugin, "invalid-number", Map.of("input", args[3]));
                return;
            }
        }
        region.setTime(material, seconds);
        plugin.regionStore().markDirty();
        plugin.regionStore().save();
        Msg.send(sender, plugin, "block-added", Map.of(
                "material", material.name(),
                "region", region.id(),
                "time", seconds <= 0
                        ? plugin.settings().defaultRegenSeconds() + "s (mặc định)"
                        : seconds + "s"));
    }

    // ---------------------------------------------------------------- removeblock

    private void cmdRemoveBlock(CommandSender sender, String[] args) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        if (args.length < 3) {
            Msg.send(sender, plugin, "invalid-usage");
            return;
        }
        RegenRegion region = plugin.regionStore().get(args[1]);
        if (region == null) {
            Msg.send(sender, plugin, "region-not-found", Map.of("region", args[1]));
            return;
        }
        Material material = Material.matchMaterial(args[2].toUpperCase(Locale.ROOT));
        if (material == null || !region.hasBlock(material)) {
            Msg.send(sender, plugin, "block-not-in-region", Map.of(
                    "material", args[2], "region", region.id()));
            return;
        }
        region.blocks().remove(material);
        plugin.regionStore().markDirty();
        plugin.regionStore().save();
        Msg.send(sender, plugin, "block-removed", Map.of(
                "material", material.name(), "region", region.id()));
    }

    // ---------------------------------------------------------------- settime

    private void cmdSetTime(CommandSender sender, String[] args) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        if (args.length < 4) {
            Msg.send(sender, plugin, "invalid-usage");
            return;
        }
        RegenRegion region = plugin.regionStore().get(args[1]);
        if (region == null) {
            Msg.send(sender, plugin, "region-not-found", Map.of("region", args[1]));
            return;
        }
        Material material = Material.matchMaterial(args[2].toUpperCase(Locale.ROOT));
        if (material == null || !region.hasBlock(material)) {
            Msg.send(sender, plugin, "block-not-in-region", Map.of(
                    "material", args[2], "region", region.id()));
            return;
        }
        if (args[3].equalsIgnoreCase("reset")) {
            region.setTime(material, 0);
            plugin.regionStore().markDirty();
            plugin.regionStore().save();
            Msg.send(sender, plugin, "time-reset", Map.of(
                    "material", material.name(), "region", region.id()));
            return;
        }
        int seconds;
        try {
            seconds = Integer.parseInt(args[3]);
            if (seconds < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            Msg.send(sender, plugin, "invalid-number", Map.of("input", args[3]));
            return;
        }
        region.setTime(material, seconds);
        plugin.regionStore().markDirty();
        plugin.regionStore().save();
        Msg.send(sender, plugin, "time-set", Map.of(
                "material", material.name(),
                "region", region.id(),
                "time", seconds + "s"));
    }

    // ---------------------------------------------------------------- edit (GUI)

    private void cmdEdit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.color("&cChi nguoi choi moi dung duoc."));
            return;
        }
        if (!player.hasPermission("liemregen.admin")) {
            Msg.send(player, plugin, "no-permission");
            return;
        }
        if (args.length < 2) {
            Msg.send(player, plugin, "invalid-usage");
            return;
        }
        RegenRegion region = plugin.regionStore().get(args[1]);
        if (region == null) {
            Msg.send(player, plugin, "region-not-found", Map.of("region", args[1]));
            return;
        }
        new RegionEditGui(plugin, region.id()).open(player);
    }

    // ---------------------------------------------------------------- list

    private void cmdList(CommandSender sender) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        List<RegenRegion> regions = plugin.regionStore().list();
        if (regions.isEmpty()) {
            sender.sendMessage(Text.color("&7Chua co vung nao. Dung &e/lr wand&7 + &e/lr create <ten>&7."));
            return;
        }
        regions.sort((a, b) -> a.id().compareToIgnoreCase(b.id()));
        sender.sendMessage(Text.color("&#47F8FF&l=== LiemRegen: " + regions.size() + " vùng ==="));
        Map<String, Integer> pendingByRegion = plugin.regenManager().pendingByRegion();
        for (RegenRegion r : regions) {
            String type = r.isCustom() ? "custom" : "wg";
            int pending = pendingByRegion.getOrDefault(r.id(), 0);
            sender.sendMessage(Text.color(" &8• &e" + r.id()
                    + " &7[" + type + "] &f" + r.worldName()
                    + " &8| &7blocks: &f" + r.blocks().size()
                    + " &8| &7chờ: &f" + pending));
            if (plugin.settings().debug()) {
                sender.sendMessage(Text.color("     &8" + r.describeBounds()));
            }
        }
    }

    // ---------------------------------------------------------------- reload

    private void cmdReload(CommandSender sender) {
        if (!sender.hasPermission("liemregen.admin")) {
            sender.sendMessage(Text.color("&cBan khong co quyen."));
            return;
        }
        plugin.reloadAll();
        Msg.send(sender, plugin, "reloaded", Map.of(
                "regions", String.valueOf(plugin.regionStore().size()),
                "blocks", String.valueOf(plugin.regenManager().pendingCount())));
    }

    // ---------------------------------------------------------------- help

    private void help(CommandSender sender) {
        sender.sendMessage(Text.color("&#47F8FF&l=== LiemRegen ==="));
        sender.sendMessage(Text.color(" &e/lr wand &7- nhận wand chọn điểm"));
        sender.sendMessage(Text.color(" &e/lr create <tên> &7- tạo vùng từ 2 điểm"));
        sender.sendMessage(Text.color(" &e/lr linkwg <tên_wg> [world] &7- liên kết WorldGuard"));
        sender.sendMessage(Text.color(" &e/lr delete <tên> &7- xóa vùng"));
        sender.sendMessage(Text.color(" &e/lr addblock <vùng> <material> [giây]"));
        sender.sendMessage(Text.color(" &e/lr removeblock <vùng> <material>"));
        sender.sendMessage(Text.color(" &e/lr settime <vùng> <material> <giây|reset>"));
        sender.sendMessage(Text.color(" &e/lr edit <vùng> &7- mở GUI quản lý"));
        sender.sendMessage(Text.color(" &e/lr list &7- xem danh sách vùng"));
        sender.sendMessage(Text.color(" &e/lr reload &7- tải lại"));
    }

    // ---------------------------------------------------------------- tab

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("wand", "create", "linkwg", "delete", "addblock",
                    "removeblock", "settime", "edit", "list", "reload", "help")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
            return out;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (sub.equals("delete") || sub.equals("remove") || sub.equals("addblock")
                    || sub.equals("removeblock") || sub.equals("delblock")
                    || sub.equals("settime") || sub.equals("edit")) {
                for (String id : plugin.regionStore().all().keySet()) {
                    if (id.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                        out.add(id);
                    }
                }
            }
            return out;
        }

        if (args.length == 3) {
            if (sub.equals("addblock") || sub.equals("removeblock") || sub.equals("delblock")
                    || sub.equals("settime")) {
                RegenRegion region = plugin.regionStore().get(args[1]);
                if (region != null) {
                    for (Material m : region.blocks().keySet()) {
                        String name = m.name().toLowerCase(Locale.ROOT);
                        if (name.startsWith(args[2].toLowerCase(Locale.ROOT))) {
                            out.add(name);
                        }
                    }
                }
            }
            return out;
        }

        if (args.length == 4 && sub.equals("settime")) {
            for (String s : List.of("30", "60", "120", "reset")) {
                if (s.startsWith(args[3])) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
