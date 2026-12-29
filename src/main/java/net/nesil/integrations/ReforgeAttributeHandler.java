
package net.nesil.integrations;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class ReforgeAttributeHandler {

    private static final Set<String> WARNED =
            ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onItemAttributeModifiers(
            ItemAttributeModifierEvent event
    ) {
        ItemStack stack = event.getItemStack();

        if (!ReforgeTags.isReforgeable(stack)) {
            return;
        }

        ReforgeTags.ItemCategory category =
                ReforgeTags.getCategory(stack);

        if (category == null || !isValidEquipmentSlot(category, event.getSlotType())) {
            return;
        }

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

                    if (WARNED.add(bonus.attributeId())) {
                        System.err.println(
                                "[Endoria Reforge] Missing attribute: "
                                        + bonus.attributeId()
                        );
                    }

                    bonusIndex++;
                    continue;
                }

                String uniqueId =
                        "endoria_reforge:"
                                + category.name().toLowerCase()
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

    private static boolean isValidEquipmentSlot(
            ReforgeTags.ItemCategory category,
            EquipmentSlot slot
    ) {
        return switch (category) {
            case WEAPON ->
                    slot == EquipmentSlot.MAINHAND;

            case ARMOR ->
                    slot == EquipmentSlot.HEAD
                            || slot == EquipmentSlot.CHEST
                            || slot == EquipmentSlot.LEGS
                            || slot == EquipmentSlot.FEET;

            case CURIOS ->
                    false;
        };
    }

    private ReforgeAttributeHandler() {
    }
}
