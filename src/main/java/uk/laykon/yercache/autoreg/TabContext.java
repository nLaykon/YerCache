package uk.laykon.yercache.autoreg;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;


//!Helper class to pass context to tab complete methods
public record TabContext(JavaPlugin plugin, CommandSender sender, Command command, String alias, String[] args) {
}
