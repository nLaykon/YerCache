package uk.laykon.yercache.utils;

import org.bukkit.inventory.ItemStack;

import java.util.Base64;

public class ItemUtils {
    public static String itemToHash(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        item.setAmount(1);
        byte[] serializedItem = item.serializeAsBytes();
        return Base64.getEncoder().encodeToString(serializedItem);
    }

    public static ItemStack hashToItem(String hash) {
        if (hash == null || hash.isEmpty()) {
            return null;
        }
        byte[] serializedItem = Base64.getDecoder().decode(hash);
        return ItemStack.deserializeBytes(serializedItem);
    }

}
