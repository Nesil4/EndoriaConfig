
package net.nesil.integrations;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT
)
public class AnvilReforgeChanceTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {

        Minecraft minecraft = Minecraft.getInstance();

        if (!(minecraft.screen instanceof AnvilScreen screen)) {
            return;
        }

        Slot hovered = screen.getSlotUnderMouse();

        if (hovered == null) {
            return;
        }

        // Slot 2 = RESULT.
        if (hovered != screen.getMenu().getSlot(2)) {
            return;
        }

        ItemStack output = event.getItemStack();

        if (output.isEmpty()
                || !ReforgeTags.isReforgeable(output)) {
            return;
        }

        ItemStack weapon = screen.getMenu()
                .getSlot(0)
                .getItem();

        if (weapon.isEmpty()) {
            return;
        }

        int currentLevel =
                ReforgeData.getLevel(weapon);

        if (currentLevel == Integer.MAX_VALUE) {
            return;
        }

        int nextLevel = currentLevel + 1;

        int maxLevel =
                ReforgeConfig.getMaxReforgeLevel();

        if (maxLevel > 0 && nextLevel > maxLevel) {
            return;
        }

        // Guarantee orb overrides normal chance.
        int chance =
                ReforgeData.hasGuaranteedNextAttempt(weapon)
                        ? 100
                        : ReforgeConfig.getSuccessChance(nextLevel);

        ChatFormatting color;

        if (chance >= 75) {

            color = ChatFormatting.GREEN;

        } else if (chance >= 40) {

            color = ChatFormatting.YELLOW;

        } else {

            color = ChatFormatting.RED;
        }

        String label =
                ReforgeData.hasGuaranteedNextAttempt(weapon)
                        ? "GUARANTEED REFORGE"
                        : "Reforge Success Chance";

        event.getToolTip().add(
                Component.literal(
                        label + ": " + chance + "%"
                ).withStyle(
                        color,
                        ChatFormatting.BOLD
                )
        );
    }

    private AnvilReforgeChanceTooltip() {
    }
}
