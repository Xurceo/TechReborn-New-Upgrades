package trnewupgrades.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import trnewupgrades.TechRebornNewUpgrades;
import trnewupgrades.init.TRNUContent;

public class ContentGameTests {
    @GameTest
    public void upgradesAreRegisteredAndCraftable(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        for (TRNUContent.Upgrades upgrade : TRNUContent.Upgrades.values()) {
            String path = upgrade.getName() + "_upgrade";
            Identifier itemId = Identifier.fromNamespaceAndPath(TechRebornNewUpgrades.MOD_ID, path);
            helper.assertValueEqual(BuiltInRegistries.ITEM.getKey(upgrade.asItem()), itemId, "item id");

            // A recipe that references a missing ingredient is dropped on load.
            Identifier recipeId = Identifier.fromNamespaceAndPath(
                    TechRebornNewUpgrades.MOD_ID, "crafting_table/upgrade/" + path);
            helper.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, recipeId)).isPresent(),
                    "Recipe not loaded: " + recipeId);
        }
        helper.succeed();
    }
}
