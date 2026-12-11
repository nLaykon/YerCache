package uk.laykon.yercache.events;

import com.destroystokyo.paper.loottable.LootableBlockInventory;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.loot.LootContext;
import org.bukkit.loot.LootTable;
import org.bukkit.persistence.PersistentDataType;
import uk.laykon.yercache.Main;
import uk.laykon.yercache.autoreg.JEvent;
import uk.laykon.yercache.types.CachedChest;
import uk.laykon.yercache.types.CachedChestStore;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class CachedChestHandler {
    private static final long BREAK_CONFIRMATION_TICKS = 10 * 20L;
    private final Map<UUID, PendingBreak> pendingBreaks = new HashMap<>();

    @JEvent(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChestInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND
                || event.getClickedBlock() == null) {
            return;
        }

        BlockState state = event.getClickedBlock().getState();
        if (!(state instanceof Chest chest)) {
            return;
        }

        if (chest.getPersistentDataContainer().has(placedChestKey(), PersistentDataType.BYTE)) {
            return;
        }

        String lootTableId = disableVanillaLoot(chest);
        if (lootTableId == null) {
            return;
        }

        event.setCancelled(true);
        CachedChestStore store = Main.getInstance().getCachedChestStore();
        String chestId = chestId(chest);
        CachedChest cachedChest = store.get(chestId, event.getPlayer().getUniqueId());

        if (cachedChest == null) {
            NamespacedKey key = NamespacedKey.fromString(lootTableId);
            LootTable lootTable = key == null ? null : Bukkit.getLootTable(key);
            if (lootTable == null) {
                Main.getInstance().getLogger().severe(
                        "Could not resolve loot table for cached chest at " + chestId + ": " + lootTableId
                );
                return;
            }

            Inventory generatedLoot = Bukkit.createInventory(null, chest.getBlockInventory().getSize());
            AttributeInstance luckAttribute = event.getPlayer().getAttribute(Attribute.LUCK);
            float luck = luckAttribute == null ? 0 : (float) luckAttribute.getValue();
            LootContext context = new LootContext.Builder(chest.getLocation())
                    .luck(luck)
                    .killer(event.getPlayer())
                    .lootedEntity(event.getPlayer())
                    .build();
            lootTable.fillInventory(generatedLoot, ThreadLocalRandom.current(), context);
            cachedChest = new CachedChest(
                    chestId,
                    event.getPlayer().getUniqueId(),
                    generatedLoot.getSize(),
                    generatedLoot.getContents()
            );
            store.put(cachedChest);
        }

        try {
            store.save(cachedChest);
        } catch (SQLException exception) {
            Main.getInstance().getLogger().severe("Could not save cached chest loot: " + exception.getMessage());
            return;
        }

        event.getPlayer().openInventory(cachedChest.getInventory());
    }

    @JEvent(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChestPlace(BlockPlaceEvent event) {
        BlockState state = event.getBlockPlaced().getState();
        if (!(state instanceof Chest chest)) {
            return;
        }

        InventoryHolder holder = chest.getInventory().getHolder();
        if (holder instanceof DoubleChest doubleChest
                && getChestBlocks(doubleChest).stream().anyMatch(this::hasCachedLoot)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    net.kyori.adventure.text.Component.text(
                            "You cannot merge a chest with one containing cached player loot."
                    )
            );
            return;
        }

        chest.getPersistentDataContainer().set(placedChestKey(), PersistentDataType.BYTE, (byte) 1);
        if (!chest.update(true, false)) {
            Main.getInstance().getLogger().warning(
                    "Could not mark player-placed chest at " + chestId(chest)
            );
        }
    }

    @JEvent(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChestBreak(BlockBreakEvent event) {
        if (!(event.getBlock().getState() instanceof Chest chest)) {
            return;
        }

        String chestId = chestId(chest);
        CachedChestStore store = Main.getInstance().getCachedChestStore();
        int playerCount = store.getPlayerCount(chestId);
        if (playerCount > 1) {
            UUID playerId = event.getPlayer().getUniqueId();
            if (!event.getPlayer().isOp()) {
                event.setCancelled(true);
                pendingBreaks.remove(playerId);
                event.getPlayer().sendMessage(
                        net.kyori.adventure.text.Component.text(
                                "This chest contains cached loot for " + playerCount
                                        + " players; only an operator can break it."
                        )
                );
                return;
            }

            long currentTick = Bukkit.getCurrentTick();
            PendingBreak pending = pendingBreaks.get(playerId);
            if (pending == null || !pending.chestId().equals(chestId) || currentTick > pending.expiresAtTick()) {
                event.setCancelled(true);
                pendingBreaks.put(playerId, new PendingBreak(chestId, currentTick + BREAK_CONFIRMATION_TICKS));
                event.getPlayer().sendMessage(
                        net.kyori.adventure.text.Component.text(
                                "Warning: this chest contains cached loot for " + playerCount
                                        + " players. Break it again within 10 seconds to confirm."
                        )
                );
                return;
            }

            pendingBreaks.remove(playerId);
        } else {
            pendingBreaks.remove(event.getPlayer().getUniqueId());
        }

        if (playerCount == 0) {
            return;
        }

        scheduleRemovalAfterBreak(event.getBlock(), chestId, store);
    }

    @JEvent(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        protectCachedChestsFromExplosion(event.blockList());
    }

    @JEvent(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        protectCachedChestsFromExplosion(event.blockList());
    }

    private void scheduleRemovalAfterBreak(org.bukkit.block.Block block, String chestId, CachedChestStore store) {
        Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
            if (block.getState() instanceof Chest) {
                return;
            }
            try {
                store.remove(chestId);
            } catch (SQLException exception) {
                Main.getInstance().getLogger().severe("Could not remove broken chest data: " + exception.getMessage());
            }
        });
    }

    private void protectCachedChestsFromExplosion(List<org.bukkit.block.Block> blocks) {
        CachedChestStore store = Main.getInstance().getCachedChestStore();
        blocks.removeIf(block -> block.getState() instanceof Chest chest
                && store.getPlayerCount(chestId(chest)) > 0);
    }

    @JEvent(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVanillaLootGeneration(LootGenerateEvent event) {
        boolean naturalLootChest = false;
        for (Chest chest : getChestBlocks(event.getInventoryHolder())) {
            if (chest.getPersistentDataContainer().has(placedChestKey(), PersistentDataType.BYTE)) {
                continue;
            }
            if (disableVanillaLoot(chest) != null) {
                naturalLootChest = true;
            }
        }

        if (naturalLootChest) {
            event.setLoot(List.of());
            event.setCancelled(true);
        }
    }

    @JEvent(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        saveNextTick(event.getView().getTopInventory());
    }

    @JEvent(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        saveNextTick(event.getView().getTopInventory());
    }

    @JEvent
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof CachedChest cachedChest) {
            save(cachedChest);
        }
    }

    private void saveNextTick(Inventory inventory) {
        if (!(inventory.getHolder() instanceof CachedChest cachedChest)) {
            return;
        }
        Bukkit.getScheduler().runTask(Main.getInstance(), () -> save(cachedChest));
    }

    private void save(CachedChest chest) {
        try {
            Main.getInstance().getCachedChestStore().save(chest);
        } catch (SQLException exception) {
            Main.getInstance().getLogger().severe("Could not save cached chest contents: " + exception.getMessage());
        }
    }

    private String chestId(Chest chest) {
        return chest.getWorld().getUID() + ":" + chest.getX() + ":" + chest.getY() + ":" + chest.getZ();
    }

    private String disableVanillaLoot(Chest chest) {
        String lootTableId = chest.getPersistentDataContainer().get(lootTableKey(), PersistentDataType.STRING);
        LootTable lootTable = chest.getLootTable();
        if (lootTableId == null && lootTable == null) {
            return null;
        }
        if (lootTableId == null) {
            lootTableId = lootTable.getKey().asString();
            chest.getPersistentDataContainer().set(lootTableKey(), PersistentDataType.STRING, lootTableId);
        }
        if (lootTable != null) {
            chest.setLootTable(null);
            if (!chest.update(true, false)) {
                Main.getInstance().getLogger().severe(
                        "Could not disable vanilla loot for natural chest at " + chestId(chest)
                );
                return null;
            }
        }
        return lootTableId;
    }

    private List<Chest> getChestBlocks(InventoryHolder holder) {
        List<Chest> chests = new ArrayList<>();
        if (holder instanceof LootableBlockInventory lootable
                && lootable.getBlock().getState() instanceof Chest chest) {
            chests.add(chest);
        } else if (holder instanceof DoubleChest doubleChest) {
            addChest(chests, doubleChest.getLeftSide());
            addChest(chests, doubleChest.getRightSide());
        }
        return chests;
    }

    private void addChest(Collection<Chest> chests, InventoryHolder holder) {
        if (holder instanceof LootableBlockInventory lootable
                && lootable.getBlock().getState() instanceof Chest chest) {
            chests.add(chest);
        }
    }

    private boolean hasCachedLoot(Chest chest) {
        return chest.getPersistentDataContainer().has(lootTableKey(), PersistentDataType.STRING)
                || Main.getInstance().getCachedChestStore().getPlayerCount(chestId(chest)) > 0;
    }

    private NamespacedKey lootTableKey() {
        return new NamespacedKey(Main.getInstance(), "loot_table");
    }

    private NamespacedKey placedChestKey() {
        return new NamespacedKey(Main.getInstance(), "placed_chest");
    }

    private record PendingBreak(String chestId, long expiresAtTick) {
    }
}
