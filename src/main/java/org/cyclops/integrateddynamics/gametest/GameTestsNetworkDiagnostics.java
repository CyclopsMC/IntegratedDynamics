package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.mutable.MutableLong;
import org.cyclops.cyclopscore.helper.MinecraftHelpers;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.network.INetwork;
import org.cyclops.integrateddynamics.api.network.INetworkElement;
import org.cyclops.integrateddynamics.api.network.IPartNetworkElement;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;
import org.cyclops.integrateddynamics.core.helper.PartHelpers;
import org.cyclops.integrateddynamics.core.network.diagnostics.NetworkDiagnostics;
import org.cyclops.integrateddynamics.core.part.PartTypes;

import java.util.UUID;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsNetworkDiagnostics {

    public static final String TEMPLATE_EMPTY = "empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(1, 1, 1);
    public static final int TICKS = 2 * MinecraftHelpers.SECOND_IN_TICKS;

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TICKS + 20)
    public void testNetworkDiagnosticsDurationsKeptOnNetworkChange(GameTestHelper helper) {
        BlockPos measuredPos = helper.absolutePos(POS);
        BlockPos changedPos = helper.absolutePos(POS.east());
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), measuredPos, Direction.NORTH, PartTypes.REDSTONE_READER,
                new ItemStack(PartTypes.REDSTONE_READER.getItem()));
        INetwork network = NetworkHelpers.getNetworkChecked(helper.getLevel(), measuredPos, null);
        INetworkElement measuredElement = network.getElements().stream()
                .filter(element -> element instanceof IPartNetworkElement<?, ?> partElement
                        && partElement.getPart() == PartTypes.REDSTONE_READER)
                .findFirst()
                .orElseThrow();

        UUID measurement = NetworkDiagnostics.getInstance().startMeasurementWithoutPlayer(
                "GameTestsNetworkDiagnostics.testNetworkDiagnosticsDurationsKeptOnNetworkChange", TICKS);
        MutableLong lastDuration = new MutableLong();
        MutableInt increases = new MutableInt();
        MutableInt decreases = new MutableInt();
        helper.onEachTick(() -> {
            long duration = network.getLastSecondDuration(measuredElement);
            if (duration > lastDuration.longValue()) {
                increases.increment();
            } else if (duration < lastDuration.longValue()) {
                decreases.increment();
            }
            lastDuration.setValue(duration);

            // Change the network in every tick
            if (helper.getTick() % 2 == 0) {
                PartHelpers.addPart(helper.getLevel(), changedPos, Direction.NORTH, PartTypes.REDSTONE_WRITER,
                        new ItemStack(PartTypes.REDSTONE_WRITER.getItem()));
            } else {
                PartHelpers.removePart(helper.getLevel(), changedPos, Direction.NORTH, null, false, false, false);
            }
        });

        helper.runAtTickTime(TICKS, () -> {
            NetworkDiagnostics.getInstance().clearMeasurement(measurement);
            helper.assertTrue(NetworkHelpers.getNetworkChecked(helper.getLevel(), measuredPos, null) == network,
                    "The network was replaced instead of changed");
            // Durations of the current second only shrink when they are reset after each second
            helper.assertTrue(decreases.intValue() <= TICKS / MinecraftHelpers.SECOND_IN_TICKS + 1,
                    "Durations were reset more often than once per second: " + decreases.intValue() + " times");
            helper.assertTrue(increases.intValue() >= TICKS / 2,
                    "Durations were not measured, they only increased " + increases.intValue() + " times");
            helper.succeed();
        });
    }

}
