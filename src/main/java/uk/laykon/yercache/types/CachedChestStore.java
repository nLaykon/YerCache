package uk.laykon.yercache.types;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CachedChestStore implements AutoCloseable {
    private final File legacyDataFile;
    private final Map<String, Map<UUID, CachedChest>> chests = new HashMap<>();
    private final Connection connection;

    public CachedChestStore(JavaPlugin plugin)
            throws IOException, InvalidConfigurationException, SQLException {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.isDirectory() && !dataFolder.mkdirs()) {
            throw new IOException("Could not create plugin data directory: " + dataFolder);
        }
        legacyDataFile = new File(dataFolder, "cached-chests.yml");

        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("SQLite JDBC driver was not loaded by Paper", exception);
        }

        connection = DriverManager.getConnection(
                "jdbc:sqlite:" + new File(dataFolder, "cached-chests.db").getAbsolutePath()
        );
        try {
            initializeSchema();
            loadFromDatabase();
            migrateLegacyYaml();
        } catch (IOException | InvalidConfigurationException | SQLException | RuntimeException exception) {
            try {
                connection.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }

    public CachedChest get(String chestId, UUID playerId) {
        Map<UUID, CachedChest> playerChests = chests.get(chestId);
        return playerChests == null ? null : playerChests.get(playerId);
    }

    public int getPlayerCount(String chestId) {
        Map<UUID, CachedChest> playerChests = chests.get(chestId);
        return playerChests == null ? 0 : playerChests.size();
    }

    public void put(CachedChest chest) {
        chests.computeIfAbsent(chest.getChestId(), ignored -> new HashMap<>())
                .put(chest.getPlayerId(), chest);
    }

    public void save(CachedChest chest) throws SQLException {
        connection.setAutoCommit(false);
        try {
            saveChest(chest);
            connection.commit();
        } catch (SQLException | RuntimeException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public void saveAll() throws SQLException {
        connection.setAutoCommit(false);
        try {
            for (Map<UUID, CachedChest> playerChests : chests.values()) {
                for (CachedChest chest : playerChests.values()) {
                    saveChest(chest);
                }
            }
            connection.commit();
        } catch (SQLException | RuntimeException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public void remove(String chestId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM chest_inventories WHERE chest_id = ?"
        )) {
            statement.setString(1, chestId);
            statement.executeUpdate();
        }
        chests.remove(chestId);
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }

    private void initializeSchema() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("PRAGMA synchronous = NORMAL");
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS chest_inventories (
                        chest_id TEXT NOT NULL,
                        player_uuid TEXT NOT NULL,
                        size INTEGER NOT NULL,
                        PRIMARY KEY (chest_id, player_uuid)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS chest_items (
                        chest_id TEXT NOT NULL,
                        player_uuid TEXT NOT NULL,
                        slot INTEGER NOT NULL,
                        item BLOB NOT NULL,
                        PRIMARY KEY (chest_id, player_uuid, slot),
                        FOREIGN KEY (chest_id, player_uuid)
                            REFERENCES chest_inventories (chest_id, player_uuid)
                            ON DELETE CASCADE
                    )
                    """);
        }
    }

    private void loadFromDatabase() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                     SELECT inventory.chest_id, inventory.player_uuid, inventory.size,
                            item.slot, item.item
                     FROM chest_inventories AS inventory
                     LEFT JOIN chest_items AS item
                       ON item.chest_id = inventory.chest_id
                      AND item.player_uuid = inventory.player_uuid
                     ORDER BY inventory.chest_id, inventory.player_uuid, item.slot
                     """)) {
            String currentChestId = null;
            UUID currentPlayerId = null;
            ItemStack[] contents = null;

            while (result.next()) {
                String chestId = result.getString("chest_id");
                UUID playerId;
                try {
                    playerId = UUID.fromString(result.getString("player_uuid"));
                } catch (IllegalArgumentException exception) {
                    throw new SQLException("Invalid player UUID in cached chest database", exception);
                }
                if (!chestId.equals(currentChestId) || !playerId.equals(currentPlayerId)) {
                    saveLoadedInventory(currentChestId, currentPlayerId, contents);
                    int size = result.getInt("size");
                    if (size <= 0 || size > 54 || size % 9 != 0) {
                        throw new SQLException("Invalid cached chest size in SQLite for " + chestId);
                    }
                    currentChestId = chestId;
                    currentPlayerId = playerId;
                    contents = new ItemStack[size];
                }

                int slot = result.getInt("slot");
                if (!result.wasNull()) {
                    if (slot < 0 || slot >= contents.length) {
                        throw new SQLException("Invalid cached chest item slot in SQLite for " + chestId + ": " + slot);
                    }
                    byte[] itemData = result.getBytes("item");
                    try {
                        contents[slot] = ItemStack.deserializeBytes(itemData);
                    } catch (IllegalArgumentException exception) {
                        throw new SQLException("Could not deserialize cached chest item for " + chestId, exception);
                    }
                }
            }
            saveLoadedInventory(currentChestId, currentPlayerId, contents);
        }
    }

    private void saveLoadedInventory(String chestId, UUID playerId, ItemStack[] contents) {
        if (chestId != null) {
            put(new CachedChest(chestId, playerId, contents.length, contents));
        }
    }

    private void saveChest(CachedChest chest) throws SQLException {
        String chestId = chest.getChestId();
        String playerId = chest.getPlayerId().toString();
        try (PreparedStatement inventoryStatement = connection.prepareStatement("""
                     INSERT INTO chest_inventories (chest_id, player_uuid, size)
                     VALUES (?, ?, ?)
                     ON CONFLICT (chest_id, player_uuid)
                     DO UPDATE SET size = excluded.size
                     """);
             PreparedStatement deleteItemsStatement = connection.prepareStatement("""
                     DELETE FROM chest_items WHERE chest_id = ? AND player_uuid = ?
                     """);
             PreparedStatement insertItemStatement = connection.prepareStatement("""
                     INSERT INTO chest_items (chest_id, player_uuid, slot, item)
                     VALUES (?, ?, ?, ?)
                     """)) {
            inventoryStatement.setString(1, chestId);
            inventoryStatement.setString(2, playerId);
            inventoryStatement.setInt(3, chest.getInventory().getSize());
            inventoryStatement.executeUpdate();

            deleteItemsStatement.setString(1, chestId);
            deleteItemsStatement.setString(2, playerId);
            deleteItemsStatement.executeUpdate();

            ItemStack[] contents = chest.getInventory().getContents();
            for (int slot = 0; slot < contents.length; slot++) {
                ItemStack item = contents[slot];
                if (item == null || item.getType().isAir()) {
                    continue;
                }
                insertItemStatement.setString(1, chestId);
                insertItemStatement.setString(2, playerId);
                insertItemStatement.setInt(3, slot);
                insertItemStatement.setBytes(4, item.serializeAsBytes());
                insertItemStatement.addBatch();
            }
            insertItemStatement.executeBatch();
        }
    }

    private void migrateLegacyYaml() throws IOException, InvalidConfigurationException, SQLException {
        if (!legacyDataFile.isFile() || getInventoryCount() != 0) {
            return;
        }

        YamlConfiguration data = new YamlConfiguration();
        data.load(legacyDataFile);
        ConfigurationSection chestSection = data.getConfigurationSection("chests");
        if (chestSection == null) {
            archiveLegacyYaml();
            return;
        }

        connection.setAutoCommit(false);
        try {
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
                                throw new InvalidConfigurationException(
                                        "Item slot out of range at " + playerPath + ": " + slot
                                );
                            }
                            Object value = items.get(slotValue);
                            if (!(value instanceof ItemStack item)) {
                                throw new InvalidConfigurationException(
                                        "Invalid item data at " + playerPath + ".items." + slotValue
                                );
                            }
                            contents[slot] = item;
                        }
                    }

                    CachedChest chest = new CachedChest(chestId, playerId, size, contents);
                    saveChest(chest);
                    put(chest);
                }
            }
            connection.commit();
        } catch (SQLException | InvalidConfigurationException | RuntimeException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }

        archiveLegacyYaml();
    }

    private long getInventoryCount() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM chest_inventories")) {
            return result.next() ? result.getLong(1) : 0;
        }
    }

    private void archiveLegacyYaml() throws IOException {
        File archive = new File(legacyDataFile.getParentFile(), "cached-chests.yml.migrated");
        Files.move(legacyDataFile.toPath(), archive.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
