package uk.laykon.yercache.types;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CachedChestStore {
    private final File dataFile;
    private final Map<String, Map<UUID, CachedChest>> chests = new HashMap<>();

    public CachedChestStore(JavaPlugin plugin) throws IOException, InvalidConfigurationException {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.isDirectory() && !dataFolder.mkdirs()) {
            throw new IOException("Could not create plugin data directory: " + plugin.getDataFolder());
        }
        this.dataFile = new File(dataFolder, "cached-chests.yml");
        load();
    }

    public CachedChest get(String chestId, UUID playerId) {
        Map<UUID, CachedChest> playerChests = chests.get(chestId);
        return playerChests == null ? null : playerChests.get(playerId);
    }

    public int getPlayerCount(String chestId) {
        Map<UUID, CachedChest> playerChests = chests.get(chestId);
        return playerChests == null ? 0 : playerChests.size();
    }

    public void remove(String chestId) {
        chests.remove(chestId);
    }

    public void put(CachedChest chest) {
        chests.computeIfAbsent(chest.getChestId(), ignored -> new HashMap<>())
                .put(chest.getPlayerId(), chest);
    }

    public void saveAll() throws IOException {
        saveData();
    }

    private void load() throws IOException, InvalidConfigurationException {
        YamlConfiguration data = new YamlConfiguration();
        if (dataFile.exists()) {
            data.load(dataFile);
        }

        ConfigurationSection chestSection = data.getConfigurationSection("chests");
        if (chestSection == null) {
            return;
        }

        for (String chestId : chestSection.getKeys(false)) {
            ConfigurationSection playerSection = chestSection.getConfigurationSection(chestId);
            if (playerSection == null) {
                continue;
            }

            for (String playerIdValue : playerSection.getKeys(false)) {
                UUID playerId;
                try {
                    playerId = UUID.fromString(playerIdValue);
                } catch (IllegalArgumentException exception) {
                    throw new InvalidConfigurationException("Invalid player UUID at chests." + chestId, exception);
                }
                String playerPath = "chests." + chestId + "." + playerIdValue;
                int size = data.getInt(playerPath + ".size", -1);
                if (size <= 0 || size > 54 || size % 9 != 0) {
                    throw new InvalidConfigurationException("Invalid cached chest size at " + playerPath);
                }

                ItemStack[] contents = new ItemStack[size];
                ConfigurationSection items = data.getConfigurationSection(playerPath + ".items");
                if (items != null) {
                    for (String slotValue : items.getKeys(false)) {
                        int slot;
                        try {
                            slot = Integer.parseInt(slotValue);
                        } catch (NumberFormatException exception) {
                            throw new InvalidConfigurationException("Invalid item slot at " + playerPath, exception);
                        }
                        if (slot < 0 || slot >= size) {
                            throw new InvalidConfigurationException("Item slot out of range at " + playerPath + ": " + slot);
                        }
                        Object value = items.get(slotValue);
                        if (!(value instanceof ItemStack item)) {
                            throw new InvalidConfigurationException("Invalid item data at " + playerPath + ".items." + slotValue);
                        }
                        contents[slot] = item;
                    }
                }

                put(new CachedChest(chestId, playerId, size, contents));
            }
        }
    }

    private void saveData() throws IOException {
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<String, Map<UUID, CachedChest>> chestEntry : chests.entrySet()) {
            for (CachedChest chest : chestEntry.getValue().values()) {
                String playerPath = "chests." + chestEntry.getKey() + "." + chest.getPlayerId();
                ItemStack[] contents = chest.getInventory().getContents();
                data.set(playerPath + ".size", contents.length);
                for (int slot = 0; slot < contents.length; slot++) {
                    ItemStack item = contents[slot];
                    if (item != null && !item.getType().isAir()) {
                        data.set(playerPath + ".items." + slot, item);
                    }
                }
            }
        }
        data.save(dataFile);
    }
}
