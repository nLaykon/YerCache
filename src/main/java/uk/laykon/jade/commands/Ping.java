package uk.laykon.jade.commands;

import org.bukkit.command.CommandSender;
import uk.laykon.jade.autoreg.CommandSource;
import uk.laykon.jade.autoreg.JCommand;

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
