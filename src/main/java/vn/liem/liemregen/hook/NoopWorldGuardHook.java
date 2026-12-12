package vn.liem.liemregen.hook;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import vn.liem.liemregen.model.RegenRegion;

/** Dung khi server khong cai WorldGuard. */
public final class NoopWorldGuardHook implements WorldGuardHook {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public boolean hasRegion(String worldName, String regionId) {
        return false;
    }

    @Override
    public boolean isInsideLinkedRegion(RegenRegion region, Block block) {
        return false;
    }

    @Override
    public boolean canBuild(Player player, Location location) {
        return true;
    }
}
