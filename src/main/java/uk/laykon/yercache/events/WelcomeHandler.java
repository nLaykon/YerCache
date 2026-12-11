package uk.laykon.yercache.events;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import uk.laykon.yercache.autoreg.JEvent;
import uk.laykon.yercache.utils.Constants;

public class WelcomeHandler {
    @JEvent
    public static void onPlayerJoin(PlayerJoinEvent it) {
        for (Player player : Bukkit.getOnlinePlayers()){
            player.sendMessage(Constants.message.deserialize(
                    "<green>>> " + it.getPlayer().getName()
            ));
        }
    }
}
