package uk.laykon.yercache.utils;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockVector;
import uk.laykon.yercache.types.VeinType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PlayerActionUtilities {

    public static List<Block> veinMine(Block start, VeinType type, int maxBlocks, Player player, boolean dropAtStart) {
        List<Block> blocks = findVein(start, type, maxBlocks);

        if (player == null || blocks.isEmpty()) {
            return blocks;
        }

        Location dropLocation = start.getLocation();

        for (Block block : blocks) {
            List<ItemStack> drops = new ArrayList<>(
                    block.getDrops(player.getInventory().getItemInMainHand())
            );

            block.setType(Material.AIR);

            for (ItemStack drop : drops) {
                if (dropAtStart) {
                    start.getWorld().dropItemNaturally(dropLocation, drop);
                } else {
                    block.getWorld().dropItemNaturally(block.getLocation(), drop);
                }
            }
        }

        return blocks;
    }

    public static List<Block> findVein(Block start, VeinType type, int maxBlocks) {
        List<Block> blocks = new ArrayList<>();

        if (start == null || type == null || maxBlocks <= 0 || !type.matches(start)) {
            return blocks;
        }

        Set<BlockVector> visited = new HashSet<>();
        ArrayDeque<Block> queue = new ArrayDeque<>();

        queue.add(start);

        while (!queue.isEmpty() && blocks.size() < maxBlocks) {
            Block block = queue.removeFirst();

            BlockVector position = new BlockVector(
                    block.getX(),
                    block.getY(),
                    block.getZ()
            );

            if (!visited.add(position)) {
                continue;
            }

            if (!type.matches(block)) {
                continue;
            }

            blocks.add(block);

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }

                        queue.addLast(block.getRelative(x, y, z));
                    }
                }
            }
        }

        return blocks;
    }
}