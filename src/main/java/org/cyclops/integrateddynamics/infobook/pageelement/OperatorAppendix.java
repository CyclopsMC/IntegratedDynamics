package org.cyclops.integrateddynamics.infobook.pageelement;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.cyclops.cyclopscore.helper.L10NHelpers;
import org.cyclops.cyclopscore.infobook.IInfoBook;
import org.cyclops.cyclopscore.infobook.InfoSection;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.integrateddynamics.api.evaluate.operator.IOperator;
import org.cyclops.integrateddynamics.api.evaluate.variable.IValueType;
import org.cyclops.integrateddynamics.core.helper.L10NValues;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Operator appendix.
 * @author rubensworks
 */
public class OperatorAppendix extends DescribedAppendix {

    private static final int HEADER_HEIGHT = 12;
    private static final int SMALL_LINE_HEIGHT = 8;

    private final IOperator operator;

    public OperatorAppendix(IInfoBook infoBook, IOperator operator) {
        super(infoBook, operator.getTranslationKey() + ".info");
        this.operator = operator;
    }

    @Override
    protected int getHeightWithoutDescription() {
        int typeLines = operator.getInputTypes().length + 1;
        int nameLines = operator.getInputTypes().length > 0 ? 2 : 1;
        return HEADER_HEIGHT + typeLines * LINE_HEIGHT + GAP + nameLines * SMALL_LINE_HEIGHT + 1;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected void drawElement(ScreenInfoBook gui, GuiGraphics guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        Font font = gui.getFont();
        int innerWidth = width - 2 * PADDING;
        drawFrame(gui, guiGraphics, x, y, width, "operator.integrateddynamics");

        String operatorName = L10NHelpers.localize(operator.getTranslationKey());
        gui.drawScaledCenteredString(guiGraphics, operatorName + " (" + operator.getSymbol() + ")", x, y + 5, width, 1f, innerWidth, 0);
        int offsetY = HEADER_HEIGHT;
        offsetY += drawDescription(font, guiGraphics, x, y + offsetY);

        // Input/output types
        IValueType[] inputTypes = operator.getInputTypes();
        for (int i = 0; i < inputTypes.length; i++) {
            String typeName = inputTypes[i].getDisplayColorFormat() + L10NHelpers.localize(inputTypes[i].getTranslationKey());
            String line = inputTypes.length == 1
                    ? L10NHelpers.localize(L10NValues.GUI_INPUT, typeName)
                    : L10NHelpers.localize(L10NValues.GUI_INPUT_NUMBERED, i + 1, typeName);
            drawString(font, guiGraphics, line, x + PADDING, y + offsetY, 0);
            offsetY += LINE_HEIGHT;
        }
        String outputTypeName = L10NHelpers.localize(operator.getOutputType().getTranslationKey());
        drawString(font, guiGraphics, L10NHelpers.localize(L10NValues.GUI_OUTPUT,
                operator.getOutputType().getDisplayColorFormat() + outputTypeName), x + PADDING, y + offsetY, 0);
        offsetY += LINE_HEIGHT + GAP;

        // Global/local names
        gui.drawScaledCenteredString(guiGraphics, L10NHelpers.localize(L10NValues.GUI_OPERATOR_GLOBALNAME,
                operator.getGlobalInteractName()), x, y + offsetY + 3, width, 1f, innerWidth, 0);
        offsetY += SMALL_LINE_HEIGHT;
        if (inputTypes.length > 0) {
            String scopedTypeName = L10NHelpers.localize(inputTypes[0].getTranslationKey());
            gui.drawScaledCenteredString(guiGraphics, L10NHelpers.localize(L10NValues.GUI_OPERATOR_LOCALNAME,
                    inputTypes[0].getDisplayColorFormat() + scopedTypeName + "." + operator.getScopedInteractName()), x, y + offsetY + 3, width, 1f, innerWidth, 0);
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected void postDrawElement(ScreenInfoBook gui, GuiGraphics guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        if(mx >= x && my >= y && mx <= x + getWidth() && my <= y + HEADER_HEIGHT) {
            List<Component> lines = Lists.newArrayList();
            operator.loadTooltip(lines, true);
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

    }

}
