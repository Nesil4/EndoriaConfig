
package net.nesil.integrations;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.InteractionResult;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT
)
public class ReforgeOrbTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {

        ItemStack stack = event.getItemStack();

        if (stack.isEmpty()) {
            return;
        }

        // ==================================
        // REFORGE GUARANTEE ORB
        // ==================================

        if (stack.is(ReforgeTags.REFORGE_GUARANTEE_ORB)) {

            event.getToolTip().add(
                    Component.literal("REFORGE CURRENCY")
                            .withStyle(
                                    ChatFormatting.GOLD,
                                    ChatFormatting.BOLD
                            )
            );

            event.getToolTip().add(
                    Component.literal(
                            "Guarantees the next Reforge attempt."
                    ).withStyle(ChatFormatting.GREEN)
            );

            event.getToolTip().add(
                    Component.literal(
                            "100% Reforge Success Chance"
                    ).withStyle(ChatFormatting.YELLOW)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Potential Cost: "
                                    + ReforgeConfig.getOrbPotentialCost(
                                    "reforge_guarantee"
                            )
                    ).withStyle(ChatFormatting.AQUA)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Right-click to select, then left-click a weapon."
                    ).withStyle(
                            ChatFormatting.GRAY,
                            ChatFormatting.ITALIC
                    )
            );

            return;
        }

        // ==================================
        // REFORGE RESET ORB
        // ==================================

        if (stack.is(ReforgeTags.REFORGE_RESET_ORB)) {

            event.getToolTip().add(
                    Component.literal("REFORGE CURRENCY")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Removes one random selected skill."
                    ).withStyle(ChatFormatting.YELLOW)
            );

            event.getToolTip().add(
                    Component.literal(
                            "You can then choose a replacement skill."
                    ).withStyle(ChatFormatting.GREEN)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Potential Cost: "
                                    + ReforgeConfig.getOrbPotentialCost("reforge_reset")
                    ).withStyle(ChatFormatting.AQUA)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Right-click to select, then left-click a Reforge item."
                    ).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
            );

            return;
        }

        // ==================================
        // GREATER REFORGE RESET ORB
        // ==================================

        if (stack.is(ReforgeTags.GREATER_REFORGE_RESET_ORB)) {

            event.getToolTip().add(
                    Component.literal("REFORGE CURRENCY")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Lets you choose which selected skill to remove."
                    ).withStyle(ChatFormatting.LIGHT_PURPLE)
            );

            event.getToolTip().add(
                    Component.literal(
                            "The removed skill can be replaced with a new choice."
                    ).withStyle(ChatFormatting.GREEN)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Hold ALT and click a skill in the item details panel."
                    ).withStyle(ChatFormatting.YELLOW)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Potential Cost: "
                                    + ReforgeConfig.getOrbPotentialCost("greater_reforge_reset")
                    ).withStyle(ChatFormatting.AQUA)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Right-click to select, then left-click a Reforge item."
                    ).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
            );

            return;
        }

        // ==================================
        // GREATER UPGRADE ORB
        // ==================================

        if (stack.is(ReforgeTags.GREATER_UPGRADE_ORB)) {

            event.getToolTip().add(
                    Component.literal("REFORGE CURRENCY")
                            .withStyle(
                                    ChatFormatting.LIGHT_PURPLE,
                                    ChatFormatting.BOLD
                            )
            );

            event.getToolTip().add(
                    Component.literal(
                            "Attempts to upgrade a Normal skill to Greater."
                    ).withStyle(ChatFormatting.LIGHT_PURPLE)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Requires Reforge +"
                                    + ReforgeConfig.getGreaterUpgradeMinimumLevel()
                    ).withStyle(ChatFormatting.YELLOW)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Upgrade Chance: "
                                    + ReforgeConfig.getGreaterUpgradeChance()
                                    + "%"
                    ).withStyle(ChatFormatting.AQUA)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Failure destroys the selected Normal skill!"
                    ).withStyle(
                            ChatFormatting.RED,
                            ChatFormatting.BOLD
                    )
            );

            event.getToolTip().add(
                    Component.literal(
                            "Potential Cost: "
                                    + ReforgeConfig.getOrbPotentialCost(
                                    "greater_upgrade"
                            )
                    ).withStyle(ChatFormatting.AQUA)
            );

            event.getToolTip().add(
                    Component.literal(
                            "Right-click to select, then left-click a weapon."
                    ).withStyle(
                            ChatFormatting.GRAY,
                            ChatFormatting.ITALIC
                    )
            );
        }
    }

    // ==================================
    // PREVENT CURRENCY CONSUMPTION
    // ==================================

    // Currency items are activated through the inventory selection flow,
    // not through vanilla right-click item use.

    @Mod.EventBusSubscriber(
            modid = "endoriaconfig",
            bus = Mod.EventBusSubscriber.Bus.FORGE
    )
    public static class OrbUseHandler {

        @SubscribeEvent
        public static void onRightClickItem(
                PlayerInteractEvent.RightClickItem event
        ) {

            ItemStack stack = event.getItemStack();

            if (stack.is(ReforgeTags.REFORGE_GUARANTEE_ORB)
                    || stack.is(ReforgeTags.GREATER_UPGRADE_ORB)
                    || stack.is(ReforgeTags.REFORGE_RESET_ORB)
                    || stack.is(ReforgeTags.GREATER_REFORGE_RESET_ORB)) {

                event.setCancellationResult(
                        InteractionResult.FAIL
                );

                event.setCanceled(true);
            }
        }
    }

    private ReforgeOrbTooltip() {
    }
}
