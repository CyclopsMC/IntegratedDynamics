package org.cyclops.integrateddynamics.api.block.cable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.function.TriFunction;
import org.cyclops.integrateddynamics.core.block.BlockRayTraceResultComponent;

import javax.annotation.Nullable;

/**
 * Handles ray tracing for cables at positions that are not rendered at their actual position,
 * such as cables in moving or rotated structures.
 *
 * Implementations should either implement {@link #transformToBlockSpace(BlockPos, Entity, Vec3)},
 * or {@link #rayTrace(BlockPos, Entity, TriFunction)}.
 *
 * @author rubensworks
 */
public interface ICableRayTraceHandler {

    public boolean canHandle(BlockPos pos, @Nullable Entity entity);

    /**
     * A custom ray trace handler.
     * This is only called if {@link #transformToBlockSpace(BlockPos, Entity, Vec3)} returns null.
     * @param pos The block position to perform a ray trace for.
     * @param entity The entity.
     * @param parentRayTracer The parent ray trace logic, which accepts the position of the block's lower corner in world space.
     * @return A holder object with information on the ray tracing.
     * @deprecated Implement {@link #transformToBlockSpace(BlockPos, Entity, Vec3)} instead, which also supports rotations.
     */
    @Deprecated
    public default BlockRayTraceResultComponent rayTrace(BlockPos pos, @Nullable Entity entity, TriFunction<BlockPos, Entity, Vec3, BlockRayTraceResultComponent> parentRayTracer) {
        return parentRayTracer.apply(pos, entity, Vec3.atLowerCornerOf(pos));
    }

    /**
     * Transform a position from world space into the coordinate space of the given block position.
     * This is applied to the start and end of the entity's ray before it is traced against the block's shape,
     * which allows any affine transformation (such as translation, rotation and scaling) to be handled.
     * @param pos The block position to perform a ray trace for.
     * @param entity The entity.
     * @param position A position in world space.
     * @return The position in the coordinate space of the block position,
     *         or null to fall back to {@link #rayTrace(BlockPos, Entity, TriFunction)}.
     */
    @Nullable
    public default Vec3 transformToBlockSpace(BlockPos pos, Entity entity, Vec3 position) {
        return null;
    }
}
