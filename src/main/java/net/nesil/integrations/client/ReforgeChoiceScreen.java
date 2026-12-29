
package net.nesil.integrations.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import net.nesil.integrations.ReforgeNetwork;
import net.nesil.integrations.ReforgeSkillRegistry;
import net.nesil.integrations.ReforgeTags;

import java.util.List;

public class ReforgeChoiceScreen extends Screen {

    private final int inventorySlot;
    private final int milestone;
    private final ReforgeTags.ItemCategory category;
    private final List<String> offers;

    private static final int CARD_WIDTH = 160;
    private static final int MIN_CARD_HEIGHT = 155;
    private static final int GAP = 12;

    private static final int BUTTON_HEIGHT = 24;
    private static final int GOLD_COLOR = 0xFFFFC45C;

    public ReforgeChoiceScreen(
            int inventorySlot,
            int milestone,
            ReforgeTags.ItemCategory category,
            List<String> offers
    ) {

        super(Component.literal("Item Reforging"));

        this.inventorySlot = inventorySlot;
        this.milestone = milestone;
        this.category = category == null
                ? ReforgeTags.ItemCategory.WEAPON : category;
        this.offers = List.copyOf(offers);
    }

    // ==================================
    // SKILL POOL
    // ==================================

    private ReforgeTags.ReforgeType getSkillPool() {

        ReforgeTags.ReforgeType pool =
                ReforgeTags.getSkillPool(milestone);

        return pool != null
                ? pool
                : ReforgeTags.ReforgeType.NORMAL;
    }

    private boolean isGreater() {

        return getSkillPool()
                == ReforgeTags.ReforgeType.GREATER;
    }

    // ==================================
    // GET SKILL
    // ==================================

    private ReforgeSkillRegistry.SkillVariant getSkill(
            String token
    ) {

        ReforgeSkillRegistry.SkillOffer offer =
                ReforgeSkillRegistry.SkillOffer.fromToken(token);

        if (offer == null) {
            return null;
        }

        return ReforgeSkillRegistry.getVariant(
                offer.id(),
                offer.rarity(),
                category,
                getSkillPool()
        );
    }

    // ==================================
    // DYNAMIC CARD HEIGHT
    // ==================================

    private int getCardHeight() {

        int maximumContentHeight = 0;

        int textWidth = CARD_WIDTH - 24;

        for (String token : offers) {

            ReforgeSkillRegistry.SkillVariant skill =
                    getSkill(token);

            if (skill == null) {
                continue;
            }

            Component description =
                    Component.literal(skill.description());

            List<FormattedCharSequence> lines =
                    this.font.split(description, textWidth);

            int contentHeight =
                    Math.max(1, lines.size())
                            * this.font.lineHeight;

            maximumContentHeight = Math.max(
                    maximumContentHeight,
                    contentHeight
            );
        }

        int requiredHeight =
                68 + maximumContentHeight + 50;

        return Math.max(
                MIN_CARD_HEIGHT,
                requiredHeight
        );
    }

    private int getCardTop() {

        return this.height / 2
                - getCardHeight() / 2
                + 18;
    }

    // ==================================
    // INITIALIZE
    // ==================================

    @Override
    protected void init() {

        if (offers.isEmpty()) {
            return;
        }

        int count = offers.size();

        int totalWidth =
                CARD_WIDTH * count
                        + GAP * Math.max(0, count - 1);

        int startX = (this.width - totalWidth) / 2;

        int top = getCardTop();

        int cardHeight = getCardHeight();

        for (int i = 0; i < count; i++) {

            final int choiceIndex = i;

            int x = startX
                    + i * (CARD_WIDTH + GAP);

            Button button = Button.builder(
                    Component.literal("CHOOSE"),
                    click -> chooseSkill(choiceIndex)
            ).bounds(
                    x + 12,
                    top + cardHeight - 36,
                    CARD_WIDTH - 24,
                    BUTTON_HEIGHT
            ).build();

            addRenderableWidget(button);
        }
    }

    // ==================================
    // CHOOSE SKILL
    // ==================================

    private void chooseSkill(int index) {

        if (index < 0 || index >= offers.size()) {
            return;
        }

        String offerToken = offers.get(index);

        ReforgeNetwork.CHANNEL.sendToServer(
                new ReforgeNetwork.ChooseSkillPacket(
                        inventorySlot,
                        milestone,
                        offerToken
                )
        );

        Minecraft.getInstance().setScreen(null);
    }

    // ==================================
    // RENDER
    // ==================================

    @Override
    public void render(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        renderBackground(guiGraphics);

        boolean greater = isGreater();

        int cardHeight = getCardHeight();

        int top = getCardTop();

        int totalWidth =
                CARD_WIDTH * offers.size()
                        + GAP * Math.max(0, offers.size() - 1);

        int startX = (this.width - totalWidth) / 2;

        // ==================================
        // TITLE
        // ==================================

        MutableComponent title =
                Component.literal("WEAPON AWAKENING")
                        .withStyle(ChatFormatting.GOLD);

        guiGraphics.drawCenteredString(
                this.font,
                title,
                this.width / 2,
                top - 48,
                0xFFFFFFFF
        );

        // ==================================
        // SUBTITLE
        // ==================================

        MutableComponent subtitle = Component.literal(
                "REFORGE +" + milestone + " - CHOOSE ONE SKILL"
        );

        if (greater) {
            subtitle = subtitle.withStyle(
                    ChatFormatting.BOLD
            );
        }

        guiGraphics.drawCenteredString(
                this.font,
                subtitle,
                this.width / 2,
                top - 30,
                0xFFFFFFFF
        );

        // ==================================
        // SKILL CARDS
        // ==================================

        for (int i = 0; i < offers.size(); i++) {

            int x = startX
                    + i * (CARD_WIDTH + GAP);

            String token = offers.get(i);

            ReforgeSkillRegistry.SkillOffer offer =
                    ReforgeSkillRegistry.SkillOffer.fromToken(token);

            if (offer == null) {
                continue;
            }

            ReforgeSkillRegistry.SkillVariant skill =
                    getSkill(token);

            if (skill == null) {
                continue;
            }

            // ----------------------------------
            // BACKGROUND
            // ----------------------------------

            guiGraphics.fill(
                    x,
                    top,
                    x + CARD_WIDTH,
                    top + cardHeight,
                    0xEE181622
            );

            // ----------------------------------
            // BORDER
            // ----------------------------------

            guiGraphics.fill(
                    x,
                    top,
                    x + CARD_WIDTH,
                    top + 3,
                    GOLD_COLOR
            );

            // ----------------------------------
            // SKILL NAME
            // ----------------------------------

            MutableComponent skillTitle =
                    Component.literal(skill.name())
                            .withStyle(
                                    offer.rarity().formatting()
                            );

            if (greater) {
                skillTitle = skillTitle.withStyle(
                        ChatFormatting.BOLD
                );
            }

            guiGraphics.drawCenteredString(
                    this.font,
                    skillTitle,
                    x + CARD_WIDTH / 2,
                    top + 17,
                    0xFFFFFFFF
            );

            // ----------------------------------
            // RARITY LABEL
            // ----------------------------------

            MutableComponent rarityLabel =
                    Component.literal(
                            offer.rarity().name()
                    ).withStyle(
                            offer.rarity().formatting(),
                            ChatFormatting.BOLD
                    );

            guiGraphics.drawCenteredString(
                    this.font,
                    rarityLabel,
                    x + CARD_WIDTH / 2,
                    top + 42,
                    0xFFFFFFFF
            );

            // ----------------------------------
            // DESCRIPTION
            // ----------------------------------

            Component description =
                    Component.literal(
                            skill.description()
                    ).withStyle(
                            offer.rarity().formatting()
                    );

            guiGraphics.drawWordWrap(
                    this.font,
                    description,
                    x + 12,
                    top + 68,
                    CARD_WIDTH - 24,
                    0xFFFFFFFF
            );
        }

        // ==================================
        // BUTTONS
        // ==================================

        super.render(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick
        );
    }

    // ==================================
    // SCREEN SETTINGS
    // ==================================

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
