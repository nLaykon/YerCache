package uk.laykon.yercache.recipes;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.*;
import uk.laykon.yercache.utils.Console;
import uk.laykon.yercache.utils.NKeys;

import java.util.Set;

public class ManualRecipies {

    public static final Set<Recipe> RECIPES = Set.of(

            // Toast
            new SmokingRecipe(
                    uk.laykon.yercache.utils.NKeys.getKey("toast_smoker"),
                    ItemConsts.toast(),
                    new RecipeChoice.ExactChoice(new ItemStack(Material.BREAD)),
                    1.0f,
                    75
            ),
            new FurnaceRecipe(
                    NKeys.getKey("toast_furnace"),
                    ItemConsts.toast(),
                    new RecipeChoice.ExactChoice(new ItemStack(Material.BREAD)),
                    1.0f,
                    100
            )
    );


    public static void register() {
        for (Recipe recipe : RECIPES) {
            Bukkit.addRecipe(recipe);

            Console.success(
                    "Registered recipe: " +
                            PlainTextComponentSerializer.plainText()
                                    .serialize(recipe.getResult().displayName())
            );
        }
    }


    private static ShapedRecipe shaped(
            String key,
            ItemStack result,
            String[] shape,
            Object... ingredients
    ) {
        ShapedRecipe recipe = new ShapedRecipe(NKeys.getKey(key), result);
        recipe.shape(shape);

        for (int i = 0; i < ingredients.length; i += 2) {
            char symbol = (Character) ingredients[i];
            Object ingredient = ingredients[i + 1];

            if (ingredient instanceof Material material) {
                recipe.setIngredient(symbol, material);
            } else if (ingredient instanceof ItemStack item) {
                recipe.setIngredient(symbol, new RecipeChoice.ExactChoice(item));
            }
        }

        return recipe;
    }


    private static ShapelessRecipe shapeless(
            String key,
            ItemStack result,
            Object... ingredients
    ) {
        ShapelessRecipe recipe = new ShapelessRecipe(NKeys.getKey(key), result);

        for (Object ingredient : ingredients) {
            if (ingredient instanceof Material material) {
                recipe.addIngredient(material);
            } else if (ingredient instanceof ItemStack item) {
                recipe.addIngredient(new RecipeChoice.ExactChoice(item));
            }
        }

        return recipe;
    }
}