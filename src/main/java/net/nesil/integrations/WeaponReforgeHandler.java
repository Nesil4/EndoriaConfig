package net.nesil.integrations;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class WeaponReforgeHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record AttemptResult(
            boolean success,
            int resultingLevel,
            int attemptCounter,
            Item item,
            String soundId,
            int chance
    ) {}

    private static final ConcurrentMap<UUID, AttemptResult>
            PENDING_ATTEMPTS = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {

        Player player = event.getPlayer();

        if (player == null || player.level().isClientSide()) {
            return;
        }

        UUID playerId = player.getUUID();
        PENDING_ATTEMPTS.remove(playerId);

        ItemStack weapon = event.getLeft();
        ItemStack material = event.getRight();

        if (weapon.isEmpty() || material.isEmpty()) {
            return;
        }

        ReforgeTags.ItemCategory category =
                ReforgeTags.getCategory(weapon);

        if (category == null || weapon.getCount() != 1) {
            return;
        }

        if (ReforgeData.hasPendingChoice(weapon)) {
            return;
        }

        int currentLevel = ReforgeData.getLevel(weapon);

        if (currentLevel == Integer.MAX_VALUE) {
            return;
        }

        int newLevel = currentLevel + 1;

        int maxLevel = ReforgeConfig.getMaxReforgeLevel();

        if (maxLevel > 0 && newLevel > maxLevel) {
            return;
        }

        TagKey<Item> requiredMaterial;

        if (newLevel <= 10) {
            requiredMaterial = ReforgeTags.NORMAL_MATERIAL_REFORGE;
        } else if (newLevel <= 20) {
            requiredMaterial = ReforgeTags.GREATER_MATERIAL_REFORGE;
        } else {
            requiredMaterial = ReforgeTags.EXTREME_MATERIAL_REFORGE;
        }

        if (!material.is(requiredMaterial)) {
            return;
        }

        ReforgeData.ensurePotentialInitialized(weapon);

        ReforgeTags.ReforgeType skillPool =
                ReforgeTags.getSkillPool(newLevel);

        int offerCount = ReforgeConfig.getOffersCount(category);

        if (skillPool != null) {

            List<String> available =
                    ReforgeSkillRegistry.getAvailableSkillIds(
                            category,
                            skillPool
                    );

            if (available.size() < offerCount) {
                LOGGER.error(
                        "[Endoria Reforge] Not enough {} skills for category {}. Found {}, required {}.",
                        skillPool,
                        category,
                        available.size(),
                        offerCount
                );
                return;
            }
        }

        int currentAttempt =
                ReforgeData.getAttemptCounter(weapon);

        if (currentAttempt == Integer.MAX_VALUE) {
            return;
        }

        int nextAttempt = currentAttempt + 1;

        boolean guaranteed =
                ReforgeData.hasGuaranteedNextAttempt(weapon);

        int chance = guaranteed
                ? 100
                : ReforgeConfig.getSuccessChance(newLevel);

        long playerSeed =
                player.getUUID().getMostSignificantBits()
                        ^ player.getUUID().getLeastSignificantBits();

        long weaponSeed =
                BuiltInRegistries.ITEM
                        .getKey(weapon.getItem())
                        .toString()
                        .hashCode();

        long materialSeed =
                BuiltInRegistries.ITEM
                        .getKey(material.getItem())
                        .toString()
                        .hashCode();

        long tagSeed =
                weapon.getTag() == null
                        ? 0L
                        : weapon.getTag().hashCode();

        long attemptSeed =
                ((long) nextAttempt)
                        * 0x9E3779B97F4A7C15L;

        long categorySeed =
                category.ordinal() * 0x517CC1B727220A95L;

        long seed =
                playerSeed
                        ^ weaponSeed
                        ^ materialSeed
                        ^ tagSeed
                        ^ categorySeed
                        ^ ((long) newLevel << 32)
                        ^ attemptSeed;

        Random random = new Random(seed);

        boolean success = random.nextInt(100) < chance;

        ItemStack output = weapon.copy();

        ReforgeData.ensurePotentialInitialized(output);

        ReforgeData.setAttemptCounter(
                output,
                nextAttempt
        );

        int resultingLevel = currentLevel;

        if (success) {

            resultingLevel = newLevel;

            ReforgeData.setLevel(
                    output,
                    newLevel
            );

            ReforgeData.addPotentialPoints(
                    output,
                    ReforgeConfig.getPotentialPointsPerSuccess()
            );

            if (guaranteed) {
                ReforgeData.setGuaranteedNextAttempt(
                        output,
                        false
                );
            }

            LOGGER.info(
                    "[Endoria Reforge] SUCCESS +{} | Category {} | Potential {} | Chance {}%",
                    newLevel,
                    category,
                    ReforgeData.getPotentialPoints(output),
                    chance
            );

            if (skillPool != null) {

                List<ReforgeSkillRegistry.SkillOffer> offers =
                        ReforgeSkillRegistry.rollOffers(
                                seed ^ 0x5245464F524745L,
                                offerCount,
                                category,
                                skillPool
                        );

                if (offers.size() != offerCount) {
                    LOGGER.error(
                            "[Endoria Reforge] Could not generate all offers for category {} and pool {}.",
                            category,
                            skillPool
                    );
                    return;
                }

                List<String> tokens = new ArrayList<>();

                for (ReforgeSkillRegistry.SkillOffer offer : offers) {
                    tokens.add(offer.toToken());
                }

                ReforgeData.createPendingChoice(
                        output,
                        newLevel,
                        tokens
                );

                LOGGER.info(
                        "[Endoria Reforge] Generated {} offers for category {} at +{}",
                        offers.size(),
                        category,
                        newLevel
                );
            }

        } else {

            LOGGER.info(
                    "[Endoria Reforge] FAILURE at +{} | Category {} | Potential {} | Chance {}%",
                    currentLevel,
                    category,
                    ReforgeData.getPotentialPoints(output),
                    chance
            );
        }

        // XP cost based on the number of previous Reforge attempts.
        int cost = ReforgeConfig.getReforgeXpCost(nextAttempt - 1);

        event.setOutput(output);
        event.setCost(cost);
        event.setMaterialCost(1);

        String soundId = ReforgeConfig.getSoundId(
                success ? "success" : "failure"
        );

        PENDING_ATTEMPTS.put(
                playerId,
                new AttemptResult(
                        success,
                        resultingLevel,
                        nextAttempt,
                        output.getItem(),
                        soundId,
                        chance
                )
        );
    }

    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {

        Player player = event.getEntity();

        if (player.level().isClientSide()) {
            return;
        }

        AttemptResult result =
                PENDING_ATTEMPTS.remove(player.getUUID());

        if (result == null) {
            return;
        }

        ItemStack output = event.getOutput();

        if (output.isEmpty()) {
            return;
        }

        if (output.getItem() != result.item()) {
            return;
        }

        if (ReforgeData.getAttemptCounter(output)
                != result.attemptCounter()) {
            return;
        }

        if (ReforgeData.getLevel(output)
                != result.resultingLevel()) {
            return;
        }

        playConfiguredSound(
                player,
                result.soundId()
        );

        Component message;

        if (result.success()) {
            message = Component.literal(
                    "Reforge successful! +"
                            + result.resultingLevel()
            ).withStyle(
                    ChatFormatting.GREEN,
                    ChatFormatting.BOLD
            );
        } else {
            message = Component.literal(
                    "Reforge failed! Item remains at +"
                            + result.resultingLevel()
            ).withStyle(
                    ChatFormatting.RED,
                    ChatFormatting.BOLD
            );
        }

        player.displayClientMessage(
                message,
                true
        );
    }

    private static void playConfiguredSound(
            Player player,
            String soundId
    ) {

        if (soundId == null || soundId.isBlank()) {
            return;
        }

        ResourceLocation location =
                ResourceLocation.tryParse(soundId);

        if (location == null) {
            return;
        }

        SoundEvent sound =
                BuiltInRegistries.SOUND_EVENT
                        .getOptional(location)
                        .orElse(null);

        if (sound == null) {
            LOGGER.warn(
                    "[Endoria Reforge] Missing sound: {}",
                    soundId
            );
            return;
        }

        player.level().playSound(
                null,
                player.blockPosition(),
                sound,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );
    }

    private WeaponReforgeHandler() {
    }
}