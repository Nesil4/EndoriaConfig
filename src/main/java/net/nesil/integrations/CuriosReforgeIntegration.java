package net.nesil.integrations;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class CuriosReforgeIntegration {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static void register() {
        MinecraftForge.EVENT_BUS.register(
                new CuriosReforgeIntegration()
        );

        LOGGER.info("[Endoria Reforge] Curios integration enabled.");
    }

    @SubscribeEvent
    public void onCurioAttributeModifiers(
            CurioAttributeModifierEvent event
    ) {
        ItemStack stack = event.getItemStack();

        if (stack.isEmpty()) {
            return;
        }

        ReforgeTags.ItemCategory category =
                ReforgeTags.getCategory(stack);

        if (category != ReforgeTags.ItemCategory.CURIOS) {
            return;
        }

        String slotIdentifier =
                event.getSlotContext().identifier();

        for (ReforgeData.SelectedSkill skill
                : ReforgeData.getSelectedSkills(stack)) {

            int bonusIndex = 0;

            for (ReforgeSkillRegistry.Bonus bonus
                    : skill.bonuses()) {

                ResourceLocation attributeId =
                        ResourceLocation.tryParse(
                                bonus.attributeId()
                        );

                if (attributeId == null) {
                    bonusIndex++;
                    continue;
                }

                Attribute attribute =
                        BuiltInRegistries.ATTRIBUTE
                                .getOptional(attributeId)
                                .orElse(null);

                if (attribute == null) {
                    LOGGER.warn(
                            "[Endoria Reforge] Missing attribute: {}",
                            bonus.attributeId()
                    );

                    bonusIndex++;
                    continue;
                }

                String uniqueId =
                        "endoria_reforge:curios:"
                                + slotIdentifier
                                + ":"
                                + skill.milestone()
                                + ":"
                                + skill.id()
                                + ":"
                                + bonus.attributeId()
                                + ":"
                                + bonusIndex;

                UUID modifierId =
                        UUID.nameUUIDFromBytes(
                                uniqueId.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        );

                AttributeModifier modifier =
                        new AttributeModifier(
                                modifierId,
                                "Endoria Reforge - " + skill.name(),
                                bonus.amount(),
                                bonus.operation()
                        );

                event.addModifier(
                        attribute,
                        modifier
                );

                bonusIndex++;
            }
        }
    }
}