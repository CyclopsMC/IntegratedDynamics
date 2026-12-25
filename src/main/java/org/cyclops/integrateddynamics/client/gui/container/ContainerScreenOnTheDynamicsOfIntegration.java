package org.cyclops.integrateddynamics.client.gui.container;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.cyclops.cyclopscore.client.gui.image.Images;
import org.cyclops.cyclopscore.helper.AdvancementHelpers;
import org.cyclops.cyclopscore.infobook.HyperLink;
import org.cyclops.cyclopscore.infobook.InfoSection;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.cyclopscore.infobook.pageelement.AdvancementRewardsAppendix;
import org.cyclops.cyclopscore.infobook.pageelement.SectionAppendix;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.infobook.OnTheDynamicsOfIntegrationBook;
import org.cyclops.integrateddynamics.inventory.container.ContainerOnTheDynamicsOfIntegration;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Gui for the On the Dynamics of Integration book.
 * @author rubensworks
 */
public class ContainerScreenOnTheDynamicsOfIntegration extends ScreenInfoBook<ContainerOnTheDynamicsOfIntegration> {

    // Palette derived from the book texture: deep teal cover, menril blue and parchment.
    public static final int COLOR_INK = ARGB.color(255, 28, 38, 52);
    public static final int COLOR_MUTED = ARGB.color(255, 96, 112, 120);
    public static final int COLOR_ACCENT = ARGB.color(255, 30, 76, 102);
    public static final int COLOR_LINK = ARGB.color(255, 26, 88, 128);
    public static final int COLOR_MENRIL = ARGB.color(255, 143, 194, 223);
    public static final int COLOR_PARCHMENT = ARGB.color(255, 230, 216, 174);

    private static final int TEXTURE_PAGE_WIDTH = 142;
    private static final int TEXTURE_PAGE_HEIGHT = 180;
    private static final int ICON_ROW_TEXT_OFFSET = 20;

    // Legacy formatting colors that are too light to read on parchment.
    private static final Map<Integer, Integer> PARCHMENT_COLORS = ImmutableMap.<Integer, Integer>builder()
            .put(ChatFormatting.BLACK.getColor(), COLOR_INK & 0xFFFFFF)
            .put(ChatFormatting.DARK_BLUE.getColor(), COLOR_ACCENT & 0xFFFFFF)
            .put(ChatFormatting.GREEN.getColor(), 0x2E7D32)
            .put(ChatFormatting.AQUA.getColor(), 0x00798C)
            .put(ChatFormatting.RED.getColor(), 0xB22222)
            .put(ChatFormatting.LIGHT_PURPLE.getColor(), 0x8E24AA)
            .put(ChatFormatting.YELLOW.getColor(), 0xA66A00)
            .put(ChatFormatting.GOLD.getColor(), 0xB85F00)
            .put(ChatFormatting.WHITE.getColor(), COLOR_INK & 0xFFFFFF)
            .put(ChatFormatting.GRAY.getColor(), 0x5F6A70)
            .build();

    public ContainerScreenOnTheDynamicsOfIntegration(ContainerOnTheDynamicsOfIntegration container, Inventory playerInventory, Component title) {
        super(container, playerInventory, title, OnTheDynamicsOfIntegrationBook.getInstance());
    }

    @Override
    public void init() {
        super.init();
        requestVisibleAdvancementProgress();
    }

    // The book grows with the screen, so more text fits on a page.
    @Override
    protected int getPageWidth() {
        return Mth.clamp((this.width - 40) / 2, TEXTURE_PAGE_WIDTH, 200);
    }

    @Override
    protected int getGuiWidth() {
        return getPageWidth() * 2 - 1;
    }

    @Override
    protected int getGuiHeight() {
        return Mth.clamp(this.height - 20, TEXTURE_PAGE_HEIGHT, 240);
    }

    @Override
    protected int getTexturePageWidth() {
        return TEXTURE_PAGE_WIDTH;
    }

    @Override
    protected int getTexturePageHeight() {
        return TEXTURE_PAGE_HEIGHT;
    }

    @Override
    protected int getPageYOffset() {
        return 22;
    }

    @Override
    protected int getFootnoteOffsetX() {
        return 0;
    }

    @Override
    protected int getFootnoteOffsetY() {
        return -10;
    }

    @Override
    protected int getPrevNextOffsetY() {
        return 7;
    }

    @Override
    protected int getPrevNextOffsetX() {
        return 16;
    }

    @Override
    protected int getOffsetXForPageBase(int page) {
        return page == 0 ? 20 : 17;
    }

    @Override
    protected boolean isRenderMenuBackground() {
        return true;
    }

    @Override
    public int getLineHeight() {
        return getFont().lineHeight + 1;
    }

    @Override
    protected int getLinesPerLink(InfoSection infoSection) {
        // The root index is a dense two-level table of contents, deeper indexes get icon rows.
        return infoSection.isRoot() ? 1 : 2;
    }

    @Override
    protected int getLinkYOffset() {
        return 0;
    }

    @Override
    protected int getLinkHeight(HyperLink link) {
        return link.getHeight();
    }

    @Override
    public int getLinkTextOffset(HyperLink link) {
        return isIconRow(link) ? ICON_ROW_TEXT_OFFSET : 0;
    }

    @Override
    public int getLinkTrailingWidth(HyperLink link) {
        if (isIconRow(link)) {
            return getAdvancementProgress(link.getTarget()).map(progress -> 4 + progress[1] * 5).orElse(0);
        }
        return 0;
    }

    @Override
    protected boolean isShowNextSectionCard() {
        return true;
    }

    @Override
    public void drawNextSectionCard(GuiGraphicsExtractor guiGraphics, InfoSection target, int x, int y, int width, int height, boolean hover) {
        if (hover) {
            guiGraphics.fill(x, y, x + width, y + height, ARGB.color(70, COLOR_MENRIL));
        }
        super.drawNextSectionCard(guiGraphics, target, x, y, width, height, hover);
    }

    protected boolean isIconRow(HyperLink link) {
        return link.getHeight() > getLineHeight();
    }

    @Override
    public int getTitleColor() {
        return COLOR_ACCENT;
    }

    @Override
    public int getTextColor() {
        return COLOR_INK;
    }

    @Override
    public FormattedCharSequence remapColors(FormattedCharSequence line) {
        return sink -> line.accept((index, style, codePoint) -> sink.accept(index, remapStyle(style), codePoint));
    }

    public FormattedCharSequence remapColors(String text) {
        return remapColors(Component.literal(text).getVisualOrderText());
    }

    protected Style remapStyle(Style style) {
        TextColor color = style.getColor();
        if (color != null) {
            Integer mapped = PARCHMENT_COLORS.get(color.getValue());
            if (mapped != null) {
                return style.withColor(mapped);
            }
        }
        return style;
    }

    @Override
    public void drawSectionTitle(GuiGraphicsExtractor guiGraphics, InfoSection infoSection, int x, int y, int width) {
        drawScaledCenteredString(guiGraphics, infoSection.getLocalizedTitle(), x, y + 9, width, 1.5f, width, getTitleColor());
        drawHorizontalRule(guiGraphics, x + width / 2, y + 22);
    }

    @Override
    public void drawRunningHeader(GuiGraphicsExtractor guiGraphics, InfoSection infoSection, int x, int y, int width, int page) {
        String header;
        if (page % 2 == 0) {
            List<String> path = Lists.newArrayList();
            for (InfoSection parent = infoSection.getParent(); parent != null && !parent.isRoot(); parent = parent.getParent()) {
                path.add(0, ChatFormatting.stripFormatting(parent.getLocalizedTitle()));
            }
            header = String.join(" » ", path);
        } else {
            header = ChatFormatting.stripFormatting(infoSection.getLocalizedTitle());
        }
        if (header.isEmpty()) {
            return;
        }
        if (getFont().width(header) > width) {
            header = getFont().plainSubstrByWidth(header, width - getFont().width("…")) + "…";
        }
        int textX = page % 2 == 0 ? x : x + width - getFont().width(header);
        guiGraphics.text(getFont(), header, textX, y + 9, COLOR_MUTED, false);
        guiGraphics.fill(x, y + 18, x + width, y + 19, ARGB.color(70, COLOR_ACCENT));
    }

    @Override
    public void drawPageFooter(GuiGraphicsExtractor guiGraphics, InfoSection infoSection, int x, int y, int width, int page) {
        String pageNumber = (page + 1) + " / " + infoSection.getPages();
        guiGraphics.centeredText(getFont(), pageNumber, x + width / 2, y, COLOR_MENRIL);
    }

    @Override
    public void drawLinkButton(GuiGraphicsExtractor guiGraphics, HyperLink link, MutableComponent message, int x, int y, int width, int height, boolean hover) {
        if (hover) {
            guiGraphics.fill(x - 2, y - 1, x + width + 2, y + height - 1, ARGB.color(36, COLOR_ACCENT));
            guiGraphics.fill(x - 2, y - 1, x - 1, y + height - 1, COLOR_ACCENT);
        }
        int color = hover ? COLOR_ACCENT : COLOR_LINK;
        if (isIconRow(link)) {
            ItemStack icon = getLinkIcon(link);
            if (!icon.isEmpty()) {
                guiGraphics.item(icon, x, y + (height - 2 - 16) / 2);
            }
            int textY = y + (height - 2 - 8) / 2;
            guiGraphics.text(getFont(), message, x + ICON_ROW_TEXT_OFFSET, textY, color, false);
            getAdvancementProgress(link.getTarget()).ifPresent(progress ->
                    drawProgressPips(guiGraphics, x + width + 4, textY + 2, progress[0], progress[1]));
        } else {
            boolean category = link.getX() == 0 && link.getTarget().getSubSections() > 0;
            if (category && !hover) {
                // Category headings get a soft menril pill, echoing the appendix banners.
                guiGraphics.fill(x - 2, y - 1, x + width + 2, y + height - 1, ARGB.color(110, COLOR_MENRIL));
            }
            guiGraphics.text(getFont(), message, x, y, category ? COLOR_ACCENT : color, false);
        }
    }

    protected void drawProgressPips(GuiGraphicsExtractor guiGraphics, int x, int y, int done, int total) {
        for (int i = 0; i < total; i++) {
            int px = x + i * 5;
            if (i < done) {
                guiGraphics.fill(px, y, px + 4, y + 4, COLOR_ACCENT);
                guiGraphics.fill(px + 1, y + 1, px + 3, y + 3, COLOR_MENRIL);
            } else {
                guiGraphics.outline(px, y, 4, 4, ARGB.color(170, COLOR_ACCENT));
            }
        }
    }

    protected ItemStack getLinkIcon(HyperLink link) {
        // Index entries are keyed by item translation keys, such as 'block.integrateddynamics.squeezer'.
        String[] parts = link.getTranslationKey().split("\\.", 3);
        if (parts.length == 3 && ("item".equals(parts[0]) || "block".equals(parts[0]))) {
            Identifier id = Identifier.tryBuild(parts[1], parts[2]);
            if (id != null) {
                Optional<ItemStack> stack = BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new);
                if (stack.isPresent()) {
                    return stack.get();
                }
            }
        }
        return link.getTarget().getIcon();
    }

    protected void requestVisibleAdvancementProgress() {
        for (int page = infoBook.getCurrentPage(); page < infoBook.getCurrentPage() + getPages(); page++) {
            for (HyperLink link : infoBook.getCurrentSection().getLinks(page)) {
                for (SectionAppendix<?> appendix : link.getTarget().getAppendixes()) {
                    if (appendix instanceof AdvancementRewardsAppendix rewardsAppendix) {
                        rewardsAppendix.getAdvancementRewards().getAdvancements().forEach(AdvancementHelpers::requestAdvancementUnlockInfo);
                    }
                }
            }
        }
    }

    @Override
    public void drawAppendixFrame(GuiGraphicsExtractor guiGraphics, int x, int y, int width, int height, String title, int bannerX, int bannerWidth, int titleColor) {
        guiGraphics.fill(x, y, x + width, y + height, ARGB.color(22, COLOR_ACCENT));
        guiGraphics.outline(x, y, width, height, ARGB.color(110, COLOR_ACCENT));
        drawAppendixSubBanner(guiGraphics, bannerX, y - 1, bannerWidth, title, titleColor);
    }

    @Override
    public void drawAppendixSubBanner(GuiGraphicsExtractor guiGraphics, int x, int y, int width, String title, int titleColor) {
        drawTextBanner(guiGraphics, x + width / 2, y);
        drawScaledCenteredString(guiGraphics, title, x, y, width, 0.9f, getBannerWidth() - 6, COLOR_ACCENT);
    }

    @Override
    public void drawSlot(GuiGraphicsExtractor guiGraphics, int x, int y, int size) {
        guiGraphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, ARGB.color(34, COLOR_ACCENT));
        guiGraphics.fill(x - 1, y - 1, x + size + 1, y, ARGB.color(90, COLOR_ACCENT));
        guiGraphics.fill(x - 1, y, x, y + size + 1, ARGB.color(90, COLOR_ACCENT));
        guiGraphics.fill(x, y + size, x + size + 1, y + size + 1, ARGB.color(140, 255, 255, 255));
        guiGraphics.fill(x + size, y, x + size + 1, y + size, ARGB.color(140, 255, 255, 255));
    }

    @Override
    public void drawSlotHighlight(GuiGraphicsExtractor guiGraphics, int x, int y, int size) {
        guiGraphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, ARGB.color(90, COLOR_MENRIL));
        guiGraphics.outline(x - 1, y - 1, size + 2, size + 2, COLOR_ACCENT);
    }

    @Override
    public void drawRewardStatus(GuiGraphicsExtractor guiGraphics, int x, int y, boolean taken, boolean available) {
        if (taken) {
            Images.OK.draw(guiGraphics, x + 1, y + 2);
        } else if (!available) {
            // Dim instead of crossing out, so the item and its count stay readable.
            guiGraphics.fill(x, y, x + 16, y + 16, ARGB.color(130, COLOR_PARCHMENT));
        }
    }

    @Override
    public void playPageFlipSound(SoundManager soundHandler) {
        soundHandler.play(SimpleSoundInstance.forUI(RegistryEntries.SOUNDEVENT_EFFECT_PAGE_FLIPSINGLE, 1.0F));
    }

    @Override
    public void playPagesFlipSound(SoundManager soundHandler) {
        soundHandler.play(SimpleSoundInstance.forUI(RegistryEntries.SOUNDEVENT_EFFECT_PAGE_FLIPMULTIPLE, 1.0F));
    }

    @Override
    protected Identifier constructGuiTexture() {
        return Identifier.fromNamespaceAndPath(Reference.MOD_ID,
                Reference.TEXTURE_PATH_GUI + "on_the_dynamics_of_integration_gui.png");
    }
}
