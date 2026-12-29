
package net.nesil.integrations;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT
)
public class ReforgeSkillDetailsTooltip {

    private static final int PANEL_WIDTH = 220;
    private static final int PADDING = 9;
    private static final int GAP = 8;

    private static final int BACKGROUND = 0xFF100D18;
    private static final int BORDER = 0xFF050309;
    private static final int ACCENT = 0xFFFFC45C;

    private static final int BAR_BACKGROUND = 0xFF342E40;
    private static final int BAR_FILL = 0xFF55BB77;

    private static final int LINE_SPACING = 2;
    private static final int BAR_HEIGHT = 7;

    private record PendingTooltip(
            ItemStack stack,
            int mainX,
            int mainY,
            int mainWidth,
            int mainHeight
    ) {}

    private enum RowType {
        TEXT,
        SPACER,
        POTENTIAL_BAR
    }

    private record PanelRow(
            FormattedCharSequence text,
            RowType type
    ) {}

    private static PendingTooltip pendingTooltip;

    // ==================================
    // CAPTURE MAIN TOOLTIP
    // ==================================

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void captureTooltip(
            RenderTooltipEvent.Pre event
    ) {

        if (!Screen.hasAltDown()) {
            pendingTooltip = null;
            return;
        }

        ItemStack stack = event.getItemStack();

        if (stack.isEmpty()
                || !ReforgeTags.isReforgeable(stack)
                || ReforgeData.getLevel(stack) <= 0) {

            pendingTooltip = null;
            return;
        }

        Font font = event.getFont();

        int tooltipWidth = event.getComponents()
                .stream()
                .mapToInt(component ->
                        component.getWidth(font)
                )
                .max()
                .orElse(100) + 8;

        int tooltipHeight = event.getComponents()
                .stream()
                .mapToInt(ClientTooltipComponent::getHeight)
                .sum() + 8;

        pendingTooltip = new PendingTooltip(
                stack.copy(),
                event.getX(),
                event.getY(),
                tooltipWidth,
                tooltipHeight
        );
    }

    // ==================================
    // RENDER AFTER SCREEN
    // ==================================

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderAfterScreen(
            ScreenEvent.Render.Post event
    ) {

        PendingTooltip pending = pendingTooltip;

        pendingTooltip = null;

        if (pending == null || !Screen.hasAltDown()) {
            return;
        }

        if (Minecraft.getInstance().screen != event.getScreen()) {
            return;
        }

        ItemStack stack = pending.stack();

        if (stack.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();

        GuiGraphics graphics = event.getGuiGraphics();

        Font font = minecraft.font;

        int screenWidth =
                minecraft.getWindow().getGuiScaledWidth();

        int screenHeight =
                minecraft.getWindow().getGuiScaledHeight();

        // ==================================
        // POTENTIAL
        // ==================================

        int potential =
                ReforgeData.getPotentialPoints(stack);

        int potentialCapacity =
                ReforgeData.getPotentialCapacity(stack);

        // ==================================
        // CONTENT
        // ==================================

        int panelWidth = Math.min(
                PANEL_WIDTH,
                screenWidth - 8
        );

        int contentWidth =
                panelWidth - PADDING * 2;

        List<PanelRow> rows =
                createPanelRows(
                        font,
                        stack,
                        contentWidth
                );

        int desiredHeight =
                calculatePanelHeight(font, rows);

        int panelHeight = Math.min(
                desiredHeight,
                screenHeight - 8
        );

        // ==================================
        // POSITION
        // ==================================

        int[] position = calculatePosition(
                pending,
                panelWidth,
                panelHeight,
                screenWidth,
                screenHeight
        );

        int panelX = position[0];
        int panelY = position[1];

        // ==================================
        // DRAW ABOVE INVENTORY
        // ==================================

        graphics.flush();

        graphics.pose().pushPose();

        graphics.pose().translate(
                0.0D,
                0.0D,
                500.0D
        );

        drawPanel(
                graphics,
                font,
                rows,
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                potential,
                potentialCapacity,
                desiredHeight > panelHeight
        );

        graphics.flush();

        graphics.pose().popPose();

        graphics.flush();
    }

    // ==================================
    // CREATE PANEL CONTENT
    // ==================================

    private static List<PanelRow> createPanelRows(
            Font font,
            ItemStack stack,
            int contentWidth
    ) {

        List<PanelRow> rows = new ArrayList<>();

        addWrapped(
                rows,
                font,
                Component.literal("WEAPON DETAILS")
                        .withStyle(
                                ChatFormatting.GOLD,
                                ChatFormatting.BOLD
                        ),
                contentWidth
        );

        addSpacer(rows);

        // ==================================
        // POTENTIAL POINTS
        // ==================================

        int potential =
                ReforgeData.getPotentialPoints(stack);

        int capacity =
                ReforgeData.getPotentialCapacity(stack);

        String potentialText =
                "Potential Points: "
                        + potential
                        + " / "
                        + capacity;

        addWrapped(
                rows,
                font,
                Component.literal(potentialText)
                        .withStyle(
                                ChatFormatting.GREEN,
                                ChatFormatting.BOLD
                        ),
                contentWidth
        );

        rows.add(
                new PanelRow(
                        null,
                        RowType.POTENTIAL_BAR
                )
        );

        addSpacer(rows);

        // ==================================
        // SKILLS HEADER
        // ==================================

        addWrapped(
                rows,
                font,
                Component.literal("SELECTED SKILLS")
                        .withStyle(
                                ChatFormatting.GOLD,
                                ChatFormatting.BOLD
                        ),
                contentWidth
        );

        addSpacer(rows);

        // ==================================
        // SELECTED SKILLS
        // ==================================

        for (ReforgeData.SelectedSkill skill
                : ReforgeData.getSelectedSkills(stack)) {

            MutableComponent name =
                    Component.literal(skill.name())
                            .withStyle(
                                    skill.rarity().formatting()
                            );

            if (skill.isGreater()) {
                name = name.withStyle(
                        ChatFormatting.BOLD
                );
            }

            MutableComponent rarity =
                    Component.literal(
                            " [" + skill.rarity().name() + "]"
                    ).withStyle(
                            skill.rarity().formatting(),
                            ChatFormatting.BOLD
                    );

            name.append(rarity);

            addWrapped(
                    rows,
                    font,
                    name,
                    contentWidth
            );

            // ----------------------------------
            // DESCRIPTION
            // ----------------------------------

            String description = skill.description();

            if (description != null && !description.isBlank()) {

                String[] paragraphs =
                        description.split("\\R", -1);

                for (String paragraph : paragraphs) {

                    if (paragraph.isBlank()) {
                        addSpacer(rows);
                        continue;
                    }

                    Component descriptionText =
                            Component.literal(paragraph)
                                    .withStyle(
                                            skill.rarity().formatting()
                                    );

                    addWrapped(
                            rows,
                            font,
                            descriptionText,
                            contentWidth
                    );
                }
            }

            addSpacer(rows);
        }

        return rows;
    }

    // ==================================
    // WRAP TEXT
    // ==================================

    private static void addWrapped(
            List<PanelRow> output,
            Font font,
            Component component,
            int width
    ) {

        List<FormattedCharSequence> lines =
                font.split(component, width);

        for (FormattedCharSequence line : lines) {

            output.add(
                    new PanelRow(
                            line,
                            RowType.TEXT
                    )
            );
        }
    }

    private static void addSpacer(List<PanelRow> rows) {

        rows.add(
                new PanelRow(
                        null,
                        RowType.SPACER
                )
        );
    }

    // ==================================
    // CALCULATE HEIGHT
    // ==================================

    private static int calculatePanelHeight(
            Font font,
            List<PanelRow> rows
    ) {

        int height = PADDING * 2 + 5;

        for (PanelRow row : rows) {

            switch (row.type()) {

                case TEXT ->
                        height += font.lineHeight + LINE_SPACING;

                case SPACER ->
                        height += 5;

                case POTENTIAL_BAR ->
                        height += BAR_HEIGHT + 7;
            }
        }

        return height;
    }

    // ==================================
    // POSITION
    // ==================================

    private static int[] calculatePosition(
            PendingTooltip pending,
            int panelWidth,
            int panelHeight,
            int screenWidth,
            int screenHeight
    ) {

        int mainX = pending.mainX();
        int mainY = pending.mainY();

        int leftX =
                mainX - panelWidth - GAP;

        int rightX =
                mainX + pending.mainWidth() + GAP;

        int panelX;
        int panelY = mainY;

        // First choice: LEFT.
        if (leftX >= 4) {

            panelX = leftX;

        } else if (rightX + panelWidth <= screenWidth - 4) {

            panelX = rightX;

        } else {

            panelX = Math.max(
                    4,
                    Math.min(
                            mainX,
                            screenWidth - panelWidth - 4
                    )
            );

            int belowY =
                    mainY + pending.mainHeight() + GAP;

            int aboveY =
                    mainY - panelHeight - GAP;

            if (belowY + panelHeight <= screenHeight - 4) {

                panelY = belowY;

            } else if (aboveY >= 4) {

                panelY = aboveY;

            } else {

                panelY = Math.max(
                        4,
                        Math.min(
                                mainY,
                                screenHeight - panelHeight - 4
                        )
                );
            }
        }

        panelX = Math.max(
                4,
                Math.min(
                        panelX,
                        screenWidth - panelWidth - 4
                )
        );

        panelY = Math.max(
                4,
                Math.min(
                        panelY,
                        screenHeight - panelHeight - 4
                )
        );

        return new int[]{panelX, panelY};
    }

    // ==================================
    // DRAW PANEL
    // ==================================

    private static void drawPanel(
            GuiGraphics graphics,
            Font font,
            List<PanelRow> rows,
            int x,
            int y,
            int width,
            int height,
            int potential,
            int potentialCapacity,
            boolean clipped
    ) {

        int right = x + width;
        int bottom = y + height;

        // Fully opaque background.
        graphics.fill(
                x - 1,
                y - 1,
                right + 1,
                bottom + 1,
                BORDER
        );

        graphics.fill(
                x,
                y,
                right,
                bottom,
                BACKGROUND
        );

        // Top accent.
        graphics.fill(
                x,
                y,
                right,
                y + 3,
                ACCENT
        );

        // ==================================
        // SCISSOR
        // ==================================

        int textX = x + PADDING;
        int textY = y + PADDING;

        int contentBottom = bottom - PADDING;

        graphics.enableScissor(
                x + 2,
                y + 3,
                right - 2,
                contentBottom
        );

        for (PanelRow row : rows) {

            if (row.type() == RowType.SPACER) {

                textY += 5;
                continue;
            }

            if (row.type() == RowType.POTENTIAL_BAR) {

                if (textY + BAR_HEIGHT > contentBottom) {
                    break;
                }

                int barWidth =
                        width - PADDING * 2;

                graphics.fill(
                        textX,
                        textY,
                        textX + barWidth,
                        textY + BAR_HEIGHT,
                        BAR_BACKGROUND
                );

                if (potentialCapacity > 0) {

                    float progress = Math.max(
                            0.0F,
                            Math.min(
                                    1.0F,
                                    potential / (float) potentialCapacity
                            )
                    );

                    int filledWidth = (int) (
                            barWidth * progress
                    );

                    if (filledWidth > 0) {

                        graphics.fill(
                                textX,
                                textY,
                                textX + filledWidth,
                                textY + BAR_HEIGHT,
                                BAR_FILL
                        );
                    }
                }

                textY += BAR_HEIGHT + 7;
                continue;
            }

            if (textY + font.lineHeight > contentBottom) {
                break;
            }

            graphics.drawString(
                    font,
                    row.text(),
                    textX,
                    textY,
                    0xFFFFFFFF,
                    true
            );

            textY += font.lineHeight + LINE_SPACING;
        }

        graphics.disableScissor();

        // ==================================
        // OVERFLOW
        // ==================================

        if (clipped) {

            graphics.fill(
                    x + 1,
                    bottom - 13,
                    right - 1,
                    bottom - 1,
                    BACKGROUND
            );

            graphics.drawString(
                    font,
                    "... more details",
                    x + PADDING,
                    bottom - 11,
                    0xFFAAAAAA,
                    true
            );
        }

        graphics.fill(
                x,
                bottom - 1,
                right,
                bottom,
                0xFF49345F
        );
    }

    private ReforgeSkillDetailsTooltip() {
    }
}
