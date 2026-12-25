package org.cyclops.integrateddynamics.infobook.pageelement;

import com.google.common.collect.Lists;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.cyclops.cyclopscore.helper.IModHelpers;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.cyclopscore.infobook.pageelement.SectionAppendixClient;
import org.cyclops.integrateddynamics.api.part.aspect.IAspect;
import org.cyclops.integrateddynamics.api.part.aspect.IAspectWrite;
import org.cyclops.integrateddynamics.api.part.aspect.property.IAspectPropertyTypeInstance;

import java.util.List;

/**
 * @author rubensworks
 */
public class AspectAppendixClient extends SectionAppendixClient<AspectAppendix> {

    private static final int SLOT_SIZE = 16;
    private static final int ICON_OFFSET_X = 4;
    private static final int ICON_OFFSET_Y = 3;

    protected AspectAppendixClient(AspectAppendix sectionAppendix) {
        super(sectionAppendix);
    }

    @Override
    protected void drawElement(ScreenInfoBook gui, GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        AspectAppendix section = getSectionAppendix();
        IAspect aspect = section.getAspect();
        IModHelpers helpers = IModHelpers.get();
        Font font = gui.getFont();

        int yOffset = 5;
        gui.drawAppendixFrame(guiGraphics, x - 1, y - 1 - yOffset, section.getWidth() + 2, section.getHeight() + 2,
                helpers.getL10NHelpers().localize("aspect.integrateddynamics.name"), x, width, ARGB.color(255, 30, 20, 120));

        // Icon and name
        guiGraphics.item(section.getItemStack(), x + ICON_OFFSET_X, y + ICON_OFFSET_Y);
        String aspectName = helpers.getL10NHelpers().localize(aspect.getTranslationKey());
        int nameWidth = width - 26;
        if (font.width(aspectName) > nameWidth) {
            aspectName = font.plainSubstrByWidth(aspectName, nameWidth - font.width("…")) + "…";
        }
        guiGraphics.text(font, aspectName, x + 24, y + 7, gui.getTitleColor(), false);

        // Direction chip and value type
        boolean write = aspect instanceof IAspectWrite;
        String chip = helpers.getL10NHelpers().localize(write ? "info_book.integrateddynamics.aspect.write" : "info_book.integrateddynamics.aspect.read");
        int chipWidth = font.width(chip) + 6;
        int chipY = y + 22;
        guiGraphics.fill(x + 4, chipY - 2, x + 4 + chipWidth, chipY + 9, write ? ARGB.color(255, 150, 70, 30) : gui.getTitleColor());
        guiGraphics.text(font, chip, x + 7, chipY, ARGB.color(255, 240, 232, 205), false);
        String valueTypeName = aspect.getValueType().getDisplayColorFormat() + helpers.getL10NHelpers().localize(aspect.getValueType().getTranslationKey());
        guiGraphics.text(font, gui.remapColors(Component.literal(valueTypeName).getVisualOrderText()), x + 8 + chipWidth, chipY, gui.getTextColor(), false);

        // Properties
        if (aspect.hasProperties()) {
            int offsetY = 37;
            guiGraphics.text(font, ChatFormatting.DARK_GRAY + helpers.getL10NHelpers().localize("gui.integrateddynamics.part.properties"), x + 4, y + offsetY, gui.getTextColor(), false);
            for (IAspectPropertyTypeInstance property : ((IAspect<?, ?>) aspect).getPropertyTypes()) {
                offsetY += 10;
                guiGraphics.text(font, "· " + helpers.getL10NHelpers().localize(property.getTranslationKey()), x + 8, y + offsetY, gui.getTextColor(), false);
            }
        }
    }

    @Override
    protected void postDrawElement(ScreenInfoBook gui, GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height, int page, int mx, int my) {
        if(mx >= x + ICON_OFFSET_X && my >= y + ICON_OFFSET_Y && mx <= x + ICON_OFFSET_X + SLOT_SIZE && my <= y + ICON_OFFSET_Y + SLOT_SIZE) {
            List<Component> lines = Lists.newArrayList();
            getSectionAppendix().getAspect().loadTooltip(lines::add, true);
            guiGraphics.setComponentTooltipForNextFrame(gui.getFont(), lines, mx, my);
        }
    }
}
