package org.cyclops.integrateddynamics.core.client.gui.container;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.cyclops.cyclopscore.client.gui.component.input.WidgetNumberField;
import org.cyclops.cyclopscore.client.gui.container.ContainerScreenExtended;
import org.cyclops.cyclopscore.helper.ValueNotifierHelpers;
import org.cyclops.integrateddynamics.core.blockentity.BatteryAbsorbResult;
import org.cyclops.integrateddynamics.core.inventory.container.ContainerBatteryBase;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/**
 * Base gui for batteries, with a bar of the used capacity, a slot that absorbs battery items with an animation,
 * and fields for the priority and channel of the battery.
 *
 * The gui texture has the sprite of a slot at {@link #SLOT_SPRITE_U}, {@link #SLOT_SPRITE_V},
 * and a tile of the bar at {@link #FILL_TILE_U}, {@link #FILL_TILE_V}.
 *
 * @author rubensworks
 */
public abstract class ContainerScreenBatteryBase<C extends ContainerBatteryBase> extends ContainerScreenExtended<C> {

    protected static final int COLOR_TEXT = 0x404040;
    protected static final int COLOR_ERROR = 0xAA0000;
    protected static final int COLOR_GHOST = 0xA08B8B8B;
    protected static final int COLOR_GAIN = 0x1F8F1F;
    protected static final int COLOR_GLOW = 0x33D6F0;
    protected static final int COLOR_DUST = 0x7FEFFF;
    protected static final int COLOR_FLASH_EDGE = 0xBFF6FF;
    protected static final int COLOR_FILL_TEXT_FILLED = 0x0A3D47;
    protected static final int COLOR_FILL_TEXT_EMPTY = 0xBFF6FF;
    // Fonts draw colors with almost no alpha as opaque
    protected static final float MIN_ALPHA = 0.02F;
    protected static final int FILL_X = 8;
    protected static final int FILL_Y = 19;
    protected static final int FILL_WIDTH = 160;
    protected static final int FILL_HEIGHT = 10;
    protected static final int FILL_TILE_U = 176;
    protected static final int FILL_TILE_V = 40;
    protected static final int FILL_TILE_WIDTH = 16;
    // The top row of the bar is a highlight, so the text is centered on the rows below it
    protected static final int FILL_TEXT_OFFSET_Y = 2;
    protected static final int QUANTITY_Y = 34;
    protected static final int FIELD_X = 58;
    protected static final int FIELD_WIDTH = 74;
    protected static final int SLOT_SPRITE_U = 176;
    protected static final int SLOT_SPRITE_V = 0;

    private final AbsorbAnimation absorbAnimation = new AbsorbAnimation();
    private final AbsorbDust absorbDust;
    private WidgetNumberField numberFieldPriority = null;
    private WidgetNumberField numberFieldChannel = null;

    public ContainerScreenBatteryBase(C container, Inventory inventory, Component title) {
        super(container, inventory, title);
        Slot slot = container.getAbsorbSlot();
        this.absorbDust = new AbsorbDust(slot.x, slot.y, FILL_X, FILL_Y, FILL_WIDTH, FILL_HEIGHT);
    }

    protected abstract int getFieldPriorityY();

    protected abstract int getFieldChannelY();

    /**
     * @param quantity A quantity of the contents of the battery.
     * @return The quantity with its unit.
     */
    protected abstract Component formatQuantity(long quantity);

    @Override
    public void init() {
        super.init();
        numberFieldPriority = createNumberField(getFieldPriorityY(), "gui.integrateddynamics.battery.priority");
        numberFieldChannel = createNumberField(getFieldChannelY(), "gui.integrateddynamics.battery.channel");
        refreshValues();
    }

    protected WidgetNumberField createNumberField(int y, String translationKey) {
        WidgetNumberField field = new WidgetNumberField(font, leftPos + FIELD_X, topPos + y, FIELD_WIDTH, 14, true, Component.translatable(translationKey), true);
        field.setTooltip(Tooltip.create(Component.translatable(translationKey + ".info")));
        field.setPositiveOnly(false);
        field.setMaxLength(15);
        field.setVisible(true);
        field.setTextColor(16777215);
        field.setCanLoseFocus(true);
        return addRenderableWidget(field);
    }

    protected void onSave() {
        try {
            ValueNotifierHelpers.setValue(getMenu(), getMenu().getPriorityValueId(), numberFieldPriority.getInt());
            ValueNotifierHelpers.setValue(getMenu(), getMenu().getChannelValueId(), numberFieldChannel.getInt());
        } catch (NumberFormatException e) {
        }
    }

    @Override
    public void onClose() {
        // Like part settings, changes are saved when the gui is closed
        onSave();
        super.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (numberFieldPriority.keyPressed(keyCode, scanCode, modifiers) || numberFieldChannel.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        // Keys such as the inventory key would close this gui without saving while typing
        return true;
    }

    @Override
    public boolean charTyped(char typedChar, int keyCode) {
        return numberFieldPriority.charTyped(typedChar, keyCode) || numberFieldChannel.charTyped(typedChar, keyCode)
                || super.charTyped(typedChar, keyCode);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        absorbAnimation.update(getMenu().getCapacity(), getMenu().getUsed(), Util.getMillis());
    }

    protected boolean isInfinite() {
        return getMenu().isCreative();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(guiGraphics, partialTicks, mouseX, mouseY);
        double fill = AbsorbAnimation.getFill(getMenu().getUsed(), getMenu().getCapacity());
        fill = absorbAnimation.getShownFill(fill, absorbAnimation.getProgress(Util.getMillis()));
        int fillWidth = (int) Math.ceil(FILL_WIDTH * fill);
        for (int dx = 0; dx < fillWidth; dx += FILL_TILE_WIDTH) {
            guiGraphics.blit(getGuiTexture(), leftPos + FILL_X + dx, topPos + FILL_Y, FILL_TILE_U, FILL_TILE_V, Math.min(FILL_TILE_WIDTH, fillWidth - dx), FILL_HEIGHT);
        }
        if (!isInfinite()) {
            renderFillText(guiGraphics, FillPercentage.format(fill), fillWidth);
        }

        Slot slot = getMenu().getAbsorbSlot();
        if (slot.isActive()) {
            renderSlotFrame(guiGraphics, slot);
            float progress = absorbAnimation.getProgress(Util.getMillis());
            boolean dissolving = progress >= 0 && progress < AbsorbDust.END;
            if (!slot.hasItem() && !dissolving) {
                // A faded battery shows what the slot is for
                guiGraphics.renderFakeItem(new ItemStack(getMenu().getBlock()), leftPos + slot.x, topPos + slot.y);
                guiGraphics.fill(RenderType.guiGhostRecipeOverlay(), leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, COLOR_GHOST);
            }
        }
    }

    /**
     * Draw the fill percentage on the bar, in a dark color on the filled part and a light color on the empty part.
     * @param guiGraphics The gui graphics.
     * @param text The fill percentage.
     * @param fillWidth The width of the filled part of the bar.
     */
    protected void renderFillText(GuiGraphics guiGraphics, String text, int fillWidth) {
        int x = leftPos + FILL_X + (FILL_WIDTH - font.width(text)) / 2;
        int y = topPos + FILL_Y + FILL_TEXT_OFFSET_Y;
        int left = leftPos + FILL_X;
        int edge = left + fillWidth;
        int top = topPos + FILL_Y;
        int bottom = top + FILL_HEIGHT;
        if (fillWidth > 0) {
            guiGraphics.enableScissor(left, top, edge, bottom);
            guiGraphics.drawString(font, text, x, y, COLOR_FILL_TEXT_FILLED, false);
            guiGraphics.disableScissor();
        }
        if (fillWidth < FILL_WIDTH) {
            guiGraphics.enableScissor(edge, top, left + FILL_WIDTH, bottom);
            guiGraphics.drawString(font, text, x, y, COLOR_FILL_TEXT_EMPTY, false);
            guiGraphics.disableScissor();
        }
    }

    protected void renderSlotFrame(GuiGraphics guiGraphics, Slot slot) {
        guiGraphics.blit(getGuiTexture(), leftPos + slot.x - 1, topPos + slot.y - 1, SLOT_SPRITE_U, SLOT_SPRITE_V, 18, 18);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Component slotInfo = getEmptySlotInfo();
        if (slotInfo != null && getMenu().getCarried().isEmpty()) {
            guiGraphics.renderTooltip(font, font.split(slotInfo, 200), mouseX, mouseY);
            return;
        }
        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    // Empty slots explain what they are for
    @Nullable
    protected Component getEmptySlotInfo() {
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot == getMenu().getAbsorbSlot()) {
            return Component.translatable("gui.integrateddynamics.battery.absorb.info");
        }
        return null;
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, 8, 6, COLOR_TEXT, false);
        guiGraphics.drawString(font, getQuantityText(), 8, QUANTITY_Y, COLOR_TEXT, false);

        Slot slot = getMenu().getAbsorbSlot();
        if (slot.isActive()) {
            BatteryAbsorbResult result = getMenu().getAbsorbResult();
            if (result != null && slot.hasItem()) {
                guiGraphics.drawString(font, Component.translatable(result.getTranslationKey()), 8, slot.y + 4, COLOR_ERROR, false);
            } else {
                // After absorbing, the gain is shown in place of the label
                float progress = absorbAnimation.getProgress(Util.getMillis());
                float gainAlpha = AbsorbAnimation.getGainAlpha(progress);
                if (gainAlpha > MIN_ALPHA) {
                    guiGraphics.drawString(font, getGainText(), 8, slot.y + 4, argb(COLOR_GAIN, gainAlpha), false);
                }
                float labelAlpha = AbsorbAnimation.getLabelAlpha(progress);
                if (labelAlpha > MIN_ALPHA) {
                    guiGraphics.drawString(font, Component.translatable("gui.integrateddynamics.battery.absorb"), 8, slot.y + 4, argb(COLOR_TEXT, labelAlpha), false);
                }
            }
        }

        guiGraphics.drawString(font, Component.translatable("gui.integrateddynamics.battery.priority"), 8, getFieldPriorityY() + 3, COLOR_TEXT, false);
        guiGraphics.drawString(font, Component.translatable("gui.integrateddynamics.battery.channel"), 8, getFieldChannelY() + 3, COLOR_TEXT, false);
        guiGraphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, COLOR_TEXT, false);

        float progress = absorbAnimation.getProgress(Util.getMillis());
        if (progress >= 0 && progress < AbsorbDust.END + AbsorbDust.FLASH_DURATION) {
            renderDust(guiGraphics, progress);
        }
        float barProgress = AbsorbAnimation.getBarProgress(progress);
        if (barProgress >= 0) {
            renderBarAbsorbing(guiGraphics, barProgress);
        }
    }

    // The absorbed battery dissolves into bits that fly into the bar
    protected void renderDust(GuiGraphics guiGraphics, float progress) {
        ItemStack itemStack = new ItemStack(getMenu().getBlock());
        int shake = AbsorbDust.getShake(progress);
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            float flight = AbsorbDust.getFlight(bit, progress);
            if (flight <= 0) {
                renderBit(guiGraphics, itemStack, bit, absorbDust.getX(bit, 0) + shake, absorbDust.getY(bit, 0), 1, 0);
            } else if (flight < 1) {
                float scale = AbsorbDust.getScale(flight);
                for (int step = AbsorbDust.TRAIL_LENGTH; step >= 1; step--) {
                    float trailFlight = flight - step * AbsorbDust.TRAIL_STEP;
                    if (trailFlight > 0) {
                        float offset = AbsorbDust.BIT_SIZE * scale / 2 - 0.5F;
                        int x = Math.round(absorbDust.getX(bit, trailFlight) + offset);
                        int y = Math.round(absorbDust.getY(bit, trailFlight) + offset);
                        fillAt(guiGraphics, 250, x, y, x + 1, y + 1, argb(COLOR_GLOW, 0.7F * (1 - step / (AbsorbDust.TRAIL_LENGTH + 1F))));
                    }
                }
                renderBit(guiGraphics, itemStack, bit, absorbDust.getX(bit, flight), absorbDust.getY(bit, flight), scale, AbsorbDust.getTint(flight));
            } else {
                float flash = AbsorbDust.getFlash(bit, progress);
                if (flash > MIN_ALPHA) {
                    int x = Math.round(absorbDust.getX(bit, 1));
                    fillAt(guiGraphics, 300, x, FILL_Y, x + 1, FILL_Y + FILL_HEIGHT, argb(0xFFFFFF, 0.95F * flash));
                    fillAt(guiGraphics, 300, x - 1, FILL_Y, x, FILL_Y + FILL_HEIGHT, argb(COLOR_FLASH_EDGE, 0.5F * flash));
                    fillAt(guiGraphics, 300, x + 1, FILL_Y, x + 2, FILL_Y + FILL_HEIGHT, argb(COLOR_FLASH_EDGE, 0.5F * flash));
                }
            }
        }
    }

    protected void renderBit(GuiGraphics guiGraphics, ItemStack itemStack, int bit, float x, float y, float scale, float tint) {
        int x0 = Math.round(x);
        int y0 = Math.round(y);
        int size = Math.max(1, Math.round(AbsorbDust.BIT_SIZE * scale));
        // The scissor shows only this bit of the item, and is not moved by the pose
        guiGraphics.enableScissor(leftPos + x0, topPos + y0, leftPos + x0 + size, topPos + y0 + size);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x0, y0, 100);
        guiGraphics.pose().scale(scale, scale, scale);
        guiGraphics.renderItem(itemStack, -AbsorbDust.getU(bit), -AbsorbDust.getV(bit));
        guiGraphics.pose().popPose();
        guiGraphics.disableScissor();
        if (tint > MIN_ALPHA) {
            fillAt(guiGraphics, 400, x0, y0, x0 + size, y0 + size, argb(COLOR_DUST, tint));
        }
    }

    protected static void fillAt(GuiGraphics guiGraphics, int z, int x0, int y0, int x1, int y1, int color) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0, 0, z);
        guiGraphics.fill(x0, y0, x1, y1, color);
        guiGraphics.pose().popPose();
    }

    // The bar glows while a light band sweeps over it
    protected void renderBarAbsorbing(GuiGraphics guiGraphics, float progress) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0, 0, 300);
        float[] ringAlphas = {0.8F, 0.45F, 0.2F};
        for (int i = 0; i < ringAlphas.length; i++) {
            int offset = i + 2;
            outline(guiGraphics, FILL_X - offset, FILL_Y - offset, FILL_X + FILL_WIDTH + offset, FILL_Y + FILL_HEIGHT + offset,
                    argb(COLOR_GLOW, (1 - progress) * ringAlphas[i]));
        }
        int center = -12 + (int) ((FILL_WIDTH + 24) * AbsorbAnimation.easeOut(progress));
        for (int dx = -10; dx <= 10; dx++) {
            int x = center + dx;
            if (x >= 0 && x < FILL_WIDTH) {
                guiGraphics.fill(FILL_X + x, FILL_Y, FILL_X + x + 1, FILL_Y + FILL_HEIGHT, argb(0xFFFFFF, 0.75F * (1 - Math.abs(dx) / 10F)));
            }
        }
        guiGraphics.pose().popPose();
    }

    protected static void outline(GuiGraphics guiGraphics, int x0, int y0, int x1, int y1, int color) {
        guiGraphics.fill(x0, y0, x1, y0 + 1, color);
        guiGraphics.fill(x0, y1 - 1, x1, y1, color);
        guiGraphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, color);
        guiGraphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, color);
    }

    protected static int argb(int rgb, float alpha) {
        return ((int) (Mth.clamp(alpha, 0, 1) * 255) << 24) | rgb;
    }

    protected Component getGainText() {
        Component capacity = Component.literal("+").append(formatQuantity(absorbAnimation.getGainedCapacity()));
        if (absorbAnimation.getGainedUsed() <= 0) {
            return capacity;
        }
        Component used = Component.literal("+").append(formatQuantity(absorbAnimation.getGainedUsed()));
        return Component.translatable("gui.integrateddynamics.battery.used", used, capacity);
    }

    protected Component getQuantityText() {
        if (isInfinite()) {
            return Component.translatable("gui.integrateddynamics.battery.infinite");
        }
        return Component.translatable("gui.integrateddynamics.battery.used",
                formatQuantity(getMenu().getUsed()), formatQuantity(getMenu().getCapacity()));
    }

    @Override
    public void onUpdate(int valueId, CompoundTag value) {
        if (numberFieldPriority == null) {
            return;
        }
        if (valueId == getMenu().getPriorityValueId()) {
            numberFieldPriority.setValue(Integer.toString(getMenu().getPriority()));
        }
        if (valueId == getMenu().getChannelValueId()) {
            numberFieldChannel.setValue(Integer.toString(getMenu().getChannel()));
        }
    }

}
