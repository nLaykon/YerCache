package uk.laykon.yercache.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import uk.laykon.yercache.autoreg.CommandSource;
import uk.laykon.yercache.autoreg.JCommand;
import uk.laykon.yercache.utils.Constants;
import uk.laykon.yercache.utils.ItemUtils;

public class GetItemHash {
    @JCommand(
            value = "dev/get-item-hash",
            description = "returns held item as a reversible hash for reconstruction",
            usage = "/dev/get-item-hash",
            permission = "yerdev.getitemhash",
            permissionMessage = "",
            source = CommandSource.PLAYER
    )
    public void getItemHash(CommandSender sender, String label, String[] args) {
        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            player.sendMessage("You are not holding an item.");
            return;
        }

        String itemHash = ItemUtils.itemToHash(item);
        player.sendMessage(Constants.message.deserialize("<click:copy_to_clipboard:" + itemHash + ">(Click to Copy) " + itemHash));

    }

    @JCommand(
            value = "dev/give-item-from-hash",
            description = "gives the player an item from a reversible hash",
            usage = "/dev/give-item-from-hash <hash>",
            permission = "yerdev.giveitemfromhash",
            permissionMessage = "",
            source = CommandSource.PLAYER
    )
    public void giveItemFromHash(CommandSender sender, String label, String[] args) {
        Player player = (Player) sender;
        if (args.length < 1) {
            player.sendMessage("Usage: /dev/give-item-from-hash <hash>");
            return;
        }
        ItemStack item = ItemUtils.hashToItem(args[0]);
        if (item == null || item.getType().isAir()) {
            player.sendMessage("Invalid item hash.");
            return;
        }
        player.getInventory().addItem(item);
        player.sendMessage("Gave you the item from the hash.");

    }


}
