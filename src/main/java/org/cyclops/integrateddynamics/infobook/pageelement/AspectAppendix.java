package org.cyclops.integrateddynamics.infobook.pageelement;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.cyclops.cyclopscore.helper.L10NHelpers;
import org.cyclops.cyclopscore.infobook.IInfoBook;
import org.cyclops.cyclopscore.infobook.InfoSection;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.item.IVariableFacadeHandlerRegistry;
import org.cyclops.integrateddynamics.api.part.aspect.IAspect;
import org.cyclops.integrateddynamics.api.part.aspect.IAspectWrite;
import org.cyclops.integrateddynamics.api.part.aspect.property.IAspectPropertyTypeInstance;
import org.cyclops.integrateddynamics.core.helper.L10NValues;
import org.cyclops.integrateddynamics.core.item.AspectVariableFacade;
import org.cyclops.integrateddynamics.part.aspect.Aspects;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Aspect appendix.
 * @author rubensworks
 */
public class AspectAppendix extends DescribedAppendix {

    private static final int SLOT_SIZE = 16;
    private static final int HEADER_HEIGHT = SLOT_SIZE + GAP;

    private final IAspect aspect;
    private ItemStack itemStack;

    public AspectAppendix(IInfoBook infoBook, IAspect aspect) {
        super(infoBook, aspect.getTranslationKey() + ".info");
        this.aspect = aspect;
    }

    @Override
    protected int getHeightWithoutDescription() {
        int propertiesHeight = aspect.hasProperties() ? 2 + (aspect.getPropertyTypes().size() + 1) * LINE_HEIGHT : 0;
        return HEADER_HEIGHT + LINE_HEIGHT + propertiesHeight + 1;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected void drawElement(ScreenInfoBook gui, GuiGraphics guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        Font font = gui.getFont();
        drawFrame(gui, guiGraphics, x, y, width, "aspect.integrateddynamics.name");

        Lighting.setupForFlatItems();
        guiGraphics.renderItem(itemStack, x + PADDING, y);

        // Name, centered in the space next to the icon
        int nameX = x + PADDING + SLOT_SIZE + 2;
        int nameWidth = x + width - PADDING - nameX;
        gui.drawScaledCenteredString(guiGraphics, L10NHelpers.localize(aspect.getTranslationKey()), nameX, y + 8, nameWidth, 1f, nameWidth, 0);
        int offsetY = HEADER_HEIGHT;
        offsetY += drawDescription(font, guiGraphics, x, y + offsetY);

        String valueString = aspect.getValueType().getDisplayColorFormat() + L10NHelpers.localize(aspect.getValueType().getTranslationKey());
        drawString(font, guiGraphics, L10NHelpers.localize(aspect instanceof IAspectWrite ? L10NValues.GUI_INPUT : L10NValues.GUI_OUTPUT, valueString),
                x + PADDING, y + offsetY, 0);
        offsetY += LINE_HEIGHT;

        // Settings
        if (aspect.hasProperties()) {
            offsetY += 2;
            drawString(font, guiGraphics, ChatFormatting.DARK_GRAY + L10NHelpers.localize("gui.integrateddynamics.part.properties"),
                    x + PADDING, y + offsetY, 0);
            for (IAspectPropertyTypeInstance property : ((IAspect<?, ?>) aspect).getPropertyTypes()) {
                offsetY += LINE_HEIGHT;
                drawString(font, guiGraphics, ChatFormatting.DARK_GRAY + L10NHelpers.localize(property.getTranslationKey()),
                        x + PADDING + 8, y + offsetY, 0);
            }
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected void postDrawElement(ScreenInfoBook gui, GuiGraphics guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        if(mx >= x && my >= y && mx <= x + getWidth() && my <= y + SLOT_SIZE) {
            List<Component> lines = Lists.newArrayList();
            aspect.loadTooltip(lines, true);
            guiGraphics.renderComponentTooltip(gui.getFont(), lines, mx, my);
        }

        GlStateManager._enableBlend();
        GlStateManager._blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void preBakeElement(InfoSection infoSection) {

    }

    @Override
    public void bakeElement(InfoSection infoSection) {
        IVariableFacadeHandlerRegistry registry = IntegratedDynamics._instance.getRegistryManager().getRegistry(IVariableFacadeHandlerRegistry.class);
        itemStack = registry.writeVariableFacadeItem(new ItemStack(RegistryEntries.ITEM_VARIABLE),
                new AspectVariableFacade(false, 0, aspect), Aspects.REGISTRY);
    }

}
