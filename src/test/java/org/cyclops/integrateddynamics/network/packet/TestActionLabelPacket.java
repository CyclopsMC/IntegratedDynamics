package org.cyclops.integrateddynamics.network.packet;

import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

/**
 * @author rubensworks
 */
public class TestActionLabelPacket {

    protected static byte[] encode(ActionLabelPacket packet) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), null, null);
        packet.encode(buffer);
        return ByteBufUtil.getBytes(buffer);
    }

    protected static byte[] reencode(byte[] bytes) {
        ActionLabelPacket packet = new ActionLabelPacket();
        packet.decode(new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), null, null));
        return encode(packet);
    }

    @Test
    public void testLabel() {
        byte[] bytes = encode(new ActionLabelPacket(5, "abc"));
        assertThat(reencode(bytes), is(bytes));
    }

    @Test
    public void testRemoval() {
        byte[] bytes = encode(new ActionLabelPacket(5, null));
        assertThat(reencode(bytes), is(bytes));
    }

    @Test
    public void testRemovalDiffersFromEmptyLabel() {
        assertThat(encode(new ActionLabelPacket(5, null)), not(encode(new ActionLabelPacket(5, ""))));
    }
}
