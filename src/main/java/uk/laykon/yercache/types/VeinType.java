package uk.laykon.yercache.types;

import org.bukkit.Tag;
import org.bukkit.block.Block;

public interface VeinType {

    boolean matches(Block block);

    VeinType LOGS = block ->
            Tag.LOGS.isTagged(block.getType())
            || Tag.CRIMSON_STEMS.isTagged(block.getType())
            || Tag.WARPED_STEMS.isTagged(block.getType());

    VeinType ORES = block ->
            Tag.COAL_ORES.isTagged(block.getType())
                    || Tag.COPPER_ORES.isTagged(block.getType())
                    || Tag.IRON_ORES.isTagged(block.getType())
                    || Tag.GOLD_ORES.isTagged(block.getType())
                    || Tag.REDSTONE_ORES.isTagged(block.getType())
                    || Tag.LAPIS_ORES.isTagged(block.getType())
                    || Tag.DIAMOND_ORES.isTagged(block.getType())
                    || Tag.EMERALD_ORES.isTagged(block.getType())
                    || block.getType().name().equals("NETHER_GOLD_ORE")
                    || block.getType().name().equals("NETHER_QUARTZ_ORE");

    VeinType STONE = block ->
            Tag.BASE_STONE_OVERWORLD.isTagged(block.getType());
}
