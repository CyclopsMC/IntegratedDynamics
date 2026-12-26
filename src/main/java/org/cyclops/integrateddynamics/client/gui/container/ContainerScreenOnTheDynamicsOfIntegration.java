package org.cyclops.integrateddynamics.client.gui.container;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.cyclops.cyclopscore.helper.Helpers;
import org.cyclops.cyclopscore.infobook.InfoSection;
import org.cyclops.cyclopscore.infobook.ScreenInfoBook;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.infobook.OnTheDynamicsOfIntegrationBook;
import org.cyclops.integrateddynamics.inventory.container.ContainerOnTheDynamicsOfIntegration;

/**
 * Gui for the On the Dynamics of Integration book.
 * @author rubensworks
 */
public class ContainerScreenOnTheDynamicsOfIntegration extends ScreenInfoBook<ContainerOnTheDynamicsOfIntegration> {

    private static final int TEXTURE_PAGE_WIDTH = 142;
    private static final int TEXTURE_PAGE_HEIGHT = 180;
    private static final int MAX_PAGE_WIDTH = 220;
    private static final int MAX_HEIGHT = 252;
    private static final int BINDING_HEIGHT = 12;
    private static final int MARGIN = 4;
    private static final int FOOTER_HEIGHT = 34;
    private static final int COLOR_SECONDARY = 0xFF625032;

    public ContainerScreenOnTheDynamicsOfIntegration(ContainerOnTheDynamicsOfIntegration container, Inventory playerInventory, Component title) {
        super(container, playerInventory, title, OnTheDynamicsOfIntegrationBook.getInstance());
    }

    @Override
    protected int getGuiWidth() {
        return getPageWidth() * 2 - 1;
    }

    @Override
    protected int getGuiHeight() {
        // The binding in the texture repeats every 12 pixels
        int available = Math.min(MAX_HEIGHT, this.height - 16) - TEXTURE_PAGE_HEIGHT;
        return TEXTURE_PAGE_HEIGHT + Math.max(0, available / BINDING_HEIGHT * BINDING_HEIGHT);
    }

    @Override
    protected int getPageWidth() {
        return Math.clamp(this.width / 2 - MARGIN, TEXTURE_PAGE_WIDTH, MAX_PAGE_WIDTH);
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
    protected int[] getPageTextureInsets() {
        // The parchment between these edges has no stains, and holds whole repetitions of the binding
        return new int[]{76, 34, 92, 28};
    }

    @Override
    protected int getPageYOffset() {
        return 24;
    }

    @Override
    protected int getMaxLines(int lineHeight) {
        return (getGuiHeight() - getPageYOffset() - FOOTER_HEIGHT) / lineHeight;
    }

    @Override
    protected int getLinkOffsetY() {
        return 0;
    }

    @Override
    protected int getFootnoteOffsetX() {
        return -2;
    }

    @Override
    protected int getFootnoteOffsetY() {
        return -31;
    }

    @Override
    protected int getPrevNextOffsetY() {
        return 7;
    }

    @Override
    protected int getPrevNextOffsetX() {
        // Keeps the buttons clear of the buttons that JEI places in the corners of the window
        return -4;
    }

    @Override
    protected int getOffsetXForPageBase(int page) {
        return page == 0 ? 20 : 10;
    }

    @Override
    protected boolean hasBreadcrumbs() {
        return true;
    }

    @Override
    protected int getBreadcrumbOffsetY() {
        return 12;
    }

    @Override
    protected int getSecondaryTextColor() {
        return COLOR_SECONDARY;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        renderBackgroundSuper(guiGraphics, mouseX, mouseY, partialTicks);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
    }

    @Override
    public void drawSectionTitle(GuiGraphics guiGraphics, InfoSection section, int x, int y, int width) {
        drawScaledCenteredString(guiGraphics, section.getLocalizedTitle(), x, y + 8, width, 2f, width, getTitleColor());
        drawHorizontalRule(guiGraphics, x + width / 2, y + 24);
    }

    @Override
    public void drawPageFootnote(GuiGraphics guiGraphics, InfoSection section, int x, int y, int width, int page) {
        String title = ChatFormatting.stripFormatting(section.getLocalizedTitle());
        String pageNumber = " · " + (page + 1) + " / " + section.getPages();
        if (getFont().width(title + pageNumber) > width) {
            title = getFont().plainSubstrByWidth(title, width - getFont().width("…" + pageNumber)) + "…";
        }
        // The title of the book itself is already on its cover.
        String footnote = section.isRoot() ? (page + 1) + " / " + section.getPages() : title + pageNumber;
        guiGraphics.drawString(getFont(), footnote, x + (width - getFont().width(footnote)) / 2, y, COLOR_SECONDARY, false);
    }

    @Override
    public int getTitleColor() {
        return Helpers.RGBToInt(70, 70, 150);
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
    protected ResourceLocation constructGuiTexture() {
        return ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID,
                Reference.TEXTURE_PATH_GUI + "on_the_dynamics_of_integration_gui.png");
    }
}
