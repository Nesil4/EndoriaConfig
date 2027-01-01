
package net.nesil.integrations;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT
)
public class WeaponReforgeTooltip {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {

        ItemStack stack = event.getItemStack();

        if (stack.isEmpty()
                || !ReforgeTags.isReforgeable(stack)) {
            return;
        }

        // Run after tooltip modifiers from other mods (notably Apothic Attributes).
        // Replace their merged attribute totals with Endoria's base/effective rows.
        removeReforgeAttributeLines(event, stack);

        // Always take control of these two rows. Without ALT, omit Endoria
        // Reforge modifiers so the tooltip shows the weapon's base stats.
        // With ALT, include all modifiers and add the damage-class breakdown.
        replaceWithCombinedCombatAttributes(event, stack, Screen.hasAltDown());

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


    private static void replaceWithCombinedCombatAttributes(
            ItemTooltipEvent event,
            ItemStack stack,
            boolean includeReforgeModifiers
    ) {
        var modifiers = stack.getAttributeModifiers(EquipmentSlot.MAINHAND);
        Collection<AttributeModifier> damageModifiers = modifiers.get(Attributes.ATTACK_DAMAGE);
        Collection<AttributeModifier> speedModifiers = modifiers.get(Attributes.ATTACK_SPEED);

        if (!includeReforgeModifiers) {
            damageModifiers = withoutReforgeModifiers(damageModifiers);
            speedModifiers = withoutReforgeModifiers(speedModifiers);
        }

        // Replace speed first so any removed Apothic duplicate lines cannot
        // invalidate the damage row index used for the breakdown insertion.
        replaceAttributeLine(
                event,
                Attributes.ATTACK_SPEED,
                speedModifiers,
                false
        );

        int damageLineIndex = replaceAttributeLine(
                event,
                Attributes.ATTACK_DAMAGE,
                damageModifiers,
                true
        );

        if (includeReforgeModifiers && damageLineIndex >= 0) {
            double totalDamage = calculateAttributeValue(
                    Attributes.ATTACK_DAMAGE,
                    damageModifiers,
                    true
            );
            addRpgDamageBreakdown(
                    event,
                    stack,
                    modifiers,
                    totalDamage,
                    damageLineIndex
            );
        }
    }

    private static Collection<AttributeModifier> withoutReforgeModifiers(
            Collection<AttributeModifier> modifiers
    ) {
        List<AttributeModifier> filtered = new ArrayList<>();
        if (modifiers == null) {
            return filtered;
        }

        for (AttributeModifier modifier : modifiers) {
            String modifierName = modifier.getName();
            if (modifierName == null || !modifierName.startsWith("Endoria Reforge - ")) {
                filtered.add(modifier);
            }
        }
        return filtered;
    }

    /**
     * Replaces the vanilla attribute row with the effective item value.
     * The player's vanilla base attack damage is 1, while the registered
     * ATTACK_DAMAGE attribute default is 2. Subtracting one avoids counting
     * that extra registry default in the displayed weapon value.
     */
    private static int replaceAttributeLine(
            ItemTooltipEvent event,
            Attribute attribute,
            Collection<AttributeModifier> modifiers,
            boolean playerAttackDamageBase
    ) {
        if (modifiers == null || modifiers.isEmpty()) {
            return -1;
        }

        double value = calculateAttributeValue(
                attribute,
                modifiers,
                playerAttackDamageBase
        );

        String attributeName = normalizeTooltipText(
                Component.translatable(attribute.getDescriptionId()).getString()
        );

        if (attributeName.isEmpty()) {
            return -1;
        }

        String formattedValue = formatDamage(value);
        List<Component> lines = event.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            String rawLine = lines.get(i).getString().stripLeading();
            String normalizedLine = normalizeTooltipText(rawLine);

            // Replace the effective/base row, not an individual +N modifier
            // or percentage/detail row.
            if (normalizedLine.contains(attributeName)
                    && !rawLine.startsWith("+")
                    && !rawLine.startsWith("-")
                    && !rawLine.contains("%")
                    && normalizedLine.matches(".*\\d.*")) {
                lines.set(
                        i,
                        Component.literal(formattedValue + " ")
                                .append(Component.translatable(attribute.getDescriptionId()))
                                .withStyle(ChatFormatting.GREEN)
                );

                // Apothic Attributes can add a merged total and one or more
                // source/detail rows for the same attribute. Keep one Endoria
                // value only, so the final tooltip is not duplicated.
                for (int duplicate = lines.size() - 1; duplicate >= 0; duplicate--) {
                    if (duplicate == i) {
                        continue;
                    }

                    String duplicateLine = normalizeTooltipText(
                            lines.get(duplicate).getString()
                    );
                    if (duplicateLine.contains(attributeName)
                            && duplicateLine.matches(".*\\d.*")) {
                        lines.remove(duplicate);
                        if (duplicate < i) {
                            i--;
                        }
                    }
                }
                return i;
            }
        }

        return -1;
    }

    private static double calculateAttributeValue(
            Attribute attribute,
            Collection<AttributeModifier> modifiers,
            boolean playerAttackDamageBase
    ) {
        double baseValue = attribute.getDefaultValue();

        if (playerAttackDamageBase) {
            baseValue -= 1.0D;
        }

        if (modifiers == null || modifiers.isEmpty()) {
            return baseValue;
        }

        for (AttributeModifier modifier : modifiers) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                baseValue += modifier.getAmount();
            }
        }

        double value = baseValue;

        for (AttributeModifier modifier : modifiers) {
            if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_BASE) {
                value += baseValue * modifier.getAmount();
            }
        }

        for (AttributeModifier modifier : modifiers) {
            if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
                value *= 1.0D + modifier.getAmount();
            }
        }

        return value;
    }

    /**
     * Reads RPGDamageOverhaul's own item override table when the mod is present.
     * Reflection keeps RPGDamageOverhaul an optional runtime dependency.
     */
    private static Map<String, Double> getRpgDamageItemOverrides(ItemStack stack) {
        Map<String, Double> overrides = new LinkedHashMap<>();

        try {
            Class<?> api = Class.forName(
                    "com.httpedor.rpgdamageoverhaul.api.RPGDamageOverhaulAPI"
            );
            Method method = api.getMethod("getItemOverrides", ItemStack.class);
            Object result = method.invoke(null, stack);

            if (!(result instanceof Map<?, ?> map)) {
                return overrides;
            }

            for (Map.Entry<?, ?> entry : map.entrySet()) {
                Object damageClass = entry.getKey();
                Object ratioValue = entry.getValue();
                if (damageClass == null || !(ratioValue instanceof Number ratio)) {
                    continue;
                }

                Field nameField = damageClass.getClass().getField("name");
                Object nameValue = nameField.get(damageClass);
                if (nameValue instanceof String name && ratio.doubleValue() > 0.0D) {
                    overrides.put(name, ratio.doubleValue());
                }
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // RPGDamageOverhaul is optional. Vanilla tooltip behavior remains available.
        }

        return overrides;
    }

    private static void addRpgDamageBreakdown(
            ItemTooltipEvent event,
            ItemStack stack,
            com.google.common.collect.Multimap<Attribute, AttributeModifier> modifiers,
            double totalPhysicalDamage,
            int attackDamageLineIndex
    ) {
        Map<String, Double> itemOverrides = getRpgDamageItemOverrides(stack);
        List<Component> damageLines = new ArrayList<>();

        itemOverrides.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    double amount = totalPhysicalDamage * entry.getValue();
                    if (amount > 0.0001D) {
                        damageLines.add(createDamageLine(entry.getKey(), amount));
                    }
                });

        addDirectRpgDamageAttributes(modifiers, itemOverrides.keySet(), damageLines);

        if (damageLines.isEmpty()) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        int insertIndex = Math.min(attackDamageLineIndex + 1, tooltip.size());
        tooltip.add(insertIndex++, Component.literal("  Damage Breakdown")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.addAll(insertIndex, damageLines);
    }

    private static void addDirectRpgDamageAttributes(
            com.google.common.collect.Multimap<Attribute, AttributeModifier> modifiers,
            Collection<String> alreadySplit,
            List<Component> damageLines
    ) {
        try {
            Class<?> api = Class.forName(
                    "com.httpedor.rpgdamageoverhaul.api.RPGDamageOverhaulAPI"
            );
            Method method = api.getMethod("getAllDamageClasses");
            Object result = method.invoke(null);
            if (!(result instanceof Collection<?> damageClasses)) {
                return;
            }

            Map<String, Double> directDamage = new LinkedHashMap<>();
            for (Object damageClass : damageClasses) {
                if (damageClass == null) {
                    continue;
                }

                Field nameField = damageClass.getClass().getField("name");
                Field attributeField = damageClass.getClass().getField("dmgAttribute");
                Object nameValue = nameField.get(damageClass);
                Object attributeValue = attributeField.get(damageClass);

                if (!(nameValue instanceof String name)
                        || !(attributeValue instanceof Attribute attribute)
                        || alreadySplit.contains(name)) {
                    continue;
                }

                Collection<AttributeModifier> attributeModifiers = modifiers.get(attribute);
                if (attributeModifiers == null || attributeModifiers.isEmpty()) {
                    continue;
                }

                double amount = calculateAttributeValue(
                        attribute,
                        attributeModifiers,
                        false
                );

                if (amount > 0.0001D) {
                    directDamage.put(name, amount);
                }
            }

            directDamage.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> damageLines.add(
                            createDamageLine(entry.getKey(), entry.getValue())
                    ));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // Keep the item tooltip usable if the optional RPGDO API changes.
        }
    }

    private static Component createDamageLine(String damageClass, double amount) {
        String translationKey = damageClass + ".damage";
        Component label;

        if (I18n.exists(translationKey)) {
            label = Component.translatable(translationKey);
        } else {
            String prettyName = damageClass.replace('_', ' ');
            if (!prettyName.isEmpty()) {
                prettyName = Character.toUpperCase(prettyName.charAt(0))
                        + prettyName.substring(1);
            }
            label = Component.literal(prettyName + " Damage");
        }

        MutableComponent line = Component.literal("    " + formatDamage(amount) + " ")
                .append(label);

        ChatFormatting paletteColor = getFallbackDamageColor(damageClass);
        if (paletteColor != null) {
            return line.withStyle(paletteColor);
        }

        TextColor rpgDamageColor = getRpgDamageClassColor(damageClass);
        if (rpgDamageColor != null) {
            // Custom damage classes can use the color configured in RPGDO.
            return line.withStyle(style -> style.withColor(rpgDamageColor));
        }

        return line.withStyle(ChatFormatting.AQUA);
    }

    /**
     * Uses RPGDamageOverhaul's own color definition when it is installed.
     * Reflection keeps the dependency optional.
     */
    private static TextColor getRpgDamageClassColor(String damageClassName) {
        try {
            Class<?> api = Class.forName(
                    "com.httpedor.rpgdamageoverhaul.api.RPGDamageOverhaulAPI"
            );
            Object damageClass = api.getMethod("getDamageClass", String.class)
                    .invoke(null, damageClassName);
            if (damageClass == null) {
                return null;
            }

            Object color = api.getMethod(
                    "getDamageClassColor",
                    damageClass.getClass()
            ).invoke(null, damageClass);

            return color instanceof TextColor textColor ? textColor : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    private static ChatFormatting getFallbackDamageColor(String damageClassName) {
        String name = damageClassName.toLowerCase(Locale.ROOT);

        if (name.contains("fire")) return ChatFormatting.RED;
        if (name.contains("poison")) return ChatFormatting.DARK_GREEN;
        if (name.contains("frost") || name.contains("ice") || name.contains("cold")) {
            return ChatFormatting.BLUE;
        }
        if (name.contains("lightning") || name.contains("shock")) return ChatFormatting.YELLOW;
        if (name.contains("piercing")) return ChatFormatting.AQUA;
        if (name.contains("slashing") || name.contains("sharp")) return ChatFormatting.GOLD;
        if (name.contains("blunt")) return ChatFormatting.GRAY;
        if (name.contains("blood") || name.contains("bleed")) return ChatFormatting.DARK_RED;
        if (name.contains("arcane") || name.contains("soul") || name.contains("shadow")) {
            return ChatFormatting.LIGHT_PURPLE;
        }
        if (name.contains("holy")) return ChatFormatting.GOLD;
        if (name.contains("wither")) return ChatFormatting.DARK_PURPLE;
        if (name.contains("true")) return ChatFormatting.WHITE;
        if (name.contains("nature")) return ChatFormatting.GREEN;
        if (name.contains("physical")) return ChatFormatting.GRAY;
        return null;
    }

    private static String formatDamage(double amount) {
        return new DecimalFormat(
                "0.##",
                DecimalFormatSymbols.getInstance(Locale.ROOT)
        ).format(amount);
    }

    private static void removeReforgeAttributeLines(
            ItemTooltipEvent event,
            ItemStack stack
    ) {
        List<ReforgeData.SelectedSkill> skills =
                ReforgeData.getSelectedSkills(stack);

        if (skills.isEmpty()) {
            return;
        }

        List<String> signatures = new ArrayList<>();
        DecimalFormat numberFormat = new DecimalFormat(
                "0.##",
                DecimalFormatSymbols.getInstance(Locale.ROOT)
        );

        for (ReforgeData.SelectedSkill skill : skills) {
            for (ReforgeSkillRegistry.Bonus bonus : skill.bonuses()) {
                ResourceLocation attributeId =
                        ResourceLocation.tryParse(bonus.attributeId());
                if (attributeId == null) {
                    continue;
                }

                Attribute attribute = BuiltInRegistries.ATTRIBUTE
                        .getOptional(attributeId)
                        .orElse(null);
                if (attribute == null) {
                    continue;
                }

                boolean percentage =
                        bonus.operation() != AttributeModifier.Operation.ADDITION;
                double displayAmount = Math.abs(bonus.amount())
                        * (percentage ? 100.0D : 1.0D);

                String amountText = numberFormat.format(displayAmount)
                        + (percentage ? "%" : "");
                String attributeText = Component
                        .translatable(attribute.getDescriptionId())
                        .getString();

                signatures.add(normalizeTooltipText(amountText)
                        + "|" + normalizeTooltipText(attributeText));
            }
        }

        if (signatures.isEmpty()) {
            return;
        }

        event.getToolTip().removeIf(line -> {
            String normalizedLine = normalizeTooltipText(line.getString());
            for (String signature : signatures) {
                int separator = signature.indexOf('|');
                String amountText = signature.substring(0, separator);
                String attributeText = signature.substring(separator + 1);

                if (!amountText.isEmpty()
                        && !attributeText.isEmpty()
                        && normalizedLine.contains(amountText)
                        && normalizedLine.contains(attributeText)) {
                    return true;
                }
            }
            return false;
        });
    }

    private static String normalizeTooltipText(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}%]", "");
    }

    private WeaponReforgeTooltip() {
    }
}
