package trnewupgrades.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import reborncore.common.powerSystem.PowerAcceptorBlockEntity;
import techreborn.init.TRContent;

final class MachineTestUtil {
    private static final BlockPos MACHINE_POS = new BlockPos(3, 1, 3);

    private MachineTestUtil() {
    }

    /**
     * Places a machine, installs one upgrade per slot and keeps it fully powered.
     */
    static <T extends PowerAcceptorBlockEntity> T placeMachine(
            GameTestHelper helper, TRContent.Machine machine, Class<T> type, ItemLike... upgrades) {
        helper.setBlock(MACHINE_POS, machine.getBlock());
        T blockEntity = helper.getBlockEntity(MACHINE_POS, type);
        for (int slot = 0; slot < upgrades.length; slot++) {
            blockEntity.getUpgradeInventory().setItem(slot, new ItemStack(upgrades[slot]));
        }
        helper.onEachTick(() -> blockEntity.setEnergy(blockEntity.getMaxStoredPower()));
        return blockEntity;
    }

    /**
     * Succeeds if the first operation that consumes input consumes exactly
     * {@code expected} items. Checked every tick, so a wrong batch size cannot be
     * hidden by later operations.
     */
    static void expectFirstBatch(GameTestHelper helper, Container inventory, int inputSlot, int expected) {
        int initial = inventory.getItem(inputSlot).getCount();
        helper.onEachTick(() -> {
            int consumed = initial - inventory.getItem(inputSlot).getCount();
            if (consumed == 0) {
                return;
            }
            helper.assertValueEqual(consumed, expected, "items consumed by the first operation");
            helper.succeed();
        });
    }

    /** Same as {@link #expectFirstBatch}, but also checks the resulting output stack. */
    static void expectFirstBatch(GameTestHelper helper, Container inventory, int inputSlot, int expected,
                                 int outputSlot, ItemLike output, int outputCount) {
        int initial = inventory.getItem(inputSlot).getCount();
        helper.onEachTick(() -> {
            int consumed = initial - inventory.getItem(inputSlot).getCount();
            if (consumed == 0) {
                return;
            }
            helper.assertValueEqual(consumed, expected, "items consumed by the first operation");
            ItemStack result = inventory.getItem(outputSlot);
            helper.assertTrue(result.is(output.asItem()), "Unexpected output: " + result);
            helper.assertValueEqual(result.getCount(), outputCount, "output count");
            helper.succeed();
        });
    }

    /**
     * Succeeds once {@code batches} operations have each consumed exactly {@code expected}
     * items, so a machine that only batches its first or later operations fails.
     */
    static void expectBatches(GameTestHelper helper, Container inventory, int inputSlot, int expected, int batches) {
        int[] state = {inventory.getItem(inputSlot).getCount(), 0};
        helper.onEachTick(() -> {
            int count = inventory.getItem(inputSlot).getCount();
            if (count == state[0]) {
                return;
            }
            helper.assertValueEqual(state[0] - count, expected, "items consumed by operation " + (state[1] + 1));
            state[0] = count;
            if (++state[1] == batches) {
                helper.succeed();
            }
        });
    }
}
