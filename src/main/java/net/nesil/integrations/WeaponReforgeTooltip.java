
package net.nesil.integrations;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT
)
public class WeaponReforgeTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {

        ItemStack stack = event.getItemStack();

        if (stack.isEmpty()
                || !ReforgeTags.isReforgeable(stack)) {
            return;
        }

        int level = ReforgeData.getLevel(stack);

        if (level <= 0) {
            return;
        }

        // ==================================
        // REFORGE LEVEL
        // ==================================

        event.getToolTip().add(
                Component.literal(
                        "Reforge +" + level
                ).withStyle(
                        ChatFormatting.AQUA
                )
        );

        // ==================================
        // SKILL SELECTION PENDING
        // ==================================

        if (ReforgeData.hasPendingChoice(stack)) {

            // Wyraźny czerwony nagłówek.
            event.getToolTip().add(
                    Component.literal(
                            "! SKILL SELECTION PENDING"
                    ).withStyle(
                            ChatFormatting.RED,
                            ChatFormatting.BOLD
                    )
            );

            // Instrukcja dla gracza.
            event.getToolTip().add(
                    Component.literal(
                            "RIGHT-CLICK TO CHOOSE A SKILL"
                    ).withStyle(
                            ChatFormatting.RED,
                            ChatFormatting.BOLD
                    )
            );
        }

        // ==================================
        // SELECTED SKILLS
        // ==================================

        List<ReforgeData.SelectedSkill> skills =
                ReforgeData.getSelectedSkills(stack);

        for (ReforgeData.SelectedSkill skill : skills) {

            MutableComponent skillName =
                    Component.literal(
                            "✦ " + skill.name()
                    ).withStyle(
                            skill.rarity().formatting()
                    );

            // Greater = bold.
            if (skill.isGreater()) {

                skillName = skillName.withStyle(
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

            skillName.append(rarity);

            event.getToolTip().add(skillName);
        }

        // ==================================
        // ALT HINT
        // ==================================

        if (!skills.isEmpty()) {

            event.getToolTip().add(
                    Component.literal(
                            "Hold ALT to inspect skill effects"
                    ).withStyle(
                            ChatFormatting.DARK_GRAY,
                            ChatFormatting.ITALIC
                    )
            );
        }
    }

    private WeaponReforgeTooltip() {
    }
}
