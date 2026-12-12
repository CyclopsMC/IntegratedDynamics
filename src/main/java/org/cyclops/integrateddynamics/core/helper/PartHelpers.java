package org.cyclops.integrateddynamics.core.helper;

import com.google.common.collect.ImmutableMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.extensions.ILevelExtension;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.cyclopscore.helper.IModHelpers;
import org.cyclops.cyclopscore.helper.IModHelpersNeoForge;
import org.cyclops.cyclopscore.network.PacketCodecs;
import org.cyclops.integrateddynamics.Capabilities;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.api.PartStateException;
import org.cyclops.integrateddynamics.api.block.cable.ICableFakeable;
import org.cyclops.integrateddynamics.api.evaluate.variable.ValueDeseralizationContext;
import org.cyclops.integrateddynamics.api.network.INetwork;
import org.cyclops.integrateddynamics.api.network.INetworkElement;
import org.cyclops.integrateddynamics.api.part.*;
import org.cyclops.integrateddynamics.api.part.aspect.IAspect;
import org.cyclops.integrateddynamics.core.network.event.UnknownPartEvent;
import org.cyclops.integrateddynamics.core.part.PartTypeBase;
import org.cyclops.integrateddynamics.core.part.PartTypeRegistry;
import org.cyclops.integrateddynamics.core.part.PartTypes;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Helpers related to parts.
 * @author rubensworks
 */
public class PartHelpers {

    /**
     * Get the part container capability at the given position.
     * If possible, prefer using the variant with block state.
     * @param world The world.
     * @param pos The position.
     * @param side The side.
     * @return The optional part container capability.
     */
    @Deprecated
    public static Optional<IPartContainer> getPartContainer(ILevelExtension world, BlockPos pos, @Nullable Direction side) {
        return IModHelpersNeoForge.get().getCapabilityHelpers().getCapability(world, pos, side, Capabilities.PartContainer.BLOCK);
    }

    /**
     * Get the part container capability at the given position.
     * @param world The world.
     * @param pos The position.
     * @param side The side.
     * @param blockState The block state.
     * @return The optional part container capability.
     */
    public static Optional<IPartContainer> getPartContainer(ILevelExtension world, BlockPos pos, @Nullable Direction side, BlockState blockState) {
        return Optional.ofNullable(world.getCapability(Capabilities.PartContainer.BLOCK, pos, blockState, null, side));
    }

    /**
     * Get the part container capability at the given position.
     * If possible, prefer using the variant with block state.
     * @param dimPos The dimensional position.
     * @param side The side.
     * @return The optional part container capability.
     */
    @Deprecated
    public static Optional<IPartContainer> getPartContainer(DimPos dimPos, @Nullable Direction side) {
        return IModHelpersNeoForge.get().getCapabilityHelpers().getCapability(dimPos, side, Capabilities.PartContainer.BLOCK);
    }

    /**
     * Get the part container capability at the given position.
     *
     * @param dimPos      The dimensional position.
     * @param side        The side.
     * @param blockState  The block state.
     * @param blockEntity The block entity.
     * @return The optional part container capability.
     */
    public static Optional<IPartContainer> getPartContainer(DimPos dimPos, @Nullable Direction side, @Nullable BlockState blockState, @Nullable BlockEntity blockEntity) {
        Level level = dimPos.getLevel(true);
        if (level == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(level.getCapability(Capabilities.PartContainer.BLOCK, dimPos.getBlockPos(), blockState, blockEntity, side));
    }

    /**
     * Get the part container capability at the given position.
     * If it is not present, then an illegal state exception will be thrown.
     *
     * This should only be called if you know for certain that there will be a part container present.
     *
     * @param world The world.
     * @param pos The position.
     * @param side The side.
     * @return The part container capability.
     */
    public static IPartContainer getPartContainerChecked(Level world, BlockPos pos, @Nullable Direction side) {
        return getPartContainer(world, pos, side)
                .orElseThrow(() -> new PartStateException(DimPos.of(world, pos), side));
    }

    /**
     * Get the part container capability at the given position.
     * If it is not present, then an illegal state exception will be thrown.
     *
     * This should only be called if you know for certain that there will be a part container present.
     *
     * @param dimPos The dimensional position.
     * @param side The side.
     * @return The part container capability.
     */
    public static IPartContainer getPartContainerChecked(DimPos dimPos, @Nullable Direction side) {
       return PartHelpers.getPartContainer(dimPos, side)
               .orElseThrow(() -> new PartStateException(dimPos, side));
    }

    /**
     * Get the part container capability at the given position.
     * If it is not present, then an illegal state exception will be thrown.
     * <p>
     * This should only be called if you know for certain that there will be a part container present.
     *
     * @param dimPos      The dimensional position.
     * @param side        The side.
     * @param blockState  The block state.
     * @param blockEntity The block entity.
     * @return The part container capability.
     */
    public static IPartContainer getPartContainerChecked(DimPos dimPos, @Nullable Direction side, @Nullable BlockState blockState, @Nullable BlockEntity blockEntity) {
        return PartHelpers.getPartContainer(dimPos, side, blockState, blockEntity)
                .orElseThrow(() -> new PartStateException(dimPos, side));
    }

    /**
     * Get the part container capability at the given position.
     * If it is not present, then an illegal state exception will be thrown.
     *
     * This should only be called if you know for certain that there will be a part container present.
     *
     * @param pos The part position.
     * @return The part container capability.
     */
    public static IPartContainer getPartContainerChecked(PartPos pos) {
        return PartHelpers.getPartContainerChecked(pos.getPos(), pos.getSide());
    }

    /**
     * Check if the given part type is null and run it through the network even bus in an {@link UnknownPartEvent}
     * to get another type.
     * @param network The network.
     * @param partTypeName The part name.
     * @param partType The part type.
     * @return A possibly non-null part type.
     */
    public static IPartType validatePartType(INetwork network, String partTypeName, @Nullable IPartType partType) {
        if(network != null && partType == null) {
            UnknownPartEvent event = new UnknownPartEvent(network, partTypeName);
            network.getEventBus().post(event);
            partType = event.getPartType();
        }
        return partType;
    }

    /**
     * Write the given part type to nbt.
     * @param valueOutput The output to write to.
     * @param side The side to write.
     * @param partType The part type to write.
     */
    public static void serializePartType(ValueOutput valueOutput, Direction side, IPartType partType) {
        valueOutput.putString("__partType", partType.getUniqueName().toString());
        valueOutput.putString("__side", side.getSerializedName());
    }

    /**
     * Write the given part data to nbt.
     * @param valueOutput The output to write to.
     * @param pos The position of the part, used for error reporting.
     * @param partData The part data.
     * @return If the writing succeeded.
     */
    public static boolean serializePart(ValueOutput valueOutput, BlockPos pos, Pair<Direction, PartStateHolder<?, ?>> partData) {
        IPartType part = partData.getValue().getPart();
        IPartState partState = partData.getValue().getState();
        serializePartType(valueOutput, partData.getKey(), part);
        try {
            part.serializeState(valueOutput, partState);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            IntegratedDynamics.clog(org.apache.logging.log4j.Level.ERROR,  String.format("The part %s at position %s was errored " +
                    "and is removed.", part.getUniqueName(), pos));
            return false;
        }
    }

    /**
     * Write the given parts to nbt.
     * @param valueOutput The output to write to.
     * @param pos The position of the part, used for error reporting.
     * @param partData The part data.
     */
    public static void serializeParts(ValueOutput valueOutput, BlockPos pos, Map<Direction, PartStateHolder<?, ?>> partData) {
        ValueOutput.ValueOutputList partList = valueOutput.childrenList("parts");
        for(Map.Entry<Direction, PartHelpers.PartStateHolder<?, ?>> entry : partData.entrySet()) {
            if(!serializePart(partList.addChild(), pos, Pair.of(entry.getKey(), entry.getValue()))) {
                partList.discardLast();
            }
        }
    }

    /**
     * Read a part from nbt.
     * @param valueInput The value to read from.
     * @param network The network the part will be part of.
     * @param pos The position of the part, used for error reporting.
     * @return The part data.
     */
    public static Pair<Direction, IPartType> deserializePartType(ValueInput valueInput, @Nullable INetwork network, BlockPos pos) {
        String partTypeName = valueInput.getString("__partType").orElseThrow();
        IPartType partType = validatePartType(network, partTypeName, PartTypes.REGISTRY.getPartType(Identifier.parse(partTypeName)));
        if(partType != null) {
            Direction side = Direction.byName(valueInput.getString("__side").orElseThrow());
            if (side != null) {
                return Pair.of(side, partType);
            } else {
                IntegratedDynamics.clog(org.apache.logging.log4j.Level.WARN, String.format("The part %s at position %s was at an invalid " +
                                "side and removed.",
                        partType.getUniqueName(), pos));
            }
        } else {
            IntegratedDynamics.clog(org.apache.logging.log4j.Level.WARN, String.format("The part %s at position %s was unknown and removed.",
                    partTypeName, pos));
        }
        return null;
    }

    /**
     * Read part data from nbt.
     * @param valueInput The value to read from.
     * @param network The network the part will be part of.
     * @param pos The position of the part, used for error reporting.
     * @return The part data.
     */
    public static Pair<Direction, ? extends PartStateHolder<?, ?>> deserializePart(ValueInput valueInput, @Nullable INetwork network, BlockPos pos) {
        Pair<Direction, IPartType> partData = deserializePartType(valueInput, network, pos);
        if(partData != null) {
            IPartState partState = partData.getValue().deserializeState(valueInput);
            return Pair.of(partData.getKey(), PartStateHolder.of(partData.getValue(), partState));
        }
        return null;
    }

    /**
     * Read parts data from nbt.
     * If the world is not null and we are running client-side,
     * a block render update will automatically be triggered if needed.
     * @param valueInput The value to read from.
     * @param network The network the part will be part of.
     * @param pos The position of the part, used for error reporting.
     * @param partData The map of part data to write to.
     * @param world The world.
     */
    public static void deserializeParts(ValueInput valueInput, @Nullable INetwork network, BlockPos pos,
                                        Map<Direction, PartStateHolder<?, ?>> partData, Level world) {
        Map<Direction, PartStateHolder<?, ?>> oldPartData = ImmutableMap.copyOf(partData);
        partData.clear();
        for (ValueInput partTag : valueInput.childrenList("parts").orElseThrow()) {
            Pair<Direction, ? extends PartStateHolder<?, ?>> part = deserializePart(partTag, network, pos);
            if(part != null) {
                partData.put(part.getKey(), part.getValue());
            }
        }

        // Trigger block render update if at least one of the parts requires it.
        if (world != null && world.isClientSide()) {
            boolean triggerBlockRenderUpdate = false;
            for (Direction side : Direction.values()) {
                PartStateHolder<?, ?> oldData = oldPartData.get(side);
                PartStateHolder<?, ?> newData = partData.get(side);
                if (oldData != null || newData != null) {
                    IPartType oldPartType = oldData != null ? oldData.getPart() : null;
                    IPartType newPartType = newData != null ? newData.getPart() : null;
                    IPartState oldPartState = oldData != null ? oldData.getState() : null;
                    IPartState newPartState = newData != null ? newData.getState() : null;

                    if (oldPartType != newPartType
                            || oldPartType.shouldTriggerBlockRenderUpdate(oldPartState, newPartState)) {
                        triggerBlockRenderUpdate = true;
                        break;
                    }
                }
            }
            if (triggerBlockRenderUpdate) {
                IModHelpers.get().getBlockHelpers().markForUpdate(world, pos);
            }
        }
    }

    /**
     * Remove a part from the given side of the given part container.
     * @param world The world.
     * @param pos The position of the container.
     * @param side The side.
     * @param player The player that is removing the part or null.
     * @param destroyIfEmpty If the cable block must be removed if no other parts are present after this removal.
     * @param dropMainElement If the main part element should be dropped.
     * @param saveState If the element state should be saved in the item.
     * @return If the block was set to air (removed).
     */
    public static boolean removePart(Level world, BlockPos pos, Direction side, @Nullable Player player,
                                     boolean destroyIfEmpty, boolean dropMainElement, boolean saveState) {
        IPartContainer partContainer = getPartContainerChecked(world, pos, side);
        ICableFakeable cableFakeable = CableHelpers.getCableFakeable(world, pos, side).orElse(null);
        partContainer.removePart(side, player, dropMainElement, saveState);

        // Remove full cable block if this was the last part and if it was already an unreal cable.
        boolean removeCompletely = destroyIfEmpty && (cableFakeable == null || !cableFakeable.isRealCable()) && !partContainer.hasParts();
        if(removeCompletely) {
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        } else {
            world.updateNeighborsAt(pos, world.getBlockState(pos).getBlock());
            // If there is a cable in the direction of the removed part, try connecting with it.
            if (CableHelpers.getCable(world, pos.relative(side), side.getOpposite()).isPresent()) {
                CableHelpers.updateConnections(world, pos, side);
                CableHelpers.updateConnections(world, pos.relative(side), side.getOpposite());
                NetworkHelpers.initNetwork(world, pos, side);
            }
        }

        return !removeCompletely;
    }

    /**
     * Add a part to the given side with the part state in the given item.
     * @param level The world.
     * @param pos The position of the container.
     * @param side The side.
     * @param partType The part type.
     * @param itemStack The item holding the part state.
     * @return If the part was added.
     */
    public static boolean addPart(Level level, BlockPos pos, Direction side, IPartType partType, ItemStack itemStack) {
        IPartContainer partContainer = getPartContainerChecked(level, pos, side);
        if(partContainer.canAddPart(side, partType)) {
            if(!level.isClientSide()) {
                partContainer.setPart(side, partType, partType.getState(ValueDeseralizationContext.of(level), new PartPathElement(pos), itemStack));
            }
            return true;
        }
        return false;
    }

    /**
     * Add a part to the given side with the part state.
     * @param world The world.
     * @param pos The position of the container.
     * @param side The side.
     * @param partType The part type.
     * @param partState The part state.
     * @return If the part was added.
     */
    public static boolean addPart(Level world, BlockPos pos, Direction side, IPartType partType, IPartState partState) {
        IPartContainer partContainer = getPartContainerChecked(world, pos, side);
        if(partContainer.canAddPart(side, partType)) {
            if(!world.isClientSide()) {
                partContainer.setPart(side, partType, partState);
            }
            return true;
        }
        return false;
    }

    /**
     * Forcefully set a part at the given side.
     * @param network The network.
     * @param world The world.
     * @param pos The position of the container.
     * @param side The side.
     * @param part The part to set.
     * @param partState The part state to set.
     * @param callback The callback for the part state holder.
     * @return If the part could be placed.
     */
    public static boolean setPart(@Nullable INetwork network, Level world, BlockPos pos, Direction side, IPartType part, IPartState partState, IPartStateHolderCallback callback) {
        callback.onSet(PartStateHolder.of(part, partState));
        if(network != null) {
            IPartContainer partContainer = PartHelpers.getPartContainerChecked(world, pos, side);
            INetworkElement networkElement = part.createNetworkElement(partContainer, DimPos.of(world, pos), side);
            if(!network.addNetworkElement(networkElement, false)) {
                // In this case, the addition failed because that part id is already present in the network,
                // therefore we have to make a new state for that part (with a new id) and retry.
                partState = part.defaultBlockState();
                callback.onSet(PartStateHolder.of(part, partState));
                IntegratedDynamics.clog(org.apache.logging.log4j.Level.WARN, "A part already existed in the network, this is possibly a " +
                        "result from item duplication.");
                network.addNetworkElement(networkElement, false);
            }
            return true;
        }
        return false;
    }

    /**
     * If the given player can currently interact with the part gui at the given position.
     * @param target The part target.
     * @param player The player.
     * @param expectedPartContainer The expected part container.
     * @return If the player can interact with it, which requires the part to still be present.
     */
    public static boolean canInteractWith(PartTarget target, Player player, IPartContainer expectedPartContainer) {
        IPartContainer partContainer = PartHelpers.getPartContainer(target.getCenter().getPos(), target.getCenter().getSide()).orElse(null);
        return partContainer != null && partContainer == expectedPartContainer && partContainer.hasPart(target.getCenter().getSide());
    }

    /**
     * Get a part at the given position.
     * @param partPos The part position.
     * @return The part.
     */
    public static @Nullable PartStateHolder<?, ?> getPart(PartPos partPos) {
        Direction side = partPos.getSide();
        IPartContainer partContainer = PartHelpers.getPartContainer(partPos.getPos(), partPos.getSide()).orElse(null);
        if (partContainer != null && partContainer.hasPart(side)) {
            return PartStateHolder.of(partContainer.getPart(side), partContainer.getPartState(side));
        }
        return null;
    }

    private static void openMenu(ServerPlayer player, MenuProvider containerProvider, Consumer<RegistryFriendlyByteBuf> extraDataWriter) {
        // The buffer given by NeoForge's writeClientSideData is always registry-aware
        IModHelpers.get().getMinecraftHelpers().openMenu(player, containerProvider, packetBuffer -> extraDataWriter.accept((RegistryFriendlyByteBuf) packetBuffer));
    }

    /**
     * Open a part gui container from the server.
     * @param player The player opening the gui.
     * @param pos The part position.
     * @param partType The part type.
     * @return The action result.
     */
    public static InteractionResult openContainerPart(ServerPlayer player, PartPos pos, IPartType<?, ?> partType) {
        return partType.getContainerProvider(pos)
                .<InteractionResult>map(containerProvider -> {
                    openMenu(player, containerProvider, packetBuffer -> partType.writeExtraGuiData(packetBuffer, pos, player));
                    return InteractionResult.SUCCESS;
                })
                .orElse(InteractionResult.PASS);
    }

    /**
     * Open a part settings gui container from the server.
     * @param player The player opening the gui.
     * @param pos The part position.
     * @param partType The part type.
     * @return If the part has a container provider for settings.
     */
    public static boolean openContainerPartSettings(ServerPlayer player, PartPos pos, IPartType<?, ?> partType) {
        return partType.getContainerProviderSettings(pos)
                .map(containerProvider -> {
                    openMenu(player, containerProvider, packetBuffer -> partType.writeExtraGuiDataSettings(packetBuffer, pos, player));
                    return true;
                })
                .orElse(false);
    }

    /**
     * Open an aspect settings gui container from the server.
     * @param player The player opening the gui.
     * @param pos The part position.
     * @param aspect The aspect for which to show the settings.
     */
    public static void openContainerAspectSettings(ServerPlayer player, PartPos pos, IAspect<?, ?> aspect) {
        openMenu(player, aspect.getPropertiesContainerProvider(pos),
                packetBuffer -> packetBuffer.writeUtf(aspect.getUniqueName().toString()));
    }

    /**
     * Open a part offset gui container from the server.
     * @param player The player opening the gui.
     * @param pos The part position.
     * @param partType The part type.
     * @return If the part has a container provider for offsets.
     */
    public static boolean openContainerPartOffsets(ServerPlayer player, PartPos pos, IPartType<?, ?> partType) {
        return partType.getContainerProviderOffsets(pos)
                .map(containerProvider -> {
                    openMenu(player, containerProvider, packetBuffer -> partType.writeExtraGuiDataOffsets(packetBuffer, pos, player));
                    return true;
                })
                .orElse(false);
    }

    /**
     * Construct a data holder for constructing a part-related container.
     * @param pos A part position.
     * @return A data holder.
     */
    public static Triple<IPartContainer, PartTypeBase, PartTarget> getContainerPartConstructionData(PartPos pos) {
        IPartContainer partContainer = PartHelpers.getPartContainer(pos.getPos(), pos.getSide()).orElse(null);
        if(partContainer == null) {
            IntegratedDynamics.clog(org.apache.logging.log4j.Level.WARN, String.format("The tile at %s is not a valid part container.", pos));
            return null;
        }
        IPartType partType = partContainer.getPart(pos.getSide());
        if(partType == null || !(partType instanceof PartTypeBase)) {
            IntegratedDynamics.clog(org.apache.logging.log4j.Level.WARN, String.format("The part container at %s side %s does not " +
                    "have a valid part.", pos, pos.getSide()));
            return null;
        }
        PartTarget target = partType.getTarget(pos, partContainer.getPartState(pos.getSide()));
        return Triple.of(partContainer, (PartTypeBase) partType, target);
    }

    /**
     * Read a part target from a packet buffer.
     * @param packetBuffer A packet buffer.
     * @return A part target.
     */
    public static PartTarget readPartTarget(RegistryFriendlyByteBuf packetBuffer) {
        return PartTarget.fromCenter(PacketCodecs.read(packetBuffer, PartPos.class));
    }

    /**
     * Read a part from a packet buffer.
     * @param packetBuffer A packet buffer.
     * @return A part.
     * @param <P> The part type type.
     * @param <S> The part state type.
     */
    public static <P extends IPartType<P, S>, S extends IPartState<P>> P readPart(FriendlyByteBuf packetBuffer) {
        String name = packetBuffer.readUtf();
        return (P) Objects.requireNonNull(PartTypeRegistry.getInstance().getPartType(Identifier.parse(name)),
                String.format("Could not find a part by name %s", name));
    }

    /**
     * A part and state holder.
     * @param <P> The part type type.
     * @param <S> The part state type.
     */
    public static class PartStateHolder<P extends IPartType<P, S>, S extends IPartState<P>> {

        private final IPartType<P, S> part;
        private final S state;

        public PartStateHolder(IPartType<P, S> part, S state) {
            this.part = part;
            this.state = state;
        }

        public IPartType<P, S> getPart() {
            return part;
        }

        public S getState() {
            return state;
        }

        public static PartStateHolder<?, ?> of(IPartType part, IPartState partState) {
            return new PartStateHolder(part, partState);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            PartStateHolder<?, ?> that = (PartStateHolder<?, ?>) o;
            return Objects.equals(part, that.part) && Objects.equals(state, that.state);
        }

        @Override
        public int hashCode() {
            return Objects.hash(part, state);
        }

        @Override
        public String toString() {
            return "PartStateHolder{" +
                    "part=" + part +
                    ", state=" + state +
                    '}';
        }

    }

    /**
     * A callback for setting part state holders.
     */
    public static interface IPartStateHolderCallback {

        public void onSet(PartStateHolder<?, ?> partStateHolder);

    }

}
