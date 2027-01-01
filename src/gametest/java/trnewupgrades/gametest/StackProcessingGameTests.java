package trnewupgrades.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import reborncore.common.util.RebornInventory;
import techreborn.blockentity.machine.tier1.AlloySmelterBlockEntity;
import techreborn.blockentity.machine.tier1.ElectricFurnaceBlockEntity;
import techreborn.blockentity.machine.tier1.GrinderBlockEntity;
import techreborn.blockentity.machine.tier1.RecyclerBlockEntity;
import techreborn.blockentity.machine.tier1.RollingMachineBlockEntity;
import techreborn.init.TRContent;
import trnewupgrades.config.TRNUConfig;
import trnewupgrades.init.TRNUContent.Upgrades;

/**
 * Checks how many items each kind of machine processes per operation. Every
 * machine here has its own mixin, so each one is covered separately.
 */
public class StackProcessingGameTests {
    private static final int STACK = TRNUConfig.stackCraftsPerOperation;
    private static final int OMNI = TRNUConfig.omniCraftsPerOperation;

    // Grinder: 1 blaze rod -> 4 blaze powder, 200 ticks

    private static GrinderBlockEntity grinder(GameTestHelper helper, int input, ItemLike... upgrades) {
        GrinderBlockEntity grinder = MachineTestUtil.placeMachine(
                helper, TRContent.Machine.GRINDER, GrinderBlockEntity.class, upgrades);
        grinder.getInventory().setItem(0, new ItemStack(Items.BLAZE_ROD, input));
        return grinder;
    }

    @GameTest(maxTicks = 300)
    public void grinderWithoutUpgradesProcessesOne(GameTestHelper helper) {
        var inventory = grinder(helper, 64).getInventory();
        MachineTestUtil.expectFirstBatch(helper, inventory, 0, 1, 1, Items.BLAZE_POWDER, 4);
    }

    @GameTest(maxTicks = 400)
    public void grinderStackProcessesConfiguredAmount(GameTestHelper helper) {
        var inventory = grinder(helper, 64, Upgrades.STACK, Upgrades.OVERCLOCKERMK2).getInventory();
        MachineTestUtil.expectFirstBatch(helper, inventory, 0, STACK, 1, Items.BLAZE_POWDER, STACK * 4);
    }

    @GameTest(maxTicks = 400)
    public void grinderStackIsLimitedByInput(GameTestHelper helper) {
        var inventory = grinder(helper, 5, Upgrades.STACK, Upgrades.OVERCLOCKERMK2).getInventory();
        MachineTestUtil.expectFirstBatch(helper, inventory, 0, 5, 1, Items.BLAZE_POWDER, 20);
    }

    @GameTest(maxTicks = 400)
    public void grinderStackIsLimitedByOutputSpace(GameTestHelper helper) {
        var inventory = grinder(helper, 64, Upgrades.STACK, Upgrades.OVERCLOCKERMK2).getInventory();
        inventory.setItem(1, new ItemStack(Items.BLAZE_POWDER, 50));
        MachineTestUtil.expectFirstBatch(helper, inventory, 0, 3, 1, Items.BLAZE_POWDER, 62);
    }

    @GameTest
    public void grinderStackScalesRecipeTime(GameTestHelper helper) {
        GrinderBlockEntity grinder = grinder(helper, 64, Upgrades.STACK);
        helper.runAfterDelay(5, () -> {
            var crafter = grinder.getRecipeCrafter();
            helper.assertTrue(crafter.currentTickTime > 0, "Grinder did not start a recipe");
            helper.assertValueEqual(crafter.currentNeededTicks, 200 * STACK, "needed ticks");
            helper.succeed();
        });
    }

    // Alloy smelter: 3 copper ingots + 1 tin ingot -> 4 bronze ingots

    @GameTest(maxTicks = 400)
    public void alloySmelterStackConsumesEveryIngredient(GameTestHelper helper) {
        var inventory = MachineTestUtil.placeMachine(helper, TRContent.Machine.ALLOY_SMELTER,
                AlloySmelterBlockEntity.class, Upgrades.STACK, Upgrades.OVERCLOCKERMK2).getInventory();
        inventory.setItem(0, new ItemStack(Items.COPPER_INGOT, 16));
        inventory.setItem(1, new ItemStack(TRContent.Ingots.TIN, 64));
        helper.succeedWhen(() -> {
            // 16 copper is enough for 5 crafts
            helper.assertValueEqual(inventory.getItem(2).getCount(), 20, "bronze ingots");
            helper.assertValueEqual(inventory.getItem(0).getCount(), 1, "copper left");
            helper.assertValueEqual(inventory.getItem(1).getCount(), 59, "tin left");
        });
    }

    // Electric furnace

    private static RebornInventory<?> furnace(GameTestHelper helper, ItemLike... upgrades) {
        ElectricFurnaceBlockEntity furnace = MachineTestUtil.placeMachine(
                helper, TRContent.Machine.ELECTRIC_FURNACE, ElectricFurnaceBlockEntity.class, upgrades);
        furnace.inventory.setItem(0, new ItemStack(Items.RAW_IRON, 64));
        return furnace.inventory;
    }

    @GameTest(maxTicks = 300)
    public void furnaceWithoutUpgradesProcessesOne(GameTestHelper helper) {
        MachineTestUtil.expectFirstBatch(helper, furnace(helper), 0, 1, 1, Items.IRON_INGOT, 1);
    }

    @GameTest(maxTicks = 400)
    public void furnaceStackProcessesConfiguredAmount(GameTestHelper helper) {
        var inventory = furnace(helper, Upgrades.STACK, Upgrades.OVERCLOCKERMK2);
        MachineTestUtil.expectFirstBatch(helper, inventory, 0, STACK, 1, Items.IRON_INGOT, STACK);
    }

    @GameTest(maxTicks = 100)
    public void furnaceOmniProcessesConfiguredAmount(GameTestHelper helper) {
        MachineTestUtil.expectFirstBatch(helper, furnace(helper, Upgrades.OMNI), 0, OMNI, 1, Items.IRON_INGOT, OMNI);
    }

    // Recycler: scrap is random, so only the consumed input is checked

    private static RebornInventory<?> recycler(GameTestHelper helper, ItemLike... upgrades) {
        RecyclerBlockEntity recycler = MachineTestUtil.placeMachine(
                helper, TRContent.Machine.RECYCLER, RecyclerBlockEntity.class, upgrades);
        recycler.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 64));
        return recycler.getInventory();
    }

    @GameTest(maxTicks = 100)
    public void recyclerWithoutUpgradesProcessesOne(GameTestHelper helper) {
        MachineTestUtil.expectFirstBatch(helper, recycler(helper), 0, 1);
    }

    @GameTest(maxTicks = 600)
    public void recyclerStackProcessesConfiguredAmount(GameTestHelper helper) {
        MachineTestUtil.expectFirstBatch(helper, recycler(helper, Upgrades.STACK), 0, STACK);
    }

    @GameTest(maxTicks = 100)
    public void recyclerOmniProcessesConfiguredAmount(GameTestHelper helper) {
        MachineTestUtil.expectFirstBatch(helper, recycler(helper, Upgrades.OMNI), 0, OMNI);
    }

    // Rolling machine: 2 iron ingots side by side -> 2 heavy weighted pressure plates

    private static RebornInventory<?> rollingMachine(GameTestHelper helper, ItemLike... upgrades) {
        RollingMachineBlockEntity machine = MachineTestUtil.placeMachine(
                helper, TRContent.Machine.ROLLING_MACHINE, RollingMachineBlockEntity.class, upgrades);
        machine.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        machine.inventory.setItem(1, new ItemStack(Items.IRON_INGOT, 64));
        return machine.inventory;
    }

    @GameTest(maxTicks = 400)
    public void rollingMachineWithoutUpgradesProcessesOne(GameTestHelper helper) {
        MachineTestUtil.expectFirstBatch(
                helper, rollingMachine(helper), 0, 1, 9, Items.HEAVY_WEIGHTED_PRESSURE_PLATE, 2);
    }

    @GameTest(maxTicks = 600)
    public void rollingMachineStackProcessesConfiguredAmount(GameTestHelper helper) {
        var inventory = rollingMachine(helper, Upgrades.STACK, Upgrades.OVERCLOCKERMK2);
        MachineTestUtil.expectFirstBatch(
                helper, inventory, 0, STACK, 9, Items.HEAVY_WEIGHTED_PRESSURE_PLATE, STACK * 2);
    }

    @GameTest(maxTicks = 100)
    public void rollingMachineOmniFillsOutput(GameTestHelper helper) {
        var inventory = rollingMachine(helper, Upgrades.OMNI);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(inventory.getItem(9).getCount(), 64, "output count");
            helper.assertValueEqual(inventory.getItem(0).getCount(), 32, "ingots left in slot 0");
            helper.assertValueEqual(inventory.getItem(1).getCount(), 32, "ingots left in slot 1");
        });
    }

    @GameTest(maxTicks = 100)
    public void rollingMachineOmniCraftsInOneOperation(GameTestHelper helper) {
        // 2 plates per craft, so the output slot limits the batch to 32
        MachineTestUtil.expectFirstBatch(helper, rollingMachine(helper, Upgrades.OMNI), 0, 32,
                9, Items.HEAVY_WEIGHTED_PRESSURE_PLATE, 64);
    }

    // With an overclocker MK3 every operation takes a single tick

    @GameTest(maxTicks = 100)
    public void rollingMachineStackWithMk3BatchesEveryOperation(GameTestHelper helper) {
        var inventory = rollingMachine(helper, Upgrades.STACK, Upgrades.OVERCLOCKERMK3);
        MachineTestUtil.expectBatches(helper, inventory, 0, STACK, 2);
    }

    @GameTest(maxTicks = 100)
    public void furnaceStackWithMk3BatchesEveryOperation(GameTestHelper helper) {
        var inventory = furnace(helper, Upgrades.STACK, Upgrades.OVERCLOCKERMK3);
        MachineTestUtil.expectBatches(helper, inventory, 0, STACK, 4);
    }

    @GameTest(maxTicks = 100)
    public void recyclerStackWithMk3BatchesEveryOperation(GameTestHelper helper) {
        var inventory = recycler(helper, Upgrades.STACK, Upgrades.OVERCLOCKERMK3);
        MachineTestUtil.expectBatches(helper, inventory, 0, STACK, 4);
    }
}
