package uk.laykon.yercache.types;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import net.kyori.adventure.text.Component;

import java.util.UUID;

public final class CachedChest implements InventoryHolder {
    private final String chestId;
    private final UUID playerId;
    private final Inventory inventory;

    public CachedChest(String chestId, UUID playerId, int size, ItemStack[] contents) {
        this.chestId = chestId;
        this.playerId = playerId;
        this.inventory = Bukkit.createInventory(this, size, Component.text("Cached Chest"));
        this.inventory.setContents(contents);
    }

    public String getChestId() {
        return chestId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
