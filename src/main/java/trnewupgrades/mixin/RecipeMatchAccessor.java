package trnewupgrades.mixin;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import reborncore.common.crafting.RebornRecipe;

/** Exposes RecipeCrafter's private {@code RecipeMatch} record. */
@Mixin(targets = "reborncore.common.recipes.RecipeCrafter$RecipeMatch", remap = false)
public interface RecipeMatchAccessor {
    @Accessor("recipe")
    RebornRecipe trnu$getRecipe();

    /** Items taken from each input slot by one craft, indexed like {@code inputSlots}. */
    @Accessor("consumed")
    int[] trnu$getConsumed();

    @Accessor("outputs")
    List<ItemStack> trnu$getOutputs();
}
