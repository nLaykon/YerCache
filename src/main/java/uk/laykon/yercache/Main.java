package uk.laykon.yercache;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import uk.laykon.yercache.autoreg.JRegistrar;
import uk.laykon.yercache.types.CachedChestStore;

import java.io.IOException;
import java.sql.SQLException;

public final class Main extends JavaPlugin {
    private static Main instance;
    private static final String CHANNEL = "yercache:client_data";
    private CachedChestStore cachedChestStore;

    @Override
    public void onEnable() {
        instance = this;
        try {
            cachedChestStore = new CachedChestStore(this);
        } catch (IOException | InvalidConfigurationException | SQLException exception) {
            getLogger().severe("Could not load cached chest data: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        JRegistrar.registerAll(this, "uk.laykon.yercache");

        //!Currently unused, held for future possible mod support?
        //!The idea of this is to send server debug / statistic and such directly to the client to handle clientside
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
    }

    @Override
    public void onDisable() {
        if (cachedChestStore != null) {
            try {
                cachedChestStore.saveAll();
            } catch (SQLException exception) {
                getLogger().severe("Could not save cached chest data: " + exception.getMessage());
            }
            try {
                cachedChestStore.close();
            } catch (SQLException exception) {
                getLogger().severe("Could not close cached chest database: " + exception.getMessage());
            }
        }
        HandlerList.unregisterAll(this);
    }

    public static Main getInstance() {
        return instance;
    }

    public CachedChestStore getCachedChestStore() {
        return cachedChestStore;
    }
}
