package org.cyclops.integrateddynamics.core.client.gui.container;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.cyclops.cyclopscore.client.gui.component.input.WidgetNumberField;
import org.cyclops.cyclopscore.client.gui.container.ContainerScreenExtended;
import org.cyclops.cyclopscore.helper.ValueNotifierHelpers;
import org.cyclops.integrateddynamics.core.blockentity.BatteryAbsorbResult;
import org.cyclops.integrateddynamics.core.inventory.container.ContainerBatteryBase;

import javax.annotation.Nullable;
import java.util.List;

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

    protected static final int COLOR_TEXT = 0xFF404040;
    protected static final int COLOR_ERROR = 0xFFAA0000;
    protected static final int COLOR_GHOST = 0xA08B8B8B;
    protected static final int COLOR_GAIN = 0x1F8F1F;
    protected static final int COLOR_GLOW = 0x33D6F0;
    protected static final int COLOR_DUST = 0x7FEFFF;
    protected static final int COLOR_FLASH_EDGE = 0xBFF6FF;
    protected static final int COLOR_FILL_TEXT = 0xFFFFFFFF;
    protected static final float MIN_ALPHA = 0.02F;
    protected static final int FILL_X = 8;
    protected static final int FILL_Y = 19;
    protected static final int FILL_WIDTH = 160;
    protected static final int FILL_HEIGHT = 10;
    protected static final int FILL_TILE_U = 176;
    protected static final int FILL_TILE_V = 40;
    protected static final int FILL_TILE_WIDTH = 16;
    // Centers the text and its shadow, 8 px high together, on the bar
    protected static final int FILL_TEXT_OFFSET_Y = (FILL_HEIGHT - 8) / 2;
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
        field.setTextColor(ARGB.opaque(16777215));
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
    public boolean keyPressed(KeyEvent evt) {
        if (evt.key() == InputConstants.KEY_ESCAPE) {
            return super.keyPressed(evt);
        }
        if (numberFieldPriority.keyPressed(evt) || numberFieldChannel.keyPressed(evt)) {
            return true;
        }
        // Keys such as the inventory key would close this gui without saving while typing
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent evt) {
        return numberFieldPriority.charTyped(evt) || numberFieldChannel.charTyped(evt)
                || super.charTyped(evt);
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
    public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        super.extractBackground(guiGraphics);
        double fill = AbsorbAnimation.getFill(getMenu().getUsed(), getMenu().getCapacity());
        fill = absorbAnimation.getShownFill(fill, absorbAnimation.getProgress(Util.getMillis()));
        int fillWidth = (int) Math.ceil(FILL_WIDTH * fill);
        for (int dx = 0; dx < fillWidth; dx += FILL_TILE_WIDTH) {
            guiGraphics.blit(GuiPipeline.TEXTURED, getGuiTexture(), leftPos + FILL_X + dx, topPos + FILL_Y, FILL_TILE_U, FILL_TILE_V, Math.min(FILL_TILE_WIDTH, fillWidth - dx), FILL_HEIGHT, 256, 256);
        }
        if (!isInfinite()) {
            renderFillText(guiGraphics, FillPercentage.format(fill));
        }

        Slot slot = getMenu().getAbsorbSlot();
        if (slot.isActive()) {
            renderSlotFrame(guiGraphics, slot);
            float progress = absorbAnimation.getProgress(Util.getMillis());
            boolean dissolving = progress >= 0 && progress < AbsorbDust.END;
            if (!slot.hasItem() && !dissolving) {
                // A faded battery shows what the slot is for
                guiGraphics.fakeItem(new ItemStack(getMenu().getBlock()), leftPos + slot.x, topPos + slot.y);
                guiGraphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, COLOR_GHOST);
            }
        }
    }

    /**
     * Draw the fill percentage centered on the bar, in white with a shadow.
     * @param guiGraphics The gui graphics.
     * @param text The fill percentage.
     */
    protected void renderFillText(GuiGraphicsExtractor guiGraphics, String text) {
        int x = leftPos + FILL_X + (FILL_WIDTH - font.width(text)) / 2;
        guiGraphics.text(font, text, x, topPos + FILL_Y + FILL_TEXT_OFFSET_Y, COLOR_FILL_TEXT, true);
    }

    protected void renderSlotFrame(GuiGraphicsExtractor guiGraphics, Slot slot) {
        guiGraphics.blit(GuiPipeline.TEXTURED, getGuiTexture(), leftPos + slot.x - 1, topPos + slot.y - 1, SLOT_SPRITE_U, SLOT_SPRITE_V, 18, 18, 256, 256);
    }

    @Override
    protected void updateSlotWidgets() {
        SlotWidget.TooltipProvider tooltipProvider = SlotWidget.defaultTooltipWithCustomEmpty(minecraft, this::getEmptySlotTooltip);
        List<SlotWidget> widgets = Lists.newArrayList();
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, tooltipProvider));
        }
        setSlotWidgets(widgets);
    }

    @Nullable
    protected Tooltip getEmptySlotTooltip(Slot slot) {
        Component slotInfo = getEmptySlotInfo(slot);
        return slotInfo != null && getMenu().getCarried().isEmpty() ? Tooltip.create(slotInfo) : null;
    }

    // Empty slots explain what they are for
    @Nullable
    protected Component getEmptySlotInfo(Slot slot) {
        if (slot == getMenu().getAbsorbSlot()) {
            return Component.translatable("gui.integrateddynamics.battery.absorb.info");
        }
        return null;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics) {
        guiGraphics.text(font, title, 8, 6, COLOR_TEXT, false);
        guiGraphics.text(font, getQuantityText(), 8, QUANTITY_Y, COLOR_TEXT, false);

        Slot slot = getMenu().getAbsorbSlot();
        if (slot.isActive()) {
            BatteryAbsorbResult result = getMenu().getAbsorbResult();
            if (result != null && slot.hasItem()) {
                guiGraphics.text(font, Component.translatable(result.getTranslationKey()), 8, slot.y + 4, COLOR_ERROR, false);
            } else {
                // After absorbing, the gain is shown in place of the label
                float progress = absorbAnimation.getProgress(Util.getMillis());
                float gainAlpha = AbsorbAnimation.getGainAlpha(progress);
                if (gainAlpha > MIN_ALPHA) {
                    guiGraphics.text(font, getGainText(), 8, slot.y + 4, argb(COLOR_GAIN, gainAlpha), false);
                }
                float labelAlpha = AbsorbAnimation.getLabelAlpha(progress);
                if (labelAlpha > MIN_ALPHA) {
                    guiGraphics.text(font, Component.translatable("gui.integrateddynamics.battery.absorb"), 8, slot.y + 4, argb(COLOR_TEXT, labelAlpha), false);
                }
            }
        }

        guiGraphics.text(font, Component.translatable("gui.integrateddynamics.battery.priority"), 8, getFieldPriorityY() + 3, COLOR_TEXT, false);
        guiGraphics.text(font, Component.translatable("gui.integrateddynamics.battery.channel"), 8, getFieldChannelY() + 3, COLOR_TEXT, false);
        guiGraphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, COLOR_TEXT, false);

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
    protected void renderDust(GuiGraphicsExtractor guiGraphics, float progress) {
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
                        guiGraphics.fill(x, y, x + 1, y + 1, argb(COLOR_GLOW, 0.7F * (1 - step / (AbsorbDust.TRAIL_LENGTH + 1F))));
                    }
                }
                renderBit(guiGraphics, itemStack, bit, absorbDust.getX(bit, flight), absorbDust.getY(bit, flight), scale, AbsorbDust.getTint(flight));
            } else {
                float flash = AbsorbDust.getFlash(bit, progress);
                if (flash > MIN_ALPHA) {
                    int x = Math.round(absorbDust.getX(bit, 1));
                    guiGraphics.fill(x, FILL_Y, x + 1, FILL_Y + FILL_HEIGHT, argb(0xFFFFFF, 0.95F * flash));
                    guiGraphics.fill(x - 1, FILL_Y, x, FILL_Y + FILL_HEIGHT, argb(COLOR_FLASH_EDGE, 0.5F * flash));
                    guiGraphics.fill(x + 1, FILL_Y, x + 2, FILL_Y + FILL_HEIGHT, argb(COLOR_FLASH_EDGE, 0.5F * flash));
                }
            }
        }
    }

    protected void renderBit(GuiGraphicsExtractor guiGraphics, ItemStack itemStack, int bit, float x, float y, float scale, float tint) {
        int x0 = Math.round(x);
        int y0 = Math.round(y);
        int size = Math.max(1, Math.round(AbsorbDust.BIT_SIZE * scale));
        // The scissor shows only this bit of the item
        guiGraphics.enableScissor(x0, y0, x0 + size, y0 + size);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x0, y0);
        guiGraphics.pose().scale(scale, scale);
        guiGraphics.item(itemStack, -AbsorbDust.getU(bit), -AbsorbDust.getV(bit));
        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();
        if (tint > MIN_ALPHA) {
            guiGraphics.fill(x0, y0, x0 + size, y0 + size, argb(COLOR_DUST, tint));
        }
    }

    // The bar glows while a light band sweeps over it
    protected void renderBarAbsorbing(GuiGraphicsExtractor guiGraphics, float progress) {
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
    }

    protected static void outline(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1, int color) {
        guiGraphics.fill(x0, y0, x1, y0 + 1, color);
        guiGraphics.fill(x0, y1 - 1, x1, y1, color);
        guiGraphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, color);
        guiGraphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, color);
    }

    protected static int argb(int rgb, float alpha) {
        return ((int) (Math.clamp(alpha, 0F, 1F) * 255) << 24) | rgb;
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
