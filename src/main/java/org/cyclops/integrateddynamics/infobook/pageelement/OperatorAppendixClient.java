package org.cyclops.integrateddynamics.infobook.pageelement;

import com.google.common.collect.Lists;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import org.cyclops.cyclopscore.helper.IModHelpers;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.cyclopscore.infobook.pageelement.SectionAppendixClient;
import org.cyclops.integrateddynamics.api.evaluate.operator.IOperator;
import org.cyclops.integrateddynamics.api.evaluate.variable.IValueType;

import java.util.List;

/**
 * @author rubensworks
 */
public class OperatorAppendixClient extends SectionAppendixClient<OperatorAppendix> {
    protected OperatorAppendixClient(OperatorAppendix sectionAppendix) {
        super(sectionAppendix);
    }

    @Override
    protected void drawElement(ScreenInfoBook gui, GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        OperatorAppendix section = getSectionAppendix();
        IOperator operator = section.getOperator();
        IModHelpers helpers = IModHelpers.get();
        Font font = gui.getFont();

        int yOffset = 5;
        gui.drawAppendixFrame(guiGraphics, x - 1, y - 1 - yOffset, section.getWidth() + 2, section.getHeight() + 2,
                helpers.getL10NHelpers().localize("operator.integrateddynamics"), x, width, ARGB.color(255, 30, 20, 120));

        // Name and symbol
        String operatorName = helpers.getL10NHelpers().localize(operator.getTranslationKey());
        gui.drawScaledCenteredString(guiGraphics, operatorName + " (" + operator.getSymbol() + ")", x, y + 9, width, 1f, width - 4, gui.getTitleColor());

        // Type signature, such as 'Number, Number -> Number'
        List<String> inputs = Lists.newArrayList();
        for (IValueType<?> inputType : operator.getInputTypes()) {
            inputs.add(inputType.getDisplayColorFormat() + helpers.getL10NHelpers().localize(inputType.getTranslationKey()) + ChatFormatting.RESET);
        }
        String output = operator.getOutputType().getDisplayColorFormat() + helpers.getL10NHelpers().localize(operator.getOutputType().getTranslationKey());
        String arrow = ChatFormatting.DARK_GRAY + " → " + ChatFormatting.RESET;
        int offsetY = 20;
        if (section.getSignatureLines() == 1) {
            drawCentered(gui, guiGraphics, String.join(", ", inputs) + arrow + output, x, y + offsetY, width);
        } else {
            drawCentered(gui, guiGraphics, String.join(", ", inputs), x, y + offsetY, width);
            drawCentered(gui, guiGraphics, arrow.substring(2) + output, x, y + offsetY + 10, width);
        }
        offsetY += section.getSignatureLines() * 10 + 2;

        guiGraphics.fill(x + 4, y + offsetY, x + width - 4, y + offsetY + 1, ARGB.color(70, gui.getTitleColor()));
        offsetY += 5;

        // Global and local names, as used in expressions
        drawLabeled(gui, guiGraphics, "info_book.integrateddynamics.operator.global", operator.getGlobalInteractName(), x + 4, y + offsetY, width - 8);
        if (operator.getInputTypes().length > 0) {
            String scopedTypeName = helpers.getL10NHelpers().localize(operator.getInputTypes()[0].getTranslationKey());
            drawLabeled(gui, guiGraphics, "info_book.integrateddynamics.operator.method",
                    operator.getInputTypes()[0].getDisplayColorFormat() + scopedTypeName + "." + operator.getScopedInteractName(), x + 4, y + offsetY + 10, width - 8);
        }
    }

    private static void drawCentered(ScreenInfoBook gui, GuiGraphicsExtractor guiGraphics, String text, int x, int y, int width) {
        FormattedCharSequence line = gui.remapColors(Component.literal(text).getVisualOrderText());
        int textWidth = gui.getFont().width(line);
        if (textWidth > width - 4) {
            gui.drawScaledCenteredString(guiGraphics, text, x, y, width, 1f, width - 4, gui.getTextColor());
        } else {
            guiGraphics.text(gui.getFont(), line, x + (width - textWidth) / 2, y, gui.getTextColor(), false);
        }
    }

    private static void drawLabeled(ScreenInfoBook gui, GuiGraphicsExtractor guiGraphics, String labelKey, String value, int x, int y, int width) {
        String text = ChatFormatting.DARK_GRAY + IModHelpers.get().getL10NHelpers().localize(labelKey) + "  " + ChatFormatting.RESET + value;
        FormattedCharSequence line = gui.remapColors(Component.literal(text).getVisualOrderText());
        Font font = gui.getFont();
        if (font.width(line) > width) {
            line = gui.remapColors(Component.literal(font.plainSubstrByWidth(text, width - font.width("…")) + "…").getVisualOrderText());
        }
        guiGraphics.text(font, line, x, y, gui.getTextColor(), false);
    }

    @Override
    protected void postDrawElement(ScreenInfoBook gui, GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        if(mx >= x && my >= y && mx <= x + getSectionAppendix().getWidth() && my <= y + gui.getFont().lineHeight ) {
            List<Component> lines = Lists.newArrayList();
            getSectionAppendix().getOperator().loadTooltip(lines::add, true);
            guiGraphics.setComponentTooltipForNextFrame(gui.getFont(), lines, mx, my);
        }
    }
}
