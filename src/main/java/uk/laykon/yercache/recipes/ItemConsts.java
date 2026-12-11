package uk.laykon.yercache.recipes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.FoodComponent;
import uk.laykon.yercache.utils.NKeys;

//!Contains all the items used in the plugin, add as you wish
//!**Note** This includes experimental and unstable labeled components and such
public class ItemConsts {
    public static ItemStack toast() {
        return food("toast", "Toast", 6, 7.2f);
    }







    private static ItemStack food(String model, String name, int nutrition, float saturation) {
        ItemStack item = new ItemStack(Material.BREAD);
        ItemMeta meta = item.getItemMeta();

        FoodComponent food = meta.getFood();
        food.setNutrition(nutrition);
        food.setSaturation(saturation);
        food.setCanAlwaysEat(false);
        meta.setFood(food);

        meta.setItemModel(NKeys.getKey(model));
        meta.displayName(Component.text(name).decoration(TextDecoration.ITALIC, false));

        item.setItemMeta(meta);
        return item;
    }
}
