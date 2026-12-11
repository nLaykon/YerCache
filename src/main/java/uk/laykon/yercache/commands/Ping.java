package uk.laykon.yercache.commands;

import org.bukkit.command.CommandSender;
import uk.laykon.yercache.autoreg.CommandSource;
import uk.laykon.yercache.autoreg.JCommand;

public class Ping {
    @JCommand(
            value = "ping",
            description = "Sends a ping",
            usage = "/ping",
            permission = "",
            permissionMessage = "",
            aliases = {
                    "pong"
            },
            source = CommandSource.ANY
    )
    //No "Required" perameters
    public void ping(CommandSender sender, String label, String[] args) {
        if (label.equalsIgnoreCase("pong")) {
            sender.sendMessage("Ping!");
            return;
        }
        sender.sendMessage("Pong!");
    }
}
