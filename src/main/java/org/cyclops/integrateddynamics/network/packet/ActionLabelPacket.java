package org.cyclops.integrateddynamics.network.packet;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.cyclops.cyclopscore.network.CodecField;
import org.cyclops.cyclopscore.network.PacketCodec;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.core.persist.world.LabelsWorldStorage;
import org.cyclops.integrateddynamics.inventory.container.ContainerLabeller;

import javax.annotation.Nullable;

/**
 * Packet for notifying onLabelPacket changes.
 * @author rubensworks
 *
 */
public class ActionLabelPacket extends PacketCodec {

    public static final Type<ActionLabelPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID, "action_label"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionLabelPacket> CODEC = getCodec(ActionLabelPacket::new);

    @CodecField
    private int variableId;
    @CodecField
    private String label;
    @CodecField
    private boolean remove;

    public ActionLabelPacket() {
        super(TYPE);
    }

    /**
     * @param variableId The variable id.
     * @param label The label, or null to remove the label.
     */
    public ActionLabelPacket(int variableId, @Nullable String label) {
        super(TYPE);
        this.variableId = variableId;
        // A null string can not be encoded, so removals are marked separately
        this.label = label == null ? "" : label;
        this.remove = label == null;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void actionClient(Level world, Player player) {
        if(remove) {
            LabelsWorldStorage.getInstance(IntegratedDynamics._instance).removeUnsafe(variableId);
        } else {
            LabelsWorldStorage.getInstance(IntegratedDynamics._instance).putUnsafe(variableId, label);
        }
    }

    @Override
    public void actionServer(Level world, ServerPlayer player) {
        // Only the variable in the player's open labeller may be (un)labelled.
        if (!(player.containerMenu instanceof ContainerLabeller containerLabeller) || !containerLabeller.hasVariable(variableId)) {
            return;
        }
        if (label.length() > LabelsWorldStorage.MAX_LABEL_LENGTH) {
            return;
        }
        if(remove) {
            LabelsWorldStorage.getInstance(IntegratedDynamics._instance).remove(variableId);
        } else {
            LabelsWorldStorage.getInstance(IntegratedDynamics._instance).put(variableId, label);
        }
    }

}
