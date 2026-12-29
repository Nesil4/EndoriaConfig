
package net.nesil.integrations;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import net.nesil.integrations.ReforgeTags.ItemCategory;
import net.nesil.integrations.ReforgeTags.ReforgeType;

public class ReforgeSkillRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();

    // ==================================
    // RARITY
    // ==================================

    public enum Rarity {

        COMMON("common", ChatFormatting.GRAY),
        RARE("rare", ChatFormatting.BLUE),
        EPIC("epic", ChatFormatting.LIGHT_PURPLE),
        LEGENDARY("legendary", ChatFormatting.GOLD);

        private final String key;
        private final ChatFormatting formatting;

        Rarity(String key, ChatFormatting formatting) {
            this.key = key;
            this.formatting = formatting;
        }

        public String getKey() {
            return key;
        }

        public ChatFormatting formatting() {
            return formatting;
        }

        public static Rarity fromKey(String key) {

            if (key == null) {
                return null;
            }

            for (Rarity rarity : values()) {

                if (rarity.key.equalsIgnoreCase(key)
                        || rarity.name().equalsIgnoreCase(key)) {
                    return rarity;
                }
            }

            return null;
        }
    }

    // ==================================
    // BONUS
    // ==================================

    public record Bonus(
            String attributeId,
            double amount,
            AttributeModifier.Operation operation
    ) {}

    // ==================================
    // SKILL VARIANT
    // ==================================

    public record SkillVariant(
            String id,
            String name,
            String description,
            Rarity rarity,
            List<Bonus> bonuses
    ) {

        public SkillVariant {
            bonuses = List.copyOf(bonuses);
        }
    }

    // ==================================
    // SKILL OFFER
    // ==================================

    public record SkillOffer(
            String id,
            Rarity rarity
    ) {

        public String toToken() {
            return id + "@" + rarity.getKey();
        }

        public static SkillOffer fromToken(String token) {

            if (token == null || token.isBlank()) {
                return null;
            }

            int separator = token.lastIndexOf('@');

            if (separator < 0) {
                return new SkillOffer(token, Rarity.RARE);
            }

            String id = token.substring(0, separator);
            String rarityName = token.substring(separator + 1);

            Rarity rarity = Rarity.fromKey(rarityName);

            if (id.isBlank() || rarity == null) {
                return null;
            }

            return new SkillOffer(id, rarity);
        }
    }

    // ==================================
    // POOL PATH
    // ==================================

    private static String getPoolPath(
            ItemCategory category,
            ReforgeType pool
    ) {

        if (category == null || pool == null) {
            return "";
        }

        // Updated to match ReforgeConfig.ROOT = "reforge".
        String categoryPath = switch (category) {

            case WEAPON -> "reforge";

            case ARMOR -> "reforge.armor";

            case CURIOS -> "reforge.curios";
        };

        String poolPath = switch (pool) {

            case NORMAL -> "normal_skills";

            case GREATER -> "greater_skills";
        };

        return categoryPath + "." + poolPath;
    }

    // ==================================
    // AVAILABLE SKILL IDS
    // ==================================

    public static List<String> getAvailableSkillIds(
            ItemCategory category,
            ReforgeType pool
    ) {

        String path = getPoolPath(category, pool);

        if (path.isBlank()) {
            return List.of();
        }

        CommentedConfig config =
                ReforgeConfig.getSection(path);

        if (config == null) {
            LOGGER.warn(
                    "[Endoria Reforge] Skill pool not found: {}",
                    path
            );
            return List.of();
        }

        List<String> ids = new ArrayList<>();

        for (Map.Entry<String, Object> entry
                : config.valueMap().entrySet()) {

            if (!(entry.getValue() instanceof CommentedConfig)) {
                continue;
            }

            String id = entry.getKey();

            if (!id.matches("[a-z0-9_]+")) {

                LOGGER.warn(
                        "[Endoria Reforge] Invalid skill ID: {}",
                        id
                );

                continue;
            }

            if (!getAvailableRarities(
                    id,
                    category,
                    pool
            ).isEmpty()) {
                ids.add(id);
            }
        }

        Collections.sort(ids);

        return List.copyOf(ids);
    }

    // Compatibility with old weapon calls.
    public static List<String> getAvailableSkillIds(
            ReforgeType pool
    ) {
        return getAvailableSkillIds(
                ItemCategory.WEAPON,
                pool
        );
    }

    // ==================================
    // AVAILABLE RARITIES
    // ==================================

    public static List<Rarity> getAvailableRarities(
            String id,
            ItemCategory category,
            ReforgeType pool
    ) {

        List<Rarity> result = new ArrayList<>();

        for (Rarity rarity : Rarity.values()) {

            if (getVariant(
                    id,
                    rarity,
                    category,
                    pool
            ) != null) {
                result.add(rarity);
            }
        }

        return result;
    }

    // Compatibility with old weapon calls.
    public static List<Rarity> getAvailableRarities(
            String id,
            ReforgeType pool
    ) {
        return getAvailableRarities(
                id,
                ItemCategory.WEAPON,
                pool
        );
    }

    // ==================================
    // GET VARIANT
    // ==================================

    public static SkillVariant getVariant(
            String id,
            Rarity rarity,
            ItemCategory category,
            ReforgeType pool
    ) {

        if (id == null || id.isBlank()
                || rarity == null
                || category == null
                || pool == null) {
            return null;
        }

        String path = getPoolPath(category, pool)
                + "." + id
                + "." + rarity.getKey();

        CommentedConfig variant =
                ReforgeConfig.getSection(path);

        if (variant == null) {
            return null;
        }

        Object descriptionValue =
                variant.get("description");

        if (!(descriptionValue instanceof String description)) {

            LOGGER.warn(
                    "[Endoria Reforge] Missing description: {}",
                    path
            );

            return null;
        }

        Object bonusValue =
                variant.get("bonuses");

        if (!(bonusValue instanceof List<?> bonusLines)) {
            return null;
        }

        List<Bonus> bonuses = new ArrayList<>();

        for (Object line : bonusLines) {

            if (!(line instanceof String value)) {
                continue;
            }

            String[] parts = value.split("\\|", 3);

            if (parts.length != 3) {

                LOGGER.warn(
                        "[Endoria Reforge] Invalid bonus format: {}",
                        value
                );

                continue;
            }

            try {

                String attributeId = parts[0].trim();

                if (ResourceLocation.tryParse(attributeId) == null) {
                    continue;
                }

                AttributeModifier.Operation operation =
                        AttributeModifier.Operation.valueOf(
                                parts[1].trim().toUpperCase(Locale.ROOT)
                        );

                double amount = Double.parseDouble(
                        parts[2].trim()
                );

                if (!Double.isFinite(amount)) {
                    continue;
                }

                bonuses.add(
                        new Bonus(
                                attributeId,
                                amount,
                                operation
                        )
                );

            } catch (Exception exception) {

                LOGGER.warn(
                        "[Endoria Reforge] Invalid bonus: {}",
                        value,
                        exception
                );
            }
        }

        if (bonuses.isEmpty()) {
            return null;
        }

        return new SkillVariant(
                id,
                formatName(id),
                description,
                rarity,
                bonuses
        );
    }

    // Compatibility with old weapon calls.
    public static SkillVariant getVariant(
            String id,
            Rarity rarity,
            ReforgeType pool
    ) {
        return getVariant(
                id,
                rarity,
                ItemCategory.WEAPON,
                pool
        );
    }

    // ==================================
    // GET BY ID
    // ==================================

    public static SkillVariant getById(
            String id,
            Rarity rarity,
            ItemCategory category,
            ReforgeType pool
    ) {
        return getVariant(
                id,
                rarity,
                category,
                pool
        );
    }

    public static SkillVariant getById(
            String id,
            Rarity rarity,
            ReforgeType pool
    ) {
        return getVariant(id, rarity, pool);
    }

    // ==================================
    // GET ALL
    // ==================================

    public static List<SkillVariant> getAll(
            ItemCategory category,
            ReforgeType pool
    ) {

        List<SkillVariant> result = new ArrayList<>();

        for (String id : getAvailableSkillIds(category, pool)) {

            for (Rarity rarity :
                    getAvailableRarities(id, category, pool)) {

                SkillVariant skill =
                        getVariant(
                                id,
                                rarity,
                                category,
                                pool
                        );

                if (skill != null) {
                    result.add(skill);
                }
            }
        }

        return List.copyOf(result);
    }

    public static List<SkillVariant> getAll(
            ReforgeType pool
    ) {
        return getAll(ItemCategory.WEAPON, pool);
    }

    // ==================================
    // RARITY ROLL
    // ==================================

    private static Rarity rollRarity(
            Random random,
            List<Rarity> available
    ) {

        int totalWeight = 0;

        for (Rarity rarity : available) {

            totalWeight +=
                    ReforgeConfig.getRarityWeight(rarity);
        }

        if (totalWeight <= 0) {

            LOGGER.warn(
                    "[Endoria Reforge] All rarity weights are zero!"
            );

            return available.get(
                    random.nextInt(available.size())
            );
        }

        int roll = random.nextInt(totalWeight);

        for (Rarity rarity : available) {

            roll -= ReforgeConfig.getRarityWeight(rarity);

            if (roll < 0) {
                return rarity;
            }
        }

        return available.get(available.size() - 1);
    }

    // ==================================
    // ROLL OFFERS
    // ==================================

    public static List<SkillOffer> rollOffers(
            long seed,
            int amount,
            ItemCategory category,
            ReforgeType pool
    ) {

        Random random = new Random(seed);

        List<String> available =
                new ArrayList<>(
                        getAvailableSkillIds(category, pool)
                );

        Collections.shuffle(available, random);

        int count = Math.min(
                Math.max(0, amount),
                available.size()
        );

        List<SkillOffer> offers = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            String id = available.get(i);

            List<Rarity> rarities =
                    getAvailableRarities(
                            id,
                            category,
                            pool
                    );

            if (rarities.isEmpty()) {
                continue;
            }

            Rarity rarity =
                    rollRarity(random, rarities);

            if (rarity != null) {

                offers.add(
                        new SkillOffer(id, rarity)
                );
            }
        }

        return List.copyOf(offers);
    }

    // Compatibility with old weapon calls.
    public static List<SkillOffer> rollOffers(
            long seed,
            int amount,
            ReforgeType pool
    ) {
        return rollOffers(
                seed,
                amount,
                ItemCategory.WEAPON,
                pool
        );
    }

    // ==================================
    // GET GREATER UPGRADE ID
    // ==================================

    public static String getGreaterUpgradeId(
            String normalSkillId,
            ItemCategory category
    ) {

        if (normalSkillId == null
                || normalSkillId.isBlank()
                || category == null) {
            return "";
        }

        // Updated to match ReforgeConfig.ROOT = "reforge".
        String path = switch (category) {

            case WEAPON ->
                    "reforge.normal_skills.";

            case ARMOR ->
                    "reforge.armor.normal_skills.";

            case CURIOS ->
                    "reforge.curios.normal_skills.";
        };

        CommentedConfig skill =
                ReforgeConfig.getSection(
                        path + normalSkillId
                );

        if (skill == null) {
            return "";
        }

        Object value = skill.get("upgrade_to");

        if (value instanceof String id && !id.isBlank()) {
            return id;
        }

        return "greater_" + normalSkillId;
    }

    // ==================================
    // FORMAT NAME FROM ID
    // ==================================

    public static String formatName(String id) {

        String[] words = id
                .replace('_', ' ')
                .split("\\s+");

        StringBuilder result = new StringBuilder();

        for (String word : words) {

            if (word.isEmpty()) {
                continue;
            }

            if (result.length() > 0) {
                result.append(" ");
            }

            result.append(
                    word.substring(0, 1)
                            .toUpperCase(Locale.ROOT)
            );

            result.append(word.substring(1));
        }

        return result.toString();
    }

    private ReforgeSkillRegistry() {
    }
}
