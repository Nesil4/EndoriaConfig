
package net.nesil.integrations;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import net.nesil.integrations.ReforgeSkillRegistry.Bonus;
import net.nesil.integrations.ReforgeSkillRegistry.Rarity;
import net.nesil.integrations.ReforgeSkillRegistry.SkillVariant;
import net.nesil.integrations.ReforgeTags.ReforgeType;

public class ReforgeData {

    public static final String LEVEL_KEY =
            "endoria_reforge_level";

    public static final String ATTEMPT_COUNTER_KEY =
            "endoria_reforge_attempt_counter";

    public static final String POTENTIAL_KEY =
            "endoria_reforge_potential_points";

    public static final String GUARANTEE_KEY =
            "endoria_reforge_guaranteed_attempt";

    public static final String PENDING_KEY =
            "endoria_reforge_pending";

    public static final String PENDING_MILESTONE =
            "endoria_reforge_pending_milestone";

    public static final String PENDING_OFFERS =
            "endoria_reforge_pending_offers";

    public static final String SKILLS_KEY =
            "endoria_reforge_skills";

    // ==================================
    // SELECTED SKILL
    // ==================================

    public record SelectedSkill(
            String id,
            String name,
            Rarity rarity,
            int milestone,
            ReforgeType pool,
            String description,
            List<Bonus> bonuses,
            int storageIndex
    ) {

        public SelectedSkill {
            bonuses = List.copyOf(bonuses);
        }

        public boolean isGreater() {
            return pool == ReforgeType.GREATER;
        }
    }

    // ==================================
    // REFORGE LEVEL
    // ==================================

    public static int getLevel(ItemStack stack) {

        if (!stack.hasTag()) {
            return 0;
        }

        return Math.max(
                0,
                stack.getTag().getInt(LEVEL_KEY)
        );
    }

    public static void setLevel(
            ItemStack stack,
            int level
    ) {

        stack.getOrCreateTag().putInt(
                LEVEL_KEY,
                Math.max(0, level)
        );
    }

    // ==================================
    // ATTEMPT COUNTER
    // ==================================

    public static int getAttemptCounter(ItemStack stack) {

        if (!stack.hasTag()) {
            return 0;
        }

        return Math.max(
                0,
                stack.getTag().getInt(ATTEMPT_COUNTER_KEY)
        );
    }

    public static void setAttemptCounter(
            ItemStack stack,
            int counter
    ) {

        stack.getOrCreateTag().putInt(
                ATTEMPT_COUNTER_KEY,
                Math.max(0, counter)
        );
    }

    // ==================================
    // POTENTIAL INITIAL VALUE
    // ==================================

    private static int getInitialPotential(ItemStack stack) {

        int level = getLevel(stack);

        int maximum =
                ReforgeConfig.getMaxReforgeLevel();

        if (maximum > 0) {
            level = Math.min(level, maximum);
        }

        return Math.max(0, level);
    }

    // ==================================
    // POTENTIAL READ
    // ==================================

    public static int getPotentialPoints(ItemStack stack) {

        if (!stack.hasTag()) {
            return getInitialPotential(stack);
        }

        CompoundTag tag = stack.getTag();

        // Migration of existing weapons.
        if (!tag.contains(POTENTIAL_KEY)) {
            return getInitialPotential(stack);
        }

        int stored = Math.max(
                0,
                tag.getInt(POTENTIAL_KEY)
        );

        int earnedCap = getInitialPotential(stack);

        return Math.min(stored, earnedCap);
    }

    // ==================================
    // POTENTIAL INITIALIZATION
    // ==================================

    public static void ensurePotentialInitialized(
            ItemStack stack
    ) {

        CompoundTag tag = stack.getOrCreateTag();

        if (!tag.contains(POTENTIAL_KEY)) {

            tag.putInt(
                    POTENTIAL_KEY,
                    getInitialPotential(stack)
            );
        }
    }

    // ==================================
    // POTENTIAL CAPACITY
    // ==================================

    public static int getPotentialCapacity(ItemStack stack) {

        int maximum =
                ReforgeConfig.getMaxReforgeLevel();

        if (maximum > 0) {
            return maximum;
        }

        // 0 = unlimited.
        return getLevel(stack);
    }

    // ==================================
    // POTENTIAL SET
    // ==================================

    public static void setPotentialPoints(
            ItemStack stack,
            int points
    ) {

        ensurePotentialInitialized(stack);

        int cap = getInitialPotential(stack);

        int result = Math.max(
                0,
                Math.min(points, cap)
        );

        stack.getOrCreateTag().putInt(
                POTENTIAL_KEY,
                result
        );
    }

    // ==================================
    // POTENTIAL ADD
    // ==================================

    public static int addPotentialPoints(
            ItemStack stack,
            int amount
    ) {

        if (amount <= 0) {
            return getPotentialPoints(stack);
        }

        ensurePotentialInitialized(stack);

        int current =
                getPotentialPoints(stack);

        int cap =
                getInitialPotential(stack);

        long updated =
                (long) current + amount;

        int result = (int) Math.min(
                updated,
                cap
        );

        stack.getOrCreateTag().putInt(
                POTENTIAL_KEY,
                result
        );

        return result;
    }

    // ==================================
    // POTENTIAL SPEND
    // ==================================

    public static boolean spendPotentialPoints(
            ItemStack stack,
            int cost
    ) {

        if (cost < 0) {
            return false;
        }

        ensurePotentialInitialized(stack);

        int current =
                getPotentialPoints(stack);

        if (current < cost) {
            return false;
        }

        setPotentialPoints(
                stack,
                current - cost
        );

        return true;
    }

    // ==================================
    // REFORGE GUARANTEE
    // ==================================

    public static boolean hasGuaranteedNextAttempt(
            ItemStack stack
    ) {

        return stack.hasTag()
                && stack.getTag().getBoolean(GUARANTEE_KEY);
    }

    public static void setGuaranteedNextAttempt(
            ItemStack stack,
            boolean enabled
    ) {

        CompoundTag tag = stack.getOrCreateTag();

        if (enabled) {
            tag.putBoolean(GUARANTEE_KEY, true);
        } else {
            tag.remove(GUARANTEE_KEY);
        }
    }

    // ==================================
    // PENDING CHOICE
    // ==================================

    public static boolean hasPendingChoice(ItemStack stack) {

        return stack.hasTag()
                && stack.getTag().getBoolean(PENDING_KEY);
    }

    public static void createPendingChoice(
            ItemStack stack,
            int milestone,
            List<String> offerTokens
    ) {

        CompoundTag tag = stack.getOrCreateTag();

        ListTag list = new ListTag();

        for (String token : offerTokens) {

            list.add(
                    StringTag.valueOf(token)
            );
        }

        tag.putBoolean(PENDING_KEY, true);

        tag.putInt(
                PENDING_MILESTONE,
                milestone
        );

        tag.put(
                PENDING_OFFERS,
                list
        );
    }

    public static int getPendingMilestone(ItemStack stack) {

        if (!stack.hasTag()) {
            return 0;
        }

        return stack.getTag().getInt(
                PENDING_MILESTONE
        );
    }

    public static List<String> getPendingOffers(
            ItemStack stack
    ) {

        List<String> offers = new ArrayList<>();

        if (!stack.hasTag()) {
            return offers;
        }

        ListTag list = stack.getTag().getList(
                PENDING_OFFERS,
                Tag.TAG_STRING
        );

        for (int i = 0; i < list.size(); i++) {

            String token = list.getString(i);

            ReforgeSkillRegistry.SkillOffer offer =
                    ReforgeSkillRegistry.SkillOffer.fromToken(
                            token
                    );

            if (offer != null) {
                offers.add(offer.toToken());
            }
        }

        return offers;
    }

    public static void clearPendingChoice(ItemStack stack) {

        if (!stack.hasTag()) {
            return;
        }

        CompoundTag tag = stack.getTag();

        tag.remove(PENDING_KEY);
        tag.remove(PENDING_MILESTONE);
        tag.remove(PENDING_OFFERS);
    }

    // ==================================
    // CHECK MILESTONE
    // ==================================

    public static boolean hasSkillAtMilestone(
            ItemStack stack,
            int milestone
    ) {

        if (!stack.hasTag()) {
            return false;
        }

        ListTag list = stack.getTag().getList(
                SKILLS_KEY,
                Tag.TAG_COMPOUND
        );

        for (int i = 0; i < list.size(); i++) {

            CompoundTag skill = list.getCompound(i);

            if (skill.getInt("milestone") == milestone) {
                return true;
            }
        }

        return false;
    }

    // ==================================
    // CREATE SKILL NBT
    // ==================================

    private static CompoundTag createSkillTag(
            int milestone,
            ReforgeType pool,
            SkillVariant skill
    ) {

        CompoundTag selected = new CompoundTag();

        selected.putString(
                "id",
                skill.id()
        );

        selected.putString(
                "name",
                skill.name()
        );

        selected.putString(
                "rarity",
                skill.rarity().getKey()
        );

        selected.putString(
                "description",
                skill.description()
        );

        selected.putString(
                "pool",
                pool.name()
        );

        selected.putInt(
                "milestone",
                milestone
        );

        // ==================================
        // BONUS SNAPSHOT
        // ==================================

        ListTag bonuses = new ListTag();

        for (Bonus bonus : skill.bonuses()) {

            CompoundTag bonusTag = new CompoundTag();

            bonusTag.putString(
                    "attribute",
                    bonus.attributeId()
            );

            bonusTag.putString(
                    "operation",
                    bonus.operation().name()
            );

            bonusTag.putDouble(
                    "amount",
                    bonus.amount()
            );

            bonuses.add(bonusTag);
        }

        selected.put(
                "bonuses",
                bonuses
        );

        return selected;
    }

    // ==================================
    // ADD SELECTED SKILL
    // ==================================

    public static void addSelectedSkill(
            ItemStack stack,
            int milestone,
            SkillVariant skill
    ) {

        ReforgeType pool =
                ReforgeTags.getSkillPool(milestone);

        if (pool == null) {
            return;
        }

        addSelectedSkill(
                stack,
                milestone,
                pool,
                skill
        );
    }

    public static void addSelectedSkill(
            ItemStack stack,
            int milestone,
            ReforgeType pool,
            SkillVariant skill
    ) {

        CompoundTag tag = stack.getOrCreateTag();

        ListTag list = tag.getList(
                SKILLS_KEY,
                Tag.TAG_COMPOUND
        );

        list.add(
                createSkillTag(
                        milestone,
                        pool,
                        skill
                )
        );

        tag.put(
                SKILLS_KEY,
                list
        );
    }

    // ==================================
    // READ POOL FROM SKILL
    // ==================================

    private static ReforgeType getStoredPool(
            CompoundTag selected
    ) {

        String value = selected.getString("pool");

        if (!value.isBlank()) {

            try {
                return ReforgeType.valueOf(value);
            } catch (IllegalArgumentException ignored) {
            }
        }

        // Migration of older skill entries.
        return ReforgeTags.getSkillPool(
                selected.getInt("milestone")
        );
    }

    // ==================================
    // READ SELECTED SKILLS
    // ==================================

    public static List<SelectedSkill> getSelectedSkills(
            ItemStack stack
    ) {

        List<SelectedSkill> result = new ArrayList<>();

        if (!stack.hasTag()) {
            return result;
        }

        ListTag list = stack.getTag().getList(
                SKILLS_KEY,
                Tag.TAG_COMPOUND
        );

        for (int i = 0; i < list.size(); i++) {

            CompoundTag selected = list.getCompound(i);

            String id = selected.getString("id");

            if (id.isBlank()) {
                continue;
            }

            int milestone =
                    selected.getInt("milestone");

            ReforgeType pool =
                    getStoredPool(selected);

            if (pool == null) {
                pool = ReforgeType.NORMAL;
            }

            Rarity rarity = Rarity.fromKey(
                    selected.getString("rarity")
            );

            if (rarity == null) {
                rarity = Rarity.RARE;
            }

            String name =
                    selected.getString("name");

            String description =
                    selected.getString("description");

            if (name.isBlank()) {
                name = ReforgeSkillRegistry.formatName(id);
            }

            // ==================================
            // READ BONUS SNAPSHOT
            // ==================================

            List<Bonus> bonuses = new ArrayList<>();

            ListTag bonusList = selected.getList(
                    "bonuses",
                    Tag.TAG_COMPOUND
            );

            for (int j = 0; j < bonusList.size(); j++) {

                CompoundTag bonusTag =
                        bonusList.getCompound(j);

                try {

                    AttributeModifier.Operation operation =
                            AttributeModifier.Operation.valueOf(
                                    bonusTag.getString("operation")
                            );

                    String attribute =
                            bonusTag.getString("attribute");

                    double amount =
                            bonusTag.getDouble("amount");

                    if (!Double.isFinite(amount)) {
                        continue;
                    }

                    bonuses.add(
                            new Bonus(
                                    attribute,
                                    amount,
                                    operation
                            )
                    );

                } catch (Exception ignored) {
                }
            }

            // ==================================
            // OLD ITEM MIGRATION
            // ==================================

            if (bonuses.isEmpty() || description.isBlank()) {

                SkillVariant fallback =
                        ReforgeSkillRegistry.getVariant(
                                id,
                                rarity,
                                ReforgeTags.getCategory(stack) == null
                                        ? ReforgeTags.ItemCategory.WEAPON
                                        : ReforgeTags.getCategory(stack),
                                pool
                        );

                if (fallback != null) {

                    if (bonuses.isEmpty()) {
                        bonuses = new ArrayList<>(
                                fallback.bonuses()
                        );
                    }

                    if (description.isBlank()) {
                        description = fallback.description();
                    }

                    name = fallback.name();
                }
            }

            if (bonuses.isEmpty()) {
                continue;
            }

            result.add(
                    new SelectedSkill(
                            id,
                            name,
                            rarity,
                            milestone,
                            pool,
                            description,
                            bonuses,
                            i
                    )
            );
        }

        return result;
    }

    // ==================================
    // REMOVE SELECTED SKILL
    // ==================================

    public static boolean removeSelectedSkill(
            ItemStack stack,
            int index
    ) {

        if (!stack.hasTag()) {
            return false;
        }

        ListTag list = stack.getTag().getList(
                SKILLS_KEY,
                Tag.TAG_COMPOUND
        );

        if (index < 0 || index >= list.size()) {
            return false;
        }

        list.remove(index);

        stack.getTag().put(
                SKILLS_KEY,
                list
        );

        return true;
    }

    // ==================================
    // REPLACE SELECTED SKILL
    // ==================================

    public static boolean replaceSelectedSkill(
            ItemStack stack,
            int index,
            SkillVariant replacement,
            ReforgeType newPool
    ) {

        if (!stack.hasTag()) {
            return false;
        }

        ListTag list = stack.getTag().getList(
                SKILLS_KEY,
                Tag.TAG_COMPOUND
        );

        if (index < 0 || index >= list.size()) {
            return false;
        }

        CompoundTag oldSkill =
                list.getCompound(index);

        int milestone =
                oldSkill.getInt("milestone");

        CompoundTag newSkill = createSkillTag(
                milestone,
                newPool,
                replacement
        );

        list.set(index, newSkill);

        stack.getTag().put(
                SKILLS_KEY,
                list
        );

        return true;
    }

    private ReforgeData() {
    }
}
