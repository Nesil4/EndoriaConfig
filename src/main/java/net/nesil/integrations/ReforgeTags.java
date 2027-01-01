
package net.nesil.integrations;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ReforgeTags {

    public enum ItemCategory {
        WEAPON,
        ARMOR,
        CURIOS
    }

    public enum ReforgeType {
        NORMAL,
        GREATER
    }

    // ==================================
    // REFORGEABLE ITEM TAGS
    // ==================================

    // Legacy tag - pozostaje tagiem broni.
    public static final TagKey<Item> REFORGEABLE =
            create("reforgeable");

    public static final TagKey<Item> REFORGEABLE_ARMOR =
            create("reforgeable_armor");

    public static final TagKey<Item> REFORGEABLE_CURIOS =
            create("reforgeable_curios");

    // ==================================
    // REFORGE MATERIALS
    // ==================================

    public static final TagKey<Item> NORMAL_MATERIAL_REFORGE =
            create("normal_material_reforge");

    public static final TagKey<Item> GREATER_MATERIAL_REFORGE =
            create("greater_material_reforge");

    public static final TagKey<Item> EXTREME_MATERIAL_REFORGE =
            create("extreme_material_reforge");

    // ==================================
    // CURRENCY ORBS
    // ==================================

    public static final TagKey<Item> REFORGE_GUARANTEE_ORB =
            create("reforge_guarantee_orb");

    public static final TagKey<Item> GREATER_UPGRADE_ORB =
            create("greater_upgrade_orb");

    public static final TagKey<Item> REFORGE_RESET_ORB =
            create("reforge_reset_orb");

    public static final TagKey<Item> GREATER_REFORGE_RESET_ORB =
            create("greater_reforge_reset_orb");

    // ==================================
    // TAG CREATION
    // ==================================

    private static TagKey<Item> create(String name) {
        return TagKey.create(
                Registries.ITEM,
                new ResourceLocation("endoriaconfig", name)
        );
    }

    // ==================================
    // ITEM CATEGORY
    // ==================================

    public static ItemCategory getCategory(ItemStack stack) {

        if (stack == null || stack.isEmpty()) {
            return null;
        }

        // Stare tagi broni zachowują kompatybilność.
        if (stack.is(REFORGEABLE)) {
            return ItemCategory.WEAPON;
        }

        if (stack.is(REFORGEABLE_ARMOR)) {
            return ItemCategory.ARMOR;
        }

        if (stack.is(REFORGEABLE_CURIOS)) {
            return ItemCategory.CURIOS;
        }

        return null;
    }

    public static boolean isReforgeable(ItemStack stack) {
        return getCategory(stack) != null;
    }

    public static boolean isWeapon(ItemStack stack) {
        return getCategory(stack) == ItemCategory.WEAPON;
    }

    public static boolean isArmor(ItemStack stack) {
        return getCategory(stack) == ItemCategory.ARMOR;
    }

    public static boolean isCurios(ItemStack stack) {
        return getCategory(stack) == ItemCategory.CURIOS;
    }

    // ==================================
    // SKILL POOL BY MILESTONE
    // ==================================

    public static ReforgeType getSkillPool(int milestone) {

        if (milestone <= 0 || milestone % 5 != 0) {
            return null;
        }

        return milestone % 10 == 0
                ? ReforgeType.GREATER
                : ReforgeType.NORMAL;
    }

    private ReforgeTags() {
    }
}
