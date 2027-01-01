
package net.nesil.integrations;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.lwjgl.glfw.GLFW;

import java.util.List;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = net.minecraftforge.api.distmarker.Dist.CLIENT
)
public class ReforgeOrbClientHandler {

    // ==================================
    // CURRENCY SELECTION
    // ==================================

    private static int selectedSourceInventoryIndex = -1;
    private static String selectedOrbName = "";
    private static String selectionMessage = "";
    private static boolean selectingCurrency = false;
    private static boolean selectingGreaterResetSkill = false;
    private static int selectedTargetInventoryIndex = -1;
    private static String selectedTargetName = "";

    // ==================================
    // FEEDBACK
    // ==================================

    private static String feedbackTitle = "";
    private static String feedbackMessage = "";
    private static int feedbackColor = 0xFF55DD77;
    private static long feedbackExpiresAt = 0L;

    private static final long FEEDBACK_DURATION_MS = 10_000L;

    // ==================================
    // SERVER FEEDBACK
    // ==================================

    public static void showFeedback(
            String title,
            String message,
            int color
    ) {
        feedbackTitle = title;
        feedbackMessage = message;
        feedbackColor = color;

        feedbackExpiresAt =
                System.currentTimeMillis() + FEEDBACK_DURATION_MS;
    }

    public static boolean isSelectingGreaterResetSkill() {
        return selectingCurrency && selectingGreaterResetSkill;
    }

    public static ItemStack getSelectedResetTargetStack() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || !isValidInventoryIndex(selectedTargetInventoryIndex)) {
            return ItemStack.EMPTY;
        }

        return minecraft.player.getInventory().getItem(
                selectedTargetInventoryIndex
        );
    }

    public static boolean isSelectedResetTarget(ItemStack stack) {
        ItemStack target = getSelectedResetTargetStack();
        return !target.isEmpty()
                && !stack.isEmpty()
                && ItemStack.isSameItemSameTags(target, stack);
    }

    // ==================================
    // MOUSE CLICK
    // ==================================

    @SubscribeEvent
    public static void onMousePressed(
            ScreenEvent.MouseButtonPressed.Pre event
    ) {
        if (!(event.getScreen()
                instanceof AbstractContainerScreen<?> screen)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        Slot hovered = screen.getSlotUnderMouse();
        int button = event.getButton();

        // Right-clicking an orb selects it. Right-clicking the selected orb again cancels.
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            if (hovered == null
                    || !isPlayerInventorySlot(hovered, minecraft)) {
                return;
            }

            ItemStack stack = hovered.getItem();
            if (!isCurrency(stack)) {
                return;
            }

            int inventoryIndex = hovered.getSlotIndex();
            if (!isValidInventoryIndex(inventoryIndex)) {
                return;
            }

            if (selectedSourceInventoryIndex == inventoryIndex) {
                clearSelection();
                event.setCanceled(true);
                return;
            }

            selectedSourceInventoryIndex = inventoryIndex;
            selectedOrbName = stack.getHoverName().getString();
            selectionMessage = "";
            selectingCurrency = true;
            selectingGreaterResetSkill = false;
            selectedTargetInventoryIndex = -1;
            selectedTargetName = "";

            event.setCanceled(true);
            return;
        }

        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT
                || !selectingCurrency
                || selectedSourceInventoryIndex < 0) {
            return;
        }

        // Greater Reset mode: select a skill by clicking its line in the ALT details panel.
        if (selectingGreaterResetSkill) {
            ItemStack target = getSelectedResetTargetStack();
            int skillIndex = ReforgeSkillDetailsTooltip.getSkillIndexAtMouse(
                    event.getMouseX(),
                    event.getMouseY(),
                    target
            );

            if (skillIndex < 0) {
                selectionMessage = "Hold ALT and click a skill name in the item details panel.";
                event.setCanceled(true);
                return;
            }

            ReforgeNetwork.CHANNEL.sendToServer(
                    new ReforgeNetwork.ApplyCurrencyPacket(
                            selectedSourceInventoryIndex,
                            selectedTargetInventoryIndex,
                            skillIndex
                    )
            );

            event.setCanceled(true);
            clearSelection();
            return;
        }

        // The first left-click chooses the item that receives the orb.
        if (hovered == null
                || !isPlayerInventorySlot(hovered, minecraft)) {
            selectionMessage = "Choose a reforgeable item from your inventory.";
            event.setCanceled(true);
            return;
        }

        ItemStack target = hovered.getItem();
        if (target.isEmpty() || !ReforgeTags.isReforgeable(target)) {
            selectionMessage = "This item cannot receive Reforge Currency.";
            event.setCanceled(true);
            return;
        }

        int targetInventoryIndex = hovered.getSlotIndex();
        if (!isValidInventoryIndex(targetInventoryIndex)
                || targetInventoryIndex == selectedSourceInventoryIndex) {
            selectionMessage = "Choose a different inventory slot.";
            event.setCanceled(true);
            return;
        }

        ItemStack selectedOrb = minecraft.player.getInventory().getItem(
                selectedSourceInventoryIndex
        );

        if (selectedOrb.is(ReforgeTags.GREATER_REFORGE_RESET_ORB)) {
            if (ReforgeData.getSelectedSkills(target).isEmpty()) {
                selectionMessage = "This item has no selected Reforge skills.";
                event.setCanceled(true);
                return;
            }

            selectedTargetInventoryIndex = targetInventoryIndex;
            selectedTargetName = target.getHoverName().getString();
            selectingGreaterResetSkill = true;
            selectionMessage = "Hold ALT, then click the skill you want to remove.";
            event.setCanceled(true);
            return;
        }

        ReforgeNetwork.CHANNEL.sendToServer(
                new ReforgeNetwork.ApplyCurrencyPacket(
                        selectedSourceInventoryIndex,
                        targetInventoryIndex
                )
        );

        event.setCanceled(true);
        clearSelection();
    }

    // ==================================
    // PLAYER INVENTORY SLOT
    // ==================================

    private static boolean isPlayerInventorySlot(
            Slot slot,
            Minecraft minecraft
    ) {
        if (minecraft.player == null) {
            return false;
        }

        Slot inventoryReference = new Slot(
                minecraft.player.getInventory(),
                0,
                0,
                0
        );

        return slot.isSameInventory(inventoryReference)
                && isValidInventoryIndex(slot.getSlotIndex());
    }

    // ==================================
    // INVENTORY INDEX VALIDATION
    // ==================================

    private static boolean isValidInventoryIndex(int index) {
        return index >= 0 && index < 36;
    }

    // ==================================
    // CURRENCY CHECK
    // ==================================

    private static boolean isCurrency(ItemStack stack) {
        return !stack.isEmpty()
                && (
                stack.is(ReforgeTags.REFORGE_GUARANTEE_ORB)
                        || stack.is(ReforgeTags.GREATER_UPGRADE_ORB)
                        || stack.is(ReforgeTags.REFORGE_RESET_ORB)
                        || stack.is(ReforgeTags.GREATER_REFORGE_RESET_ORB)
        );
    }

    // ==================================
    // SCREEN RENDER
    // ==================================

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRender(
            ScreenEvent.Render.Post event
    ) {
        GuiGraphics graphics = event.getGuiGraphics();
        int nextY = 8;

        if (selectingCurrency
                && event.getScreen()
                instanceof AbstractContainerScreen<?>) {

            nextY = renderSelectionBanner(graphics, nextY);
        }

        renderFeedback(graphics, nextY + 8);
    }

    // ==================================
    // HUD RENDER
    // ==================================

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHudRender(
            RenderGuiEvent.Post event
    ) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.screen != null) {
            return;
        }

        renderFeedback(event.getGuiGraphics(), 8);
    }

    // ==================================
    // SELECTION BANNER
    // ==================================

    private static int renderSelectionBanner(
            GuiGraphics graphics,
            int y
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int screenWidth = graphics.guiWidth();

        String title = selectingGreaterResetSkill
                ? "GREATER RESET - SELECT A SKILL"
                : "CURRENCY SELECTED";
        String instruction = selectingGreaterResetSkill
                ? "HOLD ALT AND CLICK A SKILL IN THE DETAILS PANEL"
                : "LEFT-CLICK A REFORGEABLE ITEM";
        String displayedName = selectingGreaterResetSkill
                ? selectedOrbName + " -> " + selectedTargetName
                : selectedOrbName;

        String cancel = selectionMessage.isEmpty()
                ? "Right-click the orb again or press ESC to cancel."
                : selectionMessage;

        int panelWidth = Math.min(430, screenWidth - 16);
        int textWidth = panelWidth - 24;

        List<FormattedCharSequence> titleLines =
                font.split(Component.literal(title), textWidth);

        List<FormattedCharSequence> nameLines =
                font.split(Component.literal(displayedName), textWidth);

        List<FormattedCharSequence> instructionLines =
                font.split(Component.literal(instruction), textWidth);

        List<FormattedCharSequence> cancelLines =
                font.split(Component.literal(cancel), textWidth);

        int lineHeight = font.lineHeight + 2;

        int panelHeight =
                10
                        + titleLines.size() * lineHeight
                        + 4
                        + nameLines.size() * lineHeight
                        + 5
                        + instructionLines.size() * lineHeight
                        + 3
                        + cancelLines.size() * lineHeight
                        + 8;

        int panelX = (screenWidth - panelWidth) / 2;

        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0D, 0.0D, 500.0D);

        drawPanelBackground(
                graphics,
                panelX,
                y,
                panelWidth,
                panelHeight,
                0xFFFFC45C
        );

        int textY = y + 7;

        textY = drawCenteredLines(
                graphics, font, titleLines,
                screenWidth / 2, textY, lineHeight, 0xFFFFC45C
        );

        textY += 4;

        textY = drawCenteredLines(
                graphics, font, nameLines,
                screenWidth / 2, textY, lineHeight, 0xFFFFFFFF
        );

        textY += 3;

        textY = drawCenteredLines(
                graphics, font, instructionLines,
                screenWidth / 2, textY, lineHeight, 0xFF55DD77
        );

        textY += 3;

        int cancelColor = selectionMessage.isEmpty()
                ? 0xFFAAAAAA
                : 0xFFFF5555;

        drawCenteredLines(
                graphics, font, cancelLines,
                screenWidth / 2, textY, lineHeight, cancelColor
        );

        graphics.flush();
        graphics.pose().popPose();

        return y + panelHeight;
    }

    // ==================================
    // FEEDBACK RENDER
    // ==================================

    private static void renderFeedback(
            GuiGraphics graphics,
            int startY
    ) {
        if (feedbackTitle.isEmpty()) {
            return;
        }

        if (System.currentTimeMillis() >= feedbackExpiresAt) {
            clearFeedback();
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;

        int screenWidth = graphics.guiWidth();
        int panelWidth = Math.min(440, screenWidth - 16);
        int textWidth = panelWidth - 28;

        List<FormattedCharSequence> titleLines =
                font.split(Component.literal(feedbackTitle), textWidth);

        List<FormattedCharSequence> messageLines =
                font.split(Component.literal(feedbackMessage), textWidth);

        int lineHeight = font.lineHeight + 3;

        int panelHeight =
                12
                        + titleLines.size() * lineHeight
                        + 5
                        + messageLines.size() * lineHeight
                        + 10;

        int panelX = (screenWidth - panelWidth) / 2;
        int panelY = startY;

        int screenHeight = graphics.guiHeight();

        if (panelY + panelHeight > screenHeight - 4) {
            panelY = Math.max(4, screenHeight - panelHeight - 4);
        }

        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0D, 0.0D, 500.0D);

        drawPanelBackground(
                graphics,
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                feedbackColor
        );

        int textY = panelY + 8;

        textY = drawCenteredLines(
                graphics, font, titleLines,
                screenWidth / 2, textY, lineHeight, feedbackColor
        );

        textY += 4;

        drawCenteredLines(
                graphics, font, messageLines,
                screenWidth / 2, textY, lineHeight, 0xFFEAE6F0
        );

        graphics.flush();
        graphics.pose().popPose();
        graphics.flush();
    }

    // ==================================
    // PANEL BACKGROUND
    // ==================================

    private static void drawPanelBackground(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            int accentColor
    ) {
        graphics.fill(
                x - 2, y - 2,
                x + width + 2, y + height + 2,
                0xFF050309
        );

        graphics.fill(
                x, y,
                x + width, y + height,
                0xFF17121F
        );

        graphics.fill(
                x, y,
                x + width, y + 3,
                accentColor
        );

        graphics.fill(
                x, y + height - 2,
                x + width, y + height,
                accentColor
        );
    }

    // ==================================
    // CENTERED TEXT
    // ==================================

    private static int drawCenteredLines(
            GuiGraphics graphics,
            Font font,
            List<FormattedCharSequence> lines,
            int centerX,
            int startY,
            int lineHeight,
            int color
    ) {
        int y = startY;

        for (FormattedCharSequence line : lines) {
            graphics.drawString(
                    font,
                    line,
                    centerX - font.width(line) / 2,
                    y,
                    color,
                    true
            );

            y += lineHeight;
        }

        return y;
    }

    // ==================================
    // SCREEN CLOSED
    // ==================================

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (selectingCurrency) {
            clearSelection();
        }
    }

    // ==================================
    // CLEAR SELECTION
    // ==================================

    private static void clearSelection() {
        selectedSourceInventoryIndex = -1;
        selectedOrbName = "";
        selectionMessage = "";
        selectingCurrency = false;
        selectingGreaterResetSkill = false;
        selectedTargetInventoryIndex = -1;
        selectedTargetName = "";
        ReforgeSkillDetailsTooltip.clearResetSkillSelectionData();
    }

    // ==================================
    // CLEAR FEEDBACK
    // ==================================

    private static void clearFeedback() {
        feedbackTitle = "";
        feedbackMessage = "";
        feedbackExpiresAt = 0L;
    }

    private ReforgeOrbClientHandler() {
    }
}
