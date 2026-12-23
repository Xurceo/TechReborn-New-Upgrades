package trnewupgrades.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import reborncore.common.powerSystem.RcEnergyTier;
import techreborn.blockentity.machine.tier1.GrinderBlockEntity;
import techreborn.init.TRContent;
import trnewupgrades.config.TRNUConfig;
import trnewupgrades.init.TRNUContent.Upgrades;

/** Checks what each upgrade does to the stats of a machine. */
public class UpgradeEffectGameTests {
    // Upgrades are applied on the machine tick, so give it a moment to run.
    private static final int SETTLE_TICKS = 3;

    private static GrinderBlockEntity grinder(GameTestHelper helper, ItemLike... upgrades) {
        return MachineTestUtil.placeMachine(helper, TRContent.Machine.GRINDER, GrinderBlockEntity.class, upgrades);
    }

    private static void assertClose(GameTestHelper helper, double actual, double expected, String name) {
        helper.assertTrue(Math.abs(actual - expected) < 1.0E-6, name + ": expected " + expected + ", got " + actual);
    }

    @GameTest
    public void transformerMk2RaisesTierByTwo(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper);
        RcEnergyTier base = grinder.getTier();
        grinder.getUpgradeInventory().setItem(0, new ItemStack(Upgrades.TRANSFORMERMK2));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            helper.assertValueEqual(grinder.getTier().ordinal(), base.ordinal() + 2, "tier ordinal");
            helper.succeed();
        });
    }

    @GameTest
    public void transformerInfiniteGivesInfiniteTier(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper, Upgrades.TRANSFORMERINFINITE);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            helper.assertValueEqual(grinder.getTier(), RcEnergyTier.INFINITE, "tier");
            helper.succeed();
        });
    }

    @GameTest
    public void overclockerMk2ChangesSpeedPowerAndStorage(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper, Upgrades.OVERCLOCKERMK2);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            assertClose(helper, grinder.getRecipeCrafter().getSpeedMultiplier(), TRNUConfig.overclockermk2Speed, "speed");
            assertClose(helper, grinder.getRecipeCrafter().getPowerMultiplier(), 1 + TRNUConfig.overclockermk2Power, "power");
            helper.assertValueEqual(grinder.getMaxStoredPower(), grinder.getBaseMaxPower() * 11, "storage");
            helper.succeed();
        });
    }

    @GameTest
    public void overclockerMk3ChangesSpeedPowerAndStorage(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper, Upgrades.OVERCLOCKERMK3);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            // RebornCore caps the speed multiplier at 0.99.
            assertClose(helper, grinder.getRecipeCrafter().getSpeedMultiplier(), 0.99, "speed");
            assertClose(helper, grinder.getRecipeCrafter().getPowerMultiplier(), 1 + TRNUConfig.overclockermk3Power, "power");
            helper.assertValueEqual(grinder.getMaxStoredPower(), grinder.getBaseMaxPower() * 41, "storage");
            helper.succeed();
        });
    }

    @GameTest
    public void omniCombinesUpgrades(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper, Upgrades.OMNI);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            helper.assertValueEqual(grinder.getTier(), RcEnergyTier.INFINITE, "tier");
            assertClose(helper, grinder.getRecipeCrafter().getSpeedMultiplier(), 0.99, "speed");
            assertClose(helper, grinder.getRecipeCrafter().getPowerMultiplier(),
                    (1 + TRNUConfig.omniCraftsPerOperation) * (1 + TRNUConfig.overclockermk3Power), "power");
            helper.succeed();
        });
    }

    @GameTest
    public void removingUpgradeRestoresMachine(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper, Upgrades.OMNI);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            helper.assertValueEqual(grinder.getTier(), RcEnergyTier.INFINITE, "tier with upgrade");
            grinder.getUpgradeInventory().setItem(0, ItemStack.EMPTY);
        });
        helper.runAfterDelay(SETTLE_TICKS * 2, () -> {
            assertClose(helper, grinder.getRecipeCrafter().getSpeedMultiplier(), 0, "speed");
            assertClose(helper, grinder.getRecipeCrafter().getPowerMultiplier(), 1, "power");
            helper.assertValueEqual(grinder.getMaxStoredPower(), grinder.getBaseMaxPower(), "storage");
            helper.assertTrue(grinder.getTier() != RcEnergyTier.INFINITE, "Tier was not reset");
            helper.succeed();
        });
    }
}
