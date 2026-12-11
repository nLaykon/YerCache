package uk.laykon.yercache;

import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;
import uk.laykon.yercache.autoreg.JRegistrar;
import uk.laykon.yercache.recipes.ManualRecipies;

public final class Main extends JavaPlugin {
    private static Main instance;
    private static final String CHANNEL = "yercache:client_data";

    @Override
    public void onEnable() {
        instance = this;
        JRegistrar.registerAll(this, "uk.laykon.yercache");

        //!Currently unused, held for future possible mod support?
        //!The idea of this is to send server debug / statistic and such directly to the client to handle clientside
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
        ManualRecipies.register();
    }

    @Override
    public void onDisable() {
        HandlerList.unregisterAll(this);
    }

    public static Main getInstance() {
        return instance;
    }
}
