package uk.laykon.yercache.autoreg;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

//!Helper class to pass context to command methods
public record CommandContext(JavaPlugin plugin, CommandSender sender, Command command, String label, String[] args) {
}
