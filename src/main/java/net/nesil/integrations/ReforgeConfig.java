
package net.nesil.integrations;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReforgeConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static CommentedFileConfig CONFIG;

    private static final String ROOT = "reforge";
    private static final String LEGACY_ROOT = "weapon_reforge";

    private static final String[] RARITIES = {
            "common", "rare", "epic", "legendary"
    };

    public static synchronized void load() {
        try {
            Path configDir = FMLPaths.CONFIGDIR.get();
            Path path = configDir.resolve("endoriacore-common.toml");
            Path oldPath = configDir.resolve("endoria-weapon-reforge.toml");

            Files.createDirectories(configDir);

            // Preserve the existing user configuration when switching filenames.
            if (!Files.exists(path) && Files.exists(oldPath)) {
                Files.copy(oldPath, path);
            }

            if (CONFIG == null) {
                CONFIG = CommentedFileConfig.builder(path)
                        .sync()
                        .build();
            }

            CONFIG.load();
            migrateLegacyConfig();

            // ==========================================
            // GLOBAL SETTINGS
            // ==========================================

            setDefault(ROOT + ".max_reforge_level", 0);
            setDefault(ROOT + ".skill_choice_interval", 5);

            // Reforge XP cost
            setDefault(ROOT + ".reforge_xp_cost", 2.0);
            setDefault(ROOT + ".reforge_xp_cost_fixed", false);
            setDefault(ROOT + ".reforge_xp_increase_interval", 3);
            setDefault(ROOT + ".reforge_xp_increase_amount", 2.0);

            setDefault(ROOT + ".weapon_offers_count", 3);
            setDefault(ROOT + ".armor_offers_count", 2);
            setDefault(ROOT + ".curios_offers_count", 2);

            // ==========================================
            // GLOBAL SOUNDS
            // ==========================================

            setDefault(ROOT + ".sounds.success",
                    "minecraft:entity.player.levelup");
            setDefault(ROOT + ".sounds.failure",
                    "minecraft:entity.item.break");
            setDefault(ROOT + ".sounds.orb_success",
                    "minecraft:entity.player.levelup");
            setDefault(ROOT + ".sounds.orb_failure",
                    "minecraft:entity.item.break");

            // ==========================================
            // GLOBAL RARITY CHANCES
            // ==========================================

            setDefault(ROOT + ".rarity_chances.common", 15);
            setDefault(ROOT + ".rarity_chances.rare", 79);
            setDefault(ROOT + ".rarity_chances.epic", 5);
            setDefault(ROOT + ".rarity_chances.legendary", 1);

            // ==========================================
            // GLOBAL SUCCESS CHANCES
            // ==========================================

            setDefault(ROOT + ".success_chance.normal", 80);
            setDefault(ROOT + ".success_chance.greater", 65);
            setDefault(ROOT + ".success_chance.extreme", 50);

            // ==========================================
            // GLOBAL POTENTIAL
            // ==========================================

            setDefault(ROOT + ".potential.points_per_success", 1);

            // ==========================================
            // GLOBAL MESSAGES
            // ==========================================

            setDefault(ROOT + ".messages.show_potential_left", true);

            // ==========================================
            // GLOBAL ORBS
            // ==========================================

            setDefault(
                    ROOT + ".global_orbs.reforge_guarantee.potential_cost",
                    5
            );
            setDefault(
                    ROOT + ".global_orbs.greater_upgrade.potential_cost",
                    5
            );
            setDefault(
                    ROOT + ".global_orbs.reforge_reset.potential_cost",
                    5
            );
            setDefault(
                    ROOT + ".global_orbs.greater_reforge_reset.potential_cost",
                    5
            );
            setDefault(
                    ROOT + ".global_orbs.greater_upgrade.minimum_reforge_level",
                    15
            );
            setDefault(
                    ROOT + ".global_orbs.greater_upgrade.success_chance",
                    50
            );

            setDefault("mob_level_display.enabled", true);

            // ==========================================
            // WEAPON - NORMAL SKILLS
            // ==========================================

            addWeaponSkill("normal_skills", "savage_edge",
                    new String[]{
                            "+10% Physical Damage, +5% Attack Speed",
                            "+15% Physical Damage, +7.5% Attack Speed",
                            "+20% Physical Damage, +10% Attack Speed",
                            "+30% Physical Damage, +15% Attack Speed"
                    },
                    new String[][]{
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.10",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.05"
                            },
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.15",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.075"
                            },
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.20",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.10"
                            },
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.30",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.15"
                            }
                    });

            addWeaponSkill("normal_skills", "swift_hands",
                    new String[]{
                            "+5% Attack Speed",
                            "+10% Attack Speed",
                            "+15% Attack Speed",
                            "+20% Attack Speed"
                    },
                    new String[][]{
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.05"},
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.10"},
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.15"},
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.20"}
                    });

            addWeaponSkill("normal_skills", "executioner",
                    new String[]{
                            "+2% Critical Chance",
                            "+5% Critical Chance",
                            "+8% Critical Chance",
                            "+12% Critical Chance"
                    },
                    new String[][]{
                            {"attributeslib:crit_chance|ADDITION|0.02"},
                            {"attributeslib:crit_chance|ADDITION|0.05"},
                            {"attributeslib:crit_chance|ADDITION|0.08"},
                            {"attributeslib:crit_chance|ADDITION|0.12"}
                    });

            addWeaponSkill("normal_skills", "vampirism",
                    new String[]{
                            "+1% Life Steal",
                            "+3% Life Steal",
                            "+5% Life Steal",
                            "+8% Life Steal"
                    },
                    new String[][]{
                            {"attributeslib:life_steal|ADDITION|0.01"},
                            {"attributeslib:life_steal|ADDITION|0.03"},
                            {"attributeslib:life_steal|ADDITION|0.05"},
                            {"attributeslib:life_steal|ADDITION|0.08"}
                    });

            addWeaponSkill("normal_skills", "emberbrand",
                    new String[]{
                            "+0.5 Fire Damage",
                            "+0.75 Fire Damage",
                            "+1 Fire Damage",
                            "+1.5 Fire Damage"
                    },
                    new String[][]{
                            {"rpgdamageoverhaul:fire.damage|ADDITION|0.5"},
                            {"rpgdamageoverhaul:fire.damage|ADDITION|0.75"},
                            {"rpgdamageoverhaul:fire.damage|ADDITION|1.0"},
                            {"rpgdamageoverhaul:fire.damage|ADDITION|1.5"}
                    });

            // ==========================================
            // WEAPON - GREATER SKILLS
            // ==========================================

            addWeaponSkill("greater_skills", "greater_savage_edge",
                    new String[]{
                            "+25% Physical Damage, +10% Attack Speed",
                            "+35% Physical Damage, +15% Attack Speed",
                            "+45% Physical Damage, +20% Attack Speed",
                            "+60% Physical Damage, +30% Attack Speed"
                    },
                    new String[][]{
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.25",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.10"
                            },
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.35",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.15"
                            },
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.45",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.20"
                            },
                            {
                                    "minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.60",
                                    "minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.30"
                            }
                    });

            addWeaponSkill("greater_skills", "greater_swift_hands",
                    new String[]{
                            "+10% Attack Speed",
                            "+20% Attack Speed",
                            "+30% Attack Speed",
                            "+40% Attack Speed"
                    },
                    new String[][]{
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.10"},
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.20"},
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.30"},
                            {"minecraft:generic.attack_speed|MULTIPLY_TOTAL|0.40"}
                    });

            addWeaponSkill("greater_skills", "greater_executioner",
                    new String[]{
                            "+5% Critical Chance",
                            "+10% Critical Chance",
                            "+15% Critical Chance",
                            "+20% Critical Chance"
                    },
                    new String[][]{
                            {"attributeslib:crit_chance|ADDITION|0.05"},
                            {"attributeslib:crit_chance|ADDITION|0.10"},
                            {"attributeslib:crit_chance|ADDITION|0.15"},
                            {"attributeslib:crit_chance|ADDITION|0.20"}
                    });

            addWeaponSkill("greater_skills", "greater_vampirism",
                    new String[]{
                            "+3% Life Steal",
                            "+6% Life Steal",
                            "+9% Life Steal",
                            "+12% Life Steal"
                    },
                    new String[][]{
                            {"attributeslib:life_steal|ADDITION|0.03"},
                            {"attributeslib:life_steal|ADDITION|0.06"},
                            {"attributeslib:life_steal|ADDITION|0.09"},
                            {"attributeslib:life_steal|ADDITION|0.12"}
                    });

            addWeaponSkill("greater_skills", "greater_emberbrand",
                    new String[]{
                            "+1 Fire Damage",
                            "+1.5 Fire Damage",
                            "+2 Fire Damage",
                            "+3 Fire Damage"
                    },
                    new String[][]{
                            {"rpgdamageoverhaul:fire.damage|ADDITION|1.0"},
                            {"rpgdamageoverhaul:fire.damage|ADDITION|1.5"},
                            {"rpgdamageoverhaul:fire.damage|ADDITION|2.0"},
                            {"rpgdamageoverhaul:fire.damage|ADDITION|3.0"}
                    });

            // ==========================================
            // ARMOR - NORMAL SKILLS
            // ==========================================

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "normal_skills", "iron_skin",
                    new String[]{
                            "+2 Armor", "+4 Armor",
                            "+6 Armor", "+8 Armor"
                    },
                    new String[][]{
                            {"minecraft:generic.armor|ADDITION|2.0"},
                            {"minecraft:generic.armor|ADDITION|4.0"},
                            {"minecraft:generic.armor|ADDITION|6.0"},
                            {"minecraft:generic.armor|ADDITION|8.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "normal_skills", "vitality",
                    new String[]{
                            "+2 Max Health", "+4 Max Health",
                            "+6 Max Health", "+8 Max Health"
                    },
                    new String[][]{
                            {"minecraft:generic.max_health|ADDITION|2.0"},
                            {"minecraft:generic.max_health|ADDITION|4.0"},
                            {"minecraft:generic.max_health|ADDITION|6.0"},
                            {"minecraft:generic.max_health|ADDITION|8.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "normal_skills", "reinforced_plating",
                    new String[]{
                            "+1 Armor Toughness",
                            "+2 Armor Toughness",
                            "+3 Armor Toughness",
                            "+4 Armor Toughness"
                    },
                    new String[][]{
                            {"minecraft:generic.armor_toughness|ADDITION|1.0"},
                            {"minecraft:generic.armor_toughness|ADDITION|2.0"},
                            {"minecraft:generic.armor_toughness|ADDITION|3.0"},
                            {"minecraft:generic.armor_toughness|ADDITION|4.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "normal_skills", "stability",
                    new String[]{
                            "+2% Knockback Resistance",
                            "+4% Knockback Resistance",
                            "+6% Knockback Resistance",
                            "+8% Knockback Resistance"
                    },
                    new String[][]{
                            {"minecraft:generic.knockback_resistance|ADDITION|0.02"},
                            {"minecraft:generic.knockback_resistance|ADDITION|0.04"},
                            {"minecraft:generic.knockback_resistance|ADDITION|0.06"},
                            {"minecraft:generic.knockback_resistance|ADDITION|0.08"}
                    });

            // ==========================================
            // ARMOR - GREATER SKILLS
            // ==========================================

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "greater_skills", "greater_iron_skin",
                    new String[]{
                            "+5 Armor", "+8 Armor",
                            "+11 Armor", "+15 Armor"
                    },
                    new String[][]{
                            {"minecraft:generic.armor|ADDITION|5.0"},
                            {"minecraft:generic.armor|ADDITION|8.0"},
                            {"minecraft:generic.armor|ADDITION|11.0"},
                            {"minecraft:generic.armor|ADDITION|15.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "greater_skills", "greater_vitality",
                    new String[]{
                            "+5 Max Health", "+8 Max Health",
                            "+11 Max Health", "+15 Max Health"
                    },
                    new String[][]{
                            {"minecraft:generic.max_health|ADDITION|5.0"},
                            {"minecraft:generic.max_health|ADDITION|8.0"},
                            {"minecraft:generic.max_health|ADDITION|11.0"},
                            {"minecraft:generic.max_health|ADDITION|15.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "greater_skills", "greater_reinforced_plating",
                    new String[]{
                            "+2 Armor Toughness",
                            "+3 Armor Toughness",
                            "+4 Armor Toughness",
                            "+6 Armor Toughness"
                    },
                    new String[][]{
                            {"minecraft:generic.armor_toughness|ADDITION|2.0"},
                            {"minecraft:generic.armor_toughness|ADDITION|3.0"},
                            {"minecraft:generic.armor_toughness|ADDITION|4.0"},
                            {"minecraft:generic.armor_toughness|ADDITION|6.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.ARMOR,
                    "greater_skills", "greater_stability",
                    new String[]{
                            "+5% Knockback Resistance",
                            "+8% Knockback Resistance",
                            "+11% Knockback Resistance",
                            "+15% Knockback Resistance"
                    },
                    new String[][]{
                            {"minecraft:generic.knockback_resistance|ADDITION|0.05"},
                            {"minecraft:generic.knockback_resistance|ADDITION|0.08"},
                            {"minecraft:generic.knockback_resistance|ADDITION|0.11"},
                            {"minecraft:generic.knockback_resistance|ADDITION|0.15"}
                    });

            // ==========================================
            // CURIOS - NORMAL SKILLS
            // ==========================================

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "normal_skills", "arcane_reserve",
                    new String[]{
                            "+2 Max Health", "+4 Max Health",
                            "+6 Max Health", "+10 Max Health"
                    },
                    new String[][]{
                            {"minecraft:generic.max_health|ADDITION|2.0"},
                            {"minecraft:generic.max_health|ADDITION|4.0"},
                            {"minecraft:generic.max_health|ADDITION|6.0"},
                            {"minecraft:generic.max_health|ADDITION|10.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "normal_skills", "arcane_power",
                    new String[]{
                            "+1 Armor", "+2 Armor",
                            "+3 Armor", "+4 Armor"
                    },
                    new String[][]{
                            {"minecraft:generic.armor|ADDITION|1.0"},
                            {"minecraft:generic.armor|ADDITION|2.0"},
                            {"minecraft:generic.armor|ADDITION|3.0"},
                            {"minecraft:generic.armor|ADDITION|4.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "normal_skills", "arcane_swiftness",
                    new String[]{
                            "+2% Movement Speed",
                            "+4% Movement Speed",
                            "+6% Movement Speed",
                            "+8% Movement Speed"
                    },
                    new String[][]{
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.02"},
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.04"},
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.06"},
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.08"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "normal_skills", "arcane_force",
                    new String[]{
                            "+2% Attack Damage",
                            "+4% Attack Damage",
                            "+6% Attack Damage",
                            "+8% Attack Damage"
                    },
                    new String[][]{
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.02"},
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.04"},
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.06"},
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.08"}
                    });

            // ==========================================
            // CURIOS - GREATER SKILLS
            // ==========================================

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "greater_skills", "greater_arcane_reserve",
                    new String[]{
                            "+5 Max Health", "+10 Max Health",
                            "+15 Max Health", "+20 Max Health"
                    },
                    new String[][]{
                            {"minecraft:generic.max_health|ADDITION|5.0"},
                            {"minecraft:generic.max_health|ADDITION|10.0"},
                            {"minecraft:generic.max_health|ADDITION|15.0"},
                            {"minecraft:generic.max_health|ADDITION|20.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "greater_skills", "greater_arcane_power",
                    new String[]{
                            "+3 Armor", "+5 Armor",
                            "+7 Armor", "+10 Armor"
                    },
                    new String[][]{
                            {"minecraft:generic.armor|ADDITION|3.0"},
                            {"minecraft:generic.armor|ADDITION|5.0"},
                            {"minecraft:generic.armor|ADDITION|7.0"},
                            {"minecraft:generic.armor|ADDITION|10.0"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "greater_skills", "greater_arcane_swiftness",
                    new String[]{
                            "+5% Movement Speed",
                            "+8% Movement Speed",
                            "+11% Movement Speed",
                            "+15% Movement Speed"
                    },
                    new String[][]{
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.05"},
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.08"},
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.11"},
                            {"minecraft:generic.movement_speed|MULTIPLY_TOTAL|0.15"}
                    });

            addCategorySkill(ReforgeTags.ItemCategory.CURIOS,
                    "greater_skills", "greater_arcane_force",
                    new String[]{
                            "+5% Attack Damage",
                            "+8% Attack Damage",
                            "+11% Attack Damage",
                            "+15% Attack Damage"
                    },
                    new String[][]{
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.05"},
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.08"},
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.11"},
                            {"minecraft:generic.attack_damage|MULTIPLY_TOTAL|0.15"}
                    });

            CONFIG.save();

            // Reorder the actual TOML file after NightConfig writes it.
            reorderTomlFile(path);

            LOGGER.info("[Endoria Reforge] Configuration loaded successfully.");

        } catch (Exception exception) {
            LOGGER.error("[Endoria Reforge] Failed to load configuration!", exception);
            throw new IllegalStateException(
                    "Could not load Endoria Reforge configuration.",
                    exception
            );
        }
    }

    // ==========================================
    // TOML FILE ORDERING
    // ==========================================

    private static void reorderTomlFile(Path path) throws Exception {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);

        List<List<String>> blocks = new ArrayList<>();
        List<String> currentBlock = null;
        List<String> preamble = new ArrayList<>();

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                if (currentBlock != null) {
                    blocks.add(currentBlock);
                }

                currentBlock = new ArrayList<>();
                currentBlock.add(line);
            } else if (currentBlock != null) {
                currentBlock.add(line);
            } else {
                preamble.add(line);
            }
        }

        if (currentBlock != null) {
            blocks.add(currentBlock);
        }

        blocks.sort(Comparator.comparingInt(ReforgeConfig::getTomlBlockOrder));

        List<String> output = new ArrayList<>(preamble);

        for (List<String> block : blocks) {
            if (isRootReforgeBlock(block)) {
                output.addAll(reorderRootProperties(block));
            } else {
                output.addAll(block);
            }
        }

        output = addTomlDescriptions(output);

        Files.write(
                path,
                output,
                StandardCharsets.UTF_8
        );
    }

    private static List<String> addTomlDescriptions(List<String> lines) {
        List<String> output = new ArrayList<>();
        String section = "";

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                section = trimmed.substring(1, trimmed.length() - 1);
                output.add(line);
                continue;
            }

            if (trimmed.isEmpty() || trimmed.startsWith("#") || !trimmed.contains("=")) {
                output.add(line);
                continue;
            }

            int equalsIndex = trimmed.indexOf('=');
            String key = trimmed.substring(0, equalsIndex).trim();
            String description = getTomlDescription(section + "." + key);

            if (description != null) {
                String generatedComment = "# " + description;

                // Remove previous copies of this generated description before
                // inserting one fresh copy. The TOML rewrite runs on every
                // startup, so leaving old generated comments would duplicate
                // them again each time the game launches.
                for (int i = output.size() - 1; i >= 0; i--) {
                    String previous = output.get(i).trim();
                    if (previous.isEmpty() || previous.startsWith("#")) {
                        if (previous.equals(generatedComment)) {
                            output.remove(i);
                        }
                    } else {
                        break;
                    }
                }

                output.add("    " + generatedComment);
            }

            output.add(line);
        }

        return output;
    }

    private static String getTomlDescription(String path) {
        return switch (path) {
            case "reforge.max_reforge_level" ->
                    "Maximum Reforge level an item can reach. Set to 0 for no level limit.";
            case "reforge.skill_choice_interval" ->
                    "Number of successful Reforge levels between new skill-choice opportunities.";
            case "reforge.reforge_xp_cost" ->
                    "Base XP level cost for a Reforge attempt. Fractional values are rounded up.";
            case "reforge.reforge_xp_cost_fixed" ->
                    "If true, the XP cost stays fixed. If false, it increases after each configured interval.";
            case "reforge.reforge_xp_increase_interval" ->
                    "Number of Reforge levels between XP cost increases. For example, 3 increases the cost after every 3 Reforges.";
            case "reforge.reforge_xp_increase_amount" ->
                    "Amount added to the XP level cost after each interval. Fractional values are rounded up in the final cost.";
            case "reforge.weapon_offers_count" ->
                    "Number of skill options shown when reforging a weapon.";
            case "reforge.armor_offers_count" ->
                    "Number of skill options shown when reforging armor.";
            case "reforge.curios_offers_count" ->
                    "Number of skill options shown when reforging a Curios item.";
            case "reforge.rarity_chances.common" ->
                    "Chance of receiving a Common skill, in percent.";
            case "reforge.rarity_chances.rare" ->
                    "Chance of receiving a Rare skill, in percent.";
            case "reforge.rarity_chances.epic" ->
                    "Chance of receiving an Epic skill, in percent.";
            case "reforge.rarity_chances.legendary" ->
                    "Chance of receiving a Legendary skill, in percent.";
            case "reforge.success_chance.normal" ->
                    "Success chance when using a Normal Reforge Material, in percent.";
            case "reforge.success_chance.greater" ->
                    "Success chance when using a Greater Reforge Material, in percent.";
            case "reforge.success_chance.extreme" ->
                    "Success chance when using an Extreme Reforge Material, in percent.";
            case "reforge.potential.points_per_success" ->
                    "Number of Potential points restored after a successful Reforge.";
            case "reforge.messages.show_potential_left" ->
                    "Whether messages display the remaining Potential points.";
            case "reforge.global_orbs.reforge_guarantee.potential_cost" ->
                    "Potential points consumed when using a Reforge Guarantee Orb.";
            case "reforge.global_orbs.greater_upgrade.potential_cost" ->
                    "Potential points consumed when using a Greater Upgrade Orb.";
            case "reforge.global_orbs.reforge_reset.potential_cost" ->
                    "Potential points consumed when using a Reforge Reset Orb.";
            case "reforge.global_orbs.greater_reforge_reset.potential_cost" ->
                    "Potential points consumed when using a Greater Reforge Reset Orb.";
            case "reforge.global_orbs.greater_upgrade.minimum_reforge_level" ->
                    "Minimum Reforge level required to use a Greater Upgrade Orb.";
            case "reforge.global_orbs.greater_upgrade.success_chance" ->
                    "Chance that a Greater Upgrade Orb successfully upgrades a skill, in percent.";
            case "mob_level_display.enabled" ->
                    "Enables or disables the mob level display.";
            default -> null;
        };
    }

    private static boolean isRootReforgeBlock(List<String> block) {
        if (block.isEmpty()) {
            return false;
        }

        return block.get(0).trim().equals("[reforge]");
    }

    private static List<String> reorderRootProperties(List<String> block) {
        Map<String, List<String>> properties = new LinkedHashMap<>();
        List<String> remaining = new ArrayList<>();
        List<String> pendingComments = new ArrayList<>();
        List<String> ordered = new ArrayList<>();

        for (int i = 1; i < block.size(); i++) {
            String line = block.get(i);
            String trimmed = line.trim();

            // These comments are generated by addTomlDescriptions(). Older
            // versions moved them away from their properties and copied them
            // again on every launch. Drop all copies and regenerate one below.
            if (isGeneratedRootDescription(trimmed)) {
                continue;
            }

            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                pendingComments.add(line);
                continue;
            }

            int equalsIndex = trimmed.indexOf('=');
            String key = equalsIndex > 0
                    ? trimmed.substring(0, equalsIndex).trim()
                    : "";

            if (isOrderedRootProperty(key)) {
                List<String> propertyBlock = new ArrayList<>(pendingComments);
                propertyBlock.add(line);
                properties.put(key, propertyBlock);
                pendingComments.clear();
            } else {
                remaining.addAll(pendingComments);
                pendingComments.clear();
                remaining.add(line);
            }
        }

        remaining.addAll(pendingComments);

        ordered.add("[reforge]");
        addPropertyIfPresent(ordered, properties, "max_reforge_level");
        addPropertyIfPresent(ordered, properties, "skill_choice_interval");
        addPropertyIfPresent(ordered, properties, "weapon_offers_count");
        addPropertyIfPresent(ordered, properties, "armor_offers_count");
        addPropertyIfPresent(ordered, properties, "curios_offers_count");
        ordered.addAll(remaining);

        return ordered;
    }

    private static boolean isOrderedRootProperty(String key) {
        return key.equals("max_reforge_level")
                || key.equals("skill_choice_interval")
                || key.equals("weapon_offers_count")
                || key.equals("armor_offers_count")
                || key.equals("curios_offers_count");
    }

    private static boolean isGeneratedRootDescription(String line) {
        String[] keys = {
                "max_reforge_level",
                "skill_choice_interval",
                "weapon_offers_count",
                "armor_offers_count",
                "curios_offers_count",
                "reforge_xp_cost",
                "reforge_xp_cost_fixed",
                "reforge_xp_increase_interval",
                "reforge_xp_increase_amount"
        };

        for (String key : keys) {
            String description = getTomlDescription("reforge." + key);
            if (description != null && line.equals("# " + description)) {
                return true;
            }
        }
        return false;
    }

    private static void addPropertyIfPresent(
            List<String> output,
            Map<String, List<String>> properties,
            String key
    ) {
        List<String> propertyBlock = properties.get(key);
        if (propertyBlock != null) {
            output.addAll(propertyBlock);
        }
    }

    private static int getTomlBlockOrder(List<String> block) {
        if (block.isEmpty()) {
            return 10000;
        }

        String header = block.get(0).trim();

        if (header.equals("[reforge]")) {
            return 0;
        }

        // Global settings first.
        if (header.equals("[reforge.sounds]")) {
            return 100;
        }

        if (header.equals("[reforge.rarity_chances]")) {
            return 200;
        }

        if (header.equals("[reforge.success_chance]")) {
            return 300;
        }

        if (header.equals("[reforge.potential]")) {
            return 400;
        }

        if (header.equals("[reforge.messages]")) {
            return 500;
        }

        if (header.equals("[reforge.global_orbs]")) {
            return 600;
        }

        if (header.startsWith("[reforge.global_orbs.")) {
            return 610 + getHeaderDepth(header);
        }

        if (header.equals("[mob_level_display]")) {
            return 700;
        }

        // Weapon skill pools.
        if (header.equals("[reforge.normal_skills]")) {
            return 1000;
        }

        if (header.startsWith("[reforge.normal_skills.")) {
            return 1010 + getHeaderDepth(header);
        }

        if (header.equals("[reforge.greater_skills]")) {
            return 2000;
        }

        if (header.startsWith("[reforge.greater_skills.")) {
            return 2010 + getHeaderDepth(header);
        }

        // Armor.
        if (header.equals("[reforge.armor]")) {
            return 3000;
        }

        if (header.equals("[reforge.armor.normal_skills]")) {
            return 3010;
        }

        if (header.startsWith("[reforge.armor.normal_skills.")) {
            return 3020 + getHeaderDepth(header);
        }

        if (header.equals("[reforge.armor.greater_skills]")) {
            return 3030;
        }

        if (header.startsWith("[reforge.armor.greater_skills.")) {
            return 3040 + getHeaderDepth(header);
        }

        // Curios.
        if (header.equals("[reforge.curios]")) {
            return 4000;
        }

        if (header.equals("[reforge.curios.normal_skills]")) {
            return 4010;
        }

        if (header.startsWith("[reforge.curios.normal_skills.")) {
            return 4020 + getHeaderDepth(header);
        }

        if (header.equals("[reforge.curios.greater_skills]")) {
            return 4030;
        }

        if (header.startsWith("[reforge.curios.greater_skills.")) {
            return 4040 + getHeaderDepth(header);
        }

        return 9000;
    }

    private static int getHeaderDepth(String header) {
        int depth = 0;

        for (int i = 0; i < header.length(); i++) {
            if (header.charAt(i) == '.') {
                depth++;
            }
        }

        return depth;
    }

    // ==========================================
    // LEGACY CONFIG MIGRATION
    // ==========================================

    private static void migrateLegacyConfig() {

        if (!CONFIG.contains(ROOT) && CONFIG.contains(LEGACY_ROOT)) {
            Object oldSection = CONFIG.get(LEGACY_ROOT);

            if (oldSection instanceof CommentedConfig) {
                CONFIG.set(ROOT, oldSection);
            }

            CONFIG.remove(LEGACY_ROOT);
        }

        migrateValue(
                ROOT + ".orbs.reforge_guarantee.potential_cost",
                ROOT + ".global_orbs.reforge_guarantee.potential_cost"
        );

        migrateValue(
                ROOT + ".orbs.greater_upgrade.potential_cost",
                ROOT + ".global_orbs.greater_upgrade.potential_cost"
        );

        migrateValue(
                ROOT + ".orbs.greater_upgrade.minimum_reforge_level",
                ROOT + ".global_orbs.greater_upgrade.minimum_reforge_level"
        );

        migrateValue(
                ROOT + ".orbs.greater_upgrade.success_chance",
                ROOT + ".global_orbs.greater_upgrade.success_chance"
        );

        CONFIG.remove(ROOT + ".orbs");
        CONFIG.remove(ROOT + ".offers_count");
    }

    private static void migrateValue(String oldPath, String newPath) {
        if (CONFIG.contains(oldPath) && !CONFIG.contains(newPath)) {
            CONFIG.set(newPath, CONFIG.get(oldPath));
        }
    }

    // ==========================================
    // SKILL DEFAULT HELPERS
    // ==========================================

    private static void addWeaponSkill(
            String pool,
            String id,
            String[] descriptions,
            String[][] bonuses
    ) {
        addSkill(ROOT, pool, id, descriptions, bonuses);
    }

    private static void addCategorySkill(
            ReforgeTags.ItemCategory category,
            String pool,
            String id,
            String[] descriptions,
            String[][] bonuses
    ) {
        String categoryPath = switch (category) {
            case WEAPON -> ROOT;
            case ARMOR -> ROOT + ".armor";
            case CURIOS -> ROOT + ".curios";
        };

        addSkill(categoryPath, pool, id, descriptions, bonuses);
    }

    private static void addSkill(
            String categoryPath,
            String pool,
            String id,
            String[] descriptions,
            String[][] bonuses
    ) {
        for (int i = 0; i < RARITIES.length; i++) {
            String path = categoryPath
                    + "." + pool
                    + "." + id
                    + "." + RARITIES[i];

            setDefault(path + ".description", descriptions[i]);
            setDefault(path + ".bonuses", Arrays.asList(bonuses[i]));
        }

        if (pool.equals("normal_skills")) {
            setDefault(
                    categoryPath + ".normal_skills." + id + ".upgrade_to",
                    "greater_" + id
            );
        }
    }

    private static void setDefault(String path, Object value) {
        if (!CONFIG.contains(path)) {
            CONFIG.set(path, value);
        }
    }

    // ==========================================
    // GENERAL GETTERS
    // ==========================================

    public static int getMaxReforgeLevel() {
        return Math.max(0, getInt(ROOT + ".max_reforge_level", 0));
    }

    public static int getOffersCount() {
        return getOffersCount(ReforgeTags.ItemCategory.WEAPON);
    }

    public static int getOffersCount(ReforgeTags.ItemCategory category) {
        String path = switch (category) {
            case WEAPON -> ROOT + ".weapon_offers_count";
            case ARMOR -> ROOT + ".armor_offers_count";
            case CURIOS -> ROOT + ".curios_offers_count";
        };

        int fallback = switch (category) {
            case WEAPON -> 3;
            case ARMOR, CURIOS -> 2;
        };

        return Math.max(1, Math.min(3, getInt(path, fallback)));
    }

    public static int getSkillChoiceInterval() {
        return Math.max(1,
                getInt(ROOT + ".skill_choice_interval", 5));
    }

    /**
     * Returns the XP level cost for the next Reforge attempt.
     * The interval is based on the item's current Reforge level.
     */
    public static int getReforgeXpCost(int currentReforgeLevel) {
        double baseCost = Math.max(0.0,
                getDouble(ROOT + ".reforge_xp_cost", 2.0));

        if (getBoolean(ROOT + ".reforge_xp_cost_fixed", false)) {
            return (int) Math.ceil(baseCost);
        }

        int interval = Math.max(1,
                getInt(ROOT + ".reforge_xp_increase_interval", 3));
        double increaseAmount = Math.max(0.0,
                getDouble(ROOT + ".reforge_xp_increase_amount", 2.0));

        int increases = Math.max(0, currentReforgeLevel) / interval;
        double totalCost = baseCost + increases * increaseAmount;
        return (int) Math.ceil(totalCost);
    }

    // ==========================================
    // SUCCESS CHANCE
    // ==========================================

    public static int getSuccessChance(int targetLevel) {
        String tier;

        if (targetLevel <= 10) {
            tier = "normal";
        } else if (targetLevel <= 20) {
            tier = "greater";
        } else {
            tier = "extreme";
        }

        return Math.max(0, Math.min(100,
                getInt(ROOT + ".success_chance." + tier, 100)));
    }

    // ==========================================
    // POTENTIAL
    // ==========================================

    public static int getPotentialPointsPerSuccess() {
        return Math.max(0,
                getInt(ROOT + ".potential.points_per_success", 1));
    }

    // ==========================================
    // MESSAGE SETTINGS
    // ==========================================

    public static boolean showPotentialLeft() {
        return getBoolean(ROOT + ".messages.show_potential_left", true);
    }

    // ==========================================
    // GLOBAL ORB SETTINGS
    // ==========================================

    public static int getOrbPotentialCost(String orbId) {
        return Math.max(0,
                getInt(ROOT + ".global_orbs." + orbId + ".potential_cost", 5));
    }

    public static int getGreaterUpgradeMinimumLevel() {
        return Math.max(0,
                getInt(ROOT + ".global_orbs.greater_upgrade.minimum_reforge_level", 15));
    }

    public static int getGreaterUpgradeChance() {
        return Math.max(0, Math.min(100,
                getInt(ROOT + ".global_orbs.greater_upgrade.success_chance", 50)));
    }

    public static String getGreaterUpgradeId(String normalSkillId) {
        return getGreaterUpgradeId(
                ReforgeTags.ItemCategory.WEAPON,
                normalSkillId
        );
    }

    public static String getGreaterUpgradeId(
            ReforgeTags.ItemCategory category,
            String normalSkillId
    ) {
        String categoryPath = switch (category) {
            case WEAPON -> ROOT;
            case ARMOR -> ROOT + ".armor";
            case CURIOS -> ROOT + ".curios";
        };

        return getString(
                categoryPath + ".normal_skills."
                        + normalSkillId + ".upgrade_to",
                "greater_" + normalSkillId
        );
    }

    // ==========================================
    // SOUNDS
    // ==========================================

    public static String getSoundId(String name) {
        return getString(ROOT + ".sounds." + name, "");
    }

    // ==========================================
    // RARITY
    // ==========================================

    public static int getRarityWeight(
            ReforgeSkillRegistry.Rarity rarity
    ) {
        return Math.max(0, Math.min(1000000,
                getInt(ROOT + ".rarity_chances."
                        + rarity.getKey(), 0)));
    }

    // ==========================================
    // GET SECTION
    // ==========================================

    public static CommentedConfig getSection(String path) {
        if (CONFIG == null) {
            return null;
        }

        Object value = CONFIG.get(path);

        if (value instanceof CommentedConfig section) {
            return section;
        }

        return null;
    }

    // ==========================================
    // INTERNAL GETTERS
    // ==========================================

    private static int getInt(String path, int fallback) {
        if (CONFIG == null) {
            return fallback;
        }

        Object value = CONFIG.get(path);

        if (value instanceof Number number) {
            return number.intValue();
        }

        return fallback;
    }

    private static double getDouble(String path, double fallback) {
        if (CONFIG == null) {
            return fallback;
        }

        Object value = CONFIG.get(path);
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    private static boolean getBoolean(String path, boolean fallback) {
        if (CONFIG == null) {
            return fallback;
        }

        Object value = CONFIG.get(path);

        return value instanceof Boolean bool ? bool : fallback;
    }

    private static String getString(String path, String fallback) {
        if (CONFIG == null) {
            return fallback;
        }

        Object value = CONFIG.get(path);

        return value instanceof String text ? text : fallback;
    }

    public static boolean isMobLevelDisplayEnabled() {
        if (CONFIG == null) {
            return true;
        }

        Object value = CONFIG.get("mob_level_display.enabled");

        return value instanceof Boolean enabled ? enabled : true;
    }

    private ReforgeConfig() {
    }
}
