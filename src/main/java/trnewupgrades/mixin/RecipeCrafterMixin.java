package trnewupgrades.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reborncore.common.powerSystem.PowerAcceptorBlockEntity;
import reborncore.common.recipes.RecipeCrafter;
import reborncore.common.util.RebornInventory;
import trnewupgrades.util.UpgradeUtils;

/**
 * Adds stack processing to every RecipeCrafter machine, including the recycler.
 *
 * <p>RecipeCrafter selects a match every tick. The batch size is computed from that
 * match, used to scale the recipe time, and then used to repeat the craft once the
 * original one has completed.</p>
 */
@Mixin(value = RecipeCrafter.class, remap = false)
public abstract class RecipeCrafterMixin {
    @Shadow
    @Final
    protected PowerAcceptorBlockEntity machine;

    @Shadow
    @Final
    protected RebornInventory<?> inventory;

    @Shadow
    @Final
    private int[] inputSlots;

    @Shadow
    @Final
    private int[] outputSlots;

    @Shadow
    protected abstract void fitStack(ItemStack output, int slot);

    @Unique
    private RecipeMatchAccessor trnu$match;

    @Unique
    private int trnu$craftsPerOperation = 1;

    /** Computes the batch size for the match selected this tick. */
    @Inject(method = "selectMatch", at = @At("RETURN"))
    private void trnu$updateBatch(CallbackInfoReturnable<?> cir) {
        trnu$match = (RecipeMatchAccessor) cir.getReturnValue();
        trnu$craftsPerOperation = trnu$match == null ? 1 : trnu$calculateCrafts(trnu$match);
    }

    /** Scales the recipe time by the batch size and the overclocker tier. */
    @ModifyExpressionValue(method = "updateEntity", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I"))
    private int trnu$scaleNeededTicks(int baseTicks) {
        if (UpgradeUtils.getStackCraftsPerOperation(machine.getUpgradeInventory()) <= 1) {
            return baseTicks;
        }
        int ticks = baseTicks * trnu$craftsPerOperation;
        return switch (UpgradeUtils.getOverclockerTier(machine.getUpgradeInventory())) {
            case 3 -> 1;
            case 2 -> Math.max(ticks / 10, 1);
            case 1 -> Math.max(ticks / 5, 1);
            default -> ticks;
        };
    }

    /**
     * Performs the rest of the batch. TAIL is not reached when the recipe's own
     * {@code onCraft} rejected the first craft.
     */
    @Inject(method = "completeCraft", at = @At("TAIL"))
    private void trnu$craftRemaining(CallbackInfo ci) {
        int[] consumed = trnu$match.trnu$getConsumed();
        List<ItemStack> outputs = trnu$match.trnu$getOutputs();
        // Fluid recipes are limited by tank contents too, so the recipe is asked before each craft.
        for (int craft = 1; craft < trnu$craftsPerOperation; craft++) {
            if (!trnu$match.trnu$getRecipe().canCraft(machine) || !trnu$match.trnu$getRecipe().onCraft(machine)) {
                break;
            }
            for (int i = 0; i < inputSlots.length; i++) {
                if (consumed[i] > 0) {
                    inventory.shrinkSlot(inputSlots[i], consumed[i]);
                }
            }
            for (int i = 0; i < outputs.size(); i++) {
                fitStack(outputs.get(i), outputSlots[i]);
            }
        }
    }

    /** Returns how many crafts the upgrades, inputs and output space allow, at least 1. */
    @Unique
    private int trnu$calculateCrafts(RecipeMatchAccessor match) {
        int crafts = UpgradeUtils.getStackCraftsPerOperation(machine.getUpgradeInventory());
        int[] consumed = match.trnu$getConsumed();
        for (int i = 0; i < inputSlots.length; i++) {
            if (consumed[i] > 0) {
                crafts = Math.min(crafts, inventory.getItem(inputSlots[i]).getCount() / consumed[i]);
            }
        }
        List<ItemStack> outputs = match.trnu$getOutputs();
        for (int i = 0; i < outputs.size(); i++) {
            ItemStack output = outputs.get(i);
            if (!output.isEmpty()) {
                int space = inventory.getMaxStackSize(output) - inventory.getItem(outputSlots[i]).getCount();
                crafts = Math.min(crafts, space / output.getCount());
            }
        }
        return Math.max(crafts, 1);
    }
}
