package org.cyclops.integrateddynamics.infobook.pageelement;

import com.google.common.collect.Lists;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.cyclops.cyclopscore.helper.Helpers;
import org.cyclops.cyclopscore.helper.L10NHelpers;
import org.cyclops.cyclopscore.infobook.IInfoBook;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.cyclopscore.infobook.pageelement.SectionAppendix;

import java.util.Collections;
import java.util.List;

/**
 * An appendix in a titled frame that shows the description of its element,
 * wrapped to the frame width and capped so that the appendix always fits on a single page.
 * @author rubensworks
 */
public abstract class DescribedAppendix extends SectionAppendix {

    protected static final int WIDTH = 108;
    protected static final int PADDING = 2;
    protected static final int GAP = 3;
    protected static final int LINE_HEIGHT = 9;
    private static final int OFFSET_Y = 5;
    // A page holds 17 lines, so this is the tallest appendix that still fits on one
    private static final int MAX_HEIGHT = 17 * LINE_HEIGHT - 2 * OFFSET_Y;
    private static final int DESCRIPTION_COLOR = Helpers.RGBToInt(64, 64, 64);
    private static final String ELLIPSIS = "…";

    private final String descriptionKey;
    private String descriptionText;
    private List<String> descriptionLines = Collections.emptyList();

    protected DescribedAppendix(IInfoBook infoBook, String descriptionKey) {
        super(infoBook);
        this.descriptionKey = descriptionKey;
    }

    protected abstract int getHeightWithoutDescription();

    @Override
    protected int getOffsetY() {
        return OFFSET_Y;
    }

    @Override
    protected int getWidth() {
        return WIDTH;
    }

    @Override
    protected int getHeight() {
        int descriptionHeight = getDescriptionLines(Minecraft.getInstance().font).size() * LINE_HEIGHT;
        return getHeightWithoutDescription() + (descriptionHeight > 0 ? descriptionHeight + GAP : 0);
    }

    @OnlyIn(Dist.CLIENT)
    protected List<String> getDescriptionLines(Font font) {
        Language language = Language.getInstance();
        String text = language.has(descriptionKey) ? language.getOrDefault(descriptionKey) : "";
        // Re-wrap when the language changes
        if (!text.equals(descriptionText)) {
            descriptionText = text;
            int maxLines = (MAX_HEIGHT - getHeightWithoutDescription() - GAP) / LINE_HEIGHT;
            descriptionLines = wrap(font, text, WIDTH - 2 * PADDING, maxLines);
        }
        return descriptionLines;
    }

    @OnlyIn(Dist.CLIENT)
    protected static List<String> wrap(Font font, String text, int width, int maxLines) {
        if (text.isEmpty() || maxLines <= 0) {
            return Collections.emptyList();
        }
        List<String> lines = Lists.newArrayList();
        for (FormattedText line : font.getSplitter().splitLines(text, width, Style.EMPTY)) {
            lines.add(line.getString());
        }
        if (lines.size() > maxLines) {
            lines = Lists.newArrayList(lines.subList(0, maxLines));
            String last = lines.get(maxLines - 1);
            lines.set(maxLines - 1, font.plainSubstrByWidth(last, width - font.width(ELLIPSIS)) + ELLIPSIS);
        }
        return lines;
    }

    @OnlyIn(Dist.CLIENT)
    protected void drawFrame(ScreenInfoBook gui, GuiGraphics guiGraphics, int x, int y, int width, String titleKey) {
        gui.drawOuterBorder(guiGraphics, x - 1, y - 1 - OFFSET_Y, getWidth() + 2, getHeight() + 2 + OFFSET_Y, 0.5F, 0.5F, 0.5F, 0.4f);
        gui.drawTextBanner(guiGraphics, x + width / 2, y - 2 - OFFSET_Y);
        gui.drawScaledCenteredString(guiGraphics, L10NHelpers.localize(titleKey), x, y - 2 - OFFSET_Y, width, 0.9f, gui.getBannerWidth() - 6, Helpers.RGBToInt(120, 20, 30));
    }

    /**
     * @return The height that was drawn.
     */
    @OnlyIn(Dist.CLIENT)
    protected int drawDescription(Font font, GuiGraphics guiGraphics, int x, int y) {
        List<String> lines = getDescriptionLines(font);
        for (int i = 0; i < lines.size(); i++) {
            drawString(font, guiGraphics, lines.get(i), x + PADDING, y + i * LINE_HEIGHT, DESCRIPTION_COLOR);
        }
        return lines.isEmpty() ? 0 : lines.size() * LINE_HEIGHT + GAP;
    }

    @OnlyIn(Dist.CLIENT)
    protected static void drawString(Font font, GuiGraphics guiGraphics, String text, int x, int y, int color) {
        font.drawInBatch(text, x, y, color, false, guiGraphics.pose().last().pose(), guiGraphics.bufferSource(),
                Font.DisplayMode.NORMAL, 0, 15728880);
    }

}
