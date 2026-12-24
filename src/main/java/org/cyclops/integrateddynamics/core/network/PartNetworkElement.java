package org.cyclops.integrateddynamics.core.network;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.integrateddynamics.api.PartStateException;
import org.cyclops.integrateddynamics.api.network.*;
import org.cyclops.integrateddynamics.api.part.*;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;
import org.cyclops.integrateddynamics.core.helper.PartHelpers;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A network element for parts.
 * @author rubensworks
 */
public class PartNetworkElement<P extends IPartType<P, S>, S extends IPartState<P>> extends NetworkElementBase
        implements IPartNetworkElement<P, S>, IEnergyConsumingNetworkElement {

    private final P part;
    private final PartPos center;

    private S tempState = null;
    private S lastPartState = null;

    public PartNetworkElement(P part, PartPos center) {
        this.part = part;
        this.center = center;
    }

    protected static DimPos getCenterPos(PartTarget target) {
        return target.getCenter().getPos();
    }

    protected static Direction getCenterSide(PartTarget target) {
        return target.getCenter().getSide();
    }

    protected static DimPos getTargetPos(PartTarget target) {
        return target.getTarget().getPos();
    }

    protected static Direction getTargetSide(PartTarget target) {
        return target.getTarget().getSide();
    }

    @Override
    public P getPart() {
        return part;
    }

    @Override
    public PartTarget getTarget() {
        return getPart().getTarget(this.center, getPartState());
    }

    public PartTarget getTarget(S partState) {
        return getPart().getTarget(this.center, partState);
    }

    public S getTempState() {
        return tempState;
    }

    public void setTempState(S tempState) {
        this.tempState = tempState;
    }

    @Override
    public IPartContainer getPartContainer() {
        return PartHelpers.getPartContainerChecked(this.center.getPos(), this.center.getSide());
    }

    public IPartContainer getPartContainer(@Nullable BlockState blockState, @Nullable BlockEntity blockEntity) {
        return PartHelpers.getPartContainerChecked(this.center.getPos(), this.center.getSide(), blockState, blockEntity);
    }

    public Optional<IPartContainer> getPartContainerOptional() {
        return PartHelpers.getPartContainer(this.center.getPos(), this.center.getSide());
    }

    @Override
    public void setPriorityAndChannel(INetwork network, int priority, int channel) {
        S partState = getPartState();
        this.lastPartState = partState;
        //noinspection deprecation
        part.setPriorityAndChannel(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState, priority, channel);
    }

    @Override
    public int getPriority() {
        S partState = getPartStateOptional();
        return partState != null ? part.getPriority(partState) : 0;
    }

    @Override
    public int getChannel() {
        S partState = getPartStateOptional();
        return partState != null ? part.getChannel(partState) : IPositionedAddonsNetwork.DEFAULT_CHANNEL;
    }

    @Override
    public boolean canRevalidate(INetwork network) {
        return canRevalidatePositioned(network, this.center.getPos());
    }

    @Override
    public void revalidate(INetwork network) {
        super.revalidate(network);
        if (revalidatePositioned(network, this.center.getPos())) {
            afterNetworkReAlive(network);

            // Ensure that non-ticking parts are also revalidated.
            DimPos dimPos = this.center.getPos();
            NetworkHelpers.getNetworkElementProvider(dimPos.getLevel(true), dimPos.getBlockPos(), null)
                    .ifPresent(networkElementProvider -> {
                        for (INetworkElement element : networkElementProvider.createNetworkElements(dimPos.getLevel(true), dimPos.getBlockPos())) {
                            if (!element.equals(this)) {
                                element.revalidate(network);
                                element.afterNetworkReAlive(network);
                            }
                        }
                    });
        }
    }

    @Override
    public boolean isLoaded() {
        return INetworkElement.shouldTick(this.center.getPos());
    }

    public boolean hasPartState() {
        if (isLoaded()) {
            return getPartContainerOptional()
                    .map(partContainer -> partContainer.hasPart(this.center.getSide()))
                    .orElse(false);
        }
        return false;
    }

    /**
     * Resolve the part state of this element using a single part container lookup,
     * or null if this element is not loaded or has no part.
     *
     * Contrary to calling {@link #hasPartState()} and {@link #getPartState()} in sequence,
     * this only requires a single (relatively expensive) part container lookup.
     *
     * @return The part state, or null.
     */
    @Nullable
    protected S getPartStateOptional() {
        return isLoaded() ? getPartStateOptionalLoaded() : null;
    }

    /**
     * Resolve the part state of this element using a single part container lookup,
     * assuming that this element is loaded, or null if it has no part.
     * @return The part state, or null.
     */
    @Nullable
    protected S getPartStateOptionalLoaded() {
        IPartContainer partContainer = getPartContainerOptional().orElse(null);
        if (partContainer == null || !partContainer.hasPart(this.center.getSide())) {
            return null;
        }
        return (S) partContainer.getPartState(this.center.getSide());
    }

    @Override
    public S getPartState() throws PartStateException {
        IPartContainer partContainer = getPartContainer();
        if(partContainer != null) {
            return (S) partContainer.getPartState(this.center.getSide());
        } else {
            throw new PartStateException(this.center.getPos(), this.center.getSide());
        }
    }

    public S getPartState(@Nullable BlockState blockState, @Nullable BlockEntity blockEntity) throws PartStateException {
        IPartContainer partContainer = getPartContainer(blockState, blockEntity);
        if(partContainer != null) {
            return (S) partContainer.getPartState(this.center.getSide());
        } else {
            throw new PartStateException(this.center.getPos(), this.center.getSide());
        }
    }

    /**
     * Get the part state for cleaning up this element,
     * during which the block entity may already be gone, for example when it was moved by a contraption mod.
     * @param blockState The block state, or null to use the one in the level.
     * @param blockEntity The block entity, or null to use the one in the level.
     * @return The part state, or the last known one if the part is not available anymore.
     * @throws PartStateException If no part state is known.
     */
    protected S getPartStateForCleanup(@Nullable BlockState blockState, @Nullable BlockEntity blockEntity) throws PartStateException {
        S partState = PartHelpers.getPartContainer(this.center.getPos(), this.center.getSide(), blockState, blockEntity)
                .filter(partContainer -> partContainer.hasPart(this.center.getSide()))
                .map(partContainer -> (S) partContainer.getPartState(this.center.getSide()))
                .orElse(this.lastPartState);
        if (partState == null) {
            throw new PartStateException(this.center.getPos(), this.center.getSide());
        }
        return partState;
    }

    @Override
    public int getConsumptionRate() {
        return getPart().getConsumptionRate(getPartState());
    }

    @Override
    public void postUpdate(INetwork network, boolean updated) {
        S partState = getPartState();
        part.postUpdate(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState, updated);
    }

    @Override
    public int getUpdateInterval() {
        return part.getUpdateInterval(getPartState());
    }

    @Override
    public boolean isUpdate() {
        return part.isUpdate(getPartState());
    }

    @Override
    public void update(INetwork network) {
        S partState = getPartState();
        part.update(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState);
    }

    @Override
    public void beforeNetworkKill(INetwork network, @Nullable BlockState blockState, @Nullable BlockEntity blockEntity) {
        S partState = getPartStateForCleanup(blockState, blockEntity);
        part.beforeNetworkKill(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState);
    }

    @Override
    public void afterNetworkAlive(INetwork network) {
        S partState = getPartState();
        part.afterNetworkAlive(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState);
    }

    @Override
    public void afterNetworkReAlive(INetwork network) {
        S partState = getPartState();
        part.afterNetworkReAlive(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState);
        this.center.getPos().getLevel(true).invalidateCapabilities(this.center.getPos().getBlockPos());
    }

    @Override
    public void addDrops(BlockState blockState, BlockEntity blockEntity, List<ItemStack> itemStacks, boolean dropMainElement, boolean saveState) {
        S partState = getPartState(blockState, blockEntity);
        part.addDrops(getTarget(partState), partState, itemStacks, dropMainElement, saveState);
    }

    @Override
    public boolean onNetworkAddition(INetwork network) {
        IPartNetwork partNetwork = NetworkHelpers.getPartNetworkChecked(network);
        S partState = getPartState();
        this.lastPartState = partState;
        boolean res = partNetwork.addPart(partState.getId(), this.center);
        if(res) {
            part.onNetworkAddition(network, partNetwork, getTarget(partState), partState);
            this.center.getPos().getLevel(true).invalidateCapabilities(this.center.getPos().getBlockPos());
        }
        return res;
    }

    @Override
    public void onNetworkRemoval(INetwork network, BlockState blockState, BlockEntity blockEntity) {
        IPartNetwork partNetwork = NetworkHelpers.getPartNetworkChecked(network);
        S partState = getPartStateForCleanup(blockState, blockEntity);
        partNetwork.removePart(partState.getId());
        part.onNetworkRemoval(network, partNetwork, getTarget(partState), partState);
    }

    @Override
    public void onPreRemoved(INetwork network) {
        part.onPreRemoved(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(), (tempState = getPartState()));
    }

    @Override
    public void onPostRemoved(INetwork network) {
        part.onPostRemoved(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(tempState), Objects.requireNonNull(tempState));
        tempState = null;
        this.center.getPos().getLevel(true).invalidateCapabilities(this.center.getPos().getBlockPos());
    }

    @Override
    public void onNeighborBlockChange(@Nullable INetwork network, BlockGetter world, @Nullable Direction side) {
        S partState = getPartState();
        part.onBlockNeighborChange(network, NetworkHelpers.getPartNetworkChecked(network), getTarget(partState), partState, world, side);
    }

    @Override
    public Optional<P> getNetworkEventListener() {
        return Optional.of(getPart());
    }

    public boolean equals(Object o) {
        return o instanceof IPartNetworkElement && compareTo((INetworkElement) o) == 0;
    }

    @Override
    public int hashCode() {
        int result = part.hashCode();
        result = 31 * result + this.center.hashCode();
        return result;
    }

    @Override
    public int compareTo(INetworkElement o) {
        if (o instanceof IPartNetworkElement) {
            IPartNetworkElement p = (IPartNetworkElement) o;

            // Part types are singletons, so identical part types are guaranteed to have
            // an identical unique name and translation key.
            // Comparing them by identity avoids those (much more expensive) string comparisons.
            boolean samePartType = this.getPart() == p.getPart();
            if (!samePartType) {
                int compClass = this.getPart().getUniqueName().compareTo(p.getPart().getUniqueName());
                if (compClass != 0) {
                    return compClass;
                }
            }

            // If this or the other part is not loaded, we IGNORE the priority,
            // because that depends on tile entity data, which requires loading the part/chunk.
            int compPriority = !isLoaded() || !p.isLoaded() ? 0
                    : -Integer.compare(this.getPriorityLoaded(), getPriorityOfLoaded(p));
            if (compPriority != 0) {
                return compPriority;
            }

            if (!samePartType) {
                int compPart = getPart().getTranslationKey().compareTo(p.getPart().getTranslationKey());
                if (compPart != 0) {
                    return compPart;
                }
            }

            int compPos = this.center.getPos().compareTo(p.getPosition());
            if (compPos != 0) {
                return compPos;
            }
            return this.center.getSide().compareTo(p.getSide());
        }

        return this.getClass().getName().compareTo(o.getClass().getName());
    }

    /**
     * @return The priority of this element, assuming that it is loaded.
     */
    protected int getPriorityLoaded() {
        S partState = getPartStateOptionalLoaded();
        return partState != null ? part.getPriority(partState) : 0;
    }

    /**
     * @param element A loaded part network element.
     * @return The priority of the given element.
     */
    protected static int getPriorityOfLoaded(IPartNetworkElement element) {
        return element instanceof PartNetworkElement
                ? ((PartNetworkElement<?, ?>) element).getPriorityLoaded() : element.getPriority();
    }

    @Override
    public DimPos getPosition() {
        return this.center.getPos();
    }

    @Override
    public Direction getSide() {
        return this.center.getSide();
    }

    @Override
    public int getId() {
        S partState = getPartStateOptional();
        return partState != null ? partState.getId() : -1;
    }

    @Override
    public Identifier getGroup() {
        return IPartNetworkElement.GROUP;
    }
}
