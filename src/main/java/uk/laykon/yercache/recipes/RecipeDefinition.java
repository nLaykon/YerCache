package uk.laykon.yercache.recipes;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;

public final class RecipeDefinition {

    private final Type type;
    private final String key;

    private String[] shape;
    private final Map<Character, RecipeChoice> ingredients = new HashMap<>();
    private ItemStack result;

    private RecipeDefinition(Type type, String key) {
        this.type = type;
        this.key = key;
    }

    public static RecipeDefinition shaped(String key) {
        return new RecipeDefinition(Type.SHAPED, key);
    }

    public static RecipeDefinition shapeless(String key) {
        return new RecipeDefinition(Type.SHAPELESS, key);
    }

    public RecipeDefinition shape(String... shape) {
        this.shape = shape;
        return this;
    }

    public RecipeDefinition ingredient(char symbol, Material material) {
        ingredients.put(
                symbol,
                new RecipeChoice.MaterialChoice(material)
        );
        return this;
    }

    public RecipeDefinition ingredient(char symbol, RecipeChoice choice) {
        ingredients.put(symbol, choice);
        return this;
    }

    public RecipeDefinition result(Material material, int amount) {
        this.result = new ItemStack(material, amount);
        return this;
    }

    public RecipeDefinition result(Material material) {
        return result(material, 1);
    }

    public RecipeDefinition result(ItemStack item) {
        this.result = item;
        return this;
    }

    public void register(JavaPlugin plugin) {

        NamespacedKey namespacedKey = new NamespacedKey(plugin, key);

        switch (type) {

            case SHAPED -> {
                ShapedRecipe recipe = new ShapedRecipe(namespacedKey, result);

                recipe.shape(shape);

                ingredients.forEach(recipe::setIngredient);

                plugin.getServer().addRecipe(recipe);
            }

            case SHAPELESS -> {
                ShapelessRecipe recipe = new ShapelessRecipe(namespacedKey, result);

                ingredients.values()
                        .forEach(recipe::addIngredient);

                plugin.getServer().addRecipe(recipe);
            }
        }
    }

    private enum Type {
        SHAPED,
        SHAPELESS
    }
}