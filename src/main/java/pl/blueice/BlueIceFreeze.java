package pl.blueice;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Levelled;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class BlueIceFreeze extends JavaPlugin implements Listener {

    private static final BlockFace[] FACES = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH,
            BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private boolean onlySource;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        onlySource = getConfig().getBoolean("only-source", true);
        getServer().getPluginManager().registerEvents(this, this);
    }

    // Postawienie blue ice obok wody
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Block b = e.getBlockPlaced();
        if (b.getType() == Material.BLUE_ICE) later(() -> freezeAround(b));
    }

    // Wylanie wody z wiadra obok blue ice
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent e) {
        if (e.getBucket() == Material.WATER_BUCKET) {
            Block target = e.getBlock();
            later(() -> tryFreeze(target));
        }
    }

    // Woda płynąca do bloku obok blue ice
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent e) {
        if (e.getBlock().getType() == Material.WATER) {
            Block to = e.getToBlock();
            later(() -> tryFreeze(to));
        }
    }

    // Dozownik wylewający wodę
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent e) {
        if (e.getItem().getType() == Material.WATER_BUCKET
                && e.getBlock().getBlockData() instanceof Directional d) {
            Block target = e.getBlock().getRelative(d.getFacing());
            later(() -> tryFreeze(target));
        }
    }

    // Tłok przesuwający blue ice do wody
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent e) {
        afterPiston(e.getBlocks(), e.getDirection());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent e) {
        afterPiston(e.getBlocks(), e.getDirection());
    }

    private void afterPiston(List<Block> blocks, BlockFace dir) {
        for (Block b : blocks) {
            if (b.getType() == Material.BLUE_ICE) {
                Block moved = b.getRelative(dir);
                // tłok kończy ruch po 2 tickach
                getServer().getScheduler().runTaskLater(this, () -> freezeAround(moved), 3L);
            }
        }
    }

    private void later(Runnable r) {
        getServer().getScheduler().runTask(this, r);
    }

    private void freezeAround(Block blueIce) {
        if (blueIce.getType() != Material.BLUE_ICE) return;
        for (BlockFace f : FACES) tryFreeze(blueIce.getRelative(f));
    }

    private void tryFreeze(Block b) {
        if (b.getType() != Material.WATER) return;
        if (onlySource && b.getBlockData() instanceof Levelled l && l.getLevel() != 0) return;
        if (!nextToBlueIce(b)) return;
        b.setType(Material.ICE);
    }

    private boolean nextToBlueIce(Block b) {
        for (BlockFace f : FACES) {
            if (b.getRelative(f).getType() == Material.BLUE_ICE) return true;
        }
        return false;
    }
}
